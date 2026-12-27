package dev.behemothmoon.client.fx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.ysmera.SpectreInfernal;
import dev.behemothmoon.ysmera.Ysmera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * v2.35.0 - Ysmera's magic in the world: her film's own shader (ChatGPT's lot V6, Magie/magie.vert and .frag, taken to the
 * game's matrices: shaders/core/ysmera_magic) and its own assembly (spells.py, parade.py), fed with what really happens -
 * her hands, the one the ray follows, where the server said the fire falls, who is chained, where the rifts open. Each
 * piece is drawn without a vertex buffer: the shader makes its geometry from the vertex and instance numbers.
 */
public final class YsmeraMagic {

    private static ShaderInstance shader;
    private static int vao;

    private record Bolt(Vec3 at, double impact, int phase, int index) {
    }

    private static final class Captive {
        final int who;
        final Vec3 at;
        final double taken;
        double free = Double.MAX_VALUE;
        double hit = -1000;
        double large = 1, haut = 1;

        Captive(int who, Vec3 at, double taken) {
            this.who = who;
            this.at = at;
            this.taken = taken;
        }
    }

    private record Arrival(Vec3 at, double from, int rank, int side) {
    }

    private record Ring(Vec3 from, double at, int boss) {
    }

    private static final List<Bolt> BOLTS = new ArrayList<>();
    private static final Map<Integer, Captive> CAPTIVES = new HashMap<>();
    private static final List<Arrival> ARRIVALS = new ArrayList<>();
    private static final List<Ring> RINGS = new ArrayList<>();
    private static final Map<SpectreInfernal, Vec3> BORN = new WeakHashMap<>();
    private static int count;

    private YsmeraMagic() {
    }

    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent
        public static void shaders(RegisterShadersEvent event) {
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(), BehemothMoon.id("ysmera_magic"), DefaultVertexFormat.POSITION), s -> shader = s);
            } catch (java.io.IOException e) {
                BehemothMoon.LOGGER.warn("[Behemoon] Ysmera's magic shader could not be loaded: {}", e.toString());
            }
        }
    }

    /** Pieces of magic drawn in the last frame (the CI reads it). */
    public static int drawn() {
        return count;
    }

    /** v2.38.0 - the Binding Bracelet puts her very chains on a creature, at its size. */
    public static void enchainer(LivingEntity prey, double now) {
        Captive c = new Captive(prey.getId(), prey.position(), now);
        c.large = Mth.clamp(prey.getBbWidth() / 0.75, 0.8, 5);
        c.haut = Mth.clamp(prey.getBbHeight() / 1.9, 0.7, 4);
        CAPTIVES.put(prey.getId(), c);
    }

    public static void serrer(int prey, double now) {
        Captive c = CAPTIVES.get(prey);
        if (c != null) {
            c.hit = now;
        }
    }

    public static void liberer(int prey, double now) {
        Captive c = CAPTIVES.get(prey);
        if (c != null) {
            c.free = now;
        }
    }

    static void begin(BMNetwork.ValSpell m) {
        Minecraft mc = Minecraft.getInstance();
        double now = m.start();
        switch (m.kind()) {
            case Ysmera.FX_BOLT -> {
                for (int i = 0; i < m.where().size(); i++) {
                    BOLTS.add(new Bolt(m.where().get(i), now + m.whom().get(1), m.whom().get(0), BOLTS.size() * 3 + i));
                }
            }
            case Ysmera.FX_CHAIN -> CAPTIVES.put(m.whom().get(0), new Captive(m.whom().get(0), m.where().get(0), now));
            case Ysmera.FX_FREE -> {
                Captive c = CAPTIVES.get(m.whom().get(0));
                if (c != null) {
                    c.free = now;
                }
            }
            case Ysmera.FX_CHAIN_HIT -> {
                Captive c = CAPTIVES.get(m.whom().get(0));
                if (c != null) {
                    c.hit = now;
                }
            }
            case Ysmera.FX_ARRIVAL -> ARRIVALS.add(new Arrival(m.where().get(0), now, m.whom().get(0), m.whom().get(1)));
            case Ysmera.FX_SHIELD -> RINGS.add(new Ring(m.where().get(0), now, m.caster()));
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ the film's helpers

    private static float cut(double v, double l, double h) {
        double u = Mth.clamp((v - l) / (h - l), 0, 1);
        return (float) (u * u * (3 - 2 * u));
    }

    private static float bell(double x, double a, double b, double c, double d) {
        return cut(x, a, b) * cut(x, d, c);
    }

    private static float bump(double t, double c, double d) {
        return (float) Math.exp(-((t - c) / d) * ((t - c) / d));
    }

    private static float ex(double x) {
        return (float) Math.exp(x);
    }

    // ------------------------------------------------------------------ one piece

    private static final class Brush {
        final ShaderInstance s;

        Brush(ShaderInstance s) {
            this.s = s;
        }

        private void set(String n, float v) {
            var u = s.getUniform(n);
            if (u != null) {
                u.set(v);
                u.upload();
            }
        }

        private void set(String n, Vec3 v) {
            var u = s.getUniform(n);
            if (u != null) {
                u.set((float) v.x, (float) v.y, (float) v.z);
                u.upload();
            }
        }

        void heading(float yaw) {
            set("heading", -yaw * Mth.DEG_TO_RAD);
        }

        void draw(int mode, double age, Vec3 at, double width, double lum, Vec3 to, int repeat, double seed) {
            if (lum <= 0.00035 || width < 0.0001 || repeat <= 0) {
                return;
            }
            var k = s.getUniform("K");
            if (k != null) {
                k.set(mode);
                k.upload();
            }
            set("time", (float) age);
            set("k", (float) width);
            set("vital", (float) lum);
            set("seed", (float) seed);
            set("A", at);
            set("B", to == null ? Vec3.ZERO : to);
            RenderSystem.depthMask(mode == 16 || mode == 17);
            int verts = switch (mode) {
                case 0 -> 92 * 48 * 6;
                case 5, 12 -> 480;
                case 16, 17 -> 360;
                case 18 -> 312;
                default -> 6;
            };
            GL31.glDrawArraysInstanced(GL11.GL_TRIANGLES, 0, verts, repeat);
            count++;
        }

        void draw(int mode, double age, Vec3 at, double width, double lum) {
            draw(mode, age, at, width, lum, null, 1, -1);
        }

        void many(int mode, double age, Vec3 at, double width, double lum, int repeat) {
            draw(mode, age, at, width, lum, null, repeat, -1);
        }
    }

    private static Vec3 lift(Vec3 p, double y) {
        return p.add(0, y, 0);
    }

    /** A point of her clip (model frame) relative to the eye. */
    private static Vec3 of(Ysmera y, String track, float t, float partial, Vec3 cam, Vec3 or) {
        float[] l = y.species().fxAt(track, t);
        return local(y, l == null ? or : new Vec3(l[0], l[1], l[2]), partial, cam);
    }

    private static Vec3 local(LivingEntity y, Vec3 l, float partial, Vec3 cam) {
        float yaw = Mth.rotLerp(partial, y.yBodyRotO, y.yBodyRot) * Mth.DEG_TO_RAD;
        float k = Mth.cos(yaw), n = Mth.sin(yaw);
        return y.getPosition(partial).add(l.x * k - l.z * n, l.y, l.x * n + l.z * k).subtract(cam);
    }

    // ------------------------------------------------------------------ the frame

    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
    public static final class Frame {

        @SubscribeEvent
        public static void out(ClientPlayerNetworkEvent.LoggingOut e) {
            BOLTS.clear();
            CAPTIVES.clear();
            ARRIVALS.clear();
            RINGS.clear();
        }

        /** The chained one keeps his eyes and his blows, not his steps (the server holds him too; this avoids the jolts). */
        @SubscribeEvent
        public static void steps(MovementInputUpdateEvent e) {
            Captive c = CAPTIVES.get(e.getEntity().getId());
            if (c != null && c.free == Double.MAX_VALUE) {
                e.getInput().forwardImpulse = 0;
                e.getInput().leftImpulse = 0;
                e.getInput().jumping = false;
                e.getInput().shiftKeyDown = false;
            }
        }

        @SubscribeEvent
        public static void render(RenderLevelStageEvent e) {
            if (!SousPack.etape(e, RenderLevelStageEvent.Stage.AFTER_PARTICLES)) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || shader == null) {
                return;
            }
            float partial = e.getPartialTick();
            double now = mc.level.getGameTime() + partial;
            count = 0;
            BOLTS.removeIf(b -> now - b.impact > 48);
            CAPTIVES.values().removeIf(c -> now - c.free > 14 || now - c.taken > 440);
            ARRIVALS.removeIf(a -> now - a.from > 40);
            RINGS.removeIf(r -> now - r.at > 12);
            List<Ysmera> queens = new ArrayList<>();
            List<SpectreInfernal> wraiths = new ArrayList<>();
            for (Entity x : mc.level.entitiesForRendering()) {
                if (x instanceof Ysmera y) {
                    queens.add(y);
                } else if (x instanceof SpectreInfernal s) {
                    wraiths.add(s);
                }
            }
            if (queens.isEmpty() && wraiths.isEmpty() && BOLTS.isEmpty() && CAPTIVES.isEmpty() && ARRIVALS.isEmpty()) {
                return;
            }
            Vec3 cam = e.getCamera().getPosition();
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            RenderSystem.disableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);
            Matrix4f view = SousPack.actif() ? SousPack.vue(e) : new Matrix4f(RenderSystem.getModelViewMatrix()).mul(e.getPoseStack().last().pose());
            if (shader.MODEL_VIEW_MATRIX != null) {
                shader.MODEL_VIEW_MATRIX.set(view);
            }
            if (shader.PROJECTION_MATRIX != null) {
                shader.PROJECTION_MATRIX.set(e.getProjectionMatrix());
            }
            BufferUploader.reset();
            if (vao == 0) {
                vao = GL30.glGenVertexArrays();
            }
            shader.apply();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager._glBindVertexArray(vao);
            try {
                Brush g = new Brush(shader);
                for (Ysmera y : queens) {
                    queen(g, mc, y, partial, now, cam);
                }
                for (Bolt b : BOLTS) {
                    fire(g, b, (now - b.impact) / 20.0, cam);
                }
                for (Captive c : CAPTIVES.values()) { // (v2.38.0: a captive not freed yet was given an end so far away that its chains had no light at all)
                    Entity who = mc.level.getEntity(c.who);
                    Vec3 at = who != null && c.free == Double.MAX_VALUE ? who.getPosition(partial) : c.at;
                    chains(g, at.subtract(cam), 1.6 + (now - c.taken) / 20.0, Math.min(1.0E6, 1.6 + (c.free - c.taken) / 20.0), (now - c.hit) / 20.0, c.who % 7, c.large, c.haut, who == mc.player && mc.options.getCameraType().isFirstPerson());
                }
                for (Arrival a : ARRIVALS) {
                    arrival(g, a, (now - a.from) / 20.0, cam);
                }
                for (SpectreInfernal s : wraiths) {
                    wraith(g, s, partial, cam);
                }
            } finally {
                GlStateManager._glBindVertexArray(0);
                shader.clear();
                BufferUploader.reset();
                RenderSystem.depthMask(true);
                RenderSystem.enableCull();
                RenderSystem.defaultBlendFunc();
                RenderSystem.disableBlend();
            }
        }
    }

    // ------------------------------------------------------------------ her spells

    private static void queen(Brush g, Minecraft mc, Ysmera y, float partial, double now, Vec3 cam) {
        String clip = y.clip();
        float yaw = Mth.rotLerp(partial, y.yBodyRotO, y.yBodyRot);
        g.heading(yaw);
        double u = (now - y.clipStart()) / 20.0;
        int phase = y.variant() + 1;
        Vec3 feet = y.getPosition(partial).subtract(cam);
        if (y.deathTime > 0) {
            fall(g, y, (y.deathTime + partial) / 20.0, partial, cam, feet);
            return;
        }
        if (y.cocoon()) {
            // v2.36.0 - asleep: her cocoon is drawn with her (SangCocon)
            return;
        }
        switch (clip) {
            case "ysmera.rayon" -> ray(g, mc, y, u, phase, partial, cam, feet, yaw);
            case "ysmera.feu_celeste" -> celestial(g, y, u, phase, partial, cam, feet);
            case "ysmera.chaines" -> binding(g, mc, y, u, phase, partial, cam, feet, now);
            case "ysmera.ascension", "ysmera.eclipse" -> metamorphosis(g, y, u, clip.endsWith("eclipse") ? 1 : 0, partial, cam, feet);
            case "ysmera.spectres" -> {
                double aura = bell(u, 0.04, 0.961, 2.426, 3.8);
                g.draw(11, u, lift(feet, 0.027), 2.14 + 0.68 * aura, aura);
                g.many(22, u, lift(feet, 0.046), 1.93, aura, 114);
                for (int i = 0; i < 2; i++) {
                    Vec3 b = local(y, new Vec3(i == 0 ? -0.95 : 0.95, 2.75, 0.55), partial, cam);
                    g.draw(13, u, b, 0.86, aura * 1.52);
                    g.many(9, u, b, 0.43, aura, 55);
                    g.draw(18, u, b, 0.637, aura, null, 1, i * Math.PI);
                }
            }
            default -> {
            }
        }
        for (Ring r : RINGS) {
            if (r.boss == y.getId()) {
                double age = (now - r.at) / 20.0;
                Vec3 c = lift(feet, 2.1);
                Vec3 at = c.add(r.from.subtract(cam).subtract(c).normalize().scale(clip.equals("ysmera.rayon") ? 2.76 + 0.308 * phase : 2.2));
                g.draw(13, age, at, 1.48, 1.57 * ex(-age * 9));
                g.draw(7, age, at, 0.88, cut(age, 0.518, 0.207), null, 48, 0.2);
            }
        }
    }

    private static void ray(Brush g, Minecraft mc, Ysmera y, double u, int phase, float partial, Vec3 cam, Vec3 feet, float yaw) {
        Entity t = mc.level.getEntity(y.aimed());
        Vec3 c = lift(feet, 2.096);
        Vec3 aim = t != null ? t.getPosition(partial).add(0, t.getBbHeight() * 0.63, 0).subtract(cam) : c.add(Vec3.directionFromRotation(0, yaw).scale(12));
        double start = bell(u, 0.762, 1.53, 3.988, 4.432);
        double radius = (2.76 + 0.308 * phase) * Math.min(1, 0.112 + 0.888 * cut(u, 0.855, 1.358)) * (1 - 0.132 * cut(u, 4.09, 4.308));
        Vec3 dir = aim.subtract(c).normalize();
        Vec3 origin = c.add(dir.scale(radius));
        double pulse = 0.969 + 0.058 * Math.sin(12.4 * u) + 0.054 * Math.sin(31 * u);
        double pow = bell(u, 1.116, 1.255, 4.019, 4.185) * pulse;
        Vec3 hd = of(y, "ysmera.rayon@mainD", (float) u, partial, cam, new Vec3(-0.4, 2.3, 0.6)), hg = of(y, "ysmera.rayon@mainG", (float) u, partial, cam, new Vec3(0.4, 2.3, 0.6));
        Vec3 mid = hd.add(hg).scale(0.5).add(Vec3.directionFromRotation(0, yaw).scale(0.132));
        Vec3 source = mid.lerp(origin, cut(u, 1.014, 1.351));
        double strength = bell(u, 0.56, 1.18, 4.09, 4.384), show = bell(u, 0.914, 1.347, 4.04, 4.361);
        g.draw(0, u, c, radius, show * 1.03);
        g.many(9, u, c, radius, show, 395);
        g.draw(1, u, lift(feet, 0.028), 0.36 + 2.884 * cut(u, 0.729, 1.47), start * 0.81);
        Vec3[] hands = {hg, hd};
        for (int i = 0; i < 2; i++) {
            g.draw(3, u, hands[i], 0.647, 0.61 * strength);
            g.draw(5, u, hands[i], 0.059, 0.76 * strength, source, 5, i);
        }
        g.draw(3, u, source, 1.31 * (0.64 + 0.351 * start), 0.942 * strength + 0.676 * pow);
        // it stops on the first wall
        var hit = mc.level.clip(new ClipContext(c.add(cam), aim.add(cam), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, y));
        Vec3 stop = hit.getType() == HitResult.Type.MISS ? aim : hit.getLocation().subtract(cam);
        if (pow > 0) {
            Vec3 end = source.lerp(stop, cut(u, 1.109, 1.251));
            g.draw(4, u, source, new double[]{0.89, 1.35, 1.93}[phase - 1], pow * (0.85 + 0.09 * phase), end, 1, -1);
            g.draw(5, u, source, 0.047 + 0.013 * phase, pow * 0.87, end, 3 + 2 * phase, -1);
            g.draw(10, u, source, 1, pow * 1.016, end, 105 + 37 * phase, -1);
        }
        double strike = bell(u, 1.226, 1.357, 4.107, 4.37);
        Vec3 near = stop.subtract(dir.scale(0.12));
        g.draw(3, u, near, 0.784 + 0.142 * phase, 0.624 * strike);
        g.draw(7, u, near, 0.77 + 0.149 * phase, bell(u, 1.228, 1.372, 4.138, 4.526) * 0.914, null, 171, -1);
        if (t != null && stop == aim) {
            g.draw(1, u, t.getPosition(partial).subtract(cam).add(0, 0.085, 0), 1.016 + 0.119 * phase, 0.93 * strike);
        }
    }

    private static final int[] EVERY = {17, 12, 8};

    private static void celestial(Brush g, Ysmera y, double u, int phase, float partial, Vec3 cam, Vec3 feet) {
        double illum = bell(u, 0.26, 1.42, 6.6, 7.65);
        double swell = 0;
        for (int a = 33; a < 133; a += EVERY[phase - 1]) {
            swell += bump(u, a * 0.05, 0.12);
        }
        double aura = 0.613 + 0.071 * Math.sin(5.87 * u) + 0.43 * swell;
        Vec3 chest = of(y, "ysmera.feu_celeste@torse", (float) u, partial, cam, new Vec3(0, 2.4, 0));
        double h = chest.y - feet.y - 2.4;
        g.draw(11, u, lift(feet, 0.022), 1.742 + 0.433 * illum, illum * (0.88 + 0.22 * swell));
        g.draw(11, -u * 0.518, lift(feet, Math.max(0, h) + 0.016), 0.764 + 0.584 * illum, illum * 0.936);
        for (int i = -1; i <= 1; i += 2) {
            Vec3 p = lift(chest, 0.75).add(Vec3.directionFromRotation(0, Mth.rotLerp(partial, y.yBodyRotO, y.yBodyRot) + 90 * i).scale(0.9));
            g.draw(13, u, p, 0.668 * aura, illum * 0.7);
            g.many(9, u, p, 0.3 + 0.083 * swell, illum * 0.89, 66);
        }
        g.many(9, u, chest, 1.4, illum * 0.6, 160);
    }

    private static void fire(Brush g, Bolt b, double age, Vec3 cam) {
        if (age < -0.55 || age > 2.248) {
            return;
        }
        Vec3 ctr = b.at.subtract(cam).add(0, 0.029 + 0.00039 * (b.index % 40), 0);
        double sz = 0.924 + 0.051 * b.phase, seed = b.index % 40 + 0.01;
        double bright = bell(age, -0.086, 0.026, 0.108, 0.721);
        Vec3 low = lift(ctr, 20 * (1 - cut(age, -0.088, 0)));
        Vec3 top = ctr.add(Math.sin(seed * 2.4) * 1.4, 26, Math.cos(seed * 2.4) * 1.4);
        // (the warning is a little stronger than in the film: it is all a player has to step aside)
        g.draw(11, age, ctr, 1.805 * sz, 1.35 * bell(age, -0.547, -0.36, -0.063, 0.093));
        if (age >= 0) {
            g.draw(8, age, ctr, 3.08 * sz, Math.min(1, (2.248 - age) * 2.21), null, 1, seed);
            g.draw(13, age, lift(ctr, 0.196), 3.08 * sz, 1.5 * ex(-age * 6));
            g.draw(7, age, lift(ctr, 0.041), 1.82 * sz, 1.71 * cut(age, 1.244, 0.661), null, 165, seed);
        }
        g.draw(6, age, low, 1.182 * sz * (1 - 0.517 * cut(age, 0.083, 0.4)), bright, top, 1, seed);
        g.draw(12, age, low, 0.081 * sz, 1.346 * bell(age, -0.082, 0.041, 0.199, 0.834), top, 4, seed);
    }

    private static void binding(Brush g, Minecraft mc, Ysmera y, double c, int phase, float partial, Vec3 cam, Vec3 feet, double now) {
        double turn = bell(c, 0.22, 0.85, 1.35, 1.978);
        g.draw(11, c, lift(feet, 0.062), 1.02 + turn * 1.358, turn);
        Vec3 front = local(y, new Vec3(0, 2.85, 0.61), partial, cam);
        g.draw(13, c, front, 0.148 + 2.01 * turn, turn * 1.06);
        for (String h : new String[]{"mainG", "mainD"}) {
            Vec3 p = of(y, "ysmera.chaines@" + h, (float) c, partial, cam, new Vec3(0, 2.4, 0.4));
            g.draw(13, c, p, 0.32 + 0.783 * turn, turn * 1.044);
            g.many(9, c, p, 0.456, turn, 59);
        }
        for (int j = 0; j < 4; j++) {
            g.draw(18, c, local(y, new Vec3(0, 2.68, 0.301), partial, cam), 0.45 + turn * 1.31, turn * 1.7, null, 1, Math.PI * 0.5 * j);
        }
        g.many(9, c, lift(feet, 2.658), 1.362, turn * 0.725, 185);
        if (c < 1.6) {
            // the anchors already open round everyone within reach
            for (Player p : mc.level.players()) {
                if (p.distanceToSqr(y) <= 16 * 16 && !p.isCreative() && !p.isSpectator() && p.isAlive() && !CAPTIVES.containsKey(p.getId())) {
                    chains(g, p.getPosition(partial).subtract(cam), c, 1.0E9, 100, p.getId() % 7, 1, 1, p == mc.player && mc.options.getCameraType().isFirstPerson());
                }
            }
        }
    }

    /** One captive: six anchors, their chains of red-hot links, the coil that closes; broken, the links fly and fall. */
    private static void chains(Brush g, Vec3 p, double c, double depart, double sinceHit, int i, double wide, double high, boolean own) {
        if (c > depart + 0.76) {
            return;
        }
        double start = 0.922;
        double power = bell(c, start - 0.35, start + 0.21, depart, depart + 0.41);
        g.draw(11, c, lift(p, 0.034), 0.626 + 1.04 * cut(c, start - 0.3, 1.53), power * (0.35 + 0.91 * bump(c, 1.56, 0.277)));
        double broken = Math.max(0, c - depart);
        for (int j = 0; j < 6; j++) {
            double angle = j * Math.PI / 3 + 0.271 + i * 0.745;
            Vec3 e = new Vec3(Math.sin(angle), 0, Math.cos(angle));
            Vec3 ground = p.add(e.scale((2.03 + 0.33 * (j % 2)) * (wide > 1 ? 0.5 + 0.5 * wide : wide))).add(0, 0.035, 0);
            // (through one's own eyes, the chains stop at arm's length, at the waist: one must see what one fights)
            Vec3 dest = own ? p.add(e.scale(1.05)).add(0, 0.62, 0) : p.subtract(e.scale(0.355 * wide)).add(0, (1.337 - 0.212 * (j % 3)) * high, 0);
            Vec3 anchor = j % 2 == 0 ? ground : lift(ground, 2.901 * high);
            double d = c - start - 0.029 * j, grow = cut(d, 0, 0.397);
            if (d <= -0.119) {
                continue;
            }
            g.draw(1, c, ground, 0.601, power * (j % 2 == 0 ? 0.561 : 0.242));
            g.draw(13, c, anchor, 0.461 + 1.234 * bump(d, 0.207, 0.19), power * (0.363 + 0.954 * bump(d, 0.177, 0.177)));
            if (d >= 0) {
                g.draw(4, c, anchor, 0.274, 1.347 * bell(d, 0, 0.087, 0.257, 0.41), anchor.lerp(dest, Math.max(0.001, grow)), 1, -1);
                g.draw(16, broken == 0 ? c : 30 + broken, anchor, grow, power, dest, (int) Math.round(dest.distanceTo(anchor) / 0.201), angle);
                if (d < 1.17) {
                    g.draw(7, d, ground, 0.89, 1.6 * cut(d, 1.17, 0.54), null, 69, angle);
                }
            }
        }
        if (own) {
            return;
        }
        g.draw(17, c < depart ? c : 30 + c - depart, p, cut(c, 1.22, 1.59), power, wide == 1 && high == 1 ? null : new Vec3(wide, high, 0), 36, 1.625);
        Vec3 core = lift(p, 1.02 * high);
        g.draw(13, c, core, 2.4, 2 * bump(c, 1.582, 0.077));
        g.many(9, c, core, 0.779, 0.416 * power, 61);
        if (sinceHit >= 0 && sinceHit < 0.43) {
            g.draw(13, sinceHit, core, 1.04, 1.4 * ex(-sinceHit * 12));
            g.draw(7, sinceHit, core, 0.8, 1.2 * cut(sinceHit, 0.43, 0.04), null, 90, 1.047);
        }
        if (c >= depart) {
            g.draw(13, c, core, 2.076, 1.69 * ex(-(c - depart) * 9.87));
            g.draw(7, c - depart, core, 1.553, cut(c - depart, 0.741, 0.2), null, 156, 0.627);
        }
    }

    private static void metamorphosis(Brush g, Ysmera y, double u, int j, float partial, Vec3 cam, Vec3 feet) {
        double peak = 3.36 + 0.8 * j, d = u - peak;
        double k = bell(u, 0.062, 0.76, 5.975 + j, 7.043 + j);
        double surge = bell(d, -2.433, -0.189, 0.476, 1.98);
        Vec3 chest = of(y, j == 0 ? "ysmera.ascension@torse" : "ysmera.eclipse@torse", (float) u, partial, cam, new Vec3(0, 2.4, 0));
        double h = Math.max(0, chest.y - feet.y - 2.4);
        Vec3 back = Vec3.directionFromRotation(0, Mth.rotLerp(partial, y.yBodyRotO, y.yBodyRot)).scale(-1);
        Vec3 a = chest.add(back.scale(0.83)).add(0, 0.23, 0);
        g.draw(11, u, lift(feet, 0.042), 0.626 + 2.286 * k + 0.976 * surge, 1.197 * k);
        g.draw(1, -u * 0.6, lift(feet, 0.049), 1.187 + 2.27 * surge + 2.516 * k, 0.843 * k);
        g.draw(11, u, lift(feet, h + 0.033), 1.159 + 0.483 * k, 1.348 * surge);
        g.many(9, u, chest, 2.221 + 0.479 * Math.sin(u * 3), 0.893 * k, 371);
        g.draw(20, u, a, (1.693 + 0.538 * j) * (0.45 + 0.66 * k + 0.11 * surge), k * (0.877 + j * 0.207), null, 1, j);
        g.draw(21, u, a.add(back.scale(0.109)), 2.93 + 0.491 * j, k * (0.756 + 0.461 * surge), null, 12 + 6 * j, j);
        g.draw(22, u, lift(feet, 0.026), 1.62 + 0.52 * j, k, null, 127 + 76 * j, j);
        for (int n = 0; n < 4 + 2 * j; n++) {
            double spin = u * 2.03 + 2 * Math.PI * n / (4 + 2 * j), r = 1.264 + 0.721 * surge;
            Vec3 ambient = feet.add(Math.cos(spin) * r, 1.711 + h + 1.494 * Math.sin(u * 2.712 + n * 1.65), Math.sin(spin) * r);
            Vec3 spot = feet.add(Math.cos(spin) * r, 0.062, Math.sin(spin) * r);
            g.draw(13, u, ambient, 0.405, surge * 0.987);
            g.draw(12, u, spot, 0.042, surge * 0.497, ambient.add(0.02, 0.248, 0.01), 2, 2.076 + n);
        }
        g.draw(0, u, lift(feet, h + 1.98), 2.182 + 0.19 * surge, 0.49 * k);
        g.draw(13, u, chest.subtract(back.scale(0.427)), 1.337, ex(-Math.abs(d + 0.206) * 4.427) * 1.256);
        if (d >= -0.2 && d < 1.22) {
            g.draw(3, u, chest.subtract(back.scale(0.627)), 3.413 + 1.165 * j, 3.35 * ex(-Math.abs(d) * 9.56));
            g.draw(7, d, chest, 3.22, 1.497 * bell(d, -0.02, 0.067, 0.517, 1.22), null, 272, 0.228);
            g.draw(23, u, chest, 1.01 + 5.372 * cut(d, -0.05, 1.05), 1.32 * bell(d, -0.078, 0.027, 0.311, 0.994));
        }
        double land = u - 6.186 - j;
        if (land > -0.089 && land < 1.03) {
            g.draw(11, land, lift(feet, 0.058), 0.61 + 5.393 * cut(land, -0.026, 1.01), 1.34 * bell(land, -0.076, 0.046, 0.362, 0.956));
            g.draw(7, Math.max(0.001, land), lift(feet, 0.064), 2.06, 1.316 * bell(land, -0.03, 0.026, 0.467, 1), null, 154, 0.507);
            g.draw(13, u, lift(feet, 0.128), 2.016, 1.722 * ex(-Math.abs(land) * 9.39));
        }
    }

    /** Her end: she rises, the crown closes on her, and she goes out in embers (made of the film's own pieces). */
    private static void fall(Brush g, Ysmera y, double t, float partial, Vec3 cam, Vec3 feet) {
        double end = y.species().duration(y.species().death) - 0.5;
        double k = cut(t, 0, 0.8), d = t - end;
        Vec3 c = lift(feet, 2.0 + 2.3 * cut(t, 0.5, end));
        g.draw(11, t, lift(feet, 0.05), 1 + 2 * k, k * bell(t, 0, 0.5, end, end + 0.5));
        g.draw(22, t, lift(feet, 0.05), 1.6, k * bell(t, 0, 0.5, end, end + 0.5), null, 190, 1);
        g.many(9, t, c, 2.2 - 1.4 * cut(t, 1, end), k * bell(t, 0, 0.5, end, end + 0.4), 371);
        g.draw(20, t, c.add(Vec3.directionFromRotation(0, Mth.rotLerp(partial, y.yBodyRotO, y.yBodyRot)).scale(-0.8)), 2.4 * (1 - 0.8 * cut(t, end - 0.7, end)), k, null, 1, 1);
        g.draw(13, t, c, 1.2 + 2 * cut(t, end - 0.8, end), 1.5 * ex(-Math.abs(d) * 3));
        if (d > -0.05) {
            g.draw(3, t, c, 4.2, 3.2 * ex(-Math.abs(d) * 7));
            g.draw(7, Math.max(0, d), c, 3.4, 1.5 * bell(d, -0.05, 0.05, 0.5, 1.2), null, 300, 0.4);
            g.draw(23, t, c, 1 + 6 * cut(d, -0.05, 0.9), 1.3 * bell(d, -0.05, 0.03, 0.3, 0.95));
        }
    }

    private static void arrival(Brush g, Arrival a, double t, Vec3 cam) {
        Vec3 c = a.at.subtract(cam);
        double tint = bell(t, -0.757, -0.083, 1.038, 1.811);
        g.draw(11, t, lift(c, 0.034), 1.33, tint * 0.83);
        if (t < 1.83) {
            g.draw(13, t, lift(c, 0.126), 1.189, tint * 0.891);
            g.draw(12, t, lift(c, 0.068), 0.058, tint * 0.566, lift(c, 3.48 - 0.45 * a.side), 5, a.rank * 1.43 + a.side);
            g.draw(7, t, c, 1.352, 1.248 * bell(t, -0.018, 0.092, 0.454, 1.43), null, 83, 0.62 + 3.79 * a.side + 7.61 * a.rank);
        }
    }

    /** A wraith: the rift it comes out of, the trail of its flight, the wake of its blade. */
    private static void wraith(Brush g, SpectreInfernal s, float partial, Vec3 cam) {
        float t = s.seconds(partial);
        String clip = s.clip();
        Vec3 at = s.getPosition(partial);
        BORN.putIfAbsent(s, at);
        int n = s.getId() % 5;
        g.heading(s.yBodyRot);
        if (clip.endsWith("sortie")) {
            Vec3 gate = BORN.get(s).add(0, 0.79, 0).subtract(cam);
            double rift = bell(t, -0.519, -0.165, 0.457, 1.106);
            g.draw(24, t, gate, 0.178 + 0.783 * bell(t, -0.501, -0.003, 0.467, 1.081), rift * 1.05, null, 1, (n - 2) * 0.2);
            g.many(9, t, gate, 0.8, rift * 0.811, 84);
            g.draw(13, t, gate, 1.32, 1.44 * bump(t, 0.006, 0.117));
            g.draw(7, t, gate, 0.97, 1.07 * bell(t, -0.09, 0.03, 0.325, 1), null, 66, n * 1.511);
        }
        Vec3 here = at.subtract(cam), back = here.subtract(new Vec3(s.getX() - s.xOld, s.getY() - s.yOld, s.getZ() - s.zOld).scale(4));
        g.draw(26, t + n, lift(here, 0.662), 0.165, clip.endsWith("dissipation") ? cut(t, 0.8, 0) : 0.987, lift(back, 0.613), 43, 1.71 * n);
        if (clip.endsWith("taille") && t > 0.3F && t < 1.0F) {
            var blade = dev.behemothmoon.creature.CreatureSpecies.get("spectre_infernal");
            Vec3 tip = null;
            for (int i = 0; i < 10 && blade != null; i++) {
                float q = t - i * 0.016F;
                float[] l = blade.fxAt("spectre.taille@pointe", q);
                if (l == null) {
                    break;
                }
                Vec3 p = local(s, new Vec3(l[0], l[1], l[2]), partial, cam);
                if (tip != null) {
                    g.draw(25, t, tip, 0.033 + 0.038 * (i / 9.0), 1.213 * Math.pow(1 - i / 10.0, 1.1) * bell(t - 0.65, -0.241, -0.102, 0.021, 0.229), p, 1, -1);
                }
                tip = p;
            }
        }
    }
}
