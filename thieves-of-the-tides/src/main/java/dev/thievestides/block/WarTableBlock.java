package dev.thievestides.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The war table of a legendary Navy fortress: two blocks long, a sea chart spread on it with ship tokens, compass,
 * dividers and a candle. It cannot be broken or crafted; only the fortress puts one down. Right-click: the state of the
 * fort and its improvements. FACING is the side the commander stands on; the FOOT half has the HEAD half on its right
 * (as he sees it).
 */
public class WarTableBlock extends HorizontalDirectionalBlock {
    public static final EnumProperty<BedPart> PART = BlockStateProperties.BED_PART;
    private static final VoxelShape TOP = Block.box(0, 12, 1, 16, 14.5, 15);
    private static final VoxelShape[] SHAPES = new VoxelShape[8];

    static {
        // legs on the outer end of each half (shape for facing south; others turned)
        for (int part = 0; part < 2; part++) {
            for (int d = 0; d < 4; d++) {
                Direction facing = Direction.from2DDataValue(d);
                boolean foot = part == 0;
                // in the south-facing frame, the foot half's outer end is west (x 0..3), the head's east (x 13..16)
                double x0 = foot ? 1 : 13, x1 = foot ? 3 : 15;
                VoxelShape legs = Shapes.or(box(facing, x0, 0, 2, x1, 12, 4), box(facing, x0, 0, 12, x1, 12, 14));
                VoxelShape top = box(facing, 0, 12, 1, 16, 14.5, 15);
                SHAPES[part * 4 + d] = Shapes.or(top, legs);
            }
        }
    }

    /** A box given for facing south, turned to the facing. */
    private static VoxelShape box(Direction facing, double x0, double y0, double z0, double x1, double y1, double z1) {
        return switch (facing) {
            case NORTH -> Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
            case WEST -> Block.box(16 - z1, y0, x0, 16 - z0, y1, x1);
            case EAST -> Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0);
            default -> Block.box(x0, y0, z0, x1, y1, z1);
        };
    }

    public WarTableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(PART, BedPart.FOOT));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    /** Where the other half of the table is. */
    public static BlockPos other(BlockPos pos, BlockState state) {
        Direction side = state.getValue(FACING).getCounterClockWise();
        return state.getValue(PART) == BedPart.FOOT ? pos.relative(side) : pos.relative(side.getOpposite());
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES[(state.getValue(PART) == BedPart.FOOT ? 0 : 4) + state.getValue(FACING).get2DDataValue()];
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer sp) dev.thievestides.fort.FortUpgrades.open(sp, pos);
        return InteractionResult.CONSUME;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        BlockPos head = ctx.getClickedPos().relative(facing.getCounterClockWise());
        if (!ctx.getLevel().getBlockState(head).canBeReplaced(ctx)) return null;
        return defaultBlockState().setValue(FACING, facing).setValue(PART, BedPart.FOOT);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable net.minecraft.world.entity.LivingEntity by,
                            net.minecraft.world.item.ItemStack stack) {
        if (!level.isClientSide) level.setBlock(other(pos, state), state.setValue(PART, BedPart.HEAD), 3);
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState state, Direction dir, BlockState near, LevelAccessor level, BlockPos pos, BlockPos nearPos) {
        return state;
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
