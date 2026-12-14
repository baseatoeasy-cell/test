package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.behemothmoon.camp.RegionAnvil;
import dev.behemothmoon.camp.RegionFire;
import dev.behemothmoon.camp.TemperPress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.model.data.ModelData;

/**
 * v2.29.0 - the end-game workshops' client side: what lies on the regional fires, the regional anvils' screen (its free
 * renaming, its reset, its tempering, no "Too Expensive" at the Heliorite anvil), the tempering press's screen and its
 * screw coming down.
 */
public final class CampRenderers {

    private CampRenderers() {
    }

    /** The regional anvils' menu is an AnvilMenu: its screen is registered under that type. */
    @SuppressWarnings("unchecked")
    public static void registerAnvilScreen() {
        net.minecraft.client.gui.screens.MenuScreens.<net.minecraft.world.inventory.AnvilMenu, AnvilScreen>register(
                (net.minecraft.world.inventory.MenuType<net.minecraft.world.inventory.AnvilMenu>) (net.minecraft.world.inventory.MenuType<?>) dev.behemothmoon.registry.CampFarm.ENCLUME_MENU.get(),
                (m, inv, t) -> new AnvilScreenR((RegionAnvil.Menu) m, inv, t));
    }

    /** Every food on a regional fire, lying on the logs around the flames, as on a campfire. */
    public static class FireRenderer implements BlockEntityRenderer<RegionFire.FireEntity> {
        public FireRenderer(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(RegionFire.FireEntity be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            var mc = Minecraft.getInstance();
            int n = be.region().places;
            Direction facing = be.getBlockState().getValue(RegionFire.FireBlock.FACING);
            for (int i = 0; i < n; i++) {
                ItemStack s = be.items.get(i);
                if (s.isEmpty()) {
                    continue;
                }
                double a = Math.toRadians(-facing.toYRot() + i * 360.0 / n + 22.5);
                ps.pushPose();
                ps.translate(0.5 + Math.sin(a) * 0.33, 0.46, 0.5 + Math.cos(a) * 0.33);
                ps.mulPose(Axis.YP.rotation((float) a));
                ps.mulPose(Axis.XP.rotationDegrees(90.0F));
                ps.scale(0.32F, 0.32F, 0.32F);
                mc.getItemRenderer().renderStatic(s, ItemDisplayContext.FIXED, light, overlay, ps, buffers, be.getLevel(), (int) be.getBlockPos().asLong() + i);
                ps.popPose();
            }
        }
    }

    /** The anvil's own screen: the vanilla one, telling the region's actions; the Heliorite anvil has no cap. */
    public static class AnvilScreenR extends AnvilScreen {
        private final RegionAnvil.Menu m;

        public AnvilScreenR(RegionAnvil.Menu menu, Inventory inv, Component title) {
            super(menu, inv, title);
            this.m = menu;
        }

        @Override
        protected void renderLabels(GuiGraphics g, int mx, int my) {
            g.drawString(font, title, titleLabelX, titleLabelY, 0x404040, false);
            g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
            int cost = m.getCost();
            boolean has = m.getSlot(2).hasItem();
            Component c = null;
            int color = 0x80FF20;
            if (has && m.action == 1) {
                c = Component.translatable("behemothmoon.enclume.gratuit");
            } else if (has && cost > 0) {
                boolean creative = minecraft.player.getAbilities().instabuild;
                if (cost >= 40 && m.kind != RegionAnvil.Kind.HELIORITE && !creative) {
                    c = Component.translatable("container.repair.expensive");
                    color = 0xFF6060;
                } else {
                    String key = m.action == 2 ? "behemothmoon.enclume.remise" : m.action == 3 ? "behemothmoon.enclume.trempe" : "container.repair.cost";
                    c = Component.translatable(key, cost);
                    if (!m.getSlot(2).mayPickup(minecraft.player)) {
                        color = 0xFF6060;
                    }
                }
            }
            if (c != null) {
                int x = imageWidth - 8 - font.width(c) - 2;
                g.fill(x - 2, 67, imageWidth - 8, 79, 0x4F000000);
                g.drawString(font, c, x, 69, color);
            }
        }
    }

    public static class PressScreen extends AbstractContainerScreen<TemperPress.PressMenu> {
        private static final ResourceLocation TEXTURE = new ResourceLocation("behemothmoon", "textures/gui/presse_trempe.png");

        public PressScreen(TemperPress.PressMenu menu, Inventory inv, Component title) {
            super(menu, inv, title);
            imageWidth = 176;
            imageHeight = 166;
            inventoryLabelY = imageHeight - 94;
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float pt) {
            renderBackground(g);
            super.render(g, mx, my, pt);
            renderTooltip(g, mx, my);
            int x = leftPos, y = topPos;
            if (menu.getCarried().isEmpty() && mx >= x + 96 && mx < x + 116 && my >= y + 54 && my < y + 70) {
                g.renderTooltip(font, Component.translatable(menu.hot() ? "behemothmoon.presse.chaude" : "behemothmoon.presse.froide"), mx, my);
            }
        }

        @Override
        protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
            int x = leftPos, y = topPos;
            g.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight);
            if (menu.hot()) {
                g.blit(TEXTURE, x + 99, y + 56, 176, 0, 14, 14);
            }
            int w = Math.round(24 * Mth.clamp(menu.progress(), 0, 1));
            if (w > 0) {
                g.blit(TEXTURE, x + 92, y + 35, 176, 14, w, 17);
            }
        }
    }

    /** The press's screw, its bar and its head, coming down on the plate at the end of a cycle. */
    public static class PressRenderer implements BlockEntityRenderer<TemperPress.PressEntity> {
        public static final ResourceLocation SCREW = new ResourceLocation("behemothmoon", "block/presse_trempe_vis");

        public PressRenderer(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(TemperPress.PressEntity be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            var mc = Minecraft.getInstance();
            Direction facing = be.getBlockState().getValue(TemperPress.PressBlock.FACING);
            float s = Mth.lerp(pt, be.strokeO, be.stroke);
            ps.pushPose();
            ps.translate(0.5, 0.0, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(-facing.toYRot() + 180.0F + s * 90.0F));
            ps.translate(-0.5, -s * 4.0 / 16.0, -0.5);
            BakedModel screw = mc.getModelManager().getModel(SCREW);
            VertexConsumer vc = buffers.getBuffer(RenderType.cutout());
            mc.getBlockRenderer().getModelRenderer().renderModel(ps.last(), vc, be.getBlockState(), screw, 1.0F, 1.0F, 1.0F, light, overlay, ModelData.EMPTY, RenderType.cutout());
            ps.popPose();
        }
    }

    // ---------------------------------------------------------------- lot 2

    /** The mist lighthouse's beam, from its crescent up, in its glass's colour, while it is lit. */
    public static class LighthouseRenderer implements BlockEntityRenderer<dev.behemothmoon.camp.Lighthouse.LighthouseEntity> {
        public LighthouseRenderer(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(dev.behemothmoon.camp.Lighthouse.LighthouseEntity be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            if (!be.getBlockState().getValue(dev.behemothmoon.camp.Lighthouse.LighthouseBlock.LIT) || be.getLevel() == null) {
                return;
            }
            net.minecraft.client.renderer.blockentity.BeaconRenderer.renderBeaconBeam(ps, buffers, net.minecraft.client.renderer.blockentity.BeaconRenderer.BEAM_LOCATION,
                    pt, 1.0F, be.getLevel().getGameTime(), 2, 320, be.beam(), 0.12F, 0.18F);
        }

        @Override
        public boolean shouldRenderOffScreen(dev.behemothmoon.camp.Lighthouse.LighthouseEntity be) {
            return true;
        }

        @Override
        public int getViewDistance() {
            return 256;
        }
    }

    /** The drying rack: on each of its three cords, the piece that really hangs there, swaying a little. */
    public static class RackRenderer implements BlockEntityRenderer<dev.behemothmoon.camp.Sechoir.RackEntity> {
        public RackRenderer(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(dev.behemothmoon.camp.Sechoir.RackEntity be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            var mc = Minecraft.getInstance();
            Direction facing = be.getBlockState().getValue(dev.behemothmoon.camp.Sechoir.RackBlock.FACING);
            float t = (be.getLevel() == null ? 0 : be.getLevel().getGameTime()) + pt;
            ps.pushPose();
            ps.translate(0.5, 0.0, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(-facing.toYRot() + 180.0F));
            ps.translate(-0.5, 0.0, -0.5);
            for (int i = 0; i < dev.behemothmoon.camp.Sechoir.HOOKS; i++) {
                ItemStack s = be.hooks.get(i);
                if (s.isEmpty()) {
                    continue;
                }
                ps.pushPose();
                ps.translate((4.75 + i * 3.0) / 16.0, 11.0 / 16.0, 8.0 / 16.0);
                ps.mulPose(Axis.ZP.rotationDegrees((float) Math.sin(t * 0.05 + i * 1.7) * 4.0F));
                ps.translate(0.0, -2.6 / 16.0, 0.0);
                ps.mulPose(Axis.ZP.rotationDegrees(-90.0F)); // the fish hangs head down
                ps.scale(0.42F, 0.42F, 0.42F);
                mc.getItemRenderer().renderStatic(s, ItemDisplayContext.FIXED, light, overlay, ps, buffers, be.getLevel(), (int) be.getBlockPos().asLong() + i);
                ps.popPose();
            }
            ps.popPose();
        }
    }

    /** The seismograph's needle on its dial: back at rest, a little up for a golem asleep, swinging for one awake, hard over and trembling for one drilling. */
    public static class SeismographRenderer implements BlockEntityRenderer<dev.behemothmoon.camp.Seismograph.SeismographEntity> {
        public static final ResourceLocation NEEDLE = new ResourceLocation("behemothmoon", "block/sismographe_aiguille");

        public SeismographRenderer(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(dev.behemothmoon.camp.Seismograph.SeismographEntity be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            var mc = Minecraft.getInstance();
            var st = be.getBlockState();
            Direction facing = st.getValue(dev.behemothmoon.camp.Seismograph.SeismographBlock.FACING);
            int crystals = st.getValue(dev.behemothmoon.camp.Seismograph.CRISTAUX);
            int state = st.getValue(dev.behemothmoon.camp.Seismograph.ETAT);
            float t = (be.getLevel() == null ? 0 : be.getLevel().getGameTime()) + pt;
            float angle = crystals == 0 ? 70.0F : state == 0 ? 35.0F - crystals * 5.0F : state == 1 ? (float) Math.sin(t * 0.15) * 14.0F - crystals * 6.0F
                    : -55.0F + (float) Math.sin(t * 1.7) * 5.0F;
            ps.pushPose();
            ps.translate(0.5, 0.0, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(-facing.toYRot() + 180.0F));
            ps.translate(-0.5, 0.0, -0.5);
            ps.translate(8.0 / 16.0, 4.1 / 16.0, 0.0);
            ps.mulPose(Axis.ZP.rotationDegrees(angle));
            ps.translate(-8.0 / 16.0, -4.1 / 16.0, 0.0);
            BakedModel m = mc.getModelManager().getModel(NEEDLE);
            mc.getBlockRenderer().getModelRenderer().renderModel(ps.last(), buffers.getBuffer(RenderType.cutout()), st, m, 1.0F, 1.0F, 1.0F,
                    net.minecraft.client.renderer.LightTexture.FULL_BRIGHT, overlay, ModelData.EMPTY, RenderType.cutout());
            ps.popPose();
        }
    }

    /** The loom: the moult cloth folded on its bench, the special material laid by it. */
    public static class LoomRenderer implements BlockEntityRenderer<dev.behemothmoon.camp.Loom.LoomEntity> {
        public LoomRenderer(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(dev.behemothmoon.camp.Loom.LoomEntity be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            var mc = Minecraft.getInstance();
            Direction facing = be.getBlockState().getValue(dev.behemothmoon.camp.Loom.LoomBlock.FACING);
            ps.pushPose();
            ps.translate(0.5, 0.0, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(-facing.toYRot() + 180.0F));
            ps.translate(-0.5, 0.0, -0.5);
            for (int i = 0; i < 2; i++) {
                ItemStack s = be.box.getItem(i);
                if (s.isEmpty()) {
                    continue;
                }
                ps.pushPose();
                ps.translate(i == 0 ? 5.5 / 16.0 : 10.5 / 16.0, 5.8 / 16.0, 8.0 / 16.0);
                ps.mulPose(Axis.XP.rotationDegrees(90.0F));
                ps.scale(0.3F, 0.3F, 0.3F);
                mc.getItemRenderer().renderStatic(s, ItemDisplayContext.FIXED, light, overlay, ps, buffers, be.getLevel(), (int) be.getBlockPos().asLong() + i);
                ps.popPose();
            }
            ps.popPose();
        }
    }

    @net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = dev.behemothmoon.BehemothMoon.MOD_ID, value = net.minecraftforge.api.distmarker.Dist.CLIENT)
    public static final class Ticks {
        private Ticks() {
        }

        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void tick(net.minecraftforge.event.TickEvent.ClientTickEvent e) {
            if (e.phase == net.minecraftforge.event.TickEvent.Phase.END) {
                boats(Minecraft.getInstance());
            }
        }
    }

    /** The lighthouse's boats: where the boat is driven, a quarter faster straight ahead on the water, once however many cover it. */
    public static void boats(Minecraft mc) {
        if (mc.player == null || mc.isPaused() || !(mc.player.getVehicle() instanceof net.minecraft.world.entity.vehicle.Boat b) || !b.isControlledByLocalInstance()
                || !mc.player.input.up || dev.behemothmoon.camp.Lighthouse.CLIENT.isEmpty()) {
            return;
        }
        boolean water = b.level().getFluidState(b.blockPosition()).is(net.minecraft.tags.FluidTags.WATER)
                || b.level().getFluidState(b.blockPosition().below()).is(net.minecraft.tags.FluidTags.WATER);
        if (!water || !dev.behemothmoon.camp.Lighthouse.covers(dev.behemothmoon.camp.Lighthouse.CLIENT, b.getX(), b.getY(), b.getZ())) {
            return;
        }
        // the boat's top speed on water is 0.40 a tick; a push after the move counts 0.9 x 10: 0.40 x 25 % / 9 makes the quarter
        float a = b.getYRot() * ((float) Math.PI / 180.0F);
        double push = 0.40 * 0.25 / 9.0;
        b.setDeltaMovement(b.getDeltaMovement().add(-Mth.sin(a) * push, 0.0, Mth.cos(a) * push));
    }
}
