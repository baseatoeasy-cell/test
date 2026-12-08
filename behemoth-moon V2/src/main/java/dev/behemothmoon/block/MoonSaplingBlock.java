package dev.behemothmoon.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

import javax.annotation.Nullable;
import java.util.function.Predicate;

/**
 * A sapling of Behemoon (v2.9.0): grows into the tree of its land (data: worldgen/configured_feature/behemoon/...),
 * on the ground of its land only.
 */
public class MoonSaplingBlock extends SaplingBlock {

    private final Predicate<BlockState> ground;

    public MoonSaplingBlock(ResourceLocation tree, Predicate<BlockState> ground, Properties properties) {
        super(grower(tree), properties);
        this.ground = ground;
    }

    private static AbstractTreeGrower grower(ResourceLocation tree) {
        ResourceKey<ConfiguredFeature<?, ?>> key = ResourceKey.create(Registries.CONFIGURED_FEATURE, tree);
        return new AbstractTreeGrower() {
            @Nullable
            @Override
            protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean flowers) {
                return key;
            }
        };
    }

    /** v2.20.0 - a tree grown from a sapling is remembered as planted (the Pollen de jade flowers only those). */
    @Override
    public void advanceTree(net.minecraft.server.level.ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        super.advanceTree(level, pos, state, random);
        if (level.getBlockState(pos).is(net.minecraft.tags.BlockTags.LOGS)) {
            dev.behemothmoon.farm.PlantedTrees.get(level).add(pos);
        }
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return ground.test(state);
    }
}
