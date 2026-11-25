package dev.thievestides.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * Tortuga's decoration (rum barrel, rope coil, hanging cage, fishing net, wanted poster): a shape drawn for the north
 * facing and turned with the block. Wall pieces face away from the wall they hang on and do not stop anyone.
 */
public class DecorBlock extends HorizontalDirectionalBlock {
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
    private final boolean wall;
    private final boolean solid;

    /** @param box the shape for facing north, as minX, minY, minZ, maxX, maxY, maxZ in pixels */
    public DecorBlock(Properties props, double[] box, boolean wall, boolean solid) {
        super(props);
        this.wall = wall;
        this.solid = solid;
        for (Direction d : Direction.Plane.HORIZONTAL) shapes.put(d, turn(box, d));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    private static VoxelShape turn(double[] b, Direction d) {
        double x0 = b[0], z0 = b[2], x1 = b[3], z1 = b[5];
        double[] r = switch (d) {
            case SOUTH -> new double[]{16 - x1, 16 - z1, 16 - x0, 16 - z0};
            case EAST -> new double[]{16 - z1, x0, 16 - z0, x1};
            case WEST -> new double[]{z0, 16 - x1, z1, 16 - x0};
            default -> new double[]{x0, z0, x1, z1};
        };
        return Block.box(r[0], b[1], r[1], r[2], b[4], r[3]);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction face = ctx.getClickedFace();
        if (wall && face.getAxis().isHorizontal()) return defaultBlockState().setValue(FACING, face);
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shapes.get(s.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return solid ? shapes.get(s.getValue(FACING)) : Shapes.empty();
    }

    @Override
    public BlockState rotate(BlockState s, Rotation rot) {
        return s.setValue(FACING, rot.rotate(s.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState mirror(BlockState s, Mirror mirror) {
        return s.rotate(mirror.getRotation(s.getValue(FACING)));
    }
}
