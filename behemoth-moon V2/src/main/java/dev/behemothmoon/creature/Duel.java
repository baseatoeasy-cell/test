package dev.behemothmoon.creature;

import dev.behemothmoon.network.BMNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;

/**
 * v2.36.0 - the common fight of the great duels (Korvath, the Chief of the Legions, Thalven), written after Alexandre's
 * notes of 22/12: never standing still, blows chained without going back to rest, the choice made from where the foe is
 * and what he does, never the same thing twice nor two things in turn, the worst foe first, and a great blow that can
 * always be read and dodged once its direction is set.
 *
 * A move is a clip, a range, and beats on the clip's own clock (seconds). After its last beat a move may be left for the
 * next one at once (its "end"); the client fades from the pose on screen.
 */
public abstract class Duel extends BehemoonCreature implements Veilleur {

    /** Waiting for a challenge, asleep at its vigil, fighting, past the fight (its last scene). */
    public static final int WAITING = 0, ASLEEP = 1, FIGHT = 2, AFTER = 3;
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(Duel.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(Duel.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AIMED = SynchedEntityData.defineId(Duel.class, EntityDataSerializers.INT);

    protected final ServerBossEvent bar;
    protected final Voix voice;
    private Map<String, Move> table;
    protected Move cur;
    protected long since;
    protected float aim;
    private final Map<String, Long> ready = new HashMap<>();
    private final ArrayDeque<String> last = new ArrayDeque<>();
    private int series;
    private long restUntil;
    private int alone, unseen;
    protected int goal;
    private long rethink;
    /** Where it keeps its vigil (the block that called it), or null. */
    public BlockPos vigil;
    protected int struckLately;
    private int struckAt;

    protected Duel(EntityType<? extends BehemoonCreature> type, Level level, Voix.Factory voice, BossEvent.BossBarColor color) {
        super(type, level);
        this.voice = voice.make(this);
        setPersistenceRequired();
        bar = new ServerBossEvent(type.getDescription(), color, BossEvent.BossBarOverlay.NOTCHED_10);
        bar.setVisible(false);
        bar.setDarkenScreen(true);
    }

    @Override
    public BlockPos vigil() {
        return vigil;
    }

    @Override
    public void sleepAt(BlockPos stone) {
        vigil = stone;
        setMode(ASLEEP);
    }

    // ------------------------------------------------------------------ what each one is

    protected abstract void moves(List<Move> all);

    /** Life fractions under which phases 2, 3... begin. */
    protected abstract float[] thresholds();

    /** The bonus of a phase over the base (attack, armour, speed). */
    protected double bonus(int phase) {
        return switch (phase) {
            case 1 -> 0.15;
            case 2 -> 0.30;
            case 3 -> 0.40;
            default -> 0.0;
        };
    }

    /** How many blows it may chain, and its breath after them (ticks). */
    protected int chain(int phase) {
        return 1 + phase + random.nextInt(2);
    }

    protected int breath(int phase) {
        return 17 - 4 * phase;
    }

    /** The move that opens a phase. */
    protected abstract String opening(int phase);

    protected boolean enemy(LivingEntity e) {
        return e != this && e.isAlive() && (LegionBrain.prey(this, e) || getLastHurtByMob() == e && !LegionBrain.legion(e) && !(e instanceof Player p && (p.isCreative() || p.isSpectator())));
    }

    protected String guard() {
        return species().idle;
    }

    protected String rest() {
        return species().idle;
    }

    protected String asleepClip() {
        return rest();
    }

    /** It wakes at its vigil: the opening follows. */
    protected void woken() {
    }

    protected void phaseBegins(int phase) {
    }

    /** Under a quarter of its life (v2.38.0). */
    protected void presqueVaincu() {
    }

    /** Does this one accept the fight? (The Lord of the Legions chooses; the others always do.) */
    protected boolean accepte(LivingEntity by) {
        return true;
    }

    protected double wakeRange() {
        return 9.0;
    }

    /** Distance it wants to its foe between two blows. */
    protected double closeness() {
        return 2.6;
    }

    /** A wall between it and its foe for a while: what it does about it. */
    protected void obstructed(ServerLevel level, LivingEntity t) {
    }

    // ------------------------------------------------------------------ a move

    /** One thing that happens along a move, on the clip's clock. */
    public abstract static class Beat {
        final Set<Integer> hit = new HashSet<>();

        abstract void tick(float before, float now);

        void reset() {
            hit.clear();
        }
    }

    public static final class Move {
        final String id;
        final String clip;
        double min, max = 4.0;
        int weight = 4, cooldown = 60, phase = 1;
        float end = -1.0F, turn = 12.0F, turnTo = -1.0F;
        boolean blind, loop, only, air, crowd;
        String family = "";
        final List<String> then = new ArrayList<>();
        final List<Beat> beats = new ArrayList<>();
        BiPredicate<LivingEntity, Double> when;
        java.util.function.ToIntFunction<LivingEntity> more;
        String line;

        Move(String id, String clip) {
            this.id = id;
            this.clip = clip;
        }

        public Move range(double a, double b) {
            min = a;
            max = b;
            return this;
        }

        public Move weight(int w, int cd) {
            weight = w;
            cooldown = cd;
            return this;
        }

        public Move from(int p) {
            phase = p;
            return this;
        }

        /** Left for the next one from this time on; it may turn at this rate (degrees a tick) until its blow. */
        public Move end(float e) {
            end = e;
            return this;
        }

        public Move turn(float rate, float until) {
            turn = rate;
            turnTo = until;
            return this;
        }

        public Move then(String... ids) {
            then.addAll(List.of(ids));
            return this;
        }

        /** Only as the follow-up of another one. */
        public Move only() {
            only = true;
            return this;
        }

        public Move blind() {
            blind = true;
            return this;
        }

        public Move loop() {
            loop = true;
            return this;
        }

        public Move crowd() {
            crowd = true;
            return this;
        }

        public Move family(String f) {
            family = f;
            return this;
        }

        public Move when(BiPredicate<LivingEntity, Double> p) {
            when = p;
            return this;
        }

        public Move more(java.util.function.ToIntFunction<LivingEntity> f) {
            more = f;
            return this;
        }

        public Move says(String l) {
            line = l;
            return this;
        }

        public Move beat(Beat... b) {
            beats.addAll(List.of(b));
            return this;
        }
    }

    protected Move move(String id, String clip) {
        return new Move(id, clip);
    }

    // ------------------------------------------------------------------ beats

    /** A blow over a time of the clip: whoever is in the arc ahead is struck once. */
    protected Beat swing(float t0, float t1, double reach, double arc, double dmg, double push, double up, boolean heavy) {
        return new Beat() {
            @Override
            void tick(float before, float now) {
                if (now < t0 || before >= t1) {
                    return;
                }
                for (LivingEntity e : around(reach + 2.0)) {
                    if (!hit.contains(e.getId()) && within(e, reach, arc)) {
                        hit.add(e.getId());
                        strike(e, dmg, push, up, heavy);
                    }
                }
            }
        };
    }

    /** A ring that runs out on the ground from a point ahead, at its time: jumped over, or outrun. */
    protected Beat wave(float t0, float seconds, double ahead, double radius, double dmg, double far, double push, double up, boolean heavy) {
        return new Beat() {
            Vec3 c;

            @Override
            void reset() {
                super.reset();
                c = null;
            }

            @Override
            void tick(float before, float now) {
                if (now < t0 || before > t0 + seconds) {
                    return;
                }
                if (c == null) {
                    c = position().add(ahead(aim).scale(ahead));
                    if (level() instanceof ServerLevel w && heavy) {
                        BMNetwork.shake(w, c, (float) radius * 2.4F, 2.0F, 12);
                    }
                }
                double f = Mth.clamp((now - t0) / seconds, 0, 1), r = radius * (1 - (1 - f) * (1 - f)), r0 = r - radius * 0.34;
                for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(radius + 1, 3, radius + 1), Duel.this::enemy)) {
                    Vec3 v = e.position().subtract(c);
                    double d = v.horizontalDistance() - e.getBbWidth() * 0.5;
                    if (hit.contains(e.getId()) || d > r || d < r0 && d > 1.4 || v.y > 1.1 || v.y < -2.2) {
                        continue;
                    }
                    hit.add(e.getId());
                    strikeFrom(c, e, d < 1.7 ? dmg : dmg * far, push, up, heavy && d < 1.7);
                }
            }
        };
    }

    /** Once, at its time. */
    protected Beat at(float t, Runnable what) {
        return new Beat() {
            boolean done;

            @Override
            void reset() {
                done = false;
            }

            @Override
            void tick(float before, float now) {
                if (!done && now >= t) {
                    done = true;
                    what.run();
                }
            }
        };
    }

    public interface Span {
        void run(float before, float now);
    }

    protected Beat during(float t0, float t1, Span what) {
        return new Beat() {
            @Override
            void tick(float before, float now) {
                if (now >= t0 && before < t1) {
                    what.run(Math.max(t0, before), Math.min(t1, now));
                }
            }
        };
    }

    /** Carried forward toward its foe, stopping short of it. */
    protected Beat dash(float t0, float t1, double length, double stop) {
        return new Beat() {
            double left = -1;

            @Override
            void reset() {
                left = -1;
            }

            @Override
            void tick(float before, float now) {
                if (now < t0 || before >= t1) {
                    return;
                }
                LivingEntity t = getTarget();
                if (left < 0) {
                    left = t == null ? length * 0.5 : Mth.clamp(flat(t) - stop, 0, length);
                }
                double step = left * Mth.clamp((Math.min(now, t1) - Math.max(before, t0)) / Math.max(0.05, t1 - Math.max(before, t0)), 0, 1);
                left -= step;
                Vec3 was = position();
                Duel.this.move(MoverType.SELF, ahead(aim).scale(step));
                if (horizontalCollision && position().distanceToSqr(was) < step * step * 0.2) {
                    left = 0;
                }
            }
        };
    }

    protected Vec3 leapFrom, leapTo;

    /** A leap to where its foe will be: the landing is settled three quarters of the way, and shown. */
    protected Beat leap(float t0, float t1, double length, double height, double stop) {
        return new Beat() {
            @Override
            void reset() {
                leapFrom = null;
                leapTo = null;
            }

            @Override
            void tick(float before, float now) {
                if (now < t0 || before >= t1 + 0.04F) {
                    if (before >= t1) {
                        setNoGravity(false);
                    }
                    return;
                }
                if (leapFrom == null) {
                    leapFrom = position();
                }
                float u = Mth.clamp((now - t0) / (t1 - t0), 0, 1);
                LivingEntity t = getTarget();
                if (leapTo == null || u < 0.55F) {
                    Vec3 to = t == null ? leapFrom.add(ahead(aim).scale(4)) : t.position().add(new Vec3(t.getX() - t.xo, 0, t.getZ() - t.zo).scale((1 - u) * (t1 - t0) * 14));
                    Vec3 f = new Vec3(to.x - leapFrom.x, 0, to.z - leapFrom.z);
                    double len = f.length(), go = Mth.clamp(len - stop, 0, length);
                    Vec3 spot = len < 0.01 ? leapFrom : leapFrom.add(f.scale(go / len));
                    spot = new Vec3(spot.x, ground(spot.x, Math.max(to.y, leapFrom.y) + 1.0, spot.z, leapFrom.y), spot.z);
                    leapTo = leapTo == null ? spot : leapTo.lerp(spot, 0.4);
                    if (t != null) {
                        aim = Mth.approachDegrees(aim, yawTo(t.position()), 12);
                    }
                }
                double rise = height + Math.max(0, leapTo.y - leapFrom.y) * 0.6;
                Vec3 want = leapFrom.lerp(leapTo, u).add(0, 4 * rise * u * (1 - u), 0);
                setNoGravity(u < 1);
                setDeltaMovement(Vec3.ZERO);
                Duel.this.move(MoverType.SELF, want.subtract(position()));
                fallDistance = 0;
                if (u >= 1) {
                    setNoGravity(false);
                }
            }
        };
    }

    private double ground(double x, double top, double z, double fallback) {
        BlockPos.MutableBlockPos q = BlockPos.containing(x, top, z).mutable();
        for (int i = 0; i < 12; i++, q.move(0, -1, 0)) {
            var s = level().getBlockState(q).getCollisionShape(level(), q);
            if (!s.isEmpty()) {
                return q.getY() + s.max(net.minecraft.core.Direction.Axis.Y);
            }
        }
        return fallback;
    }

    // ------------------------------------------------------------------ space

    protected static Vec3 ahead(float yaw) {
        return Vec3.directionFromRotation(0, yaw);
    }

    protected double flat(LivingEntity t) {
        return Math.max(0, t.position().subtract(position()).horizontalDistance() - t.getBbWidth() * 0.5);
    }

    protected List<LivingEntity> around(double r) {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r, Math.min(r, 5), r), this::enemy);
    }

    protected boolean within(LivingEntity e, double reach, double arc) {
        Vec3 to = e.position().subtract(position());
        double d = to.horizontalDistance() - e.getBbWidth() * 0.5;
        if (d > reach || to.y > getBbHeight() + 0.6 || to.y < -2.4) {
            return false;
        }
        if (arc < 360 && d > 0.6 && Math.abs(Mth.wrapDegrees(yawTo(e.position()) - aim)) > arc * 0.5) {
            return false;
        }
        return LegionBrain.clear(level(), position().add(0, getBbHeight() * 0.5, 0), e.position().add(0, e.getBbHeight() * 0.5, 0), this)
                || LegionBrain.clear(level(), position().add(0, getBbHeight() * 0.8, 0), e.getEyePosition(), this);
    }

    // ------------------------------------------------------------------ a blow

    protected double power() {
        return getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    protected boolean strike(LivingEntity e, double mult, double push, double up, boolean heavy) {
        return strikeFrom(position(), e, mult, push, up, heavy);
    }

    /**
     * A light blow is stopped by a shield; a great one breaks the guard (five seconds without the shield) and still
     * goes through by half.
     */
    protected boolean strikeFrom(Vec3 from, LivingEntity e, double mult, double push, double up, boolean heavy) {
        if (!enemy(e)) {
            return false;
        }
        DamageSource src = damageSources().mobAttack(this);
        double amount = power() * mult;
        boolean held = e.isBlocking() && e.isDamageSourceBlocked(src);
        if (held && heavy && e instanceof Player p) {
            var shield = p.getUseItem();
            var hand = p.getUsedItemHand();
            p.getCooldowns().addCooldown(shield.getItem(), 100);
            shield.hurtAndBreak(48, p, w -> w.broadcastBreakEvent(hand));
            p.stopUsingItem();
            level().broadcastEntityEvent(p, (byte) 30);
            amount *= 0.5;
        }
        e.invulnerableTime = 0;
        boolean hurt = e.hurt(src, (float) amount);
        double res = 1.0 - 0.8 * Mth.clamp(e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1);
        if (push != 0 || up != 0) {
            Vec3 away = e.position().subtract(from).multiply(1, 0, 1);
            away = away.lengthSqr() < 1.0E-4 ? ahead(aim) : away.normalize();
            double k = held && !heavy ? 0.45 : 1.0;
            e.setDeltaMovement(e.getDeltaMovement().scale(0.3).add(away.scale(push * res * k)).add(0, up * Math.max(0.35, res) * k + (push > 0 ? 0.08 : 0), 0));
            e.hurtMarked = true;
        }
        if (hurt && e instanceof ServerPlayer p && !p.isAlive()) {
            voice.remark("mort");
        }
        LegionBrain.trace(baseSpecies().id + " strikes " + e.getType().toShortString() + String.format(" x%.2f = %.1f%s", mult, amount, held ? " (shield)" : ""));
        return hurt;
    }

    protected void sound(String kind, Vec3 at, float volume, float pitch) {
        var s = sound(kind);
        if (s != null) {
            level().playSound(null, at.x, at.y, at.z, s, SoundSource.HOSTILE, volume, pitch);
        }
    }

    // ------------------------------------------------------------------ state

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(MODE, WAITING);
        entityData.define(PHASE, 0);
        entityData.define(AIMED, -1);
    }

    @Override
    protected void registerGoals() {
    }

    public int mode() {
        return entityData.get(MODE);
    }

    protected void setMode(int m) {
        entityData.set(MODE, m);
    }

    public int phase() {
        return entityData.get(PHASE);
    }

    /** Whom it is after (client: its light, its signs). */
    public LivingEntity aimed() {
        return level().getEntity(entityData.get(AIMED)) instanceof LivingEntity e ? e : null;
    }

    private static final UUID[] BOOST = {UUID.fromString("0f3a4a52-8f2b-4e0c-9a51-24be1f3a6d01"), UUID.fromString("0f3a4a52-8f2b-4e0c-9a51-24be1f3a6d02"), UUID.fromString("0f3a4a52-8f2b-4e0c-9a51-24be1f3a6d03")};

    protected void setPhase(int p) {
        boost(p);
        if (p > 0) {
            phaseBegins(p);
        }
    }

    protected void boost(int p) {
        entityData.set(PHASE, p);
        Attribute[] a = {Attributes.ATTACK_DAMAGE, Attributes.ARMOR, Attributes.MOVEMENT_SPEED};
        for (int i = 0; i < 3; i++) {
            var in = getAttribute(a[i]);
            if (in != null) {
                in.removeModifier(BOOST[i]);
                if (bonus(p) > 0) {
                    in.addTransientModifier(new AttributeModifier(BOOST[i], "duel phase", bonus(p), AttributeModifier.Operation.MULTIPLY_TOTAL));
                }
            }
        }
    }

    @Override
    public double walkModifier() {
        return super.walkModifier() * Math.sqrt(1 + bonus(phase()));
    }

    @Override
    public double runModifier() {
        return super.runModifier() * Math.sqrt(1 + bonus(phase()));
    }

    public Move move(String id) {
        if (table == null) {
            List<Move> l = new ArrayList<>();
            moves(l);
            table = new java.util.LinkedHashMap<>();
            l.forEach(m -> table.put(m.id, m));
        }
        return table.get(id);
    }

    public boolean doing(String id) {
        return cur != null && cur.id.equals(id);
    }

    /** The challenge. */
    public void challenge(LivingEntity by) {
        if (level().isClientSide || !isAlive() || mode() == FIGHT || mode() == AFTER || !accepte(by)) {
            return;
        }
        boolean wasAsleep = mode() == ASLEEP;
        setMode(FIGHT);
        asleep = false;
        alone = 0;
        goal = 1;
        series = 0;
        restUntil = 0;
        last.clear();
        ready.clear();
        if (by != null && enemy(by)) {
            setTarget(by);
        }
        if (wasAsleep) {
            woken();
        }
        bar.setVisible(true);
    }

    protected void title(String name) {
        if (level() instanceof ServerLevel w) {
            for (ServerPlayer p : w.players()) {
                if (distanceToSqr(p) < 48 * 48) {
                    p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 51, 14));
                    p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(name).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
                }
            }
        }
    }

    /** Nobody left to fight: its strength back, and back to where it waited. */
    protected void giveUp() {
        cur = null;
        goal = 0;
        setPhase(0);
        setTarget(null);
        setHealth(getMaxHealth());
        bar.setVisible(false);
        voice.reset();
        Menace.forget(this);
        setNoGravity(false);
        entityData.set(AIMED, -1);
        if (vigil != null) {
            moveTo(vigil.getX() + 0.5, vigil.getY() + 1.0, vigil.getZ() + 0.5, getYRot(), 0);
            setMode(ASLEEP);
        } else {
            setMode(WAITING);
        }
    }

    @Override
    public InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (p.isSpectator() || mode() == AFTER) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide && hand == InteractionHand.MAIN_HAND) {
            challenge(p);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** What a blow becomes (a parry); negative: refused. */
    protected float received(DamageSource source, float amount) {
        return amount;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && isAlive()) {
            if (source.getEntity() instanceof LivingEntity l && (enemy(l) || l instanceof Player p && !p.isCreative())) {
                challenge(l);
                if (tickCount - struckAt > 40) {
                    struckLately = 0;
                }
                struckAt = tickCount;
                struckLately++;
            }
            amount = received(source, amount);
            if (amount < 0) {
                return false;
            }
        }
        return super.hurt(source, amount);
    }

    // ------------------------------------------------------------------ the fight

    public void loop(String clip) {
        if (!clip().equals(clip) || !clipLoops()) {
            play(clip, true);
        }
    }

    protected float now() {
        return (level().getGameTime() - since) / 20.0F;
    }

    public void begin(String id) {
        Move m = move(id);
        if (m == null || !species().has(m.clip)) {
            return;
        }
        if (cur != null) {
            leave();
        }
        cur = m;
        since = level().getGameTime();
        LivingEntity t = getTarget();
        aim = getYRot();
        if (t != null) {
            aim = Mth.approachDegrees(aim, yawTo(t.position()), 40);
        }
        for (Beat b : m.beats) {
            b.reset();
        }
        getNavigation().stop();
        ready.put(id, since + (long) (m.cooldown * (1.0 - 0.18 * Math.max(0, phase() - 1))));
        if (m.weight > 0) {
            last.addFirst(id);
            while (last.size() > 4) {
                last.removeLast();
            }
        }
        if (m.line != null) {
            voice.again(m.line);
        }
        play(m.clip, m.loop);
        LegionBrain.trace(baseSpecies().id + " begins " + id + (t == null ? "" : String.format(" at %.1f from %s", (double) distanceTo(t), t.getType().toShortString())) + " phase " + phase());
    }

    /** The move under way is left (done, or cut for another one). */
    protected void leave() {
        cur = null;
        setNoGravity(false);
    }

    protected boolean available(String id) {
        return level().getGameTime() >= ready.getOrDefault(id, 0L);
    }

    protected void delay(String id, int ticks) {
        ready.merge(id, level().getGameTime() + ticks, Math::max);
    }

    /** The move that fits: the distance, the sight, what was just done; null when none does. */
    private Move choose(LivingEntity t, boolean chained) {
        double d = flat(t);
        boolean sees = hasLineOfSight(t);
        move("");
        List<Move> ok = new ArrayList<>();
        List<Integer> w = new ArrayList<>();
        int total = 0;
        String a = last.peekFirst(), b = last.size() > 1 ? new ArrayList<>(last).get(1) : null, c = last.size() > 2 ? new ArrayList<>(last).get(2) : null;
        Move before = a == null ? null : table.get(a);
        for (Move m : table.values()) {
            if (m.weight <= 0 || m.phase > phase() || !available(m.id) || d < m.min || d > m.max || !sees && !m.blind || !onGround() && !m.air) {
                continue;
            }
            boolean follows = chained && before != null && before.then.contains(m.id);
            if (m.only && !follows || m.when != null && !m.when.test(t, d)) {
                continue;
            }
            if (m.id.equals(a) || m.id.equals(b) && a != null && a.equals(c)) {
                continue; // (never twice, nor two in turn)
            }
            int k = m.weight * 4;
            if (follows) {
                k *= 5;
            }
            if (m.id.equals(b)) {
                k /= 3;
            }
            if (before != null && !m.family.isEmpty() && m.family.equals(before.family)) {
                k /= 2;
            }
            if (m.crowd) {
                int n = around(4.5).size();
                k = n >= 3 ? k * 4 : n == 2 ? k * 2 : k / 2;
            }
            if (m.more != null) {
                k += 4 * m.more.applyAsInt(t);
            }
            if (k > 0) {
                ok.add(m);
                w.add(k);
                total += k;
            }
        }
        if (total == 0) {
            return null;
        }
        int r = random.nextInt(total);
        for (int i = 0; i < ok.size(); i++) {
            r -= w.get(i);
            if (r < 0) {
                return ok.get(i);
            }
        }
        return null;
    }

    private boolean anyPlayer(double r) {
        for (Player p : level().players()) {
            if (p.isAlive() && !p.isSpectator() && !p.isCreative() && p.distanceToSqr(this) < r * r) {
                return true;
            }
        }
        return false;
    }

    private void retarget() {
        LivingEntity t = getTarget();
        boolean good = t != null && t.isAlive() && t.level() == level() && enemy(t) && distanceToSqr(t) < 46 * 46;
        LivingEntity worst = Menace.worst(this, 40, this::enemy);
        if (worst != null && worst != t && (!good || Menace.of(this, worst) > Menace.of(this, t) * 1.25 + 6)) {
            setTarget(worst);
        } else if (!good) {
            LivingEntity n = Menace.nearest(this, 40, this::enemy);
            if (n == null) {
                for (Player p : level().players()) {
                    if (enemy(p) && distanceToSqr(p) < 40 * 40) {
                        n = p;
                    }
                }
            }
            setTarget(n);
        }
        entityData.set(AIMED, getTarget() == null ? -1 : getTarget().getId());
    }

    /** While it is past its fight, or for a scene of its own: true when it holds the clip itself. */
    protected boolean scene(ServerLevel level) {
        return false;
    }

    @Override
    protected void updateClip() {
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        if (mode() == AFTER || scene(level)) {
            return;
        }
        long now = level.getGameTime();
        if (mode() != FIGHT) {
            getNavigation().stop();
            asleep = mode() == ASLEEP;
            loop(mode() == ASLEEP ? asleepClip() : rest());
            if (mode() == ASLEEP && tickCount % 5 == 0) {
                for (Player p : level.players()) {
                    if (enemy(p) && p.distanceToSqr(this) < wakeRange() * wakeRange() && hasLineOfSight(p)) {
                        challenge(p);
                        break;
                    }
                }
            }
            return;
        }
        bar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1));
        float[] th = thresholds();
        for (int i = 0; i < th.length; i++) {
            if (getHealth() <= getMaxHealth() * th[i]) {
                goal = Math.max(goal, i + 2);
            }
        }
        if (now >= rethink) {
            rethink = now + 10;
            retarget();
        }
        LivingEntity t = getTarget();
        if (t == null && !anyPlayer(46)) {
            if (++alone > 200) {
                giveUp();
                return;
            }
        } else {
            alone = 0;
        }
        if (tickCount % 20 == 0) {
            voice.watch(t, t == null ? 0 : distanceTo(t));
            if (getHealth() < getMaxHealth() * 0.12F) {
                voice.once("fin");
            } else if (getHealth() < getMaxHealth() * 0.24F) {
                presqueVaincu();
            }
        }
        if (cur != null) {
            idle = 0;
            run(level, t, now);
            return;
        }
        if (goal > phase() && onGround()) {
            next(phase() + 1);
            return;
        }
        if (t == null) {
            getNavigation().stop();
            loop(guard());
            return;
        }
        if (now >= restUntil) {
            Move m = choose(t, false);
            if (m != null && Math.abs(Mth.wrapDegrees(yawTo(t.position()) - getYRot())) < 70) {
                series = chain(phase()) - 1;
                begin(m.id);
                return;
            }
        }
        // two seconds and a half without a blow (a pit, a ledge, a foe perched out of reach): he leaps at him
        if (now >= restUntil && ++idle > 50 && flat(t) < 24 && distanceToSqr(t) > 2.2 * 2.2 && move(bounding()) != null) {
            idle = 0;
            series = chain(phase()) - 1;
            begin(bounding());
            return;
        }
        stalk(level, t, now);
    }

    protected void next(int phase) {
        begin(opening(phase));
        if (cur == null) {
            setPhase(phase);
        }
    }

    private void run(ServerLevel level, LivingEntity t, long nowTick) {
        Move m = cur;
        float now = now(), before = Math.max(0, now - 0.05F), dur = species().duration(m.clip);
        if (now == 0) {
            before = -0.05F;
        }
        if (t != null && (m.turnTo < 0 || now < m.turnTo) && m.turn > 0) {
            aim = Mth.approachDegrees(aim, yawTo(t.position()), m.turn);
        }
        setYRot(aim);
        yBodyRot = aim;
        yHeadRot = aim;
        for (Beat b : m.beats) {
            b.tick(before, now);
            if (cur != m || !isAlive()) {
                return;
            }
        }
        boolean over = !m.loop && now >= dur - 0.02F;
        if (!m.loop && m.end >= 0 && now >= m.end && onGround()) {
            if (goal > phase()) {
                leave();
                next(phase() + 1);
                return;
            }
            if (series > 0 && t != null) {
                Move n = choose(t, true);
                if (n != null) {
                    series--;
                    begin(n.id);
                    return;
                }
                if (flat(t) > closeness() + 2.5) {
                    over = true; // (out of reach: after him at once)
                    restUntil = nowTick;
                }
            } else if (series <= 0) {
                over |= now >= m.end + 0.25F;
            }
        }
        if (over) {
            finish(nowTick);
        }
    }

    /** The end of a series: a short breath, on its feet. */
    protected void finish(long now) {
        boolean spent = series <= 0;
        leave();
        series = 0;
        restUntil = Math.max(restUntil, now + (spent ? breath(phase()) + random.nextInt(5) : 2));
    }

    /** Between two blows: after its foe, at a run from afar, at a walk when close; never planted there. */
    /** The leap that takes him out of a hole or up to a foe, whatever its rest. */
    protected String bounding() {
        return "plongeon";
    }

    private int idle;

    private void stalk(ServerLevel level, LivingEntity t, long now) {
        double d = flat(t);
        boolean sees = hasLineOfSight(t);
        unseen = sees && Math.abs(t.getY() - getY()) < 3 ? 0 : unseen + 1;
        if (unseen > 14 && unseen % 6 == 0) {
            obstructed(level, t);
        }
        boolean resting = now < restUntil;
        if (d > closeness() || !sees) {
            boolean fast = d > (resting ? 7 : 4.2);
            if (tickCount % 4 == 0 || getNavigation().isDone()) {
                getNavigation().moveTo(t, fast ? runModifier() : walkModifier() * (resting ? 1.0 : 1.35));
            }
            if (getNavigation().isDone() && d > closeness() + 0.6 && onGround()) {
                // no way on foot: straight at him all the same
                faceYaw(yawTo(t.position()), 16);
                Vec3 v = ahead(yawTo(t.position())).scale(0.17 * (1 + bonus(phase())));
                Duel.this.move(MoverType.SELF, new Vec3(v.x, 0, v.z));
            }
            float g = groundSpeed();
            loop(g < 0.15F && getNavigation().isDone() ? guard() : g > (species().walkSpeed + species().runSpeed) * 0.45F ? species().run : species().walk);
            if (getNavigation().isDone()) {
                faceYaw(yawTo(t.position()), 16);
            }
        } else {
            getNavigation().stop();
            faceYaw(yawTo(t.position()), 16);
            loop(guard());
        }
    }

    // ------------------------------------------------------------------ the rest

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
        bar.addPlayer(p);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        bar.removePlayer(p);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (bar != null) {
            bar.removeAllPlayers();
        }
        super.remove(reason);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            bar.setVisible(false);
            setNoGravity(false);
            if (vigil != null) {
                dev.behemothmoon.block.VeilleBlock.fallen(level(), vigil);
            }
            dev.behemothmoon.block.VeilleBlock.victory(this, baseSpecies().id);
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("DuelMode", mode());
        tag.putInt("DuelPhase", phase());
        tag.putInt("DuelGoal", goal);
        if (vigil != null) {
            tag.putLong("DuelVigil", vigil.asLong());
        }
        voice.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setMode(tag.getInt("DuelMode"));
        goal = tag.getInt("DuelGoal");
        vigil = tag.contains("DuelVigil") ? BlockPos.of(tag.getLong("DuelVigil")) : null;
        voice.load(tag);
        if (tag.contains("DuelPhase")) {
            boost(tag.getInt("DuelPhase"));
        }
        bar.setVisible(mode() == FIGHT);
        setNoGravity(false);
    }
}
