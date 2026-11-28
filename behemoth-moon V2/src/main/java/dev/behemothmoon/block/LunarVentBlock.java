package dev.behemothmoon.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A lunar vent (v2.11.2): the top of a chimney of lunar stone on the floor of the Crescent's seas. It glows, and
 * bubbles rise from it while it lies under water.
 */
public class LunarVentBlock extends Block {

    public LunarVentBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        BlockPos above = pos.above();
        if (!level.getFluidState(above).isEmpty()) {
            for (int i = 0; i < 2; i++) {
                level.addParticle(ParticleTypes.BUBBLE_COLUMN_UP, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 1.05,
                        pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.04, 0.0);
            }
            if (random.nextInt(4) == 0) {
                level.addParticle(ParticleTypes.BUBBLE, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 0.0, 0.2, 0.0);
            }
        }
    }
}
