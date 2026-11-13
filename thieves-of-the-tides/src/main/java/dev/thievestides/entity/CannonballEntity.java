package dev.thievestides.entity;

import dev.thievestides.ThievesTides;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Cannonball: heavy arc, explodes on impact. Hurts entities and ships, never breaks blocks. */
public class CannonballEntity extends ThrowableItemProjectile {
    private float damage = 14.0F;

    public void setDamage(float damage) {
        this.damage = damage;
    }

    public float getDamage() {
        return damage;
    }


    public CannonballEntity(EntityType<? extends CannonballEntity> type, Level level) {
        super(type, level);
    }

    public CannonballEntity(Level level, double x, double y, double z) {
        super(ThievesTides.CANNONBALL.get(), x, y, z, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ThievesTides.CANNONBALL_ITEM.get();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.LARGE_SMOKE, getX(), getY(), getZ(), 0.0, 0.0, 0.0);
        } else if (tickCount > 200) {
            discard();
        } else if (isAlive()) {
            Entity owner = getOwner();
            for (ShipEntity ship : level().getEntitiesOfClass(ShipEntity.class, getBoundingBox().inflate(32))) {
                if (ship == owner || ship.sinkingTicks() > 0 || !ship.contains(position())) continue;
                ship.damage(owner, damage * 1.25F, position());
                level().explode(this, getX(), getY(), getZ(), 1.2F, Level.ExplosionInteraction.NONE);
                discard();
                return;
            }
            if (isInWater()) {
                if (level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.5, getZ(), 30, 0.4, 0.2, 0.4, 0.3);
                    server.sendParticles(ParticleTypes.BUBBLE, getX(), getY(), getZ(), 12, 0.3, 0.3, 0.3, 0.1);
                }
                playSound(SoundEvents.GENERIC_SPLASH, 1.5F, 0.8F);
                level().explode(this, getX(), getY() + 0.3, getZ(), 1.6F, Level.ExplosionInteraction.NONE);
                discard();
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (result.getEntity() instanceof ShipEntity) return;
        Entity owner = getOwner();
        result.getEntity().hurt(damageSources().thrown(this, owner instanceof LivingEntity living ? living : null), damage);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide) {
            level().explode(this, getX(), getY(), getZ(), 1.6F, Level.ExplosionInteraction.NONE);
            discard();
        }
    }
}
