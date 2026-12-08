package dev.behemothmoon.farm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Supplier;

/**
 * v2.20.0 - the Melon-lanterne's stem (sheet 06): four ages on tilled earth; ripe, it grows one fruit on a free
 * neighbouring block standing on earth, grass or tilled earth (never over a placed block nor in the air) and becomes
 * the attached stem facing it. A position holds one fruit, so one stem only claims it.
 */
public class MelonStemBlock extends BushBlock implements BonemealableBlock {

    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    private static final VoxelShape[] SHAPES = {Block.box(7, 0, 7, 9, 4, 9), Block.box(7, 0, 7, 9, 8, 9),
            Block.box(7, 0, 7, 9, 12, 9), Block.box(7, 0, 7, 9, 15, 9)};
    private final Supplier<Block> fruit;
    private final Supplier<Block> attached;
    private final Supplier<Item> seed;

    public MelonStemBlock(Properties properties, Supplier<Block> fruit, Supplier<Block> attached, Supplier<Item> seed) {
        super(properties);
        this.fruit = fruit;
        this.attached = attached;
        this.seed = seed;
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
        return state.getBlock() instanceof net.minecraft.world.level.block.FarmBlock; // v2.21.0: Selenian farmland too
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getRawBrightness(pos, 0) < 9) {
            return;
        }
        BlockState soil = level.getBlockState(pos.below());
        float speed = soil.hasProperty(net.minecraft.world.level.block.FarmBlock.MOISTURE)
                && soil.getValue(net.minecraft.world.level.block.FarmBlock.MOISTURE) > 0 ? 4.0F : 2.0F;
        if (!net.minecraftforge.common.ForgeHooks.onCropsGrowPre(level, pos, state, random.nextInt((int) (25.0F / speed) + 1) == 0)) {
            return;
        }
        int age = state.getValue(AGE);
        if (age < 3) {
            level.setBlock(pos, state.setValue(AGE, age + 1), 2);
        } else {
            growFruit(level, pos, random);
        }
        net.minecraftforge.common.ForgeHooks.onCropsGrowPost(level, pos, state);
    }

    void growFruit(ServerLevel level, BlockPos pos, RandomSource random) {
        Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos at = pos.relative(d);
        BlockState below = level.getBlockState(at.below());
        if (level.getBlockState(at).isAir() && (below.is(BlockTags.DIRT) || below.getBlock() instanceof net.minecraft.world.level.block.FarmBlock)) {
            level.setBlockAndUpdate(at, fruit.get().defaultBlockState());
            level.setBlockAndUpdate(pos, attached.get().defaultBlockState().setValue(MelonAttachedStemBlock.FACING, d));
        }
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(seed.get());
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean client) {
        return state.getValue(AGE) < 3;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(AGE, Math.min(3, state.getValue(AGE) + 1)), 2);
    }
}
