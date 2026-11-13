package dev.thievestides.entity;

import dev.thievestides.ThievesTides;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** Firing a pistol or a musket for the mobs. */
public final class Guns {
    private Guns() {}

    public static void shoot(Mob shooter, LivingEntity target, float damage, float speed, float inaccuracy, boolean musket) {
        MusketBallEntity ball = new MusketBallEntity(shooter.level(), shooter);
        ball.setDamage(damage);
        double dx = target.getX() - shooter.getX();
        double dy = target.getY(0.45) - ball.getY();
        double dz = target.getZ() - shooter.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        ball.shoot(dx, dy + dist * 0.02, dz, speed, inaccuracy);
        shooter.level().addFreshEntity(ball);
        shooter.playSound((musket ? ThievesTides.MUSKET_SHOT : ThievesTides.PISTOL_SHOT).get(), 1.0F, 0.92F + shooter.getRandom().nextFloat() * 0.16F);
        if (shooter.level() instanceof ServerLevel server) {
            float yaw = shooter.getYRot() * Mth.DEG_TO_RAD;
            double reach = musket ? 1.5 : 0.9;
            double mx = shooter.getX() - Mth.sin(yaw) * reach, mz = shooter.getZ() + Mth.cos(yaw) * reach;
            server.sendParticles(ParticleTypes.POOF, mx, shooter.getEyeY() - 0.15, mz, musket ? 6 : 4, 0.06, 0.06, 0.06, 0.01);
            server.sendParticles(ParticleTypes.SMALL_FLAME, mx, shooter.getEyeY() - 0.15, mz, 2, 0.02, 0.02, 0.02, 0.005);
        }
    }
}
