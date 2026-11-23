package dev.sentinelles.turret;

import dev.sentinelles.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;

/** A turret block: a static base (block model) and a rotating head (drawn by the block entity renderer). */
public class TurretBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {

    /** Every turret can be placed underwater (only the aquatic one shoots through water). */
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    /** Base and head, in model pixels, for a turret standing on the floor. */
    private static final double[][] BOXES = {{1, 0, 1, 15, 5, 15}, {3, 5, 3, 13, 13, 13}};
    private static final java.util.Map<Direction, VoxelShape> SHAPES = new java.util.EnumMap<>(Direction.class);

    static {
        for (Direction d : Direction.values()) {
            SHAPES.put(d, TurretOrientation.shape(d, BOXES));
        }
    }

    /** Where the turret points: out of the face it was placed on (UP = on the floor, DOWN = on a ceiling). */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /**
     * True while the turret is carried on something that moves (a ship of Thieves of the Tides): the block stays a real
     * turret (it aims and fires) but is not drawn at its block; the moving thing draws it with
     * {@link dev.sentinelles.client.TurretRenderer#renderCarried}.
     */
    public static final BooleanProperty CARRIED = BooleanProperty.create("carried");

    private final TurretType type;

    public TurretBlock(TurretType type, Properties properties) {
        super(properties);
        this.type = type;
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false).setValue(FACING, Direction.UP).setValue(CARRIED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED, FACING, CARRIED);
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
    @SuppressWarnings("deprecation")
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    public TurretType type() {
        return type;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return state.getValue(CARRIED) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TurretBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType) {
        return level.isClientSide()
                ? createTickerHelper(blockEntityType, ModBlocks.TURRET_ENTITY.get(), TurretBlockEntity::clientTick)
                : createTickerHelper(blockEntityType, ModBlocks.TURRET_ENTITY.get(), TurretBlockEntity::serverTick);
    }

    // =================================================================== placing / owner

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        if (player instanceof ServerPlayer serverPlayer && !(player instanceof FakePlayer)
                && context.getLevel() instanceof ServerLevel level) {
            Component refusal = TurretRegistry.get(level).checkPlacement(serverPlayer, type);
            if (refusal != null) {
                serverPlayer.displayClientMessage(refusal.copy().withStyle(ChatFormatting.RED), true);
                return null;
            }
        }
        boolean water = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
        return defaultBlockState().setValue(WATERLOGGED, water).setValue(FACING, context.getClickedFace());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel server && placer instanceof ServerPlayer player && !(player instanceof FakePlayer)
                && level.getBlockEntity(pos) instanceof TurretBlockEntity turret) {
            claim(server, pos, turret, player);
        }
    }

    private static void claim(ServerLevel level, BlockPos pos, TurretBlockEntity turret, Player player) {
        turret.setOwner(player.getUUID(), player.getGameProfile().getName());
        TurretRegistry.get(level).add(player.getUUID(), level, pos, turret.type());
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof TurretBlockEntity turret) {
            if (turret.owner() == null && !(player instanceof FakePlayer)) {
                // placed by a machine (deployer...): the first player to use it becomes its owner
                claim(server, pos, turret, player);
                serverPlayer.displayClientMessage(Component.translatable("message.sentinelles.claimed")
                        .withStyle(ChatFormatting.GREEN), true);
            }
            if (!turret.canAccess(player)) {
                serverPlayer.displayClientMessage(Component.translatable("message.sentinelles.not_yours", turret.ownerName())
                        .withStyle(ChatFormatting.RED), true);
                return InteractionResult.CONSUME;
            }
            if (player.getUUID().equals(turret.owner()) && !turret.ownerName().equals(player.getGameProfile().getName())) {
                turret.setOwner(player.getUUID(), player.getGameProfile().getName()); // the owner changed their name
            }
            NetworkHooks.openScreen(serverPlayer, turret, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    // =================================================================== breaking

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof TurretBlockEntity turret) {
                for (int i = 0; i < TurretInventory.SIZE; i++) {
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), turret.inventory().getStackInSlot(i).copy());
                }
                if (level instanceof ServerLevel server && turret.owner() != null) {
                    TurretRegistry.get(server).remove(turret.owner(), server, pos);
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
