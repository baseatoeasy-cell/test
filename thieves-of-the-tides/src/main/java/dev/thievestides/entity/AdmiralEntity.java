package dev.thievestides.entity;

import dev.thievestides.Grudge;
import dev.thievestides.ThievesTides;
import dev.thievestides.client.AdmiralAnims;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * The Admiral, "the Mad Dog" (le Chien fou): the Navy's most feared officer, who cut off Copix's arm. He takes pleasure
 * in hunting, arresting and killing pirates. About 4.5 blocks tall (tools/blender/admiral_model.py, drawn by
 * client/AdmiralRenderer), an ivory coat on his shoulders, a cigar always in his mouth, and his sword of fire.
 *
 * On patrol he walks a heavy, sure step. When he spots a pirate (a pirate, the Lord of the Seas, an outlaw of the Navy,
 * or whoever strikes him) he turns square to him drawing his sword, which catches fire from the guard to the point, and
 * closes in fast. His blows start from firm footing and chain with short recoveries, but each has a wind-up to read:
 * <ul>
 * <li>the Mad Dog's Fangs: a cleave from high on his right, a rising backhand, a horizontal sweep with a long step in,
 * chained;</li>
 * <li>the Lava Bite: he sinks low, the blade glowing hotter, then hurls himself forward into a thrust, fire left on the
 * ground behind him;</li>
 * <li>the Flame Tide: the sword raised in both hands, brought down into the ground: a line of fire geysers runs out
 * ahead of him;</li>
 * <li>the Inferno Circle: a whole turn, the blade flat, a ring of fire spreading round him (when he is surrounded, or
 * struck from behind).</li>
 * </ul>
 * His fire sets no block alight (AdmiralFireEntity). He never hurts the Navy. After ten quiet seconds he sheathes his
 * sword. No natural spawn yet: his fortress will come; egg and /tides admiral.
 *
 * Synced: whether the sword is out, the one-shot action playing (AdmiralAnims' numbers) and when it began.
 */
public class AdmiralEntity extends PathfinderMob {
    public static final int TURN_DRAW = AdmiralAnims.TURN_DRAW, SHEATHE = AdmiralAnims.SHEATHE, CLEAVE = AdmiralAnims.CLEAVE,
            BACKHAND = AdmiralAnims.BACKHAND, SWEEP = AdmiralAnims.SWEEP, LAVA_BITE = AdmiralAnims.LAVA_BITE,
            FLAME_TIDE = AdmiralAnims.FLAME_TIDE, INFERNO = AdmiralAnims.INFERNO;
    /** The Mad Dog's Fangs: each blow starts where the one before ended. */
    private static final int[] FANGS = {CLEAVE, BACKHAND, SWEEP};
    /** The tick the sword leaves the scabbard (and catches fire) when drawing, and goes back in when sheathing. */
    public static final int DRAWN_AT = 10, SHEATHED_AT = 15;
    public static final int DEATH_TICKS = 60;
    /** The Flame Tide's geysers: how many, from how far, how far apart. */
    public static final int GEYSERS = 9;
    public static final double GEYSER_FROM = 2.2, GEYSER_STEP = 1.1;

    private static final EntityDataAccessor<Boolean> DRAWN = SynchedEntityData.defineId(AdmiralEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(AdmiralEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION_START = SynchedEntityData.defineId(AdmiralEntity.class, EntityDataSerializers.INT);

    private final ServerBossEvent bossEvent = new ServerBossEvent(Component.translatable("entity.thieves_tides.admiral"),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
    /** For testing his looks: he picks no fights (he still answers blows). */
    private boolean calm;
    private int idleTicks, recover, chainStep;
    private int cdBite, cdTide, cdInferno;
    /** The Lava Bite's rush (blocks a tick, along its heading) and the Flame Tide's line (where it starts, which way). */
    private double biteStep;
    private float biteYaw;
    private Vec3 tideFrom;
    private float tideYaw;
    /** Client only: the coat's swing (AdmiralModel keeps its state here). */
    public Object cloth;
    /** Client: the blade's points in the world (guard to point, x y z) and the cigar's tip, set by the renderer each frame. */
    public double[] blade, cigar;

    public AdmiralEntity(EntityType<? extends AdmiralEntity> type, Level level) {
        super(type, level);
        setMaxUpStep(1.3F);
        xpReward = 450;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1300.0)
                .add(Attributes.ATTACK_DAMAGE, 40.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.4)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, 14.0)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DRAWN, false);
        entityData.define(ACTION, -1);
        entityData.define(ACTION_START, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FightGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.55));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 20.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        // whoever strikes him (never the Navy's own), then the pirates, the Lord, the Navy's outlaws
        targetSelector.addGoal(1, new HurtByTargetGoal(this, NavyEntity.class, AdmiralEntity.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, PirateEntity.class, 10, true, false, e -> !calm));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, SeaLordEntity.class, 10, true, false, e -> !calm));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                e -> !calm && e instanceof Player p && !p.isCreative() && !p.isSpectator() && outlaw(p)));
    }

    private static boolean outlaw(Player p) {
        return dev.thievestides.Standing.rank(p) == dev.thievestides.Standing.Rank.OUTLAW;
    }

    // ------------------------------------------------------------------ state

    public boolean drawn() {
        return entityData.get(DRAWN);
    }

    public int action() {
        return entityData.get(ACTION);
    }

    public int actionStart() {
        return entityData.get(ACTION_START);
    }

    /** Ticks since the current action began (with the partial tick, for the model). */
    public float actionTime(float partial) {
        return (float) (level().getGameTime() - entityData.get(ACTION_START)) + partial;
    }

    public void setCalm(boolean calm) {
        this.calm = calm;
        if (calm) setTarget(null);
    }

    public boolean calm() {
        return calm;
    }

    /** Starts a one-shot action (also /tides admiral anim). */
    public void play(int action) {
        if (action == TURN_DRAW) entityData.set(DRAWN, true);
        if (action == SHEATHE) entityData.set(DRAWN, false);
        entityData.set(ACTION, action);
        entityData.set(ACTION_START, (int) level().getGameTime());
    }

    /** The film of the CI (AutoShot, the game paused): the sword out at once, without the draw. */
    public void setDrawnForFilm(boolean drawn) {
        entityData.set(DRAWN, drawn);
    }

    /** Whether the sword is in his hand now (the drawn flag, and the moment of the draw or the sheathing). */
    public boolean swordInHand(float partial) {
        int a = action();
        float at = a >= 0 ? actionTime(partial) : 0.0F;
        if (a == TURN_DRAW) return at >= DRAWN_AT;
        if (a == SHEATHE) return at < SHEATHED_AT;
        return drawn();
    }

    /**
     * How fiercely the blade burns (0 sheathed, 1 drawn, more in the wind-ups of the fire moves): the renderer's flames
     * and the glow follow it.
     */
    public float fury(float partial) {
        if (!swordInHand(partial) || deathTime > 0) return deathTime > 0 ? Math.max(0.0F, 1.0F - deathTime / 30.0F) : 0.0F;
        int a = action();
        float at = a >= 0 ? actionTime(partial) : 0.0F;
        if (a == TURN_DRAW) return Mth.clamp((at - DRAWN_AT) / 6.0F, 0.15F, 1.0F);
        if (a == LAVA_BITE) return 1.0F + 0.9F * ramp(at, 2, 11, 17);
        if (a == FLAME_TIDE) return 1.0F + 1.1F * ramp(at, 5, 14, 20);
        if (a == INFERNO) return 1.0F + 0.8F * ramp(at, 4, 9, 18);
        if (a == SWEEP || a == CLEAVE || a == BACKHAND) return 1.15F;
        return 1.0F;
    }

    /** 0 before `from`, up to 1 at `full`, held, back to 0 by `end`. */
    private static float ramp(float t, float from, float full, float end) {
        if (t <= from || t >= end) return 0.0F;
        if (t < full) return (t - from) / (full - from);
        return 1.0F - (t - full) / (end - full);
    }

    // ------------------------------------------------------------------ life

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            fireEffects();
            return;
        }
        if (cdBite > 0) cdBite--;
        if (cdTide > 0) cdTide--;
        if (cdInferno > 0) cdInferno--;
        int a = action();
        if (a >= 0) {
            int t = (int) actionTime(0.0F);
            LivingEntity foe = getTarget();
            // square to his foe until the blow (the rush keeps its heading; the turn of the circle is his own)
            if (foe != null && t < hitTick(a) && a != INFERNO && !(a == LAVA_BITE && t >= 11)) turnTo(foe, a == TURN_DRAW ? 14.0F : 22.0F);
            act(a, t, foe);
            if (action() == a && t >= endTick(a)) endAction(a, foe);
        }
        if (recover > 0) recover--;
        if (getTarget() == null && drawn() && action() < 0) {
            if (++idleTicks > 200) play(SHEATHE);
        } else {
            idleTicks = 0;
        }
        bossEvent.setProgress(getHealth() / getMaxHealth());
    }

    /** The tick a move's blow lands (the turn to the foe stops there). */
    private static int hitTick(int a) {
        if (a == TURN_DRAW) return 12;
        if (a == CLEAVE) return 13;
        if (a == BACKHAND) return 7;
        if (a == SWEEP) return 8;
        if (a == LAVA_BITE) return 15;
        if (a == FLAME_TIDE) return 16;
        if (a == INFERNO) return 12;
        return 0;
    }

    /** When a move hands over: the Fangs on their follow-through (to the next blow), the rest at their end. */
    private static int endTick(int a) {
        if (a == CLEAVE) return 22;
        if (a == BACKHAND) return 10;
        if (a == SWEEP) return 20;
        return AdmiralAnims.LENGTH[a];
    }

    private void act(int a, int t, @Nullable LivingEntity foe) {
        double dist = foe == null ? 99.0 : distanceTo(foe);
        ServerLevel server = level() instanceof ServerLevel s ? s : null;
        if (a == TURN_DRAW) {
            if (t == DRAWN_AT) {
                playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.3F, 0.6F);
                playSound(SoundEvents.FIRECHARGE_USE, 1.4F, 0.6F);
                playSound(SoundEvents.BLAZE_SHOOT, 0.8F, 0.5F);
                if (foe instanceof ServerPlayer sp) Grudge.award(sp, "admiral_seen");
                if (server != null) for (ServerPlayer p : server.players()) if (p.distanceToSqr(this) < 24 * 24) Grudge.award(p, "admiral_seen");
            }
        }
        if (a == SHEATHE && t == SHEATHED_AT) {
            playSound(SoundEvents.FIRE_EXTINGUISH, 1.0F, 0.7F);
            playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.2F, 0.6F);
        }
        // the Fangs: each blow with its swish and its fire, stepping in as he cuts
        if (a == CLEAVE || a == BACKHAND || a == SWEEP) {
            int hit = hitTick(a);
            if (t == hit - 3) {
                playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, 0.5F);
                playSound(SoundEvents.FIRECHARGE_USE, 0.8F, 1.1F);
            }
            if (a == CLEAVE && t >= 11 && t < 14) step(0.55 / 3);
            if (a == BACKHAND && t >= 4 && t < 7) step(0.3 / 3);
            if (a == SWEEP && t >= 5 && t < 8) step(0.7 / 3);
            if (t < hit && foe != null && dist > 4.0) step(0.14);
            if (t == hit) {
                if (a == CLEAVE) strikeArc(5.0, 0.35, 1.0F, 1.2, 3);
                if (a == BACKHAND) strikeArc(4.8, 0.3, 0.85F, 1.0, 3);
                if (a == SWEEP) strikeArc(5.4, -0.1, 1.2F, 1.8, 4);
            }
        }
        if (a == LAVA_BITE) {
            if (t == 2) {
                playSound(SoundEvents.BLAZE_AMBIENT, 1.4F, 0.5F);
                playSound(SoundEvents.FIRE_AMBIENT, 1.5F, 0.6F);
            }
            if (t == 11) {
                // he sets off: as far as his prey (stopping short of him), five blocks or so
                biteYaw = yBodyRot;
                double d = foe == null ? 5.0 : dist - (foe.getBbWidth() * 0.5 + 2.2);
                biteStep = Mth.clamp(d, 2.0, 8.0) / 4.0;
                playSound(SoundEvents.FIRECHARGE_USE, 1.6F, 0.5F);
                playSound(SoundEvents.GENERIC_EXPLODE, 0.5F, 1.5F);
            }
            if (t >= 12 && t < 16) {
                Vec3 look = Vec3.directionFromRotation(0.0F, biteYaw);
                Vec3 before = position();
                move(MoverType.SELF, new Vec3(look.x * biteStep, 0.0, look.z * biteStep));
                Vec3 g = AdmiralFireEntity.ground(level(), before.x, getY(), before.z);
                if (g != null) AdmiralFireEntity.set(this, AdmiralFireEntity.GROUND, g, 70 + random.nextInt(30), 0.75F, 4.0F);
                if (server != null) server.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.5, getZ(), 12, 0.6, 1.0, 0.6, 0.03);
            }
            if (t == 15) strikeArc(4.4, 0.55, 1.4F, 1.6, 5);
        }
        if (a == FLAME_TIDE) {
            if (t == 5) {
                playSound(SoundEvents.BLAZE_AMBIENT, 1.6F, 0.45F);
                playSound(SoundEvents.FIRE_AMBIENT, 1.6F, 0.5F);
            }
            if (t >= 13 && t < 16) step(0.4 / 3);
            if (t == 16) {
                tideYaw = yBodyRot;
                tideFrom = position();
                strikeArc(4.2, 0.6, 1.2F, 1.4, 4);
                playSound(SoundEvents.GENERIC_EXPLODE, 1.2F, 0.6F);
                if (server != null) {
                    Vec3 c = position().add(Vec3.directionFromRotation(0.0F, yBodyRot).scale(1.8));
                    server.sendParticles(ParticleTypes.LAVA, c.x, c.y + 0.3, c.z, 14, 0.5, 0.2, 0.5, 0.0);
                    server.sendParticles(ParticleTypes.FLAME, c.x, c.y + 0.3, c.z, 40, 0.8, 0.3, 0.8, 0.08);
                }
            }
            int i = t - 16;
            if (i >= 0 && i < GEYSERS && tideFrom != null) {
                // the geysers, one a tick, running out along the line of the blow
                Vec3 dir = Vec3.directionFromRotation(0.0F, tideYaw);
                Vec3 p = tideFrom.add(dir.scale(GEYSER_FROM + i * GEYSER_STEP));
                Vec3 g = AdmiralFireEntity.ground(level(), p.x, tideFrom.y + 1.0, p.z);
                if (g != null) AdmiralFireEntity.set(this, AdmiralFireEntity.GEYSER, g, 60 + random.nextInt(20), 0.9F, damage() * 0.8F);
            }
        }
        if (a == INFERNO) {
            if (t == 4) playSound(SoundEvents.BLAZE_AMBIENT, 1.4F, 0.6F);
            if (t == 9) playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.8F, 0.45F);
            if (t == 12) {
                strikeArc(5.0, -1.1, 1.0F, 1.5, 4);
                playSound(SoundEvents.BLAZE_SHOOT, 1.6F, 0.5F);
                playSound(SoundEvents.FIRECHARGE_USE, 1.6F, 0.7F);
                AdmiralFireEntity.set(this, AdmiralFireEntity.RING, position().add(0, 0.05, 0), 16, 8.0F, damage() * 0.7F);
            }
        }
        // planted while he acts, unless the move carries him (step and the rush above)
        getNavigation().stop();
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
    }

    /** A move is over: the next of the Fangs, or back to his guard. */
    private void endAction(int a, @Nullable LivingEntity foe) {
        entityData.set(ACTION, -1);
        recover = a == LAVA_BITE || a == FLAME_TIDE || a == INFERNO ? 5 : 3;
        boolean near = foe != null && foe.isAlive() && distanceTo(foe) <= 5.8;
        if (near && chainStep > 0 && chainStep < FANGS.length && FANGS[chainStep - 1] == a) {
            play(FANGS[chainStep++]);
            return;
        }
        chainStep = 0;
    }

    private float damage() {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    private void step(double dist) {
        if (dist <= 0) return;
        Vec3 look = Vec3.directionFromRotation(0.0F, yBodyRot);
        move(MoverType.SELF, new Vec3(look.x * dist, 0.0, look.z * dist));
    }

    private void turnTo(LivingEntity e, float maxDeg) {
        float want = (float) (Mth.atan2(e.getZ() - getZ(), e.getX() - getX()) * (180.0 / Math.PI)) - 90.0F;
        float yaw = Mth.approachDegrees(yBodyRot, want, maxDeg);
        setYRot(yaw);
        yBodyRot = yaw;
        setYHeadRot(yaw);
    }

    /**
     * Whom his blows and his fire may hurt: pirates, the Lord, outlaws, monsters, and whoever he fights; never himself,
     * the Navy, their prisoners, creative players, nor the bystanders (villagers, animals, lawful players).
     */
    public boolean isFoeToHit(LivingEntity e) {
        if (e == this || !e.isAlive()) return false;
        if (e instanceof Player p) return !p.isCreative() && !p.isSpectator() && (getTarget() == p || outlaw(p) || getLastHurtByMob() == p);
        if (e instanceof NavyEntity n) return false;
        if (e instanceof AdmiralEntity || e instanceof net.minecraft.world.entity.decoration.ArmorStand) return false;
        if (e.getTags().contains("thieves_tides_prisoner")) return false;
        return e == getTarget() || e instanceof PirateEntity || e instanceof SeaLordEntity || e instanceof Enemy || getLastHurtByMob() == e;
    }

    /** A blow: everything in front of him within reach (minCos: how wide; -1.1: all round), set alight. */
    private void strikeArc(double reach, double minCos, float mul, double knock, int fire) {
        Vec3 look = Vec3.directionFromRotation(0.0F, yBodyRot);
        boolean hit = false;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(reach, 1.5, reach), this::isFoeToHit)) {
            Vec3 to = e.position().subtract(position());
            Vec3 flat = new Vec3(to.x, 0, to.z);
            double d = flat.length();
            if (d > reach + e.getBbWidth() * 0.5) continue;
            if (d > 1.2 && flat.normalize().dot(look) < minCos) continue;
            if (e instanceof ServerPlayer sp) Grudge.award(sp, "admiral_duel");
            if (e.hurt(damageSources().mobAttack(this), damage() * mul)) {
                double k = Math.max(0.01, d);
                e.knockback(knock, -to.x / k, -to.z / k);
                e.setSecondsOnFire(fire);
                hit = true;
            }
        }
        if (hit) playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1.5F, 0.6F);
        if (level() instanceof ServerLevel server) {
            // the blow's sparks: embers and flames thrown out along its arc
            for (int i = 0; i < 16; i++) {
                double ang = Math.toRadians(yBodyRot) + (random.nextDouble() - 0.5) * (minCos < -1 ? 6.3 : 2.0);
                double r = 1.5 + random.nextDouble() * 3.0;
                double x = getX() - Math.sin(ang) * r, z = getZ() + Math.cos(ang) * r, y = getY() + 0.5 + random.nextDouble() * 2.0;
                server.sendParticles(i % 4 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, x, y, z, 2, 0.1, 0.1, 0.1, 0.04);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        // fire and lava do not burn him: his own flames, the braziers of his fortress
        if (src.is(DamageTypes.IN_FIRE) || src.is(DamageTypes.ON_FIRE) || src.is(DamageTypes.LAVA) || src.is(DamageTypes.HOT_FLOOR)) {
            clearFire();
            return false;
        }
        if (src.getEntity() instanceof NavyEntity) return false;
        if (!level().isClientSide && src.getEntity() instanceof ServerPlayer sp) Grudge.award(sp, "admiral_duel");
        return super.hurt(src, amount);
    }

    @Override
    public boolean causeFallDamage(float distance, float mult, DamageSource src) {
        return false;
    }

    /** The blade's flames and embers, the cigar's thread of smoke (from where the renderer last saw them). */
    private void fireEffects() {
        var r = random;
        double[] bl = blade;
        float fury = fury(0.0F);
        if (bl != null && bl.length >= 6 && fury > 0.0F) {
            int pts = bl.length / 3;
            int n = fury > 1.2F ? 3 : 2;
            for (int i = 0; i < n; i++) {
                int j = 1 + r.nextInt(pts - 1);
                level().addParticle(r.nextInt(3) == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.FLAME, bl[j * 3] + (r.nextDouble() - 0.5) * 0.15,
                        bl[j * 3 + 1] + (r.nextDouble() - 0.5) * 0.15, bl[j * 3 + 2] + (r.nextDouble() - 0.5) * 0.15, 0.0, 0.02 + 0.02 * fury, 0.0);
            }
            if (r.nextFloat() < 0.08F * fury) {
                int j = r.nextInt(pts);
                level().addParticle(ParticleTypes.LAVA, bl[j * 3], bl[j * 3 + 1], bl[j * 3 + 2], 0.0, 0.0, 0.0);
            }
            if (r.nextFloat() < 0.12F) {
                int j = pts - 1 - r.nextInt(3);
                level().addParticle(ParticleTypes.SMOKE, bl[j * 3], bl[j * 3 + 1] + 0.3, bl[j * 3 + 2], 0.0, 0.03, 0.0);
            }
        }
        double[] c = cigar;
        if (c != null && deathTime == 0 && tickCount % 5 == 0) {
            level().addParticle(ParticleTypes.SMOKE, c[0], c[1] + 0.05, c[2], (r.nextDouble() - 0.5) * 0.005, 0.025, (r.nextDouble() - 0.5) * 0.005);
        }
        if (fury > 0.0F && tickCount % 40 == 0 && r.nextInt(2) == 0) {
            level().playLocalSound(getX(), getY() + 2.0, getZ(), SoundEvents.FIRE_AMBIENT, SoundSource.HOSTILE, 0.8F, 0.6F + r.nextFloat() * 0.2F, false);
        }
    }

    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(2.5, 0.8, 2.5);        // the sword and the coat reach past him
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (source.getEntity() instanceof ServerPlayer sp) Grudge.award(sp, "admiral_slain");
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource src, int looting, boolean byPlayer) {
        super.dropCustomDeathLoot(src, looting, byPlayer);
        spawnAtLocation(new ItemStack(ThievesTides.DOUBLOON.get(), 24 + random.nextInt(17 + looting * 8)));
        spawnAtLocation(new ItemStack(Items.BLAZE_ROD, 2 + random.nextInt(3)));
        spawnAtLocation(new ItemStack(Items.DIAMOND, 1 + random.nextInt(2 + looting)));
    }

    @Override
    protected void tickDeath() {
        ++deathTime;
        if (deathTime >= DEATH_TICKS && !level().isClientSide() && !isRemoved()) {
            // his fire goes out with him: embers and smoke
            if (level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.5, getZ(), 60, 1.0, 1.4, 1.0, 0.03);
                server.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.0, getZ(), 50, 1.0, 1.0, 1.0, 0.05);
                server.sendParticles(ParticleTypes.LAVA, getX(), getY() + 1.0, getZ(), 16, 0.8, 0.6, 0.8, 0.0);
            }
            playSound(SoundEvents.FIRE_EXTINGUISH, 2.0F, 0.6F);
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        setPersistenceRequired();
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Drawn", drawn());
        tag.putBoolean("Calm", calm);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DRAWN, tag.getBoolean("Drawn"));
        calm = tag.getBoolean("Calm");
        if (hasCustomName()) bossEvent.setName(getDisplayName());
    }

    // ------------------------------------------------------------------ sounds

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 0.8F, 0.75F);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.6F;
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.HOSTILE;
    }

    // ------------------------------------------------------------------ the fight

    private int foesWithin(double r) {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r, 2.0, r),
                e -> e != this && e.isAlive() && (e == getTarget() || e instanceof PirateEntity
                        || e instanceof Player p && !p.isCreative() && !p.isSpectator() && (outlaw(p) || getLastHurtByMob() == p)
                        || e instanceof Mob m && m.getTarget() == this)).size();
    }

    /** His next move when none is playing: the draw, the Fangs up close, his fire moves at range, or he closes in. */
    private class FightGoal extends Goal {
        private int repath;

        FightGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return t != null && t.isAlive();
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t == null) return;
            getLookControl().setLookAt(t, 30.0F, 30.0F);
            if (action() >= 0) {
                getNavigation().stop();
                return;
            }
            if (!drawn()) {
                start(TURN_DRAW, false);
                return;
            }
            if (recover > 0) return;
            double d = distanceTo(t);
            boolean see = hasLineOfSight(t);
            double up = t.getY() - getY();
            Vec3 look = Vec3.directionFromRotation(0.0F, yBodyRot);
            Vec3 to = t.position().subtract(position());
            boolean behind = new Vec3(to.x, 0, to.z).normalize().dot(look) < -0.2;
            boolean bite = cdBite == 0 && d > 5.5 && d <= 12.0 && see && Math.abs(up) < 2.5;
            boolean tide = cdTide == 0 && d > 4.0 && d <= GEYSER_FROM + GEYSERS * GEYSER_STEP && see && Math.abs(up) < 3.0;

            if (cdInferno == 0 && d < 5.5 && (foesWithin(5.5) >= 2 || behind)) {
                cdInferno = 110;
                start(INFERNO, true);
            } else if (d <= 4.8 && Math.abs(up) < 3.0) {
                chainStep = 1;
                start(FANGS[0], true);
            } else if (bite && (!tide || random.nextBoolean())) {
                cdBite = 70;
                start(LAVA_BITE, true);
            } else if (tide) {
                cdTide = 120;
                start(FLAME_TIDE, true);
            } else if (--repath <= 0) {
                repath = 8;
                getNavigation().moveTo(t, d > 8.0 ? 1.4 : 1.15);
            }
        }

        private void start(int move, boolean face) {
            getNavigation().stop();
            LivingEntity t = getTarget();
            if (t != null && face) turnTo(t, 180.0F);
            play(move);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        return false;                                       // his blows are the sword's (strikeArc)
    }
}
