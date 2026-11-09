package dev.behemothmoon.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * The Behemoth Stalker: a huge wolf-like hunter, extremely fast.
 * <ul>
 *     <li>Smells players from far away (64 blocks, even without seeing them) and howls when it locks on.</li>
 *     <li>Leaps onto its target from 4 to 14 blocks away, claws first (1.5x damage on contact).</li>
 *     <li>Snapping bite in melee.</li>
 * </ul>
 * Animation timings match tools/mobs/stalker.py (BITE impact 0.28 s, LEAP take-off 0.3 s).
 */
public class BehemothStalker extends Monster implements BehemothCreature {

    private static final byte EVENT_BITE = 72;
    private static final byte EVENT_LEAP = 73;
    private static final byte EVENT_HOWL = 74;
    private static final int BITE_LENGTH = 11;
    private static final int BITE_IMPACT = 6;
    private static final int LEAP_LENGTH = 18;
    private static final int LEAP_TAKEOFF = 6;
    private static final int HOWL_LENGTH = 32;
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.86F, 0.30F, 0.95F), 1.2F);

    public final AnimationState idleState = new AnimationState();
    public final AnimationState biteState = new AnimationState();
    public final AnimationState leapState = new AnimationState();
    public final AnimationState howlState = new AnimationState();

    private int biteTicks;
    private int leapTicks;
    private int leapCooldown = 40;
    private boolean leapHit;
    private int howlTicks;
    private int howlCooldown;
    private int biteAnimTick = -100;
    private int leapAnimTick = -100;
    private int howlAnimTick = -100;

    public BehemothStalker(EntityType<? extends BehemothStalker> type, Level level) {
        super(type, level);
        this.xpReward = 25;
        this.setMaxUpStep(1.1F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 60.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.ATTACK_DAMAGE, 9.0)
                .add(Attributes.ATTACK_KNOCKBACK, 0.5)
                .add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3)
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new LeapGoal());
        this.goalSelector.addGoal(2, new BiteGoal());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // mustSee = false: it tracks players by scent, through walls, up to its follow range.
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, null));
    }

    private boolean isActing() {
        return biteTicks > 0 || leapTicks > 0 || howlTicks > 0;
    }

    // ------------------------------------------------------------------ ticking

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            idleState.startIfStopped(tickCount);
            if (biteState.isStarted() && tickCount - biteAnimTick > BITE_LENGTH) {
                biteState.stop();
            }
            if (leapState.isStarted() && tickCount - leapAnimTick > LEAP_LENGTH) {
                leapState.stop();
            }
            if (howlState.isStarted() && tickCount - howlAnimTick > HOWL_LENGTH) {
                howlState.stop();
            }
            return;
        }
        if (leapCooldown > 0) {
            leapCooldown--;
        }
        if (howlCooldown > 0) {
            howlCooldown--;
        }
        if (howlTicks > 0) {
            howlTicks--;
            getNavigation().stop();
        }
        if (biteTicks > 0) {
            biteTicks--;
            if (biteTicks == BITE_LENGTH - BITE_IMPACT) {
                LivingEntity target = getTarget();
                if (target != null && target.isAlive() && distanceToSqr(target) <= reachSqr(target) * 1.4) {
                    doHurtTarget(target);
                }
            }
        }
        if (leapTicks > 0) {
            leapTicks--;
            tickLeap();
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case EVENT_BITE -> {
                biteAnimTick = tickCount;
                biteState.start(tickCount);
            }
            case EVENT_LEAP -> {
                leapAnimTick = tickCount;
                leapState.start(tickCount);
            }
            case EVENT_HOWL -> {
                howlAnimTick = tickCount;
                howlState.start(tickCount);
            }
            default -> super.handleEntityEvent(id);
        }
    }

    private double reachSqr(LivingEntity target) {
        double r = getBbWidth() * 2.0;
        return r * r + target.getBbWidth();
    }

    // ------------------------------------------------------------------ howl

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        LivingEntity previous = getTarget();
        super.setTarget(target);
        if (!level().isClientSide() && target instanceof Player && previous == null && howlCooldown <= 0
                && distanceToSqr(target) > 10.0 * 10.0 && !isActing()) {
            howlTicks = HOWL_LENGTH;
            howlCooldown = 600;
            howlAnimTick = tickCount;
            level().broadcastEntityEvent(this, EVENT_HOWL);
            playSound(SoundEvents.WOLF_HOWL, 3.0F, 0.55F);
        }
    }

    // ------------------------------------------------------------------ leap

    private void startLeap() {
        leapTicks = LEAP_LENGTH;
        leapHit = false;
        leapAnimTick = tickCount;
        getNavigation().stop();
        level().broadcastEntityEvent(this, EVENT_LEAP);
        playSound(SoundEvents.WOLF_GROWL, 1.8F, 0.55F);
    }

    private void tickLeap() {
        LivingEntity target = getTarget();
        int elapsed = LEAP_LENGTH - leapTicks;
        if (elapsed < LEAP_TAKEOFF) {
            getNavigation().stop();
            if (target != null) {
                getLookControl().setLookAt(target, 60.0F, 30.0F);
            }
            return;
        }
        if (elapsed == LEAP_TAKEOFF && target != null) {
            Vec3 to = target.position().subtract(position());
            double horizontal = Math.sqrt(to.x * to.x + to.z * to.z);
            if (horizontal > 0.1) {
                double speed = Math.max(0.5, Math.min(2.0, horizontal / 6.5));
                setDeltaMovement(to.x / horizontal * speed, 0.55 + Math.min(0.25, Math.max(0.0, to.y) * 0.08), to.z / horizontal * speed);
                hasImpulse = true;
                setYRot((float) (Math.atan2(to.z, to.x) * 180.0 / Math.PI) - 90.0F);
                yBodyRot = getYRot();
            }
            playSound(SoundEvents.PHANTOM_SWOOP, 1.2F, 0.7F);
            if (level() instanceof ServerLevel server) {
                server.sendParticles(VIOLET, getX(), getY() + 0.3, getZ(), 12, 0.4, 0.1, 0.4, 0.0);
            }
        }
        // claws first: hitting the target in flight hurts more
        if (!leapHit && target != null && target.isAlive() && getBoundingBox().inflate(0.6).intersects(target.getBoundingBox())) {
            leapHit = true;
            float base = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
            if (target.hurt(damageSources().mobAttack(this), base * 1.5F)) {
                Vec3 push = getDeltaMovement().multiply(1, 0, 1).normalize();
                target.push(push.x * 0.8, 0.3, push.z * 0.8);
                target.hurtMarked = true;
                playSound(SoundEvents.FOX_BITE, 1.5F, 0.6F);
            }
        }
    }

    // ------------------------------------------------------------------ misc

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return super.causeFallDamage(Math.max(0.0F, distance - 6.0F), multiplier, source);
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            playSound(SoundEvents.FOX_BITE, 1.3F, 0.55F);
        }
        return hit;
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        if (reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND) {
            setPersistenceRequired();
        }
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    @Override
    public float getVoicePitch() {
        return 0.55F + random.nextFloat() * 0.1F;
    }

    @Override
    protected float getSoundVolume() {
        return 1.3F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WOLF_GROWL;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOLF_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOLF_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOLF_STEP, 0.4F, 0.7F);
    }

    // ------------------------------------------------------------------ goals

    private class BiteGoal extends MeleeAttackGoal {

        BiteGoal() {
            super(BehemothStalker.this, 1.25, true);
        }

        @Override
        public boolean canUse() {
            return leapTicks <= 0 && howlTicks <= 0 && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return leapTicks <= 0 && howlTicks <= 0 && super.canContinueToUse();
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity enemy, double distanceSqr) {
            if (distanceSqr <= getAttackReachSqr(enemy) && isTimeToAttack() && biteTicks <= 0) {
                resetAttackCooldown();
                biteTicks = BITE_LENGTH;
                biteAnimTick = tickCount;
                level().broadcastEntityEvent(BehemothStalker.this, EVENT_BITE);
            }
        }
    }

    private class LeapGoal extends Goal {

        LeapGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive() || leapCooldown > 0 || !onGround() || isActing()) {
                return false;
            }
            double distance = distanceToSqr(target);
            return distance > 4.0 * 4.0 && distance < 14.0 * 14.0 && hasLineOfSight(target) && random.nextInt(3) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return leapTicks > 0;
        }

        @Override
        public void start() {
            startLeap();
        }

        @Override
        public void stop() {
            leapCooldown = 50 + random.nextInt(40);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }
}
