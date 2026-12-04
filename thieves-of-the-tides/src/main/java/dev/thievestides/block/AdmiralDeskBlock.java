package dev.thievestides.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * The Admiral's desk, three blocks wide (tools/make_admiral_blocks.py): the centre carries the model; FACING is where
 * its front (the anchor) looks, the one who sits at it on the other side; LEFT is on his left.
 */
public class AdmiralDeskBlock extends HorizontalDirectionalBlock {
    public enum Part implements StringRepresentable {
        LEFT("left"), CENTER("center"), RIGHT("right");

        private final String name;

        Part(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 22, 0, 16, 24, 16), Block.box(1, 0, 1, 15, 22, 15));

    public AdmiralDeskBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, Part.CENTER));
    }

    /** Where `part` is, from the centre: his left is to the west when the front looks north. */
    public static BlockPos at(BlockPos center, Direction facing, Part part) {
        return switch (part) {
            case LEFT -> center.relative(facing.getCounterClockWise());
            case RIGHT -> center.relative(facing.getClockWise());
            default -> center;
        };
    }

    public static BlockPos center(BlockPos pos, BlockState s) {
        Direction f = s.getValue(FACING);
        return switch (s.getValue(PART)) {
            case LEFT -> pos.relative(f.getClockWise());
            case RIGHT -> pos.relative(f.getCounterClockWise());
            default -> pos;
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, PART);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        BlockPos pos = ctx.getClickedPos();
        for (Part p : new Part[]{Part.LEFT, Part.RIGHT}) {
            if (!ctx.getLevel().getBlockState(at(pos, facing, p)).canBeReplaced(ctx)) return null;
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        if (level.isClientSide) return;
        Direction f = state.getValue(FACING);
        for (Part p : new Part[]{Part.LEFT, Part.RIGHT}) level.setBlock(at(pos, f, p), state.setValue(PART, p), 3);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moving) {
        if (!now.is(this)) {
            BlockPos c = center(pos, state);
            for (Part p : Part.values()) {
                BlockPos q = at(c, state.getValue(FACING), p);
                if (!q.equals(pos) && level.getBlockState(q).is(this)) level.setBlock(q, Blocks.AIR.defaultBlockState(), 35);
            }
        }
        super.onRemove(state, level, pos, now, moving);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState rotate(BlockState s, Rotation rot) {
        return s.setValue(FACING, rot.rotate(s.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState mirror(BlockState s, Mirror mirror) {
        return s;
    }
}
