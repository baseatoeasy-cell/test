package dev.behemothmoon.lieux;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.worldgen.GiantJadeTreeFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.FutureTask;

/**
 * v2.51.0 - where the places of Béhémoon stand (Alexandre, 29/12 to 01/01: the villages of the Vale, the Legion's strongholds). Worked out from the
 * world's seed and the relief's own curve alone, whatever has been explored: every chunk finds the same places, draws its part of them
 * (Pose), and a command can point to one that nobody has seen.
 */
public final class Lieux {
    /** Top block of every water of Béhémoon. */
    public static final int EAU = 62;

    /** What the land is worked out from; plus: how far above the curve the ground is around here. */
    public record Monde(ChunkGenerator gen, RandomState etat, long graine, LevelHeightAccessor h, double plus) {
        public Monde(ChunkGenerator gen, RandomState etat, long graine, LevelHeightAccessor h) {
            this(gen, etat, graine, h, 0);
        }

        public static Monde de(ServerLevel l) {
            return new Monde(l.getChunkSource().getGenerator(), l.getChunkSource().randomState(), l.getSeed(), l);
        }

        /** Height of the ground's top block, by the relief's curve. */
        public double haut(int x, int z) {
            return 63 + plus + 128 * etat.router().depth().compute(new DensityFunction.SinglePointContext(x, 64, z));
        }

        /** The true height of the ground's top block (a hundred times slower). */
        public int vrai(int x, int z) {
            return gen.getBaseHeight(x, z, net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, h, etat) - 1;
        }

        /** This land, its curve set right around here. */
        Monde juste(int x, int z, int r) {
            List<Double> e = new ArrayList<>();
            for (int a = -3; a <= 3; a++) {
                for (int b = -3; b <= 3; b++) {
                    int X = x + a * r / 3, Z = z + b * r / 3;
                    e.add(vrai(X, Z) - haut(X, Z));
                }
            }
            e.sort(null);
            return new Monde(gen, etat, graine, h, plus + e.get(e.size() / 2));
        }

        public boolean biome(int x, int z, List<String> l) {
            var b = gen.getBiomeSource().getNoiseBiome(x >> 2, 16, z >> 2, etat.sampler());
            for (String s : l) {
                if (b.is(BehemothMoon.id(s))) {
                    return true;
                }
            }
            return false;
        }
    }

    private static final class Memoire {
        final long graine;
        final List<Map<Long, FutureTask<Lieu>>> cases = new ArrayList<>();

        Memoire(long g) {
            graine = g;
            for (Genre ignored : Genre.values()) {
                cases.add(new ConcurrentHashMap<>());
            }
        }
    }

    private static volatile Memoire memoire = new Memoire(0);

    private Lieux() {
    }

    private static Memoire memoire(long graine) {
        Memoire m = memoire;
        if (m.graine != graine) {
            synchronized (Lieux.class) {
                m = memoire;
                if (m.graine != graine) {
                    memoire = m = new Memoire(graine);
                }
            }
        }
        return m;
    }

    private static long cle(int a, int b) {
        return (long) a << 32 ^ b & 0xFFFFFFFFL;
    }

    private static <T> T une(Map<Long, FutureTask<T>> m, long k, java.util.concurrent.Callable<T> c) {
        FutureTask<T> f = m.get(k);
        if (f == null) {
            FutureTask<T> n = new FutureTask<>(c);
            f = m.putIfAbsent(k, n);
            if (f == null) {
                f = n;
                n.run();
            }
        }
        try {
            return f.get();
        } catch (InterruptedException | java.util.concurrent.ExecutionException e) {
            BehemothMoon.LOGGER.error("[Behemoon] a place could not be worked out", e);
            return null;
        }
    }

    /** The place of this kind in this square of the world, or null. */
    @Nullable
    public static Lieu dans(Monde w, Genre g, int cx, int cz) {
        if (g == Genre.ARRIVEE && (cx != 0 || cz != 0)) {
            return null;
        }
        return une(memoire(w.graine).cases.get(g.ordinal()), cle(cx, cz), () -> {
            long t = System.nanoTime();
            Lieu l = g == Genre.ARRIVEE ? arrivee(w) : chercher(w, g, cx, cz);
            if (l != null && (l.village != null || (System.nanoTime() - t) > 50_000_000L)) {
                BehemothMoon.LOGGER.info("[Behemoon] {} at {} {} {} ({}), {} ms", g.cle(), l.x, l.y, l.z, l.nom(), (System.nanoTime() - t) / 1000000);
            }
            return l;
        });
    }

    /** Every place that touches this rectangle of columns, among the kinds that come before "avant" (null: all of them). */
    public static List<Lieu> sur(Monde w, int x0, int z0, int x1, int z1, @Nullable Genre avant) {
        List<Lieu> out = new ArrayList<>();
        for (Genre g : Genre.values()) {
            if (g == avant) {
                break;
            }
            if (g == Genre.ARRIVEE) {
                Lieu l = dans(w, g, 0, 0);
                if (l != null && l.touche(x0, z0, x1, z1)) {
                    out.add(l);
                }
                continue;
            }
            int p = g.pas * 16, r = g.rayon + g.marge + 8;
            for (int a = Math.floorDiv(x0 - r, p); a <= Math.floorDiv(x1 + r, p); a++) {
                for (int b = Math.floorDiv(z0 - r, p); b <= Math.floorDiv(z1 + r, p); b++) {
                    Lieu l = dans(w, g, a, b);
                    if (l != null && l.touche(x0, z0, x1, z1)) {
                        out.add(l);
                    }
                }
            }
        }
        return out;
    }

    /** The nearest place of this kind (and with this building, if given), at most r blocks away. */
    @Nullable
    public static Lieu pres(ServerLevel l, Genre g, @Nullable String plan, BlockPos from, int r) {
        Monde w = Monde.de(l);
        if (g == Genre.ARRIVEE) {
            return dans(w, g, 0, 0);
        }
        int p = g.pas * 16, gx = Math.floorDiv(from.getX(), p), gz = Math.floorDiv(from.getZ(), p);
        Lieu best = null;
        double bd = (double) r * r;
        for (int k = 0; k <= r / p + 1; k++) {
            if (best != null && bd < Math.pow((k - 1) * (double) p, 2)) {
                break;
            }
            for (int i = -k; i <= k; i++) {
                for (int j = -k; j <= k; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != k) {
                        continue;
                    }
                    Lieu q = dans(w, g, gx + i, gz + j);
                    if (q != null && (plan == null || q.nom().equals(plan))) {
                        double d = Math.pow(q.x - from.getX(), 2) + Math.pow(q.z - from.getZ(), 2);
                        if (d < bd) {
                            bd = d;
                            best = q;
                        }
                    }
                }
            }
        }
        return best;
    }

    /** The altar of the village where travellers arrive; null where the land has none (or was made before it). */
    @Nullable
    public static BlockPos autel(ServerLevel l) {
        Lieu v = Pose.ancien ? null : dans(Monde.de(l), Genre.ARRIVEE, 0, 0);
        int[] a = v == null ? null : Plan.de("val/place_arrivee").chercher("behemothmoon:selenian_altar");
        if (a == null) {
            return null;
        }
        BlockPos p = new BlockPos(v.x + a[0], v.y + v.village.pieces.get(0).y + a[1], v.z + a[2]);
        l.getChunk(p.getX() >> 4, p.getZ() >> 4);
        return l.getBlockState(p).is(dev.behemothmoon.registry.ModBlocks.SELENIAN_ALTAR.get()) ? p : null;
    }

    public static String court(String plan) {
        return plan.equals("val/ponton") ? "ponton_de_peche" : plan.substring(plan.indexOf('/') + 1); // (the Crescent has its own)
    }

    /** What one may ask for by name (/behemothmoon lieu ...): the kinds, and each small building by its own name. */
    public static List<String> noms() {
        List<String> l = new ArrayList<>(List.of("arrivee", "village", "bourg", "hameau"));
        for (Genre g : Genre.values()) {
            if (g.sol != Genre.Sol.VILLAGE) {
                if (g.plans.length == 1) {
                    l.add(g.cle());
                } else {
                    for (String p : g.plans) {
                        l.add(court(p));
                    }
                }
            }
        }
        return l;
    }

    @Nullable
    public static Lieu parNom(ServerLevel l, String nom, BlockPos from, int r) {
        if (nom.equals("arrivee")) {
            return pres(l, Genre.ARRIVEE, null, from, r);
        }
        if (nom.equals("village") || nom.equals("bourg") || nom.equals("hameau")) {
            return pres(l, Genre.VILLAGE, nom, from, r);
        }
        for (Genre g : Genre.values()) {
            if (g.cle().equals(nom)) {
                return pres(l, g, null, from, r);
            }
            for (String p : g.plans) {
                if (court(p).equals(nom)) {
                    return pres(l, g, p, from, r);
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ finding the ground

    private static Lieu chercher(Monde w, Genre g, int cx, int cz) {
        RandomSource r = RandomSource.create(w.graine ^ cx * 341873128712L ^ cz * 132897987541L ^ (g.ordinal() + 1) * 0x5B7E2F1L);
        if (g.rare > 1 && r.nextInt(g.rare) == 0) {
            return null;
        }
        int p = g.pas * 16, m = Math.min(p / 2 - 8, g.rayon + g.marge);
        Plan plan = null;
        if (g.plans.length > 0) {
            int n = g.plans.length;
            plan = Plan.de(g.plans[n == 1 ? 0 : Math.min(n - 1, (int) (n * Math.pow(r.nextDouble(), 1.35)))]);
        }
        boolean grand = g.rayon > 50;
        Lieu best = null;
        double note = Double.MAX_VALUE;
        for (int i = 0; i < (grand || g.pays == Genre.Pays.CROISSANT ? 160 : 48); i++) {
            int x = cx * p + m + r.nextInt(Math.max(1, p - 2 * m)), z = cz * p + m + r.nextInt(Math.max(1, p - 2 * m));
            if (!w.biome(x, z, g.pays.biomes)) {
                continue;
            }
            if (g.sol == Genre.Sol.VILLAGE) {
                Lieu v = village(w, g, x, z, r);
                if (v != null) {
                    return v;
                }
                continue;
            }
            if (plan.nom.equals("val/ponton")) {
                int[] b = rivage(w, x, z, 96);
                if (b == null) {
                    continue;
                }
                x = b[0];
                z = b[1];
            } else if (g.sol == Genre.Sol.COTE || g.sol == Genre.Sol.PORT || g.sol == Genre.Sol.RIVE) {
                int[] b = rivage(w, x, z, 200);
                if (b == null) {
                    continue;
                }
                x = b[0];
                z = b[1];
            }
            int k0 = g == Genre.THALVEN ? 0 : r.nextInt(4);
            for (int j = 0; j < (g == Genre.THALVEN ? 1 : 4); j++) {
                double[] e = essai(w, g, plan, x, z, k0 + j & 3);
                if (e == null || e[1] >= note) {
                    continue;
                }
                Lieu l = new Lieu(g, plan, (int) e[2], (int) e[0], (int) e[3], k0 + j & 3);
                if (Math.floorDiv(l.x, p) != cx || Math.floorDiv(l.z, p) != cz || occupe(w, l)) {
                    continue;
                }
                if (!plan.nom.equals("val/ponton") && (g.sol == Genre.Sol.PLAT || g.sol == Genre.Sol.COLLINE || g.sol == Genre.Sol.SOUS_ILE)) {
                    int y = vrai(w, g, plan, l); // (its true ground: the curve does not know everything)
                    if (y == Integer.MIN_VALUE) {
                        continue;
                    }
                    l = new Lieu(g, plan, l.x, y, l.z, l.k);
                } else if (g.sol != Genre.Sol.LARGE && !rivageVrai(w, g, plan, l)) {
                    continue;
                }
                note = e[1];
                best = l;
                if (!grand && (g.sol != Genre.Sol.COLLINE || note < 2)) {
                    return best;
                }
            }
        }
        return best;
    }

    /** The true height of the ground under this building, or MIN_VALUE if it is too broken, or under water. */
    private static int vrai(Monde w, Genre g, Plan plan, Lieu l) {
        int[] q = plan.parcelle, v = new int[25];
        double trop = g.pente * 1.5 + 2;
        int[] ordre = {12, 0, 24, 4, 20, 2, 10, 14, 22, 6, 8, 16, 18, 1, 3, 5, 7, 9, 11, 13, 15, 17, 19, 21, 23}; // (the middle and the corners first)
        int bas = Integer.MAX_VALUE, haut = Integer.MIN_VALUE, hors = 0;
        for (int i = 0; i < 25; i++) {
            int a = ordre[i], u = q[0] + (q[2] - q[0]) * (a % 5) / 4, c = q[1] + (q[3] - q[1]) * (a / 5) / 4, y = w.vrai(l.x + Plan.tx(u, c, l.k), l.z + Plan.tz(u, c, l.k));
            v[i] = y;
            if (y < EAU || Math.max(haut, y) - Math.min(bas, y) > trop) { // (one hole or one rock does not matter)
                if (++hors > 2) {
                    return Integer.MIN_VALUE;
                }
                continue;
            }
            bas = Math.min(bas, y);
            haut = Math.max(haut, y);
        }
        Arrays.sort(v);
        return v[12] < EAU || v[12] + plan.y0 < w.h.getMinBuildHeight() + 2 ? Integer.MIN_VALUE : v[12];
    }

    /** On a shore: is the sea truly where its plan wants water, and the bank truly low? */
    private static boolean rivageVrai(Monde w, Genre g, Plan p, Lieu l) {
        int[] q = p.parcelle;
        boolean pont = p.nom.equals("val/ponton"), rive = g.sol == Genre.Sol.RIVE, cote = g.sol == Genre.Sol.COTE;
        int bord = rive ? p.bord() : 0, mer = 0, eau = 0, terre = 0, bon = 0, lim = pont ? 5 : cote || rive ? 12 : 16;
        for (int i = 0; i < 36; i++) {
            int a = q[0] + (q[2] - q[0]) * (i % 6) / 5, c = q[1] + (q[3] + (cote ? 24 : 0) - q[1]) * (i / 6) / 5;
            int y = w.vrai(l.x + Plan.tx(a, c, l.k), l.z + Plan.tz(a, c, l.k));
            if (pont ? a >= 8 : rive ? c > bord + 2 : cote ? c > q[3] + 8 : c < 4) {
                mer++;
                eau += y < EAU ? 1 : 0;
            } else if (!cote || c <= q[3]) {
                terre++;
                bon += y >= EAU - 2 && y <= EAU + lim ? 1 : 0;
            }
        }
        return eau >= mer * .7 && bon >= terre * (rive ? .6 : .7);
    }

    /** Is there a more important place, or a dragon's den in the way? */
    private static boolean occupe(Monde w, Lieu l) {
        if (!sur(w, l.zone[0] - 10, l.zone[1] - 10, l.zone[2] + 10, l.zone[3] + 10, l.genre).isEmpty()) {
            return true;
        }
        if (l.genre.pays == Genre.Pays.VAL) {
            int t = GiantJadeTreeFeature.TERRITORY;
            for (int a = Math.floorDiv(l.zone[0] - 24, t); a <= Math.floorDiv(l.zone[2] + 24, t); a++) {
                for (int b = Math.floorDiv(l.zone[1] - 24, t); b <= Math.floorDiv(l.zone[3] + 24, t); b++) {
                    BlockPos d = GiantJadeTreeFeature.denSlot(w.graine, a, b);
                    if (d.getX() >= l.zone[0] - 20 && d.getX() <= l.zone[2] + 20 && d.getZ() >= l.zone[1] - 20 && d.getZ() <= l.zone[3] + 20) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** From a place inland, the nearest shore in one of four directions, at most r blocks away. */
    private static int[] rivage(Monde w, int x, int z, int r) {
        boolean sec = w.haut(x, z) > EAU;
        for (int d = 4; d <= r; d += 4) {
            for (int[] v : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                if (w.haut(x + v[0] * d, z + v[1] * d) > EAU != sec) {
                    return new int[]{x + v[0] * d, z + v[1] * d};
                }
            }
        }
        return null;
    }

    /**
     * This building here, turned so: {height of its ground, how good the place is (0: the best), x, z}; null if it cannot stand there. On a shore,
     * (x, z) is the shore itself and the building is brought to it.
     */
    private static double[] essai(Monde w, Genre g, Plan p, int x, int z, int k) {
        int[] q = p.parcelle;
        boolean pont = p.nom.equals("val/ponton"), rive = g.sol == Genre.Sol.RIVE;
        int bord = rive ? p.bord() : 0; // (the first row of its plan over the water)
        if (rive || pont || g.sol == Genre.Sol.COTE || g.sol == Genre.Sol.PORT) {
            // (which of its own columns is the shore: the tower's front, the quay, the bank under the pontoon)
            int a = pont ? 5 : rive ? (q[0] + q[2]) / 2 : 0, c = pont ? 3 : rive ? bord : g.sol == Genre.Sol.COTE ? q[3] + 3 : 4;
            x -= Plan.tx(a, c, k);
            z -= Plan.tz(a, c, k);
        }
        int pas = Math.max(4, (q[2] - q[0]) / 9), sec = 0, mer = 0;
        List<Double> h = new ArrayList<>();
        for (int a = q[0]; ; a = Math.min(q[2], a + pas)) {
            for (int c = q[1]; ; c = Math.min(q[3], c + pas)) {
                int wx = x + Plan.tx(a, c, k), wz = z + Plan.tz(a, c, k);
                double v = w.haut(wx, wz);
                if (g.sol == Genre.Sol.LARGE) {
                    if (v > EAU - (p.y0 < -5 ? 9 : 5)) {
                        return null;
                    }
                } else if (rive && c > bord + 2) {
                    if (v <= EAU) {
                        mer++;
                    } else {
                        sec++;
                    }
                } else if (pont ? a >= 8 : g.sol == Genre.Sol.PORT && c < 4) {
                    if (v <= EAU) {
                        mer++;
                    } else {
                        sec++;
                    }
                } else {
                    if (v < EAU + .5 && !(pont && a >= 2) && !(rive && c >= bord - 3) && !(g.sol == Genre.Sol.PORT && c < 12)) {
                        return null;
                    }
                    h.add(v);
                }
                if (c == q[3]) {
                    break;
                }
            }
            if (a == q[2]) {
                break;
            }
        }
        for (int[] c : new int[][]{{q[0], q[1]}, {q[2], q[1]}, {q[0], q[3]}, {q[2], q[3]}}) {
            if (!w.biome(x + Plan.tx(c[0], c[1], k), z + Plan.tz(c[0], c[1], k), g.pays.biomes)) {
                return null;
            }
        }
        if (g.sol == Genre.Sol.LARGE) {
            return new double[]{g == Genre.NAVIRE ? EAU + 2 : EAU, 0, x, z};
        }
        if (mer + sec > 0 && sec > mer / 4) {
            return null; // (it must stand over water)
        }
        if (g.sol == Genre.Sol.COTE) {
            for (int a = q[0]; a <= q[2]; a += 6) {
                for (int d = 10; d <= 34; d += 8) {
                    if (w.haut(x + Plan.tx(a, q[3] + d, k), z + Plan.tz(a, q[3] + d, k)) > EAU) {
                        return null; // (it watches the sea)
                    }
                }
            }
        }
        if (h.isEmpty()) {
            return null;
        }
        h.sort(null);
        double lo = h.get(0), hi = h.get(h.size() - 1), med = h.get(h.size() / 2);
        if (hi - lo > g.pente) {
            return null;
        }
        int y = rive ? EAU : pont ? EAU + 1 : g.sol == Genre.Sol.COTE || g.sol == Genre.Sol.PORT ? EAU + 2 : (int) Math.round(med);
        if (g.sol == Genre.Sol.COTE && hi > EAU + 12 || (g.sol == Genre.Sol.PORT || rive) && hi > EAU + (rive ? 14 : 16) || y + p.y0 < w.h.getMinBuildHeight() + 2) {
            return null;
        }
        double note = hi - lo;
        if (g.sol == Genre.Sol.SOUS_ILE) { // (the whole cave under the same isle, its roof nowhere bare)
            for (int a = p.x0; a < p.x0 + p.larg; a += 9) {
                for (int c = p.z0; c < p.z0 + p.prof; c += 9) {
                    double v = w.haut(x + Plan.tx(a, c, k), z + Plan.tz(a, c, k));
                    if (v < EAU - 1 || v < y - 9) {
                        return null;
                    }
                }
            }
        }
        if (g.sol == Genre.Sol.COLLINE) { // (the hill is behind it: its galleries go north)
            double dos = 0;
            for (int d = 8; d <= 32; d += 8) {
                for (int a = -12; a <= 12; a += 12) {
                    double v = w.haut(x + Plan.tx(a, q[1] - d, k), z + Plan.tz(a, q[1] - d, k)) - y;
                    if (v < -3) {
                        return null;
                    }
                    dos += v / 12;
                }
            }
            note = Math.max(0, 9 - dos);
        }
        return new double[]{y, note, x, z};
    }

    // ------------------------------------------------------------------ villages

    private static final class Sol implements Village.Terre {
        final Monde w;
        final int x, y, z;
        private final double[] vu = new double[401 * 401];

        Sol(Monde w, int x, int y, int z) {
            this.w = w;
            this.x = x;
            this.y = y;
            this.z = z;
            Arrays.fill(vu, Double.NaN);
        }

        @Override
        public double haut(int a, int b) {
            if (Math.abs(a) > 200 || Math.abs(b) > 200) {
                return w.haut(x + a, z + b) - y;
            }
            int i = (a + 200) * 401 + b + 200;
            if (Double.isNaN(vu[i])) {
                vu[i] = w.haut(x + a, z + b) - y;
            }
            return vu[i];
        }

        @Override
        public boolean eau(int a, int b) {
            return Math.rint(haut(a, b)) < EAU - y;
        }

        @Override
        public int niveau() {
            return EAU - y;
        }

        @Override
        public int fond(int a, int b) {
            return (int) Math.rint(haut(a, b));
        }
    }

    /** The land around is the Vale, dry and level enough for so many blocks: the height of its middle; NaN if not. */
    private static double plaine(Monde w, int x, int z, int r, double pente, double eau) {
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            if (!w.biome(x + (int) (Math.cos(a) * r), z + (int) (Math.sin(a) * r), Genre.Pays.VAL.biomes)) {
                return Double.NaN;
            }
        }
        List<Double> h = new ArrayList<>();
        int mer = 0, n = 0, pas = Math.max(8, r / 6);
        for (int a = -r; a <= r; a += pas) {
            for (int b = -r; b <= r; b += pas) {
                if (a * a + b * b > r * r * 1.1) {
                    continue;
                }
                double v = w.haut(x + a, z + b);
                n++;
                if (v <= EAU) {
                    mer++;
                    if (a * a + b * b < 30 * 30) {
                        return Double.NaN;
                    }
                } else {
                    h.add(v);
                }
            }
        }
        if (h.isEmpty() || mer > n * eau) {
            return Double.NaN;
        }
        h.sort(null);
        // (a rise at the very edge does not count)
        double lo = h.get(h.size() / 12), hi = h.get(h.size() - 1 - h.size() / 12);
        return hi - lo > pente ? Double.NaN : h.get(h.size() / 2);
    }

    private static Lieu village(Monde w, Genre g, int x, int z, RandomSource r) {
        int d = r.nextInt(20);
        String genre = d < 7 ? "hameau" : d < 15 ? "village" : "bourg";
        int t = genre.equals("hameau") ? 58 : genre.equals("village") ? 72 : 88;
        double m = plaine(w, x, z, t, g.pente, .22);
        if (Double.isNaN(m)) {
            return null;
        }
        w = w.juste(x, z, t);
        m = plaine(w, x, z, t, g.pente, .22);
        if (Double.isNaN(m)) {
            return null;
        }
        int y = base(w, x, z);
        for (int i = 0; i < 4; i++) {
            Village v = new Village(genre, Village.FORMES.get(r.nextInt(Village.FORMES.size())), r.nextLong() >>> 20, new Sol(w, x, y, z));
            if (v.raides > 0 || v.manque.contains("chapelle") || v.manque.contains("auberge") || v.pieces.size() < (genre.equals("hameau") ? 7 : 12)) {
                continue;
            }
            Lieu l = new Lieu(g, v, x, y, z);
            return occupe(w, l) ? null : new Lieu(g, v.peupler(), x, y, z);
        }
        return null;
    }

    private static int base(Monde w, int x, int z) {
        double s = 0;
        for (int a = -12; a <= 12; a += 6) {
            for (int b = -12; b <= 12; b += 6) {
                s += w.haut(x + a, z + b);
            }
        }
        return (int) Math.round(s / 25);
    }

    /** The one village where every traveller arrives: in the Vale nearest to the middle of the world, with the Temple and every trade. */
    private static Lieu arrivee(Monde terre) {
        Set<String> tout = new java.util.HashSet<>(Village.METIERS);
        tout.addAll(List.of("auberge", "mine", "magie"));
        long t = System.nanoTime();
        Lieu best = null;
        int moins = 99, essais = 0;
        for (int passe = 0; passe < 3; passe++) {
            double pente = new double[]{12, 20, 34}[passe];
            for (int r = 0; r <= 4800; r += 48) {
                for (int i = 0; i < Math.max(1, r / 48 * 6); i++) {
                    double a = Math.PI * 2 * i / Math.max(1, r / 48 * 6);
                    int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
                    if (!terre.biome(x, z, Genre.Pays.VAL.biomes) || Double.isNaN(plaine(terre, x, z, 112, pente, .10))) {
                        continue;
                    }
                    Monde w = terre.juste(x, z, 90);
                    if (Double.isNaN(plaine(w, x, z, 112, pente, .10))) {
                        continue;
                    }
                    int y = base(w, x, z);
                    Sol s = new Sol(w, x, y, z);
                    boolean mouille = false; // (the Temple goes 100 blocks to the north)
                    for (int c = 20; c <= 104; c += 12) {
                        for (int b = -24; b <= 24; b += 12) {
                            mouille |= s.eau(b, -c) || Math.abs(s.haut(b, -c)) > 9;
                        }
                    }
                    if (mouille) {
                        continue;
                    }
                    for (int k = 0; k < 5; k++) {
                        Village v = new Village("arrivee", "croisee", (w.graine ^ x * 31L ^ z * 17L) * 5 + k & 0xFFFFFFFFL, s);
                        int n = (int) v.manque.stream().filter(tout::contains).count() * 3 + (v.raides > 0 ? 9 : 0);
                        if (n < moins && !occupe(w, new Lieu(Genre.ARRIVEE, v, x, y, z))) {
                            moins = n;
                            best = new Lieu(Genre.ARRIVEE, v, x, y, z);
                        }
                    }
                    if (moins == 0 || best != null && ++essais > 12) {
                        BehemothMoon.LOGGER.info("[Behemoon] the village of arrival: {} {} {}, pass {}, missing {}, steep {}, {} ms", best.x, best.y, best.z, passe, best.village.manque, best.village.raides,
                                (System.nanoTime() - t) / 1000000);
                        return new Lieu(Genre.ARRIVEE, best.village.peupler(), best.x, best.y, best.z);
                    }
                }
            }
        }
        BehemothMoon.LOGGER.warn("[Behemoon] no land for the village of arrival: the altar will stand alone");
        return best == null ? null : new Lieu(Genre.ARRIVEE, best.village.peupler(), best.x, best.y, best.z);
    }
}
