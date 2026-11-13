package dev.behemoon.renforceur;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** No stored data: only drives the client-side show (floating crystal, aura particles, ambient hum). */
public class ReinforcerBlockEntity extends BlockEntity {
    public static final int FLASH_TICKS = 60;
    private long flashStart = -1000;

    public ReinforcerBlockEntity(BlockPos pos, BlockState state) {
        super(Renforceur.REINFORCER_BE.get(), pos, state);
    }

    public void flash(long gameTime) {
        flashStart = gameTime;
    }

    /** 1 right after a reinforcement, fading to 0 over FLASH_TICKS. */
    public float flashAmount(long gameTime, float partialTick) {
        float age = (gameTime - flashStart) + partialTick;
        if (age < 0 || age > FLASH_TICKS) return 0.0F;
        return 1.0F - age / FLASH_TICKS;
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition.offset(-1, 0, -1), worldPosition.offset(2, 3, 2));
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, ReinforcerBlockEntity be) {
        RandomSource r = level.random;
        long t = level.getGameTime();
        double cx = pos.getX() + 0.5, cy = pos.getY() + 1.4, cz = pos.getZ() + 0.5;
        float flash = be.flashAmount(t, 0);

        // Arcane glyphs drawn into the crystal, like an enchanting table.
        int glyphs = flash > 0 ? 6 : 1;
        for (int i = 0; i < glyphs; i++) {
            if (flash > 0 || r.nextInt(2) == 0) {
                level.addParticle(ParticleTypes.ENCHANT, cx, cy, cz,
                        (r.nextFloat() - 0.5F) * 3.0F, r.nextFloat() * 1.5F - 1.2F, (r.nextFloat() - 0.5F) * 3.0F);
            }
        }
        // Three sparks orbiting the crystal.
        if (t % 3 == 0) {
            for (int i = 0; i < 3; i++) {
                double a = t * 0.12 + i * (Math.PI * 2 / 3);
                level.addParticle(ParticleTypes.END_ROD, cx + Math.cos(a) * 0.75, cy - 0.15 + Mth.sin(t * 0.05F + i) * 0.15,
                        cz + Math.sin(a) * 0.75, 0.0, 0.003, 0.0);
            }
        }
        // Violet mist rising from the edges.
        if (t % 5 == 0) {
            double x = pos.getX() + r.nextDouble(), z = pos.getZ() + r.nextDouble();
            level.addParticle(ParticleTypes.REVERSE_PORTAL, x, pos.getY() + 1.02, z, 0.0, 0.05, 0.0);
        }
        // Soft magical hum.
        if ((t + (pos.asLong() & 127)) % 100 == 0) {
            level.playLocalSound(cx, cy, cz, Renforceur.AMBIENT_SOUND.get(), SoundSource.BLOCKS, 0.35F, 0.9F + r.nextFloat() * 0.2F, false);
        }
    }
}
