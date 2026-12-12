package dev.behemothmoon.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * v2.25.0 - a blood needle of the Aiguilleur de sang (mage of Ysmera): it flies straight and fast from its hand, a thin
 * crimson streak with its thread behind it, and pierces the first foe or stops on the first wall. It never strikes the
 * Legion. Drawn only with particles, like the Crescent mage's bolt.
 */
public class BloodNeedle extends Projectile {

    private static final int LIFE = 40;
    private static final DustParticleOptions CORE = new DustParticleOptions(new Vector3f(0.95F, 0.12F, 0.12F), 0.7F);
    private static final DustParticleOptions THREAD = new DustParticleOptions(new Vector3f(0.55F, 0.02F, 0.05F), 0.45F);
    public float damage = 8.0F;

    public BloodNeedle(EntityType<? extends BloodNeedle> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = getDeltaMovement();
        if (level().isClientSide()) {
            // the needle: a short bright line along its flight, its thread fading behind
            for (int i = 0; i < 5; i++) {
                double f = i / 5.0 * 0.6;
                level().addParticle(CORE, getX() - motion.x * f, getY() - motion.y * f, getZ() - motion.z * f, 0, 0, 0);
            }
            level().addParticle(THREAD, getX() - motion.x, getY() - motion.y, getZ() - motion.z, 0, 0, 0);
        } else {
            if (tickCount > LIFE) {
                discard();
                return;
            }
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS) {
                onHit(hit);
                if (isRemoved()) {
                    return;
                }
            }
        }
        setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && !dev.behemothmoon.creature.LegionBrain.legion(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity owner = getOwner();
        if (result.getEntity() instanceof LivingEntity living) {
            living.hurt(damageSources().mobProjectile(this, owner instanceof LivingEntity o ? o : null), damage);
        }
        burst();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (!level().getBlockState(result.getBlockPos()).getCollisionShape(level(), result.getBlockPos()).isEmpty()) {
            burst();
        }
    }

    private void burst() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(CORE, getX(), getY(), getZ(), 8, 0.12, 0.12, 0.12, 0.0);
            server.playSound(null, getX(), getY(), getZ(), SoundEvents.ARROW_HIT, SoundSource.HOSTILE, 0.6F, 1.6F);
        }
        discard();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96.0 * 96.0;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }
}
