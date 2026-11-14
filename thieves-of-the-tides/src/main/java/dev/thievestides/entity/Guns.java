package dev.thievestides.entity;

import dev.thievestides.ThievesTides;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Firing a pistol or a musket for the mobs: aimed at the centre of the target, leading it and allowing for the drop of the ball. */
public final class Guns {
    private Guns() {}

    private static final double GRAVITY = 0.006;

    public static void shoot(Mob shooter, LivingEntity target, float damage, float speed, float inaccuracy, boolean musket) {
        MusketBallEntity ball = new MusketBallEntity(shooter.level(), shooter);
        ball.setDamage(damage);
        Vec3 from = new Vec3(shooter.getX(), shooter.getEyeY() - 0.12, shooter.getZ());
        ball.setPos(from.x, from.y, from.z);
        Vec3 aim = target.getBoundingBox().getCenter();
        double t = aim.distanceTo(from) / speed * 1.04;            // flight time in ticks (air drag included roughly)
        Vec3 vel = new Vec3(target.getX() - target.xo, target.getY() - target.yo, target.getZ() - target.zo);
        if (vel.lengthSqr() < 1.0) aim = aim.add(vel.x * t, target.onGround() ? 0 : vel.y * t * 0.5, vel.z * t);
        aim = aim.add(0, 0.5 * GRAVITY * t * t, 0);
        ball.shoot(aim.x - from.x, aim.y - from.y, aim.z - from.z, speed, inaccuracy);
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
