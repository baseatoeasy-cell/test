package dev.behemothmoon.worldgen;

import com.mojang.serialization.Codec;
import dev.behemothmoon.block.MoonSpikeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;
import net.minecraft.world.level.material.Fluids;

/**
 * A cluster of crystal stalagmites and stalactites (v2.13.0): from a point in a cave, finds the floor and the ceiling
 * and raises a great spike in the middle with smaller ones around it, on both. Config: the spike block.
 */
public class CaveSpikeFeature extends Feature<BlockStateConfiguration> {

    public CaveSpikeFeature(Codec<BlockStateConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<BlockStateConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        RandomSource random = context.random();
        Block spike = context.config().state.getBlock();
        if (!(spike instanceof MoonSpikeBlock) || !level.isEmptyBlock(origin)) {
            return false;
        }
        boolean any = false;
        for (Direction dir : new Direction[]{Direction.UP, Direction.DOWN}) {
            // the floor (for spikes pointing up) or the ceiling (pointing down)
            BlockPos.MutableBlockPos p = origin.mutable();
            int steps = 0;
            while (steps < 16 && level.isEmptyBlock(p.move(dir.getOpposite()))) {
                steps++;
            }
            if (steps >= 16 || !level.getBlockState(p).isFaceSturdy(level, p, dir)) {
                continue;
            }
            BlockPos root = p.relative(dir).immutable();
            int big = 3 + random.nextInt(dir == Direction.UP ? 6 : 5);
            any |= grow(level, root, dir, big, spike);
            for (int i = 0; i < 3 + random.nextInt(4); i++) {
                BlockPos side = root.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
                // settle on the floor or ceiling near there
                for (int k = 0; k < 3 && level.isEmptyBlock(side.relative(dir.getOpposite())); k++) {
                    side = side.relative(dir.getOpposite());
                }
                BlockPos behind = side.relative(dir.getOpposite());
                if (level.isEmptyBlock(side) && level.getBlockState(behind).isFaceSturdy(level, behind, dir)) {
                    any |= grow(level, side, dir, 1 + random.nextInt(Math.max(1, big - 1)), spike);
                }
            }
        }
        return any;
    }

    private static boolean grow(WorldGenLevel level, BlockPos root, Direction dir, int length, Block spike) {
        int n = 0;
        while (n < length && level.isEmptyBlock(root.relative(dir, n)) && level.isEmptyBlock(root.relative(dir, n + 1))) {
            n++;
        }
        if (n == 0) {
            return false;
        }
        for (int i = 0; i < n; i++) {
            DripstoneThickness t = i == n - 1 ? DripstoneThickness.TIP : i == n - 2 ? DripstoneThickness.FRUSTUM
                    : i == 0 ? DripstoneThickness.BASE : DripstoneThickness.MIDDLE;
            BlockPos at = root.relative(dir, i);
            BlockState state = spike.defaultBlockState().setValue(MoonSpikeBlock.DIRECTION, dir).setValue(MoonSpikeBlock.THICKNESS, t)
                    .setValue(MoonSpikeBlock.WATERLOGGED, level.getFluidState(at).getType() == Fluids.WATER);
            level.setBlock(at, state, 2);
        }
        return true;
    }
}
