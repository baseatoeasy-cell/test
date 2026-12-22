package dev.behemothmoon.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.Thalven;
import dev.behemothmoon.creature.VoyageurLibere;
import dev.behemothmoon.network.BMNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * v2.36.0 - Thalven's magic, rebuilt from the film's own curves (ChatGPT's averse.cpp, croissants.hpp): the three ribbons that
 * his claw leaves, the amethyst that comes out of the ground, the moon's aegis, the crescent that comes back, the five
 * lances, the two waves and their golden way out, the light of his release. Violet for the curse, gold for what helps you.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class EclipseDeThalven {
    private static final ResourceLocation WHITE = new ResourceLocation("textures/misc/white.png");
    private static final int VIOLET = 0xA044FF, LILAS = 0xD9A2FF, OR = 0xFFC46A, PERLE = 0xFFF0FF, CYAN = 0x74CBFF, NUIT = 0x140A24, ORANGE = 0xEF8A48;

    private record Signe(int who, int kind, double from, List<Integer> whom, List<Vec3> where) {
    }

    private record Pas(double time, Vec3 at, float yaw) {
    }

    private static final List<Signe> SIGNES = new ArrayList<>();
    private static final Map<Integer, ArrayDeque<Pas>> CHEMIN = new HashMap<>();
    /** Where he stood when a gesture took hold of the ground: entity, then the clip's start. */
    private static final Map<Integer, Pas> ANCRE = new HashMap<>();
    private static int count;

    private EclipseDeThalven() {
    }

    /** (The CI reads it.) */
    public static int drawn() {
        return count;
    }

    public static void begin(BMNetwork.ValSpell m) {
        SIGNES.add(new Signe(m.caster(), m.kind(), m.start(), m.whom(), m.where()));
    }

    @SubscribeEvent
    public static void out(ClientPlayerNetworkEvent.LoggingOut e) {
        SIGNES.clear();
        CHEMIN.clear();
        ANCRE.clear();
    }

    private static double lisse(double v) {
        double u = Mth.clamp(v, 0, 1);
        return u * u * (3 - 2 * u);
    }

    private static double entre(double t, double a, double b, double c, double d) {
        return lisse((t - a) / (b - a)) * (1 - lisse((t - c) / (d - c)));
    }

    // ------------------------------------------------------------------ the pen

    private static final class Plume {
        final VertexConsumer v;
        final Matrix4f m;
        final Vec3 cam;

        Plume(VertexConsumer v, Matrix4f m, Vec3 cam) {
            this.v = v;
            this.m = m;
            this.cam = cam;
        }

        void dot(Vec3 p, int c, double a) {
            v.vertex(m, (float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z)).color(c >> 16 & 255, c >> 8 & 255, c & 255, (int) (255 * Mth.clamp(a, 0, 1)))
                    .uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
        }

        void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int low, int high, double al, double ah) {
            count++;
            dot(a, low, al);
            dot(b, low, al);
            dot(c, high, ah);
            dot(d, high, ah);
        }

        /** A ribbon along a line, always turned to the eye: a wide veil and a bright thread in it. */
        void soie(List<Vec3> l, double w, double a, int veil, int thread, boolean fade) {
            int n = l.size();
            Vec3 pa = null, pb = null, qa = null, qb = null;
            for (int i = 0; i < n; i++) {
                Vec3 d = l.get(Math.min(n - 1, i + 1)).subtract(l.get(Math.max(0, i - 1))), eye = cam.subtract(l.get(i));
                Vec3 s = d.cross(eye);
                if (s.lengthSqr() < 1.0E-9) {
                    continue;
                }
                s = s.normalize();
                double f = fade ? Math.pow(1 - (double) i / (n - 1), 0.8) : 1, k = w * (fade ? 0.35 + 0.65 * f : 1);
                Vec3 a1 = l.get(i).add(s.scale(k)), b1 = l.get(i).subtract(s.scale(k)), a2 = l.get(i).add(s.scale(k * 0.22)), b2 = l.get(i).subtract(s.scale(k * 0.22));
                if (pa != null) {
                    double g = fade ? Math.pow(1 - (i - 0.5) / (n - 1), 1.1) : 1;
                    quad(pa, pb, b1, a1, veil, veil, a * 0.5 * g, a * 0.5 * g);
                    quad(qa, qb, b2, a2, thread, thread, a * g, a * g);
                }
                pa = a1;
                pb = b1;
                qa = a2;
                qb = b2;
            }
        }

        void arc(Vec3 c, double r, double w, double a0, double open, int col, double a, double rise) {
            if (a <= 0.01 || r <= 0.02) {
                return;
            }
            int n = Math.max(10, (int) (open * (6 + r * 1.4)));
            for (int i = 0; i < n; i++) {
                double p = a0 + open * i / n, q = a0 + open * (i + 1) / n;
                Vec3 u = new Vec3(Math.sin(p), 0, Math.cos(p)), v1 = new Vec3(Math.sin(q), 0, Math.cos(q));
                if (rise <= 0) {
                    quad(c.add(u.scale(r - w)), c.add(v1.scale(r - w)), c.add(v1.scale(r + w)), c.add(u.scale(r + w)), col, col, a * 0.5, a);
                } else {
                    quad(c.add(u.scale(r)), c.add(v1.scale(r)), c.add(v1.scale(r + rise * 0.12)).add(0, rise, 0), c.add(u.scale(r + rise * 0.12)).add(0, rise, 0), col, col, a, 0.0);
                }
            }
        }

        /** An amethyst: five faces, a point; lean is where its tip goes. */
        void gemme(Vec3 foot, Vec3 tip, double r, int turn, double a) {
            Vec3 ax = tip.subtract(foot);
            double h = ax.length();
            if (h < 0.02 || a < 0.02) {
                return;
            }
            Vec3 y = ax.scale(1 / h), s = Math.abs(y.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0), x = y.cross(s).normalize(), z = x.cross(y);
            Vec3[] lo = new Vec3[5], hi = new Vec3[5];
            for (int i = 0; i < 5; i++) {
                double q = Math.PI * 2 * i / 5 + turn;
                Vec3 u = x.scale(Math.cos(q)).add(z.scale(Math.sin(q)));
                lo[i] = foot.add(u.scale(r * 0.8));
                hi[i] = foot.add(u.scale(r)).add(y.scale(h * (0.58 + 0.14 * ((i * 37 + turn * 11 & 7) / 7.0))));
            }
            for (int i = 0; i < 5; i++) {
                int j = (i + 1) % 5, dark = i % 2 == 0 ? 0x7A2CC0 : 0x9A3EE6, lit = i % 3 == 0 ? 0xE0A8FF : 0xC07AFF;
                quad(lo[i], lo[j], hi[j], hi[i], dark, lit, a, a);
                quad(hi[i], hi[j], tip, tip, lit, 0xF6DCFF, a, a);
            }
        }

        void eclat(Vec3 c, double r, int col, double a) {
            // a star of light turned to the eye
            Vec3 e = cam.subtract(c).normalize(), x = e.cross(new Vec3(0, 1, 0)).normalize(), y = x.cross(e);
            for (int i = 0; i < 4; i++) {
                double q = Math.PI * 0.5 * i;
                Vec3 d = x.scale(Math.cos(q)).add(y.scale(Math.sin(q))), s = x.scale(-Math.sin(q)).add(y.scale(Math.cos(q)));
                Vec3 m0 = c.add(d.scale(r * 0.38));
                quad(c.subtract(s.scale(r * 0.05)), c.add(s.scale(r * 0.05)), m0.add(s.scale(r * 0.022)), m0.subtract(s.scale(r * 0.022)), PERLE, col, a * 0.9, a * 0.32);
                quad(m0.subtract(s.scale(r * 0.022)), m0.add(s.scale(r * 0.022)), c.add(d.scale(r)), c.add(d.scale(r)), col, col, a * 0.32, 0);
            }
            double[] ring = {0, 0.07, 0.17, 0.34}, dim = {0.95, 0.5, 0.16, 0};
            for (int k = 0; k < 3; k++) {
                for (int i = 0; i < 12; i++) {
                    double p = Math.PI * i / 6, q = p + Math.PI / 6;
                    Vec3 u = x.scale(Math.cos(p)).add(y.scale(Math.sin(p))), w = x.scale(Math.cos(q)).add(y.scale(Math.sin(q)));
                    quad(c.add(u.scale(r * ring[k])), c.add(w.scale(r * ring[k])), c.add(w.scale(r * ring[k + 1])), c.add(u.scale(r * ring[k + 1])), k == 0 ? PERLE : col, col, a * dim[k], a * dim[k + 1]);
                }
            }
        }

        /** Whatever breaks: a ring, a curtain, shards. */
        void choc(Vec3 c, double age, double size, int col) {
            if (age < 0 || age > 0.75) {
                return;
            }
            double k = 1 - lisse(age / 0.75), r = size * (1 - Math.pow(1 - Math.min(1, age / 0.5), 2));
            arc(c.add(0, 0.05, 0), r, 0.16 + 0.3 * k, 0, Math.PI * 2, col, k, 0);
            arc(c.add(0, 0.03, 0), r * 0.94, 0, 0, Math.PI * 2, col, 0.75 * k, 0.4 + size * 0.45 * k);
            for (int i = 0; i < 12; i++) {
                double q = i * 2.399, d = r * (0.55 + 0.4 * (i * 7 % 5) / 5.0);
                Vec3 p = c.add(Math.sin(q) * d, 0, Math.cos(q) * d);
                gemme(p, p.add(Math.sin(q) * 0.25 * size * 0.3, size * (0.16 + 0.05 * (i % 4)) * k, Math.cos(q) * 0.25 * size * 0.3), size * 0.05 * (0.4 + k), i, Math.min(1, k * 1.6));
            }
            if (age < 0.25) {
                eclat(c.add(0, 0.7, 0), Math.min(3.0, size * 0.5) * (1 - age * 2), col, 1 - age * 4);
            }
        }
    }

    // ------------------------------------------------------------------ the frame

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        float partial = e.getPartialTick();
        double now = mc.level.getGameTime() + partial;
        count = 0;
        SIGNES.removeIf(s -> now - s.from > 60 || now < s.from - 40);
        List<Entity> who = new ArrayList<>();
        for (Entity x : mc.level.entitiesForRendering()) {
            if (x instanceof Thalven || x instanceof VoyageurLibere) {
                who.add(x);
            }
        }
        if (who.isEmpty()) {
            CHEMIN.clear();
            ANCRE.clear();
            if (SIGNES.isEmpty()) {
                return;
            }
        }
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        RenderType type = RenderType.entityTranslucentEmissive(WHITE, false);
        PoseStack ps = e.getPoseStack();
        Plume g = new Plume(buffers.getBuffer(type), ps.last().pose(), e.getCamera().getPosition());
        for (Entity x : who) {
            if (x instanceof Thalven t) {
                chef(g, t, partial, now);
            } else if (x instanceof VoyageurLibere v) {
                voyageur(g, v, partial, now);
            }
        }
        for (Signe s : SIGNES) {
            double q = (now - s.from) / 20;
            switch (s.kind) {
                case Thalven.SIGNE_GEODE -> geode(g, s.where.get(0), q, now);
                case Thalven.SIGNE_FIL -> {
                    Entity on = s.whom.isEmpty() ? null : mc.level.getEntity(s.whom.get(0));
                    if (on != null && mc.level.getEntity(s.who) instanceof Thalven t) {
                        fils(g, t, on, partial, q, now);
                    }
                }
                case Thalven.SIGNE_CROISSANT -> croissant(g, s.where.get(0), (float) s.where.get(1).x, s.where.get(1).y, 0.18 + q);
                default -> {
                }
            }
        }
        buffers.endBatch(type);
    }

    private static Vec3 vers(double x, double y, double z, Pas p) {
        return Thalven.vers(x, y, z, p.at, p.yaw);
    }

    private static Pas passe(ArrayDeque<Pas> path, double time) {
        Pas b = null;
        for (Pas s : path) {
            if (s.time <= time) {
                if (b == null) {
                    return s;
                }
                double f = (time - s.time) / Math.max(1.0E-4, b.time - s.time);
                return new Pas(time, s.at.lerp(b.at, f), Mth.rotLerp((float) f, s.yaw, b.yaw));
            }
            b = s;
        }
        return b;
    }

    /** The claw's strokes: clip, from, to (its own seconds). */
    private static final Map<String, double[]> GRIFFES = Map.of("thalven.balayage", new double[]{0.30, 0.68}, "thalven.remontee", new double[]{0.44, 0.82}, "thalven.faille", new double[]{0.24, 0.52},
            "thalven.bond", new double[]{0.72, 1.12}, "thalven.breche", new double[]{0.38, 0.66}, "thalven.charge", new double[]{0.56, 0.86}, "thalven.croissant", new double[]{0.02, 0.26});

    private static void chef(Plume g, Thalven c, float partial, double now) {
        Vec3 at = c.getPosition(partial);
        float yaw = Mth.rotLerp(partial, c.yBodyRotO, c.yBodyRot);
        Pas here = new Pas(now, at, yaw);
        ArrayDeque<Pas> path = CHEMIN.computeIfAbsent(c.getId(), k -> new ArrayDeque<>());
        path.addFirst(here);
        while (path.size() > 400 || !path.isEmpty() && now - path.peekLast().time > 14) {
            path.removeLast();
        }
        String clip = c.clip();
        double t = (now - c.clipStart()) / 20.0;
        if (c.deathTime > 0) {
            liberation(g, c, at, yaw, (c.deathTime + partial) / 20.0, now);
            return;
        }
        double[] w = GRIFFES.get(clip);
        if (w != null) {
            griffes(g, c, clip, t, now, path, w);
        }
        if (c.phase() >= 3) {
            couronne(g, here, now, clip.equals("thalven.onde") || clip.equals("thalven.eclipse") ? 1 : 0.5);
        }
        switch (clip) {
            case "thalven.eveil", "thalven.resonance", "thalven.eclipse" -> {
                double hit = clip.endsWith("eveil") ? 1.09 : 1.0, k = entre(t, 0.1, hit - 0.1, hit, hit + 0.45);
                for (int j = 0; j < 3; j++) {
                    List<Vec3> l = new ArrayList<>();
                    for (int i = 0; i <= 26; i++) {
                        double v = i / 26.0, a = now * 0.24 + j * 2.0944 + v * 5.2, r = 1.7 + 0.45 * Math.sin(4 * v + now * 0.15) + 1.5 * lisse((t - hit) / 0.5);
                        l.add(at.add(Math.sin(a) * r, 0.1 + 4.8 * v, Math.cos(a) * r));
                    }
                    g.soie(l, 0.16, 0.85 * k, j == 2 ? OR : VIOLET, j == 2 ? PERLE : LILAS, false);
                }
                g.choc(at, t - hit, 5.5 + 1.5 * Math.max(1, c.phase()), clip.endsWith("eclipse") ? OR : VIOLET);
            }
            case "thalven.faille" -> {
                Pas o = ancre(c, path, now, t, 0.46);
                if (o != null) {
                    faille(g, o, t - 0.46);
                }
            }
            case "thalven.bond" -> {
                double k = entre(t, 0.30, 0.42, 0.92, 1.06);
                for (int j = 0; j < 2 && k > 0.02; j++) {
                    List<Vec3> l = new ArrayList<>();
                    for (int i = 0; i <= 14; i++) {
                        Pas s = passe(path, now - i * 0.55);
                        if (s != null) {
                            l.add(vers(j == 0 ? -0.5 : 0.5, 0.35, 0, s));
                        }
                    }
                    if (l.size() > 2) {
                        g.soie(l, 0.17, k, VIOLET, LILAS, true);
                    }
                }
                Pas o = ancre(c, path, now, t, 1.06);
                if (o != null) {
                    g.choc(vers(0, 0, 0.4, o), t - 1.06, 5.4, VIOLET);
                }
            }
            case "thalven.breche" -> g.choc(vers(-0.3, 0.6, 3.0, here), t - 0.56, 2.6, LILAS);
            case "thalven.egide" -> egide(g, here, t, now);
            case "thalven.geodes" -> {
                float[] p = c.species().fxAt(clip + "@paume", (float) t);
                double k = entre(t, 0.2, 0.7, 1.6, 1.9);
                if (p != null) {
                    g.eclat(vers(p[0], p[1], p[2], here), 1.0 * k, LILAS, k);
                }
            }
            case "thalven.constellation" -> lances(g, c, here, t, now);
            case "thalven.charge" -> {
                double k = entre(t, 0.12, 0.26, 0.74, 0.95);
                for (int j = 0; j < 4 && k > 0.02; j++) {
                    List<Vec3> l = new ArrayList<>();
                    for (int i = 0; i <= 14; i++) {
                        Pas s = passe(path, now - i * 0.6);
                        if (s != null) {
                            l.add(vers((j % 2 == 0 ? 1 : -1) * (j >= 2 ? 1.4 : 0.6), j >= 2 ? 1.75 + 0.2 * Math.sin(now + j) : 0.15, 0.2, s));
                        }
                    }
                    if (l.size() > 2) {
                        g.soie(l, j >= 2 ? 0.12 : 0.2, k, j % 2 == 0 ? 0x8A7AFF : VIOLET, LILAS, true);
                    }
                }
                Pas o = ancre(c, path, now, t, 0.80);
                if (o != null) {
                    g.choc(vers(-0.6, 0.5, 2.4, o), t - 0.80, 3.4, OR);
                }
            }
            case "thalven.onde" -> ondes(g, here, t, now);
            default -> {
            }
        }
    }

    /** Where he was at that moment of the clip under way, kept until the clip changes; null before it. */
    private static Pas ancre(Thalven c, ArrayDeque<Pas> path, double now, double t, double when) {
        if (t < when) {
            ANCRE.remove(c.getId());
            return null;
        }
        Pas a = ANCRE.get(c.getId());
        double moment = c.clipStart() + when * 20;
        if (a == null || Math.abs(a.time - moment) > 0.01) {
            Pas p = passe(path, moment);
            a = p == null ? null : new Pas(moment, p.at, p.yaw);
            if (a != null) {
                ANCRE.put(c.getId(), a);
            }
        }
        return a;
    }

    /** Three ribbons drawn by the real tips of the claw. */
    private static void griffes(Plume g, Thalven c, String clip, double t, double now, ArrayDeque<Pas> path, double[] w) {
        double tail = 0.22;
        if (t < w[0] || t > w[1] + tail) {
            return;
        }
        for (int j = 0; j < 3; j++) {
            List<Vec3> l = new ArrayList<>();
            for (int i = 0; i <= 18; i++) {
                double at = t - i * tail / 18;
                if (at > w[1]) {
                    continue;
                }
                if (at < w[0]) {
                    break;
                }
                float[] p = c.species().fxAt(clip + "@griffe" + j, (float) at);
                Pas s = passe(path, now - i * tail / 18 * 20);
                if (p == null || s == null) {
                    break;
                }
                l.add(vers(p[0], p[1], p[2], s));
            }
            if (l.size() > 2) {
                double k = lisse((t - w[0]) / 0.06) * (1 - lisse((t - w[1]) / tail));
                g.soie(l, 0.17, k, j == 1 ? 0xBA2FFF : VIOLET, j == 1 ? OR : PERLE, true);
            }
        }
    }

    private static void faille(Plume g, Pas o, double age) {
        if (age > 1.5) {
            return;
        }
        double k = 1 - lisse((age - 0.75) / 0.6), far = 13.0 * Mth.clamp(age / 0.40, 0, 1);
        for (int i = 0; i < 26; i++) {
            double d = 0.5 * i;
            if (d > far) {
                break;
            }
            double up = Math.min(1, (far - d) / 1.6 + (age > 0.4 ? (age - 0.4) * 5 : 0));
            double x = 0.55 * Math.sin(i * 2.4), h = (0.55 + 1.15 * (i * 29 % 11) / 11.0) * up * k;
            Vec3 p = vers(x, 0, 1.6 + d, o);
            g.gemme(p.add(0, -0.1, 0), vers(x * 1.7, h, 1.8 + d, o), 0.16 + 0.10 * (i * 13 % 7) / 7.0, i, Math.min(1, k * 1.5));
            if (i % 2 == 0) {
                g.gemme(vers(-x, -0.1, 1.7 + d, o), vers(-x * 2.1, h * 0.6, 1.8 + d, o), 0.11, i + 40, Math.min(1, k * 1.5));
            }
        }
        // the ground open under them
        g.quad(vers(-0.5, 0.03, 1.2, o), vers(0.5, 0.03, 1.2, o), vers(0.12, 0.03, 1.6 + far, o), vers(-0.12, 0.03, 1.6 + far, o), VIOLET, PERLE, 0.8 * k, 0.9 * k);
        for (int j = 0; j < 2; j++) {
            List<Vec3> l = new ArrayList<>();
            for (int i = 0; i <= 20; i++) {
                double v = Mth.clamp((age - 0.02 * i) * 1.78 / 0.7, 0, 1), a = v * 14.4 + j * Math.PI;
                l.add(vers(Math.cos(a) * 0.45, 0.6 + Math.sin(a) * 0.45, 1.6 + 13 * v, o));
            }
            g.soie(l, 0.14, 0.9 * k, j == 0 ? VIOLET : CYAN, PERLE, true);
        }
        g.choc(vers(0, 0, 1.6, o), age, 2.4, LILAS);
    }

    /** The mark, then what falls on it. */
    private static void geode(Plume g, Vec3 at, double q, double now) {
        double land = 0.85, k = entre(q, 0, 0.12, land, land + 0.2);
        if (k > 0.01) {
            g.arc(at.add(0, 0.04, 0), 2.3, 0.07, 0, Math.PI * 2, OR, k, 0);
            g.arc(at.add(0, 0.05, 0), 2.3 * Mth.clamp(q / land, 0, 1), 0.05, 0, Math.PI * 2, LILAS, k * 0.9, 0);
            for (int i = 0; i < 6; i++) {
                double a = now * 0.05 + i * Math.PI / 3;
                g.arc(at.add(0, 0.045, 0), 1.7, 0.04, a, 0.5, VIOLET, k, 0);
            }
        }
        double v = Mth.clamp((q - 0.22) / (land - 0.22), 0, 1);
        if (q > 0.22 && q < land + 0.1) {
            double h = 8.6 * (1 - v * v);
            Vec3 p = at.add(0, h + 0.4, 0);
            for (int i = 0; i < 7; i++) {
                double a = i * 2.399, l = i == 0 ? 0 : 0.36;
                Vec3 o = p.add(Math.sin(a) * l, 0.4, Math.cos(a) * l);
                g.gemme(o, o.add(Math.sin(a) * l * 0.5, i == 0 ? -1.5 : -0.9, Math.cos(a) * l * 0.5), i == 0 ? 0.42 : 0.26, i, 1);
                g.gemme(o, o.add(Math.sin(a) * l * 0.9, 0.7, Math.cos(a) * l * 0.9), 0.24, i + 9, 1);
            }
            for (int j = 0; j < 2; j++) {
                List<Vec3> l = new ArrayList<>();
                for (int i = 0; i <= 14; i++) {
                    double u = i / 14.0, a = u * 6.9 + now * 0.5 + j * Math.PI;
                    l.add(p.add(Math.sin(a) * (0.3 + 0.25 * u), 0.8 + u * 4.2 * v, Math.cos(a) * (0.3 + 0.25 * u)));
                }
                g.soie(l, 0.18, 0.8, j == 0 ? VIOLET : CYAN, PERLE, true);
            }
        }
        g.choc(at, q - land, 2.7, VIOLET);
    }

    private static void fils(Plume g, Thalven c, Entity on, float partial, double q, double now) {
        double k = entre(q, -0.02, 0.08, 0.66, 0.80);
        float[] p = c.species().fxAt(c.clip() + "@paume", (float) ((now - c.clipStart()) / 20));
        if (k < 0.02 || p == null || !c.clip().equals("thalven.rappel")) {
            return;
        }
        Vec3 a = vers(p[0], p[1], p[2], new Pas(now, c.getPosition(partial), Mth.rotLerp(partial, c.yBodyRotO, c.yBodyRot))), b = on.getPosition(partial).add(0, on.getBbHeight() * 0.55, 0);
        Vec3 d = b.subtract(a), s = d.cross(new Vec3(0, 1, 0)).normalize(), u = s.cross(d).normalize();
        for (int j = 0; j < 3; j++) {
            List<Vec3> l = new ArrayList<>();
            for (int i = 0; i <= 30; i++) {
                double v = i / 30.0, r = 0.36 * Math.sin(Math.PI * v), w = v * 11.9 + now * 0.73 + j * 2.0944;
                l.add(a.lerp(b, v).add(s.scale(Math.cos(w) * r)).add(u.scale(Math.sin(w) * r)));
            }
            g.soie(l, 0.09, k, j == 2 ? OR : VIOLET, PERLE, false);
        }
        g.eclat(a, 1.1, LILAS, k);
        g.eclat(b, 0.9, OR, k);
    }

    /** A disc of night and gold before him: rings, spokes, the crescent in its middle. */
    private static void egide(Plume g, Pas here, double t, double now) {
        double k = entre(t, 0.05, 0.16, 0.95, 1.12);
        if (k < 0.01) {
            return;
        }
        double r = 1.62 * k;
        java.util.function.BiFunction<Double, Double, Vec3> on = (a, s) -> vers(0.05 + Math.cos(a) * r * s, 1.75 + Math.sin(a) * r * s, 1.5 - 0.22 * s * s, here);
        int n = 40;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n, b = Math.PI * 2 * (i + 1) / n;
            g.quad(on.apply(a, 0.0), on.apply(b, 0.0), on.apply(b, 1.0), on.apply(a, 1.0), 0x2E5AB4, CYAN, 0.10 * k, 0.42 * k);
            g.quad(on.apply(a, 0.95), on.apply(b, 0.95), on.apply(b, 1.03), on.apply(a, 1.03), CYAN, PERLE, k, k);
            g.quad(on.apply(a, 0.76), on.apply(b, 0.76), on.apply(b, 0.80), on.apply(a, 0.80), OR, OR, 0.9 * k, 0.9 * k);
            if (i % 5 == 0) {
                double q = a + now * 0.08;
                g.quad(on.apply(q - 0.035, 0.80), on.apply(q + 0.035, 0.80), on.apply(q + 0.01, 0.95), on.apply(q - 0.01, 0.95), OR, PERLE, k, k);
            }
        }
        for (int i = 0; i < 18; i++) {
            double u = i / 18.0, v = (i + 1) / 18.0, a = 1.1 + u * (Math.PI * 2 - 2.2) - t, b = 1.1 + v * (Math.PI * 2 - 2.2) - t, wu = 0.20 * Math.sin(Math.PI * u), wv = 0.20 * Math.sin(Math.PI * v);
            g.quad(on.apply(a, 0.46), on.apply(b, 0.46), on.apply(b, 0.46 - wv), on.apply(a, 0.46 - wu), PERLE, OR, k, k);
        }
    }

    /** The crescent itself: a curved blade that lies down as it turns round. */
    private static Vec3 lame(double u, double where, double inner, double k) {
        Vec3 r = Thalven.vol(u, k);
        double time = u + 1.34, a = where * 2.174 - 1.087, tilt = 0.112 + 1.46 * lisse((time - 1.753) / 0.413) - 0.183 * lisse((time - 2.907) / 0.32), turn = Math.PI * lisse((time - 2.047) / 0.5);
        Vec3 dir = new Vec3(Math.sin(turn), 0, Math.cos(turn)), side = new Vec3(Math.cos(turn), 0, -Math.sin(turn)), span = new Vec3(0, Math.cos(tilt), 0).subtract(side.scale(Math.sin(tilt)));
        double s = entre(time, 1.419, 1.62, 3.0, 3.246) * 1.48;
        return r.add(span.scale(Math.sin(a) * s)).add(dir.scale((Math.cos(a) - 1 - inner * 0.40 * Math.sin(where * Math.PI)) * s));
    }

    private static void croissant(Plume g, Vec3 from, float yaw, double k, double u) {
        if (u < 0.05 || u > 1.92) {
            return;
        }
        Pas o = new Pas(0, from, yaw);
        double back = lisse((u + 1.34 - 2.2) / 0.3), e = entre(u, 0.05, 0.24, 1.7, 1.9);
        int tint = back > 0.5 ? ORANGE : VIOLET;
        int n = 26;
        for (int i = 0; i < n; i++) {
            double a = (double) i / n, b = (i + 1.0) / n;
            Vec3 p = lame(u, a, 0, k), q = lame(u, b, 0, k), p2 = lame(u, a, 1, k), q2 = lame(u, b, 1, k), pm = p.lerp(p2, 0.22), qm = q.lerp(q2, 0.22);
            g.quad(vers(p.x, p.y, p.z, o), vers(q.x, q.y, q.z, o), vers(qm.x, qm.y, qm.z, o), vers(pm.x, pm.y, pm.z, o), PERLE, PERLE, e, e);
            g.quad(vers(pm.x, pm.y, pm.z, o), vers(qm.x, qm.y, qm.z, o), vers(q2.x, q2.y, q2.z, o), vers(p2.x, p2.y, p2.z, o), tint, back > 0.5 ? OR : LILAS, 0.95 * e, 0.45 * e);
        }
        for (int j = 0; j < 5; j++) {
            List<Vec3> l = new ArrayList<>();
            for (int i = 0; i <= 16; i++) {
                double w = u - 0.30 * i / 16;
                if (w > 0.06) {
                    Vec3 p = lame(w, 0.09 + 0.205 * j, 0, k);
                    l.add(vers(p.x, p.y, p.z, o));
                }
            }
            if (l.size() > 2) {
                g.soie(l, j == 2 ? 0.14 : 0.08, 0.7 * e, tint, j == 2 ? PERLE : LILAS, true);
            }
        }
        // its shadow of light on the ground: where it passes, and how low
        List<Vec3> sol = new ArrayList<>();
        for (int i = 0; i <= 12; i++) {
            Vec3 p = Thalven.vol(Math.max(0.06, u - 0.33 * i / 12), k);
            sol.add(vers(p.x, 0.06, p.z, o));
        }
        g.soie(sol, 0.22, 0.45 * e, tint, tint, true);
    }

    private static void lances(Plume g, Thalven c, Pas here, double t, double now) {
        double blaze = entre(t, 0.02, 0.5, 0.97, 1.6);
        if (blaze > 0.02) {
            List<Vec3> l = new ArrayList<>();
            for (int i = 0; i <= 28; i++) {
                double a = (i / 28.0 - 0.5) * 2.55;
                l.add(vers(Math.sin(a) * 3.5, 3.13 + Math.cos(a) * 2.83, -0.41 - 0.38 * Math.cos(a), here));
            }
            g.soie(l, 0.12, blaze, VIOLET, OR, false);
        }
        List<Vec3> marks = null;
        for (Signe s : SIGNES) {
            if (s.who == c.getId() && s.kind == Thalven.SIGNE_LANCE && Math.abs(s.from - c.clipStart()) < 40) {
                marks = s.where;
            }
        }
        for (int n = 0; n < 5; n++) {
            double a = (n - 2) * 0.527, go = 0.926 + 0.174 * n, land = go + Thalven.LANCE, setup = entre(t, 0.03 + 0.057 * n, 0.45 + 0.06 * n, land + 0.18, land + 0.42);
            Vec3 src = vers(Math.sin(a) * 3.52, 3.13 + Math.cos(a) * 2.83, -0.41 - 0.38 * Math.cos(a), here), dst = marks == null ? vers((n - 2) * 1.9, 0, 9, here) : marks.get(Math.min(n, marks.size() - 1));
            double fly = Mth.clamp((t - go) / Thalven.LANCE, 0, 1), way = 0.167 * fly + 0.833 * fly * fly;
            if (setup > 0.02) {
                Vec3 p = src.lerp(dst, way).add(0, 0.7 * Math.sin(way * Math.PI), 0), d = dst.subtract(src).normalize();
                lance(g, p, d, setup, now + n);
                if (t > go) {
                    List<Vec3> l = new ArrayList<>();
                    for (int i = 0; i <= 12; i++) {
                        double v = Math.max(0, way - 0.05 * i);
                        l.add(src.lerp(dst, v).add(0, 0.7 * Math.sin(v * Math.PI), 0));
                    }
                    g.soie(l, 0.2, 0.8 * (1 - lisse((t - land) / 0.18)), VIOLET, PERLE, true);
                }
            }
            if (marks != null) {
                double warn = entre(t, 0.55, 0.75, go + 0.38, land + 0.08);
                g.arc(dst.add(0, 0.04, 0), 1.55, 0.06, 0, Math.PI * 2, OR, warn, 0);
                g.arc(dst.add(0, 0.045, 0), 1.55 * Mth.clamp((t - 0.55) / (land - 0.55), 0, 1), 0.04, 0, Math.PI * 2, LILAS, warn, 0);
                g.choc(dst, t - land, 2.1, n % 2 == 0 ? VIOLET : OR);
            }
        }
    }

    /** A lance of amethyst and gold, its point ahead. */
    private static void lance(Plume g, Vec3 tip, Vec3 d, double k, double now) {
        Vec3 x = d.cross(new Vec3(0, 1, 0)).normalize(), y = x.cross(d);
        Vec3 butt = tip.subtract(d.scale(2.3 * k)), neck = tip.subtract(d.scale(0.72 * k));
        for (int i = 0; i < 4; i++) {
            double a = Math.PI * 0.5 * i + now * 0.1, b = a + Math.PI * 0.5;
            Vec3 u = x.scale(Math.cos(a)).add(y.scale(Math.sin(a))), v = x.scale(Math.cos(b)).add(y.scale(Math.sin(b)));
            g.quad(neck.add(u.scale(0.055)), neck.add(v.scale(0.055)), butt.add(v.scale(0.03)), butt.add(u.scale(0.03)), 0x5A2A90, VIOLET, k, k);
            g.quad(neck.add(u.scale(0.20 * k)), neck.add(v.scale(0.20 * k)), tip, tip, i % 2 == 0 ? LILAS : VIOLET, PERLE, k, k);
            g.quad(neck.add(u.scale(0.20 * k)), neck.add(v.scale(0.20 * k)), neck.subtract(d.scale(0.32 * k)), neck.subtract(d.scale(0.32 * k)), OR, OR, k, k);
        }
        for (int s = -1; s <= 1; s += 2) {
            Vec3 w = neck.add(x.scale(0.05 * s)), e = neck.add(x.scale(0.40 * s * k)).subtract(d.scale(0.35 * k));
            g.quad(w, w.subtract(d.scale(0.18)), e, e, OR, PERLE, k, k);
        }
    }

    /** The two waves; before each, the way out is drawn in gold on the ground, and stays until it has passed. */
    private static void ondes(Plume g, Pas o, double t, double now) {
        for (int i = 0; i < 2; i++) {
            double age = t - Thalven.ONDES[i], safe = i == 0 ? Thalven.COULOIR : -Thalven.COULOIR, k = entre(age, -1.05, -0.75, 0.7, 1.2);
            if (k < 0.01) {
                continue;
            }
            double yaw = -Math.toRadians(o.yaw);                 // (the pen's angles grow toward +X from +Z, as his left hand)
            double mid = yaw + safe, a0 = mid + Thalven.OUVERTURE, open = Math.PI * 2 - 2 * Thalven.OUVERTURE;
            Vec3 c = o.at.add(0, 0.06, 0);
            for (int s = -1; s <= 1; s += 2) {
                double a = mid + s * Thalven.OUVERTURE;
                Vec3 d = new Vec3(Math.sin(a), 0, Math.cos(a)), w = new Vec3(d.z, 0, -d.x).scale(0.07);
                g.quad(c.add(d.scale(1.3)).subtract(w), c.add(d.scale(1.3)).add(w), c.add(d.scale(14)).add(w), c.add(d.scale(14)).subtract(w), OR, OR, k, 0.7 * k);
                g.quad(c.add(d.scale(1.3)), c.add(d.scale(14)), c.add(d.scale(14)).add(0, 0.9, 0), c.add(d.scale(1.3)).add(0, 0.9, 0), OR, OR, 0.38 * k, 0);
            }
            for (int j = 0; j < 9; j++) {
                double r = 2 + j * 1.35 + (now * 0.08 % 1.35);
                g.arc(c, r, 0.05, mid - Thalven.OUVERTURE * 0.72, Thalven.OUVERTURE * 1.44, OR, k * 0.55 * (1 - r / 15), 0);
            }
            for (int j = 1; j <= 3; j++) {
                g.arc(c, j * 2.35, 0.04, a0, open, VIOLET, 0.7 * k * (age < 0 ? 1 : 0.4), 0);
            }
            if (age < 0) {
                for (int j = 0; j < 34; j++) {
                    double a = a0 + open * j / 33.0, r = 7.1;
                    Vec3 p = c.add(Math.sin(a) * r, -0.05, Math.cos(a) * r);
                    g.gemme(p, p.add(0, k * (0.25 + 0.4 * (j * 7 % 5) / 5.0), 0), 0.09, j, k);
                }
                continue;
            }
            double r = age * Thalven.VITESSE, e = 1 - lisse((r - 11) / 4);
            if (e <= 0) {
                continue;
            }
            g.arc(c, r, 0.22, a0, open, PERLE, e, 0);
            g.arc(c, r, 0, a0, open, i == 0 ? LILAS : VIOLET, 0.85 * e, 2.1);
            g.arc(c, Math.max(0.1, r - 0.9), 0, a0, open, VIOLET, 0.45 * e, 1.3);
            for (int j = 0; j < 58; j++) {
                double u = (j * 1763 + 576) % 97 / 97.0, a = a0 + open * j / 57.0, q = r - 0.5 * u;
                if (q < 1.3) {
                    continue;
                }
                double h = (0.8 + 1.4 * u) * lisse((q - 1.3) / 1.5) * Math.min(1, e * 1.4);
                Vec3 d = new Vec3(Math.sin(a), 0, Math.cos(a)), p = c.add(d.scale(q)).add(0, -0.1, 0);
                g.gemme(p, p.add(d.scale(0.35)).add(0, h, 0), 0.21, j, Math.min(1, e * 1.4));
            }
        }
    }

    /** The eclipse behind him: a disc of night, a violet rim, a thread of gold. */
    private static void couronne(Plume g, Pas here, double now, double power) {
        int n = 44;
        java.util.function.BiFunction<Double, Double, Vec3> on = (a, r) -> vers(0.14 + r * Math.cos(a), 3.32 + r * Math.sin(a), -1.47 + 0.2 * Math.sin(a * 3 + now * 0.05), here);
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n, b = Math.PI * 2 * (i + 1) / n;
            g.quad(on.apply(a, 0.0), on.apply(b, 0.0), on.apply(b, 2.05), on.apply(a, 2.05), NUIT, NUIT, 0.5 * power, 0.75 * power);
            g.quad(on.apply(a, 2.05), on.apply(b, 2.05), on.apply(b, 2.35), on.apply(a, 2.35), LILAS, VIOLET, 0.9 * power, 0);
            g.quad(on.apply(a, 2.48), on.apply(b, 2.48), on.apply(b, 2.54), on.apply(a, 2.54), OR, OR, 0.8 * power, 0.8 * power);
        }
        for (int j = 0; j < 3; j++) {
            double a = now * 0.0225 + j * 2.1;
            g.eclat(on.apply(a, 2.3), 0.7, j == 0 ? OR : LILAS, 0.8 * power);
        }
    }

    /** What held him goes: ribbons that rise, then the flash the traveller comes out of. */
    private static void liberation(Plume g, Thalven c, Vec3 at, float yaw, double t, double now) {
        double k = entre(t, 1.7, 3.0, 3.9, 4.4);
        for (int j = 0; j < 4; j++) {
            List<Vec3> l = new ArrayList<>();
            for (int i = 0; i <= 30; i++) {
                double v = i / 30.0, a = v * 6.6 + j * Math.PI * 0.5 + now * 0.16, r = (1.9 - 0.9 * lisse((t - 3) / 1.2)) * (1 - 0.35 * v);
                l.add(at.add(Math.sin(a) * r, 0.1 + v * (3.4 - 1.2 * lisse((t - 3) / 1.2)), Math.cos(a) * r));
            }
            g.soie(l, 0.15, 0.8 * k, j % 2 == 0 ? OR : VIOLET, PERLE, false);
        }
        g.arc(at.add(0, 0.05, 0), 2.27, 0.08, 0, Math.PI * 2, OR, k, 0);
        g.arc(at.add(0, 0.03, 0), 1.8, 0, 0, Math.PI * 2, OR, 0.6 * k, 1.3);
        float[] p = c.species().fxAt("thalven.liberation@paume", (float) t);
        double h = entre(t, 1.6, 2.6, 3.2, 3.8);
        if (p != null && h > 0.02) {
            g.eclat(Thalven.vers(p[0], p[1], p[2], at, yaw), 1.3, LILAS, h);
        }
        double f = lisse((t - 3.7) / 0.55);
        g.eclat(at.add(0, 1.3, 0), 3.4 * f, OR, f);
        g.eclat(at.add(0, 1.3, 0), 2.4 * f, PERLE, f);
    }

    private static void voyageur(Plume g, VoyageurLibere v, float partial, double now) {
        if (!v.clip().equals("voyageur.releve")) {
            return;
        }
        double t = (now - v.clipStart()) / 20;
        Vec3 at = v.getPosition(partial);
        double f = 1 - lisse(t / 0.8), k = entre(t, -0.1, 0, 1.6, 2.6);
        g.eclat(at.add(0, 1.2, 0), 3.4 * f + 0.2, OR, f);
        g.eclat(at.add(0, 1.2, 0), 2.4 * f + 0.1, PERLE, f);
        for (int j = 0; j < 3; j++) {
            List<Vec3> l = new ArrayList<>();
            for (int i = 0; i <= 24; i++) {
                double u = i / 24.0, a = j * 2.0944 + u * 5 + now * 0.25, r = 1.5 * (1 - u) + 0.35;
                l.add(at.add(Math.sin(a) * r, 0.1 + 2.0 * u, Math.cos(a) * r));
            }
            g.soie(l, 0.1, 0.7 * k, j == 0 ? OR : LILAS, PERLE, false);
        }
        g.arc(at.add(0, 0.05, 0), 1.4 + t * 0.4, 0.05, 0, Math.PI * 2, OR, k, 0);
    }
}
