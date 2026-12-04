package dev.thievestides.block;

import dev.thievestides.entity.SeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * The Admiral's seat, built to his size: three blocks high, so two blocks (a model may not reach above 2 blocks): the
 * lower one he sits on, the upper one the top of its back and its crest (tools/make_admiral_blocks.py).
 */
public class AdmiralSeatBlock extends SeatBlock {
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    private static final double[] TOP = {0, 0, 13, 16, 16, 16};
    private final java.util.Map<Direction, VoxelShape> top = new java.util.EnumMap<>(Direction.class);

    public AdmiralSeatBlock(Properties props, double[] box, double seat, double forward) {
        super(props, box, seat, forward);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HALF, DoubleBlockHalf.LOWER));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            double x0 = TOP[0], z0 = TOP[2], x1 = TOP[3], z1 = TOP[5];
            double[] r = switch (d) {
                case SOUTH -> new double[]{16 - x1, 16 - z1, 16 - x0, 16 - z0};
                case EAST -> new double[]{16 - z1, x0, 16 - z0, x1};
                case WEST -> new double[]{z0, 16 - x1, z1, 16 - x0};
                default -> new double[]{x0, z0, x1, z1};
            };
            top.put(d, Block.box(r[0], 0, r[1], r[2], 16, r[3]));
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(HALF);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        if (pos.getY() >= ctx.getLevel().getMaxBuildHeight() - 1 || !ctx.getLevel().getBlockState(pos.above()).canBeReplaced(ctx)) return null;
        BlockState s = super.getStateForPlacement(ctx);
        return s == null ? null : s.setValue(HALF, DoubleBlockHalf.LOWER);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        if (!level.isClientSide) level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), 3);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moving) {
        if (!now.is(this)) {
            BlockPos other = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
            if (level.getBlockState(other).is(this)) level.setBlock(other, Blocks.AIR.defaultBlockState(), 35);
        }
        super.onRemove(state, level, pos, now, moving);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(HALF) == DoubleBlockHalf.LOWER) return super.use(state, level, pos, player, hand, hit);
        if (player.isShiftKeyDown() || player.isPassenger()) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        return SeatEntity.sit(player, pos.below()) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return s.getValue(HALF) == DoubleBlockHalf.UPPER ? top.get(s.getValue(FACING)) : super.getShape(s, level, pos, ctx);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return s.getValue(HALF) == DoubleBlockHalf.UPPER ? top.get(s.getValue(FACING)) : super.getCollisionShape(s, level, pos, ctx);
    }
}
