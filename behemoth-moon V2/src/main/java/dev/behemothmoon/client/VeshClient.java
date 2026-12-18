package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.gear.VeshGear;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.ShieldModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * v2.31.0 - the Drake de Vesh's gear on the client: the shield drawn with its own texture and its glowing boss and
 * veins, the elytra's membranes on the back (with their glow), the shield's "blocking" pose, and the wing beat (jump
 * pressed while gliding with the Vesh elytra).
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class VeshClient {

    static final ResourceLocation SHIELD = BehemothMoon.id("textures/entity/vesh_shield.png");
    static final ResourceLocation SHIELD_GLOW = BehemothMoon.id("textures/entity/vesh_shield_glow.png");
    static final ResourceLocation WINGS = BehemothMoon.id("textures/entity/vesh_wings.png");
    static final ResourceLocation WINGS_GLOW = BehemothMoon.id("textures/entity/vesh_wings_glow.png");
    /** v2.32.0 - the wings' own model layer, and when each entity last beat its wings (client game time). */
    public static final net.minecraft.client.model.geom.ModelLayerLocation WINGS_LAYER = new net.minecraft.client.model.geom.ModelLayerLocation(BehemothMoon.id("vesh_wings"), "main");
    static final java.util.Map<Integer, Long> FLAPS = new java.util.HashMap<>();
    private static ShieldRenderer shield;
    private static boolean jumpWasDown;

    private VeshClient() {
    }

    public static BlockEntityWithoutLevelRenderer shieldRenderer() {
        if (shield == null) {
            Minecraft mc = Minecraft.getInstance();
            shield = new ShieldRenderer(mc.getEntityModels());
        }
        return shield;
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> ItemProperties.register(VeshGear.SHIELD.get(), new ResourceLocation("blocking"),
                (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F));
        // v2.31.0 - the biome rods' cast sprite (the vanilla property, for these rods)
        e.enqueueWork(() -> {
            for (var rod : dev.behemothmoon.farm.BiomeRod.ITEMS.getEntries()) {
                ItemProperties.register(rod.get(), new ResourceLocation("cast"), (stack, level, entity, seed) -> {
                    if (!(entity instanceof net.minecraft.world.entity.player.Player p) || p.fishing == null) {
                        return 0.0F;
                    }
                    boolean main = entity.getMainHandItem() == stack;
                    boolean off = entity.getOffhandItem() == stack && !(entity.getMainHandItem().getItem() instanceof net.minecraft.world.item.FishingRodItem);
                    return main || off ? 1.0F : 0.0F;
                });
            }
        });
        MinecraftForge.EVENT_BUS.addListener(VeshClient::clientTick);
    }

    @SubscribeEvent
    public static void layerDefs(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(WINGS_LAYER, dev.behemothmoon.client.model.VeshWingsLayers::create);
    }

    /** A wing beat seen (the server tells every player around). */
    public static void flapped(int entityId) {
        var mc = Minecraft.getInstance();
        if (mc.level != null) {
            FLAPS.put(entityId, mc.level.getGameTime());
            var en = mc.level.getEntity(entityId);
            var wing = fr.behemoon.syrkha.SyrkhaModule.SOUNDS.get("wing");
            if (en != null && wing != null && en != mc.player) {
                mc.level.playLocalSound(en.getX(), en.getY(), en.getZ(), wing.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.7F, 1.35F, false);
            }
        }
    }

    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void layers(EntityRenderersEvent.AddLayers e) {
        for (String skin : e.getSkins()) {
            LivingEntityRenderer r = e.getSkin(skin);
            if (r != null) {
                r.addLayer(new Wings(r, e.getEntityModels()));
            }
        }
        LivingEntityRenderer stand = e.getRenderer(EntityType.ARMOR_STAND);
        if (stand != null) {
            stand.addLayer(new Wings(stand, e.getEntityModels()));
        }
    }

    /** The wing beat: jump pressed (not held) while gliding with the Vesh elytra; the server decides. */
    static void clientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        boolean down = mc.options.keyJump.isDown();
        if (p != null && down && !jumpWasDown && mc.screen == null && p.isFallFlying() && p.getItemBySlot(EquipmentSlot.CHEST).is(VeshGear.ELYTRA.get())
                && !p.getCooldowns().isOnCooldown(VeshGear.ELYTRA.get())) {
            dev.behemothmoon.network.BMNetwork.veshFlap();
        }
        jumpWasDown = down;
    }

    static final class ShieldRenderer extends BlockEntityWithoutLevelRenderer {
        private final ShieldModel model;

        ShieldRenderer(EntityModelSet models) {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), models);
            model = new ShieldModel(models.bakeLayer(ModelLayers.SHIELD));
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            ps.pushPose();
            ps.scale(1.0F, -1.0F, -1.0F);
            var vc = ItemRenderer.getFoilBufferDirect(buffers, model.renderType(SHIELD), true, stack.hasFoil());
            model.handle().render(ps, vc, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
            model.plate().render(ps, vc, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
            var glow = buffers.getBuffer(RenderType.eyes(SHIELD_GLOW));
            model.plate().render(ps, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            ps.popPose();
        }
    }

    static final class Wings<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
        private final dev.behemothmoon.client.model.VeshWingsModel<T> model;

        Wings(RenderLayerParent<T, M> parent, EntityModelSet models) {
            super(parent);
            model = new dev.behemothmoon.client.model.VeshWingsModel<>(models.bakeLayer(WINGS_LAYER));
        }

        @Override
        public void render(PoseStack ps, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount, float pt,
                           float age, float yaw, float pitch) {
            ItemStack s = entity.getItemBySlot(EquipmentSlot.CHEST);
            if (!s.is(VeshGear.ELYTRA.get()) || entity.isInvisible()) {
                return;
            }
            // spread while gliding (8 ticks to open), one beat over 12 ticks after a wing beat
            model.spread = entity.isFallFlying() ? Math.min(1.0F, (entity.getFallFlyingTicks() + pt) / 8.0F) : 0.0F;
            Long at = FLAPS.get(entity.getId());
            float since = at == null ? 99 : (entity.level().getGameTime() - at) + pt;
            // an armour stand named "deploy" or "beat" shows the wings open, or beating (for screenshots and display)
            if (entity instanceof net.minecraft.world.entity.decoration.ArmorStand && entity.hasCustomName()) {
                String n = entity.getCustomName().getString();
                if (n.equals("deploy") || n.equals("beat")) {
                    model.spread = 1.0F;
                }
                if (n.equals("beat")) {
                    since = (age % 24);
                }
            }
            model.flap = since < 12 ? since / 12.0F : -1;
            ps.pushPose();
            if (getParentModel() instanceof net.minecraft.client.model.HumanoidModel<?> h) {
                h.body.translateAndRotate(ps); // follows the body (crouching, swimming)
            }
            ps.translate(0.0F, 0.0F, 0.0F);
            model.setupAnim(entity, limbSwing, limbSwingAmount, age, yaw, pitch);
            var vc = ItemRenderer.getArmorFoilBuffer(buffers, RenderType.armorCutoutNoCull(WINGS), false, s.hasFoil());
            model.renderToBuffer(ps, vc, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            model.renderToBuffer(ps, buffers.getBuffer(RenderType.eyes(WINGS_GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            ps.popPose();
        }
    }
}
