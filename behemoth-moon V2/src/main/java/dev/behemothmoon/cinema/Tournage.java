package dev.behemothmoon.cinema;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * v2.38.0 - sets the ten shots of the arrival on the real ground of this world: the camera always flies above what
 * stands there, the creatures walk on the real soil and swim in real depths. Reads only chunks already loaded.
 */
final class Tournage {

    private static final int NONE = Integer.MIN_VALUE;
    private final ServerLevel moon;
    private final double surface;

    Tournage(ServerLevel moon) {
        this.moon = moon;
        this.surface = moon.getSeaLevel() - 0.11;
    }

    // ------------------------------------------------------------------ reading the land

    private LevelChunk chunk(int x, int z) {
        return moon.getChunkSource().getChunkNow(x >> 4, z >> 4);
    }

    private int height(Heightmap.Types type, double x, double z) {
        int bx = Mth.floor(x), bz = Mth.floor(z);
        LevelChunk c = chunk(bx, bz);
        return c == null ? NONE : c.getHeight(type, bx & 15, bz & 15) + 1;
    }

    /** First free block over everything (leaves and water included). */
    private int top(double x, double z) {
        return height(Heightmap.Types.MOTION_BLOCKING, x, z);
    }

    /** The same without the leaves. */
    private int ground(double x, double z) {
        return height(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    /** The bed, under the water. */
    private int bed(double x, double z) {
        return height(Heightmap.Types.OCEAN_FLOOR, x, z);
    }

    private int highest(double x, double z, int r) {
        int best = NONE;
        for (int i = -r; i <= r; i += 2) {
            for (int k = -r; k <= r; k += 2) {
                best = Math.max(best, top(x + i, z + k));
            }
        }
        return best;
    }

    private int highestBed(double x, double z, int r) {
        int best = NONE;
        for (int i = -r; i <= r; i += 2) {
            for (int k = -r; k <= r; k += 2) {
                best = Math.max(best, bed(x + i, z + k));
            }
        }
        return best;
    }

    private BlockState state(BlockPos p) {
        LevelChunk c = chunk(p.getX(), p.getZ());
        return c == null || moon.isOutsideBuildHeight(p) ? Blocks.STONE.defaultBlockState() : c.getBlockState(p);
    }

    private boolean free(BlockPos p) {
        BlockState s = state(p);
        return s.getFluidState().isEmpty() && s.getCollisionShape(moon, p).isEmpty();
    }

    /** Nothing solid between two points. */
    private boolean clear(Vec3 a, Vec3 b) {
        Vec3 d = b.subtract(a);
        int n = Math.max(1, (int) (d.length() * 2.5));
        for (int i = 0; i <= n; i++) {
            if (!free(BlockPos.containing(a.add(d.scale(i / (double) n))))) {
                return false;
            }
        }
        return true;
    }

    private static Vec3 way(double yaw) {
        double r = Math.toRadians(yaw);
        return new Vec3(-Math.sin(r), 0, Math.cos(r));
    }

    /** To the right of a way. */
    private static Vec3 right(Vec3 d) {
        return new Vec3(-d.z, 0, d.x);
    }

    // ------------------------------------------------------------------ building bricks

    /**
     * A flight between two points, {@code clear} blocks above the highest thing under the camera and just ahead of it,
     * its height smoothed so that it glides (it may only be higher than asked, never lower).
     */
    private double[] flight(Vec3 from, Vec3 to, int n, double clear, double least) {
        double[] y = new double[n + 1];
        Vec3 d = to.subtract(from);
        double step = Math.sqrt(d.x * d.x + d.z * d.z) / n;
        for (int i = 0; i <= n; i++) {
            Vec3 p = from.add(d.scale(i / (double) n));
            y[i] = Math.max(least, highest(p.x, p.z, 6) + clear);
        }
        for (int i = 1; i <= n; i++) {
            y[i] = Math.max(y[i], y[i - 1] - step * 0.35);
        }
        for (int i = n - 1; i >= 0; i--) {
            y[i] = Math.max(y[i], y[i + 1] - step * 0.45);
        }
        for (int pass = 0; pass < 3; pass++) {
            double[] s = y.clone();
            for (int i = 1; i < n; i++) {
                s[i] = Math.max(y[i], (y[i - 1] + y[i] * 2 + y[i + 1]) / 4);
            }
            y = s;
        }
        return y;
    }

    /** A creature walks from a point along a way, on the ground, at that speed, between two times. */
    private void walk(Plan p, Plan.Actor a, Vec3 from, Vec3 dir, double speed, double t0, double t1) {
        double y = Double.NaN;
        for (double t = t0; t <= t1 + 1.0E-6; t += 0.25) {
            Vec3 at = from.add(dir.scale(speed * (t - t0)));
            int g = ground(at.x, at.z);
            double want = g == NONE ? y : g;
            y = Double.isNaN(y) ? want : y + Mth.clamp(want - y, -0.6, 0.6);
            p.step(a, t, new Vec3(at.x, y, at.z));
        }
    }

    private static String id(net.minecraft.world.level.block.Block b) {
        return BuiltInRegistries.BLOCK.getKey(b).toString();
    }

    // ------------------------------------------------------------------ the Vale: shots 1, 2, 3, 9 and 10

    List<Plan> vale(BlockPos altar, float yaw) {
        List<Plan> out = new ArrayList<>();
        Vec3 feet = new Vec3(altar.getX() + 0.5, altar.getY() + 1.0, altar.getZ() + 0.5);
        out.add(firstSteps(altar, feet, yaw));
        Plan flight = overTheVale(altar);
        if (flight != null) {
            out.add(flight);
        }
        Plan herd = livingNature(altar);
        if (herd != null) {
            out.add(herd);
        }
        out.add(sky(altar));
        out.add(home(altar, feet, yaw));
        return out;
    }

    /** 1 - close on the traveller, then away from them. */
    private Plan firstSteps(BlockPos altar, Vec3 feet, float yaw) {
        Plan p = new Plan(1, 5.0F, altar);
        Vec3 face = feet.add(0, 1.45, 0);
        double best = 0;
        for (double turn : new double[]{12, -12, 24, -24, 35, -35, 60, -60, 90, -90, 120, -120, 150, -150, 180}) {
            Vec3 d = way(yaw + turn);
            if (clear(face.add(d.scale(1.2)), face.add(d.scale(14.5)).add(0, 4.4, 0)) && clear(face.add(d.scale(6)), face.add(d.scale(14)).add(0, 1.5, 0))) {
                best = turn;
                break;
            }
        }
        double[] far = {2.5, 3.0, 5.6, 9.6, 13.4}, up = {0.1, 0.2, 0.9, 2.5, 4.2};
        for (int i = 0; i < 5; i++) {
            Vec3 d = way(yaw + best + i * 3.0);
            Vec3 at = face.add(d.scale(far[i])).add(0, up[i], 0);
            p.look(i * 1.25, at, face.add(0, i * 0.12, 0), 58 + i * 1.5);
        }
        return p;
    }

    /** 2 - over the trees, the way the Vale shows most of its rivers, trees and hills. */
    private Plan overTheVale(BlockPos altar) {
        int sea = moon.getSeaLevel();
        double best = -1.0E9;
        double bestYaw = Double.NaN;
        Vec3 heart = Vec3.atCenterOf(altar);
        for (int a = 0; a < 24; a++) {
            Vec3 d = way(a * 15.0), r = right(d), c = heart.add(d.scale(92)); // away from the altar: no one is on it in the film
            double score = 0;
            boolean ok = true;
            for (int k = -78; k <= -20 && ok; k += 8) {
                int t = top(c.x + d.x * k, c.z + d.z * k);
                ok = t != NONE;
            }
            int last = NONE, seen = 0;
            for (int k = -56; k <= 80 && ok; k += 8) {
                for (int s = -4; s <= 4; s++) {
                    double w = s * 0.16 * (k + 80);
                    int t = top(c.x + d.x * k + r.x * w, c.z + d.z * k + r.z * w);
                    seen++;
                    if (t == NONE) {
                        score -= 0.6; // land not there yet: nothing to see
                        continue;
                    }
                    boolean water = t <= sea + 1 && bed(c.x + d.x * k + r.x * w, c.z + d.z * k + r.z * w) < t;
                    score += water ? 1.6 : t > sea + 28 ? 1.0 : 0;
                    if (last != NONE) {
                        score += Math.min(12, Math.abs(t - last)) * 0.05;
                    }
                    last = t;
                }
            }
            if (!ok) {
                continue;
            }
            // low over the trees rather than high in an empty sky
            double[] y = flight(c.add(d.scale(-78)), c.add(d.scale(-22)), 8, 6.5, sea + 10);
            double above = 0;
            for (int i = 0; i <= 8; i++) {
                int g = ground(c.x + d.x * (-78 + 7 * i), c.z + d.z * (-78 + 7 * i));
                above += Math.max(0, y[i] - Math.max(g, sea) - 14) / 9;
            }
            score -= seen * above * 0.045;
            if (score / seen > best) {
                best = score / seen;
                bestYaw = a * 15.0;
            }
        }
        if (Double.isNaN(bestYaw)) {
            return null;
        }
        Vec3 d = way(bestYaw), c = heart.add(d.scale(92));
        BehemothMoon.LOGGER.info("[Cinema] over the Vale: score {}", String.format("%.2f", best));
        Vec3 from = c.add(d.scale(-78)), to = c.add(d.scale(-22));
        int n = 8;
        double[] y = flight(from, to, n, 6.5, sea + 10);
        Plan p = new Plan(2, 7.0F, altar).hour(1900, 40);
        for (int i = 0; i <= n; i++) {
            double f = i / (double) n;
            Vec3 at = from.add(to.subtract(from).scale(f));
            p.cam(7.0 * f, new Vec3(at.x, y[i] + 5 * f * f, at.z), bestYaw - 9 + 16 * f, 19 - 6 * f, 66);
        }
        return p;
    }

    /** 3 - a herd of Valcornes in a clearing, a Jade Dragon across the sky. */
    private Plan livingNature(BlockPos altar) {
        Vec3 c = Vec3.atCenterOf(altar);
        Vec3 herd = null, view = null;
        record Clearing(Vec3 herd, Vec3 view, double cost) {
        }
        List<Clearing> found = new ArrayList<>();
        for (int r = 34; r <= 84; r += 5) {
            int around = r / 3;
            for (int a = 0; a < around; a++) {
                Vec3 h = c.add(way(a * 360.0 / around).scale(r));
                int g = ground(h.x, h.z);
                if (g == NONE || g <= moon.getSeaLevel()) {
                    continue;
                }
                double rough = 0;
                for (int i = -8; i <= 8; i += 4) {
                    for (int k = -8; k <= 8; k += 4) {
                        int gg = ground(h.x + i, h.z + k), tt = top(h.x + i, h.z + k);
                        rough += gg == NONE ? 20 : Math.abs(gg - g) * 0.8 + (tt - gg > 1 ? 3 : 0) + (gg <= moon.getSeaLevel() ? 4 : 0);
                    }
                }
                if (rough > 55) {
                    continue;
                }
                for (int v = 0; v < 12; v++) {
                    Vec3 d = way(v * 30.0), s = right(d);
                    if (d.dot(h.subtract(c).normalize()) < 0.35) {
                        continue; // the altar behind the camera
                    }
                    double cost = rough;
                    for (int k = -5; k <= 5; k += 5) {
                        Vec3 q = h.subtract(d.scale(10)).add(s.scale(k));
                        int gg = ground(q.x, q.z), tt = top(q.x, q.z);
                        cost += gg == NONE ? 50 : Math.abs(gg - g) * 3 + (tt - gg > 0 ? 14 : 0) + (gg <= moon.getSeaLevel() ? 6 : 0);
                    }
                    double rise = 0;
                    for (int k = 14; k <= 62; k += 8) {
                        for (int w = -1; w <= 1; w++) {
                            int tt = top(h.x + d.x * k + s.x * w * k * 0.5, h.z + d.z * k + s.z * w * k * 0.5);
                            rise = Math.max(rise, tt == NONE ? 0 : (tt - g - 1.5) / (k + 10.0));
                        }
                    }
                    cost += rise * 45;
                    found.add(new Clearing(new Vec3(h.x, g, h.z), d, cost));
                }
            }
        }
        // among the best clearings, the one where the dragon can cross the sky lowest: it must be in the frame
        found.sort(java.util.Comparator.comparingDouble(Clearing::cost));
        double[] sweep = null;
        double best = 1.0E9;
        for (int i = 0; i < Math.min(60, found.size()); i++) {
            Clearing q = found.get(i);
            for (double deep : new double[]{13, 17, 21, 26, 31}) {
                double y = q.herd.y + 9;
                for (int k = -3; k <= 3; k++) {
                    Vec3 at = q.herd.add(q.view.scale(deep)).add(right(q.view).scale(k * deep * 0.36));
                    int top = highest(at.x, at.z, 4);
                    y = Math.max(y, top == NONE ? 0 : top + 3.2);
                }
                double rise = Math.toDegrees(Math.atan2(y - q.herd.y - 2, deep + 9));
                double cost = q.cost + Math.max(0, rise - 17) * 2.2 + (deep > 25 ? 3 : 0);
                if (cost < best) {
                    best = cost;
                    herd = q.herd;
                    view = q.view;
                    sweep = new double[]{deep, y, rise};
                }
            }
        }
        if (herd == null) {
            return null;
        }
        BehemothMoon.LOGGER.info("[Cinema] the herd at {}, the dragon {} blocks behind, {} degrees up", BlockPos.containing(herd).toShortString(), sweep[0], (int) sweep[2]);
        Plan p = new Plan(3, 7.0F, altar).hour(2600, 30);
        Vec3 s = right(view);
        // the camera glides beside them, at their height
        for (int i = 0; i <= 4; i++) {
            double f = i / 4.0;
            Vec3 at = herd.subtract(view.scale(10 - 1.5 * f)).add(s.scale(-4.5 + 8.0 * f));
            int g = Math.max(ground(at.x, at.z), (int) herd.y - 2);
            Vec3 eye = new Vec3(at.x, Math.max(g, herd.y) + 2.25 + 0.3 * f, at.z), aim = herd.add(s.scale(-2 + 4 * f)).add(view.scale(2));
            // the look rises with the dragon, and comes back to the herd
            double up = Math.sin(Math.min(1, f * 1.15) * Math.PI) * Mth.clamp(sweep[2] - 9, 3, 15);
            p.cam(7.0 * f, eye, Plan.yaw(aim.subtract(eye)), -1.5 - up, 64);
        }
        // male, two females at a walk, two grazing, two young (variants: 0 male, 1 female, 2 young)
        double[][] who = {{0, -3.5, 3.0, 1, 0}, {1, -7.0, 1.0, 1, 0}, {1, -5.5, 5.5, 1, 0}, {1, 3.5, -1.2, 0, 0}, {1, 6.5, 4.0, 0, 1}, {2, -8.6, 2.2, 1, 0}, {2, 4.6, 0.6, 0, 1}, {0, 9.0, 8.5, 0, 0}};
        for (double[] w : who) {
            Plan.Actor a = p.actor("valcorne");
            a.variant = (int) w[0];
            Vec3 at = herd.add(s.scale(w[1])).add(view.scale(w[2]));
            if (w[3] > 0) {
                walk(p, a, at, s, w[0] == 2 ? 0.95 : 0.87, 0, 7.25);
                a.clips.add("0|marche|1");
            } else {
                int g = ground(at.x, at.z);
                p.step(a, 0, new Vec3(at.x, g == NONE ? herd.y : g, at.z), Plan.yaw(s) + (w[4] > 0 ? 155 : -35));
                a.clips.add("0|" + (w[0] == 0 ? "repos" : "broute") + "|1");
            }
        }
        p.actors.get(0).sounds.add("1.2|call");
        p.actors.get(6).sounds.add("3.4|ambient");
        for (int i = 0; i < 6; i++) {
            Plan.Actor a = p.actor("oriflamme_du_val");
            Vec3 at = herd.add(s.scale(-9 + i * 3.6)).add(view.scale(-2 + (i * 5) % 9));
            int t = top(at.x, at.z);
            double y = Math.max(t == NONE ? 0 : t, herd.y) + 1.9 + (i * 7 % 5) * 0.55;
            p.step(a, 0, new Vec3(at.x, y, at.z));
            p.step(a, 7.2, new Vec3(at.x + s.x * 3 - view.x, y + 0.9, at.z + s.z * 3 - view.z));
            a.clips.add("0|derive|1");
        }
        for (int i = 0; i < 5; i++) { // butterflies near the lens
            Plan.Actor a = p.actor("papillon_des_voutes");
            for (int k = 0; k <= 9; k++) {
                double t = k * 0.8, w = i * 1.9 + k * 1.15;
                Vec3 at = herd.subtract(view.scale(6.5 - i * 0.7)).add(s.scale(-5 + i * 2.0 + t * 0.75 + Math.sin(w) * 0.7));
                p.step(a, t, new Vec3(at.x, herd.y + 1.5 + i * 0.22 + Math.sin(w * 1.7) * 0.4, at.z));
            }
            a.clips.add("0|papillon.vol|1");
        }
        // the Jade Dragon, from behind the trees to beyond the frame
        Plan.Actor dragon = p.actor("dragon_de_jade");
        double reach = sweep[0] + 13; // half the width of the frame there, and a little
        for (int k = 0; k <= 8; k++) {
            Vec3 at = herd.add(view.scale(sweep[0] + 1.5 - Math.abs(k - 4) * 0.4)).add(s.scale(-reach * 0.95 + k * reach * 0.25));
            p.step(dragon, k * 0.86, new Vec3(at.x, sweep[1] + Math.sin(k * 0.7) * 0.8 + k * 0.25, at.z));
        }
        dragon.clips.add("0|vol|1");
        dragon.clips.add("3.4|plane|1");
        dragon.clips.add("5.6|vol|1");
        dragon.sounds.add("1.0|wings");
        dragon.sounds.add("2.2|ambient");
        dragon.sounds.add("5.7|wings");
        return p;
    }

    /** 9 - above the treetops, the whole sky (the client turns the camera to the moons). */
    private Plan sky(BlockPos altar) {
        Plan p = new Plan(9, 7.0F, altar);
        p.sky = true;
        int t = highest(altar.getX(), altar.getZ(), 14);
        double y = Math.max(altar.getY() + 7, t == NONE ? 0 : t + 2.5);
        Vec3 at = new Vec3(altar.getX() + 0.5, y, altar.getZ() + 0.5);
        p.cam(0, at, 0, -20, 68);
        p.cam(7, at.add(0, 2.2, 0), 0, -26, 64);
        return p;
    }

    /** 10 - back to the traveller, slowly, and into their eyes. */
    private Plan home(BlockPos altar, Vec3 feet, float yaw) {
        Plan p = new Plan(10, 5.0F, altar);
        p.hour = -2;
        Vec3 eyes = feet.add(0, 1.62, 0);
        double turn = 0;
        for (double t : new double[]{14, -14, 26, -26, 38, -38, 55, -55, 80, -80}) {
            Vec3 d = way(yaw + 180 + t);
            if (clear(eyes.add(d.scale(1.0)).add(0, 0.4, 0), eyes.add(d.scale(11)).add(0, 4.6, 0))) {
                turn = t;
                break;
            }
        }
        double[] when = {0, 1.4, 2.8, 3.9, 4.6, 5.0}, far = {11, 8.6, 5.6, 2.7, 0.8, 0.0}, up = {4.6, 3.3, 1.9, 0.75, 0.15, 0};
        for (int i = 0; i < when.length; i++) {
            double k = far[i] / 11.0;
            Vec3 at = eyes.add(way(yaw + 180 + turn * k).scale(far[i])).add(0, up[i], 0);
            double pitch = Math.toDegrees(Math.atan2(up[i] * 0.8, Math.max(1.5, far[i])));
            p.cam(when[i], at, yaw + turn * k, i == when.length - 1 ? 0 : pitch, 66 + 4 * (1 - k));
        }
        return p;
    }

    // ------------------------------------------------------------------ the Seas of Regolith: shots 4 and 5

    List<Plan> sea(Reperage.Spot spot) {
        Vec3 d = new Vec3(spot.dx(), 0, spot.dz()), s = right(d);
        double sea = surface;
        // the exact place to go under: the deepest open water near the spot
        Vec3 w = new Vec3(spot.x() + 0.5, 0, spot.z() + 0.5);
        double best = 1.0E9;
        for (int k = -12; k <= 12; k += 4) {
            for (int o = -12; o <= 12; o += 4) {
                Vec3 q = new Vec3(spot.x() + 0.5, 0, spot.z() + 0.5).add(d.scale(k)).add(s.scale(o));
                double cost = 0;
                for (int f = -8; f <= 36; f += 4) {
                    int b = highestBed(q.x + d.x * f, q.z + d.z * f, 4);
                    cost += b == NONE ? 30 : Math.max(0, b - (sea - 17)) + b * 0.02;
                }
                if (cost < best) {
                    best = cost;
                    w = q;
                }
            }
        }
        BlockPos origin = BlockPos.containing(w.x, sea, w.z);
        double yaw = Plan.yaw(d);
        Plan fly = new Plan(4, 7.0F, origin).hour(4600, 30);
        Vec3 from = w.add(d.scale(-62));
        double[] y = new double[9];
        for (int i = 0; i <= 8; i++) {
            double f = i / 8.0;
            Vec3 at = from.add(d.scale(62 * f));
            double e = f * f * (3 - 2 * f);
            int t = highest(at.x, at.z, 5);
            y[i] = Math.max(sea + 34 - 32.6 * e, i == 8 ? 0 : (t == NONE ? 0 : t) + (i >= 7 ? 1.2 : 5));
        }
        for (int i = 6; i >= 0; i--) {
            y[i] = Math.max(y[i], y[i + 1]);
        }
        for (int i = 0; i <= 8; i++) {
            double f = i / 8.0;
            Vec3 at = from.add(d.scale(62 * f)).add(s.scale(Math.sin(f * Math.PI) * -5));
            fly.cam(7.0 * f, new Vec3(at.x, y[i], at.z), yaw - 8 * Math.sin(f * Math.PI), i == 8 ? 12 : 17 - 10 * f, 66);
        }
        // the same movement goes on under the surface
        Plan under = new Plan(5, 7.0F, origin);
        double low = -1000;
        for (int f = 0; f <= 20; f += 4) {
            low = Math.max(low, highestBed(w.x + d.x * f, w.z + d.z * f, 3));
        }
        double deep = Math.max(low + 4.5, sea - 11);
        deep = Math.min(deep, sea - 3.5);
        double[] uf = {0, 2.6, 5.4, 9.5, 13.5, 17}, ut = {0, 0.6, 1.4, 3.2, 5.1, 7.0}, up = {12, 34, 24, 6, -2, -4};
        double[] uy = {y[8], sea - 1.2, sea - 4.5, deep + 1.2, deep, deep + 0.5};
        for (int i = 0; i < uf.length; i++) {
            Vec3 at = w.add(d.scale(uf[i]));
            under.cam(ut[i], new Vec3(at.x, Math.max(uy[i], low + 2), at.z), yaw + (i > 2 ? (i - 2) * 2.5 : 0), up[i], i == 0 ? 66 : 70);
        }
        RandomSource rnd = RandomSource.create(77);
        for (int i = 0; i < 16; i++) { // the lantern jellyfish, all around the way
            double f = 10 + rnd.nextDouble() * 21, side = (i % 2 == 0 ? 1 : -1) * (3.8 + rnd.nextDouble() * (2.5 + f * 0.35));
            Vec3 at = w.add(d.scale(f)).add(s.scale(side));
            int b = highestBed(at.x, at.z, 1);
            double yy = Mth.clamp(deep - 3.5 + rnd.nextDouble() * 9, (b == NONE ? 0 : b) + 1.5, sea - 2.6);
            Plan.Actor a = under.actor("meduse_lanterne");
            under.step(a, 0, new Vec3(at.x, yy, at.z), rnd.nextInt(360));
            under.step(a, 7.3, new Vec3(at.x + rnd.nextDouble() - 0.5, Math.min(yy + 0.9 + rnd.nextDouble(), sea - 1.6), at.z + rnd.nextDouble() - 0.5), rnd.nextInt(360));
            a.clips.add("0|pulsation|1");
        }
        for (int i = 0; i < 22; i++) { // a school of small fish crosses close by, another further
            boolean first = i < 13;
            double lag = rnd.nextDouble() * 4.5, h = rnd.nextDouble() * 2.4 - 1.2, depth = rnd.nextDouble() * 3;
            Plan.Actor a = under.actor("fusant_amethyste");
            for (int k = 0; k <= 6; k++) {
                double t = k * 1.22;
                double run = first ? -13 - lag + t * 3.4 : 15 + lag - t * 2.6;
                Vec3 at = w.add(d.scale((first ? 13 : 21) + depth + t * 0.8)).add(s.scale(run));
                under.step(a, t, new Vec3(at.x, clampWater(at, deep + (first ? 0.6 : 2.4) + h + Math.sin(t * 1.3 + lag) * 0.35), at.z));
            }
            a.clips.add("0|nage-banc|1");
        }
        for (int i = 0; i < 2; i++) {
            Plan.Actor a = under.actor("voilier_des_brisants");
            for (int k = 0; k <= 4; k++) {
                Vec3 at = w.add(d.scale(17 + i * 3)).add(s.scale(9 - i * 2 - k * 3.2));
                under.step(a, k * 1.8, new Vec3(at.x, clampWater(at, deep + 3.4 - i), at.z));
            }
            a.clips.add("0|nage|1");
        }
        for (int f = 9; f <= 33; f += 6) { // a glimmer in the depths, so that their colours are seen
            for (int o = -8; o <= 8; o += 8) {
                BlockPos q = BlockPos.containing(w.add(d.scale(f)).add(s.scale(o)).add(0, deep + 1.5, 0));
                if (state(q).is(Blocks.WATER) && state(q).getFluidState().isSource()) {
                    under.props.add(new Plan.Prop(q, "minecraft:light[level=11,waterlogged=true]"));
                }
            }
        }
        // the Pilgrim of the Crescent passes, immense and slow; behind it, the Kraken rises out of the dark
        Plan.Actor pilgrim = under.actor("pelerin_du_croissant");
        for (int k = 0; k <= 6; k++) {
            Vec3 at = w.add(d.scale(31)).add(s.scale(-17 + k * 4.4));
            under.step(pilgrim, k * 1.22, new Vec3(at.x, clampWater(at, deep + 1.4 + k * 0.15), at.z));
        }
        pilgrim.clips.add("0|croisiere|1");
        pilgrim.sounds.add("1.6|ambient");
        Plan.Actor kraken = under.actor("kraken_des_profondeurs");
        for (int k = 0; k <= 6; k++) {
            Vec3 at = w.add(d.scale(35 - k * 1.1)).add(s.scale(10 - k * 0.9));
            under.step(kraken, k * 1.22, new Vec3(at.x, clampWater(at, deep - 6 + k * 1.05), at.z), yaw + 160);
        }
        kraken.clips.add("0|nage|1");
        kraken.sounds.add("4.2|ambient");
        return List.of(fly, under);
    }

    private double clampWater(Vec3 at, double y) {
        int b = highestBed(at.x, at.z, 1);
        return Mth.clamp(y, Math.min(surface - 2, (b == NONE ? 0 : b) + 0.8), surface - 1.6);
    }

    // ------------------------------------------------------------------ the Scarlet Lands and their sea: shots 7 and 8

    List<Plan> scarlet(Reperage.Spot spot) {
        Vec3 in = new Vec3(spot.dx(), 0, spot.dz()), out = in.scale(-1), s = right(in);
        double sea = surface;
        // the real shoreline
        Vec3 c = new Vec3(spot.x() + 0.5, 0, spot.z() + 0.5);
        for (int k = 40; k >= -40; k -= 2) {
            Vec3 q = c.add(in.scale(k));
            int b = bed(q.x, q.z);
            if (b != NONE && b < sea) {
                c = q.add(in.scale(2));
                break;
            }
        }
        BlockPos origin = BlockPos.containing(c.x, sea, c.z);
        Plan wastes = new Plan(7, 7.0F, origin).hour(11300, 90);
        Vec3 from = c.add(in.scale(100)), to = c.add(in.scale(42));
        int n = 8;
        double[] y = flight(from, to, n, 4.6, sea + 8);
        double yaw = Plan.yaw(out);
        for (int i = 0; i <= n; i++) {
            double f = i / (double) n;
            Vec3 at = from.add(to.subtract(from).scale(f)).add(s.scale(Math.sin(f * Math.PI) * 5));
            wastes.cam(7.0 * f, new Vec3(at.x, y[i], at.z), yaw + 12 - 16 * f, 13 - 4 * f, 66);
        }
        // Fauchecendres run under the camera and overtake it, Tuskers cross, scavengers turn in the sky
        double[][] pack = {{4, -9, 0}, {-3, -13, 0.4}, {9, -17, 0.8}};
        for (double[] q : pack) {
            Plan.Actor a = wastes.actor("fauchecendre");
            walk(wastes, a, from.add(s.scale(q[0])).add(out.scale(q[1] + 26)), out, 9.4 - q[2], 0, 7.25);
            a.clips.add("0|fauchecendre.course|1");
        }
        wastes.actors.get(0).sounds.add("0.8|alert");
        wastes.actors.get(1).sounds.add("2.6|ambient");
        for (int i = 0; i < 4; i++) {
            Plan.Actor a = wastes.actor("tusker");
            walk(wastes, a, c.add(in.scale(46 - (i % 2) * 5)).add(s.scale(-13 - i * 4.5)), s, 1.3, 0, 7.25);
            a.clips.add("0|tusker.marche|1");
        }
        for (int i = 0; i < 5; i++) {
            Plan.Actor a = wastes.actor("charognard_ecarlate");
            Vec3 mid = c.add(in.scale(34)).add(s.scale(6));
            double high = Math.max(highest(mid.x, mid.z, 14) + 9, sea + 20) + i * 1.4, r = 9 + i * 2.2;
            for (int k = 0; k <= 12; k++) {
                double w = i * 1.3 + k * 0.33 * 9 / r;
                wastes.step(a, k * 0.62, new Vec3(mid.x + Math.cos(w) * r, high, mid.z + Math.sin(w) * r));
            }
            a.clips.add("0|charognard.plane|1");
        }
        // along the shore, low over the water
        Plan shore = new Plan(8, 6.0F, origin).hour(12350, 60);
        shore.redMoon = true;
        double side = 1;
        double depthA = 0, depthB = 0;
        for (int k = 6; k <= 40; k += 6) {
            depthA += depth(c.add(out.scale(26)).add(s.scale(k)));
            depthB += depth(c.add(out.scale(26)).add(s.scale(-k)));
        }
        // the moons rise in the east at dusk: the camera goes that way if the sea is deep enough there
        if (depthB > depthA + (s.x > 0 ? 30 : -30)) {
            side = -1;
        }
        Vec3 along = s.scale(side);
        double[] ys = new double[7];
        for (int i = 0; i <= 6; i++) {
            Vec3 at = c.add(out.scale(13)).add(along.scale(-20 + i * 4.2));
            int t = highest(at.x, at.z, 3);
            ys[i] = Math.max(sea + 4.2, (t == NONE ? 0 : t) + 2.0);
        }
        for (int i = 0; i <= 6; i++) {
            double f = i / 6.0;
            Vec3 at = c.add(out.scale(13)).add(along.scale(-20 + i * 4.2));
            double h = (ys[Math.max(0, i - 1)] + ys[i] + ys[Math.min(6, i + 1)]) / 3;
            Vec3 look = along.scale(1.0).add(in.scale(0.42 - 0.8 * f));
            shore.cam(6.0 * f, new Vec3(at.x, Math.max(h, ys[i]), at.z), Plan.yaw(look), 9 - 2 * f, 66);
        }
        for (int i = 0; i < 2; i++) { // the Prionosuchus of the strand
            Plan.Actor a = shore.actor("prionosuchus_des_greves");
            Vec3 at = c.add(along.scale(2 + i * 9));
            for (int k = -6; k <= 14; k++) { // on the first dry ground
                Vec3 q = c.add(along.scale(2 + i * 9)).add(in.scale(k));
                int g = ground(q.x, q.z), b = bed(q.x, q.z);
                if (g != NONE && b >= g && g > sea) {
                    at = q.add(in.scale(0.6));
                    // room around it: not half in the bank
                    for (double back = 0; back <= 2.4 && !roomy(at); back += 0.4) {
                        at = at.add(out.scale(0.4));
                    }
                    break;
                }
            }
            if (i > 0 && !roomy(at)) {
                shore.actors.remove(a);
                continue;
            }
            if (i == 0) {
                walk(shore, a, at, along.add(out.scale(0.35)).normalize(), 1.35, 0, 6.25);
                a.clips.add("0|prionosuchus.marche|1");
                a.sounds.add("0.9|ambient");
            } else {
                int g = ground(at.x, at.z);
                shore.step(a, 0, new Vec3(at.x, g == NONE ? sea + 1 : g, at.z), Plan.yaw(out) + 40);
                a.clips.add("0|prionosuchus.repos_terre|1");
            }
        }
        // the Mosasaure of the depths: its back breaks the surface, then it goes down before the lens
        Plan.Actor beast = shore.actor("mosasaure_des_gouffres");
        double[] mt = {0, 1.2, 2.4, 3.4, 4.4, 5.3, 6.2}, mo = {38, 33, 28, 24, 21, 19, 17}, ma = {30, 28, 25, 22, 19.5, 17, 14}, my = {-5, -2.6, -0.7, 0.1, -0.3, -2.0, -4.6};
        for (int i = 0; i < mt.length; i++) {
            Vec3 at = c.add(out.scale(mo[i])).add(along.scale(ma[i]));
            int b = highestBed(at.x, at.z, 2);
            shore.step(beast, mt[i], new Vec3(at.x, Math.max(sea + my[i], (b == NONE ? 0 : b) + 0.3), at.z));
        }
        beast.clips.add("0|mosasaure.nage|1");
        beast.sounds.add("2.3|breath");
        beast.sounds.add("3.4|ambient");
        return List.of(wastes, shore);
    }

    private boolean roomy(Vec3 at) {
        int g = ground(at.x, at.z);
        for (int i = -1; i <= 1; i++) {
            for (int k = -1; k <= 1; k++) {
                if (g == NONE || ground(at.x + i * 1.2, at.z + k * 1.2) > g + 1) {
                    return false;
                }
            }
        }
        return true;
    }

    private double depth(Vec3 at) {
        int b = highestBed(at.x, at.z, 3);
        return b == NONE ? 0 : Mth.clamp(surface - b, 0, 12);
    }

    // ------------------------------------------------------------------ under the Vale: shot 6

    /** 6 - a slow way through a cave: the largest, the greenest and the richest found within five chunks of the altar. */
    List<Plan> cave(BlockPos altar) {
        RandomSource rnd = RandomSource.create(altar.asLong());
        Vec3 bestAt = null, bestWay = null;
        double best = -1.0E9;
        int tried = 0;
        for (int i = 0; i < 9000 && tried < 260; i++) {
            BlockPos p = new BlockPos(altar.getX() + rnd.nextInt(141) - 70, -46 + rnd.nextInt(92), altar.getZ() + rnd.nextInt(141) - 70);
            if (Plan.STUDIO && i < 400 && System.getProperty("behemothmoon.studio.cave") != null) { // the cave already chosen
                String[] c = System.getProperty("behemothmoon.studio.cave").split(",");
                p = new BlockPos(Integer.parseInt(c[0]) + rnd.nextInt(3) - 1, Integer.parseInt(c[1]) + rnd.nextInt(5), Integer.parseInt(c[2]) + rnd.nextInt(3) - 1);
            } else if (Plan.STUDIO && i == 400 && bestAt != null) {
                break;
            }
            int g = height(Heightmap.Types.WORLD_SURFACE, p.getX(), p.getZ());
            if (g == NONE || p.getY() > g - 14 || !free(p) || !free(p.above()) || !free(p.below())) {
                continue;
            }
            int down = 0;
            while (down < 6 && free(p.below(down + 1))) {
                down++;
            }
            if (down >= 6 || state(p.below(down + 1)).is(Blocks.LAVA)) {
                continue;
            }
            tried++;
            Vec3 at = Vec3.atCenterOf(p.below(Math.max(0, down - 2)));
            for (int a = 0; a < 12; a++) {
                Vec3 d = way(a * 30.0);
                if (!corridor(at, d, 11)) {
                    continue;
                }
                double score = see(at, d, rnd);
                if (score > best) {
                    best = score;
                    bestAt = at;
                    bestWay = d;
                }
            }
        }
        BehemothMoon.LOGGER.info("[Cinema] the cave: score {} at {} ({} places looked at)", String.format("%.1f", best),
                bestAt == null ? "none" : BlockPos.containing(bestAt).toShortString(), tried);
        if (bestAt == null) {
            return null;
        }
        BlockPos origin = BlockPos.containing(bestAt);
        Plan p = new Plan(6, 7.0F, origin).hour(6000, 0);
        double yaw = Plan.yaw(bestWay);
        for (int i = 0; i <= 4; i++) {
            double f = i / 4.0;
            Vec3 at = bestAt.add(bestWay.scale(10 * f));
            p.cam(7 * f, at.add(0, 0.2 * Math.sin(f * Math.PI), 0), yaw - 13 + 24 * f, 3 - 5 * f, 70);
        }
        light(p, bestAt, bestWay);
        if (Plan.STUDIO) { // no hanging vine brushes the lens (on this screen only)
            java.util.Set<BlockPos> gone = new java.util.HashSet<>();
            for (double k = 0; k <= 12.5; k += 0.5) {
                BlockPos m = BlockPos.containing(bestAt.add(bestWay.scale(k)));
                for (BlockPos q : BlockPos.betweenClosed(m.offset(-2, 0, -2), m.offset(2, 2, 2))) {
                    BlockPos v = q.immutable();
                    for (int n = 0; n < 12 && BuiltInRegistries.BLOCK.getKey(state(v).getBlock()).getPath().contains("vine"); n++, v = v.below()) {
                        gone.add(v);
                    }
                }
            }
            gone.forEach(v -> p.props.add(new Plan.Prop(v, "minecraft:air")));
        }
        // the life of the caves, on the ground before the lens
        String[] who = {"sonde_roche", "mousselet_des_corniches", "mousselet_des_corniches", "sonde_roche", "mousselet_des_corniches"};
        int k = 0;
        Vec3 s = right(bestWay);
        for (int i = 0; i < 60 && k < who.length; i++) {
            Vec3 at = bestAt.add(bestWay.scale(6 + rnd.nextDouble() * 12)).add(s.scale(rnd.nextDouble() * 9 - 4.5));
            BlockPos q = BlockPos.containing(at);
            int down = 0;
            while (down < 8 && free(q.below())) {
                q = q.below();
                down++;
            }
            if (down >= 8 || !free(q) || !free(q.above()) || !state(q.below()).isFaceSturdy(moon, q.below(), Direction.UP)) {
                continue;
            }
            Plan.Actor a = p.actor(who[k]);
            boolean mousselet = who[k].startsWith("m");
            p.step(a, 0, new Vec3(at.x, q.getY(), at.z), rnd.nextInt(360));
            a.clips.add("0|" + (mousselet ? k == 1 ? "mousselet.veille" : "mousselet.pature" : k == 0 ? "sondage" : "veille") + "|1");
            k++;
        }
        for (int i = 0; i < 7; i++) {
            Plan.Actor a = p.actor("papillon_des_voutes");
            for (int j = 0; j <= 9; j++) {
                double t = j * 0.8, w = i * 2.3 + j * 0.9;
                Vec3 at = bestAt.add(bestWay.scale(4.5 + i * 1.5 + t * 0.9)).add(s.scale(Math.sin(w) * 1.5 + (i % 3 - 1) * 1.1)).add(0, 0.5 + Math.sin(w * 1.6) * 0.6, 0);
                if (!free(BlockPos.containing(at))) {
                    at = bestAt.add(bestWay.scale(4.5 + t * 0.9)).add(0, 0.6, 0);
                }
                p.step(a, t, at);
            }
            a.clips.add("0|papillon.vol|1");
        }
        return List.of(p);
    }

    private boolean corridor(Vec3 at, Vec3 d, int length) {
        Vec3 s = right(d).scale(0.8);
        return clear(at, at.add(d.scale(length))) && clear(at.add(s), at.add(s).add(d.scale(length))) && clear(at.subtract(s), at.subtract(s).add(d.scale(length)))
                && clear(at.add(0, 0.8, 0), at.add(d.scale(length)).add(0, 0.8, 0));
    }

    private boolean rich(BlockState b) {
        String n = BuiltInRegistries.BLOCK.getKey(b.getBlock()).getPath();
        return n.endsWith("_ore");
    }

    /** What the camera would see from the middle of its way: room, plants, lights, ores. */
    private double see(Vec3 at, Vec3 d, RandomSource rnd) {
        Vec3 eye = at.add(d.scale(4)), s = right(d);
        double score = 0, room = 0;
        int open = 0, near = 0;
        for (int i = -5; i <= 5; i++) {
            for (int k = -3; k <= 3; k++) {
                Vec3 ray = d.add(s.scale(i * 0.17)).add(0, k * 0.17, 0).normalize();
                int far = 0;
                double plants = 0;
                for (; far < 34; far++) {
                    BlockPos q = BlockPos.containing(eye.add(ray.scale(far + 0.5)));
                    BlockState b = state(q);
                    if (b.isAir()) {
                        continue;
                    }
                    if (b.is(Blocks.LAVA)) {
                        score -= 0.4;
                    }
                    if (rich(b)) {
                        score += 2.5;
                    } else {
                        plants += b.getLightEmission() > 0 ? 0.7 : b.getFluidState().is(FluidTags.WATER) ? 0.4 : !b.isSolidRender(moon, q) ? 0.4 : 0;
                    }
                    if (!free(q)) {
                        break;
                    }
                }
                score += Math.min(1.1, plants);
                open += far >= 34 ? 1 : 0; // beyond, nothing is drawn: a void
                near += far < 4 ? 1 : 0;
                room += far;
            }
        }
        return score * 0.6 + room / 77.0 * 1.3 - open * 1.6 - Math.max(0, near - 12) * 0.7;
    }

    /** Soft lights the film alone shows, so that the cave is seen; and ores in its walls if none is in view. */
    private void light(Plan p, Vec3 at, Vec3 d) {
        Vec3 s = right(d);
        int ores = 0;
        List<BlockPos> walls = new ArrayList<>();
        for (int i = -5; i <= 5; i++) {
            for (int k = -3; k <= 3; k++) {
                Vec3 ray = d.add(s.scale(i * 0.16)).add(0, k * 0.15, 0).normalize();
                for (int f = 4; f < 26; f++) {
                    BlockPos q = BlockPos.containing(at.add(d.scale(4)).add(ray.scale(f)));
                    BlockState b = state(q);
                    if (free(q)) {
                        continue;
                    }
                    if (rich(b)) {
                        ores++;
                    } else if (b.isSolidRender(moon, q) && f > 5 && f < 20) {
                        walls.add(q);
                    }
                    break;
                }
            }
        }
        for (int f = 2; f <= 22; f += 5) {
            for (int side = -1; side <= 1; side += 2) {
                for (int up = 3; up >= 0; up--) {
                    BlockPos q = BlockPos.containing(at.add(d.scale(f)).add(s.scale(side * 3.5)).add(0, up, 0));
                    if (state(q).isAir()) {
                        p.props.add(new Plan.Prop(q, "minecraft:light[level=" + (f < 6 ? 8 : 11) + "]"));
                        break;
                    }
                }
            }
        }
        String[] which = {"selenite_ore", "heliorite_ore", "selenite_ore", "lunar_coal_ore"};
        for (int i = 0; ores < 5 && i < 4 && walls.size() > 8; i++) {
            BlockPos q = walls.get((walls.size() * (2 * i + 1)) / 8);
            for (BlockPos o : new BlockPos[]{q, q.above(), q.east(), q.south().below()}) {
                if (state(o).isSolidRender(moon, o)) {
                    p.props.add(new Plan.Prop(o, BehemothMoon.MOD_ID + ":" + which[i]));
                }
            }
            ores += 2;
        }
    }
}
