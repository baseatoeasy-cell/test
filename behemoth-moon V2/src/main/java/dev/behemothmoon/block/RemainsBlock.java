package dev.behemothmoon.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * v2.27.0 - remains on the scarlet wastes (Alexandre 13/12: bodies on the ground, the vultures circle above them and
 * peck at them): a human skeleton, the carcass of a great beast, scattered bones. Decor one walks through; bones when
 * broken. The Charognards find them (point of interest "restes").
 */
public class RemainsBlock extends HorizontalDirectionalBlock {
    private final VoxelShape shape;

    public RemainsBlock(Properties p, double height) {
        super(p);
        shape = Block.box(0, 0, 0, 16, height, 16);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return shape;
    }
}
