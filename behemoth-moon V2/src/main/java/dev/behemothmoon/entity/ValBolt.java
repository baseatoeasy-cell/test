package dev.behemothmoon.entity;

import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.creature.RoyalGuard;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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

/**
 * v2.35.0 - what the Val's soldiers send: the archer's arrow, the rider's saddle bolt, the prism mage's selenite shard.
 * It goes through the Val's friends without touching them, never past its range; an arrow stays planted a moment.
 */
public class ValBolt extends Projectile {

    public static final int ARROW = 0, QUARREL = 1, SHARD = 2;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(ValBolt.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> STUCK = SynchedEntityData.defineId(ValBolt.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DROP = SynchedEntityData.defineId(ValBolt.class, EntityDataSerializers.FLOAT);
    private float damage = 8.0F;
    private float reach = 26.0F;
    private float gone;
    private int stuckFor;

    public ValBolt(EntityType<? extends ValBolt> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public void setup(LivingEntity owner, int kind, float damage, float reach, float drop) {
        setOwner(owner);
        entityData.set(KIND, kind);
        entityData.set(DROP, drop);
        this.damage = damage;
        this.reach = reach;
    }

    /** Leaves with this motion, its point ahead from the first tick. */
    public void launch(Vec3 v) {
        setDeltaMovement(v);
        aim(v);
        xRotO = getXRot();
        yRotO = getYRot();
    }

    private void aim(Vec3 v) {
        if (v.lengthSqr() > 1.0E-6) {
            setYRot((float) (Mth.atan2(v.x, v.z) * Mth.RAD_TO_DEG));
            setXRot((float) (Mth.atan2(v.y, v.horizontalDistance()) * Mth.RAD_TO_DEG));
        }
    }

    public int kind() {
        return entityData.get(KIND);
    }

    public boolean stuck() {
        return entityData.get(STUCK);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, ARROW);
        entityData.define(STUCK, false);
        entityData.define(DROP, 0.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (stuck()) {
            if (!level().isClientSide() && ++stuckFor > 60) {
                discard();
            }
            return;
        }
        Vec3 motion = getDeltaMovement();
        if (!level().isClientSide()) {
            if (gone > reach || tickCount > 120) {
                burst();
                return;
            }
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS) {
                onHit(hit);
                if (isRemoved() || stuck()) {
                    return;
                }
            }
            gone += (float) motion.length();
        }
        setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);
        Vec3 next = motion.add(0, -entityData.get(DROP), 0);
        setDeltaMovement(next);
        aim(next);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (!super.canHitEntity(entity)) {
            return false;
        }
        return getOwner() instanceof BehemoonCreature m ? RoyalGuard.foe(m, entity) : !RoyalGuard.friend(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity owner = getOwner();
        if (result.getEntity() instanceof LivingEntity living) {
            // (three shards one after the other: each counts)
            if (kind() == SHARD) {
                living.invulnerableTime = 0;
            }
            living.hurt(damageSources().mobProjectile(this, owner instanceof LivingEntity o ? o : null), damage);
        }
        if (owner instanceof BehemoonCreature m) {
            var s = m.sound("touche");
            if (s != null) {
                level().playSound(null, getX(), getY(), getZ(), s, SoundSource.NEUTRAL, 1.0F, 0.95F + random.nextFloat() * 0.1F);
            }
        }
        burst();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (level().getBlockState(result.getBlockPos()).getCollisionShape(level(), result.getBlockPos()).isEmpty()) {
            return;
        }
        if (kind() == SHARD) {
            burst();
            return;
        }
        Vec3 dir = getDeltaMovement().normalize();
        setPos(result.getLocation().subtract(dir.scale(kind() == ARROW ? 0.9 : 0.55)));
        setDeltaMovement(Vec3.ZERO);
        entityData.set(STUCK, true);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.ARROW_HIT, SoundSource.NEUTRAL, 0.8F, 1.1F);
    }

    private void burst() {
        if (kind() == SHARD) {
            level().broadcastEntityEvent(this, (byte) 3);
        }
        discard();
    }

    /** The shard breaks into light (drawn by client/fx/ValSpells). */
    @Override
    public void handleEntityEvent(byte id) {
        if (id == 3) {
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> dev.behemothmoon.client.fx.ValSpells.shatter(position()));
        } else {
            super.handleEntityEvent(id);
        }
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
