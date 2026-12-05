package dev.behemothmoon.worldgen;

import dev.behemothmoon.world.Behemoon;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * v2.18.1 (Alexandre: the Jade Dragon lives in a den among the roots of some great jades) - one territory, one dragon:
 * in the chunk holding its cell's spot (GiantJadeTreeFeature.denSlot), a great jade grows with its den and its dragon,
 * if the spot is on the Vale's dry ground (else a few tries nearby in the same chunk; else no dragon in that cell).
 */
public class JadeDenFeature extends Feature<NoneFeatureConfiguration> {

    public JadeDenFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos o = context.origin();
        int chunkX = o.getX() >> 4, chunkZ = o.getZ() >> 4;
        BlockPos slot = GiantJadeTreeFeature.denSlot(level.getSeed(), Math.floorDiv(o.getX(), 192), Math.floorDiv(o.getZ(), 192));
        if (slot.getX() >> 4 != chunkX || slot.getZ() >> 4 != chunkZ) {
            return false;
        }
        for (int i = 0; i < 8; i++) {
            int x = i == 0 ? slot.getX() : (chunkX << 4) + context.random().nextInt(16);
            int z = i == 0 ? slot.getZ() : (chunkZ << 4) + context.random().nextInt(16);
            int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
            BlockPos at = new BlockPos(x, y, z);
            if (!level.getBiome(at).is(Behemoon.SELENIAN_VALE) || !level.getFluidState(at).isEmpty()
                    || !level.getBlockState(at.below()).is(BlockTags.DIRT)) {
                continue;
            }
            if (GiantJadeTreeFeature.grow(level, at, context.random(), true)) {
                return true;
            }
        }
        return false;
    }
}
