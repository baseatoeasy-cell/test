package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.fusion.Faille;
import dev.behemothmoon.fusion.Fusions;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * v2.45.0 - a rift: a jagged tear that always faces the eye, black in its depth, its lips burning with the colours of the world behind; a
 * thread of light to the sky while it waits; splinters that turn about it; it widens at each wave and closes like an eyelid.
 */
public final class FailleRenderer extends EntityRenderer<Faille> {

    private static final int N = 22;
    private static final double HAUT = 3.7;

    public FailleRenderer(EntityRendererProvider.Context c) {
        super(c);
    }

    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Enregistrer {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(Fusions.FAILLE.get(), FailleRenderer::new);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(Faille f) {
        return HeritageClient.BLANC;
    }

    private static double bruit(double x) {
        return Math.sin(x * 2.1) * 0.5 + Math.sin(x * 5.3 + 1.7) * 0.3 + Math.sin(x * 11.9 + 0.4) * 0.2;
    }

    @Override
    public void render(Faille f, float yaw, float partial, PoseStack ps, MultiBufferSource buffers, int light) {
        double now = f.tickCount + partial, d = f.depuis + partial;
        int c1 = f.clair(), c2 = f.fonce();
        double nait = HeritageClient.doux(0, 26, now);
        double large = switch (f.etat()) {
            case Faille.ATTEND -> 0.34 + 0.04 * Math.sin(now * 0.07);
            case Faille.OUVRE -> Mth.lerp(HeritageClient.doux(0, 40, d), 0.34, 0.95);
            case Faille.COMBAT -> 0.85 + 0.10 * f.vague() + 0.05 * Math.sin(now * 0.3);
            case Faille.SOUFFLE -> 0.62 + 0.03 * Math.sin(now * 0.1);
            case Faille.FERME -> d < 40 ? 0.95 + 0.35 * HeritageClient.doux(20, 40, d) : 1.3 * (1 - HeritageClient.doux(40, 62, d));
            default -> 0.5 * (1 - HeritageClient.doux(0, 34, d));
        } * nait;
        if (large <= 0.01) {
            return;
        }
        ps.pushPose();
        HeritageClient.Encre g = new HeritageClient.Encre(buffers.getBuffer(HeritageClient.lumiere()), ps.last().pose(), Vec3.ZERO);
        Vec3 eye = entityRenderDispatcher.camera.getPosition().subtract(f.getPosition(partial));
        Vec3 to = new Vec3(eye.x, 0, eye.z);
        to = to.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : to.normalize();
        Vec3 s = new Vec3(-to.z, 0, to.x);
        double graine = f.getId() * 7.31, haut = HAUT * (0.6 + 0.4 * nait);
        Vec3[] gauche = new Vec3[N + 1], droite = new Vec3[N + 1], milieu = new Vec3[N + 1];
        for (int i = 0; i <= N; i++) {
            double t = (double) i / N, w = large * Math.pow(Math.sin(Math.PI * t), 0.75);
            double dents = 0.17 * (i % 2 == 0 ? 1 : -1) * Math.sin(Math.PI * t) * Math.min(1, large * 1.6);
            double axe = 0.30 * bruit(t * 2.4 + graine) + 0.03 * Math.sin(now * 0.09 + t * 6);
            double y = 0.05 + haut * t;
            milieu[i] = s.scale(axe).add(0, y, 0);
            gauche[i] = milieu[i].add(s.scale(-w - dents + 0.05 * bruit(t * 9 + now * 0.05 + graine)));
            droite[i] = milieu[i].add(s.scale(w - dents * 0.7 + 0.05 * bruit(t * 8 - now * 0.05 + graine + 3)));
        }
        double bat = 0.8 + 0.2 * Math.sin(now * 0.16);
        Vec3 recul = to.scale(-0.02), avant = to.scale(0.02), devant = to.scale(0.05);
        // the light about it
        for (int i = 0; i < N; i++) {
            for (int c = -1; c <= 1; c += 2) {
                Vec3 a = c < 0 ? gauche[i] : droite[i], b = c < 0 ? gauche[i + 1] : droite[i + 1];
                Vec3 o = s.scale(c * (0.55 + 0.25 * large));
                nappe2(g, a.add(recul), b.add(recul), b.add(o).add(recul), a.add(o).add(recul), c1, 0.42 * bat, c1, 0);
            }
        }
        // the depth: black, then the other world's sky, then streaks that fall inward
        for (int i = 0; i < N; i++) {
            nappe2(g, gauche[i], droite[i], droite[i + 1], gauche[i + 1], 0x07040C, 0.97, 0x07040C, 0.97);
            Vec3 ma = milieu[i].add(avant), mb = milieu[i + 1].add(avant);
            nappe2(g, gauche[i].add(avant), gauche[i + 1].add(avant), mb, ma, c1, 0.62 * bat, c2, 0.03);
            nappe2(g, droite[i].add(avant), droite[i + 1].add(avant), mb, ma, c1, 0.62 * bat, c2, 0.03);
        }
        for (int i = 0; i < 16; i++) {
            double u = (now * 0.012 + i * 0.137) % 1.0, a = i * 2.399 + now * 0.02, r = large * 0.85 * (1 - u), h = haut * (0.5 + 0.40 * Math.sin(a) * (1 - u));
            Vec3 q = s.scale(Math.cos(a) * r + 0.30 * bruit(h / haut * 2.4 + graine)).add(0, h, 0).add(devant);
            double k = Math.sin(Math.PI * u), z = 0.018 + 0.02 * k;
            g.nappe(q.add(0, z * 2.2, 0), q.add(s.scale(z)), q.add(0, -z * 2.2, 0), q.add(s.scale(-z)), i % 3 == 0 ? 0xFFFFFF : c2, k, i % 3 == 0 ? 0xFFFFFF : c2, k);
        }
        // its lips
        for (int c = -1; c <= 1; c += 2) {
            Vec3[] l = c < 0 ? gauche : droite;
            for (int i = 0; i < N; i++) {
                double t = (i + 0.5) / N, e = 0.05 * Math.sin(Math.PI * t) + 0.012;
                Vec3 o = s.scale(c * e);
                nappe2(g, l[i].subtract(o).add(devant), l[i + 1].subtract(o).add(devant), l[i + 1].add(o).add(devant), l[i].add(o).add(devant), 0xFFFFFF, 0.95, c1, 0.9);
            }
        }
        // cracks that run out of it, splinters that turn
        for (int i = 0; i < 7; i++) {
            int k = 3 + (i * 5) % (N - 5), c = i % 2 == 0 ? -1 : 1;
            Vec3 p = (c < 0 ? gauche : droite)[k].add(devant);
            double len = (0.35 + 0.3 * Math.abs(bruit(i * 3.3 + graine))) * (0.5 + large);
            for (int j = 0; j < 3; j++) {
                Vec3 q = p.add(s.scale(c * len * 0.42)).add(0, len * 0.30 * bruit(i * 4.1 + j * 2.7 + graine), 0);
                g.bande(p, q, 0.020 * (3 - j) / 3.0, 0.020 * (2 - j) / 3.0, j == 0 ? 0xFFFFFF : c1, 0.9);
                p = q;
            }
        }
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 9 + now * 0.018 * (i % 2 == 0 ? 1 : -1), r = 1.15 + 0.35 * large + 0.18 * Math.sin(i * 2.2);
            Vec3 q = new Vec3(Math.cos(a) * r, haut * (0.18 + 0.7 * ((i * 0.37) % 1)) + 0.12 * Math.sin(now * 0.05 + i), Math.sin(a) * r);
            HeritageAura.cristal(g, q, 0.05 + 0.02 * (i % 3), 0.13 + 0.04 * (i % 3), now * 0.05 + i, c1, 0xFFFFFF);
        }
        // the ground under it, and the thread of light by which one finds it from afar
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12, b = (i + 1) * Math.PI / 12, r = 1.7 + 0.5 * large;
            Vec3 o = new Vec3(0, 0.03, 0);
            g.nappe(o, o, new Vec3(Math.cos(b) * r, 0.03, Math.sin(b) * r), new Vec3(Math.cos(a) * r, 0.03, Math.sin(a) * r), c1, 0.55 * bat, c1, 0);
        }
        if (f.etat() == Faille.ATTEND) {
            Vec3 a = new Vec3(0, haut * 0.9, 0), b = new Vec3(0, 60, 0);
            nappe2(g, a.add(s.scale(-0.5)), a.add(s.scale(0.5)), b.add(s.scale(0.5)), b.add(s.scale(-0.5)), c1, 0.24 * bat * nait, c1, 0);
            nappe2(g, a.add(s.scale(-0.12)), a.add(s.scale(0.12)), b.add(s.scale(0.12)), b.add(s.scale(-0.12)), 0xFFFFFF, 0.65 * nait, c1, 0);
        }
        ps.popPose();
        super.render(f, yaw, partial, ps, buffers, light);
    }

    /** a and b in the first colour, c and d in the second. */
    private static void nappe2(HeritageClient.Encre g, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int c1, double k1, int c2, double k2) {
        g.nappe(a, b, c, d, c1, k1, c2, k2);
    }
}
