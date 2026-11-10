package dev.sentinelles.entity;

import dev.sentinelles.config.SConfig;
import dev.sentinelles.registry.ModDamage;
import dev.sentinelles.registry.ModEntities;
import dev.sentinelles.registry.ModItems;
import dev.sentinelles.turret.TurretBlockEntity;
import dev.sentinelles.turret.TurretRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Mortar shell: flies in an arc, explodes on impact. The explosion never breaks blocks and only hurts what the
 * turret that fired it would shoot (allies are safe), with less damage on the edge of the blast.
 */
public class MortarShell extends ThrowableItemProjectile {

    public static final float GRAVITY = 0.05F;
    private static final double LAUNCH_ANGLE = Math.toRadians(58.0);
    private static final double STEEP_ANGLE = Math.toRadians(72.0);

    @Nullable
    private BlockPos turretPos;
    private float damage = 10.0F;
    private float radius = 3.0F;

    public MortarShell(EntityType<? extends MortarShell> type, Level level) {
        super(type, level);
    }

    public MortarShell(Level level, double x, double y, double z) {
        super(ModEntities.MORTAR_SHELL.get(), x, y, z, level);
    }

    public void configure(BlockPos turret, float damage, float radius) {
        this.turretPos = turret;
        this.damage = damage;
        this.radius = radius;
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.MORTAR_SHELL.get();
    }

    @Override
    protected float getGravity() {
        return GRAVITY;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && tickCount > 1) {
            level().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), 0, 0, 0);
        }
        if (!level().isClientSide && tickCount > 200) {
            discard();
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide && level() instanceof ServerLevel server) {
            explode(server);
            discard();
        }
    }

    private void explode(ServerLevel level) {
        Vec3 at = position();
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.2, at.z, 3, 0.6, 0.3, 0.6, 0.0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.2, at.z, 12, 0.8, 0.4, 0.8, 0.02);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS,
                1.6F * SConfig.volume(), 0.9F + level.random.nextFloat() * 0.2F);

        TurretBlockEntity turret = turretPos != null && level.isLoaded(turretPos)
                && level.getBlockEntity(turretPos) instanceof TurretBlockEntity t ? t : null;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius))) {
            double distance = e.position().distanceTo(at);
            if (distance > radius + 0.5) {
                continue;
            }
            float falloff = (float) Math.max(0.3, 1.0 - distance / (radius + 1.0));
            if (turret != null) {
                if (turret.isValidTarget(e)) {
                    turret.hurt(e, damage * falloff, ModDamage.TURRET);
                }
            } else if (TurretRules.isHostile(e)) {
                e.invulnerableTime = 0;
                e.hurt(ModDamage.source(level, ModDamage.TURRET), damage * falloff);
            }
        }
    }

    // =================================================================== ballistics

    /**
     * Launch velocity that lands on {@code target}, found by simulating the shell's real flight (same gravity and
     * drag as the entity). Returns null when the target is out of reach.
     */
    @Nullable
    public static Vec3 solveLaunch(Vec3 from, Vec3 target) {
        Vec3 v = solveAtAngle(from, target, LAUNCH_ANGLE);
        return v != null ? v : solveAtAngle(from, target, STEEP_ANGLE);
    }

    @Nullable
    private static Vec3 solveAtAngle(Vec3 from, Vec3 target, double angle) {
        double dx = target.x - from.x;
        double dz = target.z - from.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        if (horizontal < 0.5) {
            return null;
        }
        double low = 0.1;
        double high = 4.0;
        if (reach(high, angle, target.y - from.y) < horizontal) {
            return null;
        }
        for (int i = 0; i < 28; i++) {
            double mid = (low + high) / 2.0;
            if (reach(mid, angle, target.y - from.y) < horizontal) {
                low = mid;
            } else {
                high = mid;
            }
        }
        double speed = (low + high) / 2.0;
        double h = speed * Math.cos(angle);
        return new Vec3(dx / horizontal * h, speed * Math.sin(angle), dz / horizontal * h);
    }

    /** Horizontal distance covered when the shell comes back down to {@code dy} (relative height). */
    private static double reach(double speed, double angle, double dy) {
        double vx = speed * Math.cos(angle);
        double vy = speed * Math.sin(angle);
        double x = 0;
        double y = 0;
        for (int t = 0; t < 400; t++) {
            double nx = x + vx;
            double ny = y + vy;
            vx *= 0.99;
            vy = vy * 0.99 - GRAVITY;
            if (vy < 0 && ny <= dy) {
                // interpolate the crossing inside this tick
                double f = (y - dy) / Math.max(1.0E-6, y - ny);
                return x + (nx - x) * Math.max(0.0, Math.min(1.0, f));
            }
            x = nx;
            y = ny;
        }
        return x;
    }

    /** Ticks of flight until the shell comes back down to {@code targetY}. */
    public static int flightTicks(Vec3 from, Vec3 velocity, double targetY) {
        double y = from.y;
        double vy = velocity.y;
        for (int t = 1; t < 400; t++) {
            y += vy;
            vy = vy * 0.99 - GRAVITY;
            if (vy < 0 && y <= targetY) {
                return t;
            }
        }
        return 400;
    }

    // =================================================================== save

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (turretPos != null) {
            tag.put("Turret", NbtUtils.writeBlockPos(turretPos));
        }
        tag.putFloat("Damage", damage);
        tag.putFloat("Radius", radius);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        turretPos = tag.contains("Turret") ? NbtUtils.readBlockPos(tag.getCompound("Turret")) : null;
        damage = tag.contains("Damage") ? tag.getFloat("Damage") : 10.0F;
        radius = tag.contains("Radius") ? tag.getFloat("Radius") : 3.0F;
    }
}
