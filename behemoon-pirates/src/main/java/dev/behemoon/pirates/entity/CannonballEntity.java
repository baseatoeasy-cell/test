package dev.behemoon.pirates.entity;

import dev.behemoon.pirates.BehemoonPirates;
import net.minecraft.core.particles.ParticleTypes;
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

    public CannonballEntity(EntityType<? extends CannonballEntity> type, Level level) {
        super(type, level);
    }

    public CannonballEntity(Level level, double x, double y, double z) {
        super(BehemoonPirates.CANNONBALL.get(), x, y, z, level);
    }

    @Override
    protected Item getDefaultItem() {
        return BehemoonPirates.CANNONBALL_ITEM.get();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.LARGE_SMOKE, getX(), getY(), getZ(), 0.0, 0.0, 0.0);
        } else if (tickCount > 200) {
            discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity owner = getOwner();
        result.getEntity().hurt(damageSources().thrown(this, owner instanceof LivingEntity living ? living : null), 8.0F);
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
