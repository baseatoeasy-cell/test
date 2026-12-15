package dev.behemothmoon.worldgen;

import dev.behemothmoon.world.Behemoon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v2.27.0 - where the Drakes de Vesh nest (Drake/Integration-Claude.md: "un nid au sommet d'une montagne ou d'un
 * volcan", one Drake for one nest; Alexandre: as rare as the Jade Dragon). The same territories of 320 blocks as the
 * dragon's; in each, the highest dry ground of the scarlet wastes the generator will build (a coarse search, then a fine
 * one around the best); a territory with too little of the wastes has no nest. Read from the noise, so the locate
 * command and the world agree.
 */
public final class DrakeNests {

    private DrakeNests() {
    }

    /** v2.31.0 - its own territories, 640 blocks (four jade territories): Alexandre found too many nests. */
    public static final int TERRITORY = 640;

    private static final Map<Long, Optional<BlockPos>> CACHE = new ConcurrentHashMap<>();

    private static boolean wastes(ChunkGenerator gen, RandomState rs, int x, int y, int z) {
        return gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), rs.sampler())
                .is(Behemoon.SCARLET_WASTES);
    }

    /** The nest's centre in this territory (its y the first block above the summit), or null. */
    public static BlockPos site(long seed, int cellX, int cellZ, ChunkGenerator gen, RandomState rs, LevelHeightAccessor h) {
        long key = seed * 31 + (((long) cellX) << 32 ^ (cellZ & 0xffffffffL)) * 0x9E3779B97F4A7C15L;
        if (CACHE.size() > 4096) {
            CACHE.clear();
        }
        return CACHE.computeIfAbsent(key, k -> Optional.ofNullable(find(seed, cellX, cellZ, gen, rs, h))).orElse(null);
    }

    private static BlockPos find(long seed, int cellX, int cellZ, ChunkGenerator gen, RandomState rs, LevelHeightAccessor h) {
        int t = TERRITORY;
        int x0 = cellX * t, z0 = cellZ * t;
        // v2.27.0 - cheap first: the biome on a grid of 32 blocks (heights only where the wastes are; a column of the
        // noise costs about a millisecond)
        java.util.List<int[]> wastes = new java.util.ArrayList<>();
        for (int x = x0 + 40; x < x0 + t - 32; x += 48) {
            for (int z = z0 + 40; z < z0 + t - 32; z += 48) {
                if (wastes(gen, rs, x, 96, z)) {
                    wastes.add(new int[]{x, z});
                }
            }
        }
        if (wastes.size() < 24) {
            return null; // too little of the wastes in this territory (24 of 144 points)
        }
        // v2.31.0 - and one territory of the wastes in three has none (seeded: the locate command agrees)
        if (Math.floorMod(new java.util.Random(seed ^ (cellX * 341873128712L + cellZ * 132897987541L)).nextInt(), 3) == 0) {
            return null;
        }
        int[][] best = new int[5][];
        for (int[] q : wastes) {
            int y = gen.getBaseHeight(q[0], q[1], Heightmap.Types.OCEAN_FLOOR_WG, h, rs);
            int[] c = {q[0], y, q[1]};
            for (int k = 0; k < 5; k++) {
                if (best[k] == null || y > best[k][1]) {
                    System.arraycopy(best, k, best, k + 1, 4 - k);
                    best[k] = c;
                    break;
                }
            }
        }
        // the summit: around the highest points, the top of that height (dry, still the wastes)
        for (int[] c : best) {
            if (c == null) {
                continue;
            }
            int bx = c[0], by = c[1], bz = c[2];
            for (int x = c[0] - 8; x <= c[0] + 8; x += 4) {
                for (int z = c[2] - 8; z <= c[2] + 8; z += 4) {
                    if (x == c[0] && z == c[2]) {
                        continue;
                    }
                    int y = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, h, rs);
                    if (y > by) {
                        by = y;
                        bx = x;
                        bz = z;
                    }
                }
            }
            if (gen.getBaseHeight(bx, bz, Heightmap.Types.WORLD_SURFACE_WG, h, rs) == by && wastes(gen, rs, bx, by, bz)
                    && seated(gen, rs, h, bx, by, bz)) {
                return new BlockPos(bx, by, bz);
            }
        }
        return null;
    }

    /**
     * v2.31.0 - a summit the ledge can sit on (Alexandre's screenshot: a nest on a column over a canyon): around it, at
     * 6 and at 11 blocks in 12 directions, the ground never falls more than 9 blocks (5 at 6 blocks), and on average no
     * more than 5 - a rounded top, not a needle nor the lip of a gorge.
     */
    private static boolean seated(ChunkGenerator gen, RandomState rs, LevelHeightAccessor h, int x, int y, int z) {
        int sum = 0;
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6.0;
            int near = gen.getBaseHeight(x + (int) Math.round(Math.cos(a) * 6), z + (int) Math.round(Math.sin(a) * 6), Heightmap.Types.OCEAN_FLOOR_WG, h, rs);
            int far = gen.getBaseHeight(x + (int) Math.round(Math.cos(a) * 11), z + (int) Math.round(Math.sin(a) * 11), Heightmap.Types.OCEAN_FLOOR_WG, h, rs);
            if (y - near > 5 || y - far > 9) {
                return false;
            }
            sum += y - far;
        }
        return sum <= 5 * 12;
    }

    /** The nearest nests around a point, nearest first (at most max), searching radius territories around. */
    public static java.util.List<BlockPos> near(long seed, int bx, int bz, int radius, int max, ChunkGenerator gen, RandomState rs, LevelHeightAccessor h) {
        int t = TERRITORY;
        int cx = Math.floorDiv(bx, t), cz = Math.floorDiv(bz, t);
        java.util.List<BlockPos> found = new java.util.ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                BlockPos p = site(seed, cx + dx, cz + dz, gen, rs, h);
                if (p != null) {
                    found.add(p);
                }
            }
        }
        found.sort(java.util.Comparator.comparingDouble(p -> (p.getX() - bx) * (double) (p.getX() - bx) + (p.getZ() - bz) * (double) (p.getZ() - bz)));
        return found.size() > max ? found.subList(0, max) : found;
    }
}
