package dev.behemothmoon.worldgen;

import dev.behemothmoon.registry.ScarletFarm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * v2.27.0 - a place of death on the scarlet wastes (Alexandre 13/12: a human skeleton on the ground, a dead beast,
 * several blocks; the Charognards circle over them and peck at them): one body (a skeleton or a great carcass), a
 * second now and then, bones scattered around, all on dry firm ground.
 */
public class RemainsSiteFeature extends Feature<NoneFeatureConfiguration> {

    public RemainsSiteFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    private static boolean put(WorldGenLevel level, BlockPos at, BlockState s, RandomSource random) {
        BlockPos p = at.atY(level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, at.getX(), at.getZ()));
        BlockPos under = p.below();
        if (!level.getBlockState(p).isAir() || !level.getFluidState(under).isEmpty()
                || !level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)) {
            return false;
        }
        level.setBlock(p, s.setValue(HorizontalDirectionalBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random)), 2);
        return true;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos o = context.origin();
        BlockState skeleton = ScarletFarm.SQUELETTE.get().defaultBlockState();
        BlockState carcass = ScarletFarm.CARCASSE.get().defaultBlockState();
        BlockState bones = ScarletFarm.OSSEMENTS.get().defaultBlockState();
        if (!put(level, o, random.nextInt(3) == 0 ? carcass : skeleton, random)) {
            return false;
        }
        if (random.nextInt(3) == 0) {
            put(level, o.offset(random.nextInt(7) - 3, 0, random.nextInt(7) - 3), random.nextBoolean() ? skeleton : carcass, random);
        }
        int n = 2 + random.nextInt(3);
        for (int i = 0; i < n; i++) {
            put(level, o.offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4), bones, random);
        }
        return true;
    }
}
