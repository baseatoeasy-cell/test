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
        int t = GiantJadeTreeFeature.TERRITORY;
        int x0 = cellX * t, z0 = cellZ * t;
        // v2.27.0 - cheap first: the biome on a grid of 32 blocks (heights only where the wastes are; a column of the
        // noise costs about a millisecond)
        java.util.List<int[]> wastes = new java.util.ArrayList<>();
        for (int x = x0 + 32; x < x0 + t - 24; x += 32) {
            for (int z = z0 + 32; z < z0 + t - 24; z += 32) {
                if (wastes(gen, rs, x, 96, z)) {
                    wastes.add(new int[]{x, z});
                }
            }
        }
        if (wastes.size() < 12) {
            return null; // too little of the wastes in this territory (12 of 81 points)
        }
        int[][] best = new int[3][];
        for (int[] q : wastes) {
            int y = gen.getBaseHeight(q[0], q[1], Heightmap.Types.OCEAN_FLOOR_WG, h, rs);
            int[] c = {q[0], y, q[1]};
            for (int k = 0; k < 3; k++) {
                if (best[k] == null || y > best[k][1]) {
                    System.arraycopy(best, k, best, k + 1, 2 - k);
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
            if (gen.getBaseHeight(bx, bz, Heightmap.Types.WORLD_SURFACE_WG, h, rs) == by && wastes(gen, rs, bx, by, bz)) {
                return new BlockPos(bx, by, bz);
            }
        }
        return null;
    }

    /** The nearest nests around a point, nearest first (at most max), searching radius territories around. */
    public static java.util.List<BlockPos> near(long seed, int bx, int bz, int radius, int max, ChunkGenerator gen, RandomState rs, LevelHeightAccessor h) {
        int t = GiantJadeTreeFeature.TERRITORY;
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
