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

    /** @return the elevation angle used, in radians. */
    public static double fire(ServerLevel level, Vec3 from, Vec3 target, float inaccuracy, @Nullable Entity owner, float damage) {
        return fire(level, from, target, inaccuracy, owner, damage, false);
    }

    /** @param bombard the shot breaks blocks where it lands (raid bombardment), see {@link dev.thievestides.entity.CannonballEntity}. */
    public static double fire(ServerLevel level, Vec3 from, Vec3 target, float inaccuracy, @Nullable Entity owner, float damage, boolean bombard) {
        double tx = target.x - from.x, tz = target.z - from.z, ty = target.y - from.y;
        double flat = Math.sqrt(tx * tx + tz * tz);
        double horizontal = flat * 1.08; // air drag
        double v2 = SPEED * SPEED;
        double disc = v2 * v2 - GRAVITY * (GRAVITY * horizontal * horizontal + 2 * ty * v2);
        double angle = disc < 0 ? Math.PI / 4 : Math.atan((v2 - Math.sqrt(disc)) / (GRAVITY * Math.max(0.001, horizontal)));
        double dx = tx / Math.max(0.001, flat), dz = tz / Math.max(0.001, flat);
        CannonballEntity ball = new CannonballEntity(level, from.x, from.y, from.z);
        ball.setDamage(damage);
        // every shot from a pirate ship breaks what it hits ashore (never a container): the bombardment, but also broadsides
        ball.setBombard(bombard || owner instanceof ShipEntity s && s.cls.isPirate() && !s.isOwned());
        if (owner != null) ball.setOwner(owner);
        ball.shoot(dx * Math.cos(angle), Math.sin(angle), dz * Math.cos(angle), SPEED, inaccuracy);
        level.addFreshEntity(ball);
        blast(level, from, SoundSource.HOSTILE);
        return angle;
    }

    /** Muzzle flash, smoke and the boom. */
    public static void blast(ServerLevel level, Vec3 at, SoundSource source) {
        level.playSound(null, at.x, at.y, at.z, ThievesTides.CANNON_FIRE.get(), source, 3.0F, 0.9F + level.random.nextFloat() * 0.2F);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y, at.z, 6, 0.25, 0.2, 0.25, 0.02);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 12, 0.3, 0.2, 0.3, 0.04);
        level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 6, 0.1, 0.1, 0.1, 0.03);
    }
}
