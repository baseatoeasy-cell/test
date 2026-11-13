package dev.behemothmoon.entity;

import dev.behemothmoon.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.UUID;

/**
 * The Crescent exile explorer: he pulls the wheelbarrow, leads the way, and fights with a crescent sabre of
 * moon-silver - a long leap onto whoever attacks them, then very heavy blows.
 */
public class CrescentExile extends ExileMob {

    public static final byte EVENT_ATTACK = 91;
    private static final EntityDataAccessor<Boolean> PULLING = SynchedEntityData.defineId(CrescentExile.class, EntityDataSerializers.BOOLEAN);

    public final AnimationState pullState = new AnimationState();
    public final AnimationState attackState = new AnimationState();

    @Nullable
    private UUID cartId;
    private int leapCooldown;

    public CrescentExile(EntityType<? extends CrescentExile> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 160.0)
                .add(Attributes.ARMOR, 14.0)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0)
                .add(Attributes.ATTACK_DAMAGE, 16.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected int dialogueKind() {
        return 2;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PULLING, false);
    }

    public boolean isPulling() {
        return entityData.get(PULLING);
    }

    void setPulling(boolean pulling) {
        if (isPulling() != pulling) {
            entityData.set(PULLING, pulling);
        }
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, true));
        goalSelector.addGoal(3, new BackToTheCartGoal());
        goalSelector.addGoal(5, new TravelGoal(0.55));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, ExileMob.class));
    }

    // ------------------------------------------------------------------ the group

    /** The sorcerer and the cart, created next to him when he appears (visit, spawn egg or command). */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        ServerLevel server = level.getLevel();
        if (partnerId == null) {
            CrescentSorcerer sorcerer = ModEntities.CRESCENT_SORCERER.get().create(server);
            if (sorcerer != null) {
                Vec3 side = Vec3.directionFromRotation(0.0F, getYRot() + 90.0F).scale(1.5);
                sorcerer.moveTo(getX() + side.x, getY(), getZ() + side.z, getYRot(), 0.0F);
                sorcerer.setPartner(getUUID());
                setPartner(sorcerer.getUUID());
                server.addFreshEntity(sorcerer);
            }
            ExileCart cart = ModEntities.EXILE_CART.get().create(server);
            if (cart != null) {
                Vec3 back = Vec3.directionFromRotation(0.0F, getYRot()).scale(-ExileCart.DISTANCE);
                cart.moveTo(getX() + back.x, getY(), getZ() + back.z, getYRot(), 0.0F);
                cart.setLeader(getUUID());
                cartId = cart.getUUID();
                server.addFreshEntity(cart);
            }
        }
        return result;
    }

    @Override
    public void setVisit(long expires) {
        super.setVisit(expires);
        ExileMob partner = partner();
        if (partner != null) {
            partner.setVisit(expires);
        }
    }

    @Nullable
    public ExileCart cart() {
        if (cartId == null || !(level() instanceof ServerLevel server)) {
            return null;
        }
        Entity entity = server.getEntity(cartId);
        return entity instanceof ExileCart cart && cart.isAlive() ? cart : null;
    }

    @Override
    protected void onLeave(ServerLevel server) {
        ExileCart cart = cart();
        if (cart != null) {
            cart.discard();
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel) {
            ExileCart cart = cart();
            if (cart != null) {
                cart.breakApart();
            }
            if (partner() instanceof CrescentSorcerer sorcerer) {
                sorcerer.mourn();
            }
        }
    }

    // ------------------------------------------------------------------ fighting

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (isPulling()) {
                pullState.startIfStopped(tickCount);
            } else {
                pullState.stop();
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (leapCooldown > 0) {
            leapCooldown--;
        }
        LivingEntity target = getTarget();
        if (target != null && target.isAlive() && onGround() && leapCooldown == 0 && hasLineOfSight(target)) {
            double d = distanceTo(target);
            if (d > 4.0 && d < 12.0) {
                // a long leap of the Crescent: from afar, straight at the enemy
                Vec3 dir = target.position().subtract(position()).normalize();
                setDeltaMovement(dir.x * 1.15, 0.5, dir.z * 1.15);
                hasImpulse = true;
                leapCooldown = 90;
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.0F, 0.6F);
            }
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        level().broadcastEntityEvent(this, EVENT_ATTACK);
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.HOSTILE, 1.0F, 0.8F);
        }
        return hit;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_ATTACK) {
            attackState.start(tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    /** After a fight (or a chat), he walks back to the cart he left behind. */
    private class BackToTheCartGoal extends Goal {
        BackToTheCartGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            ExileCart cart = cart();
            return getTarget() == null && !isListening() && cart != null && distanceToSqr(cart) > ExileCart.ATTACH * ExileCart.ATTACH;
        }

        @Override
        public void tick() {
            ExileCart cart = cart();
            if (cart != null && getNavigation().isDone()) {
                Vec3 front = cart.handlePoint();
                getNavigation().moveTo(front.x, front.y, front.z, 0.8);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    // ------------------------------------------------------------------ save

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (cartId != null) {
            tag.putUUID("Cart", cartId);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        cartId = tag.hasUUID("Cart") ? tag.getUUID("Cart") : null;
    }

    /** Where the group may appear: a free spot with solid ground. */
    public static boolean canStand(Level level, BlockPos pos) {
        return standable(level, pos);
    }
}
