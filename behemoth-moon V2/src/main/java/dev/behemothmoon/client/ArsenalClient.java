package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.arsenal.Arsenal;
import dev.behemothmoon.arsenal.Automate;
import dev.behemothmoon.arsenal.MarteauDore;
import dev.behemothmoon.client.glb.Glb;
import dev.behemothmoon.client.glb.GlbCreatureRenderer;
import dev.behemothmoon.client.glb.GlbModels;
import dev.behemothmoon.client.glb.GlbPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/** v2.48.0 - what the arsenal shows: the selenite automaton and its ray, the frame of the golden hammer. */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class ArsenalClient {

    private ArsenalClient() {
    }

    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Rendus {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(Arsenal.AUTOMATE.get(), Rendu::new);
        }
    }

    /** All that would break with the block he looks at. */
    @SubscribeEvent
    public static void cadre(RenderHighlightEvent.Block e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !(mc.player.getMainHandItem().getItem() instanceof MarteauDore)) {
            return;
        }
        Vec3 c = e.getCamera().getPosition();
        var v = e.getMultiBufferSource().getBuffer(RenderType.lines());
        for (BlockPos q : MarteauDore.avec(mc.player, e.getTarget().getBlockPos(), e.getTarget().getDirection())) {
            LevelRenderer.renderLineBox(e.getPoseStack(), v, new AABB(q).inflate(0.002).move(-c.x, -c.y, -c.z), 1.0F, 0.78F, 0.30F, 0.45F);
        }
    }

    public static final class Rendu extends EntityRenderer<Automate> {
        private GlbPose pose;
        private int corps = -1, tete, anneau, cristal, droit, gauche;
        /** Drawn since the start (the tests read it). */
        public static int dessines;

        Rendu(EntityRendererProvider.Context c) {
            super(c);
            shadowRadius = 0.4F;
        }

        @Override
        public ResourceLocation getTextureLocation(Automate a) {
            return HeritageClient.BLANC;
        }

        private static int os(Glb g, String nom) {
            for (int i = 0; i < g.nodes.size(); i++) {
                if (nom.equals(g.nodes.get(i).name)) {
                    return i;
                }
            }
            return -1;
        }

        @Override
        public void render(Automate a, float yaw, float partial, PoseStack ps, MultiBufferSource buffers, int light) {
            GlbModels.Loaded m = GlbModels.INSTANCE.get("automate_selenien");
            if (m == null) {
                return;
            }
            if (pose == null || pose.glb() != m.glb) {
                pose = new GlbPose(m.glb);
                corps = os(m.glb, "corps");
                tete = os(m.glb, "tete");
                anneau = os(m.glb, "anneau");
                cristal = os(m.glb, "cristal");
                droit = os(m.glb, "bras_d");
                gauche = os(m.glb, "bras_g");
            }
            double t = a.tickCount + partial;
            float corpsY = Mth.rotLerp(partial, a.yBodyRotO, a.yBodyRot), teteY = Mth.rotLerp(partial, a.yHeadRotO, a.yHeadRot), regard = Mth.lerp(partial, a.xRotO, a.getXRot());
            float marche = Mth.clamp(a.walkAnimation.speed(partial), 0, 1);
            Entity but = a.soigne();
            boolean mort = a.deathTime > 0;
            float chute = mort ? Mth.clamp((a.deathTime + partial) / 20F, 0, 1) : 0;
            pose.rest();
            pose.rotateLocal(corps, 1, 0, 0, 0.22F * marche + 0.03F * (float) Math.sin(t * 0.07));
            pose.rotateLocal(corps, 0, 0, 1, 0.03F * (float) Math.sin(t * 0.05));
            pose.rotateLocal(tete, 0, 1, 0, -Mth.clamp(Mth.wrapDegrees(teteY - corpsY), -75, 75) * Mth.DEG_TO_RAD);
            pose.rotateLocal(tete, 1, 0, 0, Mth.clamp(regard, -40, 40) * Mth.DEG_TO_RAD - 0.2F * marche);
            pose.rotateLocal(anneau, 0, 1, 0, (float) (t * (but != null ? 0.28 : 0.06) % (Math.PI * 2)));
            pose.rotateLocal(cristal, 0, 1, 0, (float) (-t * 0.04 % (Math.PI * 2)));
            float bal = 0.10F * (float) Math.sin(t * 0.09);
            pose.rotateLocal(gauche, 1, 0, 0, bal + 0.35F * marche);
            pose.rotateLocal(gauche, 0, 0, 1, 0.08F);
            pose.rotateLocal(droit, 0, 0, 1, -0.08F);
            if (but != null) { // (the mending hand is held out to it)
                Vec3 d = but.getPosition(partial).add(0, but.getBbHeight() * 0.55, 0).subtract(a.getPosition(partial).add(0, 1.0, 0));
                float haut = (float) Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z));
                pose.rotateLocal(droit, 1, 0, 0, -Mth.HALF_PI - haut + 0.04F * (float) Math.sin(t * 0.5));
            } else {
                pose.rotateLocal(droit, 1, 0, 0, -bal + 0.35F * marche);
            }
            pose.bake();
            ps.pushPose();
            ps.translate(0, 0.06 + 0.05 * Math.sin(t * 0.08) - 0.25 * chute, 0);
            ps.mulPose(Axis.YP.rotationDegrees(-corpsY));
            if (mort) {
                ps.mulPose(Axis.ZP.rotationDegrees(80 * chute));
            }
            ps.scale(0.95F, 0.95F, 0.95F);
            GlbCreatureRenderer.draw(m, pose, ps, buffers, light, LivingEntityRenderer.getOverlayCoords(a, 0));
            Vector3f main = pose.world(droit).transformPosition(new Vector3f(-0.05F, -0.62F, 0));
            ps.last().pose().transformPosition(main);
            ps.popPose();
            if (but != null && !mort) {
                rayon(a, but, main, ps, buffers, partial, t);
            }
            dessines++;
            super.render(a, yaw, partial, ps, buffers, light);
        }

        /** v2.49.0 - looked at, it says its name and what it holds (Alexandre, 30/12: he did not know which gems, nor how). */
        @Override
        protected boolean shouldShowName(Automate a) {
            return entityRenderDispatcher.crosshairPickEntity == a && !a.isDeadOrDying();
        }

        @Override
        protected void renderNameTag(Automate a, net.minecraft.network.chat.Component nom, PoseStack ps, MultiBufferSource buffers, int light) {
            super.renderNameTag(a, a.ligne(), ps, buffers, light);
            ps.pushPose();
            ps.translate(0, 0.27, 0);
            super.renderNameTag(a, nom, ps, buffers, light);
            ps.popPose();
        }

        /** Two threads of light about a third, from the stone of its hand to what it mends. */
        private static void rayon(Automate a, Entity but, Vector3f main, PoseStack ps, MultiBufferSource buffers, float partial, double t) {
            HeritageClient.Encre g = new HeritageClient.Encre(buffers.getBuffer(HeritageClient.lumiere()), ps.last().pose(), Vec3.ZERO);
            // (the hand is known in the eye's space: brought back to the one the ray is drawn in)
            Vector3f h = new org.joml.Matrix4f(ps.last().pose()).invert().transformPosition(new Vector3f(main));
            Vec3 de = new Vec3(h.x, h.y, h.z), vers = but.getPosition(partial).add(0, but.getBbHeight() * 0.55, 0).subtract(a.getPosition(partial));
            Vec3 d = vers.subtract(de);
            if (d.lengthSqr() < 0.04) {
                return;
            }
            Vec3 u = d.normalize(), s = Math.abs(u.y) > 0.95 ? new Vec3(1, 0, 0) : u.cross(new Vec3(0, 1, 0)).normalize(), v = u.cross(s);
            int n = 18;
            for (int k = 0; k < 3; k++) {
                Vec3 avant = null;
                for (int i = 0; i <= n; i++) {
                    double f = (double) i / n, r = k == 2 ? 0 : 0.13 * Math.sin(Math.PI * f), w = t * 0.45 - f * 9 + k * Math.PI;
                    Vec3 q = de.add(d.scale(f)).add(s.scale(r * Math.cos(w))).add(v.scale(r * Math.sin(w)));
                    if (avant != null) {
                        g.bande(avant, q, k == 2 ? 0.035 : 0.018, k == 2 ? 0.035 : 0.018, k == 2 ? 0xE8FFF6 : 0x4CF0D0, k == 2 ? 0.75 : 0.9);
                    }
                    avant = q;
                }
            }
        }
    }
}
