package dev.behemothmoon.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;

/**
 * The heart of a land of Behemoon (v2.11.0): a place where the same land stretches far all around, read from the
 * biome source alone (no chunk is generated). The closest Selenian vale to the centre of the moon touches the Seas of
 * Regolith; the arrival altar stands in the middle of the Vale instead, where its sky and its prairies fill the view.
 */
public final class BiomeHeart {

    private static final int[] RADII = {32, 64, 96, 128, 160, 192};

    private BiomeHeart() {
    }

    /** How far the land reaches all around that point (blocks, 0 if the point itself is not that land). */
    public static int reach(ServerLevel level, ResourceKey<Biome> land, int x, int z) {
        if (!is(level, land, x, z)) {
            return 0;
        }
        int reach = 16;
        for (int r : RADII) {
            for (int i = 0; i < 12; i++) {
                double a = Math.PI * 2.0 * i / 12.0;
                if (!is(level, land, x + (int) Math.round(Math.cos(a) * r), z + (int) Math.round(Math.sin(a) * r))) {
                    return reach;
                }
            }
            reach = r;
        }
        return reach;
    }

    /**
     * Near that point, the closest place where the land reaches at least {@code want} blocks all around (or the one
     * where it reaches farthest, searched up to 1,600 blocks away).
     */
    public static BlockPos find(ServerLevel level, ResourceKey<Biome> land, BlockPos near, int want) {
        BlockPos best = near;
        int bestReach = reach(level, land, near.getX(), near.getZ());
        for (int r = 32; r <= 1600 && bestReach < want; r += 32) {
            int steps = Math.max(8, r / 16);
            for (int i = 0; i < steps && bestReach < want; i++) {
                double a = Math.PI * 2.0 * i / steps;
                int x = near.getX() + (int) Math.round(Math.cos(a) * r);
                int z = near.getZ() + (int) Math.round(Math.sin(a) * r);
                int reach = reach(level, land, x, z);
                if (reach > bestReach) {
                    bestReach = reach;
                    best = new BlockPos(x, near.getY(), z);
                }
            }
        }
        return best;
    }

    private static boolean is(ServerLevel level, ResourceKey<Biome> land, int x, int z) {
        return level.getUncachedNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(80), QuartPos.fromBlock(z)).is(land);
    }
}
