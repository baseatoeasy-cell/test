package dev.behemothmoon.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.glb.Glb;
import dev.behemothmoon.client.glb.GlbCreatureRenderer;
import dev.behemothmoon.client.glb.GlbModels;
import dev.behemothmoon.client.glb.GlbPose;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.kharzuul.KharZuul;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Khar'Zuul on his throne, as the eye sees it: the throne and its fall, the crust of stone over him, the star that wakes his heart, the sky that reddens. */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class TroneFx {

    private static final ResourceLocation PIERRE = new ResourceLocation("behemothmoon", "textures/entity/khar_zuul_pierre.png");
    private static final ResourceLocation PLAIN = new ResourceLocation("behemothmoon", "textures/entity/glb_plain.png");
    private static final String TRONE = "khar_zuul_trone", BRISE = "khar_zuul.trone_brise";
    /** The star: when it shows, when it strikes (seconds of the clip). */
    private static final float NAIT = 0.12F, FRAPPE = 2.05F;
    private static GlbPose pose;
    private static float rouge;

    private TroneFx() {
    }

    // ------------------------------------------------------------------ him, in stone

    public static float lueur(BehemoonCreature e) {
        return e instanceof KharZuul k ? Mth.clamp(1.25F - 1.25F * k.pierreVue(), 0, 1) : 1.0F;
    }

    /** The crust, over his own colours: all of him while he waits, less and less when he speaks, nothing once the star has struck. */
    public static void pierre(BehemoonCreature e, GlbModels.Loaded model, GlbPose p, PoseStack ps, MultiBufferSource buffers, int light) {
        float a = e instanceof KharZuul k && k.variant() == 0 ? k.pierreVue() : 0;
        if (a < 0.02F) {
            return;
        }
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(PIERRE));
        for (int i = 0; i < model.glb.nodes.size(); i++) {
            Glb.Node node = model.glb.nodes.get(i);
            if (node.mesh < 0) {
                continue;
            }
            Glb.Mesh mesh = model.glb.meshes.get(node.mesh);
            for (int q = 0; q < mesh.primitives.size(); q++) {
                GlbCreatureRenderer.triangles(out, ps.last().pose(), ps.last().normal(), mesh.primitives.get(q), p.positions[node.mesh][q], p.normals[node.mesh][q],
                        1.0F, 1.0F, 1.0F, Math.min(1.0F, a), light, OverlayTexture.NO_OVERLAY);
            }
        }
    }

    // ------------------------------------------------------------------ the throne

    /** In the entity's frame, not turned: drawn where it stands, wherever he is. */
    public static void trone(BehemoonCreature e, PoseStack ps, MultiBufferSource buffers, float partial) {
        if (!(e instanceof KharZuul k)) {
            return;
        }
        etoile(k, ps, buffers, partial);
        Vec3 s = k.siege();
        int etat = k.trone();
        float t = k.troneDepuis(partial), fin = (float) KharZuul.TRONE_BRISE;
        if (s == null || etat == 0 || etat == 2 && t > fin) {
            return;
        }
        GlbModels.Loaded m = GlbModels.INSTANCE.get(TRONE);
        if (m == null) {
            return;
        }
        if (pose == null || pose.glb() != m.glb) {
            pose = new GlbPose(m.glb);
        }
        pose.rest();
        Glb.Clip c = m.glb.clips.get(BRISE);
        float u = etat == 2 ? t : etat == 3 ? fin - t * 1.35F : 0; // (it comes back as it fell, a little faster)
        if (c != null && u > 0) {
            pose.apply(c, Math.min(u, fin), 1.0F);
        }
        pose.bake();
        Vec3 o = s.subtract(k.getPosition(partial));
        ps.pushPose();
        ps.translate(o.x, o.y + 1.5, o.z);
        ps.mulPose(Axis.YP.rotationDegrees(-k.siegeCap()));
        BlockPos b = BlockPos.containing(s.x, s.y + 2, s.z);
        int light = KharZuulFx.lumiere(e, LevelRenderer.getLightColor(e.level(), b));
        GlbCreatureRenderer.draw(m, pose, ps, buffers, light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }

    // ------------------------------------------------------------------ the star

    private static float temps(KharZuul k, float partial) {
        return k.clip().equals(KharZuul.PRE + "trone_leve") ? ((int) k.level().getGameTime() - k.clipStart() + partial) / 20.0F : -1;
    }

    private static Vec3 chemin(Vec3 coeur, double u, double yaw) {
        // it comes from far in front of him, high, then bends to his heart
        double r = Math.toRadians(yaw), fx = -Math.sin(r), fz = Math.cos(r);
        Vec3[] p = {coeur.add(fx * 58 + fz * 44, 82, fz * 58 - fx * 44), coeur.add(fx * 40 + fz * 20, 58, fz * 40 - fx * 20), coeur.add(fx * 20 + fz * 4, 24, fz * 20 - fx * 4), coeur};
        double q = 0.55 * u + 0.45 * u * u * u, w = 1 - q;
        return p[0].scale(w * w * w).add(p[1].scale(3 * w * w * q)).add(p[2].scale(3 * w * q * q)).add(p[3].scale(q * q * q));
    }

    private static void etoile(KharZuul k, PoseStack ps, MultiBufferSource buffers, float partial) {
        float t = temps(k, partial);
        if (t < 0 || t > 11) {
            return;
        }
        Vec3 vue = KharZuulFx.oeil(k, partial);
        VertexConsumer out = buffers.getBuffer(RenderType.energySwirl(PLAIN, 0, 0));
        // the others rain on one same slant, far behind and above
        int n = (int) (46 * Mth.clamp(t / 1.2F, 0, 1) * Mth.clamp((10.5F - t) / 3, 0, 1));
        for (int i = 0; i < n; i++) {
            float periode = 1.9F + 2.2F * KharZuulFx.alea(i, 21), v = t / periode + KharZuulFx.alea(i, 22);
            int tour = (int) v;
            float vie = (v - tour) * periode, duree = 0.6F + 0.6F * KharZuulFx.alea(i, 23);
            if (vie > duree) {
                continue;
            }
            float grand = KharZuulFx.alea(i, 25) < 0.18F ? 1.9F : 1.0F, l = Math.min(1, vie / 0.08F) * Mth.clamp((duree - vie) / 0.2F, 0, 1);
            Vec3 d = new Vec3(0.62, -0.42 - 0.3 * KharZuulFx.alea(i, 28), -0.35).normalize().scale(78 + 60 * KharZuulFx.alea(i, 27));
            Vec3 tete = new Vec3(-95 + 150 * KharZuulFx.alea(i + 31 * tour, 29), 66 + 40 * KharZuulFx.alea(i + 7 * tour, 30), -80 + 160 * KharZuulFx.alea(i + 13 * tour, 31)).add(d.scale(vie));
            l *= Mth.clamp((float) (tete.y - 24) / 18, 0, 1); // (they go out before they reach him)
            KharZuulFx.trait(ps, out, tete.subtract(d.scale(0.045 * grand)), tete, vue, 0.13F * grand, l, 0.62F * l, 0.40F * l);
            KharZuulFx.trait(ps, out, tete.subtract(d.scale(0.13 * grand)), tete.subtract(d.scale(0.045 * grand)), vue, 0.07F * grand, 0.9F * l, 0.16F * l, 0.07F * l);
        }
        // the one that is for him
        float[] c = k.species().fxAt(k.clip() + "@coeur", FRAPPE);
        if (c == null) {
            return;
        }
        double r = Math.toRadians(k.siegeCap()), cs = Math.cos(r), sn = Math.sin(r);
        Vec3 siege = k.siege();
        if (siege == null) {
            return;
        }
        Vec3 coeur = siege.subtract(k.getPosition(partial)).add(c[0] * cs - c[2] * sn, c[1], c[0] * sn + c[2] * cs);
        if (t > NAIT && t < FRAPPE) {
            float u = (t - NAIT) / (FRAPPE - NAIT), gros = 0.5F + 0.5F * u;
            Vec3 avant = null;
            for (int i = 0; i <= 14; i++) {
                Vec3 p = chemin(coeur, Math.max(0, u - 0.30 + 0.30 * i / 14.0), k.siegeCap());
                if (avant != null && avant.distanceToSqr(p) > 1.0E-4) {
                    float f = i / 14.0F;
                    KharZuulFx.trait(ps, out, avant, p, vue, 0.30F * gros * f, 0.80F * f, 0.16F * f * f, 0.07F * f);
                    // (the white heart of the trail a little nearer to the eye: two flat ribbons at one depth would fight)
                    Vec3 z = vue.subtract(p).normalize().scale(0.35);
                    KharZuulFx.trait(ps, out, avant.add(z), p.add(z), vue, 0.12F * gros * f, f, 0.80F * f, 0.60F * f);
                }
                avant = p;
            }
            ps.pushPose();
            ps.translate(avant.x, avant.y, avant.z);
            ps.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            KharZuulFx.anneau(ps, out, 0, 0.24F * gros, 0, 1, 0.92F, 0.78F, false);
            KharZuulFx.anneau(ps, out, 0.24F * gros, 0.40F * gros, 0, 0.95F, 0.42F, 0.20F, false);
            KharZuulFx.anneau(ps, out, 0.40F * gros, 0.80F * gros, 0, 0.35F, 0.07F, 0.03F, false);
            ps.popPose();
        } else if (t >= FRAPPE && t < FRAPPE + 0.55F) {
            // it bursts on the heart: rays, a ring
            float d = (t - FRAPPE) / 0.55F, l = (1 - d) * (1 - d);
            ps.pushPose();
            ps.translate(coeur.x, coeur.y, coeur.z);
            ps.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            KharZuulFx.anneau(ps, out, 0, 1.5F * (1 - d), 0, l, 0.85F * l, 0.65F * l, false);
            KharZuulFx.anneau(ps, out, 5.5F * d, 5.5F * d + 0.7F * (1 - d) + 0.05F, 0, l, 0.30F * l, 0.14F * l, false);
            ps.popPose();
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6 + 0.2, g = (i % 2 == 0 ? 5.2 : 3.0) * (0.35 + d);
                Vec3 q = vue.subtract(coeur).normalize(), x = q.cross(new Vec3(0, 1, 0)).normalize(), y = x.cross(q), w = x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
                KharZuulFx.trait(ps, out, coeur.add(w.scale(g * 0.25)), coeur.add(w.scale(g)), vue, 0.12F * (1 - d), l, 0.45F * l, 0.22F * l);
            }
        }
    }

    /** The dome of the sky takes the colour of blood: a veil over whatever this world draws up there, thicker at the horizon. */
    @SubscribeEvent
    public static void voile(net.minecraftforge.client.event.RenderLevelStageEvent e) {
        if (e.getStage() != net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_SKY || rouge < 0.01F || SousPack.actif()) { // (a pack cuts this dome in flat facets: KharZuulScene's sky is there)
            return;
        }
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.disableCull();
        com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.depthMask(false);
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        org.joml.Matrix4f m = e.getPoseStack().last().pose();
        var t = com.mojang.blaze3d.vertex.Tesselator.getInstance();
        var b = t.getBuilder();
        b.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        float[] haut = {-0.5F, -0.05F, 0.12F, 0.40F, 0.80F, 1.0F}, voile = {0.0F, 0.50F, 0.62F, 0.52F, 0.46F, 0.46F}, r = {0.20F, 0.46F, 0.44F, 0.26F, 0.16F, 0.14F};
        float[][] teint = new float[r.length][];
        for (int i = 0; i < r.length; i++) {
            teint[i] = KharZuulTeinte.rgb(r[i], 0.02F, 0.045F);
        }
        for (int i = 0; i + 1 < haut.length; i++) {
            for (int j = 0; j < 24; j++) {
                for (int c = 0; c < 4; c++) {
                    int k = i + (c == 1 || c == 2 ? 1 : 0);
                    double a = 2 * Math.PI * (j + (c >= 2 ? 1 : 0)) / 24, l = Math.sqrt(1 - haut[k] * haut[k]);
                    b.vertex(m, (float) (Math.cos(a) * l * 90), haut[k] * 90, (float) (Math.sin(a) * l * 90)).color(teint[k][0], teint[k][1], teint[k][2], voile[k] * rouge).endVertex();
                }
            }
        }
        t.end();
        com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.enableCull();
    }

    /** The light of the sky goes to a dark red while he rises. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void ciel(ViewportEvent.ComputeFogColor e) {
        var l = Minecraft.getInstance().level;
        if (l == null) {
            return;
        }
        float veut = 0;
        Vec3 c = e.getCamera().getPosition();
        for (var x : l.entitiesForRendering()) {
            if (x instanceof KharZuul k && x.position().distanceToSqr(c) < 80 * 80 && (k.clip().startsWith(KharZuul.PRE + "trone_leve") || k.adieu() && k.adieuDepuis(0) > KharZuul.OUVRE && k.adieuDepuis(0) < KharZuul.FERME + 0.6)) {
                veut = 1;
            }
        }
        rouge += (veut - rouge) * 0.02F;
        if (rouge > 0.01F) {
            float a = 0.72F * rouge;
            float[] v = KharZuulTeinte.rgb(0.34F, 0.035F, 0.045F);
            e.setRed(Mth.lerp(a, e.getRed(), v[0]));
            e.setGreen(Mth.lerp(a, e.getGreen(), v[1]));
            e.setBlue(Mth.lerp(a, e.getBlue(), v[2]));
        }
    }
}
