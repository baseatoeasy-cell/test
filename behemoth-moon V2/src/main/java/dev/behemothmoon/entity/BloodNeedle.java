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
            // v2.26.0 - the needle drawn as light (client/BloodMagic): a white-hot streak along its flight, a red glow at
            // its point, a thread of embers behind
            Vec3 back = motion.lengthSqr() > 1.0E-6 ? motion.normalize().scale(-0.9) : Vec3.ZERO;
            level().addParticle(dev.behemothmoon.registry.ModParticles.RAYON_SANG.get(), getX() + back.x, getY() + back.y, getZ() + back.z, -back.x, -back.y, -back.z);
            level().addParticle(dev.behemothmoon.registry.ModParticles.LUEUR_SANG.get(), getX(), getY(), getZ(), 0, 0, 0);
            if (tickCount % 2 == 0) {
                level().addParticle(dev.behemothmoon.registry.ModParticles.ECLAT_SANG.get(), getX() - motion.x * 0.5, getY() - motion.y * 0.5, getZ() - motion.z * 0.5,
                        (random.nextDouble() - 0.5) * 0.02, -0.01, (random.nextDouble() - 0.5) * 0.02);
            }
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
            server.sendParticles(dev.behemothmoon.registry.ModParticles.ECLAT_SANG.get(), getX(), getY(), getZ(), 10, 0.1, 0.1, 0.1, 0.15);
            server.sendParticles(dev.behemothmoon.registry.ModParticles.LUEUR_SANG.get(), getX(), getY(), getZ(), 3, 0.05, 0.05, 0.05, 0.02);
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
