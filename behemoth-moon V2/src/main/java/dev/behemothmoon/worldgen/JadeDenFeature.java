package dev.behemothmoon.worldgen;

import dev.behemothmoon.world.Behemoon;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * v2.18.1 (Alexandre: the Jade Dragon lives in a den among the roots of some great jades) - one territory, one dragon:
 * in the chunk holding its cell's spot (GiantJadeTreeFeature.denSlot), a great jade grows with its den and its dragon,
 * if the spot is on the Vale's dry ground (else a few tries nearby in the same chunk; else no dragon in that cell).
 */
public class JadeDenFeature extends Feature<NoneFeatureConfiguration> {

    public JadeDenFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos o = context.origin();
        int chunkX = o.getX() >> 4, chunkZ = o.getZ() >> 4;
        int cell = GiantJadeTreeFeature.TERRITORY;
        BlockPos slot = GiantJadeTreeFeature.denSlot(level.getSeed(), Math.floorDiv(o.getX(), cell), Math.floorDiv(o.getZ(), cell));
        if (slot.getX() >> 4 != chunkX || slot.getZ() >> 4 != chunkZ) {
            return false;
        }
        // v2.21.0 - the site the locate command finds: the same test, read from the generator's noise
        BlockPos site = JadeDens.site(level.getSeed(), Math.floorDiv(o.getX(), cell), Math.floorDiv(o.getZ(), cell),
                context.chunkGenerator(), level.getLevel().getChunkSource().randomState(), level);
        if (site == null) {
            return false;
        }
        int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, site.getX(), site.getZ());
        BlockPos at = new BlockPos(site.getX(), y, site.getZ());
        if (!level.getBlockState(at.below()).is(BlockTags.DIRT)) {
            // a strip of sand or stone at the surface: grass there, the tree needs earth
            level.setBlock(at.below(), dev.behemothmoon.registry.BehemoonBlocks.SELENIAN_GRASS_BLOCK.get().defaultBlockState(), 2);
        }
        for (int k = 0; k < 10; k++) {
            if (!level.getBlockState(at.above(k)).canBeReplaced()) {
                level.setBlock(at.above(k), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            }
        }
        return GiantJadeTreeFeature.grow(level, at, context.random(), true, true);
    }
}
