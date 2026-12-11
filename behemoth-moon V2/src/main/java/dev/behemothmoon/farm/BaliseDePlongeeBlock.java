package dev.behemothmoon.farm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * v2.23.0 - Balise de plongee (sheet 04): made with the Meduse-lanterne's Voile nacre. Set under the water, it sends up a
 * thread of bubbles and marks its point at the surface with a little boil of bubbles and foam, seen from a boat; it
 * glows softly. Out of the water it only glows.
 */
public class BaliseDePlongeeBlock extends Block implements SimpleWaterloggedBlock {

    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 12, 13);

    public BaliseDePlongeeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(WATERLOGGED, ctx.getLevel().getFluidState(ctx.getClickedPos()).is(FluidTags.WATER));
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, dir, other, level, pos, otherPos);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(WATERLOGGED)) {
            return;
        }
        // the thread of bubbles
        for (int i = 0; i < 2; i++) {
            level.addParticle(ParticleTypes.BUBBLE_COLUMN_UP, pos.getX() + 0.4 + random.nextDouble() * 0.2, pos.getY() + 0.8,
                    pos.getZ() + 0.4 + random.nextDouble() * 0.2, 0.0, 0.25, 0.0);
        }
        // the mark at the surface
        BlockPos p = pos.above();
        int k = 0;
        while (k < 48 && level.getFluidState(p).is(FluidTags.WATER)) {
            p = p.above();
            k++;
        }
        if (k < 48 && level.getBlockState(p).isAir()) {
            double y = p.getY() + 0.02;
            for (int i = 0; i < 3; i++) {
                double a = random.nextDouble() * Math.PI * 2.0, r = random.nextDouble() * 0.6;
                level.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + 0.5 + Math.cos(a) * r, y, pos.getZ() + 0.5 + Math.sin(a) * r, 0.0, 0.04, 0.0);
            }
            if (random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.SPLASH, pos.getX() + 0.5, y + 0.1, pos.getZ() + 0.5, 0.0, 0.1, 0.0);
            }
            // glowing ripples and a thin wisp of light rising over the spot: seen from the boat, day and night
            level.addParticle(ParticleTypes.GLOW, pos.getX() + 0.5 + random.nextGaussian() * 0.35, y + 0.1, pos.getZ() + 0.5 + random.nextGaussian() * 0.35, 0.0, 0.015, 0.0);
            if (random.nextBoolean()) {
                level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5 + random.nextGaussian() * 0.12, y + 0.15, pos.getZ() + 0.5 + random.nextGaussian() * 0.12,
                        0.0, 0.045 + random.nextDouble() * 0.02, 0.0);
            }
        }
    }
}
