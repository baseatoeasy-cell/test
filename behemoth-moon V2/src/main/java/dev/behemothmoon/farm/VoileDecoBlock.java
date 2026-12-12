package dev.behemothmoon.farm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * v2.24.0 (Alexandre: "comme une bannière") - the Voile de traversee set down as a decoration: standing on top of a block
 * (on its mast, the sail 2 blocks high, facing the one who set it) or hung on a wall (from its yard, against the wall).
 * No collision, as a banner; it drops its sail when broken or when its support goes.
 */
public class VoileDecoBlock extends HorizontalDirectionalBlock {

    private static final VoxelShape STANDING = Block.box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0);
    private static final VoxelShape[] WALL = {
            Block.box(0.0, 0.0, 13.0, 16.0, 16.0, 16.0), // facing north: the wall to the south
            Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 3.0), // facing south
            Block.box(13.0, 0.0, 0.0, 16.0, 16.0, 16.0), // facing west
            Block.box(0.0, 0.0, 0.0, 3.0, 16.0, 16.0)}; // facing east

    private final boolean wall;

    public VoileDecoBlock(Properties p, boolean wall) {
        super(p);
        this.wall = wall;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        if (!wall) {
            return STANDING;
        }
        return switch (state.getValue(FACING)) {
            case SOUTH -> WALL[1];
            case WEST -> WALL[2];
            case EAST -> WALL[3];
            default -> WALL[0];
        };
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (!wall) {
            return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
        }
        Direction facing = state.getValue(FACING);
        BlockPos back = pos.relative(facing.getOpposite());
        return level.getBlockState(back).isFaceSturdy(level, back, facing);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        if (!wall) {
            BlockState st = defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
            return st.canSurvive(ctx.getLevel(), ctx.getClickedPos()) ? st : null;
        }
        Direction face = ctx.getClickedFace();
        if (face.getAxis().isVertical()) {
            return null;
        }
        BlockState st = defaultBlockState().setValue(FACING, face);
        return st.canSurvive(ctx.getLevel(), ctx.getClickedPos()) ? st : null;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return !state.canSurvive(level, pos) ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : super.updateShape(state, dir, other, level, pos, otherPos);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
