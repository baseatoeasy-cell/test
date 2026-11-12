package dev.lunardynasty.client.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lunardynasty.LunarDynasty;
import dev.lunardynasty.client.SamuraiGlowLayer;
import dev.lunardynasty.item.SamuraiArmorItem;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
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
 * Glow of the samurai armor (crystals, eyes) when Epic Fight draws the player.
 *
 * <p>Epic Fight turns our armor models into animated meshes and draws them in a single, normally lit pass, and it
 * does not run vanilla layers such as {@link SamuraiGlowLayer} on its animated player. So we give Epic Fight a layer
 * of its own for SamuraiGlowLayer: it draws the very mesh Epic Fight baked from our armor, with the same animated
 * pose, a second time with the glow mask, full-bright and additive.
 *
 * <p>Client only, and only loaded when Epic Fight is installed (see {@link LunarDynasty}).
 */
public final class EpicFightGlow {
    private EpicFightGlow() {
    }

    public static void register(IEventBus modBus) {
        // Epic Fight rebuilds its renderers on every resource reload and fires this event each time.
        modBus.addListener(EventPriority.NORMAL, false, PatchedRenderersEvent.Modify.class, EpicFightGlow::onModifyRenderers);
    }

    @SuppressWarnings("rawtypes")
    private static void onModifyRenderers(PatchedRenderersEvent.Modify event) {
        PatchedEntityRenderer player = event.get(EntityType.PLAYER);
        if (player instanceof PatchedLivingEntityRenderer living) {
            add(living, false);
        } else {
            LunarDynasty.LOGGER.warn("Epic Fight player renderer not found: the samurai armor will not glow on players");
        }
        ClientEngine engine = ClientEngine.getInstance();
        FirstPersonRenderer firstPerson = engine == null || engine.renderEngine == null ? null : engine.renderEngine.getFirstPersonRenderer();
        if (firstPerson != null) {
            add(firstPerson, true);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void add(PatchedLivingEntityRenderer renderer, boolean firstPerson) {
        renderer.addPatchedLayerAlways(SamuraiGlowLayer.class, new Glow(firstPerson));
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
            Armature armature = patch.getArmature();
            for (EquipmentSlot slot : SamuraiGlowLayer.SLOTS) {
                // Same pieces as Epic Fight's own armor layer: in first person, only the chest piece (the arms).
                if (firstPersonRenderer && (slot == EquipmentSlot.HEAD || patch.isFirstPerson() && slot != EquipmentSlot.CHEST)) {
                    continue;
                }
                if (!(entity.getItemBySlot(slot).getItem() instanceof SamuraiArmorItem armor)) {
                    continue;
                }
                // The mesh Epic Fight baked from our armor model (cached by its armor layer, drawn just before us).
                SkinnedMesh mesh = WearableItemLayer.getCachedModel(armor);
                if (mesh == null) {
                    continue;
                }
                float k = SamuraiGlowLayer.strength(armor.theme());
                mesh.draw(pose, buffers, SamuraiGlowLayer.glowType(armor.theme()), SamuraiGlowLayer.FULL_BRIGHT,
                        k, k, k, 1.0F, OverlayTexture.NO_OVERLAY, armature, poses);
            }
        }
    }
}
