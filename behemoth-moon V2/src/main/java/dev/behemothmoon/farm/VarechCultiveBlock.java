package dev.behemothmoon.farm;

import dev.behemothmoon.registry.RegolithFarm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * v2.23.0 - Varech du Croissant cultive (sheet 01): a cutting planted in a water source on a solid bottom, with two
 * more water sources above it; four ages; it stays full of water. Ripe (age 3), shears take 2-3 Lamelles and leave the
 * foot at age 1. Broken, it gives back its cutting and the water source stays (a water-filled plant, as the kelp).
 */
public class VarechCultiveBlock extends Block implements LiquidBlockContainer {

    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 3);
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 14, 13);

    public VarechCultiveBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return Fluids.WATER.getSource(false);
    }

    private static boolean source(LevelReader level, BlockPos p) {
        FluidState f = level.getFluidState(p);
        return f.is(FluidTags.WATER) && f.isSource();
    }

    /** A solid bottom, and two more water sources above (three in all with its own). */
    public static boolean place(LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP) && source(level, pos.above()) && source(level, pos.above(2));
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        FluidState f = ctx.getLevel().getFluidState(pos);
        if (!f.is(FluidTags.WATER) || !f.isSource() || !place(ctx.getLevel(), pos)) {
            return null; // in a water source, on a solid bottom, under two more blocks of still water
        }
        return defaultBlockState();
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        if (!state.canSurvive(level, pos)) {
            return Fluids.WATER.getSource(false).createLegacyBlock();
        }
        level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, dir, other, level, pos, otherPos);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < 3;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(AGE) < 3 && random.nextInt(4) == 0 && source(level, pos.above()) && source(level, pos.above(2))) {
            level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), 2);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.SHEARS) || state.getValue(AGE) < 3) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BlockState now = level.getBlockState(pos);
        if (!now.is(this) || now.getValue(AGE) < 3) {
            return InteractionResult.CONSUME;
        }
        popResource(level, pos, new ItemStack(RegolithFarm.LAMELLE.get(), 2 + level.random.nextInt(2)));
        held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 0.8F, 0.9F);
        level.setBlock(pos, now.setValue(AGE, 1), 2);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean canPlaceLiquid(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return false;
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        return false;
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(RegolithFarm.BOUTURE_VARECH.get());
    }
}
