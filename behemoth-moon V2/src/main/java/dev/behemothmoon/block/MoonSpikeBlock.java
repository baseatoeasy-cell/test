package dev.behemothmoon.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The crystal stalagmites and stalactites of Behemoon's caves (v2.13.0): jade under the Vale, violet under the
 * Crescent, red under the Legion. Built like pointed dripstone - each block knows which way it points and how thick it
 * is (base, middle, frustum, tip) from its neighbours - but they do not fall nor drip, they glow softly.
 */
public class MoonSpikeBlock extends Block implements SimpleWaterloggedBlock {

    public static final DirectionProperty DIRECTION = BlockStateProperties.VERTICAL_DIRECTION;
    public static final EnumProperty<DripstoneThickness> THICKNESS = BlockStateProperties.DRIPSTONE_THICKNESS;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private static final VoxelShape TIP_UP = Block.box(5, 0, 5, 11, 11, 11);
    private static final VoxelShape TIP_DOWN = Block.box(5, 5, 5, 11, 16, 11);
    private static final VoxelShape FRUSTUM = Block.box(4, 0, 4, 12, 16, 12);
    private static final VoxelShape MIDDLE = Block.box(3, 0, 3, 13, 16, 13);
    private static final VoxelShape BASE = Block.box(2, 0, 2, 14, 16, 14);

    public MoonSpikeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DIRECTION, Direction.UP).setValue(THICKNESS, DripstoneThickness.TIP)
                .setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DIRECTION, THICKNESS, WATERLOGGED);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(THICKNESS)) {
            case TIP_MERGE, TIP -> state.getValue(DIRECTION) == Direction.UP ? TIP_UP : TIP_DOWN;
            case FRUSTUM -> FRUSTUM;
            case MIDDLE -> MIDDLE;
            case BASE -> BASE;
        };
    }

    private boolean same(BlockState state, Direction direction) {
        return state.is(this) && state.getValue(DIRECTION) == direction;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction dir = state.getValue(DIRECTION);
        BlockPos behind = pos.relative(dir.getOpposite());
        BlockState back = level.getBlockState(behind);
        return same(back, dir) || back.isFaceSturdy(level, behind, dir);
    }

    /** The thickness from the neighbours, as pointed dripstone works it out. */
    public DripstoneThickness thickness(LevelReader level, BlockPos pos, Direction dir) {
        BlockState ahead = level.getBlockState(pos.relative(dir));
        if (!same(ahead, dir)) {
            return DripstoneThickness.TIP;
        }
        DripstoneThickness next = ahead.getValue(THICKNESS);
        if (next == DripstoneThickness.TIP || next == DripstoneThickness.TIP_MERGE) {
            return DripstoneThickness.FRUSTUM;
        }
        return same(level.getBlockState(pos.relative(dir.getOpposite())), dir) ? DripstoneThickness.MIDDLE : DripstoneThickness.BASE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        LevelReader level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction dir = context.getNearestLookingVerticalDirection().getOpposite();
        BlockState state = defaultBlockState().setValue(DIRECTION, dir)
                .setValue(WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER);
        if (!canSurvive(state, level, pos)) {
            state = state.setValue(DIRECTION, dir.getOpposite());
            if (!canSurvive(state, level, pos)) {
                return null;
            }
        }
        return state.setValue(THICKNESS, thickness(level, pos, state.getValue(DIRECTION)));
    }

    @Override
    public BlockState updateShape(BlockState state, Direction facing, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        if (facing.getAxis() != Direction.Axis.Y) {
            return state;
        }
        if (!canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state.setValue(THICKNESS, thickness(level, pos, state.getValue(DIRECTION)));
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }
}
