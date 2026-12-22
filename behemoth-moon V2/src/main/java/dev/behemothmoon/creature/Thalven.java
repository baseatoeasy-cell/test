package dev.behemothmoon.creature;

import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.registry.ModCreatures;
import dev.behemothmoon.val.Causerie;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * v2.36.0 - Thalven, who led the Crescent (ChatGPT's lot "La griffe et l'éclipse", 22/12): beaten by the Lord of the Legions, he
 * let the stone close over him under an isle so as to hurt none of his own. His body and his gestures are the film's own
 * (tools/v236/thalven_corps.py turns its drawing into a model), its rhythm too; the fight is written on Duel. Three phases:
 * the fallen chief, the cursed resonance (60 %), the eclipse within (30 %). Beaten, he is freed: the traveller he was gets up
 * (VoyageurLibere). He never touches a chest, and his people have nothing to fear from him.
 */
public final class Thalven extends Duel {
    /** Film time of the two waves' safe ways: their middle, to one side of where he faces then the other, and half their opening. */
    public static final double COULOIR = 0.497, OUVERTURE = 0.414, VITESSE = 10.4;
    public static final float[] ONDES = {1.20F, 2.70F}, GEODES = {1.20F, 1.45F, 1.70F};
    public static final float LANCE = 0.441F;
    private final Set<UUID> temoins = new HashSet<>();
    private DamageSource fin;

    public Thalven(EntityType<? extends BehemoonCreature> type, Level level) {
        super(type, level, w -> new Voix(w, "thalven", 0xC58CFF, 0xF3C778, 0xEADCF8), BossEvent.BossBarColor.PURPLE);
    }

    /** A point of his own drawing (+Z ahead, +X on his left hand) in the world. */
    public static Vec3 vers(double x, double y, double z, Vec3 from, float yaw) {
        double r = Math.toRadians(yaw), c = Math.cos(r), s = Math.sin(r);
        return from.add(x * c - z * s, y, x * s + z * c);
    }

    private Vec3 vers(double x, double y, double z) {
        return vers(x, y, z, position(), aim);
    }

    // ------------------------------------------------------------------ what he is

    @Override
    protected float[] thresholds() {
        return new float[]{0.6F, 0.3F};
    }

    @Override
    protected double bonus(int phase) {
        return phase >= 3 ? 0.32 : phase == 2 ? 0.16 : 0;
    }

    @Override
    protected String opening(int phase) {
        return phase == 1 ? "eveil" : phase == 2 ? "resonance" : "eclipse";
    }

    @Override
    protected String rest() {
        return "thalven.sommeil";
    }

    @Override
    protected double wakeRange() {
        return 10.8;
    }

    @Override
    protected double closeness() {
        return 3.0;
    }

    @Override
    protected int chain(int p) {
        return p + random.nextInt(2);
    }

    @Override
    protected int breath(int p) {
        return 18 - 4 * p;
    }

    /** Players, and whoever hurts him; never the Crescent, nor anyone who leaves his cave alone. */
    @Override
    protected boolean enemy(LivingEntity e) {
        if (e == this || !e.isAlive() || e instanceof Villager || e instanceof VoyageurLibere) {
            return false;
        }
        if (vigil != null && e.distanceToSqr(Vec3.atCenterOf(vigil)) > 30 * 30) {
            return false;
        }
        return e instanceof Player p ? !p.isCreative() && !p.isSpectator() : e == getLastHurtByMob() || e instanceof net.minecraft.world.entity.Mob m && m.getTarget() == this;
    }

    @Override
    protected void moves(List<Move> all) {
        // the three changes: whoever stands near is thrown back
        all.add(move("eveil", "thalven.eveil").weight(0, 0).turn(8, 0.8F).beat(at(0.35F, () -> voice.once("defi")), pulse(1.09F, 1)));
        all.add(move("resonance", "thalven.resonance").weight(0, 0).turn(8, 0.8F).beat(at(0.2F, () -> voice.once("resonance")), pulse(1.0F, 2)));
        all.add(move("eclipse", "thalven.eclipse").weight(0, 0).turn(8, 0.8F).beat(at(0.2F, () -> voice.once("eclipse")), pulse(1.0F, 3)));

        // the claw
        all.add(move("balayage", "thalven.balayage").range(0, 6.6).weight(6, 28).end(0.70F).turn(12, 0.40F).family("griffe").then("remontee", "faille", "egide", "charge")
                .beat(dash(0.04F, 0.42F, 4.2, 2.8), swing(0.40F, 0.60F, 5.6, 200, 1.0, 0.8, 0.15, false)));
        all.add(move("remontee", "thalven.remontee").range(0, 5.8).weight(5, 40).end(1.02F).turn(13, 0.46F).family("griffe").then("balayage", "bond", "constellation", "croissant")
                .beat(dash(0.30F, 0.60F, 2.6, 2.6), swing(0.54F, 0.74F, 5.2, 130, 1.15, 0.5, 0.80, true)));
        all.add(move("faille", "thalven.faille").range(2, 15).weight(5, 130).end(1.0F).turn(9, 0.38F).family("sol").then("bond", "balayage", "rappel").beat(rift()));
        all.add(move("bond", "thalven.bond").range(5, 19).weight(6, 140).blind().end(1.24F).turn(12, 0.25F).family("saut").then("balayage", "remontee", "faille")
                .beat(leap(0.30F, 1.04F, 18, 4.2, 2.4), wave(1.06F, 0.26F, 0.4, 5.4, 1.4, 0.65, 1.2, 0.5, true)));
        all.add(move("breche", "thalven.breche").range(0, 9).weight(1, 110).blind().end(0.86F).turn(10, 0.40F).family("griffe").then("balayage", "geodes")
                .when((t, d) -> !hasLineOfSight(t)).more(t -> 10).beat(dash(0.26F, 0.56F, 4.0, 2.2), at(0.56F, this::breach), swing(0.50F, 0.66F, 5.0, 100, 1.2, 1.3, 0.3, true)));
        all.add(move("geodes", "thalven.geodes").range(4, 26).weight(4, 190).blind().end(1.86F).turn(7, 1.0F).family("ciel").then("bond", "charge", "croissant").beat(geodes()));
        all.add(move("rappel", "thalven.rappel").range(6, 20).weight(4, 260).end(1.60F).turn(9, 0.74F).family("main").then("balayage", "remontee").beat(recall()));
        all.add(move("egide", "thalven.egide").range(0, 9).weight(1, 150).end(1.0F).turn(14, 0.9F).family("garde").then("croissant", "balayage", "remontee").more(t -> struckLately >= 2 ? 16 : t.isUsingItem() && distanceTo(t) > 5 ? 8 : 0));

        // from the second phase
        all.add(move("croissant", "thalven.croissant").range(5, 24).weight(6, 170).from(2).end(2.0F).turn(9, 0.28F).family("lame").then("bond", "charge", "faille").beat(crescent()));
        // from the third
        all.add(move("constellation", "thalven.constellation").range(4, 26).weight(6, 230).blind().from(3).end(2.0F).turn(6, 0.8F).family("ciel").then("charge", "bond").beat(lances()));
        all.add(move("charge", "thalven.charge").range(5, 20).weight(6, 150).from(3).end(1.02F).turn(11, 0.16F).family("saut").then("remontee", "balayage", "egide")
                .beat(dash(0.14F, 0.78F, 17, 2.4), swing(0.66F, 0.90F, 4.8, 100, 1.55, 2.0, 0.35, true)));
        all.add(move("onde", "thalven.onde").range(0, 20).weight(11, 700).blind().from(3).end(3.6F).turn(0, 0).family("onde").says("onde").beat(waves()));
    }

    // ------------------------------------------------------------------ his phases

    private Beat pulse(float t, int phase) {
        return at(t, () -> {
            if (phase() < phase) {
                setPhase(phase);
            }
            if (phase == 1) {
                eclore();
            }
            for (LivingEntity e : around(5.5 + 1.5 * phase)) {
                strike(e, 0.3, 1.4 + 0.3 * phase, 0.4, false);
            }
            if (level() instanceof ServerLevel w) {
                BMNetwork.shake(w, position(), 26, 2.0F + 0.4F * phase, 18);
            }
        });
    }

    /** The amethyst that had closed over him, around his stone, flies to pieces: the hall is clear for the fight. */
    private void eclore() {
        if (vigil == null || !(level() instanceof ServerLevel w)) {
            return;
        }
        int seen = 0;
        for (BlockPos q : BlockPos.betweenClosed(vigil.offset(-6, 1, -6), vigil.offset(6, 8, 6))) {
            var st = w.getBlockState(q);
            double d = Math.hypot(q.getX() - vigil.getX(), q.getZ() - vigil.getZ());
            if (d < 6 && dev.behemothmoon.worldgen.SanctuaireTrait.gangue(st)) {
                w.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                if (seen++ % 2 == 0) {
                    w.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, st), q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5, 9, 0.3, 0.3, 0.3, 0.2);
                }
            }
        }
        if (seen > 0) {
            sound("cristal", position(), 2.0F, 0.7F);
            sound("cristal", position(), 1.6F, 1.0F);
        }
    }

    @Override
    protected void phaseBegins(int p) {
        bar.setName(net.minecraft.network.chat.Component.translatable("behemothmoon.thalven.phase" + p));
        bar.setColor(p == 3 ? BossEvent.BossBarColor.YELLOW : p == 2 ? BossEvent.BossBarColor.PINK : BossEvent.BossBarColor.PURPLE);
        if (p == 3) {
            delay("onde", 120);
        }
        if (p == 1 && level() instanceof ServerLevel w) {
            for (ServerPlayer s : w.players()) {
                if (distanceToSqr(s) < 48 * 48) {
                    s.connection.send(new ClientboundSetTitlesAnimationPacket(8, 51, 14));
                    s.connection.send(new ClientboundSetTitleTextPacket(getType().getDescription().copy().withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD)));
                }
            }
        }
    }

    // ------------------------------------------------------------------ the ground

    /** The crystals that come up in a line ahead of the claw: 14 blocks, two wide; aside, nothing. */
    private Beat rift() {
        return new Beat() {
            Vec3 from;
            float way;

            @Override
            protected void reset() {
                super.reset();
                from = null;
            }

            @Override
            protected void tick(float before, float now) {
                if (now < 0.46F || before > 0.95F || !(level() instanceof ServerLevel w)) {
                    return;
                }
                if (from == null) {
                    from = position();
                    way = aim;
                    BMNetwork.shake(w, position(), 16, 2.0F, 12);
                }
                double far = 1.6 + 13.0 * Mth.clamp((now - 0.46) / 0.40, 0, 1);
                Vec3 f = ahead(way);
                for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(from, from.add(f.scale(far))).inflate(2.2, 3, 2.2), Thalven.this::enemy)) {
                    Vec3 v = e.position().subtract(from);
                    double z = v.x * f.x + v.z * f.z, x = Math.abs(v.x * f.z - v.z * f.x) - e.getBbWidth() * 0.5;
                    if (z > 0.6 && z < far + 0.4 && x < 1.15 && v.y < 2.4 && v.y > -2 && hit.add(e.getId())) {
                        strikeFrom(from, e, 1.2, 0.35, 0.70, z < 5);
                    }
                }
            }
        };
    }

    /** What his fist opens in a wall: ordinary stone and earth, never a chest nor any block that holds something. */
    private void breach() {
        if (!(level() instanceof ServerLevel w)) {
            return;
        }
        int left = 20;
        for (int y = 0; y <= 4; y++) {
            for (int z = 2; z <= 4; z++) {
                for (int x = -1; x <= 1; x++) {
                    if (left > 0 && Autorite.breach(w, this, BlockPos.containing(vers(x, y + 0.3, z)))) {
                        left--;
                    }
                }
            }
        }
    }

    @Override
    protected String bounding() {
        return "bond";
    }

    @Override
    protected void obstructed(ServerLevel level, LivingEntity t) {
        if (available("breche") && flat(t) < 9) {
            begin("breche");
        }
    }

    // ------------------------------------------------------------------ from above

    /** Three geodes: each mark is set where his foe is, and stays there; 0.85 s to leave it. */
    private Beat geodes() {
        return new Beat() {
            final Vec3[] at = new Vec3[3];

            @Override
            protected void reset() {
                super.reset();
                at[0] = at[1] = at[2] = null;
            }

            @Override
            protected void tick(float before, float now) {
                LivingEntity t = getTarget();
                for (int i = 0; i < 3; i++) {
                    if (at[i] == null && now >= GEODES[i] - 0.85F && t != null) {
                        at[i] = sol(t.position());
                        signe(SIGNE_GEODE, List.of(at[i]));
                    }
                    if (at[i] != null && before < GEODES[i] && now >= GEODES[i]) {
                        impact(at[i], 2.3, 1.15, 0.7, 0.35, i == 2);
                    }
                }
            }
        };
    }

    /** Five lances on a fan around his foe, a sixth of a second apart: the marks stay where they were drawn. */
    private Beat lances() {
        return new Beat() {
            final Vec3[] at = new Vec3[5];

            @Override
            protected void reset() {
                super.reset();
                java.util.Arrays.fill(at, null);
            }

            @Override
            protected void tick(float before, float now) {
                LivingEntity t = getTarget();
                if (at[0] == null && now >= 0.55F && t != null) {
                    Vec3 to = t.position().subtract(position()).multiply(1, 0, 1), side = to.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : new Vec3(-to.z, 0, to.x).normalize();
                    Vec3 run = new Vec3(t.getX() - t.xo, 0, t.getZ() - t.zo).scale(9);
                    for (int i = 0; i < 5; i++) {
                        at[i] = sol(t.position().add(run.scale(0.25 * i)).add(side.scale((i - 2) * 1.9)));
                    }
                    signe(SIGNE_LANCE, List.of(at));
                }
                for (int i = 0; i < 5; i++) {
                    float land = 0.926F + 0.174F * i + LANCE;
                    if (at[i] != null && before < land && now >= land) {
                        impact(at[i], 1.55, 1.05, 0.5, 0.25, false);
                    }
                }
            }
        };
    }

    private Vec3 sol(Vec3 p) {
        BlockPos.MutableBlockPos q = BlockPos.containing(p.x, p.y + 0.5, p.z).mutable();
        for (int i = 0; i < 6; i++, q.move(0, -1, 0)) {
            var s = level().getBlockState(q).getCollisionShape(level(), q);
            if (!s.isEmpty()) {
                return new Vec3(p.x, q.getY() + s.max(net.minecraft.core.Direction.Axis.Y), p.z);
            }
        }
        return p;
    }

    private void impact(Vec3 at, double r, double dmg, double push, double up, boolean heavy) {
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r + 0.6, 2.4, r + 0.6), this::enemy)) {
            Vec3 v = e.position().subtract(at);
            if (v.horizontalDistance() - e.getBbWidth() * 0.5 < r) {
                strikeFrom(at, e, dmg, push, up, heavy);
            }
        }
        if (level() instanceof ServerLevel w) {
            BMNetwork.shake(w, at, 9, 1.2F, 6);
            sound("cristal", at, 1.1F, 0.85F + random.nextFloat() * 0.2F);
        }
    }

    // ------------------------------------------------------------------ the hand

    /** Threads of light on his foe, then the pull: stopped by a wall, and three blocks short of him. */
    private Beat recall() {
        return new Beat() {
            boolean tenu;

            @Override
            protected void reset() {
                super.reset();
                tenu = false;
            }

            @Override
            protected void tick(float before, float now) {
                LivingEntity t = getTarget();
                if (t == null) {
                    return;
                }
                if (before < 0.75F && now >= 0.75F && enemy(t) && distanceTo(t) < 22 && hasLineOfSight(t)) {
                    tenu = true;
                    strike(t, 0.3, 0, 0, false);
                    signe(SIGNE_FIL, List.of(), t.getId());
                }
                if (tenu && now >= 0.82F && now < 1.46F) {
                    double d = flat(t);
                    if (d < 3 || !enemy(t) || !hasLineOfSight(t)) {
                        tenu = false;
                        return;
                    }
                    Vec3 to = position().add(0, 0.6, 0).subtract(t.position());
                    double k = 1 - 0.7 * Mth.clamp(t.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE), 0, 1);
                    t.setDeltaMovement(to.normalize().scale(Math.min(1.35, 0.35 + d * 0.12) * k).add(0, 0.05, 0));
                    t.fallDistance = 0;
                    t.hurtMarked = true;
                }
            }
        };
    }

    /** Where the crescent is at this time of its flight (the film's own curve), its reach stretched to his foe. */
    public static Vec3 vol(double time, double k) {
        double u = time + 1.34;
        double x = cue(u, 1.419, -1.23, 1.566, -1.194, 1.984, -.285, 2.326, 1.763, 2.52, 1.578, 2.771, -.172, 3.007, -1.15, 3.241, -1.23);
        double y = cue(u, 1.419, 1.764, 1.588, 2.0, 1.97, 1.9, 2.217, 1.72, 2.43, 1.037, 2.744, .55, 2.912, .6, 3.233, 1.9);
        double z = cue(u, 1.419, 2.618, 1.567, 3.951, 1.967, 6.102, 2.254, 7.592, 2.397, 7.371, 2.657, 5.851, 2.80, 5.052, 3.248, 2.671);
        return new Vec3(x, y, z * k);
    }

    /** The film's own keys, joined by a smooth curve. */
    public static double cue(double u, double... k) {
        int n = k.length / 2;
        if (u <= k[0]) {
            return k[1];
        }
        for (int i = 0; i < n - 1; i++) {
            double a = k[2 * i], b = k[2 * i + 2];
            if (u <= b) {
                double t = (u - a) / (b - a), d = k[2 * i + 3] - k[2 * i + 1];
                double m0 = i == 0 ? 0 : pente((k[2 * i + 1] - k[2 * i - 1]) / (a - k[2 * i - 2]), d / (b - a)) * (b - a);
                double m1 = i + 2 >= n ? 0 : pente(d / (b - a), (k[2 * i + 5] - k[2 * i + 3]) / (k[2 * i + 4] - b)) * (b - a);
                return k[2 * i + 1] + d * t * t * (3 - 2 * t) + t * (1 - t) * ((1 - t) * m0 - t * m1);
            }
        }
        return k[2 * n - 1];
    }

    private static double pente(double a, double b) {
        return a * b <= 0 ? 0 : 2 * a * b / (a + b);
    }

    /** It goes out at head height - crouch - and comes back along the ground - jump. */
    private Beat crescent() {
        return new Beat() {
            Vec3 from;
            float way;
            double k = 1;
            final Set<Integer> retour = new HashSet<>();

            @Override
            protected void reset() {
                super.reset();
                retour.clear();
                from = null;
            }

            @Override
            protected void tick(float before, float now) {
                if (now < 0.18F) {
                    return;
                }
                if (from == null) {
                    LivingEntity t = getTarget();
                    from = position();
                    way = aim;
                    k = t == null ? 1.4 : Mth.clamp((distanceTo(t) + 2.5) / 7.4, 0.9, 3.0);
                    signe(SIGNE_CROISSANT, List.of(from, new Vec3(way, k, 0)));
                }
                if (now > 1.86F) {
                    return;
                }
                boolean back = now + 1.34 > 2.33;
                Vec3 a = vers(0, 0, 0, vol(before, k), 0), b = vol(now, k);
                Vec3 p = vers(a.x, a.y, a.z, from, way), q = vers(b.x, b.y, b.z, from, way);
                for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(p, q).inflate(2.2, 2.5, 2.2), Thalven.this::enemy)) {
                    Vec3 c = e.position(), d = q.subtract(p);
                    double u = d.lengthSqr() < 1.0E-6 ? 0 : Mth.clamp(c.subtract(p).multiply(1, 0, 1).dot(d.multiply(1, 0, 1)) / Math.max(1.0E-6, d.horizontalDistanceSqr()), 0, 1);
                    Vec3 near = p.lerp(q, u);
                    double off = c.subtract(near).multiply(1, 0, 1).length() - e.getBbWidth() * 0.5;
                    double feet = c.y - from.y, head = feet + e.getBbHeight();
                    boolean touched = off < 1.35 && (back ? feet < 0.85 && head > 0 : head > 1.62 && feet < 2.6);
                    if (touched && (back ? retour : hit).add(e.getId())) {
                        strikeFrom(near, e, 0.95, back ? -0.4 : 0.5, 0.25, false);
                    }
                }
            }
        };
    }

    // ------------------------------------------------------------------ the two waves

    /** Two rings of crystal on the whole room, one way out each time, between the golden lines his other hand shows. */
    private Beat waves() {
        return new Beat() {
            final List<Set<Integer>> hits = List.of(new HashSet<>(), new HashSet<>());

            @Override
            protected void reset() {
                hits.forEach(Set::clear);
            }

            @Override
            protected void tick(float before, float now) {
                for (int i = 0; i < 2; i++) {
                    double age = now - ONDES[i];
                    if (age < 0 || age > 1.5) {
                        continue;
                    }
                    if (before < ONDES[i] && level() instanceof ServerLevel w) {
                        BMNetwork.shake(w, position(), 26, 2.4F, 14);
                        sound("frappe", position(), 1.6F, 0.8F);
                    }
                    double r1 = Math.min(15, age * VITESSE), r0 = Math.max(0, Math.min(15, (age - 0.10) * VITESSE - 0.6));
                    for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(16, 3, 16), Thalven.this::enemy)) {
                        Vec3 v = e.position().subtract(position());
                        double d = v.horizontalDistance();
                        if (d > r1 + 0.3 || d < r0 && d > 1.2 || v.y > 3.2 || hits.get(i).contains(e.getId())) {
                            continue;
                        }
                        // (his left hand first, then the other side: the angle grows toward his left)
                        double angle = Math.toRadians(Mth.wrapDegrees(aim - yawTo(e.position())));
                        double safe = i == 0 ? COULOIR : -COULOIR;
                        hits.get(i).add(e.getId());
                        if (Math.abs(angle - safe) > OUVERTURE) {
                            strike(e, 1.35, 1.5, 0.55, true);
                        }
                    }
                }
            }
        };
    }

    // ------------------------------------------------------------------ his guard

    /** The moon's aegis: what comes at his face is stopped, and he sees who sent it; from the side it is of no use. */
    @Override
    protected float received(DamageSource source, float amount) {
        if (doing("eveil") || doing("resonance") || doing("eclipse")) {
            return amount * 0.25F;
        }
        Vec3 from = source.getSourcePosition();
        if (doing("egide") && from != null && now() > 0.10F && now() < 1.0F && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            double off = Math.abs(Mth.wrapDegrees(yawTo(from) - aim));
            if (off < 65) {
                if (level() instanceof ServerLevel w) {
                    w.sendParticles(ParticleTypes.END_ROD, getX() + ahead(aim).x * 1.3, getY() + 2.0, getZ() + ahead(aim).z * 1.3, 12, 0.3, 0.4, 0.3, 0.08);
                    w.playSound(null, blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.2F, 0.7F);
                }
                if (source.getDirectEntity() instanceof LivingEntity l && enemy(l)) {
                    strike(l, 0.15, 0.9, 0.15, false);
                }
                return -1;
            }
        }
        return amount;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean done = super.hurt(source, amount);
        if (done && source.getEntity() instanceof ServerPlayer p) {
            temoins.add(p.getUUID());
        }
        return done;
    }

    // ------------------------------------------------------------------ signs, seen by all

    public static final int SIGNE_GEODE = 40, SIGNE_LANCE = 41, SIGNE_FIL = 42, SIGNE_CROISSANT = 43;

    private void signe(int kind, List<Vec3> where, Integer... whom) {
        BMNetwork.valSpell(this, kind, List.of(whom), where);
    }

    @Override
    protected void woken() {
        voice.once("reveil");
        temoins.clear();
    }

    @Override
    protected void giveUp() {
        temoins.clear();
        super.giveUp();
    }

    // ------------------------------------------------------------------ his release

    /** His spoils come with the traveller, once he is up. */
    @Override
    protected void dropAllDeathLoot(DamageSource source) {
        fin = source;
    }

    @Override
    protected void tickDeath() {
        if (level() instanceof ServerLevel w) {
            if (deathTime == 1) {
                bar.setVisible(false);
                sound("retour", position(), 2.0F, 1.0F);
            }
            if (deathTime == 28) {
                voice.once("retour");
            }
            int last = (int) (species().duration("thalven.liberation") * 20);
            if (deathTime == last) {
                rendre(w);
                return;
            }
        }
        super.tickDeath();
    }

    private void rendre(ServerLevel w) {
        var type = ModCreatures.TYPES.get("thalven_voyageur");
        if (type != null && type.get().create(w) instanceof VoyageurLibere v) {
            v.moveTo(getX(), getY(), getZ(), yBodyRot, 0);
            v.setYBodyRot(yBodyRot);
            v.setYHeadRot(yBodyRot);
            List<UUID> known = new ArrayList<>();
            for (ServerPlayer p : w.players()) {
                if (p.distanceToSqr(this) < 48 * 48 && !p.isSpectator() && (temoins.contains(p.getUUID()) || p == getKillCredit())) {
                    known.add(p.getUUID());
                    Causerie.faits(p).putBoolean("thalven", true);
                }
            }
            v.libere(known);
            w.addFreshEntity(v);
        }
        if (fin != null) {
            // (his release lasts longer than the game remembers a player's blow: his experience must still come)
            if (getKillCredit() instanceof Player || fin.getEntity() instanceof Player) {
                lastHurtByPlayerTime = Math.max(lastHurtByPlayerTime, 100);
            }
            super.dropAllDeathLoot(fin);
        }
        w.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.2, getZ(), 60, 0.5, 0.9, 0.5, 0.12);
        w.sendParticles(ParticleTypes.FLASH, getX(), getY() + 1.2, getZ(), 1, 0, 0, 0, 0);
        remove(RemovalReason.KILLED);
    }

    /** A wall of the room between him and someone (for his threads). */
    static boolean clear(Level l, Vec3 a, Vec3 b, Thalven who) {
        return l.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who)).getType() == HitResult.Type.MISS;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        boolean calm = clip().equals("thalven.garde") || clip().equals("thalven.marche") || clip().equals("thalven.sommeil");
        return getBoundingBox().inflate(calm ? 5 : 26);
    }
}
