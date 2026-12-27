package dev.behemothmoon.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * v2.40.0 - Fenwillow, the jade statue (1 x 1 x 2 blocks), from the delivery of the same name. Sculpture: "FENWILLOW // The Meadowlight
 * Wanderer" by 6 (@Atahan3D), CC BY 4.0: the credit stays in the jar (CREDITS-Fenwillow.txt) and on the item.
 */
public final class FenwillowBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    private static final DoubleBlockHalf LOWER = DoubleBlockHalf.LOWER;
    private static final DoubleBlockHalf UPPER = DoubleBlockHalf.UPPER;
    private static final VoxelShape BASE_Z = Shapes.or(box(1.5, 0, 2.8, 14.5, 1.2, 13.2),
            box(4.5, 1.2, 4.5, 12, 16, 11.5));
    private static final VoxelShape BASE_X = Shapes.or(box(2.8, 0, 1.5, 13.2, 1.2, 14.5),
            box(4.5, 1.2, 4.5, 11.5, 16, 12));
    private static final VoxelShape TOP = Shapes.or(box(3, 0, 3.5, 13, 9.5, 12.5),
            box(5.5, 9.5, 5.5, 10.5, 14, 10.5));

    public FenwillowBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(2.5F, 6F)
                .sound(SoundType.STONE).noOcclusion().isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).pushReaction(PushReaction.BLOCK));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HALF, LOWER));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (pos.getY() + 1 >= level.getMaxBuildHeight() || !level.getBlockState(pos.above()).canBeReplaced(context))
            return null;
        BlockState bottom = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        if (!bottom.canSurvive(level, pos)) return null;
        return level.isUnobstructed(bottom.setValue(HALF, UPPER), pos.above(), CollisionContext.empty())
                ? bottom : null;
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (state.getValue(HALF) == LOWER)
            level.setBlock(pos.above(), state.setValue(HALF, UPPER), Block.UPDATE_ALL);
    }

    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        if (state.getValue(HALF) == LOWER)
            return below.isFaceSturdy(level, pos.below(), Direction.UP);
        return below.is(this) && below.getValue(HALF) == LOWER && below.getValue(FACING) == state.getValue(FACING);
    }

    @Override public BlockState updateShape(BlockState state, Direction side, BlockState neighbor,
                                             LevelAccessor level, BlockPos pos, BlockPos adjacent) {
        boolean bottom = state.getValue(HALF) == LOWER;
        if (side == (bottom ? Direction.UP : Direction.DOWN)) {
            if (!neighbor.is(this) || neighbor.getValue(HALF) == state.getValue(HALF)
                    || neighbor.getValue(FACING) != state.getValue(FACING))
                return Blocks.AIR.defaultBlockState();
        }
        if (bottom && side == Direction.DOWN && !state.canSurvive(level, pos))
            return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, side, neighbor, level, pos, adjacent);
    }

    @Override public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && state.getValue(HALF) == UPPER) {
            BlockState below = level.getBlockState(pos.below());
            if (below.is(this) && below.getValue(HALF) == LOWER)
                level.setBlock(pos.below(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        if (state.getValue(HALF) == UPPER) return TOP;
        return state.getValue(FACING).getAxis() == Direction.Axis.X ? BASE_X : BASE_Z;
    }

    @Override public BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override public BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    /** In the hand: who made her. */
    public static final class Objet extends net.minecraft.world.item.BlockItem {
        public Objet(Block block, net.minecraft.world.item.Item.Properties p) {
            super(block, p);
        }

        @Override
        public void appendHoverText(ItemStack stack, @javax.annotation.Nullable Level level, java.util.List<net.minecraft.network.chat.Component> tip, net.minecraft.world.item.TooltipFlag flag) {
            tip.add(net.minecraft.network.chat.Component.translatable("block.behemothmoon.statue_de_fenwillow.hint").withStyle(net.minecraft.ChatFormatting.GRAY, net.minecraft.ChatFormatting.ITALIC));
            tip.add(net.minecraft.network.chat.Component.translatable("block.behemothmoon.statue_de_fenwillow.credit").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }
    }
}
