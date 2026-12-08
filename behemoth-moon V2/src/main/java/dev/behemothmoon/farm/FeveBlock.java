package dev.behemothmoon.farm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.Supplier;

/**
 * v2.20.0 - Fève de treille (sheet 06): planted on tilled earth against a support (a fence or a wall: tag
 * behemothmoon:trellis_supports), with the block above free. Ages 0-3; from age 2 a climbing top stands above it
 * (FeveTopBlock, visual only). Shears on the ripe plant (base or top) give 1-2 pods, once: the base goes back to age 1
 * and the top goes until it grows again. Without its support the top goes and the base stops at age 1.
 */
public class FeveBlock extends Age3CropBlock {

    private final Supplier<Block> top;
    private final Supplier<Item> pod;

    public FeveBlock(Properties properties, Supplier<Item> seed, Supplier<Block> top, Supplier<Item> pod) {
        super(properties, seed);
        this.top = top;
        this.pod = pod;
    }

    public static boolean supported(LevelReader level, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(pos.relative(d)).is(dev.behemothmoon.registry.ValeFarm.TRELLIS_SUPPORTS)) {
                return true;
            }
        }
        return false;
    }

    /** The age it may reach here: without support or room above, no further than 1. */
    private int ceiling(LevelReader level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        boolean room = above.isAir() || above.is(top.get());
        return supported(level, pos) && room ? 3 : 1;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int age = getAge(state);
        if (age >= ceiling(level, pos)) {
            syncTop(level, pos, state);
            return;
        }
        super.randomTick(state, level, pos, random);
        syncTop(level, pos, level.getBlockState(pos));
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        int age = Math.min(ceiling(level, pos), getAge(state) + 1);
        level.setBlock(pos, getStateForAge(Math.max(getAge(state), age)), 2);
        syncTop(level, pos, level.getBlockState(pos));
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean client) {
        return getAge(state) < ceiling(level, pos);
    }

    /** The top follows the base: present at ages 2-3 (same age), absent otherwise. */
    static void syncTop(Level level, BlockPos pos, BlockState base) {
        if (!(base.getBlock() instanceof FeveBlock feve)) {
            return;
        }
        BlockState above = level.getBlockState(pos.above());
        int age = feve.getAge(base);
        if (age >= 2 && supported(level, pos)) {
            BlockState want = feve.top.get().defaultBlockState().setValue(FeveTopBlock.AGE, Math.max(2, Math.min(3, age)));
            if (above.isAir() || (above.is(feve.top.get()) && above != want)) {
                level.setBlock(pos.above(), want, 3);
            }
        } else if (above.is(feve.top.get())) {
            level.removeBlock(pos.above(), false);
        }
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        BlockState s = super.updateShape(state, dir, neighbor, level, pos, neighborPos);
        if (s.is(this) && dir.getAxis().isHorizontal() && !supported(level, pos) && getAge(s) > 1) {
            s = getStateForAge(1);
        }
        return s;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide) {
            syncTop(level, pos, state);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!newState.is(this) && level.getBlockState(pos.above()).is(top.get())) {
            level.removeBlock(pos.above(), false);
        }
        super.onRemove(state, level, pos, newState, moving);
        if (newState.is(this) && !level.isClientSide) {
            syncTop(level, pos, newState);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return harvest(state, level, pos, player, hand);
    }

    /** Shears on a ripe plant: the pods come from the base only, once (base and top on the same tick give one harvest). */
    InteractionResult harvest(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.SHEARS) || getAge(state) < 3) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            int n = 1 + level.random.nextInt(2);
            Block.popResource(level, pos.above(), new ItemStack(pod.get(), n));
            level.setBlock(pos, getStateForAge(1), 3);
            if (level.getBlockState(pos.above()).is(top.get())) {
                level.removeBlock(pos.above(), false);
            }
            level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 0.8F, 1.2F);
            held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return super.canSurvive(state, level, pos);
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(getBaseSeedId());
    }

    /** Tag used for the supports. */
    public static boolean isSupport(BlockState s) {
        return s.is(BlockTags.FENCES) || s.is(BlockTags.WALLS);
    }
}
