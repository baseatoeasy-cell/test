package dev.thievestides.block;

import dev.thievestides.ThievesTides;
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
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A grand piano, 2 by 2 blocks: part 0 at the keyboard on the left (it carries the whole model and the music), part 1
 * at the keyboard on the right, parts 2 and 3 under the body and the tail. FACING points from the keyboard to the tail.
 * Right-click: plays (or stops) a sea shanty; the cabaret's pianist plays it by himself.
 */
public class PianoBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);
    private static final VoxelShape BODY = Shapes.or(Block.box(0, 10, 0, 16, 16, 16), Block.box(2, 0, 2, 5, 10, 5), Block.box(11, 0, 11, 14, 10, 14));

    public PianoBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0));
    }

    /** Where part `part` is, from the anchor (part 0). */
    public static BlockPos offset(BlockPos anchor, Direction facing, int part) {
        Direction right = facing.getClockWise();
        return anchor.relative(right, part & 1).relative(facing, part >> 1);
    }

    public static BlockPos anchor(BlockPos pos, BlockState s) {
        int part = s.getValue(PART);
        Direction facing = s.getValue(FACING);
        return pos.relative(facing.getClockWise(), -(part & 1)).relative(facing, -(part >> 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, PART);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection();
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        for (int k = 1; k < 4; k++) {
            if (!level.getBlockState(offset(pos, facing, k)).canBeReplaced(ctx)) return null;
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        if (level.isClientSide) return;
        for (int k = 1; k < 4; k++) level.setBlock(offset(pos, state.getValue(FACING), k), state.setValue(PART, k), 3);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moving) {
        if (!now.is(this)) {
            BlockPos a = anchor(pos, state);
            for (int k = 0; k < 4; k++) {
                BlockPos q = offset(a, state.getValue(FACING), k);
                if (!q.equals(pos) && level.getBlockState(q).is(this)) level.setBlock(q, Blocks.AIR.defaultBlockState(), 35);
            }
        }
        super.onRemove(state, level, pos, now, moving);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            BlockPos at = anchor(pos, state);
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> dev.thievestides.client.PianoScreen.open(at));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return BODY;
    }

    @Override
    public RenderShape getRenderShape(BlockState s) {
        return RenderShape.MODEL;
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState rotate(BlockState s, Rotation rot) {
        return s.setValue(FACING, rot.rotate(s.getValue(FACING)));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new PianoBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || state.getValue(PART) != 0 ? null : createTickerHelper(type, ThievesTides.PIANO_BE.get(), PianoBlockEntity::serverTick);
    }
}
