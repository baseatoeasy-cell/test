package dev.thievestides.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A heap of coins in eight layers (placed again on itself to grow, like snow). Walkable: one layer is 2 pixels. */
public class PileBlock extends Block {
    public static final IntegerProperty LAYERS = IntegerProperty.create("layers", 1, 8);
    private static final VoxelShape[] SHAPES = new VoxelShape[9];

    static {
        for (int i = 0; i <= 8; i++) SHAPES[i] = Block.box(0, 0, 0, 16, i * 2, 16);
    }

    public PileBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LAYERS, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(LAYERS);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES[s.getValue(LAYERS)];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES[s.getValue(LAYERS) - 1];
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState s) {
        return true;
    }

    @Override
    public boolean isPathfindable(BlockState s, BlockGetter level, BlockPos pos, PathComputationType type) {
        return type == PathComputationType.LAND && s.getValue(LAYERS) < 5;
    }

    @Override
    public boolean canSurvive(BlockState s, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(this) ? below.getValue(LAYERS) == 8 : Block.isFaceFull(below.getCollisionShape(level, pos.below()), Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState s, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return !s.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(s, dir, other, level, pos, otherPos);
    }

    @Override
    public boolean canBeReplaced(BlockState s, BlockPlaceContext ctx) {
        return ctx.getItemInHand().is(asItem()) && s.getValue(LAYERS) < 8 && (!ctx.replacingClickedOnBlock() || ctx.getClickedFace() == Direction.UP);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState here = ctx.getLevel().getBlockState(ctx.getClickedPos());
        if (here.is(this)) return here.setValue(LAYERS, Math.min(8, here.getValue(LAYERS) + 1));
        return defaultBlockState();
    }
}
