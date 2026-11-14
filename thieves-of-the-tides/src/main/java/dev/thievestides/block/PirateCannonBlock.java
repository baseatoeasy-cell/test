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
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Cannon, two blocks long: the HEAD (muzzle side, holds the block entity) and the FOOT (breech side, behind it).
 * A player loads it by hand (gunpowder, then a cannonball), then right-clicks it to man it: standing behind the breech,
 * the gun follows where he looks and a left click fires. A redstone signal also fires a loaded cannon.
 * On pirate islands, forts and ships it is served by the crew standing next to it.
 */
public class PirateCannonBlock extends HorizontalDirectionalBlock implements EntityBlock {
    /** true: the gun is part of the static block model (at rest); false: it is drawn aimed by the block entity renderer. */
    public static final BooleanProperty BARREL = BooleanProperty.create("barrel");
    public static final EnumProperty<BedPart> PART = BlockStateProperties.BED_PART;
    // shapes for a cannon facing NORTH (muzzle towards -Z)
    private static final VoxelShape HEAD = Shapes.or(Block.box(0, 0, 2, 16, 8, 16), Block.box(3.5, 8, 0, 12.5, 16, 16));
    private static final VoxelShape FOOT = Shapes.or(Block.box(0, 0, 0, 16, 8, 14), Block.box(4, 8, 0, 12, 15, 13));
    private static final Map<Direction, VoxelShape> HEADS = new EnumMap<>(Direction.class), FEET = new EnumMap<>(Direction.class);

    public PirateCannonBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BARREL, true).setValue(PART, BedPart.HEAD));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BARREL, PART);
    }

    /** Rotates a shape drawn for NORTH to the given facing. */
    public static VoxelShape rotateShape(VoxelShape shape, Direction facing) {
        int turns = (facing.get2DDataValue() - Direction.NORTH.get2DDataValue() + 4) % 4;
        for (int i = 0; i < turns; i++) {
            VoxelShape[] out = {Shapes.empty()};
            shape.forAllBoxes((x0, y0, z0, x1, y1, z1) -> out[0] = Shapes.or(out[0], Shapes.box(1 - z1, y0, x0, 1 - z0, y1, x1)));
            shape = out[0];
        }
        return shape;
    }

    /** The other half of the cannon. */
    public static BlockPos other(BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        return state.getValue(PART) == BedPart.HEAD ? pos.relative(facing.getOpposite()) : pos.relative(facing);
    }

    public static BlockPos head(BlockPos pos, BlockState state) {
        return state.getValue(PART) == BedPart.HEAD ? pos : pos.relative(state.getValue(FACING));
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

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection();
        BlockPos foot = ctx.getClickedPos().relative(facing.getOpposite());
        if (!ctx.getLevel().getBlockState(foot).canBeReplaced(ctx) || !ctx.getLevel().getWorldBorder().isWithinBounds(foot)) return null;
        return defaultBlockState().setValue(FACING, facing).setValue(PART, BedPart.HEAD);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) level.setBlock(other(pos, state), state.setValue(PART, BedPart.FOOT), 3);
        if (placer != null && level.getBlockEntity(pos) instanceof PirateCannonBlockEntity cannon) {
            cannon.setCrew(PirateCannonBlockEntity.Crew.PLAYER);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        // the foot goes with the head; a head alone (older worlds) stays
        if (state.getValue(PART) == BedPart.FOOT && dir == state.getValue(FACING)
                && !(other.is(this) && other.getValue(PART) == BedPart.HEAD && other.getValue(FACING) == state.getValue(FACING))) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, dir, other, level, pos, otherPos);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && state.getValue(PART) == BedPart.FOOT) {
            BlockPos head = head(pos, state);
            BlockState hs = level.getBlockState(head);
            if (hs.is(this) && hs.getValue(PART) == BedPart.HEAD) {
                if (!player.isCreative()) dropResources(hs, level, head, level.getBlockEntity(head), player, player.getMainHandItem());
                level.setBlock(head, Blocks.AIR.defaultBlockState(), 35);
                level.levelEvent(player, 2001, head, Block.getId(hs));
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        Direction f = state.getValue(FACING);
        return state.getValue(PART) == BedPart.HEAD ? HEADS.computeIfAbsent(f, d -> rotateShape(HEAD, d)) : FEET.computeIfAbsent(f, d -> rotateShape(FOOT, d));
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(head(pos, state)) instanceof PirateCannonBlockEntity cannon) {
            if (level.isClientSide) return InteractionResult.SUCCESS;
            return cannon.use(player, hand);
        }
        return InteractionResult.PASS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide && level.hasNeighborSignal(pos) && level.getBlockEntity(head(pos, state)) instanceof PirateCannonBlockEntity cannon) {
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
        return state.getValue(PART) == BedPart.HEAD ? new PirateCannonBlockEntity(pos, state) : null;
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
