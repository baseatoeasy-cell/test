package dev.behemothmoon.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * A Burrower Fragment: a living chunk of a dead Burrower (1 or 2 break off when it dies). Small, quick and weak,
 * it scuttles at its killer and bites. No loot. A cave dweller like the Burrower ({@link CaveDweller}).
 * Animation timings match tools/mobs/burrower_fragment.py (ATTACK impact 0.2 s).
 */
public class BehemothBurrowerFragment extends Monster implements BehemothCreature, CaveDweller {

    private static final byte EVENT_ATTACK = 87;
    private static final byte EVENT_EMERGE = 88;
    private static final int ATTACK_LENGTH = 8;
    private static final int ATTACK_IMPACT = 4;
    private static final int EMERGE_LENGTH = 14;

    public final AnimationState idleState = new AnimationState();
    public final AnimationState attackState = new AnimationState();
    public final AnimationState emergeState = new AnimationState();

    /** Created in registerGoals (called by the Mob constructor, before field initialisers run). */
    @Nullable
    private StayInCaveGoal stayInCave;
    private int attackTicks;
    private int attackAnimTick = -100;
    private int emergeAnimTick = -100;
    private boolean fresh;

    public BehemothBurrowerFragment(EntityType<? extends BehemothBurrowerFragment> type, Level level) {
        super(type, level);
        this.xpReward = 3;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.MOVEMENT_SPEED, 0.42)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        stayInCave = new StayInCaveGoal(this);
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, stayInCave);
        this.goalSelector.addGoal(2, new BiteGoal());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, null));
    }

    /** Just broke off a dead Burrower: plays the tumble-out animation once. */
    public void markFresh() {
        fresh = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            idleState.startIfStopped(tickCount);
            if (attackState.isStarted() && tickCount - attackAnimTick > ATTACK_LENGTH) {
                attackState.stop();
            }
            if (emergeState.isStarted() && tickCount - emergeAnimTick > EMERGE_LENGTH) {
                emergeState.stop();
            }
            return;
        }
        if (fresh && tickCount >= 1) {
            fresh = false;
            level().broadcastEntityEvent(this, EVENT_EMERGE);
        }
        if (CaveDweller.burnsInDaylight(this) || (stayInCave != null && stayInCave.tickWatch())) {
            return;
        }
        if (attackTicks > 0) {
            attackTicks--;
            if (attackTicks == ATTACK_LENGTH - ATTACK_IMPACT) {
                LivingEntity target = getTarget();
                if (target != null && target.isAlive() && distanceToSqr(target) <= reachSqr(target) * 1.5) {
                    doHurtTarget(target);
                }
            }
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case EVENT_ATTACK -> {
                attackAnimTick = tickCount;
                attackState.start(tickCount);
            }
            case EVENT_EMERGE -> {
                emergeAnimTick = tickCount;
                emergeState.start(tickCount);
            }
            default -> super.handleEntityEvent(id);
        }
    }

    private double reachSqr(LivingEntity target) {
        double r = getBbWidth() * 2.0 + 0.5;
        return r * r + target.getBbWidth();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState()),
                    getX(), getY() + 0.3, getZ(), 15, 0.2, 0.2, 0.2, 0.1);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            playSound(SoundEvents.SILVERFISH_HURT, 0.8F, 1.4F);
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
        return 1.3F + random.nextFloat() * 0.2F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SILVERFISH_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.DEEPSLATE_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.DEEPSLATE_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SILVERFISH_STEP, 0.4F, 1.4F);
    }

    private class BiteGoal extends MeleeAttackGoal {

        BiteGoal() {
            super(BehemothBurrowerFragment.this, 1.3, true);
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity enemy, double distanceSqr) {
            if (distanceSqr <= reachSqr(enemy) && isTimeToAttack() && attackTicks <= 0) {
                resetAttackCooldown();
                attackTicks = ATTACK_LENGTH;
                attackAnimTick = tickCount;
                level().broadcastEntityEvent(BehemothBurrowerFragment.this, EVENT_ATTACK);
            }
        }
    }
}
