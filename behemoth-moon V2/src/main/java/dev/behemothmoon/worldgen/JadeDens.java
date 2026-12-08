package dev.behemothmoon.worldgen;

import dev.behemothmoon.world.Behemoon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * v2.21.0 - where the Jade Dragons' dens are, known before the chunks exist (Alexandre: a command to find one): one
 * territory of 320 blocks, one spot drawn from the seed (GiantJadeTreeFeature.denSlot); there, in the middle of its
 * chunk, the den is made if the terrain the generator will build is the Vale's, dry, and nearly level around (the same
 * test the generation uses, read from the noise: so the answer and the world agree).
 */
public final class JadeDens {

    private JadeDens() {
    }

    /** The den's tree foot in this territory (its y the ground), or null if the territory has none. */
    public static BlockPos site(long seed, int cellX, int cellZ, ChunkGenerator gen, RandomState rs, LevelHeightAccessor h) {
        BlockPos slot = GiantJadeTreeFeature.denSlot(seed, cellX, cellZ);
        int x = ((slot.getX() >> 4) << 4) + 7;
        int z = ((slot.getZ() >> 4) << 4) + 7;
        int floor = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, h, rs);
        int surface = gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, h, rs);
        if (surface != floor) {
            return null; // under water
        }
        if (!gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(floor), QuartPos.fromBlock(z), rs.sampler())
                .is(Behemoon.SELENIAN_VALE)) {
            return null;
        }
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI * 2.0 / 12;
            for (int k : new int[]{3, 6, 10}) {
                int px = x + (int) Math.round(Math.cos(a) * k), pz = z + (int) Math.round(Math.sin(a) * k);
                int y = gen.getBaseHeight(px, pz, Heightmap.Types.OCEAN_FLOOR_WG, h, rs);
                if (Math.abs(y - floor) > 4 || gen.getBaseHeight(px, pz, Heightmap.Types.WORLD_SURFACE_WG, h, rs) != y && k <= 6) {
                    return null; // a slope, a cliff or water by the foot
                }
            }
        }
        return new BlockPos(x, floor, z);
    }

    /** The nearest dens around a point, nearest first (at most max), searching radius territories around. */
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
