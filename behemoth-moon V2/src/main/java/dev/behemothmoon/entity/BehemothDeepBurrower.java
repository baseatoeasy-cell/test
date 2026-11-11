package dev.behemothmoon.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * The Deep Burrower: a massive knuckle-walking brute of the deep caves.
 * <ul>
 *     <li>Heavy double-fist hammer; its blows can leave Mining Fatigue.</li>
 *     <li>Devastating leap: it crouches, jumps onto its prey and crashes down, hurting and throwing everything around.</li>
 *     <li>Tears through the rock to reach its prey when there is no way through (mobGriefing; never containers,
 *     block entities, obsidian or bedrock; the blocks drop as items).</li>
 *     <li>A cave dweller: crumbles in sunlight, never leaves the caves ({@link CaveDweller}).</li>
 * </ul>
 * Animation timings match tools/mobs/deep_burrower.py (ATTACK impact 0.5 s, LEAP take-off 0.6 s).
 */
public class BehemothDeepBurrower extends Monster implements BehemothCreature, CaveDweller {

    private static final byte EVENT_ATTACK = 84;
    private static final byte EVENT_LEAP = 85;
    private static final byte EVENT_DIG = 86;
    private static final int ATTACK_LENGTH = 20;
    private static final int ATTACK_IMPACT = 10;
    private static final int LEAP_TAKEOFF = 12;
    private static final int LEAP_MAX = 60;
    private static final int DIG_LENGTH = 16;
    private static final double SLAM_RADIUS = 4.5;
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.7F, 0.25F, 0.98F), 1.8F);

    public final AnimationState idleState = new AnimationState();
    public final AnimationState attackState = new AnimationState();
    public final AnimationState leapState = new AnimationState();
    public final AnimationState digState = new AnimationState();

    /** Created in registerGoals (called by the Mob constructor, before field initialisers run). */
    @Nullable
    private StayInCaveGoal stayInCave;
    private int attackTicks;
    private int leapTicks;
    private boolean airborne;
    private int leapCooldown = 80;
    private int digTicks;
    private int digCooldown;
    private int stuckTicks;
    private double lastDistance = Double.MAX_VALUE;
    private int attackAnimTick = -100;
    private int leapAnimTick = -100;
    private int digAnimTick = -100;

    public BehemothDeepBurrower(EntityType<? extends BehemothDeepBurrower> type, Level level) {
        super(type, level);
        this.xpReward = 40;
        this.setMaxUpStep(1.1F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 125.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.2)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        stayInCave = new StayInCaveGoal(this);
        this.goalSelector.addGoal(1, stayInCave);
        this.goalSelector.addGoal(2, new SlamLeapGoal());
        this.goalSelector.addGoal(3, new HammerGoal());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, null));
    }

    /**
     * Natural spawns (outside the Behemoth Moon): deep (below the configured Y), dark, under the rock, in an ordinary
     * cave of the Overworld (never in the blacklisted cave biomes of other mods).
     */
    public static boolean checkNaturalSpawn(EntityType<BehemothDeepBurrower> type, ServerLevelAccessor level, MobSpawnType reason,
                                            BlockPos pos, net.minecraft.util.RandomSource random) {
        if (reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION) {
            if (!dev.behemothmoon.config.BMConfig.getB(dev.behemothmoon.config.BMConfig.DEEP_BURROWER_NATURAL)
                    || pos.getY() > dev.behemothmoon.config.BMConfig.getI(dev.behemothmoon.config.BMConfig.DEEP_BURROWER_MAX_Y)
                    || level.canSeeSky(pos)
                    || level.getLevel().dimension() != Level.OVERWORLD
                    || random.nextDouble() >= dev.behemothmoon.config.BMConfig.getD(dev.behemothmoon.config.BMConfig.DEEP_BURROWER_NATURAL_CHANCE)
                    || blacklisted(level.getBiome(pos))) {
                return false;
            }
        }
        return level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL
                && Monster.isDarkEnoughToSpawn(level, pos, random)
                && checkMobSpawnRules(type, level, reason, pos, random);
    }

    private static boolean blacklisted(net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome) {
        java.util.Optional<net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome>> key = biome.unwrapKey();
        for (String entry : dev.behemothmoon.config.BMConfig.get(dev.behemothmoon.config.BMConfig.DEEP_BURROWER_BIOME_BLACKLIST)) {
            String e = entry.trim();
            if (e.startsWith("#")) {
                net.minecraft.resources.ResourceLocation tag = net.minecraft.resources.ResourceLocation.tryParse(e.substring(1));
                if (tag != null && biome.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BIOME, tag))) {
                    return true;
                }
            } else if (key.isPresent()) {
                net.minecraft.resources.ResourceLocation id = key.get().location();
                if (e.endsWith(":*") ? id.getNamespace().equals(e.substring(0, e.length() - 2)) : id.toString().equals(e)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isActing() {
        return attackTicks > 0 || leapTicks > 0;
    }

    // ------------------------------------------------------------------ ticking

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            idleState.startIfStopped(tickCount);
            if (attackState.isStarted() && tickCount - attackAnimTick > ATTACK_LENGTH) {
                attackState.stop();
            }
            if (leapState.isStarted() && tickCount - leapAnimTick > 32) {
                leapState.stop();
            }
            if (digState.isStarted() && tickCount - digAnimTick > DIG_LENGTH) {
                digState.stop();
            }
            return;
        }
        if (CaveDweller.burnsInDaylight(this) || (stayInCave != null && stayInCave.tickWatch())) {
            return;
        }
        if (leapCooldown > 0) {
            leapCooldown--;
        }
        if (digCooldown > 0) {
            digCooldown--;
        }
        if (attackTicks > 0) {
            attackTicks--;
            if (attackTicks == ATTACK_LENGTH - ATTACK_IMPACT) {
                LivingEntity target = getTarget();
                if (target != null && target.isAlive() && distanceToSqr(target) <= reachSqr(target) * 1.3) {
                    doHurtTarget(target);
                }
                if (level() instanceof ServerLevel server) {
                    BlockState floor = server.getBlockState(blockPosition().below());
                    if (!floor.isAir()) {
                        Vec3 front = position().add(getLookAngle().multiply(1.6, 0, 1.6));
                        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), front.x, getY() + 0.1, front.z, 25, 0.6, 0.1, 0.6, 0.2);
                    }
                }
            }
        }
        if (leapTicks > 0) {
            leapTicks--;
            tickLeap();
        }
        if (digTicks > 0) {
            digTicks--;
            if (digTicks == DIG_LENGTH - 5 || digTicks == DIG_LENGTH - 11) {
                digTowardTarget();
            }
        } else if (tickCount % 20 == 0) {
            checkStuck();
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
            case EVENT_DIG -> {
                digAnimTick = tickCount;
                digState.start(tickCount);
            }
            default -> super.handleEntityEvent(id);
        }
    }

    private double reachSqr(LivingEntity target) {
        double r = getBbWidth() * 1.1 + 0.8;
        return r * r + target.getBbWidth();
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.5F, 0.5F);
            if (target instanceof LivingEntity living && random.nextFloat() < 0.5F) {
                living.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 1), this); // Mining Fatigue II, 10 s
            }
        }
        return hit;
    }

    // ------------------------------------------------------------------ tearing through the rock

    /** Every second: is it getting closer to its prey? If not, and there is no path, it digs. */
    private void checkStuck() {
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || isActing() || CaveDweller.preyOutside(this)) {
            stuckTicks = 0;
            lastDistance = Double.MAX_VALUE;
            return;
        }
        double distance = distanceTo(target);
        Path path = getNavigation().getPath();
        boolean noWay = path == null || !path.canReach() || horizontalCollision;
        if (distance > 2.5 && distance < 48.0 && distance > lastDistance - 0.5 && noWay) {
            stuckTicks += 20;
        } else {
            stuckTicks = Math.max(0, stuckTicks - 20);
        }
        lastDistance = distance;
        if (stuckTicks >= 40 && digCooldown <= 0) {
            digTicks = DIG_LENGTH;
            digAnimTick = tickCount;
            digCooldown = 4;
            level().broadcastEntityEvent(this, EVENT_DIG);
            getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
    }

    private boolean canBreak(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        if (state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        float hardness = state.getDestroySpeed(level(), pos);
        return hardness >= 0.0F && hardness < 50.0F                       // not obsidian, bedrock, reinforced deepslate...
                && level().getBlockEntity(pos) == null                     // never chests, furnaces, machines...
                && !state.is(BlockTags.WITHER_IMMUNE) && !state.is(BlockTags.DRAGON_IMMUNE)
                && state.canEntityDestroy(level(), pos, this)
                && ForgeEventFactory.onEntityDestroyBlock(this, pos, state);
    }

    /** Breaks the rock in front of it, towards its prey (and up or down if the prey is higher or lower). */
    private void digTowardTarget() {
        LivingEntity target = getTarget();
        if (target == null || !(level() instanceof ServerLevel server) || !dev.behemothmoon.config.BMConfig.getB(dev.behemothmoon.config.BMConfig.DEEP_BURROWER_DIGS)
                || !ForgeEventFactory.getMobGriefingEvent(server, this)) {
            return;
        }
        Vec3 to = target.position().subtract(position());
        Vec3 flat = new Vec3(to.x, 0, to.z);
        if (flat.lengthSqr() < 1.0E-4) {
            flat = getLookAngle().multiply(1, 0, 1);
        }
        flat = flat.normalize();
        Vec3 side = new Vec3(-flat.z, 0, flat.x);
        Vec3 front = position().add(flat.scale(getBbWidth() * 0.5 + 0.7));
        int baseY = Mth.floor(getY());
        int top = Mth.ceil(getY() + getBbHeight()) - 1;
        if (to.y > 1.5) {
            top++;
        }
        int bottom = to.y < -1.5 ? baseY - 1 : baseY;
        List<BlockPos> blocks = new ArrayList<>();
        for (double lateral : new double[]{-0.75, 0.0, 0.75}) {
            Vec3 column = front.add(side.scale(lateral));
            for (int y = bottom; y <= top; y++) {
                BlockPos pos = BlockPos.containing(column.x, y, column.z);
                if (!blocks.contains(pos)) {
                    blocks.add(pos);
                }
            }
        }
        if (to.y > 1.5) {
            blocks.add(BlockPos.containing(getX(), top + 1, getZ())); // climbing: open the ceiling too
        }
        boolean broke = false;
        for (BlockPos pos : blocks) {
            if (canBreak(pos)) {
                server.destroyBlock(pos, true, this);
                broke = true;
            }
        }
        if (broke) {
            playSound(SoundEvents.DEEPSLATE_BREAK, 1.6F, 0.6F);
            server.sendParticles(VIOLET, front.x, getY() + 1.0, front.z, 10, 0.6, 0.6, 0.6, 0.0);
            stuckTicks = 20; // keep digging next time if still stuck
        }
        getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.0);
    }

    // ------------------------------------------------------------------ devastating leap

    private void startLeap() {
        leapTicks = LEAP_MAX;
        airborne = false;
        leapAnimTick = tickCount;
        leapCooldown = 160 + random.nextInt(60);
        getNavigation().stop();
        level().broadcastEntityEvent(this, EVENT_LEAP);
        playSound(SoundEvents.RAVAGER_ROAR, 1.6F, 0.6F);
    }

    private void tickLeap() {
        LivingEntity target = getTarget();
        int elapsed = LEAP_MAX - leapTicks;
        if (elapsed < LEAP_TAKEOFF) {
            getNavigation().stop();
            if (target != null) {
                getLookControl().setLookAt(target, 60.0F, 30.0F);
            }
            return;
        }
        if (elapsed == LEAP_TAKEOFF) {
            if (target != null) {
                Vec3 to = target.position().subtract(position());
                double horizontal = Math.sqrt(to.x * to.x + to.z * to.z);
                if (horizontal > 0.1) {
                    double speed = Math.min(1.3, horizontal / 9.0);
                    setDeltaMovement(to.x / horizontal * speed, 0.62 + Math.min(0.25, Math.max(0.0, to.y) * 0.08), to.z / horizontal * speed);
                    setYRot((float) (Math.atan2(to.z, to.x) * 180.0 / Math.PI) - 90.0F);
                    yBodyRot = getYRot();
                }
            } else {
                setDeltaMovement(getDeltaMovement().add(0, 0.6, 0));
            }
            hasImpulse = true;
            airborne = true;
            playSound(SoundEvents.RAVAGER_STEP, 2.0F, 0.5F);
            return;
        }
        if (airborne && elapsed > LEAP_TAKEOFF + 3 && (onGround() || isInWater())) {
            airborne = false;
            slam();
            leapTicks = Math.min(leapTicks, 6); // recovery
        }
        if (leapTicks == 1 && airborne) {
            airborne = false;
        }
    }

    /** Crash down: everything within 4.5 blocks is hurt (less at the edge) and thrown away. */
    private void slam() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.2F;
        for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SLAM_RADIUS, 2.0, SLAM_RADIUS),
                e -> e != this && e.isAlive() && !(e instanceof BehemothCreature))) {
            double distance = victim.distanceTo(this);
            if (distance > SLAM_RADIUS + getBbWidth() * 0.5) {
                continue;
            }
            float falloff = (float) Mth.clamp(1.0 - distance / (SLAM_RADIUS + 1.5), 0.35, 1.0);
            if (victim.hurt(damageSources().mobAttack(this), damage * falloff)) {
                Vec3 away = victim.position().subtract(position()).multiply(1, 0, 1);
                away = away.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 0) : away.normalize();
                double strength = 1.4 * (1.0 - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                victim.push(away.x * strength, 0.55 * strength + 0.1, away.z * strength);
                victim.hurtMarked = true;
            }
        }
        BlockState floor = server.getBlockState(blockPosition().below());
        if (floor.isAir()) {
            floor = net.minecraft.world.level.block.Blocks.DEEPSLATE.defaultBlockState();
        }
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK, floor);
        for (int ring = 1; ring <= 3; ring++) {
            double r = ring * 1.5;
            for (int i = 0; i < 18 * ring; i++) {
                double a = Math.PI * 2.0 * i / (18 * ring);
                server.sendParticles(dust, getX() + Math.cos(a) * r, getY() + 0.1, getZ() + Math.sin(a) * r, 2, 0.1, 0.05, 0.1, 0.15);
            }
        }
        server.sendParticles(VIOLET, getX(), getY() + 0.3, getZ(), 40, SLAM_RADIUS * 0.5, 0.2, SLAM_RADIUS * 0.5, 0.0);
        server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.3, getZ(), 4, 1.5, 0.2, 1.5, 0.0);
        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.4F, 0.55F);
        server.playSound(null, getX(), getY(), getZ(), SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
    }

    // ------------------------------------------------------------------ misc

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_FALL)) {
            return false;
        }
        return super.hurt(source, amount);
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
        return 0.45F + random.nextFloat() * 0.1F;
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
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.RAVAGER_STEP, 0.8F, 0.6F);
    }

    // ------------------------------------------------------------------ goals

    private class HammerGoal extends MeleeAttackGoal {

        HammerGoal() {
            super(BehemothDeepBurrower.this, 1.15, true);
        }

        @Override
        public boolean canUse() {
            return leapTicks <= 0 && digTicks <= 0 && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return leapTicks <= 0 && super.canContinueToUse();
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity enemy, double distanceSqr) {
            if (distanceSqr <= reachSqr(enemy) && isTimeToAttack() && attackTicks <= 0) {
                resetAttackCooldown();
                attackTicks = ATTACK_LENGTH;
                attackAnimTick = tickCount;
                level().broadcastEntityEvent(BehemothDeepBurrower.this, EVENT_ATTACK);
                playSound(SoundEvents.RAVAGER_ATTACK, 1.4F, 0.6F);
            }
        }
    }

    private class SlamLeapGoal extends Goal {

        SlamLeapGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive() || leapCooldown > 0 || !onGround() || isActing() || digTicks > 0
                    || CaveDweller.preyOutside(BehemothDeepBurrower.this)) {
                return false;
            }
            double distance = distanceToSqr(target);
            return distance > 5.0 * 5.0 && distance < 14.0 * 14.0 && hasLineOfSight(target) && random.nextInt(3) == 0;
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
