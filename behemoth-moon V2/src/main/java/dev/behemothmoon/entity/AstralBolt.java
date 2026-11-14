package dev.behemothmoon.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

import javax.annotation.Nullable;

/**
 * The Crescent mage's astral bolt: a knot of violet starlight that bends gently toward its target. Magic damage
 * (armour does not stop it), and it leaves the victim slowed and weakened. Drawn only with particles.
 */
public class AstralBolt extends Projectile {

    public static final double SPEED = 1.05;
    private static final float DAMAGE = 16.0F;
    private static final int LIFE = 90;
    private static final DustParticleOptions CORE = new DustParticleOptions(new Vector3f(0.95F, 0.85F, 1.0F), 1.4F);
    private static final DustParticleOptions HALO = new DustParticleOptions(new Vector3f(0.62F, 0.30F, 1.0F), 2.0F);

    @Nullable
    private LivingEntity target;

    public AstralBolt(EntityType<? extends AstralBolt> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public void setTarget(@Nullable LivingEntity target) {
        this.target = target;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = getDeltaMovement();
        if (level().isClientSide()) {
            for (int i = 0; i < 3; i++) {
                double f = i / 3.0;
                level().addParticle(i == 0 ? CORE : HALO, getX() - motion.x * f, getY() - motion.y * f, getZ() - motion.z * f, 0, 0, 0);
            }
            level().addParticle(ParticleTypes.END_ROD, getX(), getY(), getZ(), random.nextGaussian() * 0.02, random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
            if (random.nextInt(2) == 0) {
                level().addParticle(ParticleTypes.WITCH, getX(), getY(), getZ(), 0, 0, 0);
            }
        } else {
            if (tickCount > LIFE) {
                burst();
                return;
            }
            if (target != null && target.isAlive()) {
                // bends gently toward its target
                Vec3 want = target.getEyePosition().subtract(position()).normalize().scale(SPEED);
                motion = motion.scale(0.88).add(want.scale(0.12)).normalize().scale(SPEED);
                setDeltaMovement(motion);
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
        return super.canHitEntity(entity) && !(entity instanceof TravellerMob) && !(entity instanceof CrescentCart);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity owner = getOwner();
        if (result.getEntity() instanceof LivingEntity living) {
            living.hurt(owner instanceof TravellerMob traveller ? traveller.travellerDamage(TravellerMob.ASTRAL, this) : damageSources().indirectMagic(this, owner), DAMAGE);
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1), owner);
            living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1), owner);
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
            server.sendParticles(HALO, getX(), getY(), getZ(), 14, 0.25, 0.25, 0.25, 0.0);
            server.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 8, 0.1, 0.1, 0.1, 0.08);
            server.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 1.0F, 1.5F);
        }
        discard();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128.0 * 128.0;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }
}
