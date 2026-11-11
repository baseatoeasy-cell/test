package dev.behemothmoon.entity;

import dev.behemothmoon.registry.ModEntities;
import dev.behemothmoon.world.BehemothSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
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
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * The Burrower: a low digging beast of the Behemoth Moon's caves.
 * <ul>
 *     <li>Swims through the rock under the cave floor towards its prey: only its ridge of moon shards shows, with
 *     earth flying around it. Near the player it bursts out of the ground and pounces (surprise leap).</li>
 *     <li>On death it splits into 1 or 2 mini-Burrowers (same creature, half size, no splitting, no loot).</li>
 *     <li>A cave dweller: crumbles in sunlight, never leaves the caves ({@link CaveDweller}).</li>
 * </ul>
 * Animation timings match tools/mobs/burrower.py (ATTACK impact 0.25 s, LEAP take-off 0.35 s, BURROW 0.8 s).
 */
public class BehemothBurrower extends Monster implements BehemothCreature, CaveDweller {

    private static final EntityDataAccessor<Boolean> MINI = SynchedEntityData.defineId(BehemothBurrower.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> BURROWED = SynchedEntityData.defineId(BehemothBurrower.class, EntityDataSerializers.BOOLEAN);
    private static final byte EVENT_ATTACK = 80;
    private static final byte EVENT_LEAP = 81;
    private static final byte EVENT_BURROW = 82;
    private static final byte EVENT_EMERGE = 83;
    private static final int ATTACK_LENGTH = 10;
    private static final int ATTACK_IMPACT = 5;
    private static final int LEAP_LENGTH = 18;
    private static final int LEAP_TAKEOFF = 7;
    private static final int DIVE_LENGTH = 16;
    private static final int EMERGE_LENGTH = 14;
    private static final double SWIM_SPEED = 0.34;
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.75F, 0.32F, 0.98F), 1.1F);

    public final AnimationState idleState = new AnimationState();
    public final AnimationState attackState = new AnimationState();
    public final AnimationState leapState = new AnimationState();
    public final AnimationState burrowState = new AnimationState();
    public final AnimationState emergeState = new AnimationState();

    private final StayInCaveGoal stayInCave = new StayInCaveGoal(this);
    private int attackTicks;
    private int leapTicks;
    private boolean leapHit;
    private int leapCooldown = 30;
    private int diveTicks;
    private int emergeTicks;
    private int burrowTicks;
    private int burrowCooldown = 60;
    private int attackAnimTick = -100;
    private int leapAnimTick = -100;
    private int diveAnimTick = -100;
    private int emergeAnimTick = -100;

    public BehemothBurrower(EntityType<? extends BehemothBurrower> type, Level level) {
        super(type, level);
        this.xpReward = 12;
        this.setMaxUpStep(1.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 35.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.MOVEMENT_SPEED, 0.40)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(MINI, false);
        entityData.define(BURROWED, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, stayInCave);
        this.goalSelector.addGoal(2, new PounceGoal());
        this.goalSelector.addGoal(3, new ClawGoal());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // it feels footsteps through the rock: no need to see its prey
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, null));
    }

    // ------------------------------------------------------------------ mini

    public boolean isMini() {
        return entityData.get(MINI);
    }

    /** A mini-Burrower: half size, 10 health, quick and weak, no splitting and no loot. */
    public void makeMini() {
        entityData.set(MINI, true);
        java.util.Objects.requireNonNull(getAttribute(Attributes.MAX_HEALTH)).setBaseValue(10.0);
        java.util.Objects.requireNonNull(getAttribute(Attributes.ATTACK_DAMAGE)).setBaseValue(2.0);
        java.util.Objects.requireNonNull(getAttribute(Attributes.MOVEMENT_SPEED)).setBaseValue(0.42);
        java.util.Objects.requireNonNull(getAttribute(Attributes.ARMOR)).setBaseValue(2.0);
        setHealth(10.0F);
        xpReward = 3;
        refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return super.getDimensions(pose).scale(isMini() ? 0.5F : 1.0F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MINI.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    protected ResourceLocation getDefaultLootTable() {
        return isMini() ? BuiltInLootTables.EMPTY : super.getDefaultLootTable();
    }

    public boolean isBurrowed() {
        return entityData.get(BURROWED);
    }

    private boolean isActing() {
        return attackTicks > 0 || leapTicks > 0 || diveTicks > 0 || emergeTicks > 0 || isBurrowed();
    }

    // ------------------------------------------------------------------ ticking

    @Override
    public void tick() {
        if (isBurrowed()) {
            noPhysics = true;
            setNoGravity(true);
        }
        super.tick();
        if (level().isClientSide()) {
            clientTick();
            return;
        }
        if (CaveDweller.burnsInDaylight(this) || (!isBurrowed() && stayInCave.tickWatch())) {
            return;
        }
        if (leapCooldown > 0) {
            leapCooldown--;
        }
        if (burrowCooldown > 0) {
            burrowCooldown--;
        }
        if (attackTicks > 0) {
            attackTicks--;
            if (attackTicks == ATTACK_LENGTH - ATTACK_IMPACT) {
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
        if (diveTicks > 0) {
            diveTicks--;
            getNavigation().stop();
            if (diveTicks % 3 == 0) {
                spray(blockPosition().below(), 8);
            }
            if (diveTicks == 0) {
                goUnder();
            }
        }
        if (emergeTicks > 0) {
            emergeTicks--;
            if (emergeTicks == EMERGE_LENGTH - 6 && getTarget() != null && distanceToSqr(getTarget()) < 9.0 * 9.0) {
                startLeap(); // out of the ground, straight onto its prey
            }
        }
        if (isBurrowed()) {
            tickBurrowed();
        } else if (!isMini() && diveTicks <= 0 && shouldDive()) {
            startDive();
        }
    }

    private void clientTick() {
        idleState.startIfStopped(tickCount);
        if (attackState.isStarted() && tickCount - attackAnimTick > ATTACK_LENGTH) {
            attackState.stop();
        }
        if (leapState.isStarted() && tickCount - leapAnimTick > LEAP_LENGTH) {
            leapState.stop();
        }
        if (burrowState.isStarted() && tickCount - diveAnimTick > DIVE_LENGTH && !isBurrowed()) {
            burrowState.stop();
        }
        if (isBurrowed()) {
            burrowState.stop();
            // earth heaving up along its path, and a faint violet glow from the shards
            BlockPos floor = BlockPos.containing(getX(), getY() + 0.6, getZ());
            BlockState state = level().getBlockState(floor);
            if (!state.isAir() && random.nextInt(2) == 0) {
                level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), getX() + (random.nextDouble() - 0.5) * 0.9,
                        floor.getY() + 1.05, getZ() + (random.nextDouble() - 0.5) * 0.9, 0, 0.15, 0);
            }
            if (random.nextInt(4) == 0) {
                level().addParticle(VIOLET, getX(), floor.getY() + 1.2, getZ(), 0, 0.02, 0);
            }
        }
        if (emergeState.isStarted() && tickCount - emergeAnimTick > EMERGE_LENGTH) {
            emergeState.stop();
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case EVENT_ATTACK -> {
                attackAnimTick = tickCount;
                attackState.start(tickCount);
            }
            case EVENT_LEAP -> {
                leapAnimTick = tickCount;
                leapState.start(tickCount);
            }
            case EVENT_BURROW -> {
                diveAnimTick = tickCount;
                burrowState.start(tickCount);
            }
            case EVENT_EMERGE -> {
                emergeAnimTick = tickCount;
                emergeState.start(tickCount);
            }
            default -> super.handleEntityEvent(id);
        }
    }

    private double reachSqr(LivingEntity target) {
        double r = getBbWidth() * 1.6 + 0.6;
        return r * r + target.getBbWidth();
    }

    // ------------------------------------------------------------------ burrowing

    private boolean diggable(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        return state.isSolidRender(level(), pos) && state.getDestroySpeed(level(), pos) >= 0 && level().getBlockEntity(pos) == null;
    }

    private boolean shouldDive() {
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || burrowCooldown > 0 || isActing() || !onGround() || isInWater()
                || CaveDweller.preyOutside(this)) {
            return false;
        }
        double distance = distanceToSqr(target);
        return distance > 8.0 * 8.0 && distance < 48.0 * 48.0 && diggable(blockPosition().below());
    }

    private void startDive() {
        diveTicks = DIVE_LENGTH;
        diveAnimTick = tickCount;
        getNavigation().stop();
        level().broadcastEntityEvent(this, EVENT_BURROW);
        playSound(SoundEvents.ROOTED_DIRT_BREAK, 1.4F, 0.6F);
    }

    private void goUnder() {
        entityData.set(BURROWED, true);
        noPhysics = true;
        setNoGravity(true);
        burrowTicks = 0;
        setPos(getX(), Math.floor(getY()) - 1.05, getZ());
        spray(blockPosition().above(), 20);
        playSound(SoundEvents.GRAVEL_BREAK, 1.5F, 0.6F);
    }

    /** Under the floor: heads for the prey (staying under the floor it walks on), then bursts out next to it. */
    private void tickBurrowed() {
        burrowTicks++;
        setDeltaMovement(Vec3.ZERO);
        getNavigation().stop();
        getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0.0); // it moves itself, nothing else does
        setZza(0.0F);
        setXxa(0.0F);
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || CaveDweller.preyOutside(this)) {
            if (burrowTicks > 40) {
                tryEmerge(position(), true);
            }
            return;
        }
        Vec3 to = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ());
        double horizontal = to.length();
        double wantedY = Math.floor(target.getY() + 0.01) - 1.05;
        double dy = Mth.clamp(wantedY - getY(), -0.25, 0.25);
        if (horizontal > 0.01) {
            Vec3 step = to.scale(Math.min(SWIM_SPEED, horizontal) / horizontal);
            setYRot((float) (Mth.atan2(to.z, to.x) * 180.0 / Math.PI) - 90.0F);
            yBodyRot = getYRot();
            yHeadRot = getYRot();
            double ny = Math.max(level().getMinBuildHeight() + 1, getY() + dy);
            setPos(getX() + step.x, ny, getZ() + step.z);
        }
        if (burrowTicks % 8 == 0) {
            level().playSound(null, getX(), getY() + 1.0, getZ(), SoundEvents.ROOTED_DIRT_HIT, SoundSource.HOSTILE, 0.9F, 0.6F + random.nextFloat() * 0.2F);
        }
        if (burrowTicks % 3 == 0) {
            spray(BlockPos.containing(getX(), getY() + 0.6, getZ()), 3);
        }
        if ((horizontal < 3.5 && Math.abs(target.getY() - getY() - 1.05) < 3.0) || burrowTicks > 240) {
            tryEmerge(target.position(), burrowTicks > 240);
        }
    }

    /** Finds a free spot near 'near' to burst out of the floor. With 'force', anywhere free around itself. */
    private void tryEmerge(Vec3 near, boolean force) {
        BlockPos center = BlockPos.containing(getX(), getY() + 1.05, getZ());
        for (int r = 0; r <= 3; r++) {
            for (int attempt = 0; attempt < (r == 0 ? 1 : 10); attempt++) {
                int x = center.getX() + (r == 0 ? 0 : random.nextInt(2 * r + 1) - r);
                int z = center.getZ() + (r == 0 ? 0 : random.nextInt(2 * r + 1) - r);
                for (int dy = -2; dy <= 2; dy++) {
                    BlockPos pos = new BlockPos(x, center.getY() + dy, z);
                    AABB box = getType().getDimensions().scale(isMini() ? 0.5F : 1.0F).makeBoundingBox(x + 0.5, pos.getY(), z + 0.5);
                    if (level().getBlockState(pos.below()).isFaceSturdy(level(), pos.below(), Direction.UP)
                            && level().noCollision(this, box) && !level().containsAnyLiquid(box)
                            && !CaveDweller.underOpenSky(level(), pos)) {
                        emergeAt(x + 0.5, pos.getY(), z + 0.5);
                        return;
                    }
                }
            }
        }
        if (force && burrowTicks > 400) {
            discard(); // lost in the rock: it never comes back up
        }
    }

    private void emergeAt(double x, double y, double z) {
        entityData.set(BURROWED, false);
        noPhysics = false;
        setNoGravity(false);
        setPos(x, y, z);
        burrowCooldown = 160 + random.nextInt(80);
        emergeTicks = EMERGE_LENGTH;
        emergeAnimTick = tickCount;
        level().broadcastEntityEvent(this, EVENT_EMERGE);
        spray(blockPosition().below(), 40);
        playSound(SoundEvents.ROOTED_DIRT_BREAK, 1.8F, 0.5F);
        playSound(SoundEvents.RAVAGER_ROAR, 0.6F, 1.8F);
    }

    private void spray(BlockPos pos, int count) {
        if (level() instanceof ServerLevel server) {
            BlockState state = server.getBlockState(pos);
            if (!state.isAir()) {
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), getX(), pos.getY() + 1.0, getZ(), count,
                        getBbWidth() * 0.4, 0.1, getBbWidth() * 0.4, 0.15);
            }
        }
    }

    // ------------------------------------------------------------------ surprise leap

    private void startLeap() {
        leapTicks = LEAP_LENGTH;
        leapHit = false;
        leapAnimTick = tickCount;
        leapCooldown = 80 + random.nextInt(40);
        getNavigation().stop();
        level().broadcastEntityEvent(this, EVENT_LEAP);
        playSound(SoundEvents.RAVAGER_STUNNED, 0.8F, 1.6F);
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
                double speed = Math.max(0.5, Math.min(1.5, horizontal / 4.5));
                setDeltaMovement(to.x / horizontal * speed, 0.48 + Math.min(0.2, Math.max(0.0, to.y) * 0.08), to.z / horizontal * speed);
                hasImpulse = true;
                setYRot((float) (Math.atan2(to.z, to.x) * 180.0 / Math.PI) - 90.0F);
                yBodyRot = getYRot();
            }
        }
        if (!leapHit && target != null && target.isAlive() && getBoundingBox().inflate(0.5).intersects(target.getBoundingBox())) {
            leapHit = true;
            if (target.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.6F)) {
                Vec3 push = getDeltaMovement().multiply(1, 0, 1).normalize();
                target.push(push.x * 0.6, 0.25, push.z * 0.6);
                target.hurtMarked = true;
                playSound(SoundEvents.FOX_BITE, 1.3F, 0.5F);
            }
        }
    }

    // ------------------------------------------------------------------ death: it splits

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (isMini() || !(level() instanceof ServerLevel server) || !isDeadOrDying()) {
            return;
        }
        int count = 1 + random.nextInt(2);
        LivingEntity killer = source.getEntity() instanceof LivingEntity l ? l : getKillCredit();
        for (int i = 0; i < count; i++) {
            BehemothBurrower mini = ModEntities.BEHEMOTH_BURROWER.get().create(server);
            if (mini == null) {
                continue;
            }
            mini.makeMini();
            mini.moveTo(getX() + (random.nextDouble() - 0.5), getY() + 0.2, getZ() + (random.nextDouble() - 0.5), random.nextFloat() * 360.0F, 0.0F);
            if (getPersistentData().contains(BehemothSpawner.TAG_MOON)) {
                mini.getPersistentData().putLong(BehemothSpawner.TAG_MOON, getPersistentData().getLong(BehemothSpawner.TAG_MOON));
            }
            if (isPersistenceRequired()) {
                mini.setPersistenceRequired();
            }
            mini.setDeltaMovement((random.nextDouble() - 0.5) * 0.4, 0.35, (random.nextDouble() - 0.5) * 0.4);
            if (killer != null && !(killer instanceof Player p && (p.isCreative() || p.isSpectator()))) {
                mini.setTarget(killer);
            }
            server.addFreshEntity(mini);
        }
        server.sendParticles(VIOLET, getX(), getY() + 0.5, getZ(), 20, 0.5, 0.3, 0.5, 0.0);
    }

    // ------------------------------------------------------------------ misc

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isBurrowed() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false; // under the rock
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean isPickable() {
        return !isBurrowed() && super.isPickable();
    }

    @Override
    public boolean isPushable() {
        return !isBurrowed() && super.isPushable();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return super.causeFallDamage(Math.max(0.0F, distance - 4.0F), multiplier, source);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            playSound(SoundEvents.FOX_BITE, 1.1F, isMini() ? 1.2F : 0.6F);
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
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Mini", isMini());
        tag.putBoolean("Burrowed", isBurrowed());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getBoolean("Mini")) {
            entityData.set(MINI, true);
            xpReward = 3;
            refreshDimensions();
        }
        if (tag.getBoolean("Burrowed")) {
            entityData.set(BURROWED, true);
            noPhysics = true;
            setNoGravity(true);
        }
    }

    @Override
    public float getVoicePitch() {
        return (isMini() ? 1.5F : 0.7F) + random.nextFloat() * 0.1F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isBurrowed() ? null : SoundEvents.SILVERFISH_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SILVERFISH_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.DEEPSLATE_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SILVERFISH_STEP, 0.6F, isMini() ? 1.3F : 0.6F);
    }

    // ------------------------------------------------------------------ goals

    private class ClawGoal extends MeleeAttackGoal {

        ClawGoal() {
            super(BehemothBurrower.this, 1.2, true);
        }

        @Override
        public boolean canUse() {
            return !isBurrowed() && diveTicks <= 0 && leapTicks <= 0 && emergeTicks <= 0 && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !isBurrowed() && diveTicks <= 0 && leapTicks <= 0 && emergeTicks <= 0 && super.canContinueToUse();
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity enemy, double distanceSqr) {
            if (distanceSqr <= reachSqr(enemy) && isTimeToAttack() && attackTicks <= 0) {
                resetAttackCooldown();
                attackTicks = ATTACK_LENGTH;
                attackAnimTick = tickCount;
                level().broadcastEntityEvent(BehemothBurrower.this, EVENT_ATTACK);
            }
        }
    }

    /** The surprise leap: a prey that comes within 3 to 7 blocks gets pounced on. */
    private class PounceGoal extends Goal {

        PounceGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive() || leapCooldown > 0 || !onGround() || isActing() || CaveDweller.preyOutside(BehemothBurrower.this)) {
                return false;
            }
            double distance = distanceToSqr(target);
            return distance > 3.0 * 3.0 && distance < 7.0 * 7.0 && hasLineOfSight(target) && random.nextInt(4) == 0;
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
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }
}
