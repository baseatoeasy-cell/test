package dev.behemothmoon.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * No lava under the Selenian vale (v2.13.0, asked by Alexandre): the deep lava the game puts in every cave below
 * Y = -54 becomes still water in the chunk this runs for (once per chunk, in the Vale).
 */
public class LavaToWaterFeature extends Feature<NoneFeatureConfiguration> {

    public LavaToWaterFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos o = context.origin();
        int x0 = o.getX() & ~15, z0 = o.getZ() & ~15;
        int top = Math.min(level.getMaxBuildHeight() - 1, 16);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        boolean any = false;
        for (int x = x0; x < x0 + 16; x++) {
            for (int z = z0; z < z0 + 16; z++) {
                for (int y = level.getMinBuildHeight(); y < top; y++) {
                    p.set(x, y, z);
                    if (level.getFluidState(p).is(FluidTags.LAVA)) {
                        level.setBlock(p, Blocks.WATER.defaultBlockState(), 2);
                        any = true;
                    }
                }
            }
        }
        return any;
    }
}
