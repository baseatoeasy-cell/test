package dev.thievestides.entity;

import dev.thievestides.ThievesTides;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Fast, almost straight lead ball fired by flintlock pistols. */
public class MusketBallEntity extends ThrowableProjectile {
    private float damage = 6.0F;

    public MusketBallEntity(EntityType<? extends MusketBallEntity> type, Level level) {
        super(type, level);
    }

    public MusketBallEntity(Level level, LivingEntity shooter) {
        super(ThievesTides.MUSKET_BALL.get(), shooter, level);
    }

    public void setDamage(float damage) {
        this.damage = damage;
    }

    /** (05/12) Piercing Ball: through this many foes more. */
    private int pierce;
    private final java.util.Set<Integer> struck = new java.util.HashSet<>();

    public void setPierce(int pierce) {
        this.pierce = pierce;
    }

    /** (05/12) A ball of grapeshot: each one of the volley wounds (no grace after the first). */
    private boolean pellet;

    public void setPellet(boolean pellet) {
        this.pellet = pellet;
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected float getGravity() {
        return 0.006F;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), 0.0, 0.0, 0.0);
        } else if (tickCount > 60) {
            discard();
        }
    }

    /** Balls pass through the shooter's own side (pirates, Navy). */
    @Override
    protected boolean canHitEntity(Entity e) {
        Entity owner = getOwner();
        if (owner instanceof PirateEntity && e instanceof PirateEntity) return false;
        if (owner instanceof NavyEntity && e instanceof NavyEntity) return false;
        if (struck.contains(e.getId())) return false;
        return super.canHitEntity(e);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        Entity owner = getOwner();
        if (owner != null && target == owner) return;
        if (pellet) target.invulnerableTime = 0;
        target.hurt(damageSources().mobProjectile(this, owner instanceof LivingEntity living ? living : null), damage);
        // a kill with a musket shot from 25 blocks or more
        if (owner instanceof net.minecraft.server.level.ServerPlayer sp && target instanceof LivingEntity t && !t.isAlive()
                && sp.distanceTo(t) >= 25.0F) dev.thievestides.Grudge.award(sp, "sharpshooter");
    }

    @Override
    protected void onHit(HitResult result) {
        if (result instanceof EntityHitResult eh && !level().isClientSide && struck.size() < pierce) {
            // through him, on to the next
            onHitEntity(eh);
            struck.add(eh.getEntity().getId());
            return;
        }
        super.onHit(result);
        if (!level().isClientSide) {
            level().broadcastEntityEvent(this, (byte) 3);
            discard();
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 3) {
            for (int i = 0; i < 6; i++) {
                level().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), (random.nextDouble() - 0.5) * 0.1, 0.05, (random.nextDouble() - 0.5) * 0.1);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", damage);
        tag.putInt("Pierce", pierce);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Damage")) damage = tag.getFloat("Damage");
        pierce = tag.getInt("Pierce");
    }
}
