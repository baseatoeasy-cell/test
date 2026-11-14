package dev.behemothmoon.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Predicate;

/**
 * A small plant of Behemoon (v2.9.0): Selenian grass and fern, the Crescent's violet tuft, the Legion's ember shrub.
 * Each grows only on the ground of its own land.
 */
public class MoonPlantBlock extends BushBlock {

    private static final VoxelShape SHAPE = net.minecraft.world.level.block.Block.box(2.0, 0.0, 2.0, 14.0, 13.0, 14.0);
    private final Predicate<BlockState> ground;

    public MoonPlantBlock(Predicate<BlockState> ground, Properties properties) {
        super(properties);
        this.ground = ground;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return ground.test(state);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE.move(state.getOffset(level, pos).x, 0.0, state.getOffset(level, pos).z);
    }
}
