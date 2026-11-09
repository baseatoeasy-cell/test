package dev.behemothmoon.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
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
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.nbt.CompoundTag;

/**
 * The Behemoth Ravager: a slow, hulking golem of violet stone and Behemoth crystal.
 * <ul>
 *     <li>Overhead double-fist smash (huge melee damage, throws the target back and up).</li>
 *     <li>Shockwave: roars, rises and slams the ground; everything within 7 blocks is hurt and flung away.
 *     Jumping at the right moment dodges it.</li>
 *     <li>Very resistant: heavy armor, no knockback, half damage from projectiles and explosions, no fall damage.</li>
 * </ul>
 * Animation timings match tools/mobs/ravager.py (ATTACK impact 0.5 s, SHOCKWAVE impact 1.0 s).
 */
public class BehemothRavager extends Monster implements BehemothCreature {

    private static final byte EVENT_ATTACK = 70;
    private static final byte EVENT_SHOCKWAVE = 71;
    private static final int ATTACK_LENGTH = 22;     // 1.1 s
    private static final int ATTACK_IMPACT = 10;     // 0.5 s
    private static final int SHOCK_LENGTH = 38;      // 1.9 s
    private static final int SHOCK_IMPACT = 20;      // 1.0 s
    private static final double SHOCK_RADIUS = 7.0;
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.78F, 0.30F, 1.0F), 2.0F);

    public final AnimationState idleState = new AnimationState();
    public final AnimationState attackState = new AnimationState();
    public final AnimationState shockwaveState = new AnimationState();

    private int attackTicks;
    private int shockTicks;
    private int shockCooldown = 60;
    private int waveRadius = -1;
    private int attackAnimTick = -100;
    private int shockAnimTick = -100;

    public BehemothRavager(EntityType<? extends BehemothRavager> type, Level level) {
        super(type, level);
        this.xpReward = 60;
        this.setMaxUpStep(1.5F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 220.0)
                .add(Attributes.ARMOR, 14.0)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0)
                .add(Attributes.ATTACK_DAMAGE, 22.0)
                .add(Attributes.ATTACK_KNOCKBACK, 2.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new ShockwaveGoal());
        this.goalSelector.addGoal(2, new SmashGoal());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    /** Smash animation length / moment the fists land, in ticks (the minion is faster). */
    protected int attackLength() {
        return ATTACK_LENGTH;
    }

    protected int attackImpact() {
        return ATTACK_IMPACT;
    }

    /** True while an attack or the shockwave is playing (the model then pauses the walk cycle). */
    public boolean isBusy() {
        return tickCount - attackAnimTick < attackLength() || tickCount - shockAnimTick < SHOCK_LENGTH;
    }

    // ------------------------------------------------------------------ ticking

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            idleState.startIfStopped(tickCount);
            if (attackState.isStarted() && tickCount - attackAnimTick > attackLength()) {
                attackState.stop();
            }
            if (shockwaveState.isStarted() && tickCount - shockAnimTick > SHOCK_LENGTH) {
                shockwaveState.stop();
            }
            return;
        }
        if (shockCooldown > 0) {
            shockCooldown--;
        }
        if (attackTicks > 0) {
            attackTicks--;
            getNavigation().stop();
            if (attackTicks == attackLength() - attackImpact()) {
                smashImpact();
            }
        }
        if (shockTicks > 0) {
            shockTicks--;
            getNavigation().stop();
            if (shockTicks == SHOCK_LENGTH - SHOCK_IMPACT) {
                shockwaveImpact();
            }
        }
        if (waveRadius >= 0) {
            waveRing(waveRadius);
            waveRadius = waveRadius >= SHOCK_RADIUS ? -1 : waveRadius + 1;
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_ATTACK) {
            attackAnimTick = tickCount;
            attackState.start(tickCount);
        } else if (id == EVENT_SHOCKWAVE) {
            shockAnimTick = tickCount;
            shockwaveState.start(tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ------------------------------------------------------------------ smash

    private void startAttack() {
        attackTicks = attackLength();
        attackAnimTick = tickCount;
        level().broadcastEntityEvent(this, EVENT_ATTACK);
        playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.4F, 0.55F);
    }

    private void smashImpact() {
        LivingEntity target = getTarget();
        Vec3 front = position().add(getLookAngle().multiply(1, 0, 1).normalize().scale(2.2));
        if (level() instanceof ServerLevel server) {
            BlockState ground = level().getBlockState(BlockPos.containing(front.x, getY() - 0.5, front.z));
            if (!ground.isAir()) {
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), front.x, getY() + 0.1, front.z, 40, 0.8, 0.1, 0.8, 0.15);
            }
            server.sendParticles(VIOLET, front.x, getY() + 0.3, front.z, 16, 0.7, 0.2, 0.7, 0.0);
        }
        playSound(SoundEvents.ANVIL_LAND, 1.0F, 0.45F);
        if (target != null && target.isAlive() && distanceToSqr(target) <= reachSqr(target) * 1.3) {
            if (doHurtTarget(target)) {
                target.push(0.0, 0.45, 0.0);
                target.hurtMarked = true;
            }
        }
    }

    private double reachSqr(LivingEntity target) {
        double r = getBbWidth() * 2.0;
        return r * r + target.getBbWidth();
    }

    // ------------------------------------------------------------------ shockwave

    private void startShockwave() {
        shockTicks = SHOCK_LENGTH;
        shockAnimTick = tickCount;
        level().broadcastEntityEvent(this, EVENT_SHOCKWAVE);
        playSound(SoundEvents.RAVAGER_ROAR, 2.5F, 0.55F);
    }

    private void shockwaveImpact() {
        playSound(SoundEvents.GENERIC_EXPLODE, 2.0F, 0.5F);
        playSound(SoundEvents.ANVIL_LAND, 1.5F, 0.3F);
        waveRadius = 1;
        List<LivingEntity> victims = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SHOCK_RADIUS, 2.0, SHOCK_RADIUS),
                e -> e != this && e.isAlive() && !(e instanceof BehemothCreature));
        for (LivingEntity victim : victims) {
            double dist = Math.sqrt(victim.distanceToSqr(getX(), victim.getY(), getZ()));
            if (dist > SHOCK_RADIUS) {
                continue;
            }
            // Jumping over the wave dodges it.
            if (!victim.onGround() && victim.getY() > getY() + 0.6) {
                continue;
            }
            float damage = (float) (18.0 * (1.0 - 0.5 * dist / SHOCK_RADIUS));
            if (victim.hurt(damageSources().mobAttack(this), damage)) {
                Vec3 away = victim.position().subtract(position()).multiply(1, 0, 1);
                away = away.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : away.normalize();
                double strength = 1.6 * (1.0 - 0.4 * dist / SHOCK_RADIUS) * (1.0 - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) * 0.6);
                victim.push(away.x * strength, 0.75, away.z * strength);
                victim.hurtMarked = true;
            }
        }
    }

    /** One ring of the expanding shockwave: broken ground and violet sparks. */
    private void waveRing(int radius) {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        int points = 10 + radius * 8;
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0 * i / points;
            double x = getX() + Math.cos(angle) * radius;
            double z = getZ() + Math.sin(angle) * radius;
            BlockState ground = level().getBlockState(BlockPos.containing(x, getY() - 0.5, z));
            if (!ground.isAir()) {
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), x, getY() + 0.1, z, 3, 0.15, 0.05, 0.15, 0.2);
            }
            if (i % 2 == 0) {
                server.sendParticles(VIOLET, x, getY() + 0.25, z, 1, 0.05, 0.1, 0.05, 0.0);
            }
        }
        if (radius == 1) {
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 0.2, getZ(), 1, 0, 0, 0, 0);
        }
    }

    // ------------------------------------------------------------------ death: the minions

    /** The big Ravager breaks apart into 2-5 Ravager Minions that hunt its killer down. */
    protected boolean spawnsMinions() {
        return true;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel server) || !spawnsMinions()) {
            return;
        }
        Player avenge = null;
        if (source.getEntity() instanceof Player p) {
            avenge = p;
        } else if (getKillCredit() instanceof Player p) {
            avenge = p;
        } else {
            avenge = server.getNearestPlayer(this, 48.0);
        }
        int count = 2 + random.nextInt(4);
        for (int i = 0; i < count; i++) {
            BehemothRavagerMinion minion = dev.behemothmoon.registry.ModEntities.BEHEMOTH_RAVAGER_MINION.get().create(server);
            if (minion == null) {
                continue;
            }
            double angle = Math.PI * 2.0 * i / count + random.nextDouble() * 0.6;
            minion.moveTo(getX() + Math.cos(angle) * 1.6, getY() + 0.5, getZ() + Math.sin(angle) * 1.6, random.nextFloat() * 360.0F, 0.0F);
            if (!server.noCollision(minion)) {
                minion.moveTo(getX(), getY() + 0.5, getZ(), random.nextFloat() * 360.0F, 0.0F);
            }
            minion.finalizeSpawn(server, server.getCurrentDifficultyAt(blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
            if (getPersistentData().contains(dev.behemothmoon.world.BehemothSpawner.TAG_MOON)) {
                // born of a Behemoth Moon mob: they leave with the moon at dawn, like it
                minion.getPersistentData().putLong(dev.behemothmoon.world.BehemothSpawner.TAG_MOON,
                        getPersistentData().getLong(dev.behemothmoon.world.BehemothSpawner.TAG_MOON));
            }
            minion.setDeltaMovement(Math.cos(angle) * 0.35, 0.45, Math.sin(angle) * 0.35);
            if (avenge != null) {
                minion.avenge(avenge);
            }
            server.addFreshEntity(minion);
        }
        server.sendParticles(VIOLET, getX(), getY() + 1.5, getZ(), 60, 1.2, 1.2, 1.2, 0.0);
        server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 1.0, getZ(), 4, 0.8, 0.8, 0.8, 0.0);
        playSound(SoundEvents.STONE_BREAK, 2.0F, 0.5F);
        playSound(SoundEvents.GENERIC_EXPLODE, 1.2F, 0.8F);
    }

    // ------------------------------------------------------------------ toughness

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.IS_EXPLOSION)) {
            amount *= 0.5F;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.2F, 0.5F);
        }
        return hit;
    }

    // ------------------------------------------------------------------ spawning, saving

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        // Spawned with an egg or a command (testing): it stays until killed.
        if (reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND) {
            setPersistenceRequired();
        }
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    // ------------------------------------------------------------------ sounds

    @Override
    public float getVoicePitch() {
        return 0.5F + random.nextFloat() * 0.1F;
    }

    @Override
    protected float getSoundVolume() {
        return 1.6F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_DAMAGE;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 1.4F, 0.5F);
    }

    // ------------------------------------------------------------------ goals

    /** Walks to the target; when in reach, starts the overhead smash (the damage lands with the fists). */
    class SmashGoal extends MeleeAttackGoal {

        SmashGoal() {
            super(BehemothRavager.this, 1.0, true);
        }

        @Override
        public boolean canUse() {
            return shockTicks <= 0 && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return shockTicks <= 0 && super.canContinueToUse();
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity enemy, double distanceSqr) {
            if (distanceSqr <= getAttackReachSqr(enemy) && isTimeToAttack() && attackTicks <= 0) {
                resetAttackCooldown();
                startAttack();
            }
        }
    }

    /** Close to its target, from time to time: roar, rise, and slam the ground. */
    class ShockwaveGoal extends Goal {

        ShockwaveGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && shockCooldown <= 0 && attackTicks <= 0 && onGround()
                    && distanceToSqr(target) < 8.0 * 8.0;
        }

        @Override
        public boolean canContinueToUse() {
            return shockTicks > 0;
        }

        @Override
        public void start() {
            getNavigation().stop();
            startShockwave();
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target != null && shockTicks > SHOCK_LENGTH - SHOCK_IMPACT) {
                getLookControl().setLookAt(target, 30.0F, 30.0F);
            }
        }

        @Override
        public void stop() {
            shockCooldown = 160 + random.nextInt(80);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }
}
