package dev.thievestides.ship;

import dev.thievestides.ThievesTides;
import dev.thievestides.entity.CannonballEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Fires a cannonball along an arc that lands on the target. */
public final class Ballistics {
    public static final float SPEED = 2.2F;
    private static final float GRAVITY = 0.03F;

    private Ballistics() {}

    public static void fire(ServerLevel level, Vec3 from, Vec3 target, float inaccuracy, @Nullable Entity owner) {
        double tx = target.x - from.x, tz = target.z - from.z, ty = target.y - from.y;
        double flat = Math.sqrt(tx * tx + tz * tz);
        double horizontal = flat * 1.08; // air drag
        double v2 = SPEED * SPEED;
        double disc = v2 * v2 - GRAVITY * (GRAVITY * horizontal * horizontal + 2 * ty * v2);
        double angle = disc < 0 ? Math.PI / 4 : Math.atan((v2 - Math.sqrt(disc)) / (GRAVITY * Math.max(0.001, horizontal)));
        double dx = tx / Math.max(0.001, flat), dz = tz / Math.max(0.001, flat);
        CannonballEntity ball = new CannonballEntity(level, from.x, from.y, from.z);
        if (owner != null) ball.setOwner(owner);
        ball.shoot(dx * Math.cos(angle), Math.sin(angle), dz * Math.cos(angle), SPEED, inaccuracy);
        level.addFreshEntity(ball);
        level.playSound(null, from.x, from.y, from.z, ThievesTides.CANNON_FIRE.get(), SoundSource.HOSTILE, 4.0F, 0.85F + level.random.nextFloat() * 0.3F);
        level.sendParticles(ParticleTypes.EXPLOSION, from.x, from.y, from.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, from.x, from.y, from.z, 16, 0.3, 0.2, 0.3, 0.04);
        level.sendParticles(ParticleTypes.FLAME, from.x, from.y, from.z, 5, 0.1, 0.1, 0.1, 0.03);
    }
}
