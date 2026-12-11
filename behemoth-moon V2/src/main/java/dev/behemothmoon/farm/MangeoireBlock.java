package dev.behemothmoon.farm;

import dev.behemothmoon.registry.RegolithFarm;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * v2.23.0 - Mangeoire du Croissant (sheet 02): up to 4 seeds of Seigle des embruns; it looks filled as soon as it holds
 * one. A Picore-lune within 8 blocks comes to it first: the first touch of its beak takes a seed (RegolithGoods).
 * Broken, it gives itself and its seeds back.
 */
public class MangeoireBlock extends Block {

    public static final IntegerProperty GRAINS = IntegerProperty.create("grains", 0, 4);
    public static final BooleanProperty GARNIE = BooleanProperty.create("garnie");
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 14, 15);

    public MangeoireBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(GRAINS, 0).setValue(GARNIE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GRAINS, GARNIE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    public static BlockState with(BlockState state, int grains) {
        return state.setValue(GRAINS, grains).setValue(GARNIE, grains > 0);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(RegolithFarm.GRAINES_SEIGLE.get())) {
            return InteractionResult.PASS;
        }
        if (state.getValue(GRAINS) >= 4) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            level.setBlock(pos, with(state, state.getValue(GRAINS) + 1), 3);
            level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.8F, 1.2F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** A Picore-lune's beak: one seed less. True if there was one. */
    public static boolean peck(Level level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        if (!(st.getBlock() instanceof MangeoireBlock) || st.getValue(GRAINS) <= 0) {
            return false;
        }
        level.setBlock(pos, with(st, st.getValue(GRAINS) - 1), 3);
        return true;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && state.getValue(GRAINS) > 0 && !level.isClientSide) {
            popResource(level, pos, new ItemStack(RegolithFarm.GRAINES_SEIGLE.get(), state.getValue(GRAINS)));
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
