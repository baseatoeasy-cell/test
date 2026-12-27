package dev.behemothmoon.liens;

import com.blakebr0.mysticalagriculture.api.crop.Crop;
import com.blakebr0.mysticalagriculture.block.MysticalCropBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** v2.43.0 - heliorite, grown: three times in four the plant does not answer, whoever hurries it. */
public final class CultureLente extends MysticalCropBlock {

    public CultureLente(Crop crop) {
        super(crop);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel w, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0) {
            super.randomTick(state, w, pos, random);
        }
    }
}
