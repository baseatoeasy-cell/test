package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.legion.Baliste;
import dev.behemothmoon.network.BMNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** v2.36.0 - the ballista's moving parts (tools/v236/baliste.py), its bolt in flight, the gunner's key. */
public final class BalisteRenderer implements BlockEntityRenderer<Baliste.Affut> {
    private static final String[] PARTS = {"fourche", "fut", "treuil", "bras", "corde", "carreau", "griffe"};

    public BalisteRenderer(BlockEntityRendererProvider.Context c) {
    }

    private static ResourceLocation part(String n) {
        return BehemothMoon.id("block/legion/baliste_" + n);
    }

    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Models {
        @SubscribeEvent
        public static void models(ModelEvent.RegisterAdditional e) {
            for (String p : PARTS) {
                e.register(part(p));
            }
        }
    }

    /**
     * v2.36.1 (Alexandre, 23/12: "j'arrive pas à tirer") - the shot is read from the mouse itself, before the game or a combat mod
     * makes a blow of it; either button shoots, held down it shoots again as soon as the winch is drawn. What to press, the
     * arrows left and the winch are written on the screen for as long as one serves it.
     */
    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
    public static final class Keys {
        private static boolean held;
        private static long asked;

        private static Baliste.Affut mine() {
            Minecraft mc = Minecraft.getInstance();
            return mc.player != null && mc.player.getVehicle() instanceof Baliste.Poste s ? s.affut() : null;
        }

        private static void shoot() {
            Minecraft mc = Minecraft.getInstance();
            Baliste.Affut a = mine();
            if (a != null && mc.level != null && (a.ready() || !held) && mc.level.getGameTime() - asked > 4) {
                asked = mc.level.getGameTime();
                BMNetwork.CHANNEL.sendToServer(new Baliste.Feu());
            }
        }

        @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
        public static void mouse(InputEvent.MouseButton.Pre e) {
            Minecraft mc = Minecraft.getInstance();
            boolean ours = mc.options.keyAttack.matchesMouse(e.getButton()) || mc.options.keyUse.matchesMouse(e.getButton());
            if (!ours) {
                return;
            }
            if (e.getAction() == 0) {
                held = false;
            } else if (mc.screen == null && mine() != null) {
                shoot();
                held = true;
                e.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void board(InputEvent.Key e) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options.keyAttack.matches(e.getKey(), e.getScanCode()) || mc.options.keyUse.matches(e.getKey(), e.getScanCode())) {
                if (e.getAction() == 1 && mc.screen == null && mine() != null) {
                    shoot();
                    held = true;
                } else if (e.getAction() == 0) {
                    held = false;
                }
            }
        }

        /** (Nothing else may come of the two buttons while one serves it.) */
        @SubscribeEvent
        public static void key(InputEvent.InteractionKeyMappingTriggered e) {
            if (mine() != null) {
                e.setCanceled(true);
                e.setSwingHand(false);
                if (e.isAttack()) {
                    shoot();
                }
            }
        }

        @SubscribeEvent
        public static void tick(net.minecraftforge.event.TickEvent.ClientTickEvent e) {
            if (e.phase == net.minecraftforge.event.TickEvent.Phase.END && held) {
                if (mine() == null || Minecraft.getInstance().screen != null) {
                    held = false;
                } else if (mine().ready()) {
                    shoot();
                }
            }
        }
    }

    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Mire {
        @SubscribeEvent
        public static void overlays(net.minecraftforge.client.event.RegisterGuiOverlaysEvent e) {
            e.registerAbove(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.CROSSHAIR.id(), "baliste", Mire::draw);
        }

        private static void draw(net.minecraftforge.client.gui.overlay.ForgeGui gui, net.minecraft.client.gui.GuiGraphics g, float partial, int width, int height) {
            Minecraft mc = Minecraft.getInstance();
            Baliste.Affut a = Keys.mine();
            if (a == null || mc.options.hideGui) {
                return;
            }
            float k = a.drawn(partial);
            int x = width / 2, y = height / 2 + 14;
            g.fill(x - 32, y - 1, x + 32, y + 4, 0xB0140A0A);
            g.fill(x - 31, y, x - 31 + (int) (62 * k), y + 3, k >= 1 ? 0xFFE9B45A : 0xFFA03030);
            int n = 0;
            for (var s : mc.player.getInventory().items) {
                n += s.is(net.minecraft.tags.ItemTags.ARROWS) ? s.getCount() : 0;
            }
            var off = mc.player.getOffhandItem();
            n += off.is(net.minecraft.tags.ItemTags.ARROWS) ? off.getCount() : 0;
            boolean free = mc.player.getAbilities().instabuild;
            var line = net.minecraft.network.chat.Component.translatable("behemothmoon.baliste.aide");
            var ammo = !free && n == 0 ? net.minecraft.network.chat.Component.translatable("behemothmoon.baliste.vide")
                    : net.minecraft.network.chat.Component.translatable("behemothmoon.baliste.fleches", free ? "∞" : String.valueOf(n));
            int w = Math.max(mc.font.width(line), mc.font.width(ammo)) / 2 + 6;
            int down = height - 100; // (clear of what one aims at)
            g.fill(x - w, down, x + w, down + 24, 0x90100808);
            g.drawCenteredString(mc.font, line, x, down + 3, 0xFFF4E3C0);
            g.drawCenteredString(mc.font, ammo, x, down + 13, !free && n == 0 ? 0xFFFF6A5A : 0xFFE9B45A);
        }
    }

    static void piece(String n, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(ps.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), Blocks.STONE.defaultBlockState(), mc.getModelManager().getModel(part(n)),
                1, 1, 1, light, overlay, net.minecraftforge.client.model.data.ModelData.EMPTY, RenderType.cutout());
    }

    private static final float P = 1 / 16.0F;

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public boolean shouldRenderOffScreen(Baliste.Affut a) {
        return true;
    }

    @Override
    public void render(Baliste.Affut a, float partial, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        if (a.getLevel() == null) {
            return;
        }
        light = net.minecraft.client.renderer.LevelRenderer.getLightColor(a.getLevel(), a.getBlockPos().above());
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-(a.facing() + a.yawNow(partial))));
        ps.translate(-0.5, 0, -0.5);
        piece("fourche", ps, buffers, light, overlay);
        ps.translate(0.5, 20 * P, 0.5);
        ps.mulPose(Axis.XP.rotationDegrees(a.pitchNow(partial)));
        ps.translate(-0.5, -20 * P, -0.5);
        piece("fut", ps, buffers, light, overlay);
        float since = a.getLevel().getGameTime() - a.shot + partial, k = a.drawn(partial);
        // the winch turns while it draws
        ps.pushPose();
        ps.translate(0.5, 19.3 * P, -10.3 * P);
        ps.mulPose(Axis.XP.rotationDegrees(k < 1 ? -k * 1080 : 0));
        ps.translate(-0.5, -19.3 * P, 10.3 * P);
        piece("treuil", ps, buffers, light, overlay);
        ps.popPose();
        // the arms: thrown forward by the shot, quivering, then drawn back
        float bend = -16 + 50 * k + (k == 0 ? (float) (-9 * Math.exp(-since * 0.5) * Math.cos(since * 2.4)) : 0);
        float nut = Mth.lerp(k, 21.5F, 0.6F);
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose();
            float px = s < 0 ? 2.1F : 13.9F;
            ps.translate(px * P, 0, 21 * P);
            if (s > 0) {
                ps.mulPose(Axis.YP.rotationDegrees(180));
            }
            ps.mulPose(Axis.YP.rotationDegrees(s < 0 ? bend : -bend));
            ps.translate(-2.1F * P, 0, -21 * P);
            piece("bras", ps, buffers, light, overlay);
            ps.popPose();
            // the rope, from the arm's end to the claw
            double r = Math.toRadians(bend);
            Vec3 tip = new Vec3(8 + s * (5.9 + 13.6 * Math.cos(r)), 21, 21 - 13.6 * Math.sin(r));
            rope(ps, buffers, light, overlay, tip, new Vec3(8 + s * 0.4, 22.6, nut));
        }
        if (k > 0) {
            ps.pushPose();
            ps.translate(0, 0, (nut - 0.6F) * P);
            piece("griffe", ps, buffers, light, overlay);
            ps.popPose();
        }
        if (k > 0.86F) {
            ps.pushPose();
            ps.translate(0, 14.9 * P, 9.6 * P);
            piece("carreau", ps, buffers, light, overlay);
            ps.popPose();
        }
        ps.popPose();
    }

    private static void rope(PoseStack ps, MultiBufferSource buffers, int light, int overlay, Vec3 a, Vec3 b) {
        Vec3 v = b.subtract(a);
        ps.pushPose();
        ps.translate(a.x * P, a.y * P, a.z * P);
        ps.mulPose(Axis.YP.rotation((float) Mth.atan2(v.x, v.z)));
        ps.mulPose(Axis.XP.rotation((float) -Mth.atan2(v.y, v.horizontalDistance())));
        ps.scale(1, 1, (float) (v.length() / 16));
        ps.translate(-0.5, -0.5, 0);
        piece("corde", ps, buffers, light, overlay);
        ps.popPose();
    }

    /** The bolt in flight, and planted where it struck. */
    public static final class Flight extends EntityRenderer<Baliste.Carreau> {
        public Flight(EntityRendererProvider.Context c) {
            super(c);
        }

        @Override
        public void render(Baliste.Carreau b, float yaw, float partial, PoseStack ps, MultiBufferSource buffers, int light) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partial, b.yRotO, b.getYRot())));
            ps.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partial, b.xRotO, b.getXRot())));
            float shake = b.shakeTime - partial;
            if (shake > 0) {
                ps.mulPose(Axis.XP.rotationDegrees(-Mth.sin(shake * 3) * shake));
            }
            ps.translate(-0.5, -0.5, -20 * P);
            piece("carreau", ps, buffers, light, OverlayTexture.NO_OVERLAY);
            ps.popPose();
            super.render(b, yaw, partial, ps, buffers, light);
        }

        @SuppressWarnings("deprecation")
        @Override
        public ResourceLocation getTextureLocation(Baliste.Carreau b) {
            return TextureAtlas.LOCATION_BLOCKS;
        }
    }
}
