package dev.thievestides.block;

import dev.thievestides.ThievesTides;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Cannon. A player loads it by hand (gunpowder, then a cannonball), aims by looking where the shot should go and
 * lights the fuse with a right-click (or a redstone signal). On pirate islands, forts and ships it is served by
 * the crew standing next to it.
 */
public class PirateCannonBlock extends HorizontalDirectionalBlock implements EntityBlock {
    /** true: the barrel is part of the static block model (at rest); false: it is drawn aimed by the block entity renderer. */
    public static final BooleanProperty BARREL = BooleanProperty.create("barrel");
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 12, 15);

    public PirateCannonBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BARREL, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BARREL);
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer != null && level.getBlockEntity(pos) instanceof PirateCannonBlockEntity cannon) {
            cannon.setCrew(PirateCannonBlockEntity.Crew.PLAYER);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof PirateCannonBlockEntity cannon) {
            if (level.isClientSide) return InteractionResult.SUCCESS;
            return cannon.use(player, hand);
        }
        return InteractionResult.PASS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide && level.hasNeighborSignal(pos) && level.getBlockEntity(pos) instanceof PirateCannonBlockEntity cannon) {
            cannon.lightFuse(null);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int param) {
        if (level.getBlockEntity(pos) instanceof PirateCannonBlockEntity cannon) return cannon.triggerEvent(id, param);
        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PirateCannonBlockEntity cannon && cannon.isPlayerOperated()) {
            if (cannon.hasPowder()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(Items.GUNPOWDER));
            if (cannon.hasBall()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(ThievesTides.CANNONBALL_ITEM.get()));
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PirateCannonBlockEntity(pos, state);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != ThievesTides.CANNON_BE.get()) return null;
        return level.isClientSide
                ? (BlockEntityTicker<T>) (BlockEntityTicker<PirateCannonBlockEntity>) PirateCannonBlockEntity::clientTick
                : (BlockEntityTicker<T>) (BlockEntityTicker<PirateCannonBlockEntity>) PirateCannonBlockEntity::serverTick;
    }
}
