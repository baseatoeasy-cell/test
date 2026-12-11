package dev.behemothmoon.farm;

import dev.behemothmoon.registry.RegolithFarm;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * v2.23.0 - Prunellier du Croissant (sheet 01): a cutting on farmland, five ages, it grows with light 8 or more. Ripe
 * (age 4): picked by hand for 2-3 Prunelles, or, crouching with shears, a cutting is taken; either way it goes back
 * to age 2 (the first valid gesture uses the ripe state). Bone meal works as on the Overworld's bushes.
 */
public class PrunellierBlock extends BushBlock implements BonemealableBlock {

    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, 4);
    private static final VoxelShape[] SHAPES = {Block.box(5, 0, 5, 11, 6, 11), Block.box(4, 0, 4, 12, 9, 12),
            Block.box(2, 0, 2, 14, 12, 14), Block.box(1, 0, 1, 15, 15, 15), Block.box(1, 0, 1, 15, 16, 15)};

    public PrunellierBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES[state.getValue(AGE)];
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getBlock() instanceof FarmBlock;
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < 4;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int age = state.getValue(AGE);
        if (age < 4 && level.getRawBrightness(pos.above(), 0) >= 8 && random.nextInt(5) == 0
                && net.minecraftforge.common.ForgeHooks.onCropsGrowPre(level, pos, state, true)) {
            level.setBlock(pos, state.setValue(AGE, age + 1), 2);
            net.minecraftforge.common.ForgeHooks.onCropsGrowPost(level, pos, state);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (state.getValue(AGE) < 4) {
            return InteractionResult.PASS; // bone meal and the rest work as usual
        }
        // crouching with shears: a cutting; anything else picks the sloes, as the sweet berry bush does
        boolean cutting = player.isShiftKeyDown() && held.is(Items.SHEARS);
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        // the server checks the age again: one gesture, one harvest
        BlockState now = level.getBlockState(pos);
        if (!now.is(this) || now.getValue(AGE) < 4) {
            return InteractionResult.CONSUME;
        }
        if (cutting) {
            popResource(level, pos, new ItemStack(RegolithFarm.BOUTURE_PRUNELLIER.get()));
            held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 0.8F, 1.2F);
        } else {
            popResource(level, pos, new ItemStack(RegolithFarm.PRUNELLE.get(), 2 + level.random.nextInt(2)));
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.9F + level.random.nextFloat() * 0.2F);
        }
        level.setBlock(pos, now.setValue(AGE, 2), 2);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean client) {
        return state.getValue(AGE) < 4;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(AGE, Math.min(4, state.getValue(AGE) + 1)), 2);
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(RegolithFarm.BOUTURE_PRUNELLIER.get());
    }
}
