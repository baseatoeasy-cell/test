package dev.behemothmoon.farm;

import dev.behemothmoon.block.MoonPlantBlock;
import dev.behemothmoon.registry.BehemoonBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Predicate;

/** v2.21.0 - Selenian grass (the plant): bone meal makes tall Selenian grass, as the Overworld's grass. */
public class SelenianShortGrassBlock extends MoonPlantBlock implements BonemealableBlock {

    public SelenianShortGrassBlock(Predicate<BlockState> ground, Properties properties) {
        super(ground, properties);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean client) {
        return level.getBlockState(pos.above()).isAir();
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        BlockState tall = BehemoonBlocks.TALL_SELENIAN_GRASS.get().defaultBlockState();
        if (tall.canSurvive(level, pos) && level.isEmptyBlock(pos.above())) {
            DoublePlantBlock.placeAt(level, tall, pos, 2);
        }
    }
}
