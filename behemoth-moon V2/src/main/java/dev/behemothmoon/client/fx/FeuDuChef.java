package dev.behemothmoon.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.ChefDesLegions;
import dev.behemothmoon.creature.OmbreDuBras;
import dev.behemothmoon.network.BMNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * v2.36.0 - the Lord of the Legions' fire, after the lot's own drawings (ChatGPT V6, client/Feu.java: the same shapes, the same
 * three colours - orange, red, black): the pillar of his forms, the light his sword leaves, the split ground, the crescents,
 * the breath of his pauldron, the freed dragon, the black sun and its waves. What changed: it is fed by what really happens in
 * the game (where he is, where he was, where the server said the dragon falls), and drawn in the world, not on him.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class FeuDuChef {
    private static final ResourceLocation WHITE = new ResourceLocation("textures/misc/white.png");
    private static final double U = ChefDesLegions.U;

    private record Spark(int who, int kind, double from, int level, Vec3 at, float yaw) {
    }

    private record Step(double time, Vec3 at, float yaw) {
    }

    private static final List<Spark> SPARKS = new ArrayList<>();
    private static final Map<Integer, ArrayDeque<Step>> PATH = new HashMap<>();
    private static int count;

    /** The strokes of his sword: clip, from, to (the clip's own seconds). */
    private static final Map<String, float[][]> CUTS = Map.ofEntries(Map.entry("chef.taille", new float[][]{{0.26F, 0.52F}}), Map.entry("chef.revers", new float[][]{{0.10F, 0.42F}}),
            Map.entry("chef.tournante", new float[][]{{0.10F, 0.50F}}), Map.entry("chef.croisee", new float[][]{{0.17F, 0.43F}, {0.47F, 0.74F}}), Map.entry("chef.bondissante", new float[][]{{0.24F, 0.56F}}),
            Map.entry("chef.crochet", new float[][]{{0.18F, 0.48F}}), Map.entry("chef.fendoir", new float[][]{{0.42F, 0.62F}}), Map.entry("chef.plongeon", new float[][]{{0.66F, 0.92F}}),
            Map.entry("chef.salve_infernale", new float[][]{{0.30F, 0.60F}, {0.84F, 1.10F}, {1.30F, 1.60F}, {1.90F, 2.10F}}), Map.entry("chef.contre", new float[][]{{0.74F, 0.98F}}),
            Map.entry("chef.cendres", new float[][]{{0.14F, 0.42F}, {0.58F, 0.88F}}), Map.entry("chef.execution", new float[][]{{0.94F, 1.18F}}), Map.entry("chef.poigne", new float[0][]),
            Map.entry("chef.eclipse", new float[][]{{2.45F, 2.78F}}));

    private FeuDuChef() {
    }

    /** Pieces drawn in the last frame (the CI reads it). */
    public static int drawn() {
        return count;
    }

    public static void begin(BMNetwork.ValSpell m) {
        SPARKS.add(new Spark(m.caster(), m.kind(), m.start(), m.whom().get(0), m.where().get(0), m.where().size() > 1 ? (float) m.where().get(1).x : 0));
    }

    /** Where the freed dragon falls, for the head drawn with the model (GlbCreatureRenderer): its shift from the clip's own way. */
    public static Vector3f dragon(ChefDesLegions c, float partial) {
        if (!c.sourceClip().equals("chef.essor")) {
            return null;
        }
        for (Spark s : SPARKS) {
            if (s.kind == 33 && s.who == c.getId()) {
                float yaw = Mth.rotLerp(partial, c.yBodyRotO, c.yBodyRot) * Mth.DEG_TO_RAD, t = c.sourceTime(partial);
                Vec3 v = s.at.subtract(c.getPosition(partial));
                double k = Math.cos(yaw), n = Math.sin(yaw), x = v.x * k + v.z * n, z = -v.x * n + v.z * k;
                float w = smooth((t - 1.6F) / 2.0F) * (1 - smooth((t - 4.35F) / 1.2F));
                return new Vector3f((float) (x + 13 * U) * w, (float) v.y * w, (float) (z - 313 * U) * w);
            }
        }
        return null;
    }

    private static float smooth(double v) {
        double u = Mth.clamp(v, 0, 1);
        return (float) (u * u * (3 - 2 * u));
    }

    private static double window(double t, double a, double b, double c, double d) {
        return smooth((t - a) / (b - a)) * (1 - smooth((t - c) / (d - c)));
    }

    @SubscribeEvent
    public static void out(ClientPlayerNetworkEvent.LoggingOut e) {
        SPARKS.clear();
        PATH.clear();
    }

    // ------------------------------------------------------------------ the pen

    private static final class Pen {
        final VertexConsumer v;
        final Matrix4f m;
        final Vec3 cam;
        Vec3 at = Vec3.ZERO;
        float yaw;
        int level = 1;

        Pen(VertexConsumer v, Matrix4f m, Vec3 cam) {
            this.v = v;
            this.m = m;
            this.cam = cam;
        }

        Pen on(Vec3 at, float yaw, int level) {
            this.at = at;
            this.yaw = yaw;
            this.level = Mth.clamp(level, 1, 3);
            return this;
        }

        /** The lot's three inks: orange, red, then black with red hearts. */
        void dot(Vec3 world, double alpha, int g0) {
            boolean ink = level == 3 && g0 < 17;
            int r = ink ? 9 : 255, g = ink ? 1 : level == 1 ? Math.min(255, g0 + 21) : level == 2 ? g0 / 3 : g0 / 10, b = ink ? 14 : level == 1 ? 7 : level == 2 ? 23 : 38;
            v.vertex(m, (float) (world.x - cam.x), (float) (world.y - cam.y), (float) (world.z - cam.z)).color(r, g, b, (int) (255 * Mth.clamp(alpha * (ink ? 1.44 : 1), 0, 1)))
                    .uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
        }

        void sheetW(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double low, double high, int g) {
            count++;
            dot(a, low, g);
            dot(b, low, g);
            dot(c, high, g);
            dot(d, high, g);
        }

        Vec3 w(Vec3 p) {
            return ChefDesLegions.local2(p, at, yaw);
        }

        void sheet(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double low, double high, int g) {
            sheetW(w(a), w(b), w(c), w(d), low, high, g);
        }

        void arc(Vec3 p, double r, double angle, double open, double w, double k) {
            if (k <= 0.01) {
                return;
            }
            int n = Math.max(14, (int) (open * 10));
            for (int i = 0; i < n; i++) {
                double a = angle + open * i / n, b = angle + open * (i + 1) / n, f = open < 6 ? w * Math.sin(Math.PI * (i + 0.5) / n) : w;
                sheet(p.add(pol(a, r - f, 0)), p.add(pol(b, r - f, 0)), p.add(pol(b, r + f, 0)), p.add(pol(a, r + f, 0)), k, k, 36);
            }
        }

        void ring(double x, double z, double r, double w, double a) {
            arc(new Vec3(x, 1.2, z), r, 0, Math.PI * 2, w, a);
        }

        void flame(Vec3 p, double a, double r, double h, double w, double op) {
            if (op <= 0.01 || h <= 0.1) {
                return;
            }
            Vec3 base = p.add(pol(a, r, 0)), top = p.add(pol(a + 0.22, r * 0.89, h)), edge = pol(a + Math.PI * 0.5, w, 0);
            sheet(base.subtract(edge), base.add(edge), top.add(edge.scale(0.13)), top, op, 0.01, 12);
            sheet(base.subtract(edge.scale(0.5)), base.add(edge.scale(0.5)), base.lerp(top, 0.65), base.lerp(top, 0.64), op, 0.04, 98);
        }

        /** The ground broken by a blow, and the flames that come out of it. */
        void shock(Vec3 p, double age, double size) {
            if (age < 0 || age >= 40) {
                return;
            }
            double k = Math.min(1, (40 - age) / 20), ray = size * smooth(age / 6);
            if (age < 12) {
                arc(p, size * 1.12 * smooth(age / 12), 0, Math.PI * 2, 4.7 * (1 - age / 12), 1 - age / 12);
            }
            for (int i = 0; i < 14; i++) {
                double a = 2.399 * i, r = ray * (0.8 + 0.2 * Math.sin(i * 17));
                Vec3 b = p;
                for (int j = 1; j <= 7; j++) {
                    Vec3 c = p.add(pol(a + 0.095 * Math.sin(j * 19 + i * 11), r * j / 7.0, 0.07)), w = pol(a + Math.PI * 0.5, (8 - j) * 0.46, 0);
                    sheet(b.subtract(w), b.add(w), c.add(w.scale(0.81)), c.subtract(w.scale(0.81)), 0.98 * k, 0.8 * k, 103);
                    b = c;
                    if (j % 2 == 1 && age > j * 0.45 && age < j * 0.45 + 15) {
                        double h = Math.sin((age - j * 0.45) / 15 * Math.PI);
                        flame(c, a, 0.01, h * (32 + 24 * Math.sin(i * 12.0 + j * 8)), 6, h);
                    }
                }
            }
        }
    }

    private static Vec3 pol(double angle, double r, double h) {
        return new Vec3(Math.sin(angle) * r, h, Math.cos(angle) * r);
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
        SPARKS.removeIf(s -> now - s.from > 70 || now < s.from - 40);
        List<Entity> who = new ArrayList<>();
        for (Entity x : mc.level.entitiesForRendering()) {
            if (x instanceof ChefDesLegions || x instanceof OmbreDuBras) {
                who.add(x);
            }
        }
        if (who.isEmpty()) {
            PATH.clear();
            if (SPARKS.isEmpty()) {
                return;
            }
        }
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        RenderType type = RenderType.entityTranslucentEmissive(WHITE, false);
        PoseStack ps = e.getPoseStack();
        Pen g = new Pen(buffers.getBuffer(type), ps.last().pose(), e.getCamera().getPosition());
        for (Entity x : who) {
            if (x instanceof ChefDesLegions c) {
                lord(g, c, partial, now);
            } else if (x instanceof OmbreDuBras o) {
                shade(g, o, partial, now);
            }
        }
        for (Spark s : SPARKS) {
            double q = now - s.from;
            if (s.kind >= 30 && s.kind <= 32) {
                crescent(g.on(s.at, s.yaw, s.level), s.kind - 30, q);
            } else if (s.kind == 33) {
                g.on(s.at, 0, s.level);
                // the place the dragon will strike, then the strike
                double k = window(q, 0, 8, 17, 20);
                g.ring(0, 0, 63 + 30 * (1 - smooth(q / 18)), 1.6, k);
                g.ring(0, 0, 40, 0.8, k * 0.7);
                g.shock(new Vec3(0, 1.2, 0), q - 19.4, 105);
            }
        }
        buffers.endBatch(type);
    }

    private static void lord(Pen g, ChefDesLegions c, float partial, double now) {
        Vec3 at = c.getPosition(partial);
        float yaw = Mth.rotLerp(partial, c.yBodyRotO, c.yBodyRot);
        ArrayDeque<Step> path = PATH.computeIfAbsent(c.getId(), k -> new ArrayDeque<>());
        path.addFirst(new Step(now, at, yaw));
        while (path.size() > 400 || !path.isEmpty() && now - path.peekLast().time > 12) {
            path.removeLast();
        }
        String clip = c.clip();
        double tc = (now - c.clipStart()) / 20.0, t = c.sourceTime(partial) * 20;
        int level = Math.max(1, c.phase());
        g.on(at, yaw, level);
        if (c.deathTime > 0) {
            // the fire leaves him
            double d = c.deathTime + partial, k = window(d, 24, 44, 78, 92);
            for (int i = 0; i < 30; i++) {
                g.flame(Vec3.ZERO, i * 2.4, 16 + 10 * Math.sin(i * 7), k * (70 + 40 * Math.sin(i * 5 + d * 0.3)), 6, 0.8 * k);
            }
            g.ring(0, 0, 60 * smooth((d - 40) / 20), 2, k);
            return;
        }
        cuts(g, c, clip, tc, now, path, level);
        switch (clip) {
            case "chef.garde" -> g.ring(0, 22, 6, 0.6, 0.64);
            case "chef.defi", "chef.fureur", "chef.feu_noir" -> pillar(g.on(at, yaw, clip.endsWith("defi") ? 1 : clip.endsWith("fureur") ? 2 : 3), t);
            case "chef.fendoir" -> rift(g, tc - 0.60, 10.5 / U);
            case "chef.plongeon" -> g.shock(new Vec3(0, 1.2, 3.0 / U), (tc - 0.92) * 20, 130);
            case "chef.foudre" -> {
                lightning(g, c, tc, path, now);
                g.on(at, yaw, level).shock(new Vec3(0, 1.2, 0.2 / U), (tc - 0.70) * 20, 118);
            }
            case "chef.salve_infernale" -> {
                double k = window(tc, 0.02, 0.18, 2.0, 2.2);
                float[] b = c.species().fxAt(clip + "@lame", (float) tc);
                if (b != null && k > 0) {
                    Vec3 p = new Vec3(b[0], b[1], b[2]).scale(1 / U), q = new Vec3(b[3], b[4], b[5]).scale(1 / U);
                    for (int j = 0; j < 21; j++) {
                        g.flame(p.lerp(q, j * 0.05), now * 0.24 + j * 2.4, 2, k * (11 + 7 * Math.sin(now * 0.72 + j * 4.6)), 4.9, k * 0.86);
                    }
                }
                g.shock(new Vec3(0, 1.2, 3.6 / U), (tc - 2.08) * 20, 96);
            }
            case "chef.souffle" -> breath(g, c, tc, now, at, yaw);
            case "chef.contre" -> g.arc(new Vec3(0, 68, 33), 31, -1.28, 2.56, 2.1, window(tc, 0.03, 0.14, 0.46, 0.62));
            case "chef.poigne" -> {
                double k = window(tc, 0.26, 0.38, 1.5, 1.66);
                float[] h = c.species().fxAt(clip + "@paume", (float) tc);
                if (h != null) {
                    g.arc(new Vec3(h[0], h[1], h[2]).scale(1 / U), 11, 0, Math.PI * 2, 0.8, k);
                    for (int i = 0; i < 9; i++) {
                        g.flame(new Vec3(h[0], h[1], h[2]).scale(1 / U), i * 0.7 + now * 0.2, 9, 12 * k, 3, k);
                    }
                }
            }
            case "chef.appel" -> {
                double q = window(tc, 0.1, 0.8, 1.9, 2.5);
                g.ring(0, 0, 70 * q, 1.6, q);
                for (int s : new int[]{-1, 1}) {
                    Vec3 p = new Vec3(107 * s, 1.0, 47);
                    g.arc(p, 44 * q, 0, Math.PI * 2, 1.4, q);
                    g.arc(p, 36 * q, s * now * 0.12, 5.75, 0.8, q);
                }
            }
            case "chef.cendres" -> {
                g.ring(0, 0, 104, 1, window(tc, 0.4, 0.8, 1.24, 1.40));
                double q = window(tc, 1.28, 1.34, 1.52, 1.86);
                if (q > 0) {
                    double r = 8.2 / U * (1 - Math.pow(1 - Mth.clamp((tc - 1.31) / 0.34, 0, 1), 2));
                    g.ring(0, 0, r, 4, q);
                    for (int i = 0; i < 48; i++) {
                        g.flame(Vec3.ZERO, i * 2.4, r, 49, 12, q);
                    }
                }
            }
            case "chef.dragon" -> beast(g, c, tc, now, at, yaw);
            case "chef.execution" -> {
                double q = window(tc, 0.1, 0.45, 1.02, 1.3), y = 61 + 4 * Math.sin(now * 0.25);
                g.ring(0, 85, 41, 1.5, q);
                g.sheet(new Vec3(-8, y, 85), new Vec3(0, y + 11, 85), new Vec3(8, y, 85), new Vec3(0, y - 11, 85), q, q, 89);
                g.shock(new Vec3(0, 1.0, 85), (tc - 1.14) * 20, 77);
            }
            case "chef.eclipse" -> eclipse(g, c, tc, now);
            default -> {
            }
        }
    }

    private static Step past(ArrayDeque<Step> path, double time) {
        Step b = null;
        for (Step s : path) {
            if (s.time <= time) {
                if (b == null) {
                    return s;
                }
                double f = (time - s.time) / Math.max(1.0E-4, b.time - s.time);
                return new Step(time, s.at.lerp(b.at, f), Mth.rotLerp((float) f, s.yaw, b.yaw));
            }
            b = s;
        }
        return b;
    }

    /** What the blade leaves behind it: the wound of light, as many bright edges as his form. */
    private static void cuts(Pen g, ChefDesLegions c, String clip, double tc, double now, ArrayDeque<Step> path, int level) {
        float[][] cuts = CUTS.get(clip);
        if (cuts == null) {
            return;
        }
        int tail = 14 + level;
        double dt = 0.0115;
        for (float[] w : cuts) {
            if (tc < w[0] || tc > w[1] + tail * dt) {
                continue;
            }
            Vec3 pb = null, pt = null;
            for (int k = 0; k <= tail; k++) {
                double at = tc - k * dt;
                if (at > w[1] || at < w[0]) {
                    pb = null;
                    continue;
                }
                float[] b = c.species().fxAt(clip + "@lame", (float) at);
                Step s = past(path, now - k * dt * 20);
                if (b == null || s == null) {
                    break;
                }
                double r = Math.toRadians(s.yaw), co = Math.cos(r), si = Math.sin(r);
                Vec3 lo = s.at.add(b[0] * co - b[2] * si, b[1], b[0] * si + b[2] * co), hi = s.at.add(b[3] * co - b[5] * si, b[4], b[3] * si + b[5] * co);
                if (pb != null) {
                    double f = 1 - (double) k / tail;
                    g.sheetW(pb, lo, hi, pt, 0.05 * f, 0.79 * f, 7);
                    for (int q = 0; q <= level; q++) {
                        double z = 1.018 + q * 0.042 + (0.061 + 0.013 * q) * (1 - f);
                        g.sheetW(pb.lerp(pt, z), lo.lerp(hi, z), lo.lerp(hi, z + 0.016), pb.lerp(pt, z + 0.016), 0.84 * f, 0.6 * f, 188);
                    }
                    g.sheetW(pb.lerp(pt, 0.90), lo.lerp(hi, 0.90), lo.lerp(hi, 0.97), pb.lerp(pt, 0.97), 0.95 * f, 0.7 * f, 141);
                }
                pb = lo;
                pt = hi;
            }
        }
    }

    /** The pillar of a form (the lot's "phase"). */
    private static void pillar(Pen g, double t) {
        if (t < 4 || t > 72) {
            return;
        }
        int n = g.level;
        double q = t - 19, a = Math.min(1, Math.min((t - 4) / 13.0, (72 - t) / 16.0)), wide = 0.75 + 0.25 * n;
        g.ring(0, 0, 65, 1.3, a);
        g.ring(0, 0, 59, 0.36, a);
        if (q <= 0) {
            return;
        }
        for (int j = 0; j < n; j++) {
            double d = q - j * 4.68;
            if (d > 0 && d < 18) {
                g.ring(0, 0, 17 + 158 * wide * (1 - Math.exp(-d * 0.16)), 2.2, 1 - d / 18);
            }
        }
        double h = a * Math.min(1, q * 0.32);
        int nb = 30 + 6 * n;
        for (int i = 0; i < nb; i++) {
            g.flame(Vec3.ZERO, i * 2 * Math.PI / nb + 0.067 * q, 35 + 8 * n + 7 * Math.sin(i * 12.0 + q * 0.35), h * (123 + 86 * n + 38 * Math.sin(i * 7.0 + q * 0.47)), 6.8, h * 0.47);
        }
        for (int j = 0; j < 2 + 2 * n; j++) {
            double angle = 2 * Math.PI * j / (2 + 2 * n) - q * 0.145;
            for (int i = 0; i < 36; i++) {
                double f = i / 36.0, e = (i + 1) / 36.0, y = h * (148 + 66 * n), l = 45 + 10 * n + 6 * Math.sin(q * 0.25 + j * 4), w = (4 + 2.6 * n) * Math.sin(Math.PI * (f + e) / 2);
                Vec3 p = pol(angle + f * (4.7 + 0.35 * j), l + 48 * Math.pow(1 - f, 5), y * f), d = pol(angle + e * (4.7 + 0.35 * j), l + 48 * Math.pow(1 - e, 5), y * e);
                g.sheet(p.add(0, -w, 0), d.add(0, -w, 0), d.add(0, w, 0), p.add(0, w, 0), 0.74 * h, 0.65 * h, 8);
                g.sheet(p.add(0, w, 0), d.add(0, w, 0), d.add(0, w * 1.25, 0), p.add(0, w * 1.25, 0), 0.90 * h, 0.41 * h, 162);
            }
        }
        for (int i = 0; i < 56 + 22 * n; i++) {
            double r = (56 + 35 * (i % (1 + n)) + 9 * Math.sin(i * 17.0)) * Math.min(1, q / 6.0);
            g.flame(Vec3.ZERO, i * 2.39996, r, h * wide * (31 + 21 * Math.sin(i * 3 + q * 0.5)), 10, h * 0.74);
        }
    }

    /** The split that runs ahead of a blow. */
    private static void rift(Pen g, double s, double length) {
        double q = s * 20;
        if (q < 0 || q > 30) {
            return;
        }
        double a = Math.min(1, (30 - q) / 14.0);
        Vec3 p0 = new Vec3(0, 1.3, 58);
        int n = 26;
        for (int j = 1; j <= n * Math.min(1, q / 6.8); j++) {
            Vec3 p1 = new Vec3(4 * Math.sin(j * 39.0), 1.3, 58 + j * (length + 20) / n);
            double w = Math.sin(j * Math.PI / (n + 1)) * 8;
            g.sheet(p0.add(-w, 0, 0), p1.add(-w, 0, 0), p1.add(w, 0, 0), p0.add(w, 0, 0), a, 0.96 * a, 23);
            g.flame(p1, j * 2.4, 1, a * (22 + 14 * Math.sin(q * 0.67 + j * 11)), 7, a * 0.8);
            p0 = p1;
        }
    }

    /** He is gone, and there: two streaks through the air behind him. */
    private static void lightning(Pen g, ChefDesLegions c, double tc, ArrayDeque<Step> path, double now) {
        if (tc > 0.44 && tc < 1.0) {
            double op = 1 - smooth((tc - 0.68) / 0.3);
            Vec3 a = null;
            for (int l = 0; l <= 30; l++) {
                Step s = past(path, now - (tc - 0.42) * 20 * l / 30.0);
                if (s == null) {
                    break;
                }
                Vec3 b = s.at.add(0, 2.0 + 0.35 * Math.sin(l * 1.7 + now), 0);
                if (a != null) {
                    double w = 0.55 * (1 - l / 34.0);
                    g.sheetW(a.add(0, -w, 0), b.add(0, -w, 0), b.add(0, w, 0), a.add(0, w, 0), op, 0.87 * op, 19);
                    g.sheetW(a.add(0, -w * 0.3, 0), b.add(0, -w * 0.3, 0), b.add(0, w * 0.3, 0), a.add(0, w * 0.3, 0), op, op, 200);
                }
                a = b;
            }
        }
        if (tc < 0.42) {
            for (int j = 0; j < 3; j++) {
                g.arc(new Vec3(0, 1.2, 0), 18 + 11 * j, now * 0.3 + j, 5.74, 1.3, Math.min(1, tc * 4));
            }
        }
    }

    private static void crescent(Pen g, int j, double q) {
        if (q < 0 || q > ChefDesLegions.FLIGHT) {
            return;
        }
        double end = ChefDesLegions.FLIGHT, op = Math.min(1, Math.min((q + 0.39) / 1.4, (end - q) / 4.0));
        Vec3 b = ChefDesLegions.crescent(j, q, -1.41), u = b.add(0, 0, -13);
        for (int k = 1; k <= 44; k++) {
            double a = -1.41 + k * 2.82 / 44, l = (26 + 66 * smooth(q / 3.4)) * (0.2 + 0.8 * Math.cos(a));
            Vec3 c = ChefDesLegions.crescent(j, q, a), d = c.add(0, 0, -l * (0.9 + 0.08 * Math.sin(12 * k + q * 1.1)));
            g.sheet(b, c, d, u, 0.82 * op, 0.015, 8);
            g.sheet(b, c, c.add(0, 0, -4), b.add(0, 0, -4), op, 0.63 * op, 210);
            Vec3 w = j == 2 ? new Vec3(2.1, 0, 0) : new Vec3(0, 2.1, 0);
            g.sheet(b.add(w), c.add(w), c.subtract(w), b.subtract(w), op, op * 0.86, 162);
            b = c;
            u = d;
        }
    }

    private static void breath(Pen g, ChefDesLegions c, double tc, double now, Vec3 at, float yaw) {
        float[] h = c.species().fxAt("chef.souffle@gueule", (float) tc);
        if (h == null || tc < 0.1 || tc > 2.7) {
            return;
        }
        Vec3 p = new Vec3(h[0], h[1], h[2]).scale(1 / U);
        if (tc < 0.6) {
            for (int i = 0; i < 8; i++) {
                g.flame(p, i * 2.4 + now, now % 2, 9, 3, smooth((tc - 0.1) / 0.4));
            }
        }
        double op = smooth((tc - 0.5) / 0.12) * smooth((2.5 - tc) / 0.3);
        if (op <= 0) {
            return;
        }
        double far = ChefDesLegions.BREATH / U * ChefDesLegions.jet((float) tc);
        Vec3 v = new Vec3(p.x * 0.4, 14, ChefDesLegions.BREATH / U);
        Vec3 wa = g.w(p), wb = g.w(v);
        var hit = c.level().clip(new ClipContext(wa, wb, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, c));
        double stop = Math.min(far / (ChefDesLegions.BREATH / U), hit.getType() == HitResult.Type.MISS ? 1 : wa.distanceTo(hit.getLocation()) / wa.distanceTo(wb));
        for (int j = 0; j < 14; j++) {
            Vec3 a = p, edge = p;
            for (int k = 0; k <= 24; k++) {
                double q = stop * k / 24.0, angle = j * 2.4 + q * (7 + j % 4) + now * 0.185, r = (5 + q * (63 + 9 * Math.sin(now * 0.73 + j))) * (1.0 + 0.129 * Math.sin(q * 22 - now * 0.93 + j));
                Vec3 n = new Vec3(Math.sin(angle), Math.cos(angle), 0), b = p.lerp(v, q).add(n.scale(r * (0.18 + 0.029 * j))), rim = b.add(n.scale(r * 0.51));
                if (k > 0) {
                    g.sheet(a, b, rim, edge, op * 0.71, op * 0.09, j % 3 == 0 ? 165 : 7);
                    g.sheet(edge, rim, b.lerp(rim, 0.91), a.lerp(edge, 0.91), op * 0.73, op * 0.23, 127);
                }
                a = b;
                edge = rim;
            }
        }
        Vec3 last = p.lerp(v, stop);
        for (int i = 0; i < 26; i++) {
            g.flame(new Vec3(last.x, Math.max(1, last.y - 14), last.z), i * 2.39, 30 + 22 * Math.sin(i * 4.78), op * (40 + 20 * Math.sin(now * 0.76 + i * 11)), 12, op * smooth((tc - 0.8) / 0.2));
        }
    }

    /** The dragon out of his pauldron: its wings and its wake, on the way bent to its prey. */
    private static void beast(Pen g, ChefDesLegions c, double tc, double now, Vec3 at, float yaw) {
        double q = window(tc, 0.25, 0.5, 2.5, 2.9);
        if (q <= 0) {
            return;
        }
        Vec3 p = flight(c, tc), d = flight(c, tc + 0.03).subtract(flight(c, tc - 0.03));
        d = d.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : d.normalize();
        Vec3 right = new Vec3(d.z, 0, -d.x);
        right = right.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : right.normalize();
        double beat = Math.sin(now * 0.55);
        for (int s : new int[]{1, -1}) {
            Vec3 ax = right.scale(s * q), a = p.add(ax.scale(10)).subtract(d.scale(12)), b = a.add(ax.scale(29)).add(0, 23 + 14 * beat, 0).subtract(d.scale(8)),
                    e = b.add(ax.scale(39)).add(0, 24 + 26 * beat, 0).subtract(d.scale(17)), f = a.add(0, -8, 0).subtract(d.scale(27));
            g.sheet(a, b, e, f, 0.88 * q, 0.57 * q, 8);
            g.sheet(a, b, b.add(0, 2, 0), a.add(0, 2, 0), q, q, 126);
            for (int i = 0; i < 5; i++) {
                Vec3 u = e.lerp(f, i * 0.2).subtract(d.scale(5 * i));
                g.sheet(b, u, u.add(0, 1.4, 0), b.add(0, 1.4, 0), q, q, 105);
            }
        }
        for (int j = 0; j < 16; j++) {
            Vec3 a = flight(c, tc - j * 0.024), b = flight(c, tc - (j + 1) * 0.024), w = right.scale(10 - j * 0.6);
            g.sheet(a.subtract(w), a.add(w), b.add(w), b.subtract(w), q * (1 - j / 16.0), q * (1 - j / 16.0), 24);
        }
    }

    private static Vec3 flight(ChefDesLegions c, double tc) {
        float[] h = c.species().fxAt("chef.dragon@dragon", (float) Math.max(0, tc));
        if (h == null) {
            return Vec3.ZERO;
        }
        Vector3f s = shiftAt(c, c.species().sourceTime("chef.dragon", (float) Math.max(0, tc)));
        return new Vec3(h[0] + s.x, h[1] + s.y, h[2] + s.z).scale(1 / U);
    }

    private static Vector3f shiftAt(ChefDesLegions c, float t) {
        for (Spark s : SPARKS) {
            if (s.kind == 33 && s.who == c.getId()) {
                float yaw = c.yBodyRot * Mth.DEG_TO_RAD;
                Vec3 v = s.at.subtract(c.position());
                double k = Math.cos(yaw), n = Math.sin(yaw), x = v.x * k + v.z * n, z = -v.x * n + v.z * k;
                float w = smooth((t - 1.6F) / 2.0F) * (1 - smooth((t - 4.35F) / 1.2F));
                return new Vector3f((float) (x + 13 * U) * w, (float) v.y * w, (float) (z - 313 * U) * w);
            }
        }
        return new Vector3f();
    }

    private static void eclipse(Pen g, ChefDesLegions c, double tc, double now) {
        double q = window(tc, 0.7, 1.6, 2.5, 2.8);
        // the black sun behind him
        if (q > 0) {
            Vec3 o = new Vec3(0, 78, -71);
            double r = 148 * q;
            int keep = g.level;
            for (int i = 0; i < 96; i++) {
                double a = 6.2831853 * i / 96, b = 6.2831853 * (i + 1) / 96;
                Vec3 l = new Vec3(Math.sin(a), Math.cos(a), 0), m = new Vec3(Math.sin(b), Math.cos(b), 0), p = o.add(l.scale(r)), s = o.add(m.scale(r));
                g.sheet(o, p, s, o, 0.84 * q, 0.91 * q, 7);
                g.sheet(p, s, s.add(m.scale(4)), p.add(l.scale(4)), q, q, 85);
                if (i % 3 == 0) {
                    g.sheet(p, s, o.add(l.add(m).normalize().scale(r * (1.22 + 0.12 * Math.cos(8 * a + now * 0.34)))), p, q, q, 120);
                }
            }
            g.level = keep;
        }
        // on the ground he left
        double y = 0;
        float[] r0 = c.species().fxAt("chef.eclipse@racine", (float) tc);
        if (r0 != null && tc < 2.85) {
            y = -r0[1] / U;
        }
        Vec3 sol = new Vec3(0, 1.3 + y, 0);
        g.arc(sol, 126 + 37 * q, 0, 2 * Math.PI, 1.5, window(tc, 0.3, 0.9, 2.7, 2.95));
        g.arc(sol, 100, now * 0.05, 5.6, 1.0, window(tc, 0.3, 0.9, 2.7, 2.95));
        Vec3 at = new Vec3(0, 1.3 + y, 2.6 / U);
        g.shock(at, (tc - 2.78) * 20, 165);
        for (int j = 0; j < 3; j++) {
            double a = (tc - ChefDesLegions.WAVES[j]) * 20, r = ChefDesLegions.ring(j, a);
            if (r < 0) {
                continue;
            }
            double k = window(a, 0, 1, 13, 20);
            g.arc(at, r / U, 0, 2 * Math.PI, 8, k);
            for (int m = 0; m < 73; m++) {
                g.flame(at, m * 2.4, r / U, (45 + j * 17) * (1 + 0.31 * Math.cos(m * 21 + now)), 14, k);
            }
        }
    }

    // ------------------------------------------------------------------ the shades

    private static void shade(Pen g, OmbreDuBras o, float partial, double now) {
        Vec3 at = o.getPosition(partial);
        float yaw = Mth.rotLerp(partial, o.yBodyRotO, o.yBodyRot);
        double age = o.tickCount + partial, life = o.weaver() ? OmbreDuBras.LIFE_Y : OmbreDuBras.LIFE_K, k = Math.min(1, age / 8) * smooth((life - age) / 10);
        g.on(at, yaw, 3);
        double burst = window(age, 0, 5, 8, 16) + window(age, life - 14, life - 7, life - 3, life);
        g.ring(0, 0, 44 * k, 1.4, k);
        for (int i = 0; i < 40; i++) {
            double r = o.weaver() ? 16 : 25;
            g.flame(new Vec3(0, (i % 5) * 17 * k, 0), i * 2.4 + now * 0.05, r + 5 * Math.sin(i * 3 + now * 0.2), k * (22 + 12 * Math.sin(i * 7 + now * 0.4)) + burst * 60, 6, 0.55 * k + 0.4 * burst);
        }
        double t = age - OmbreDuBras.RISE;
        if (!o.weaver()) {
            g.shock(new Vec3(0, 1.2, 2.9 / U), t - 13, 190);
            return;
        }
        double p = window(t, 22, 26, 76, 82);
        LivingEntity aim = o.aimed();
        if (p > 0) {
            Vec3 a = at.add(0, 2.1, 0).add(Vec3.directionFromRotation(0, yaw).scale(0.8)), b = o.end(at.add(0, 2.1, 0), Vec3.directionFromRotation(o.pitchTo(aim), yaw)), d = b.subtract(a).normalize();
            Vec3 s = d.cross(new Vec3(0, 1, 0)).normalize(), u = s.cross(d);
            for (int j = 0; j < 8; j++) {
                double an = j * Math.PI / 4 + now * 0.25, w = 0.34 + 0.05 * Math.sin(now * 1.3 + j);
                Vec3 n = s.scale(Math.cos(an) * w).add(u.scale(Math.sin(an) * w)), m = s.scale(Math.cos(an + 0.8) * w).add(u.scale(Math.sin(an + 0.8) * w));
                g.sheetW(a.add(n.scale(0.4)), a.add(m.scale(0.4)), b.add(m), b.add(n), 0.8 * p, 0.8 * p, j % 2 == 0 ? 8 : 150);
                g.sheetW(a, a.add(n.scale(0.2)), b.add(n.scale(0.4)), b, p, p, 210);
            }
            g.on(b, 0, 3);
            for (int i = 0; i < 16; i++) {
                g.flame(Vec3.ZERO, i * 2.4, 10, 26 + 9 * Math.sin(i * 5 + now), 6, p);
            }
        }
    }

    // ------------------------------------------------------------------ embers in the air

    @SubscribeEvent
    public static void embers(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused()) {
            return;
        }
        var r = mc.level.random;
        for (Entity x : mc.level.entitiesForRendering()) {
            if (!(x instanceof ChefDesLegions c)) {
                continue;
            }
            int p = c.deathTime > 0 ? 3 : c.phase();
            for (int i = 0; i < p * 2; i++) {
                double a = r.nextDouble() * 6.2832, d = 0.5 + r.nextDouble() * 1.2;
                Vec3 q = c.position().add(Math.cos(a) * d, r.nextDouble() * 4.2, Math.sin(a) * d);
                var kind = p == 1 ? ParticleTypes.FLAME : p == 3 && r.nextInt(3) == 0 ? ParticleTypes.SMOKE : new DustParticleOptions(p == 3 && r.nextBoolean() ? new Vector3f(0.05F, 0.0F, 0.02F) : new Vector3f(1.0F, 0.05F, 0.05F), 1.3F);
                mc.level.addParticle(kind, q.x, q.y, q.z, 0, 0.03 + r.nextDouble() * 0.03, 0);
            }
            if (c.clip().equals("chef.course") && c.tickCount % 3 == 0) {
                mc.level.addParticle(ParticleTypes.LARGE_SMOKE, c.getX(), c.getY() + 0.1, c.getZ(), 0, 0.01, 0);
            }
        }
    }
}
