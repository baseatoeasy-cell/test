package dev.behemothmoon.entity;

import dev.behemothmoon.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.UUID;

/**
 * The Crescent traveller explorer: he pulls the wheelbarrow with both hands, his sabre of moon-silver sleeping in its
 * scabbard. When he has to fight, he draws it and takes his guard; he leaps on enemies from afar, and strikes in turn
 * a diagonal cut (which also catches the monsters around), a horizontal sweep, and a lunging thrust - each with a
 * real wind-up. He comes from the endgame moon: stronger than a Behemoth Ravager.
 */
public class CrescentTraveller extends TravellerMob {

    public static final byte EVENT_ATTACK_A = 91;
    public static final byte EVENT_ATTACK_B = 93;
    public static final byte EVENT_ATTACK_C = 94;
    public static final byte EVENT_LEAP = 95;
    private static final EntityDataAccessor<Boolean> PULLING = SynchedEntityData.defineId(CrescentTraveller.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ARMED = SynchedEntityData.defineId(CrescentTraveller.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(CrescentTraveller.class, EntityDataSerializers.INT);
    /** Ticks from the start of each strike to the moment the blade lands (matches the animations). */
    private static final int[] WIND_UP = {8, 7, 6};
    private static final float REACH = 3.4F;

    public final AnimationState pullState = new AnimationState();
    public final AnimationState guardState = new AnimationState();
    public final AnimationState attackAState = new AnimationState();
    public final AnimationState attackBState = new AnimationState();
    public final AnimationState attackCState = new AnimationState();
    public final AnimationState leapState = new AnimationState();

    @Nullable
    private UUID cartId;
    private int leapCooldown;
    /** The strike under way (0, 1, 2) and the ticks before it lands; -1 when none. */
    private int strike = -1;
    private int strikeTicks;
    private int lastStrike = -1;
    /** Client: no guard stance until the strike's animation is over. */
    private int busyUntil;

    public CrescentTraveller(EntityType<? extends CrescentTraveller> type, Level level) {
        super(type, level);
        if (!level.isClientSide()) {
            entityData.set(SKIN, CrescentSkins.random(random));
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.ARMOR, 20.0)
                .add(Attributes.ARMOR_TOUGHNESS, 10.0)
                .add(Attributes.ATTACK_DAMAGE, 26.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.2)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected int dialogueKind() {
        return 2;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PULLING, false);
        entityData.define(ARMED, false);
        entityData.define(SKIN, 0);
    }

    /** His look (CrescentSkins): violet, night blue, plum or ash. */
    public int skin() {
        return entityData.get(SKIN);
    }

    public boolean isPulling() {
        return entityData.get(PULLING);
    }

    void setPulling(boolean pulling) {
        if (isPulling() != pulling) {
            entityData.set(PULLING, pulling);
        }
    }

    /** Sabre drawn (he is fighting). */
    public boolean isArmed() {
        return entityData.get(ARMED);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new SabreGoal());
        goalSelector.addGoal(3, new BackToTheCartGoal());
        goalSelector.addGoal(5, new TravelGoal(0.55));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, TravellerMob.class));
        addDefenceGoals(2);
    }

    // ------------------------------------------------------------------ the group

    /** The mage and the cart, created next to him when he appears (visit, spawn egg or command). */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        ServerLevel server = level.getLevel();
        if (partnerId == null) {
            CrescentMage mage = ModEntities.CRESCENT_MAGE.get().create(server);
            if (mage != null) {
                Vec3 side = Vec3.directionFromRotation(0.0F, getYRot() + 90.0F).scale(1.5);
                mage.moveTo(getX() + side.x, getY(), getZ() + side.z, getYRot(), 0.0F);
                mage.setPartner(getUUID());
                setPartner(mage.getUUID());
                server.addFreshEntity(mage);
            }
            CrescentCart cart = ModEntities.CRESCENT_CART.get().create(server);
            if (cart != null) {
                Vec3 back = Vec3.directionFromRotation(0.0F, getYRot()).scale(-CrescentCart.DISTANCE);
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
        TravellerMob partner = partner();
        if (partner != null) {
            partner.setVisit(expires);
        }
    }

    @Nullable
    public CrescentCart cart() {
        if (cartId == null || !(level() instanceof ServerLevel server)) {
            return null;
        }
        Entity entity = server.getEntity(cartId);
        return entity instanceof CrescentCart cart && cart.isAlive() ? cart : null;
    }

    @Override
    protected void onLeave(ServerLevel server) {
        CrescentCart cart = cart();
        if (cart != null) {
            cart.discard();
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel) {
            CrescentCart cart = cart();
            if (cart != null) {
                cart.breakApart();
            }
            if (partner() instanceof CrescentMage mage) {
                mage.mourn();
            }
        }
    }

    // ------------------------------------------------------------------ animation states

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            return;
        }
        if (isPulling() && !isArmed()) {
            pullState.startIfStopped(tickCount);
        } else {
            pullState.stop();
        }
        if (tickCount >= busyUntil) {
            // a strike or a leap is a one-shot move: once over it must stop, or its last pose would stay on him
            attackAState.stop();
            attackBState.stop();
            attackCState.stop();
            leapState.stop();
        }
        if (isArmed() && tickCount >= busyUntil) {
            guardState.startIfStopped(tickCount);
        } else if (!isArmed()) {
            guardState.stop();
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case EVENT_ATTACK_A -> play(attackAState, 15);
            case EVENT_ATTACK_B -> play(attackBState, 14);
            case EVENT_ATTACK_C -> play(attackCState, 13);
            case EVENT_LEAP -> play(leapState, 16);
            default -> super.handleEntityEvent(id);
        }
    }

    /** Plays one of the fighting moves (they are written from the guard stance, which pauses meanwhile). */
    private void play(AnimationState state, int ticks) {
        attackAState.stop();
        attackBState.stop();
        attackCState.stop();
        leapState.stop();
        guardState.stop();
        state.start(tickCount);
        busyUntil = tickCount + ticks;
    }

    // ------------------------------------------------------------------ fighting

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        boolean armed = target != null && target.isAlive();
        if (isArmed() != armed) {
            entityData.set(ARMED, armed);
            level().playSound(null, getX(), getY(), getZ(), armed ? SoundEvents.ARMOR_EQUIP_IRON : SoundEvents.ARMOR_EQUIP_LEATHER,
                    SoundSource.HOSTILE, 1.0F, armed ? 1.4F : 1.0F); // the sabre leaves / returns to its scabbard
        }
        if (leapCooldown > 0) {
            leapCooldown--;
        }
        if (strike >= 0 && --strikeTicks <= 0) {
            land(target);
        }
        if (armed && strike < 0 && onGround() && leapCooldown == 0 && hasLineOfSight(target)) {
            double d = distanceTo(target);
            if (d > 4.5 && d < 14.0) {
                // the long leap of the Crescent: from afar, straight at the enemy
                Vec3 dir = target.position().subtract(position()).normalize();
                double power = Math.min(1.6, 0.6 + d * 0.08);
                setDeltaMovement(dir.x * power, 0.55, dir.z * power);
                hasImpulse = true;
                leapCooldown = 80;
                level().broadcastEntityEvent(this, EVENT_LEAP);
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.2F, 0.55F);
            }
        }
    }

    /** Starts a strike: never the same one twice in a row. */
    private void startStrike() {
        int next = random.nextInt(3);
        if (next == lastStrike) {
            next = (next + 1 + random.nextInt(2)) % 3;
        }
        strike = next;
        lastStrike = next;
        strikeTicks = WIND_UP[next];
        level().broadcastEntityEvent(this, next == 0 ? EVENT_ATTACK_A : next == 1 ? EVENT_ATTACK_B : EVENT_ATTACK_C);
        if (next == 2 && getTarget() != null) {
            // the thrust carries him forward
            Vec3 dir = getTarget().position().subtract(position()).normalize();
            setDeltaMovement(getDeltaMovement().add(dir.x * 0.45, 0.0, dir.z * 0.45));
        }
    }

    /** The blade lands: on the target if it is still in reach, and (for the cut and the sweep) on monsters around it. */
    private void land(@Nullable LivingEntity target) {
        int kind = strike;
        strike = -1;
        if (target == null || !target.isAlive() || distanceTo(target) > REACH + target.getBbWidth() * 0.5F) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.HOSTILE, 1.0F, 0.8F);
            return;
        }
        doHurtTarget(target);
        if (kind != 2 && level() instanceof ServerLevel server) {
            Vec3 c = target.position();
            server.sendParticles(ParticleTypes.SWEEP_ATTACK, c.x, c.y + target.getBbHeight() * 0.5, c.z, 1, 0, 0, 0, 0);
            for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(1.8),
                    e -> e != target && e != this && e instanceof Enemy && !(e instanceof TravellerMob))) {
                other.hurt(travellerDamage(BLADE, null), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.5F);
            }
        }
    }

    /** The sabre's blow: its own kind of damage (as strong on every difficulty), heavy knockback. */
    @Override
    public boolean doHurtTarget(Entity target) {
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (target instanceof LivingEntity living) {
            damage += EnchantmentHelper.getDamageBonus(getMainHandItem(), living.getMobType());
        }
        boolean hit = target.hurt(travellerDamage(BLADE, null), damage);
        if (hit) {
            float knockback = (float) getAttributeValue(Attributes.ATTACK_KNOCKBACK);
            if (target instanceof LivingEntity living && knockback > 0.0F) {
                living.knockback(knockback * 0.5F, Mth.sin(getYRot() * Mth.DEG_TO_RAD), -Mth.cos(getYRot() * Mth.DEG_TO_RAD));
            }
            doEnchantDamageEffects(this, target);
            setLastHurtMob(target);
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.HOSTILE, 1.0F, 0.75F);
            level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.HOSTILE, 0.8F, 1.3F);
        }
        return hit;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VINDICATOR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VINDICATOR_DEATH;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            // the blow rings on the plates under his mantle
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.ARMOR_EQUIP_CHAIN, SoundSource.HOSTILE, 0.9F, 0.8F + random.nextFloat() * 0.2F);
        }
        return hurt;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    /** Closes in on the target and strikes when in reach (the blow lands after the wind-up, see land). */
    private class SabreGoal extends MeleeAttackGoal {
        SabreGoal() {
            super(CrescentTraveller.this, 1.3, true);
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target, double distanceSqr) {
            double reach = REACH + target.getBbWidth() * 0.5;
            if (distanceSqr <= reach * reach && isTimeToAttack() && strike < 0) {
                resetAttackCooldown();
                getLookControl().setLookAt(target, 60.0F, 60.0F);
                startStrike();
            }
        }

        @Override
        protected int getAttackInterval() {
            return adjustedTickDelay(18);
        }
    }

    /**
     * After a fight, he walks back to the cart he left behind, steps between its handles and turns his back to it;
     * the cart takes him then (CrescentCart), with no jump.
     */
    private class BackToTheCartGoal extends Goal {
        BackToTheCartGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            CrescentCart cart = cart();
            return getTarget() == null && !isListening() && cart != null && !cart.isHeld();
        }

        @Override
        public void tick() {
            CrescentCart cart = cart();
            if (cart == null) {
                return;
            }
            Vec3 handles = cart.handlePoint();
            double d2 = position().distanceToSqr(handles.x, getY(), handles.z);
            if (d2 > 2.5 * 2.5) {
                if (getNavigation().isDone() || tickCount % 20 == 0) {
                    getNavigation().moveTo(handles.x, handles.y, handles.z, 0.8);
                }
            } else {
                // the last steps, precisely onto the spot between the handles
                getNavigation().stop();
                getMoveControl().setWantedPosition(handles.x, getY(), handles.z, 0.6);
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
        tag.putInt("Skin", skin());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        cartId = tag.hasUUID("Cart") ? tag.getUUID("Cart") : null;
        if (tag.contains("Skin")) {
            entityData.set(SKIN, Math.floorMod(tag.getInt("Skin"), CrescentSkins.COUNT));
        }
        enforceMaxHealth(200.0); // the saved attribute of an older version must not win
    }

    /** Where the group may appear: a free spot with solid ground. */
    public static boolean canStand(Level level, net.minecraft.core.BlockPos pos) {
        return standable(level, pos);
    }
}
