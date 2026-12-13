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
        int bestX = 0, bestZ = 0, bestY = Integer.MIN_VALUE, count = 0;
        // coarse: every 24 blocks, 24 from the edges (the nest must stay inside its territory)
        for (int x = x0 + 24; x < x0 + t - 24; x += 24) {
            for (int z = z0 + 24; z < z0 + t - 24; z += 24) {
                int y = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, h, rs);
                if (gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, h, rs) != y || !wastes(gen, rs, x, y, z)) {
                    continue;
                }
                count++;
                // a tie between summits: the seed chooses
                if (y > bestY || y == bestY && ((seed ^ x * 341873128712L ^ z * 132897987541L) & 1) == 0) {
                    bestY = y;
                    bestX = x;
                    bestZ = z;
                }
            }
        }
        if (count < 20) {
            return null; // too little of the wastes in this territory
        }
        // fine: the top of that height
        int cx = bestX, cz = bestZ;
        for (int x = cx - 12; x <= cx + 12; x += 3) {
            for (int z = cz - 12; z <= cz + 12; z += 3) {
                int y = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, h, rs);
                if (y > bestY && gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, h, rs) == y && wastes(gen, rs, x, y, z)) {
                    bestY = y;
                    bestX = x;
                    bestZ = z;
                }
            }
        }
        return new BlockPos(bestX, bestY, bestZ);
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
