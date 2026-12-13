package dev.behemothmoon.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** v2.27.0 - the Scarlet Sea's ember rock: it glows on the seabed and breathes a thread of hot bubbles. */
public class EmberRockBlock extends Block {
    public EmberRockBlock(Properties p) {
        super(p);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        BlockPos up = pos.above();
        if (r.nextInt(4) == 0 && level.getFluidState(up).is(net.minecraft.tags.FluidTags.WATER)) {
            level.addParticle(ParticleTypes.BUBBLE_COLUMN_UP, pos.getX() + 0.3 + r.nextDouble() * 0.4, pos.getY() + 1.05, pos.getZ() + 0.3 + r.nextDouble() * 0.4, 0, 0.04, 0);
            if (r.nextInt(3) == 0) {
                level.addParticle(dev.behemothmoon.registry.ModParticles.ECLAT_SANG.get(), pos.getX() + r.nextDouble(), pos.getY() + 1.1, pos.getZ() + r.nextDouble(), 0, 0.02, 0);
            }
        }
    }
}
