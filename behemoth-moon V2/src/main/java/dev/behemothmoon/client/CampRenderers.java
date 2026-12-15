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
                ps.translate(0.5 + Math.sin(a) * 0.31, 0.505, 0.5 + Math.cos(a) * 0.31); // on the V3 logs (their tops at 7.8/16)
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


    // ---------------------------------------------------------------- v2.30.0: the V3 workshops' moving pieces (ChatGPT's models)

    static ResourceLocation piece(String name) {
        return new ResourceLocation("behemothmoon", "block/atelier3/pieces/" + name);
    }

    /** Every piece drawn by these renderers, registered with the models. */
    public static final java.util.List<ResourceLocation> PIECES = new java.util.ArrayList<>();

    static {
        for (String a : new String[]{"enclume_selenite", "enclume_argent_lunaire", "enclume_sanguinite", "enclume_eclipsite"}) {
            PIECES.add(piece(a + "_plateau"));
            if (!a.equals("enclume_eclipsite")) {
                PIECES.add(piece(a + "_plateau_usure1"));
                PIECES.add(piece(a + "_plateau_usure2"));
            }
        }
        for (String n : new String[]{"enclume_eclipsite_astre", "abreuvoir_eau", "sismographe_aiguille", "sismographe_signal0", "sismographe_signal1",
                "sismographe_signal2", "sechoir_prise0", "sechoir_prise1", "sechoir_prise2", "sechoir_sel", "presse_trempe_plaque", "presse_trempe_vis",
                "presse_trempe_piston", "presse_trempe_manivelle"}) {
            PIECES.add(piece(n));
        }
    }

    static void draw(PoseStack ps, MultiBufferSource buffers, net.minecraft.world.level.block.state.BlockState st, ResourceLocation model,
                     float r, float g, float b, int light, int overlay) {
        var mc = Minecraft.getInstance();
        BakedModel m = mc.getModelManager().getModel(model);
        mc.getBlockRenderer().getModelRenderer().renderModel(ps.last(), buffers.getBuffer(RenderType.cutout()), st, m, r, g, b, light, overlay,
                ModelData.EMPTY, RenderType.cutout());
    }

    /** The block's turn as its blockstate gives it (y = 0 north, 90 east...), about the block's centre. */
    static void turn(PoseStack ps, float yDegrees) {
        ps.translate(0.5, 0.0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-yDegrees));
        ps.translate(-0.5, 0.0, -0.5);
    }

    static float y(Direction facing) {
        return switch (facing) {
            case EAST -> 90.0F;
            case SOUTH -> 180.0F;
            case WEST -> 270.0F;
            default -> 0.0F;
        };
    }

    /**
     * The regional anvils' top (and the Heliorite's star): the lunar silver one floats (+-0.12); at each operation the
     * top comes down 1.3 in 7 ticks and goes back up in 13; the Sanguinite's cracks flare at the blow; the star bobs +-0.1.
     */
    public static class AnvilRenderer implements BlockEntityRenderer<RegionAnvil.AnvilEntity> {
        public AnvilRenderer(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(RegionAnvil.AnvilEntity be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            var st = be.getBlockState();
            if (!(st.getBlock() instanceof RegionAnvil.AnvilBlock block)) {
                return;
            }
            float t = (be.getLevel() == null ? 0 : be.getLevel().getGameTime()) + pt;
            float since = t - be.strikeAt;
            float dip = since < 0 ? 0 : since < 7 ? -1.3F * since / 7.0F : since < 20 ? -1.3F * (1.0F - (since - 7.0F) / 13.0F) : 0.0F;
            String art = switch (block.kind) {
                case SELENITE -> "enclume_selenite";
                case ARGENT -> "enclume_argent_lunaire";
                case SANGUINITE -> "enclume_sanguinite";
                case HELIORITE -> "enclume_eclipsite";
            };
            int wear = st.getValue(RegionAnvil.USURE);
            float hover = block.kind == RegionAnvil.Kind.ARGENT ? (float) Math.sin(t * 0.08) * 0.12F : 0.0F;
            boolean flare = block.kind == RegionAnvil.Kind.SANGUINITE && since >= 0 && since < 12;
            ps.pushPose();
            // the horn along FACING: the blockstate turns the model by (east 0, south 90, west 180, north 270)
            turn(ps, switch (st.getValue(RegionAnvil.AnvilBlock.FACING)) {
                case SOUTH -> 90.0F;
                case WEST -> 180.0F;
                case NORTH -> 270.0F;
                default -> 0.0F;
            });
            ps.pushPose();
            ps.translate(0.0, (dip + hover) / 16.0, 0.0);
            draw(ps, buffers, st, piece(art + "_plateau" + (wear > 0 && block.kind != RegionAnvil.Kind.HELIORITE ? "_usure" + wear : "")),
                    1.0F, 1.0F, 1.0F, flare ? net.minecraft.client.renderer.LightTexture.FULL_BRIGHT : light, overlay);
            ps.popPose();
            if (block.kind == RegionAnvil.Kind.HELIORITE) {
                ps.translate(0.0, Math.sin(t * 0.05) * 0.1 / 16.0, 0.0);
                draw(ps, buffers, st, piece("enclume_eclipsite_astre"), 1.0F, 1.0F, 1.0F, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT, overlay);
            }
            ps.popPose();
        }
    }

    /** The trough's water: 0.2125 lower for each quarter of a bucket gone (3.4 from full to empty), not drawn when empty. */
    public static class TroughRenderer implements BlockEntityRenderer<dev.behemothmoon.camp.Trough.TroughEntity> {
        public TroughRenderer(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(dev.behemothmoon.camp.Trough.TroughEntity be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            if (be.quarters <= 0) {
                return;
            }
            var st = be.getBlockState();
            ps.pushPose();
            turn(ps, y(st.getValue(dev.behemothmoon.camp.Trough.TroughBlock.FACING)));
            ps.translate(0.0, -(dev.behemothmoon.camp.Trough.QUARTERS - be.quarters) * 0.2125 / 16.0, 0.0);
            draw(ps, buffers, st, piece("abreuvoir_eau"), 1.0F, 1.0F, 1.0F, light, overlay);
            ps.popPose();
        }
    }

    /**
     * The seismograph: its three columns lit from the left (seen from the front) at 48, 32 and 16 blocks, amber for a golem
     * asleep, red awake, white-hot and flickering drilling, dark otherwise; its needle at the left stop at rest, a little up
     * asleep, swinging awake, hard over to the right and trembling drilling (about the knob at 8, 1.6, 1.2).
     */
    public static class SeismographRenderer implements BlockEntityRenderer<dev.behemothmoon.camp.Seismograph.SeismographEntity> {
        public SeismographRenderer(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(dev.behemothmoon.camp.Seismograph.SeismographEntity be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            var st = be.getBlockState();
            int crystals = st.getValue(dev.behemothmoon.camp.Seismograph.CRISTAUX);
            int state = st.getValue(dev.behemothmoon.camp.Seismograph.ETAT);
            float t = (be.getLevel() == null ? 0 : be.getLevel().getGameTime()) + pt;
            ps.pushPose();
            turn(ps, y(st.getValue(dev.behemothmoon.camp.Seismograph.SeismographBlock.FACING)));
            for (int i = 0; i < 3; i++) {
                boolean on = i < crystals;
                float r = 0.32F, g = 0.26F, b = 0.26F;
                int l = light;
                if (on) {
                    l = net.minecraft.client.renderer.LightTexture.FULL_BRIGHT;
                    if (state == 0) {
                        r = 1.0F;
                        g = 0.72F;
                        b = 0.34F;
                    } else if (state == 1) {
                        r = 1.0F;
                        g = 1.0F;
                        b = 1.0F;
                    } else {
                        float f = 0.85F + 0.15F * (float) Math.sin(t * 1.3 + i);
                        r = f;
                        g = f;
                        b = f;
                    }
                }
                draw(ps, buffers, st, piece("sismographe_signal" + i), r, g, b, l, overlay);
            }
            // the needle (the model already leans 22.5 degrees): its total lean, + to the right seen from the front
            float lean = crystals == 0 ? -60.0F : state == 0 ? -30.0F + crystals * 5.0F : state == 1 ? (float) Math.sin(t * 0.15) * 14.0F + crystals * 6.0F
                    : 58.0F + (float) Math.sin(t * 1.7) * 4.0F;
            ps.translate(8.0 / 16.0, 1.6 / 16.0, 1.2 / 16.0);
            ps.mulPose(Axis.ZP.rotationDegrees(lean - 22.5F));
            ps.translate(-8.0 / 16.0, -1.6 / 16.0, -1.2 / 16.0);
            draw(ps, buffers, st, piece("sismographe_aiguille"), 1.0F, 1.0F, 1.0F, light, overlay);
            ps.popPose();
        }
    }

    /** The drying rack: a fish on each hook that holds something (darker as it dries), the salt tray when anything hangs. */
    public static class RackRenderer implements BlockEntityRenderer<dev.behemothmoon.camp.Sechoir.RackEntity> {
        public RackRenderer(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(dev.behemothmoon.camp.Sechoir.RackEntity be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            var st = be.getBlockState();
            float t = (be.getLevel() == null ? 0 : be.getLevel().getGameTime()) + pt;
            ps.pushPose();
            turn(ps, y(st.getValue(dev.behemothmoon.camp.Sechoir.RackBlock.FACING)));
            boolean any = false;
            for (int i = 0; i < dev.behemothmoon.camp.Sechoir.HOOKS; i++) {
                if (be.hooks.get(i).isEmpty()) {
                    continue;
                }
                any = true;
                float x = (i == 0 ? 11.25F : i == 1 ? 8.0F : 4.75F) / 16.0F;
                float tone = 1.0F - 0.3F * be.dried[i];
                ps.pushPose();
                ps.translate(x, 10.0 / 16.0, 0.5);
                ps.mulPose(Axis.ZP.rotationDegrees((float) Math.sin(t * 0.05 + i * 1.7) * 3.0F));
                ps.translate(-x, -10.0 / 16.0, -0.5);
                draw(ps, buffers, st, piece("sechoir_prise" + i), tone, tone * 0.97F, tone * 0.94F, light, overlay);
                ps.popPose();
            }
            if (any) {
                draw(ps, buffers, st, piece("sechoir_sel"), 1.0F, 1.0F, 1.0F, light, overlay);
            }
            ps.popPose();
        }
    }

    /**
     * The tempering press: its plate on the bed while a plate is pressed or waits; the screw and the piston down 2 together
     * at the end of each cycle, onto the plate, then back up; the crank turning about the block's centre while it works.
     */
    public static class PressRenderer implements BlockEntityRenderer<TemperPress.PressEntity> {
        public PressRenderer(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(TemperPress.PressEntity be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            var st = be.getBlockState();
            float s = Mth.lerp(pt, be.strokeO, be.stroke);
            float crank = Mth.lerp(pt, be.crankO, be.crank);
            ps.pushPose();
            turn(ps, y(st.getValue(TemperPress.PressBlock.FACING)));
            if (be.plate) {
                draw(ps, buffers, st, piece("presse_trempe_plaque"), 1.0F, 1.0F, 1.0F, be.hot ? net.minecraft.client.renderer.LightTexture.FULL_BRIGHT : light, overlay);
            }
            ps.pushPose();
            ps.translate(0.0, -s * 2.0 / 16.0, 0.0);
            draw(ps, buffers, st, piece("presse_trempe_vis"), 1.0F, 1.0F, 1.0F, light, overlay);
            draw(ps, buffers, st, piece("presse_trempe_piston"), 1.0F, 1.0F, 1.0F, light, overlay);
            ps.popPose();
            ps.translate(0.5, 0.0, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(crank));
            ps.translate(-0.5, 0.0, -0.5);
            draw(ps, buffers, st, piece("presse_trempe_manivelle"), 1.0F, 1.0F, 1.0F, light, overlay);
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
            ps.pushPose();
            ps.translate(0.0, 0.25, 0.0); // from the V3 roof's top (19.8/16)
            net.minecraft.client.renderer.blockentity.BeaconRenderer.renderBeaconBeam(ps, buffers, net.minecraft.client.renderer.blockentity.BeaconRenderer.BEAM_LOCATION,
                    pt, 1.0F, be.getLevel().getGameTime(), 1, 320, be.beam(), 0.12F, 0.18F);
            ps.popPose();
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
                ps.translate(i == 0 ? 5.0 / 16.0 : 11.0 / 16.0, 8.4 / 16.0, 9.0 / 16.0); // on the V3 loom's front beam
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
