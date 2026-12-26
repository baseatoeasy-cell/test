package dev.behemothmoon.client.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.behemothmoon.client.BehemothArmorGlowLayer;
import dev.behemothmoon.item.BehemothArmorItem;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import yesman.epicfight.api.client.forgeevent.PatchedRenderersEvent;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.ClientEngine;
import yesman.epicfight.client.renderer.FirstPersonRenderer;
import yesman.epicfight.client.renderer.patched.entity.PatchedEntityRenderer;
import yesman.epicfight.client.renderer.patched.entity.PatchedLivingEntityRenderer;
import yesman.epicfight.client.renderer.patched.layer.PatchedLayer;
import yesman.epicfight.client.renderer.patched.layer.WearableItemLayer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Glow of the 3D Behemoth armour when Epic Fight draws the entity (players, first person, and every mob Epic Fight
 * animates).
 *
 * <p>Epic Fight turns our armour model into an animated mesh and draws it in one normally lit pass; our vanilla
 * {@link BehemothArmorGlowLayer} would be drawn with the vanilla (unanimated) pose, giving glowing crystals that do
 * not follow the body. So we give Epic Fight a layer of its own in place of BehemothArmorGlowLayer: it draws the very
 * mesh Epic Fight baked from our armour, with the same animated pose, a second time with the glow texture, full-bright
 * and additive.
 *
 * <p>Client only, and only loaded when Epic Fight is installed (see BehemothMoon).
 */
public final class EpicFightGlow {

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** Epic Fight's joints for the head, the chest, the right and left arms, the right and left thighs (its own VanillaModelTransformer). */
    private static final int[] OS = {9, 8, 11, 16, 1, 4};

    private EpicFightGlow() {
    }

    public static void register(IEventBus modBus) {
        // Epic Fight rebuilds its renderers on every resource reload and fires this event each time.
        modBus.addListener(EventPriority.NORMAL, false, PatchedRenderersEvent.Modify.class, EpicFightGlow::onModifyRenderers);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void onModifyRenderers(PatchedRenderersEvent.Modify event) {
        // v2.15.0: Epic Fight 20.15 looks the layers up in a global claim table too - the player renderers (one per
        // skin) are not always reachable through event.get(type), so claim ours for every renderer at once.
        try {
            java.lang.reflect.Method claim = PatchedLivingEntityRenderer.class.getMethod("claimLayer", Class.class, java.util.function.Supplier.class);
            final Glow shared = new Glow(false);
            java.util.function.Supplier<Object> supplier = () -> shared;
            claim.invoke(null, BehemothArmorGlowLayer.class, supplier);
            dev.behemothmoon.BehemothMoon.LOGGER.info("Behemoth Moon: armour glow claimed for every Epic Fight renderer");
        } catch (NoSuchMethodException older) {
            // Epic Fight before 20.15: the per-renderer registration below is enough
        } catch (Throwable t) {
            dev.behemothmoon.BehemothMoon.LOGGER.warn("Behemoth Moon: could not claim the Epic Fight glow layer ({})", t.toString());
        }
        for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES.getValues()) {
            try {
                PatchedEntityRenderer renderer = event.get(type);
                if (renderer instanceof PatchedLivingEntityRenderer living) {
                    living.addPatchedLayerAlways(BehemothArmorGlowLayer.class, new Glow(false));
                }
            } catch (RuntimeException ignored) {
                // not a renderer Epic Fight patched
            }
        }
        try {
            ClientEngine engine = ClientEngine.getInstance();
            FirstPersonRenderer firstPerson = engine == null || engine.renderEngine == null ? null : engine.renderEngine.getFirstPersonRenderer();
            if (firstPerson != null) {
                ((PatchedLivingEntityRenderer) firstPerson).addPatchedLayerAlways(BehemothArmorGlowLayer.class, new Glow(true));
            }
        } catch (RuntimeException ignored) {
            // no first-person renderer in this Epic Fight version
        }
    }

    private static final class Glow extends PatchedLayer<LivingEntity, LivingEntityPatch<LivingEntity>, EntityModel<LivingEntity>,
            RenderLayer<LivingEntity, EntityModel<LivingEntity>>> {
        private final boolean firstPersonRenderer;

        Glow(boolean firstPersonRenderer) {
            this.firstPersonRenderer = firstPersonRenderer;
        }

        @Override
        protected void renderLayer(LivingEntityPatch<LivingEntity> patch, LivingEntity entity,
                                   RenderLayer<LivingEntity, EntityModel<LivingEntity>> vanillaLayer, PoseStack pose,
                                   MultiBufferSource buffers, int light, OpenMatrix4f[] poses,
                                   float bob, float yRot, float xRot, float partialTicks) {
            if (entity.isInvisible()) {
                return;
            }
            try {
            Armature armature = patch.getArmature();
            if (entity instanceof net.minecraft.world.entity.player.Player && dev.behemothmoon.heritage.Specialites.tenue(entity) != null) {
                for (int i = 0; i < OS.length; i++) { // v2.38.2: the auras hang on the bones as Epic Fight moves them
                    dev.behemothmoon.client.Squelette.epicFight(entity, i, new org.joml.Matrix4f(pose.last().pose())
                            .mul(OpenMatrix4f.exportToMojangMatrix(poses[OS[i]])).mul(OpenMatrix4f.exportToMojangMatrix(armature.searchJointById(OS[i]).getToOrigin())));
                }
            }
            for (EquipmentSlot slot : SLOTS) {
                // Same pieces as Epic Fight's own armour layer: in first person, only the chest piece (the arms).
                if (this.firstPersonRenderer && (slot == EquipmentSlot.HEAD || patch.isFirstPerson() && slot != EquipmentSlot.CHEST)) {
                    continue;
                }
                net.minecraft.world.item.Item item = entity.getItemBySlot(slot).getItem();
                // v2.14.0: the armours of Behemoon too (selenite, lunar silver, sanguinite, heliorite) - without this,
                // under Epic Fight they had no light at all
                if (item instanceof dev.behemothmoon.item.MoonArmorItem moon && moon.getEquipmentSlot() == slot) {
                    SkinnedMesh mesh = cached(moon, slot);
                    if (!loggedMoon) {
                        loggedMoon = true;
                        dev.behemothmoon.BehemothMoon.LOGGER.info("Behemoth Moon: Epic Fight glow layer active ({} mesh {})", slot, mesh != null ? "found" : "missing");
                    }
                    if (mesh != null) {
                        float breath = 0.82F + 0.18F * net.minecraft.util.Mth.sin((entity.tickCount + partialTicks) * 0.07F);
                        mesh.draw(pose, buffers, dev.behemothmoon.client.ArmorGlowType.of(new net.minecraft.resources.ResourceLocation(moon.glow(slot))),
                                LightTexture.FULL_BRIGHT, breath, breath, breath, 1.0F, OverlayTexture.NO_OVERLAY, armature, poses);
                    }
                    continue;
                }
                if (!(item instanceof BehemothArmorItem armor) || armor.getEquipmentSlot() != slot) {
                    continue;
                }
                // The mesh Epic Fight baked from our armour model (cached by its armour layer, drawn just before us).
                SkinnedMesh mesh = cached(armor, slot);
                if (mesh == null) {
                    continue;
                }
                mesh.draw(pose, buffers, BehemothArmorGlowLayer.glowType(slot), LightTexture.FULL_BRIGHT,
                        1.0F, 1.0F, 1.0F, 1.0F, OverlayTexture.NO_OVERLAY, armature, poses);
            }
            } catch (LinkageError e) {
                // an Epic Fight we don't know: never crash the game for a glow
            }
        }
    }

    /** v2.15.0: Epic Fight 20.15 changed getCachedModel(Item) into getCachedModel(Item, EquipmentSlot) - resolve whichever exists. */
    private static boolean loggedMoon;
    private static java.lang.reflect.Method cacheMethod;
    private static boolean cacheTwoArgs;
    private static boolean cacheBroken;

    static SkinnedMesh cached(net.minecraft.world.item.Item item, EquipmentSlot slot) {
        if (cacheBroken) {
            return null;
        }
        try {
            if (cacheMethod == null) {
                try {
                    cacheMethod = WearableItemLayer.class.getMethod("getCachedModel", net.minecraft.world.item.Item.class, EquipmentSlot.class);
                    cacheTwoArgs = true;
                } catch (NoSuchMethodException e) {
                    cacheMethod = WearableItemLayer.class.getMethod("getCachedModel", net.minecraft.world.item.Item.class);
                    cacheTwoArgs = false;
                }
            }
            Object mesh = cacheTwoArgs ? cacheMethod.invoke(null, item, slot) : cacheMethod.invoke(null, item);
            return mesh instanceof SkinnedMesh skinned ? skinned : null;
        } catch (Throwable t) {
            cacheBroken = true;
            dev.behemothmoon.BehemothMoon.LOGGER.warn("Behemoth Moon: Epic Fight armour glow disabled ({})", t.toString());
            return null;
        }
    }
}
