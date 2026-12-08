package dev.behemothmoon.farm;

import dev.behemothmoon.registry.BehemoonBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LightEngine;

/**
 * v2.21.0 - the Seleniens' grass behaves like the Overworld's: it spreads to the Selenian soil around it in the light,
 * turns back to soil under a block that covers it, and bone meal (or the Valcorne antler powder) makes Selenian grass
 * and the Vale's flowers grow around. Hoe: Selenian farmland; shovel: Selenian path.
 */
public class SelenianGrassBlock extends Block implements BonemealableBlock {

    public SelenianGrassBlock(Properties properties) {
        super(properties);
    }

    private static boolean canBeGrass(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState up = level.getBlockState(above);
        if (up.getFluidState().getAmount() == 8) {
            return false;
        }
        int light = LightEngine.getLightBlockInto(level, state, pos, up, above, net.minecraft.core.Direction.UP, up.getLightBlock(level, above));
        return light < level.getMaxLightLevel();
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isAreaLoaded(pos, 3)) {
            return;
        }
        if (!canBeGrass(state, level, pos)) {
            level.setBlockAndUpdate(pos, BehemoonBlocks.SELENIAN_SOIL.get().defaultBlockState());
            return;
        }
        if (level.getMaxLocalRawBrightness(pos.above()) >= 9) {
            for (int i = 0; i < 4; i++) {
                BlockPos p = pos.offset(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1);
                if (level.getBlockState(p).is(BehemoonBlocks.SELENIAN_SOIL.get()) && canBeGrass(state, level, p)
                        && level.getFluidState(p.above()).isEmpty()) {
                    level.setBlockAndUpdate(p, defaultBlockState());
                }
            }
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean client) {
        return level.getBlockState(pos.above()).isAir();
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    /** As the Overworld's grass: around, mostly Selenian grass, now and then a flower of the Vale. */
    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        Block[] flowers = {BehemoonBlocks.MOONBLOOM.get(), BehemoonBlocks.STARPETAL.get(), BehemoonBlocks.JADE_BELL.get(),
                BehemoonBlocks.STARLACE.get(), BehemoonBlocks.DAWN_TULIP.get(), BehemoonBlocks.NIGHT_ORCHID.get()};
        BlockPos start = pos.above();
        outer:
        for (int i = 0; i < 128; i++) {
            BlockPos p = start;
            for (int j = 0; j < i / 16; j++) {
                p = p.offset(random.nextInt(3) - 1, (random.nextInt(3) - 1) * random.nextInt(3) / 2, random.nextInt(3) - 1);
                if (!level.getBlockState(p.below()).is(this) || level.getBlockState(p).isCollisionShapeFullBlock(level, p)) {
                    continue outer;
                }
            }
            if (!level.getBlockState(p).isAir()) {
                continue;
            }
            BlockState plant = random.nextInt(8) == 0 ? flowers[random.nextInt(flowers.length)].defaultBlockState()
                    : BehemoonBlocks.SELENIAN_GRASS.get().defaultBlockState();
            if (plant.canSurvive(level, p)) {
                level.setBlock(p, plant, 3);
            }
        }
    }
}
