package dev.behemothmoon.worldgen;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * v2.36.0 (v2.36.1: far fewer, only where the water cuts the way) - the Vale's stone bridges (Alexandre, 22/12): from bank to bank over its rivers, on arches, built from the Vale's
 * own architecture blocks. One appears here and there as new lands are made; the Great Guardian's quest has one built where
 * there is none. A bridge is found by its banks: water 5 to 44 blocks wide (most of the Vale's rivers are over 22: an arch every
 * ten blocks or so), firm ground of a like height on both sides.
 */
public final class PontDuVal {
    /** The water's surface block. */
    public static final int WATER = 62;
    /** The widest river it crosses. */
    private static final int WIDE = 44;

    /** Height of the first free block over the ground of a column (rivers: of their bed). */
    public interface Ground {
        int at(int x, int z);
    }

    /** The relief's own curve (first free block), a hundred times cheaper than a column of the generator; thread-safe. */
    public static Ground curve(net.minecraft.world.level.levelgen.RandomState state) {
        var depth = state.router().depth();
        return (a, b) -> (int) Math.round(64 + 128 * depth.compute(new net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext(a, 64, b)));
    }

    public static Ground curve(ServerLevel l) {
        return curve(l.getChunkSource().randomState());
    }

    /** From (x, z) along the axis: length blocks, the banks at both ends; its height at each end. */
    public record Site(int x, int z, boolean alongX, int length, int y0, int y1) {
        public BlockPos middle() {
            double h = height(this, length / 2);
            return new BlockPos(alongX ? x + length / 2 : x, (int) Math.ceil(h), alongX ? z : z + length / 2);
        }

        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putIntArray("S", new int[]{x, z, alongX ? 1 : 0, length, y0, y1});
            return t;
        }

        static Site load(CompoundTag t) {
            int[] a = t.getIntArray("S");
            return a.length < 6 ? null : new Site(a[0], a[1], a[2] == 1, a[3], a[4], a[5]);
        }
    }

    private PontDuVal() {
    }

    // ------------------------------------------------------------------ where

    /** A crossing through this column of water, or null. */
    public static Site cross(Ground g, int cx, int cz) {
        Site best = null;
        for (boolean ax : new boolean[]{true, false}) {
            if (g.at(cx, cz) > WATER) {
                return null;
            }
            int a = 0, b = 0;
            while (a <= WIDE && at(g, cx, cz, ax, -a, 0) <= WATER) {
                a++;
            }
            while (b <= WIDE && at(g, cx, cz, ax, b, 0) <= WATER) {
                b++;
            }
            int w = a + b - 1;
            if (w < 5 || w > WIDE) {
                continue;
            }
            // its ends, four blocks on firm ground on each side (two at the widest)
            int in = w > 16 ? 3 : 4;
            int s = -a - in + 1, e = b + in - 1;
            int y0 = at(g, cx, cz, ax, s, 0), y1 = at(g, cx, cz, ax, e, 0);
            boolean ok = y0 > WATER && y1 > WATER && Math.max(y0, y1) <= 71 && Math.abs(y0 - y1) <= 4;
            for (int d = -3; ok && d <= 3; d += 3) {
                // (the banks run on to both sides, and the approach is no cliff)
                int p = at(g, cx, cz, ax, s, d), q = at(g, cx, cz, ax, e, d), p2 = at(g, cx, cz, ax, s - 3, d), q2 = at(g, cx, cz, ax, e + 3, d);
                ok = p > WATER && q > WATER && Math.abs(p - y0) <= 3 && Math.abs(q - y1) <= 3 && Math.abs(p2 - y0) <= 4 && Math.abs(q2 - y1) <= 4 && p2 > WATER && q2 > WATER;
            }
            if (!ok) {
                continue;
            }
            Site t = new Site(ax ? cx + s : cx, ax ? cz : cz + s, ax, e - s + 1, y0, y1);
            if (best == null || t.length + 2 * Math.abs(y0 - y1) < best.length + 2 * Math.abs(best.y0 - best.y1)) {
                best = t;
            }
        }
        return best;
    }

    /**
     * v2.36.1 (Alexandre, 23/12: "uniquement quand c'est vraiment utile") - a bridge is worth building when its two banks are two
     * true lands, and nobody walks from one to the other without a swim within 160 blocks around.
     */
    public static boolean utile(Ground curve, Site s) {
        BlockPos m = s.middle();
        int e = s.length - 1 + 5;
        int ax = s.alongX ? s.x - 5 : s.x, az = s.alongX ? s.z : s.z - 5, bx = s.alongX ? s.x + e : s.x, bz = s.alongX ? s.z : s.z + e;
        int n = 2 * CELLS + 1;
        byte[] land = new byte[n * n];
        int near = rive(curve, land, m, ax, az, bx, bz);
        return near >= LANDS && rive(curve, new byte[n * n], m, bx, bz, ax, az) >= LANDS;
    }

    private static final int STEP = 4, CELLS = 40, LANDS = 260;

    /** How many cells of land one walks to from here; -1 when the other bank is one of them. */
    private static int rive(Ground g, byte[] seen, BlockPos m, int fx, int fz, int tx, int tz) {
        int n = 2 * CELLS + 1, a = cell(fx - m.getX()) + cell(fz - m.getZ()) * n, b = cell(tx - m.getX()) + cell(tz - m.getZ()) * n, count = 0;
        java.util.ArrayDeque<Integer> todo = new java.util.ArrayDeque<>();
        todo.add(a);
        seen[a] = 1;
        while (!todo.isEmpty()) {
            int c = todo.poll(), x = c % n, z = c / n;
            if (c == b) {
                return -1;
            }
            count++;
            for (int k = 0; k < 4; k++) {
                int i = x + (k == 0 ? 1 : k == 1 ? -1 : 0), j = z + (k == 2 ? 1 : k == 3 ? -1 : 0), o = i + j * n;
                if (i < 0 || j < 0 || i >= n || j >= n || seen[o] != 0) {
                    continue;
                }
                seen[o] = 1;
                if (o == b || g.at(m.getX() + (i - CELLS) * STEP, m.getZ() + (j - CELLS) * STEP) > WATER) {
                    todo.add(o);
                }
            }
        }
        return count;
    }

    private static int cell(int d) {
        return Mth.clamp(Math.round(d / (float) STEP) + CELLS, 0, 2 * CELLS);
    }

    /** True water all along under it: a cave's mouth or a dry hollow is no river. */
    public static boolean eau(LevelAccessor l, Ground g, Site s) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int wet = 0, low = 0;
        for (int i = 0; i < s.length; i++) {
            for (int d = -2; d <= 2; d += 2) {
                if (ground(g, s, i, d) > WATER) {
                    continue;
                }
                low++;
                p.set(s.alongX ? s.x + i : s.x + d, WATER, s.alongX ? s.z + d : s.z + i);
                if (l.getFluidState(p).is(net.minecraft.tags.FluidTags.WATER) && l.getFluidState(p.move(0, -1, 0)).is(net.minecraft.tags.FluidTags.WATER)) {
                    wet++;
                }
            }
        }
        return low >= 12 && wet >= low * 0.9;
    }

    private static int at(Ground g, int cx, int cz, boolean ax, int k, int side) {
        return g.at(ax ? cx + k : cx + side, ax ? cz + side : cz + k);
    }

    /** The crossings around a place, the nearest first (thread-safe with the generator's own heights). */
    public static List<Site> seek(Ground raw, int x0, int z0, int from, int to, int max) {
        Map<Long, Integer> seen = new HashMap<>();
        Ground g = (x, z) -> seen.computeIfAbsent(((long) x << 32) ^ (z & 0xFFFFFFFFL), k -> raw.at(x, z));
        List<Site> out = new ArrayList<>();
        for (int r = from; r <= to && out.size() < max; r += 12) {
            int n = Math.max(8, (int) (2 * Math.PI * r / 12));
            for (int i = 0; i < n && out.size() < max; i++) {
                double a = i * 2 * Math.PI / n;
                int x = x0 + (int) Math.round(Math.cos(a) * r), z = z0 + (int) Math.round(Math.sin(a) * r);
                Site s = g.at(x, z) <= WATER ? cross(g, x, z) : null;
                if (s != null && out.stream().noneMatch(o -> o.middle().distSqr(s.middle()) < 40 * 40)) {
                    out.add(s);
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ its shape

    /** Height of the way over the ground's zero at step i, by halves: never more than half a block a step. */
    static double height(Site s, int i) {
        double t = i / (double) (s.length - 1), slope = Math.abs(s.y1 - s.y0) / (double) (s.length - 1);
        double rise = Mth.clamp((0.5 - slope) * (s.length - 1) / 4.0, 0, 3.0);
        // (as high as a boat needs over the water)
        double h = Mth.lerp(t, s.y0, s.y1) + rise * 4 * t * (1 - t);
        return Math.round(h * 2) / 2.0;
    }

    private static BlockState val(String id) {
        Block b = ForgeRegistries.BLOCKS.getValue(BehemothMoon.id("val_" + id));
        return b == null ? Blocks.STONE.defaultBlockState() : b.defaultBlockState();
    }

    private static BlockState facing(BlockState s, Direction d) {
        return s.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? s.setValue(BlockStateProperties.HORIZONTAL_FACING, d) : s;
    }

    /** What a bridge may take the place of: water, air, plants, trees, the ground itself. */
    private static boolean wild(BlockState s) {
        return s.isAir() || !s.getFluidState().isEmpty() || s.canBeReplaced() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.is(BlockTags.FLOWERS) || s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }

    /** Nobody has built there (a live world). */
    public static boolean free(LevelAccessor l, Site s) {
        for (int i = 0; i < s.length; i++) {
            int h = (int) Math.floor(height(s, i));
            for (int d = -3; d <= 3; d++) {
                BlockPos c = new BlockPos(s.alongX ? s.x + i : s.x + d, h, s.alongX ? s.z + d : s.z + i);
                for (int y = 1; y <= 5; y++) {
                    BlockState b = l.getBlockState(c.above(y));
                    if (!wild(b) || l.getBlockEntity(c.above(y)) != null) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** Builds it. Side 0 is the middle of the way. */
    public static void build(LevelAccessor l, Site s, Ground g) {
        BlockState brick = val("brique"), deck = val("pave"), slab = val("pierre_dalle"), band = val("liseret_jade"), ring = val("appareil"), post = val("socle"), lamp = val("lampe_sel"), rose = val("rosace");
        Direction ax = s.alongX ? Direction.EAST : Direction.SOUTH;
        BlockState line = facing(val("lisere"), ax), rail = facing(val("balustre"), s.alongX ? Direction.SOUTH : Direction.EAST);
        int n = s.length, hw = n >= 20 ? 3 : 2;
        // the water between its banks
        int a = 0, b = n - 1;
        while (a < n && ground(g, s, a, 0) > WATER) {
            a++;
        }
        while (b > a && ground(g, s, b, 0) > WATER) {
            b--;
        }
        int w = b - a + 1, bays = w < 13 ? 1 : Math.max(2, Math.round((w + 2) / 10.0F));
        double span = (w - (bays - 1) * 2) / (double) bays;
        for (int i = 0; i < n; i++) {
            double h = height(s, i);
            int top = (int) Math.floor(h), full = (int) Math.ceil(h);
            // the arch over this step: its lowest stone
            double under = -1000;
            boolean pier = true;
            for (int k = 0; k < bays; k++) {
                double c = a + span / 2 - 0.5 + k * (span + 2), r = span / 2 + 0.01;
                if (Math.abs(i - c) <= r) {
                    double crown = height(s, (int) Math.round(c)) - 1.5, q = (i - c) / r;
                    under = WATER + Math.max(0.4, crown - WATER) * Math.sqrt(Math.max(0, 1 - q * q));
                    pier = false;
                }
            }
            for (int d = -hw; d <= hw; d++) {
                int bed = ground(g, s, i, d);
                boolean edge = Math.abs(d) == hw;
                BlockPos c = new BlockPos(s.alongX ? s.x + i : s.x + d, 0, s.alongX ? s.z + d : s.z + i);
                int low = pier ? Math.min(bed - (bed <= WATER ? 1 : 0), top - 1) : Math.max((int) Math.ceil(under), Math.min(bed, top - 1));
                if (pier && bed > top) {
                    low = top - 1;
                }
                for (int y = low; y < top; y++) {
                    boolean arch = !pier && edge && y == low;
                    l.setBlock(c.atY(y), arch ? ring : edge && y == full - 1 ? band : brick, 2);
                }
                // the way
                if (edge) {
                    l.setBlock(c.atY(full - 1), band, 2);
                    boolean end = post(i, n);
                    l.setBlock(c.atY(full), end ? post : rail, 2);
                    if (end) {
                        l.setBlock(c.atY(full + 1), lamp, 2);
                    }
                } else {
                    l.setBlock(c.atY(top - 1), d == 0 ? i == n / 2 ? rose : line : deck, 2);
                    if (h > top) {
                        l.setBlock(c.atY(top), slab, 2);
                    }
                }
                // free above
                for (int y = (edge ? full + (post(i, n) ? 2 : 1) : h > top ? top + 1 : top); y <= top + 5; y++) {
                    if (!l.getBlockState(c.atY(y)).isAir()) {
                        l.setBlock(c.atY(y), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
        // the first steps on each bank
        for (int k = 1; k <= 3; k++) {
            for (int e = 0; e < 2; e++) {
                int i = e == 0 ? -k : n - 1 + k;
                for (int d = -hw + 1; d < hw; d++) {
                    if (k == 3 && (d + e & 1) == 0) {
                        continue;
                    }
                    int y = ground(g, s, i, d), y0 = e == 0 ? s.y0 : s.y1;
                    BlockPos c = new BlockPos(s.alongX ? s.x + i : s.x + d, y - 1, s.alongX ? s.z + d : s.z + i);
                    if (y > WATER && Math.abs(y - y0) <= 1 && l.getBlockState(c).isSolidRender(l, c)) {
                        l.setBlock(c, deck, 2);
                        if (!l.getBlockState(c.above()).isAir() && wild(l.getBlockState(c.above()))) {
                            l.setBlock(c.above(), Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }
    }

    /** Where the rail has a post and its lamp. */
    private static boolean post(int i, int n) {
        return i == 0 || i == n - 1 || i == n / 2 && n >= 16 || n >= 30 && (i == n / 4 || i == n - 1 - n / 4);
    }

    private static int ground(Ground g, Site s, int i, int d) {
        return g.at(s.alongX ? s.x + i : s.x + d, s.alongX ? s.z + d : s.z + i);
    }

    /** The ground of a live world, under its plants and trees. */
    public static Ground live(LevelAccessor l) {
        return (x, z) -> {
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, z);
            while (p.getY() > l.getMinBuildHeight() && wild(l.getBlockState(p))) {
                p.move(Direction.DOWN);
            }
            return p.getY() + 1;
        };
    }

    // ------------------------------------------------------------------ known bridges

    private static final ConcurrentLinkedQueue<Site> NEW = new ConcurrentLinkedQueue<>();
    /** Their middles, for the threads that make the land: two bridges of the world are never side by side. */
    private static final Map<ServerLevel, java.util.Set<BlockPos>> MIDDLES = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final int APART = 384;

    private static java.util.Set<BlockPos> middles(ServerLevel l) {
        return MIDDLES.computeIfAbsent(l, k -> java.util.concurrent.ConcurrentHashMap.newKeySet());
    }

    private static boolean alone(ServerLevel l, BlockPos m) {
        for (BlockPos o : middles(l)) {
            if (o.distSqr(m) < APART * APART) {
                return false;
            }
        }
        return true;
    }

    /** Takes the place, unless a bridge stands close by. */
    private static boolean claim(ServerLevel l, BlockPos m) {
        java.util.Set<BlockPos> all = middles(l);
        synchronized (all) {
            for (BlockPos o : all) {
                if (o.distSqr(m) < APART * APART) {
                    return false;
                }
            }
            return all.add(m);
        }
    }

    /** The bridges of Behemoon, by the hand of the world or of the quest. */
    public static final class Ponts extends SavedData {
        public final List<Site> all = new ArrayList<>();

        public static Ponts of(ServerLevel l) {
            Ponts p = l.getDataStorage().computeIfAbsent(Ponts::load, Ponts::new, "behemothmoon_ponts");
            for (Site s; (s = NEW.poll()) != null; ) {
                p.add(s);
            }
            java.util.Set<BlockPos> known = middles(l);
            if (known.size() < p.all.size()) {
                p.all.forEach(s -> known.add(s.middle()));
            }
            return p;
        }

        public void add(Site s) {
            if (!all.contains(s)) {
                all.add(s);
                setDirty();
            }
        }

        static Ponts load(CompoundTag t) {
            Ponts p = new Ponts();
            ListTag l = t.getList("Ponts", 10);
            for (int i = 0; i < l.size(); i++) {
                Site s = Site.load(l.getCompound(i));
                if (s != null) {
                    p.all.add(s);
                }
            }
            return p;
        }

        @Override
        public CompoundTag save(CompoundTag t) {
            ListTag l = new ListTag();
            all.forEach(s -> l.add(s.save()));
            t.put("Ponts", l);
            return t;
        }
    }

    /** Here and there on the rivers of new lands. */
    public static final class Trait extends Feature<NoneFeatureConfiguration> {
        public Trait() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c) {
            WorldGenLevel l = c.level();
            int cx = (c.origin().getX() & ~15) + 8, cz = (c.origin().getZ() & ~15) + 8;
            Map<Long, Integer> seen = new HashMap<>();
            Ground g = (x, z) -> Math.abs(x - cx) > 23 || Math.abs(z - cz) > 23 ? 200
                    : seen.computeIfAbsent(((long) x << 32) ^ (z & 0xFFFFFFFFL), k -> l.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z));
            Site best = null;
            for (int dx = -4; dx <= 4; dx += 4) {
                for (int dz = -4; dz <= 4; dz += 4) {
                    Site s = cross(g, cx + dx, cz + dz);
                    if (s != null && s.length <= 40 && inside(s, cx, cz) && (best == null || s.length < best.length)) {
                        best = s;
                    }
                }
            }
            if (best == null || !eau(l, g, best) || !alone(l.getLevel(), best.middle()) || !utile(curve(l.getLevel()), best) || !claim(l.getLevel(), best.middle())) {
                return false;
            }
            build(l, best, g);
            NEW.add(best);
            return true;
        }

        private static boolean inside(Site s, int cx, int cz) {
            int e = s.length - 1 + 3;
            int x0 = s.alongX ? s.x - 3 : s.x - 3, x1 = s.alongX ? s.x + e : s.x + 3, z0 = s.alongX ? s.z - 3 : s.z - 3, z1 = s.alongX ? s.z + 3 : s.z + e;
            return x0 >= cx - 23 && z0 >= cz - 23 && x1 <= cx + 22 && z1 <= cz + 22;
        }
    }
}
