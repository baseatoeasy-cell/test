package dev.behemothmoon.farm;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirtPathBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * v2.21.0 - the Selenian path: a shovel on Selenian grass makes it, as on the Overworld's grass; covered, it goes back
 * to Selenian soil. A hoe on it makes Selenian farmland.
 */
public class SelenianPathBlock extends DirtPathBlock {

    public SelenianPathBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return !defaultBlockState().canSurvive(context.getLevel(), context.getClickedPos())
                ? Block.pushEntitiesUp(defaultBlockState(), SelenianFarmlandBlock.soil(), context.getLevel(), context.getClickedPos())
                : super.getStateForPlacement(context);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        SelenianFarmlandBlock.toSoil(null, state, level, pos);
    }
}
