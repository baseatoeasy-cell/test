package dev.thievestides.entity;

import dev.thievestides.Grudge;
import dev.thievestides.ThievesTides;
import dev.thievestides.client.AdmiralAnims;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
            FLAME_TIDE = AdmiralAnims.FLAME_TIDE, INFERNO = AdmiralAnims.INFERNO, PHASE2 = AdmiralAnims.PHASE2,
            SIT_DOWN = AdmiralAnims.SIT_DOWN, STAND_UP = AdmiralAnims.STAND_UP;
    /** (04/12) At his desk: not seated, seated back on his throne, at work over the chart. */
    public static final int DESK_NONE = 0, DESK_SIT = 1, DESK_WORK = 2;
    /** Standing before his seat (where he sits down from and gets up to): this far in front of where he sits. */
    /** (08/12) Before his seat, clear of his desk: at 14/16 his box (0.9) went 0.01 into the desk, and he could not path out of it (stuck there in a fight). */
    public static final double DESK_FRONT = 13.0 / 16.0;
    /** The second phase (29/11, Alexandre): at 40% of his life; back to 80%; his moves 1.25 times faster. */
    public static final float PHASE2_AT = 0.4F, PHASE2_HEALS_TO = 0.8F, FAST = 1.25F;
    /** In the second phase's animation: the cigar taken from his mouth, thrown (it bursts), the eruption, the healing. */
    public static final int CIGAR_TAKEN = 30, CIGAR_THROWN = 47, ERUPTS = 52, HEALED = 70;
    private static final java.util.UUID P2_SPEED = java.util.UUID.fromString("3b0d5c62-8b41-4d7e-9a57-0c8e1f2a6d31"),
            P2_DAMAGE = java.util.UUID.fromString("9e47a1d0-2f63-4c88-b1a5-7d3e6c0b9f42"),
            P2_ARMOR = java.util.UUID.fromString("c1f8e2a4-5b39-4e07-8d6a-2a9b4c7e1f53");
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
    private static final EntityDataAccessor<Boolean> SECOND = SynchedEntityData.defineId(AdmiralEntity.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<String> SPEECH = SynchedEntityData.defineId(AdmiralEntity.class, EntityDataSerializers.STRING);
    public static final EntityDataAccessor<Integer> SPEECH_AT = SynchedEntityData.defineId(AdmiralEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DESK_MODE = SynchedEntityData.defineId(AdmiralEntity.class, EntityDataSerializers.INT);
    /** Narrower while about his desk (the gap between his seat and his desk is a block wide). */
    private static final EntityDataAccessor<Boolean> NARROW = SynchedEntityData.defineId(AdmiralEntity.class, EntityDataSerializers.BOOLEAN);
    /** (08/12) On his inspection: down the stairs of his building (4 blocks high), a slimmer box (0.9 by 2.9). */
    private static final EntityDataAccessor<Boolean> SLIM = SynchedEntityData.defineId(AdmiralEntity.class, EntityDataSerializers.BOOLEAN);
    private final BossSpeech speech = new BossSpeech(SPEECH, SPEECH_AT, "admiral", new float[]{0.7F, PHASE2_AT, 0.2F},
            new String[]{"life70", "life40", "life20"}, 5);

    private final ServerBossEvent bossEvent = new ServerBossEvent(Component.translatable("entity.thieves_tides.admiral"),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
    /** For testing his looks: he picks no fights (he still answers blows). */
    private boolean calm;
    private int idleTicks, recover, chainStep;
    private int cdBite, cdTide, cdInferno;
    /** The move whose ticks were last played, when it began, its last tick played. */
    private int lastAction = -1, lastStart, lastT = -1;
    /** The second phase: his life when it began (healed from there). */
    private float healFrom;
    /** His seat (the lower block of the Admiral's seat in his office), if he has one; how long till he changes task. */
    @Nullable private BlockPos desk;
    private int deskTimer, deskQuiet;
    /** While a player talks with him at his desk: what he was doing (taken up again after). */
    private int deskBefore = -1;
    /** The Lava Bite's rush (blocks a tick, along its heading) and the Flame Tide's line (where it starts, which way). */
    private double biteStep;
    private float biteYaw;
    private Vec3 tideFrom;
    private float tideYaw;
    /** Client only: the coat's swing (AdmiralModel keeps its state here). */
    public Object cloth;
    /** Client: the blade's points in the world (guard to point, x y z) and the cigar's tip, set by the renderer each frame. */
    public double[] blade, cigar, body;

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
        entityData.define(SECOND, false);
        entityData.define(SPEECH, "");          // (the speech object is not made yet: this runs in Entity's constructor)
        entityData.define(SPEECH_AT, 0);
        entityData.define(DESK_MODE, DESK_NONE);
        entityData.define(NARROW, false);
        entityData.define(SLIM, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FightGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.55) {
            @Override
            public boolean canUse() {
                return !inspecting() && super.canUse();       // (05/12) on his inspection, he keeps to his way
            }
        });
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 20.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        // whoever strikes him (never the Navy's own), then the pirates, the Lord, the Navy's outlaws
        // (08/12) once he has a foe he keeps it: out of sight (up a flight, round a corner) for minutes, and as far as 128
        // blocks; he only lets go when the foe is gone far away (or dead)
        targetSelector.addGoal(1, stubborn(new HurtByTargetGoal(this, NavyEntity.class, AdmiralEntity.class) {
            @Override
            protected double getFollowDistance() {
                return KEEP;
            }
        }));
        targetSelector.addGoal(2, stubborn(new NearestAttackableTargetGoal<>(this, PirateEntity.class, 10, true, false, e -> !calm) {
            @Override
            protected double getFollowDistance() {
                return getTarget() != null ? KEEP : super.getFollowDistance();
            }
        }));
        targetSelector.addGoal(2, stubborn(new NearestAttackableTargetGoal<>(this, SeaLordEntity.class, 10, true, false, e -> !calm) {
            @Override
            protected double getFollowDistance() {
                return getTarget() != null ? KEEP : super.getFollowDistance();
            }
        }));
        targetSelector.addGoal(3, stubborn(new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                e -> !calm && e instanceof Player p && !p.isCreative() && !p.isSpectator() && outlaw(p)) {
            @Override
            protected double getFollowDistance() {
                return getTarget() != null ? KEEP : super.getFollowDistance();
            }
        }));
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
        float t = (float) (level().getGameTime() - entityData.get(ACTION_START)) + partial;
        int a = action();
        return phase2() && a != PHASE2 && a != TURN_DRAW && a != SHEATHE ? t * FAST : t;   // the second phase: faster
    }

    /** In his second phase (synced: the model burns all over, the bar turns). */
    public boolean phase2() {
        return entityData.get(SECOND);
    }

    /** /tides admiral phase2 and the tests: straight into it. */
    public void forcePhase2() {
        if (!phase2()) startPhase2();
    }

    // ------------------------------------------------------------------ talking with him

    /** Who he is talking with (he stays where he is, facing him, while the screen is open). */
    @Nullable private java.util.UUID talkingTo;

    @Override
    protected net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        if (!isAlive() || getTarget() != null || action() >= 0 || hand != net.minecraft.world.InteractionHand.MAIN_HAND) return net.minecraft.world.InteractionResult.PASS;
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            if (!dev.thievestides.AdmiralJobs.trusted(sp)) {
                // the Navy's enemies get no audience
                sp.sendSystemMessage(Component.translatable("talk.thieves_tides.say", getDisplayName(),
                        Component.translatable("talk.thieves_tides.admiral.refused")).withStyle(net.minecraft.ChatFormatting.RED));
                return net.minecraft.world.InteractionResult.CONSUME;
            }
            getNavigation().stop();
            getLookControl().setLookAt(sp);
            talkingTo = sp.getUUID();
            if (deskMode() == DESK_WORK) {
                deskBefore = DESK_WORK;
                entityData.set(DESK_MODE, DESK_SIT);              // he puts down his quill and looks up
            }
            dev.thievestides.Grudge.award(sp, "admiral_audience");
            dev.thievestides.net.TidesNetwork.sendAdmiral(sp, this, 0);
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
    }

    public void answer(net.minecraft.server.level.ServerPlayer player, int action, int arg) {
        switch (action) {
            case dev.thievestides.net.TidesNetwork.ADMIRAL_TAKE -> {
                dev.thievestides.AdmiralJobs.take(player, arg);
                dev.thievestides.net.TidesNetwork.sendAdmiral(player, this, 1);
            }
            case dev.thievestides.net.TidesNetwork.ADMIRAL_CLAIM -> {
                dev.thievestides.AdmiralJobs.claim(player, arg);
                dev.thievestides.net.TidesNetwork.sendAdmiral(player, this, 1);
            }
            case dev.thievestides.net.TidesNetwork.ADMIRAL_DROP -> {
                dev.thievestides.AdmiralJobs.drop(player, arg);
                dev.thievestides.net.TidesNetwork.sendAdmiral(player, this, 1);
            }
            case dev.thievestides.net.TidesNetwork.ADMIRAL_CLOSE -> {
                if (player.getUUID().equals(talkingTo)) {
                    talkingTo = null;
                    if (deskBefore >= 0 && deskMode() == DESK_SIT) entityData.set(DESK_MODE, deskBefore);
                    deskBefore = -1;
                }
            }
            default -> {
            }
        }
    }

    /** While a player talks with him: he stays, and looks at him. */
    private void tickTalk() {
        if (talkingTo == null) return;
        Player p = level().getPlayerByUUID(talkingTo);
        if (p == null || getTarget() != null || distanceToSqr(p) > 12 * 12) {
            talkingTo = null;
            return;
        }
        getNavigation().stop();
        getLookControl().setLookAt(p, 20.0F, 20.0F);
    }

    // ------------------------------------------------------------------ at his desk (04/12)

    /** His seat: he goes back to it when there is nobody to fight, sits, and works at his desk. */
    public void setDesk(@Nullable BlockPos seat) {
        desk = seat == null ? null : seat.immutable();
    }

    @Nullable
    public BlockPos desk() {
        return desk;
    }

    public int deskMode() {
        return entityData.get(DESK_MODE);
    }

    /** Seated at once (his fortress raised with him in it): rides his seat, at work. */
    public void seatAt(BlockPos seat, Entity mount) {
        setDesk(seat);
        startRiding(mount, true);
        entityData.set(DESK_MODE, DESK_WORK);
        entityData.set(NARROW, true);
        deskTimer = 200 + random.nextInt(400);
    }

    /** Where he stands before his seat, and which way the seat faces. */
    @Nullable
    private Vec3 deskFront() {
        if (desk == null) return null;
        BlockState st = level().getBlockState(desk);
        if (!(st.getBlock() instanceof dev.thievestides.block.SeatBlock seat)) return null;
        Direction f = st.getValue(dev.thievestides.block.SeatBlock.FACING);
        double fw = seat.forward() + DESK_FRONT;
        return new Vec3(desk.getX() + 0.5 + f.getStepX() * fw, desk.getY(), desk.getZ() + 0.5 + f.getStepZ() * fw);
    }

    private void leaveSeat() {
        Vec3 front = deskFront();
        if (isPassenger()) stopRiding();
        if (front != null) moveTo(front.x, front.y, front.z, getYRot(), 0.0F);
        entityData.set(DESK_MODE, DESK_NONE);
        deskQuiet = 0;
    }

    private void deskTick() {
        // (08/12) narrow in the whole of his office (between his seat and his desk, round the desk, past the chairs):
        // he walks out and fights there without being caught on his furniture
        boolean near = desk != null && Math.abs(getY() - desk.getY()) < 3.0
                && (getX() - desk.getX() - 0.5) * (getX() - desk.getX() - 0.5) + (getZ() - desk.getZ() - 0.5) * (getZ() - desk.getZ() - 0.5) < 10.0 * 10.0;
        if (entityData.get(NARROW) != near) entityData.set(NARROW, near);
        if (desk == null || deathTime > 0) return;
        int mode = deskMode();
        int a = action();
        LivingEntity foe = getTarget();
        if (mode != DESK_NONE) {
            // seated: up the moment there is someone to fight (or his seat is gone)
            boolean seatGone = !(getVehicle() instanceof SeatEntity);
            if (seatGone && a != STAND_UP) {
                leaveSeat();
                return;
            }
            if (foe != null && a < 0) {
                entityData.set(DESK_MODE, DESK_NONE);
                play(STAND_UP);
                return;
            }
            if (a < 0 && talkingTo == null && --deskTimer <= 0) {
                entityData.set(DESK_MODE, mode == DESK_WORK ? DESK_SIT : DESK_WORK);
                deskTimer = mode == DESK_WORK ? 160 + random.nextInt(240) : 500 + random.nextInt(700);
            }
            return;
        }
        if (a >= 0 || foe != null || drawn() || isPassenger()) {
            deskQuiet = 0;
            homeStep = -1;
            return;
        }
        // calm, the sword put away: back to his desk (not while on his inspection)
        if (inspecting()) {
            deskQuiet = 0;
            homeStep = -1;
            return;
        }
        if (++deskQuiet < 60) return;
        Vec3 front = deskFront();
        if (front == null) {
            desk = null;
            return;
        }
        double d = position().distanceToSqr(front);
        // (08/12) away from his office (after a fight down the stairs, in the hall, in the courtyard): home by the way of
        // his inspection, block by block (both its ends are before his desk)
        if (d > 3.0 * 3.0 && homeward()) return;
        if (d > 64 * 64) return;                               // too far, and off his way: he does not know the way back
        if (d > 0.35 * 0.35) {
            if (tickCount % 10 == 0 || getNavigation().isDone()) getNavigation().moveTo(front.x, front.y, front.z, 0.8);
            if (d < 1.2 * 1.2 && getNavigation().isDone()) moveTo(front.x, front.y, front.z, getYRot(), 0.0F);
            return;
        }
        // before his seat: he turns his back to it and sits down
        getNavigation().stop();
        BlockState st = level().getBlockState(desk);
        if (!(st.getBlock() instanceof dev.thievestides.block.SeatBlock) || !SeatEntity.sit(this, desk)) {
            deskQuiet = 0;
            return;
        }
        play(SIT_DOWN);
    }

    // ------------------------------------------------------------------ his daily inspection (05/12)

    /** The way of his inspection (the main hall, out, round the courtyard, back), the spot of his office by the way down. */
    private java.util.List<BlockPos> inspectWay = java.util.List.of();
    @Nullable private BlockPos inspectExit;
    /** 0: at his business; 1: going to the way down; 2: walking his inspection (inspectStep); 3: back up to his office. */
    private int inspectPhase, inspectStep, inspectWait, inspectStuck;
    private double inspectLast = Double.MAX_VALUE;

    public boolean inspecting() {
        return inspectPhase != 0;
    }

    /** His fortress tells him the way (every second it runs). */
    public void setInspection(java.util.List<BlockPos> way, @Nullable BlockPos exit) {
        inspectWay = way;
        inspectExit = exit;
    }

    /** Off on his inspection, at `step` of his way (0: from his desk). False: he has no way, or is not at peace. */
    public boolean startInspection(int step) {
        if (step < 0 || inspectWay.isEmpty() || getTarget() != null) return false;
        inspectPhase = 1;
        inspectStep = Mth.clamp(step, 0, inspectWay.size() - 1);
        if (step > 0) {
            if (isPassenger()) stopRiding();
            entityData.set(DESK_MODE, DESK_NONE);
            place(inspectWay.get(inspectStep));
        }
        inspectWait = 0;
        inspectStuck = 0;
        inspectLast = Double.MAX_VALUE;
        return true;
    }

    /**
     * (08/12) His inspection, on foot the whole way: up from his desk, out of his office, down the stairs, through the
     * main hall, round the courtyard and back up the same way to his desk; the men he passes salute him
     * (NavyEntity.SaluteGoal). A fight first, then he goes on. Only a man stuck for a long while is helped on, out of sight.
     */
    private void inspectTick() {
        // (08/12) under a roof (his office, the stairs, the halls: 4 or 5 blocks high) his box is 0.9 by 2.9, for his
        // way and for a fight alike (in a fight he followed a foe down the stairs and stuck there); out under the sky,
        // his own size back as soon as there is room for it
        if (tickCount % 10 == 0) {
            // (and all his inspection long: its way is worked out block by block for that box; at his own size he caught
            // on the training dummies beside it, AutoShot's trial)
            boolean roofed = inspectPhase != 0 || !level().canSeeSky(BlockPos.containing(getX(), getY() + 1.0, getZ()));
            if (roofed && !entityData.get(SLIM)) entityData.set(SLIM, true);
            else if (!roofed && entityData.get(SLIM) && level().noCollision(this, unslimmed().makeBoundingBox(position()))) entityData.set(SLIM, false);
        }
        if (inspectPhase == 0 || deathTime > 0) return;
        if (getTarget() != null || action() >= 0) return;          // a fight first; then he goes on
        if (inspectWay.isEmpty()) {
            inspectPhase = 0;
            return;
        }
        if (deskMode() != DESK_NONE) {
            // up from his desk
            entityData.set(DESK_MODE, DESK_NONE);
            play(STAND_UP);
            return;
        }
        if (isPassenger()) return;
        if (inspectStep >= inspectWay.size()) {
            // back before his desk: he sits down again (deskTick)
            inspectPhase = 0;
            deskQuiet = 60;
            getNavigation().stop();
            return;
        }
        // (08/12) block by block along his way (every block of it, worked out in the plan with room for him): no path to
        // find, no detour, no corner to catch on
        BlockPos to = inspectWay.get(inspectStep);
        // (more than 3 blocks off the stretch from the block he left to the one he makes for: not on his way any more)
        if (offWay(inspectStep == 0 ? to : inspectWay.get(inspectStep - 1), to) > 3.0 * 3.0) {
            // off his way (a fight took him elsewhere): back to the nearest block of it, and on from there
            int best = inspectStep;
            double bd = Double.MAX_VALUE;
            for (int i = 0; i < inspectWay.size(); i++) {
                double dd = distanceToSqr(Vec3.atBottomCenterOf(inspectWay.get(i)));
                if (dd < bd) {
                    bd = dd;
                    best = i;
                }
            }
            if (bd > 2.5 * 2.5) {
                BlockPos c = inspectWay.get(best);
                if (tickCount % 20 == 0 || getNavigation().isDone()) getNavigation().moveTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 1.0);
                return;
            }
            inspectStep = best;
            to = inspectWay.get(inspectStep);
            inspectStuck = 0;
            inspectLast = Double.MAX_VALUE;
        }
        if (walkTowards(to)) {
            inspectStep++;
            inspectStuck = 0;
            inspectLast = Double.MAX_VALUE;
        } else if (!noHelp && (inspectStuck > 160 && unseen() || inspectStuck > 600)) {
            place(to);
            inspectStuck = 0;
        }
    }

    /** On his way home (the block of his inspection's way he is making for, and which way along it), -1: not. */
    private int homeStep = -1, homeDir;

    /** A step home along the way of his inspection; false when he is off it (too far) or at its end, before his desk. */
    private boolean homeward() {
        java.util.List<BlockPos> way = inspectWay;
        if (way.isEmpty()) return false;
        if (homeStep < 0 || homeStep >= way.size()) {
            int best = -1;
            double bd = Double.MAX_VALUE;
            for (int i = 0; i < way.size(); i++) {
                double dd = distanceToSqr(Vec3.atBottomCenterOf(way.get(i)));
                if (dd < bd) {
                    bd = dd;
                    best = i;
                }
            }
            if (best < 0 || bd > 48.0 * 48.0) return false;
            if (bd > 2.5 * 2.5) {
                // to his way first
                BlockPos c = way.get(best);
                if (tickCount % 20 == 0 || getNavigation().isDone()) getNavigation().moveTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 1.0);
                return true;
            }
            homeStep = best;
            homeDir = best < way.size() / 2 ? -1 : 1;              // to the nearer end
            inspectStuck = 0;
            inspectLast = Double.MAX_VALUE;
        }
        BlockPos to = way.get(homeStep);
        if (walkTowards(to)) {
            homeStep += homeDir;
            inspectStuck = 0;
            inspectLast = Double.MAX_VALUE;
            if (homeStep < 0 || homeStep >= way.size()) {
                homeStep = -1;
                return false;                                       // before his desk
            }
        } else if (inspectStuck > 200 && unseen()) {
            place(to);
            inspectStuck = 0;
        }
        return true;
    }

    /** No help on his way (AutoShot's trial of the inspection: where he would be stuck, it says so). */
    public static boolean noHelp;

    public int inspectStep() {
        return inspectStep;
    }

    public java.util.List<BlockPos> inspectWay() {
        return inspectWay;
    }

    public int inspectStuck() {
        return inspectStuck;
    }

    /** Put on the block of his way he is making for (AutoShot's trial, past a place where he is stuck). */
    public void nudge() {
        if (inspectPhase != 0 && inspectStep < inspectWay.size()) place(inspectWay.get(inspectStep));
    }

    public void stopInspection() {
        inspectPhase = 0;
    }

    /** How far (squared) he is from the stretch of his way from block a to block b. */
    private double offWay(BlockPos a, BlockPos b) {
        Vec3 p = position(), u = Vec3.atBottomCenterOf(a), v = Vec3.atBottomCenterOf(b), ab = v.subtract(u);
        double len = ab.lengthSqr();
        double t = len < 1.0E-6 ? 0.0 : Mth.clamp(p.subtract(u).dot(ab) / len, 0.0, 1.0);
        return p.distanceToSqr(u.add(ab.scale(t)));
    }

    /** A step of his way: true when he is on that block. */
    private boolean walkTowards(BlockPos to) {
        double cx = to.getX() + 0.5, cz = to.getZ() + 0.5;
        double dx = cx - getX(), dz = cz - getZ(), h = dx * dx + dz * dz;
        if (h < 0.5 * 0.5 && Math.abs(to.getY() - getY()) < 1.2) return true;
        if (h < inspectLast - 0.01) {
            inspectLast = h;
            inspectStuck = 0;
        } else {
            inspectStuck++;
        }
        getNavigation().stop();
        getMoveControl().setWantedPosition(cx, to.getY(), cz, 1.0);              // a mob walks at its speed squared: 1.0 is his pace
        return false;
    }

    /** No player within 24 blocks to see him go (or come). */
    private boolean unseen() {
        return level().getNearestPlayer(this, 24.0) == null;
    }

    /** Put on the block `c` of his way (or, without room there, at a free corner of it). */
    private void place(BlockPos c) {
        net.minecraft.world.entity.EntityDimensions dim = getDimensions(getPose());
        double[][] tries = {{0.5, 0.5}, {0.0, 0.0}, {1.0, 0.0}, {0.0, 1.0}, {1.0, 1.0}};
        for (double[] t : tries) {
            double x = c.getX() + t[0], z = c.getZ() + t[1];
            if (level().noCollision(this, dim.makeBoundingBox(x, c.getY(), z))) {
                teleportTo(x, c.getY(), z);
                getNavigation().stop();
                return;
            }
        }
        teleportTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5);
        getNavigation().stop();
    }

    @Override
    public net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose pose) {
        net.minecraft.world.entity.EntityDimensions d = super.getDimensions(pose);
        if (entityData.get(SLIM)) return net.minecraft.world.entity.EntityDimensions.scalable(0.9F, 2.9F);
        return entityData.get(NARROW) ? net.minecraft.world.entity.EntityDimensions.scalable(0.9F, d.height) : d;
    }

    /** His size without the slim box of his inspection. */
    private net.minecraft.world.entity.EntityDimensions unslimmed() {
        net.minecraft.world.entity.EntityDimensions d = super.getDimensions(getPose());
        return entityData.get(NARROW) ? net.minecraft.world.entity.EntityDimensions.scalable(0.9F, d.height) : d;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (NARROW.equals(key) || SLIM.equals(key)) refreshDimensions();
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
        if (a == PHASE2) return 1.3F + 0.5F * Mth.clamp((at - 4) / 30.0F, 0.0F, 1.0F) + (at >= ERUPTS && at <= HELD_ROAR ? 1.0F : 0.0F);
        if (phase2()) return 1.45F * (a == LAVA_BITE ? 1.0F + 0.9F * ramp(at, 2, 11, 17) : a == FLAME_TIDE ? 1.0F + 1.1F * ramp(at, 5, 14, 20)
                : a == INFERNO ? 1.0F + 0.8F * ramp(at, 4, 9, 18) : 1.0F);
        if (a == LAVA_BITE) return 1.0F + 0.9F * ramp(at, 2, 11, 17);
        if (a == FLAME_TIDE) return 1.0F + 1.1F * ramp(at, 5, 14, 20);
        if (a == INFERNO) return 1.0F + 0.8F * ramp(at, 4, 9, 18);
        if (a == SWEEP || a == CLEAVE || a == BACKHAND) return 1.15F;
        return 1.0F;
    }

    private static final int HELD_ROAR = 70;

    /**
     * How much he burns all over (0 before the second phase): rising with the eruption, then for good; the renderer's
     * flames out of his shoulders, arms, back and legs follow it.
     */
    public float blaze(float partial) {
        if (!phase2() || deathTime > 0) return deathTime > 0 && phase2() ? Math.max(0.0F, 1.4F - deathTime / 20.0F) : 0.0F;
        if (action() == PHASE2) {
            float at = actionTime(partial);
            if (at < ERUPTS - 1) return 0.0F;
            if (at < ERUPTS + 3) return 2.2F * (at - ERUPTS + 1) / 4.0F;
            if (at < HELD_ROAR) return 2.2F;
            return 2.2F - 0.8F * Mth.clamp((at - HELD_ROAR) / 12.0F, 0.0F, 1.0F);
        }
        return 1.4F;
    }

    /** Where the cigar is: 0 in his mouth, 1 in his left hand, 2 gone (thrown, the second phase). */
    public int cigarState(float partial) {
        if (!phase2()) return 0;
        if (action() == PHASE2) {
            float at = actionTime(partial);
            return at < CIGAR_TAKEN ? 0 : at < CIGAR_THROWN ? 1 : 2;
        }
        return 2;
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
        tickTalk();
        inspectTick();
        deskTick();
        if (cdBite > 0) cdBite--;
        if (cdTide > 0) cdTide--;
        if (cdInferno > 0) cdInferno--;
        int a = action();
        if (a >= 0) {
            int now = (int) actionTime(0.0F);
            LivingEntity foe = getTarget();
            if (a != lastAction || actionStart() != lastStart) {
                lastAction = a;
                lastStart = actionStart();
                lastT = -1;
            }
            // every tick of the move once, even those the second phase's pace skips
            for (int t = Math.max(0, lastT + 1); t <= now && action() == a && actionStart() == lastStart; t++) {
                // square to his foe until the blow (the rush keeps its heading; the turn of the circle is his own)
                if (foe != null && t < hitTick(a) && a != INFERNO && a != PHASE2 && !(a == LAVA_BITE && t >= 11)) turnTo(foe, a == TURN_DRAW ? 14.0F : 22.0F);
                act(a, t, foe);
                lastT = t;
                if (action() == a && t >= endTick(a)) endAction(a, foe);
            }
        }
        speech.tick(this, action() >= 0);
        if (recover > 0) recover--;
        if (getTarget() == null && drawn() && action() < 0) {
            if (++idleTicks > 200) play(SHEATHE);
        } else {
            idleTicks = 0;
        }
        bossEvent.setProgress(getHealth() / getMaxHealth());
        // his bar only when he fights (not while he works at his desk with a visitor near)
        bossEvent.setVisible(getTarget() != null || getHealth() < getMaxHealth() * 0.995F && getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() < 200);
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
        if (a == PHASE2) phase2Tick(t, server);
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
                    server.sendParticles(ParticleTypes.LAVA, c.x, c.y + 0.3, c.z, 5, 0.5, 0.2, 0.5, 0.0);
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

    /** 40% of his life: he stands his ground, throws his cigar down and bursts into flames. */
    private void startPhase2() {
        entityData.set(SECOND, true);
        chainStep = 0;
        healFrom = getHealth();
        bossEvent.setColor(BossEvent.BossBarColor.YELLOW);
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(P2_SPEED) == null)
            speed.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(P2_SPEED, "admiral second phase", 0.2,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_BASE));
        var dmg = getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null && dmg.getModifier(P2_DAMAGE) == null)
            dmg.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(P2_DAMAGE, "admiral second phase", 0.25,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_BASE));
        var armor = getAttribute(Attributes.ARMOR);
        if (armor != null && armor.getModifier(P2_ARMOR) == null)
            armor.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(P2_ARMOR, "admiral second phase", 6.0,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION));
        cdBite = 20;
        cdTide = 40;
        cdInferno = 30;
        getNavigation().stop();
        play(PHASE2);
    }

    /** The second phase's moments: the fire gathering, the cigar thrown, the eruption, the healing. */
    private void phase2Tick(int t, @Nullable ServerLevel server) {
        Vec3 fwd = Vec3.directionFromRotation(0.0F, yBodyRot), left = Vec3.directionFromRotation(0.0F, yBodyRot - 90.0F);
        if (t == 2) {
            playSound(SoundEvents.BLAZE_AMBIENT, 2.0F, 0.4F);
            playSound(SoundEvents.FIRE_AMBIENT, 2.0F, 0.5F);
        }
        if (server != null && t >= 4 && t <= 50 && t % 2 == 0) {
            // the fire gathering round him, rising
            float u = (t - 4) / 46.0F;
            for (int i = 0; i < 6; i++) {
                double ang = random.nextDouble() * Math.PI * 2, r = 1.4 + random.nextDouble() * 1.0;
                server.sendParticles(ParticleTypes.FLAME, getX() + Math.cos(ang) * r, getY() + 0.1, getZ() + Math.sin(ang) * r,
                        0, 0.0, 1.0, 0.0, 0.05 + 0.15 * u);
            }
        }
        if (t == CIGAR_TAKEN) playSound(SoundEvents.FLINTANDSTEEL_USE, 1.0F, 0.7F);
        if (t == CIGAR_THROWN) {
            Vec3 hand = position().add(fwd.scale(0.9)).add(left.scale(0.6)).add(0, 2.4, 0);
            Vec3 land = position().add(fwd.scale(1.9)).add(left.scale(0.5));
            AdmiralFireEntity.throwCigar(this, hand, land, damage() * 0.4F);
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.4F);
        }
        if (t == ERUPTS) {
            playSound(SoundEvents.RAVAGER_ROAR, 2.0F, 0.6F);
            playSound(SoundEvents.BLAZE_SHOOT, 2.0F, 0.4F);
            playSound(SoundEvents.GENERIC_EXPLODE, 1.4F, 0.7F);
            AdmiralFireEntity.set(this, AdmiralFireEntity.RING, position().add(0, 0.05, 0), 18, 7.0F, damage() * 0.5F);
            if (server != null) {
                server.sendParticles(ParticleTypes.FLAME, getX(), getY() + 2.0, getZ(), 120, 1.2, 1.6, 1.2, 0.12);
                server.sendParticles(ParticleTypes.LAVA, getX(), getY() + 1.5, getZ(), 24, 1.0, 1.0, 1.0, 0.0);
            }
        }
        if (t >= ERUPTS && t < HEALED) {
            // his life back to 80%
            float goal = getMaxHealth() * PHASE2_HEALS_TO;
            heal(Math.max(0.0F, (goal - healFrom) / (HEALED - ERUPTS)));
            if (server != null && t % 3 == 0) server.sendParticles(ParticleTypes.FLAME, getX(), getY() + 2.0, getZ(), 30, 1.0, 1.8, 1.0, 0.06);
        }
        if (t >= HEALED && healFrom >= 0.0F) {
            // (once, whatever ticks were lost on the way) his 80%
            if (getHealth() < getMaxHealth() * PHASE2_HEALS_TO) setHealth(getMaxHealth() * PHASE2_HEALS_TO);
            healFrom = -1.0F;
        }
    }

    /** A move is over: the next of the Fangs, or back to his guard. */
    private void endAction(int a, @Nullable LivingEntity foe) {
        entityData.set(ACTION, -1);
        if (a == SIT_DOWN) {
            entityData.set(DESK_MODE, random.nextInt(3) == 0 ? DESK_SIT : DESK_WORK);
            deskTimer = 300 + random.nextInt(400);
            return;
        }
        if (a == STAND_UP) {
            leaveSeat();
            return;
        }
        recover = a == LAVA_BITE || a == FLAME_TIDE || a == INFERNO ? 5 : 3;
        if (phase2()) recover = Math.max(1, recover - 2);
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
                server.sendParticles(i % 8 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, x, y, z, 2, 0.1, 0.1, 0.1, 0.04);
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
        if (!level().isClientSide && action() == PHASE2 && !src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            playSound(SoundEvents.FIRE_EXTINGUISH, 1.0F, 1.5F);      // the fire round him takes the blow
            return false;
        }
        boolean r = super.hurt(src, amount);
        if (r && !level().isClientSide && !phase2() && isAlive() && getHealth() <= getMaxHealth() * PHASE2_AT) startPhase2();
        return r;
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
            if (r.nextFloat() < 0.03F * fury) {
                int j = r.nextInt(pts);
                level().addParticle(ParticleTypes.LAVA, bl[j * 3], bl[j * 3 + 1], bl[j * 3 + 2], 0.0, 0.0, 0.0);
            }
        }
        double[] c = cigar;
        if (c != null && deathTime == 0 && tickCount % 3 == 0 && cigarState(0.0F) == 0) {
            // the cigar's thread of smoke: small pale grey wisps
            level().addParticle(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.78F, 0.78F, 0.8F), 0.45F),
                    c[0], c[1] + 0.04, c[2], 0.0, 0.03, 0.0);
        }
        float blaze = blaze(0.0F);
        if (blaze > 0.0F) {
            // embers off him, smoke above
            for (int i = 0; i < (blaze > 1.6F ? 4 : 2); i++) {
                level().addParticle(r.nextInt(4) == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.FLAME, getX() + (r.nextDouble() - 0.5) * 1.6,
                        getY() + 0.8 + r.nextDouble() * 3.2, getZ() + (r.nextDouble() - 0.5) * 1.6, 0.0, 0.03 + 0.02 * blaze, 0.0);
            }
            if (r.nextFloat() < 0.15F * blaze) level().addParticle(ParticleTypes.SMOKE, getX() + (r.nextDouble() - 0.5), getY() + 4.4, getZ() + (r.nextDouble() - 0.5), 0.0, 0.05, 0.0);
            if (onGround() && r.nextFloat() < 0.3F) {
                double ang = r.nextDouble() * Math.PI * 2, rad = 0.8 + r.nextDouble() * 0.6;
                level().addParticle(ParticleTypes.FLAME, getX() + Math.cos(ang) * rad, getY() + 0.05, getZ() + Math.sin(ang) * rad, 0.0, 0.01, 0.0);
            }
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

    /** Says one of his lines now (the CI's pictures, /tides). */
    public void sayForShow(String id) {
        speech.say(this, id);
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity killed) {
        if (killed instanceof Player) speech.say(this, "kill");
        return super.killedEntity(level, killed);
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && !isRemoved() && !dead) speech.say(this, "death");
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
        if (desk != null) tag.putLong("Desk", desk.asLong());
        tag.putInt("DeskMode", deskMode());
        tag.putBoolean("Drawn", drawn());
        tag.putBoolean("Calm", calm);
        tag.putBoolean("Phase2", phase2());
        tag.putInt("Inspect", inspectPhase);
        tag.putInt("InspectStep", inspectStep);
        speech.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        desk = tag.contains("Desk") ? BlockPos.of(tag.getLong("Desk")) : null;
        entityData.set(DESK_MODE, tag.getInt("DeskMode"));
        entityData.set(DRAWN, tag.getBoolean("Drawn"));
        calm = tag.getBoolean("Calm");
        inspectPhase = tag.getInt("Inspect");
        inspectStep = tag.getInt("InspectStep");
        entityData.set(SECOND, tag.getBoolean("Phase2"));
        if (phase2()) bossEvent.setColor(BossEvent.BossBarColor.YELLOW);
        speech.load(tag);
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
    /** How far a foe must get from him for him to let go (08/12). */
    private static final double KEEP = 128.0;

    private static <T extends net.minecraft.world.entity.ai.goal.target.TargetGoal> T stubborn(T goal) {
        goal.setUnseenMemoryTicks(20 * 60 * 5);
        return goal;
    }

    private class FightGoal extends Goal {
        private int repath;

        FightGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return t != null && t.isAlive() && deskMode() == DESK_NONE && action() != SIT_DOWN && action() != STAND_UP && !isPassenger();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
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
                cdInferno = phase2() ? 70 : 110;
                start(INFERNO, true);
            } else if (d <= 4.8 && Math.abs(up) < 3.0) {
                chainStep = 1;
                start(FANGS[0], true);
            } else if (bite && (!tide || random.nextBoolean())) {
                cdBite = phase2() ? 45 : 70;
                start(LAVA_BITE, true);
            } else if (tide) {
                cdTide = phase2() ? 80 : 120;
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
