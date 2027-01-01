package dev.behemothmoon.entity;

import dev.behemothmoon.registry.ModEntities;
import dev.behemothmoon.registry.ModItems;
import dev.behemothmoon.registry.ModSounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * A falling star: it flies onto a monster, curving towards it, and bursts on impact.
 * It only collides with monsters, so it never hurts players, pets or villagers.
 * Drawn by FallingStarRenderer (glowing four-pointed star + halo) with a violet trail.
 */
public class MeteorEntity extends ThrowableItemProjectile {

    private static final double SPEED = 1.3;
    /** How fast the star turns towards its target (0..1 per tick). */
    private static final double STEER = 0.14;
    private static final int MAX_LIFE = 160;
    private static final DustParticleOptions TRAIL_VIOLET = new DustParticleOptions(new Vector3f(0.86F, 0.30F, 0.95F), 1.2F);
    private static final DustParticleOptions TRAIL_PINK = new DustParticleOptions(new Vector3f(1.0F, 0.55F, 0.85F), 0.8F);

    private float damage = 6.0F;
    private int targetId = -1;
    private int life = 0;
    /** A harmless shooting star of the Moon Merchant's shower: touches nothing alive, may leave a shard. */
    private boolean shower = false;
    private boolean dropShard = false;
    /** v2.49.0 - a star of Behemoon: it leaves star glass where it lands; four times as big as the others, and seen from afar. */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> VERRE = net.minecraft.network.syncher.SynchedEntityData.defineId(MeteorEntity.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VERRE, false);
    }

    public boolean verre() {
        return entityData.get(VERRE);
    }

    public void verre(boolean v) {
        entityData.set(VERRE, v);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return verre() ? d < 200 * 200 : super.shouldRenderAtSqrDistance(d);
    }

    public MeteorEntity(EntityType<? extends MeteorEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    /** A meteor falling from (x, y, z) onto the target. */
    public static MeteorEntity create(ServerLevel level, double x, double y, double z, LivingEntity target, float damage) {
        return create(level, x, y, z, target, damage, null);
    }

    /** With an owner, kills count as the owner's (experience, Behemoth Shards). */
    public static MeteorEntity create(ServerLevel level, double x, double y, double z, LivingEntity target, float damage, @Nullable Entity owner) {
        MeteorEntity meteor = new MeteorEntity(ModEntities.METEOR.get(), level);
        if (owner != null) {
            meteor.setOwner(owner);
        }
        meteor.setPos(x, y, z);
        meteor.damage = damage;
        meteor.targetId = target.getId();
        meteor.aimAt(target);
        return meteor;
    }

    /** A star launched with this velocity (from the beacon's beam): it arcs, then curves down onto the target. */
    public static MeteorEntity launch(ServerLevel level, Vec3 start, Vec3 velocity, LivingEntity target, float damage) {
        MeteorEntity meteor = new MeteorEntity(ModEntities.METEOR.get(), level);
        meteor.setPos(start.x, start.y, start.z);
        meteor.damage = damage;
        meteor.targetId = target.getId();
        meteor.setDeltaMovement(velocity);
        return meteor;
    }

    /** A harmless shooting star (the Moon Merchant's arrival): falls along this velocity, may leave a Behemoth Shard. */
    public static MeteorEntity shower(ServerLevel level, Vec3 start, Vec3 velocity, boolean dropShard) {
        MeteorEntity meteor = new MeteorEntity(ModEntities.METEOR.get(), level);
        meteor.setPos(start.x, start.y, start.z);
        meteor.damage = 0.0F;
        meteor.shower = true;
        meteor.dropShard = dropShard;
        meteor.setDeltaMovement(velocity);
        return meteor;
    }

    private void aimAt(Entity target) {
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(position());
        if (to.lengthSqr() > 1.0E-4) {
            setDeltaMovement(to.normalize().scale(SPEED));
        }
    }

    /** Turns smoothly towards the target and speeds up as it goes. */
    private void steerTo(Entity target) {
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(position());
        if (to.lengthSqr() < 1.0E-4) {
            return;
        }
        double speed = Math.min(SPEED * 1.25, Math.max(getDeltaMovement().length(), 0.6 + life * 0.05));
        Vec3 wanted = to.normalize().scale(speed);
        Vec3 now = getDeltaMovement();
        Vec3 next = now.add(wanted.subtract(now).scale(life < 6 ? 0.04 : STEER));
        if (next.lengthSqr() > 1.0E-4) {
            setDeltaMovement(next.normalize().scale(speed));
        }
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.BEHEMOTH_SHARD.get();
    }

    @Override
    protected float getGravity() {
        return 0.0F;
    }

    @Override
    public void tick() {
        super.tick();
        Level level = level();
        if (level.isClientSide()) {
            // Trail: violet dust along the path, a few white sparks, and twinkles that drift off.
            Vec3 v = getDeltaMovement();
            for (int i = 0; i < 3; i++) {
                double f = i / 3.0;
                level.addParticle(TRAIL_VIOLET, getX() - v.x * f, getY() - v.y * f, getZ() - v.z * f, 0, 0, 0);
            }
            level.addParticle(TRAIL_PINK, getX(), getY(), getZ(), 0, 0, 0);
            if (random.nextInt(2) == 0) {
                level.addParticle(ParticleTypes.END_ROD, getX(), getY(), getZ(),
                        (random.nextDouble() - 0.5) * 0.05, (random.nextDouble() - 0.5) * 0.05, (random.nextDouble() - 0.5) * 0.05);
            }
            if (verre()) {
                for (int i = 0; i < 4; i++) {
                    double f = random.nextDouble();
                    level.addAlwaysVisibleParticle(ParticleTypes.END_ROD, true, getX() - v.x * f, getY() - v.y * f, getZ() - v.z * f, random.nextGaussian() * 0.015, 0.01, random.nextGaussian() * 0.015);
                }
            }
            if (random.nextInt(4) == 0) {
                level.addParticle(ParticleTypes.FIREWORK, getX(), getY(), getZ(), 0, 0, 0);
            }
            return;
        }
        Entity target = targetId >= 0 ? level.getEntity(targetId) : null;
        if (target != null && target.isAlive()) {
            steerTo(target);
        }
        if (++life > MAX_LIFE) {
            discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !shower && entity instanceof Enemy && super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (result.getEntity() instanceof LivingEntity living && living instanceof Enemy) {
            living.hurt(damageSource(), damage);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (shower && level() instanceof ServerLevel level) {
            Vec3 at = result.getLocation();
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.2, at.z, 18, 0.25, 0.25, 0.25, 0.12);
            level.sendParticles(ParticleTypes.FIREWORK, at.x, at.y + 0.2, at.z, 6, 0.2, 0.2, 0.2, 0.05);
            level.playSound(null, at.x, at.y, at.z, ModSounds.STAR_IMPACT.get(), SoundSource.AMBIENT, 0.45F, 1.2F + random.nextFloat() * 0.3F);
            if (verre()) {
                dev.behemothmoon.alliances.Etoiles.touche(level, at);
            }
            if (dropShard) {
                net.minecraft.world.entity.item.ItemEntity shard = new net.minecraft.world.entity.item.ItemEntity(level, at.x, at.y + 0.4, at.z,
                        new net.minecraft.world.item.ItemStack(ModItems.BEHEMOTH_SHARD.get()));
                shard.setGlowingTag(true);
                shard.setDeltaMovement(0, 0.15, 0);
                level.addFreshEntity(shard);
            }
            discard();
            return;
        }
        if (level() instanceof ServerLevel level) {
            for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(2.0),
                    e -> e instanceof Enemy && e.isAlive() && (!(result instanceof EntityHitResult hit) || hit.getEntity() != e))) {
                near.hurt(damageSource(), damage * 0.5F);
            }
            level.sendParticles(ParticleTypes.FLASH, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 25, 0.3, 0.3, 0.3, 0.15);
            if (!isSilent()) level.playSound(null, getX(), getY(), getZ(), ModSounds.STAR_IMPACT.get(), SoundSource.BLOCKS, 1.0F,
                    0.9F + random.nextFloat() * 0.2F);
            discard();
        }
    }

    private DamageSource damageSource() {
        Entity owner = getOwner();
        return owner != null ? level().damageSources().indirectMagic(this, owner) : level().damageSources().magic();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("MeteorDamage", damage);
        tag.putBoolean("Shower", shower);
        tag.putBoolean("DropShard", dropShard);
        tag.putBoolean("StarGlass", verre());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damage = tag.getFloat("MeteorDamage");
        shower = tag.getBoolean("Shower");
        dropShard = tag.getBoolean("DropShard");
        verre(tag.getBoolean("StarGlass"));
    }
}
