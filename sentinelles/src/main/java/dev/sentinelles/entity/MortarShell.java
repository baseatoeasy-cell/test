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

    public static final float GRAVITY = (float) dev.sentinelles.turret.Ballistics.SHELL_GRAVITY;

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
        if (!level().isClientSide && isInWater() && level() instanceof ServerLevel server) {
            explode(server); // shells burst on the water surface
            discard();
            return;
        }
        if (!level().isClientSide && tickCount > 400) {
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
