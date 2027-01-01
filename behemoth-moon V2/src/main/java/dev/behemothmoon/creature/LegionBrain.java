package dev.behemothmoon.creature;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * v2.25.0 - the Scarlet Legion's army (Terres-et-Mer-Ecarlates: Legion/Profils-des-six-mobs.md, Apparitions.md, each
 * unit's sheet). Everything runs on the server; the clip and its start tick are synced and the damage of each contact
 * is resolved once, on the pose's time (the "hits" of the species file: time in the clip, damage over the attack value,
 * reach from the body's centre, arc in front). Allies of the Legion are never targets and never hurt by a blow, a sweep,
 * a breath, a beam or a seal. The values are the sheets' test values raised for the hardest dimension.
 */
public final class LegionBrain {

    private LegionBrain() {
    }

    /**
     * v2.27.0 - the Graveur des sceaux struck at close quarters: one time in three a rune of blood bursts from him and
     * throws the striker back as a blast would (Alexandre 13/12).
     */
    public static void repulse(BehemoonCreature m, net.minecraft.world.damagesource.DamageSource source) {
        if (!(m.level() instanceof ServerLevel level) || !m.baseSpecies().behavior.has("repulse") || !(source.getEntity() instanceof LivingEntity e)
                || source.getDirectEntity() != e || e.distanceTo(m) > 5.0F || m.getRandom().nextInt(3) != 0 || legion(e)) {
            return;
        }
        Vec3 c = m.position().add(0, m.getBbHeight() * 0.5, 0);
        Vec3 away = e.position().subtract(m.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1.0E-4 ? forward(m.getYRot()) : away.normalize();
        BloodFx.sealBurst(level, m.position(), 2.2F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.4F, 1.15F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.EVOKER_CAST_SPELL, SoundSource.HOSTILE, 1.2F, 0.6F);
        hurt(m, e, attack(m) * 0.6F, 0.0);
        // as a blast: about 8 blocks back and up
        e.setDeltaMovement(away.x * 2.2, 0.75, away.z * 2.2);
        e.hurtMarked = true;
        trace("graveur throws " + e.getType().toShortString() + " back");
    }

    /** v2.26.0 - the CI's trace of the fights (JVM flag -Dbehemothmoon.trace=true; silent otherwise). */
    public static final boolean TRACE = Boolean.getBoolean("behemothmoon.trace");

    public static void trace(String s) {
        if (TRACE) {
            dev.behemothmoon.BehemothMoon.LOGGER.info("[trace] " + s);
        }
    }

    /** A soldier or a beast of the Legion (Korvath's and Ysmera's included). */
    public static boolean legion(Entity e) {
        return e instanceof BehemoonCreature c && c.baseSpecies().behavior.has("legion") && c.owner == null; // (v2.49.0: one in a player's service is of it no more)
    }

    static boolean foe(BehemoonCreature m, Entity e) {
        // v2.33.0 - the Val's royal guards have their own friends and foes
        if (RoyalGuard.is(m)) {
            return RoyalGuard.foe(m, e);
        }
        if (dev.behemothmoon.alliances.Serviteurs.est(m)) {
            return dev.behemothmoon.alliances.Serviteurs.foe(m, e); // v2.49.0
        }
        if (!(e instanceof LivingEntity l) || e == m || !l.isAlive() || legion(e)) {
            return false;
        }
        if (e instanceof Player p) {
            if (TuskerLife.is(m) && TuskerLife.calmed(m)) {
                // v2.26.0 - a calmed Tusker answers a blow, never its calmer's
                return !p.isCreative() && !p.isSpectator() && !p.getUUID().equals(TuskerLife.calmer(m)) && m.getLastHurtByMob() == p;
            }
            return !p.isCreative() && !p.isSpectator();
        }
        if (legion(m) && prey(m, l)) {
            return true;
        }
        // the creatures of the moon's lands are not the Legion's business, unless they fight it
        return m.getTarget() == e || l.getLastHurtByMob() == m || legion(m) && m.getLastHurtByMob() == e;
    }

    /**
     * v2.36.0 - the Legion attacks everyone but its own (Alexandre, 22/12): the Val's villagers, guards and golems, the
     * Crescent's people, any villager or golem, the monsters, who hunts one of its soldiers, a tamed beast. Left alone:
     * what cannot be hurt, the two elders, and the wild beasts that threaten nobody (the Fauchecendres of its own lands included).
     */
    public static boolean prey(LivingEntity m, LivingEntity l) {
        if (l instanceof Player p) {
            return !p.isCreative() && !p.isSpectator();
        }
        if (dev.behemothmoon.vesh.LuneVesh.tient(m)) {
            return !legion(l) && l instanceof net.minecraft.world.entity.Mob b && legion(b.getTarget()); // (a night of Vesh is for the players: their villagers and beasts are left alone)
        }
        if (l instanceof net.minecraft.world.entity.decoration.ArmorStand || l instanceof dev.behemothmoon.batir.Mannequin.Corps || l.getPersistentData().contains("Antre") || l.isInvulnerable() || legion(l) || l instanceof dev.behemothmoon.val.BehemoonElder) {
            return false;
        }
        if (RoyalGuard.friend(l) || dev.behemothmoon.alliances.Serviteurs.est(l) || l instanceof net.minecraft.world.entity.npc.AbstractVillager || l instanceof net.minecraft.world.entity.animal.AbstractGolem
                || l instanceof dev.behemothmoon.entity.TravellerMob || l instanceof net.minecraft.world.entity.monster.Enemy) {
            return true;
        }
        return l instanceof net.minecraft.world.entity.Mob mob && legion(mob.getTarget());
    }

    /** v2.51.0 - how far a mage posted high in a stronghold sees and strikes (Alexandre, 30/12: "des mages qui tirent de loin depuis les tours"), and a Vigie by her great spyglass. */
    static final float GUET = 40.0F;

    private static boolean longueVue(BehemoonCreature m) {
        for (BlockPos p : BlockPos.betweenClosed(m.blockPosition().offset(-3, -1, -3), m.blockPosition().offset(3, 2, 3))) {
            if (m.level().getBlockState(p).getBlock() instanceof dev.behemothmoon.batir.Objets.LongueVue) {
                return true;
            }
        }
        return false;
    }

    public static void install(BehemoonCreature m, GoalSelector goals, GoalSelector targets) {
        JsonObject b = m.baseSpecies().behavior;
        if (b.has("vigil")) {
            goals.addGoal(1, new VigilGoal(m));
        } else {
            goals.addGoal(1, new FightGoal(m));
        }
        // v2.36.0 - the line soldier serves a ballista (before the hand-to-hand; the bigger ones do not fit behind it)
        if (m.baseSpecies().id.equals("legionnaire_de_ligne")) {
            goals.addGoal(0, new dev.behemothmoon.legion.Baliste.Tir(m));
        }
        goals.addGoal(3, new dev.behemothmoon.ronde.Soldats.Portes(m));
        goals.addGoal(3, new dev.behemothmoon.alliances.Serviteurs.Suivre(m)); // v2.49.0
        goals.addGoal(4, new dev.behemothmoon.ronde.Soldats.Consignes(m)); // v2.41.0 - the orders of his round stone, if he has one
        if (b.has("patrol")) {
            goals.addGoal(5, new PatrolGoal(m));
        }
        // v2.26.0 - a unit without a column keeps its post; a calmed Tusker keeps where it was led
        goals.addGoal(6, new PostGoal(m));
        if (TuskerLife.is(m)) {
            goals.addGoal(2, new RegolithBrain.LoveGoal(m));
        }
        targets.addGoal(1, new StruckGoal(m));
        if (!b.has("vigil")) {
            targets.addGoal(2, new SightGoal(m));
            targets.addGoal(0, new WorstGoal(m));
        }
    }

    /** v2.36.0 - every second, it turns on whoever hurts it the most (a clear lead only: it does not dither). */
    static final class WorstGoal extends Goal {
        private final BehemoonCreature m;

        WorstGoal(BehemoonCreature m) {
            this.m = m;
        }

        @Override
        public boolean canUse() {
            if (Math.floorMod(m.level().getGameTime() - m.getId(), 20L) < 2 && !m.asleep && !m.baby()) {
                LivingEntity t = m.getTarget();
                LivingEntity w = Menace.worst(m, 28.0, e -> foe(m, e));
                if (w != null && w != t && Menace.of(m, w) > Menace.of(m, t) * 1.25 + 4.0) {
                    m.setTarget(w);
                }
            }
            return false;
        }
    }

    /**
     * v2.25.1 - the region's wild hunters (Fauchecendre, Tarantule, Mosasaure, Lava Golem) and the Prionosuchus that
     * bites back: the same fight as the Legion's (their attacks in the species file), not its faction.
     */
    public static void installPredator(BehemoonCreature m, GoalSelector goals, GoalSelector targets) {
        JsonObject b = m.baseSpecies().behavior;
        goals.addGoal(1, new FightGoal(m));
        targets.addGoal(1, new StruckGoal(m));
        // v2.26.0 - an awake golem hunts who it sees too (asleep, it sees nothing: SightGoal skips the dormant)
        if (!b.has("vibration") && !b.has("shore")) {
            targets.addGoal(2, new SightGoal(m));
        }
    }

    /** How far a creature goes about its place: the golem nobody built belongs to its whole village ("village_round", "village_leash"). */
    static float place(BehemoonCreature m, JsonObject b, String k, float d) {
        return f(b, m.owner == null && b.has("village_" + k) ? "village_" + k : k, d);
    }

    static float f(JsonObject o, String k, float d) {
        return o != null && o.has(k) ? o.get(k).getAsFloat() : d;
    }

    static Vec3 forward(float yaw) {
        return new Vec3(-Mth.sin(yaw * Mth.DEG_TO_RAD), 0.0, Mth.cos(yaw * Mth.DEG_TO_RAD));
    }

    /** Nothing solid between two points (a blow, a breath or a seal does not go through a wall). */
    static boolean clear(Level level, Vec3 a, Vec3 b, Entity who) {
        return level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who)).getType() == HitResult.Type.MISS;
    }

    static float attack(BehemoonCreature m) {
        return (float) m.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
    }

    static boolean hurt(BehemoonCreature m, LivingEntity t, float dmg, double knock) {
        boolean hit = t.hurt(m.damageSources().mobAttack(m), dmg);
        if (hit && knock > 0.0) {
            t.knockback(knock, m.getX() - t.getX(), m.getZ() - t.getZ());
        }
        return hit;
    }

    /** The foes struck by one contact: within reach of the body's centre, in the arc ahead, not behind a wall. */
    static List<LivingEntity> struck(BehemoonCreature m, float reach, float arc, float yaw) {
        List<LivingEntity> out = new ArrayList<>();
        Vec3 c = m.position().add(0.0, m.getBbHeight() * 0.5, 0.0);
        if (TRACE) {
            for (LivingEntity e : m.level().getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(reach + 4.0), e -> e != m)) {
                Vec3 to = e.position().subtract(m.position());
                trace(m.baseSpecies().id + " blow (reach " + reach + ", arc " + arc + ", yaw " + Math.round(yaw) + ", body " + Math.round(m.getYRot()) + ") on " + e.getType().toShortString()
                        + ": foe " + foe(m, e) + ", flat " + String.format("%.2f", Math.sqrt(to.x * to.x + to.z * to.z) - e.getBbWidth() * 0.5) + ", dy " + String.format("%.2f", to.y)
                        + ", angle " + Math.round(Math.abs(Mth.wrapDegrees(m.yawTo(e.position()) - yaw))) + ", clear " + clear(m.level(), c, e.position().add(0.0, e.getBbHeight() * 0.5, 0.0), m));
            }
        }
        for (LivingEntity e : m.level().getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(reach + 1.0), e -> foe(m, e))) {
            Vec3 to = e.position().subtract(m.position());
            double flat = Math.sqrt(to.x * to.x + to.z * to.z) - e.getBbWidth() * 0.5;
            if (flat > reach || to.y > m.getBbHeight() + 0.5 || to.y < -2.0) {
                continue;
            }
            if (arc < 360.0F && flat > 0.4) {
                float diff = Math.abs(Mth.wrapDegrees(m.yawTo(e.position()) - yaw));
                if (diff > arc * 0.5F) {
                    continue;
                }
            }
            // v2.26.0 - a wall stops the blow, not a step of the ground between them (the body's middle, or its eyes, seen)
            Vec3 top = m.position().add(0.0, m.getBbHeight() * 0.8, 0.0);
            if (clear(m.level(), c, e.position().add(0.0, e.getBbHeight() * 0.5, 0.0), m) || clear(m.level(), top, e.getEyePosition(), m)) {
                out.add(e);
            }
        }
        return out;
    }

    static void dust(ServerLevel level, Vec3 p, float r, float g, float b, float size, int n, double spread) {
        level.sendParticles(new DustParticleOptions(new Vector3f(r, g, b), size), p.x, p.y, p.z, n, spread, spread, spread, 0.0);
    }

    // ------------------------------------------------------------------ the Legionnaire's shield (BehemoonCreature.hurt)

    /**
     * Legionnaire: a blow from the front, while the shield is up (the window of "blocage") or by reflex (a chance when it is
     * not swinging), is stopped; the riposte follows. The flanks and the back stay open (sheet: 100 degrees ahead).
     */
    public static boolean blocks(BehemoonCreature m, DamageSource source) {
        JsonObject b = m.baseSpecies().behavior;
        if (!b.has("block") || m.level().isClientSide || source.getEntity() == null || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR)) {
            return false;
        }
        JsonObject k = b.getAsJsonObject("block");
        Entity from = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
        float diff = Math.abs(Mth.wrapDegrees(m.yawTo(from.position()) - m.yBodyRot));
        if (diff > f(k, "arc", 100.0F) * 0.5F) {
            return false;
        }
        String clip = k.get("clip").getAsString();
        JsonArray w = k.getAsJsonArray("window");
        boolean up = clip.equals(m.clip()) && m.clipTime() >= w.get(0).getAsFloat() && m.clipTime() <= w.get(1).getAsFloat() + 0.1F;
        boolean within = false;
        if (!up && k.has("also") && k.getAsJsonObject("also").has(m.clip())) {
            // v2.35.0 - the Rempart: its pavise is up at the start and at the end of its riposte too
            for (JsonElement e : k.getAsJsonObject("also").getAsJsonArray(m.clip())) {
                JsonArray r = e.getAsJsonArray();
                within |= m.clipTime() >= r.get(0).getAsFloat() && m.clipTime() <= r.get(1).getAsFloat();
            }
            up = within;
        }
        if (!up) {
            boolean swinging = m.busy() && !clip.equals(m.clip());
            if (swinging || m.getRandom().nextFloat() >= f(k, "chance", 0.3F)) {
                return false;
            }
            m.perform(0, m.yawTo(from.position()), clip);
        }
        ServerLevel level = (ServerLevel) m.level();
        Vec3 p = m.position().add(forward(m.yBodyRot).scale(0.7)).add(0.0, 1.2, 0.0);
        level.playSound(null, p.x, p.y, p.z, SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.0F, 0.8F + m.getRandom().nextFloat() * 0.2F);
        level.playSound(null, p.x, p.y, p.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.35F, 1.6F + m.getRandom().nextFloat() * 0.2F);
        // v2.26.0 - the stop is seen: golden sparks off the shield, toward the striker, a ring of light at its feet
        BloodFx.shield(level, p, from.position().add(0, 1.0, 0).subtract(p).normalize());
        if (!within) {
            RIPOSTE.put(m.getUUID(), m.level().getGameTime());
        }
        return true;
    }

    /** Who has just stopped a blow and owes a riposte (until when). */
    static final Map<UUID, Long> RIPOSTE = new HashMap<>();

    // ------------------------------------------------------------------ targets

    /** Struck, it answers, and the Legion within 16 blocks with nothing to fight takes the same foe. */
    static final class StruckGoal extends TargetGoal {
        private final BehemoonCreature m;
        private int stamp;

        StruckGoal(BehemoonCreature m) {
            super(m, false);
            this.m = m;
        }

        @Override
        public boolean canUse() {
            LivingEntity by = m.getLastHurtByMob();
            return m.getLastHurtByMobTimestamp() != stamp && by != null && foe(m, by) && !m.baseSpecies().behavior.has("vigil");
        }

        @Override
        public void start() {
            stamp = m.getLastHurtByMobTimestamp();
            LivingEntity by = m.getLastHurtByMob(), t = m.getTarget();
            if (!legion(m) || t == null || !t.isAlive() || Menace.of(m, by) >= Menace.of(m, t)) {
                m.setTarget(by);
            }
            rally(m, by, 24.0);
            super.start();
        }
    }

    /** The others of the Legion around who have no foe yet take this one. */
    static void rally(BehemoonCreature m, LivingEntity foe, double radius) {
        if (foe == null) {
            return;
        }
        for (BehemoonCreature o : m.level().getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(radius), LegionBrain::legion)) {
            if (o != m && o.getTarget() == null && !o.baseSpecies().behavior.has("vigil") && foe(o, foe)) {
                o.setTarget(foe);
            }
        }
    }

    /** An intruder in sight within its detection range (16 to 18 blocks). */
    static final class SightGoal extends TargetGoal {
        private final BehemoonCreature m;

        SightGoal(BehemoonCreature m) {
            super(m, true);
            this.m = m;
            // v2.27.0 - how long it keeps after a prey out of sight (the Fauchecendre 30 s, the Lava Golem a minute)
            setUnseenMemoryTicks((int) f(m.baseSpecies().behavior, "memory", 60.0F));
        }

        @Override
        public boolean canUse() {
            if (m.asleep) {
                return false; // v2.28.0 - asleep, it sees no one
            }
            if (Math.floorMod(m.level().getGameTime() - m.getId(), 10L) >= 2 || m.getTarget() != null || m.baby() || TuskerLife.is(m) && TuskerLife.calmed(m)) {
                return false;
            }
            float range = m.guet ? GUET : f(m.baseSpecies().behavior, "detect", 16.0F);
            LivingEntity p = legion(m) || dev.behemothmoon.alliances.Serviteurs.est(m) ? Menace.nearest(m, range, e -> foe(m, e)) : seen(m, range);
            if (TRACE && m.swimmer() && Math.floorMod(m.level().getGameTime() - m.getId(), 40L) < 2) {
                trace(m.baseSpecies().id + " looks: " + (p == null ? "nobody in sight" : p.getName().getString() + " in water " + p.isInWater()));
            }
            if (p == null || m.swimmer() && !p.isInWater() || ScarletFauna.dormant(m) || legion(m) && m.distanceToSqr(p) > 16 * 16 && dev.behemothmoon.batir.Gardes.cache(m.level(), p.blockPosition())) {
                return false;
            }
            m.setTarget(p);
            return true;
        }

        @Override
        protected double getFollowDistance() {
            return m.guet ? GUET + 4.0 : Math.max(f(m.baseSpecies().behavior, "detect", 16.0F) + 8.0, f(m.baseSpecies().behavior, "follow", 0.0F));
        }
    }

    static Player seen(BehemoonCreature m, float range) {
        Player best = null;
        double bd = range * range;
        for (Player p : m.level().players()) {
            if (p.isCreative() || p.isSpectator() || p.isInvisible() || !p.isAlive()) {
                continue;
            }
            double d = p.distanceToSqr(m);
            if (d < bd && m.getSensing().hasLineOfSight(p)) {
                bd = d;
                best = p;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ the fight

    /**
     * Picks the attack that suits the distance (weights of the species file, the cooldown of each), approaches or keeps
     * its distance (the mages), and plays the attack's timeline: contacts, sweep, charge, breath, ground blow, seal, beam,
     * needles, reinforcement, and the root's travel the clip carries (charges, leap).
     */
    static final class FightGoal extends Goal {
        private final BehemoonCreature m;
        private final Map<String, Long> ready = new HashMap<>();
        private LivingEntity stalked;
        private long stalkAt;
        private long meleeUntil;
        private JsonObject cur;
        private String curClip;
        private long start;
        private float yaw;
        private final Set<Integer> done = new HashSet<>();
        private final Map<Integer, Long> lastPass = new HashMap<>();
        private Vec3 seal;
        private BehemoonCreature buffed;
        private boolean blocked;
        private float travelled;
        private LivingEntity alerted;
        private long blinkReady;
        private Vec3 blinkTo;
        private long repath;
        private boolean frozen;
        /** v2.33.0 - a blow of this attack landed; the rank in a series of blows (the royal guard's fists). */
        private boolean landed;
        private int rank;
        /** v2.34.0 - this lunge's length (a dash stops short of its foe). */
        private double lungeDist = -1;
        /** v2.35.0 - a leap on the foe: where it took off, where it comes down. */
        private Vec3 leapFrom, leapTo;
        /** The golem's foe, where it was a tick ago and how it moves (blocks a tick, smoothed). */
        private LivingEntity paced;
        private Vec3 pacedAt = Vec3.ZERO, pace = Vec3.ZERO;

        /** How fast the foe runs from this one, in blocks a tick. */
        private double away(LivingEntity t) {
            Vec3 to = t.position().subtract(m.position()).multiply(1, 0, 1).normalize();
            return paced == t ? pace.x * to.x + pace.z * to.z : 0.0;
        }

        FightGoal(BehemoonCreature m) {
            this.m = m;
            // v2.36.0 - without the JUMP flag: in water the swimming goal holds it, and nobody could fight or cast there
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private JsonObject beh() {
            return m.species().behavior;
        }

        @Override
        public boolean canUse() {
            LivingEntity t = m.getTarget();
            return t != null && t.isAlive() && foe(m, t) && !m.sitting && !m.baby() && !ScarletFauna.dormant(m) && (!m.swimmer() || t.isInWater()) && !strayed(t, 0.0F);
        }

        /** v2.35.0 - a guard of a place does not leave it for good (Golem de sélénite: 24 blocks). */
        private boolean strayed(LivingEntity t, float more) {
            float leash = place(m, beh(), "leash", 0.0F);
            return leash > 0.0F && m.home != null && t.distanceToSqr(Vec3.atBottomCenterOf(m.home)) > (leash + more) * (leash + more);
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity t = m.getTarget();
            boolean on = t != null && t.isAlive() && foe(m, t) && t.distanceToSqr(m) < (m.guet ? 46.0 * 46.0 : 40.0 * 40.0) && !ScarletFauna.dormant(m) && (!m.swimmer() || t.isInWater()) && !strayed(t, 4.0F);
            return on || cur != null;
        }

        @Override
        public void start() {
            m.stopActions();
        }

        @Override
        public void stop() {
            if (cur != null) {
                end();
            }
            m.getNavigation().stop();
            m.fleeing = false;
            m.motion = null;
            LivingEntity t = m.getTarget();
            if (t == null || !t.isAlive() || !foe(m, t)) {
                m.setTarget(null);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private void end() {
            if (cur != null) {
                ready.put(curClip, m.level().getGameTime() + (long) f(cur, "cooldown", 20.0F));
            }
            cur = null;
            curClip = null;
            done.clear();
            lastPass.clear();
            seal = null;
            buffed = null;
            m.motion = null;
        }

        private float t() {
            return (m.level().getGameTime() - start) / 20.0F;
        }

        @Override
        public void tick() {
            long now = m.level().getGameTime();
            LivingEntity t = m.getTarget();
            if (t != null) {
                pace = t == paced ? pace.scale(0.8).add(t.position().subtract(pacedAt).scale(0.2)) : Vec3.ZERO;
                paced = t;
                pacedAt = t.position();
            }
            if (cur != null) {
                // v2.35.0 - struck while she winds up: the Éclaireuse gives up her blow and rolls aside
                if (!(beh().has("dodge") && m.hurtTime > 0 && t != null && cur.has("hits") && t() < firstHit() - 0.1F && dodge(now, t, m.distanceTo(t)))) {
                    run(now, t);
                }
                return;
            }
            if (t == null || !t.isAlive()) {
                return;
            }
            JsonObject b = beh();
            m.getLookControl().setLookAt(t, 30.0F, 30.0F);
            // the riposte owed after a blocked blow (Legionnaire)
            Long r = RIPOSTE.get(m.getUUID());
            if (r != null && b.has("block")) {
                String bc = b.getAsJsonObject("block").get("clip").getAsString();
                if (!bc.equals(m.clip()) || m.clipTime() > b.getAsJsonObject("block").getAsJsonArray("window").get(1).getAsFloat()) {
                    RIPOSTE.remove(m.getUUID());
                    if (now - r < 40) {
                        JsonObject rip = find(b.getAsJsonObject("block").get("riposte").getAsString());
                        if (rip != null) {
                            begin(rip, now, t);
                            return;
                        }
                    }
                }
            }
            if (m.busy()) {
                return;
            }
            // first sight of this foe: the alert clip (Titan, Molosse)
            if (b.has("alert") && alerted != t) {
                alerted = t;
                m.getNavigation().stop();
                m.perform(0, m.yawTo(t.position()), b.get("alert").getAsString());
                m.playKind("alert");
                return;
            }
            double d = m.distanceTo(t);
            boolean sees = m.getSensing().hasLineOfSight(t);
            if (m.degaine()) { // v2.44.0: the blades come out first, on the way to him
                move(t, d, sees, now);
                return;
            }
            if (dodge(now, t, d)) {
                return;
            }
            // the Aiguilleur slips away from a foe that comes close
            if (b.has("blink") && !m.guet && d < f(b.getAsJsonObject("blink"), "near", 4.5F) && now >= blinkReady) {
                Vec3 to = blinkSpot(t, b.getAsJsonObject("blink"));
                if (to != null) {
                    blinkTo = to;
                    JsonObject k = b.getAsJsonObject("blink").deepCopy();
                    k.addProperty("cooldown", 0);
                    begin(k, now, t);
                    return;
                }
            }
            JsonObject pick = choose(d, sees, now, t);
            if (pick != null) {
                begin(pick, now, t);
                return;
            }
            move(t, d, sees, now);
        }

        private JsonObject find(String clip) {
            JsonObject b = beh();
            if (b.has("attacks")) {
                for (JsonElement e : b.getAsJsonArray("attacks")) {
                    if (e.getAsJsonObject().get("clip").getAsString().equals(clip)) {
                        return e.getAsJsonObject();
                    }
                }
            }
            return null;
        }

        /** An attack whose range fits, ready, weighed (a whirl weighs more among several foes). */
        private JsonObject choose(double d, boolean sees, long now, LivingEntity t) {
            JsonObject b = beh();
            List<JsonObject> all = new ArrayList<>();
            if (b.has("attacks")) {
                b.getAsJsonArray("attacks").forEach(e -> all.add(e.getAsJsonObject()));
            }
            for (String k : new String[]{"charge", "tusk_charge"}) {
                if (b.has(k)) {
                    JsonObject c = b.getAsJsonObject(k).deepCopy();
                    c.addProperty("weight", 6);
                    c.addProperty(k, true);
                    all.add(c);
                }
            }
            int total = 0;
            List<JsonObject> ok = new ArrayList<>();
            List<Integer> weights = new ArrayList<>();
            for (JsonObject a : all) {
                String clip = a.get("clip").getAsString();
                if (now < ready.getOrDefault(clip, 0L) || !m.species().has(clip)) {
                    continue;
                }
                JsonArray range = a.getAsJsonArray("range");
                int w = (int) f(a, "weight", 1.0F);
                if (a.has("buff")) {
                    w = buffTarget(a.getAsJsonObject("buff")) != null ? 4 : 0;
                } else if (d < range.get(0).getAsFloat() || d > (m.guet && (a.has("needles") || a.has("seal")) ? GUET : range.get(1).getAsFloat())) {
                    continue;
                }
                if (b.has("golem") && a.has("hits") && t != null) {
                    // the golem's arm is slow: on a foe who runs from it, it strikes only once near enough to touch him
                    double away = away(t);
                    JsonObject h = a.getAsJsonArray("hits").get(0).getAsJsonObject();
                    if (away > 0.04 && d + away * 20.0 * f(h, "t", 0.5F) - t.getBbWidth() * 0.5 > f(h, "reach", 2.5F) + 0.4) {
                        continue;
                    }
                }
                if (a.has("crowd")) {
                    int foes = m.level().getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(3.0), e -> foe(m, e)).size();
                    w += foes >= 2 ? (int) f(a, "crowd", 3.0F) : 0;
                }
                if (a.has("geode") && t != null) {
                    // v2.35.0 - the prism mage's fault, first choice on foes together
                    w += m.level().getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(3.5), e -> foe(m, e)).size() >= 2 ? 6 : 0;
                }
                boolean ranged = a.has("geode") || a.has("bolts") || a.has("breath") || a.has("beam") || a.has("seal") || a.has("needles") || a.has("charge") || a.has("tusk_charge") || a.has("web");
                if (w <= 0 || ranged && !sees) {
                    continue;
                }
                // v2.34.0 - a series only when it cannot miss: the foe close, before it, hardly moving
                if (a.has("sure")) {
                    // (moved since the last tick: a player's motion is only known that way on the server)
                    double speed = Math.hypot(t.getX() - t.xo, t.getZ() - t.zo);
                    float off = Math.abs(Mth.wrapDegrees(m.yawTo(t.position()) - m.getYRot()));
                    if (speed > 0.08 || off > 35.0F || !sees || d > f(a, "sure", 2.6F)) {
                        continue;
                    }
                }
                // v2.35.0 - a leap needs its foe in sight, not far above or below; it is the first choice on one that runs off
                if (a.has("leap") && (!sees || Math.abs(t.getY() - m.getY()) > f(a.getAsJsonObject("leap"), "height", 6.0F))) {
                    continue;
                }
                // v2.33.0 - room to leap (the royal guard's crash)
                if (a.has("headroom")) {
                    boolean room = true;
                    for (int y = 1; y <= (int) f(a, "headroom", 3.0F) && room; y++) {
                        BlockPos q = m.blockPosition().above((int) Math.ceil(m.getBbHeight()) - 1 + y);
                        room = m.level().getBlockState(q).getCollisionShape(m.level(), q).isEmpty();
                    }
                    if (!room) {
                        continue;
                    }
                }
                if ((a.has("charge") || a.has("tusk_charge")) && !lane(t, a)) {
                    continue;
                }
                ok.add(a);
                weights.add(w);
                total += w;
            }
            if (total <= 0) {
                return null;
            }
            int roll = m.getRandom().nextInt(total);
            for (int i = 0; i < ok.size(); i++) {
                roll -= weights.get(i);
                if (roll < 0) {
                    return ok.get(i);
                }
            }
            return null;
        }

        /** v2.35.0 - a way out: to a side first, then back, on firm ground all along; NaN when there is none. */
        private float dodgeYaw(LivingEntity t, float len) {
            float to = m.yawTo(t.position());
            float s = m.getRandom().nextBoolean() ? 1.0F : -1.0F;
            for (float turn : new float[]{100 * s, -100 * s, 140 * s, -140 * s, 180}) {
                Vec3 dir = forward(to + turn);
                boolean free = true;
                for (double k = 0.5; k <= len + 0.3 && free; k += 0.5) {
                    var box = m.getBoundingBox().move(dir.scale(k)).deflate(0.05, 0, 0.05);
                    BlockPos under = BlockPos.containing(m.position().add(dir.scale(k)).add(0, -0.3, 0));
                    free = m.level().noCollision(m, box) && !m.level().getBlockState(under).getCollisionShape(m.level(), under).isEmpty();
                }
                if (free) {
                    return Mth.wrapDegrees(to + turn);
                }
            }
            return Float.NaN;
        }

        /** A charge needs a dry lane as wide and tall as the body all the way to the foe (sheet: 3 x 6 x 4 for the rider). */
        private boolean lane(LivingEntity t, JsonObject a) {
            Vec3 from = m.position();
            Vec3 to = t.position();
            Vec3 dir = to.subtract(from).multiply(1, 0, 1);
            double len = dir.length();
            if (len < 1.0) {
                return true;
            }
            dir = dir.scale(1.0 / len);
            len = Math.min(len, f(a, "lane", (float) len));
            double half = f(a, "width", (float) Math.ceil(m.getBbWidth())) * 0.5;
            double h = f(a, "height", m.getBbHeight());
            Vec3 side = new Vec3(-dir.z, 0, dir.x);
            for (double k = 1.0; k < len; k += 1.0) {
                Vec3 c = from.add(dir.scale(k));
                for (double s = -half + 0.5; s <= half - 0.5 + 1e-6; s += 1.0) {
                    Vec3 p = c.add(side.scale(s));
                    BlockPos q = BlockPos.containing(p.x, from.y, p.z);
                    if (!m.level().getFluidState(q).isEmpty() || !m.level().getFluidState(q.below()).isEmpty()) {
                        return false;
                    }
                    for (int y = 0; y < Math.ceil(h); y++) {
                        if (!m.level().getBlockState(q.above(y)).getCollisionShape(m.level(), q.above(y)).isEmpty()) {
                            return false;
                        }
                    }
                    BlockState under = m.level().getBlockState(q.below());
                    if (under.getCollisionShape(m.level(), q.below()).isEmpty()
                            && m.level().getBlockState(q.below(2)).getCollisionShape(m.level(), q.below(2)).isEmpty()) {
                        return false; // a drop of more than a block cuts the lane
                    }
                }
            }
            return true;
        }

        /**
         * v2.35.0 - the Éclaireuse rolls aside, where the ground is free: just struck by a foe close by, or half the time as
         * its blow begins (once the blow is over, a roll would serve no purpose).
         */
        private boolean dodge(long now, LivingEntity t, double d) {
            JsonObject b = beh();
            if (!b.has("dodge") || d >= f(b.getAsJsonObject("dodge"), "near", 4.0F)) {
                return false;
            }
            JsonObject k = b.getAsJsonObject("dodge");
            boolean struck = m.getLastHurtByMob() != null && m.tickCount - m.getLastHurtByMobTimestamp() < 30;
            boolean coming = t instanceof BehemoonCreature c && c.getTarget() == m && c.busy() && c.clipTime() < 0.6F && m.getRandom().nextInt(8) == 0
                    || t.swinging && t.swingTime < 3 && m.getRandom().nextInt(3) == 0;
            if (!struck && !coming || now < ready.getOrDefault(k.get("clip").getAsString(), 0L)) {
                return false;
            }
            float side = dodgeYaw(t, f(k.getAsJsonObject("lunge"), "distance", 2.75F));
            if (Float.isNaN(side)) {
                return false;
            }
            if (cur != null) {
                end();
                m.stopActions();
            }
            begin(k, now, t);
            yaw = side;
            m.setLockedYaw(yaw);
            return true;
        }

        private void begin(JsonObject a, long now, LivingEntity t) {
            cur = a;
            landed = false;
            rank = 0;
            lungeDist = -1;
            leapFrom = null;
            leapTo = null;
            if (a.has("lunge") && a.getAsJsonObject("lunge").has("to_target") && t != null) {
                lungeDist = Math.max(0.0, Math.min(f(a.getAsJsonObject("lunge"), "distance", 3.0F), m.distanceTo(t) - f(a.getAsJsonObject("lunge"), "stop", 2.2F)));
            }
            curClip = a.get("clip").getAsString();
            start = now;
            done.clear();
            lastPass.clear();
            blocked = false;
            travelled = 0.0F;
            yaw = t != null ? m.yawTo(t.position()) + f(a, "turn", 0.0F) : m.getYRot();
            trace(m.baseSpecies().id + " begins " + curClip + (t != null ? String.format(" at %.2f from %s", m.distanceTo(t), t.getType().toShortString()) : ""));
            m.getNavigation().stop();
            m.fleeing = false;
            m.motion = null;
            if (a.has("seal") && t != null) {
                seal = t.position();
            }
            if (a.has("buff")) {
                buffed = buffTarget(a.getAsJsonObject("buff"));
                if (buffed != null) {
                    yaw = m.yawTo(buffed.position());
                }
            }
            m.perform(0, yaw, curClip);
            ValArts.cast(m, a, t); // v2.35.0 - the Val's spells are drawn by the clients from their first gesture
        }

        /**
         * v2.35.0 - the royal gauntlet guard's leap (Alexandre, 21/12): a real arc carried by the server, from where it
         * stands to where its foe will be, steering a little toward a foe that runs, over walls and up ledges.
         */
        private void leap(JsonObject l, float time, LivingEntity t) {
            float a0 = f(l, "from", 0.3F), a1 = f(l, "to", 0.95F);
            if (time < a0 || time > a1 + 0.001F) {
                return;
            }
            if (leapFrom == null) {
                leapFrom = m.position();
                m.playSound(net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.6F);
            }
            float u = Mth.clamp((time - a0) / (a1 - a0), 0.0F, 1.0F);
            if (t != null && t.isAlive() && (leapTo == null || u < 0.75F)) {
                Vec3 run = new Vec3(t.getX() - t.xo, 0, t.getZ() - t.zo).scale((1.0F - u) * (a1 - a0) * 20.0F);
                Vec3 aim = t.position().add(run);
                Vec3 flat = new Vec3(aim.x - leapFrom.x, 0, aim.z - leapFrom.z);
                double len = flat.length();
                double go = Math.max(0.0, Math.min(f(l, "distance", 14.0F), len - f(l, "stop", 1.0F)));
                Vec3 to = len < 0.01 ? leapFrom : leapFrom.add(flat.scale(go / len));
                to = new Vec3(to.x, aim.y, to.z);
                leapTo = leapTo == null ? to : leapTo.lerp(to, 0.35);
                yaw = Mth.approachDegrees(yaw, m.yawTo(t.position()), 14.0F);
                m.setLockedYaw(yaw);
            }
            if (leapTo == null) {
                leapTo = leapFrom.add(forward(yaw).scale(4));
            }
            double rise = Math.max(1.6, leapFrom.distanceTo(leapTo) * 0.24) + Math.max(0.0, leapTo.y - leapFrom.y) * 0.5;
            Vec3 want = leapFrom.lerp(leapTo, u).add(0, 4 * rise * u * (1 - u), 0);
            m.move(MoverType.SELF, want.subtract(m.position()));
            m.setDeltaMovement(Vec3.ZERO);
            m.fallDistance = 0;
        }

        private void run(long now, LivingEntity t) {
            float time = t();
            CreatureSpecies s = m.species();
            float dur = s.duration(curClip);
            boolean lock = cur.has("lock") || cur.has("charge") || cur.has("tusk_charge") || cur.has("breath") && !cur.has("aim");
            if (!lock && t != null && t.isAlive()) {
                // it keeps facing its foe until the blow (the locked ones commit at the start: the player can dodge)
                float next = Mth.approachDegrees(yaw, m.yawTo(t.position()) + f(cur, "turn", 0.0F), 12.0F);
                if (cur.has("hits") && firstHit() > time) {
                    yaw = next;
                } else if (!cur.has("hits")) {
                    yaw = next;
                }
                m.setLockedYaw(yaw);
            }
            ServerLevel level = (ServerLevel) m.level();
            if (cur.has("hits")) {
                JsonArray hits = cur.getAsJsonArray("hits");
                for (int i = 0; i < hits.size(); i++) {
                    JsonObject h = hits.get(i).getAsJsonObject();
                    if (!done.contains(i) && time >= f(h, "t", 0.5F)) {
                        done.add(i);
                        if (TRACE && t != null) {
                            trace(m.baseSpecies().id + " strikes " + curClip + String.format(" with its foe at %.2f (dy %.2f)", m.distanceTo(t), t.getY() - m.getY()));
                        }
                        boolean hitNow = false;
                        for (LivingEntity e : struck(m, f(h, "reach", 2.2F), f(h, "arc", 90.0F), yaw)) {
                            boolean hit = hurt(m, e, attack(m) * f(h, "dmg", 1.0F), f(h, "knock", 0.4F));
                            hitNow |= hit;
                            if (hit && h.has("launch")) {
                                // v2.34.0 - thrown back a few blocks (the royal guard's kick), less for the sturdy
                                JsonArray l = h.getAsJsonArray("launch");
                                double res = 1.0 - 0.6 * e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
                                Vec3 dir = forward(yaw).scale(l.get(0).getAsDouble() * res);
                                e.setDeltaMovement(dir.x, l.get(1).getAsDouble() * Math.max(0.4, res), dir.z);
                                e.hurtMarked = true;
                            }
                        }
                        landed |= hitNow;
                        // v2.33.0 - the sound of a blow that lands (the air's sound alone when it misses)
                        if (hitNow && h.has("sound")) {
                            m.playKind(h.get("sound").getAsString());
                        }
                    }
                }
            }
            if (cur.has("sweep")) {
                JsonObject w = cur.getAsJsonObject("sweep");
                if (time >= f(w, "from", 0.5F) && time <= f(w, "to", 1.5F)) {
                    for (LivingEntity e : struck(m, f(w, "reach", 3.0F), f(w, "arc", 360.0F), yaw)) {
                        if (done.add(1000 + e.getId())) {
                            hurt(m, e, attack(m) * f(w, "dmg", 1.0F), 0.8);
                        }
                    }
                    if (now % 3 == 0) {
                        Vec3 p = m.position().add(forward(m.yBodyRot + (now % 12) * 30.0F).scale(1.6)).add(0, 1.1, 0);
                        level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                    }
                }
            }
            if (cur.has("breath")) {
                breath(level, cur.getAsJsonObject("breath"), time, now, t);
            }
            if (cur.has("web")) {
                web(level, cur.getAsJsonObject("web"), time, t);
            }
            if (cur.has("shake") && time >= f(cur.getAsJsonObject("shake"), "t", 1.0F) && done.add(3000)) {
                // v2.27.0 - the ground shakes under the blow
                JsonObject k = cur.getAsJsonObject("shake");
                dev.behemothmoon.network.BMNetwork.shake(level, m.position(), f(k, "radius", 12.0F), f(k, "strength", 2.0F), (int) f(k, "ticks", 12.0F));
                var under = level.getBlockState(m.blockPosition().below());
                if (!under.isAir()) {
                    Vec3 c = m.position().add(forward(yaw).scale(1.6));
                    level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, under), c.x, c.y + 0.2, c.z, 40, 1.4, 0.2, 1.4, 0.15);
                }
            }
            if (cur.has("slam")) {
                slam(level, cur.getAsJsonObject("slam"), time);
            }
            if (cur.has("seal")) {
                seal(level, cur.getAsJsonObject("seal"), time);
            }
            if (cur.has("beam")) {
                beam(level, cur.getAsJsonObject("beam"), time, now, t);
            }
            if (cur.has("needles")) {
                needles(level, cur.getAsJsonObject("needles"), time, t);
            }
            if (cur.has("bolts")) {
                ValArts.bolts(m, cur.getAsJsonObject("bolts"), time, t, done);
            }
            if (cur.has("geode")) {
                ValArts.geode(m, cur.getAsJsonObject("geode"), time, t, yaw, done);
            }
            if (cur.has("buff")) {
                buff(level, cur.getAsJsonObject("buff"), time);
            }
            if (cur.has("charge")) {
                charge(level, time);
            }
            if (cur.has("tusk_charge")) {
                tusk(level, time);
            }
            if (s.root(curClip) != null && !cur.has("charge")) {
                rootTravel(time, false);
            }
            if (cur.has("lunge") && !blocked) {
                // v2.25.1 - the leap carries the body (the clip stays in place): Fauchecendre, Tarantule
                JsonObject l = cur.getAsJsonObject("lunge");
                float a0 = f(l, "from", 0.5F), a1 = f(l, "to", 1.0F);
                if (time >= a0 && time <= a1 + 0.05F) {
                    if (t != null && t.isAlive() && !l.has("aside")) {
                        yaw = Mth.approachDegrees(yaw, m.yawTo(t.position()), 6.0F);
                        m.setLockedYaw(yaw);
                    }
                    double step = (lungeDist >= 0 ? lungeDist : f(l, "distance", 3.0F)) / Math.max(1.0F, (a1 - a0) * 20.0F);
                    m.move(MoverType.SELF, forward(yaw).scale(step));
                    if (m.horizontalCollision) {
                        blocked = true;
                    }
                }
            }
            if (cur.has("leap")) {
                leap(cur.getAsJsonObject("leap"), time, t);
            }
            if (curClip.equals(beh().has("blink") ? beh().getAsJsonObject("blink").get("clip").getAsString() : "")) {
                blink(level, time, t);
            }
            if (cur.has("guard") && RIPOSTE.containsKey(m.getUUID()) && time > 0.8F) {
                // a blow stopped on the raised shield: the riposte at once
                m.stopActions();
                end();
                return;
            }
            if (time >= dur || blocked && time >= Math.min(dur, f(cur, "stop", dur))) {
                if (blocked) {
                    m.stopActions();
                }
                JsonObject chain = cur.has("combo") && landed ? cur.getAsJsonObject("combo") : null;
                JsonArray then = cur.has("then") ? cur.getAsJsonArray("then") : null;
                String was = curClip;
                end();
                // v2.34.0 - straight on with a blow after a dash, when the foe is in reach
                if (then != null && t != null && t.isAlive() && foe(m, t)) {
                    double dd = m.distanceTo(t);
                    List<JsonObject> next = new ArrayList<>();
                    for (JsonElement e : then) {
                        JsonObject a = find(e.getAsString());
                        if (a != null && dd <= a.getAsJsonArray("range").get(1).getAsFloat()) {
                            next.add(a);
                        }
                    }
                    if (!next.isEmpty()) {
                        begin(next.get(m.getRandom().nextInt(next.size())), now, t);
                        return;
                    }
                }
                // v2.33.0 - a series of blows: after a blow that landed, maybe the next, on the same foe still close
                if (chain != null && t != null && t.isAlive() && foe(m, t) && rank + 1 < (int) f(chain, "max", 3.0F)
                        && m.distanceTo(t) <= f(chain, "within", 2.0F) && m.getSensing().hasLineOfSight(t)) {
                    JsonArray odds = chain.getAsJsonArray("chance");
                    float chance = odds.get(Math.min(rank, odds.size() - 1)).getAsFloat();
                    if (m.getRandom().nextFloat() < chance) {
                        List<JsonObject> next = new ArrayList<>();
                        for (JsonElement e : chain.getAsJsonArray("next")) {
                            JsonObject a = find(e.getAsString());
                            if (a != null && !e.getAsString().equals(was) && m.distanceTo(t) <= a.getAsJsonArray("range").get(1).getAsFloat()) {
                                next.add(a);
                            }
                        }
                        if (!next.isEmpty()) {
                            int r = rank + 1;
                            begin(next.get(m.getRandom().nextInt(next.size())), now, t);
                            rank = r;
                            return;
                        }
                    }
                }
            }
        }

        private float firstHit() {
            JsonArray hits = cur.getAsJsonArray("hits");
            return hits.size() == 0 ? 0.0F : f(hits.get(0).getAsJsonObject(), "t", 0.5F);
        }

        /** The body carried along by the clip's own root travel (the Molosse's leap), at the locked heading. */
        private void rootTravel(float time, boolean stopOnWall) {
            float[] now = m.species().rootAt(curClip, time);
            float[] before = m.species().rootAt(curClip, Math.max(0.0F, time - 0.05F));
            if (now == null || before == null) {
                return;
            }
            double ahead = now[2] - before[2];
            if (Math.abs(ahead) < 1.0E-4) {
                return;
            }
            Vec3 v = forward(yaw).scale(ahead);
            m.move(MoverType.SELF, v);
            travelled += (float) ahead;
            if (stopOnWall && m.horizontalCollision) {
                blocked = true;
            }
        }

        /** v2.27.0 - a run steered toward its foe (Alexandre: it should turn, following us) until it has passed it. */
        private void steer(JsonObject c, float time, float from, float to) {
            LivingEntity t = m.getTarget();
            if (!c.has("steer") || t == null || !t.isAlive() || time < from || time > to) {
                return;
            }
            float want = m.yawTo(t.position());
            if (Math.abs(Mth.wrapDegrees(want - yaw)) > 80.0F) {
                return; // passed: straight on, it reins in further
            }
            yaw = Mth.approachDegrees(yaw, want, f(c, "steer", 2.0F));
            m.setLockedYaw(yaw);
        }

        // ---- the Cavalier's charge

        private void charge(ServerLevel level, float time) {
            JsonObject c = cur;
            if (blocked) {
                return;
            }
            steer(c, time, f(c, "from", 0.66F) * 0.6F, f(c, "to", 1.88F));
            rootTravel(time, true);
            if (blocked) {
                // a wall or an edge: it reins in, no blow (sheet: shorten or cancel)
                level.playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.HORSE_ANGRY, SoundSource.HOSTILE, 1.0F, 0.8F);
                return;
            }
            BlockPos ahead = BlockPos.containing(m.position().add(forward(yaw).scale(m.getBbWidth() * 0.5 + 1.0)));
            if (!level.getFluidState(ahead).isEmpty() || !level.getFluidState(ahead.below()).isEmpty()
                    || level.getBlockState(ahead.below()).getCollisionShape(level, ahead.below()).isEmpty()
                    && level.getBlockState(ahead.below(2)).getCollisionShape(level, ahead.below(2)).isEmpty()) {
                blocked = true;
                return;
            }
            if (time >= f(c, "from", 0.66F) && time <= f(c, "to", 1.88F)) {
                // the lance's point (its track along the clip), one blow a foe and a pass
                float[] local = m.species().fxAt(curClip + "@lance", time);
                Vec3 tip = local != null ? m.fxWorld(local, yaw)[0] : m.position().add(forward(yaw).scale(2.6)).add(0, 1.9, 0);
                float reach = f(c, "reach", 1.6F);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(tip, tip).inflate(reach + 1.0), e -> foe(m, e))) {
                    if (e.getBoundingBox().inflate(reach).contains(tip) || e.getBoundingBox().inflate(reach * 0.6).intersects(m.getBoundingBox().move(forward(yaw).scale(0.6)))) {
                        if (done.add(2000 + e.getId())) {
                            hurt(m, e, attack(m) * f(c, "dmg", 1.0F), 1.6);
                            e.push(forward(yaw).x * 0.6, 0.35, forward(yaw).z * 0.6);
                        }
                    }
                }
                if ((m.level().getGameTime() & 1) == 0) {
                    level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, m.getX(), m.getY() + 0.1, m.getZ(), 2, 0.6, 0.05, 0.6, 0.01);
                    dust(level, tip, 0.9F, 0.15F, 0.05F, 1.0F, 2, 0.1);
                }
            }
        }

        // ---- the Tusker's charge (its clip carries no travel: 5.54 blocks from the start of the run to the end of the braking)

        private void tusk(ServerLevel level, float time) {
            JsonObject c = cur;
            float dep = f(c, "depart", 0.77F), stop = f(c, "stop", 2.53F);
            if (blocked || time < dep || time > stop) {
                return;
            }
            steer(c, time, dep, dep + (stop - dep) * 0.7F);
            float total = f(c, "distance", 5.54F);
            float k0 = Mth.clamp((time - 0.05F - dep) / (stop - dep), 0.0F, 1.0F), k1 = Mth.clamp((time - dep) / (stop - dep), 0.0F, 1.0F);
            // fast out of the start, slowing down through the braking
            float d0 = total * (1.0F - (1.0F - k0) * (1.0F - k0)), d1 = total * (1.0F - (1.0F - k1) * (1.0F - k1));
            m.move(MoverType.SELF, forward(yaw).scale(d1 - d0));
            if (m.horizontalCollision) {
                // a hard obstacle stops the push and the recovery begins (sheet)
                blocked = true;
                level.playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundSource.HOSTILE, 0.8F, 0.6F);
                m.perform(0, yaw, m.species().has("tusker.degats") ? "tusker.degats" : m.species().idle);
                return;
            }
            Vec3 tusks = m.position().add(forward(yaw).scale(m.getBbWidth() * 0.5 + 0.6)).add(0, 1.0, 0);
            float reach = f(c, "reach", 2.2F);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(tusks, tusks).inflate(reach), e -> foe(m, e))) {
                if (e.getBoundingBox().inflate(reach * 0.6).contains(tusks) || e.distanceToSqr(tusks) < reach * reach) {
                    if (done.add(3000 + e.getId())) {
                        hurt(m, e, attack(m) * f(c, "dmg", 1.0F), 2.0);
                        e.push(forward(yaw).x * 0.8, 0.45, forward(yaw).z * 0.8);
                        m.playKind("impact");
                    }
                }
            }
            if ((m.level().getGameTime() & 1) == 0) {
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, m.getX(), m.getY() + 0.1, m.getZ(), 2, 0.8, 0.05, 0.8, 0.01);
            }
        }

        // ---- the Molosse's breaths: 8 blocks from each mouth, stopped by the first solid block

        /**
         * v2.27.0 - the Tarantula's webs (Alexandre 13/12: front legs raised, it throws webs that slow its prey by 40 %
         * so it can come in): one at each time listed, aimed where its prey will be, arcing a little.
         */
        private void web(ServerLevel level, JsonObject w, float time, LivingEntity t) {
            JsonArray times = w.getAsJsonArray("times");
            for (int i = 0; i < times.size(); i++) {
                if (time < times.get(i).getAsFloat() || !done.add(2000 + i) || t == null || !t.isAlive()) {
                    continue;
                }
                Vec3 from = m.position().add(forward(yaw).scale(m.getBbWidth() * 0.5 + 0.3)).add(0, m.getBbHeight() * 0.6, 0);
                float speed = f(w, "speed", 1.3F);
                Vec3 aim = t.position().add(0, t.getBbHeight() * 0.5, 0);
                double flight = aim.distanceTo(from) / speed;
                aim = aim.add(t.getDeltaMovement().multiply(1, 0, 1).scale(flight)).add(0, 0.0125 * flight * flight, 0);
                Vec3 dir = aim.subtract(from).normalize();
                var web = new dev.behemothmoon.entity.TarantulaWeb(dev.behemothmoon.registry.ModEntities.TARANTULA_WEB.get(), level);
                web.setOwner(m);
                web.setPos(from.x, from.y, from.z);
                web.setDeltaMovement(dir.scale(speed));
                level.addFreshEntity(web);
                trace(m.baseSpecies().id + String.format(" throws a web at %s %.1f away", t.getType().toShortString(), t.distanceTo(m)));
                level.playSound(null, from.x, from.y, from.z, net.minecraft.sounds.SoundEvents.LLAMA_SPIT, net.minecraft.sounds.SoundSource.HOSTILE, 0.9F, 0.6F);
            }
        }

        private void breath(ServerLevel level, JsonObject b, float time, long now, LivingEntity t) {
            String heads = b.get("heads").getAsString();
            JsonArray off = b.getAsJsonArray("offsets");
            float from = f(b, "from", 0.65F), to = f(b, "to", 1.30F);
            for (int i = 0; i < heads.length(); i++) {
                float o = off.size() > i ? off.get(i).getAsFloat() : 0.0F;
                if (time < from + o - 0.1F || time > to + o) {
                    continue;
                }
                String head = String.valueOf(heads.charAt(i));
                float[] local = m.species().fxAt(curClip + "@" + head, time);
                Vec3 mouth;
                Vec3 dir;
                if (local != null) {
                    Vec3[] w = m.fxWorld(local, yaw);
                    mouth = w[0];
                    dir = w[1];
                } else {
                    mouth = m.position().add(forward(yaw).scale(m.getBbWidth() * 0.6)).add(0, m.getBbHeight() * 0.6, 0);
                    dir = forward(yaw);
                }
                // the jet leaves the mouth toward the foe when the foe is in front of that head
                if (t != null) {
                    Vec3 toT = t.position().add(0, t.getBbHeight() * 0.5, 0).subtract(mouth).normalize();
                    Vec3 flat = new Vec3(dir.x, 0, dir.z).normalize();
                    if (flat.dot(new Vec3(toT.x, 0, toT.z).normalize()) > Math.cos(Math.toRadians(40))) {
                        dir = toT;
                    } else {
                        dir = new Vec3(flat.x, -0.12, flat.z).normalize();
                    }
                }
                float len = f(b, "length", 8.0F);
                var hit = level.clip(new ClipContext(mouth, mouth.add(dir.scale(len)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, m));
                double reach = hit.getType() == HitResult.Type.MISS ? len : hit.getLocation().distanceTo(mouth);
                if (time < from + o) {
                    level.sendParticles(ParticleTypes.SMALL_FLAME, mouth.x, mouth.y, mouth.z, 2, 0.08, 0.08, 0.08, 0.01);
                    continue;
                }
                if (cur.has("vfx")) {
                    // v2.27.0 - the Lava Golem's spit: puffs of fire drawn as light that leave its head along the jet
                    for (int q = 0; q < 5; q++) {
                        double sp = 0.7 + m.getRandom().nextDouble() * 0.3;
                        Vec3 v = dir.scale(sp).add((m.getRandom().nextDouble() - 0.5) * 0.1, (m.getRandom().nextDouble() - 0.5) * 0.1, (m.getRandom().nextDouble() - 0.5) * 0.1);
                        level.sendParticles(dev.behemothmoon.registry.ModParticles.FLAMME_DRAKE.get(), mouth.x, mouth.y, mouth.z, 0, v.x, v.y, v.z, 1.0);
                    }
                    level.sendParticles(dev.behemothmoon.registry.ModParticles.BRAISE.get(), mouth.x, mouth.y, mouth.z, 2, 0.2, 0.2, 0.2, 0.2);
                }
                for (double k = 0.4; k < reach && !cur.has("vfx"); k += 0.7) {
                    Vec3 p = mouth.add(dir.scale(k));
                    double spread = 0.08 + k * Math.tan(Math.toRadians(f(b, "half", 10.0F)));
                    level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 1, spread * 0.5, spread * 0.5, spread * 0.5, 0.02);
                    if (b.has("bubbles")) {
                        // the Mosasaure's jet under the water: bright bubbles along it that rise and swell
                        level.sendParticles(ParticleTypes.BUBBLE, p.x, p.y, p.z, 2, spread * 0.6, spread * 0.6, spread * 0.6, 0.05);
                        level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, p.x, p.y, p.z, 1, spread * 0.5, 0.1, spread * 0.5, 0.02);
                    }
                }
                double half = Math.toRadians(f(b, "half", 10.0F));
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(mouth, mouth.add(dir.scale(reach))).inflate(1.5), e -> foe(m, e))) {
                    Vec3 c = e.position().add(0, e.getBbHeight() * 0.5, 0);
                    Vec3 rel = c.subtract(mouth);
                    double along = rel.dot(dir);
                    if (along < 0.0 || along > reach + e.getBbWidth() * 0.5) {
                        continue;
                    }
                    double off2 = rel.subtract(dir.scale(along)).length();
                    if (off2 > Math.max(0.7, along * Math.tan(half)) + e.getBbWidth() * 0.5) {
                        continue;
                    }
                    // one pass every 0.3 s for this Molosse whatever the number of jets
                    Long last = lastPass.get(e.getId());
                    if (last == null || now - last >= 6) {
                        lastPass.put(e.getId(), now);
                        hurt(m, e, attack(m) * f(b, "dmg", 0.43F), 0.0);
                        e.setSecondsOnFire(3);
                    }
                }
            }
        }

        // ---- the Titan's ground blow

        private void slam(ServerLevel level, JsonObject k, float time) {
            if (done.contains(-1) || time < f(k, "t", 1.4F)) {
                return;
            }
            done.add(-1);
            float[] local = k.has("fx") ? m.species().fxAt(k.get("fx").getAsString(), f(k, "t", 1.4F)) : null;
            Vec3 fist = local != null ? m.fxWorld(local, yaw)[0] : m.position().add(forward(yaw).scale(2.2));
            Vec3 ground = new Vec3(fist.x, m.getY() + 0.1, fist.z);
            float near = f(k, "near", 1.8F), radius = f(k, "radius", 3.0F);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(ground, ground).inflate(radius + 1.0, 2.5, radius + 1.0), e -> foe(m, e))) {
                double d = Math.sqrt(e.distanceToSqr(ground.x, e.getY(), ground.z)) - e.getBbWidth() * 0.5;
                if (d > radius || Math.abs(e.getY() - ground.y) > 2.5 || !clear(level, ground.add(0, 0.6, 0), e.position().add(0, e.getBbHeight() * 0.5, 0), m)) {
                    continue;
                }
                hurt(m, e, attack(m) * (d <= near ? f(k, "dmg", 1.0F) : f(k, "wave", 0.67F)), d <= near ? 1.2 : 0.7);
            }
            BlockState under = level.getBlockState(BlockPos.containing(ground).below());
            level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, under.isAir() ? net.minecraft.world.level.block.Blocks.BASALT.defaultBlockState() : under),
                    ground.x, ground.y + 0.2, ground.z, 60, radius * 0.4, 0.2, radius * 0.4, 0.15);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, ground.x, ground.y + 0.4, ground.z, 16, radius * 0.4, 0.3, radius * 0.4, 0.02);
            m.playKind("slam");
        }

        // ---- the Graveur: seal on the ground where the foe stood, beam from the right palm, reinforcement of an ally

        private void seal(ServerLevel level, JsonObject k, float time) {
            if (seal == null) {
                return;
            }
            float at = f(k, "t", 1.5F), r = f(k, "radius", 2.6F);
            if (!done.contains(-2)) {
                if (time < at && !done.contains(-6)) {
                    // v2.26.0 - the runic seal drawn in light on the ground (client/BloodMagic), bursting at 'at'
                    done.add(-6);
                    BloodFx.seal(level, seal, r, Math.max(4, (int) ((at - time) * 20.0F)));
                }
                if (time < at && (m.level().getGameTime() & 1) == 0) {
                    // the seal draws itself on the ground before it bursts: room to step out
                    BloodFx.sealDrawing(level, seal, r, m.getRandom());
                }
                if (time >= at) {
                    done.add(-2);
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(seal, seal).inflate(r, 2.0, r), e -> foe(m, e))) {
                        if (Math.sqrt(e.distanceToSqr(seal.x, e.getY(), seal.z)) <= r + e.getBbWidth() * 0.5 && Math.abs(e.getY() - seal.y) < 2.0) {
                            hurt(m, e, attack(m) * f(k, "dmg", 1.4F), 0.3);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, (int) f(k, "slow", 60.0F), 1), m);
                        }
                    }
                    BloodFx.sealBurst(level, seal, r);
                    m.playKind("seal");
                }
            }
        }

        private void beam(ServerLevel level, JsonObject k, float time, long now, LivingEntity t) {
            float from = f(k, "from", 1.21F), to = f(k, "to", 2.33F);
            if (time < from || time > to || t == null) {
                return;
            }
            float[] local = k.has("fx") ? m.species().fxAt(k.get("fx").getAsString(), time) : null;
            Vec3 palm = local != null ? m.fxWorld(local, yaw)[0] : m.position().add(forward(yaw).scale(0.6)).add(0, 1.5, 0);
            Vec3 dir = t.position().add(0, t.getBbHeight() * 0.55, 0).subtract(palm).normalize();
            float len = f(k, "length", 16.0F);
            var hit = level.clip(new ClipContext(palm, palm.add(dir.scale(len)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, m));
            double reach = hit.getType() == HitResult.Type.MISS ? len : hit.getLocation().distanceTo(palm);
            if (!k.has("look")) {
                BloodFx.beam(level, palm, palm.add(dir.scale(reach)), m.getRandom());
            }
            if (now % (long) f(k, "every", 5.0F) == 0) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(palm, palm.add(dir.scale(reach))).inflate(1.0), e -> foe(m, e))) {
                    Vec3 rel = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(palm);
                    double along = rel.dot(dir);
                    if (along > 0 && along <= reach + 0.5 && rel.subtract(dir.scale(along)).length() < e.getBbWidth() * 0.5 + 0.5) {
                        hurt(m, e, attack(m) * f(k, "dmg", 0.45F), 0.0);
                    }
                }
            }
            if (!done.contains(-3)) {
                done.add(-3);
                m.playKind("beam");
            }
        }

        /** An ally of the Legion within reach who is fighting and not yet reinforced. */
        private BehemoonCreature buffTarget(JsonObject k) {
            float r = f(k, "radius", 12.0F);
            BehemoonCreature best = null;
            for (BehemoonCreature o : m.level().getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(r), LegionBrain::legion)) {
                if (o != m && o.isAlive() && o.getTarget() != null && o.getTarget().isAlive() && !o.hasEffect(MobEffects.DAMAGE_BOOST) && m.getSensing().hasLineOfSight(o)) {
                    if (best == null || o.getHealth() / o.getMaxHealth() < best.getHealth() / best.getMaxHealth()) {
                        best = o;
                    }
                }
            }
            return best;
        }

        private void buff(ServerLevel level, JsonObject k, float time) {
            if (buffed == null || done.contains(-4) || time < f(k, "t", 1.46F)) {
                return;
            }
            done.add(-4);
            if (!buffed.isAlive()) {
                return;
            }
            int ticks = (int) (f(k, "seconds", 12.0F) * 20.0F);
            buffed.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, ticks, 0), m);
            buffed.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 0), m);
            buffed.heal(buffed.getMaxHealth() * 0.25F);
            BloodFx.aura(level, buffed);
            m.playKind("buff");
        }

        // ---- the Aiguilleur: three needles from its hand, and its slip away

        private void needles(ServerLevel level, JsonObject k, float time, LivingEntity t) {
            JsonArray times = k.getAsJsonArray("times");
            for (int i = 0; i < times.size(); i++) {
                if (done.contains(i) || time < times.get(i).getAsFloat()) {
                    continue;
                }
                done.add(i);
                if (t == null || !t.isAlive()) {
                    continue;
                }
                float[] local = k.has("fx") ? m.species().fxAt(k.get("fx").getAsString(), times.get(i).getAsFloat()) : null;
                Vec3 hand = local != null ? m.fxWorld(local, m.yBodyRot)[0] : m.position().add(forward(m.yBodyRot).scale(0.6)).add(0, 1.4, 0);
                dev.behemothmoon.entity.BloodNeedle n = new dev.behemothmoon.entity.BloodNeedle(dev.behemothmoon.registry.ModEntities.BLOOD_NEEDLE.get(), level);
                n.setOwner(m);
                n.setPos(hand.x, hand.y, hand.z);
                double speed = f(k, "speed", 1.8F);
                // aimed a little ahead of a moving foe
                Vec3 aim = t.position().add(0, t.getBbHeight() * 0.55, 0).add(t.getDeltaMovement().scale(hand.distanceTo(t.position()) / speed));
                n.setDeltaMovement(aim.subtract(hand).normalize().scale(speed));
                n.damage = attack(m) * f(k, "dmg", 1.0F);
                level.addFreshEntity(n);
                m.playKind("needle");
            }
        }

        private Vec3 blinkSpot(LivingEntity t, JsonObject k) {
            JsonArray dist = k.getAsJsonArray("distance");
            float lo = dist.get(0).getAsFloat(), hi = dist.get(1).getAsFloat();
            Vec3 away = m.position().subtract(t.position()).multiply(1, 0, 1);
            double base = away.lengthSqr() < 1.0E-4 ? m.getRandom().nextDouble() * Math.PI * 2 : Math.atan2(away.z, away.x);
            for (int i = 0; i < 20; i++) {
                double a = base + (m.getRandom().nextDouble() - 0.5) * Math.PI * 1.4;
                double d = lo + m.getRandom().nextDouble() * (hi - lo);
                int x = Mth.floor(t.getX() + Math.cos(a) * d), z = Mth.floor(t.getZ() + Math.sin(a) * d);
                for (int dy = 3; dy >= -4; dy--) {
                    BlockPos q = BlockPos.containing(x, t.getY() + dy, z);
                    if (!m.level().isLoaded(q)) {
                        break;
                    }
                    BlockState under = m.level().getBlockState(q.below());
                    if (under.isFaceSturdy(m.level(), q.below(), Direction.UP) && m.level().getFluidState(q).isEmpty() && m.level().getFluidState(q.below()).isEmpty()
                            && !under.is(dev.behemothmoon.registry.BehemoonBlocks.SCARLET_MAGMA.get())
                            && m.level().noCollision(m, m.getBoundingBox().move(x + 0.5 - m.getX(), q.getY() - m.getY(), z + 0.5 - m.getZ()))) {
                        Vec3 p = new Vec3(x + 0.5, q.getY(), z + 0.5);
                        if (clear(m.level(), p.add(0, 1.5, 0), t.getEyePosition(), m)) {
                            return p;
                        }
                        break;
                    }
                }
            }
            return null;
        }

        private void blink(ServerLevel level, float time, LivingEntity t) {
            JsonObject k = beh().getAsJsonObject("blink");
            if (done.contains(-5) || time < f(k, "at", 0.85F) || blinkTo == null) {
                return;
            }
            done.add(-5);
            if (!m.level().noCollision(m, m.getBoundingBox().move(blinkTo.subtract(m.position())))) {
                blinkTo = null; // the place has closed meanwhile: it stays, its spell not spent
                return;
            }
            boolean mist = k.has("look");
            if (!mist) {
                BloodFx.vanish(level, m.position(), m.getRandom());
            }
            m.teleportTo(blinkTo.x, blinkTo.y, blinkTo.z);
            m.getNavigation().stop();
            if (mist) {
                ValArts.mist(m, blinkTo);
            } else {
                BloodFx.appear(level, blinkTo, m.getRandom());
            }
            m.playKind("blink");
            // the recharge starts once it has arrived (sheet)
            blinkReady = m.level().getGameTime() + (long) f(k, "cooldown", 160.0F);
            if (t != null) {
                yaw = m.yawTo(t.position());
                m.setLockedYaw(yaw);
            }
            blinkTo = null;
        }

        // ---- moving between attacks

        /** v2.26.0 - a close fight of some seconds (lance, bite), then the run taken again (Cavalier, Tusker). */
        private boolean closeIn(LivingEntity t, double d, long now, float lo) {
            JsonObject b = beh();
            if (!b.has("melee")) {
                return false;
            }
            if (d >= lo) {
                meleeUntil = 0L;
                return false;
            }
            if (meleeUntil == 0L) {
                meleeUntil = now + (long) f(b, "melee", 120.0F);
            }
            if (now >= meleeUntil) {
                return false;
            }
            m.motion = null;
            m.fleeing = false;
            if (d > 2.8) {
                if (now >= repath) {
                    repath = now + 10;
                    m.getNavigation().moveTo(t, m.walkModifier() * 1.3);
                }
            } else {
                m.getNavigation().stop();
                m.faceYaw(m.yawTo(t.position()), 20.0F);
            }
            return true;
        }

        private void move(LivingEntity t, double d, boolean sees, long now) {
            if (m.guet) {
                m.getNavigation().stop(); // (posted in a tower: he does not leave it)
                return;
            }
            JsonObject b = beh();
            if (b.has("keep")) {
                JsonArray k = b.getAsJsonArray("keep");
                float lo = k.get(0).getAsFloat(), hi = k.get(1).getAsFloat();
                if (d < lo && sees) {
                    // a mage backs away from a foe that comes in
                    Vec3 away = m.position().subtract(t.position()).multiply(1, 0, 1).normalize().scale(4.0).add(m.position());
                    if (now >= repath) {
                        repath = now + 10;
                        m.getNavigation().moveTo(away.x, away.y, away.z, m.runModifier());
                    }
                    m.fleeing = true;
                    return;
                }
                if (d > hi || !sees) {
                    if (now >= repath) {
                        repath = now + 10;
                        m.getNavigation().moveTo(t, m.walkModifier() * 1.3);
                    }
                    m.fleeing = false;
                    return;
                }
                m.getNavigation().stop();
                m.faceYaw(m.yawTo(t.position()), 20.0F);
                return;
            }
            if (b.has("tusk_charge")) {
                if (closeIn(t, d, now, 3.5F)) {
                    return;
                }
                // the siege beast keeps room for its next run: it backs off a foe too close, waits facing it
                if (d < 3.5) {
                    Vec3 away = m.position().subtract(t.position()).multiply(1, 0, 1).normalize().scale(5.0).add(m.position());
                    if (now >= repath) {
                        repath = now + 20;
                        m.getNavigation().moveTo(away.x, away.y, away.z, m.walkModifier() * 1.6);
                    }
                    return;
                }
                if (d > 11.0 || !sees || now >= ready.getOrDefault(b.getAsJsonObject("tusk_charge").get("clip").getAsString(), 0L) && d > 4.0) {
                    // too far, out of sight, or its run is ready but its lane is not clear: it comes on
                    if (now >= repath) {
                        repath = now + 10;
                        m.getNavigation().moveTo(t, d > 14.0 ? m.runModifier() : m.walkModifier() * 1.5);
                    }
                    m.fleeing = d > 14.0;
                    return;
                }
                m.getNavigation().stop();
                m.faceYaw(m.yawTo(t.position()), 15.0F);
                return;
            }
            if (b.has("mounted")) {
                JsonObject c = b.getAsJsonObject("charge");
                float lo = c.getAsJsonArray("range").get(0).getAsFloat();
                if (closeIn(t, d, now, lo)) {
                    return;
                }
                String trot = b.has("trot") ? b.get("trot").getAsString() : null;
                if (d < lo) {
                    // too close for a charge: it rides straight off to take its run again (sheet), the way it faces
                    if (now >= repath) {
                        repath = now + 20;
                        Vec3 away = m.position().subtract(t.position()).multiply(1, 0, 1);
                        away = (away.lengthSqr() < 1.0E-3 ? forward(m.getYRot()) : away.normalize()).scale(lo + 6.0).add(m.position());
                        m.getNavigation().moveTo(away.x, away.y, away.z, m.modifierFor(f(b, "trot_speed", 2.77F)));
                    }
                    m.motion = trot;
                    return;
                }
                // v2.27.0 - no more wandering aside (it turned round and round): it wheels to face its foe and comes on
                boolean chargeReady = now >= ready.getOrDefault(c.get("clip").getAsString(), 0L);
                float hi = c.getAsJsonArray("range").get(1).getAsFloat();
                if (d <= hi && sees && !chargeReady) {
                    m.motion = null;
                    if (d > lo + 4.0) {
                        if (now >= repath) {
                            repath = now + 10;
                            m.getNavigation().moveTo(t, m.walkModifier());
                        }
                    } else {
                        m.getNavigation().stop();
                    }
                    m.faceYaw(m.yawTo(t.position()), 9.0F);
                    return;
                }
                // far, out of sight, or ready with its lane blocked: straight at its foe (the lane changes as it comes)
                m.motion = d > hi + 6.0 ? null : trot;
                if (now >= repath) {
                    repath = now + 10;
                    m.getNavigation().moveTo(t, d > hi + 6.0 ? m.runModifier() : m.modifierFor(f(b, "trot_speed", 2.77F)));
                }
                return;
            }
            if (m.swimmer()) {
                // the Mosasaure swims at its prey, a little below it (a swimmer keeps about half the asked speed)
                m.motion = null;
                m.fleeing = d > 10.0;
                m.steer(t.position().add(0.0, -0.8, 0.0), d > 10.0 ? 14.0 : 8.0, 7.0F);
                return;
            }
            if (b.has("vibration") && now - m.lastSignal > (long) f(b.getAsJsonObject("vibration"), "lose", 30.0F)) {
                // the Tarantula has lost the signal: it stops on its legs and waits for the next step (sheet)
                m.getNavigation().stop();
                m.fleeing = false;
                if (!frozen && m.species().has(b.getAsJsonObject("vibration").get("freeze").getAsString())) {
                    frozen = true;
                    m.perform(0, m.getYRot(), b.getAsJsonObject("vibration").get("freeze").getAsString());
                }
                return;
            }
            frozen = false;
            if (t != stalked) {
                stalked = t;
                stalkAt = now;
            }
            if (b.has("stalk") && d > f(b.getAsJsonObject("stalk"), "until", 11.0F)
                    && now - stalkAt < f(b.getAsJsonObject("stalk"), "max", 99.0F) * 20.0F && m.getLastHurtByMob() != t) {
                // the raptor comes in low and slow a moment, then sprints (sheet); v2.27.0 - a short moment only, never
                // once it has been struck (Alexandre: a real predator, as fast as a velociraptor, that runs its prey down)
                JsonObject k = b.getAsJsonObject("stalk");
                m.motion = k.get("clip").getAsString();
                m.fleeing = false;
                if (now >= repath || m.getNavigation().isDone()) {
                    repath = now + 10;
                    m.getNavigation().moveTo(t, m.modifierFor(f(k, "speed", 2.0F)));
                }
                return;
            }
            m.motion = null;
            // v2.26.0 - it comes within reach of its shortest close blow (the Titan's kick and headbutt, not only its slams)
            float reach = Float.MAX_VALUE;
            if (b.has("attacks")) {
                for (JsonElement e : b.getAsJsonArray("attacks")) {
                    JsonObject o = e.getAsJsonObject();
                    JsonArray r = o.getAsJsonArray("range");
                    if (r.get(0).getAsFloat() == 0.0F && f(o, "weight", 1.0F) > 0.0F) {
                        reach = Math.min(reach, r.get(1).getAsFloat() - 0.4F);
                    }
                }
            }
            reach = reach == Float.MAX_VALUE ? 2.0F : Math.max(2.0F, reach);
            boolean golem = b.has("golem"), runs = golem && away(t) > 0.04;
            if (runs && d > 1.4 && d < 6.0 && sees && Math.abs(t.getY() - m.getY()) < 1.2) {
                // on the heels of one who runs: straight at him (a way asked for again and again so near him made it halt at every step)
                m.fleeing = true;
                m.getNavigation().stop();
                m.getMoveControl().setWantedPosition(t.getX() + pace.x * 5.0, t.getY(), t.getZ() + pace.z * 5.0, m.modifierFor(f(b, "chase", 3.35F)));
                return;
            }
            if (d > (runs ? 1.4F : reach)) {
                m.fleeing = d > 5.0 || runs;
                if (now >= repath || m.getNavigation().isDone()) {
                    repath = now + 8;
                    // (the golem comes on faster than one walks: only a sprint leaves it behind)
                    m.getNavigation().moveTo(t, golem && (d > 5.0 || runs) ? m.modifierFor(f(b, "chase", 3.35F)) : d > 5.0 ? m.runModifier() : m.walkModifier() * 1.4);
                }
            } else {
                m.getNavigation().stop();
                m.fleeing = false;
                m.faceYaw(m.yawTo(t.position()), 25.0F);
            }
        }
    }

    // ------------------------------------------------------------------ the Vigie des cretes

    /**
     * It watches from its post (Veille, a short round), stops when it sees an intruder and raises its lantern; if it has
     * kept the intruder in sight until the shutter is open (1.98 s of "Signal"), the alarm goes once to the Legion already
     * within 24 blocks - no reinforcement appears. Out of sight before that, the gesture ends without an alarm. 12 s
     * between alarms, then back to its post.
     */
    static final class VigilGoal extends Goal {
        private final BehemoonCreature m;
        private Player seen;
        private long start;
        private boolean lost;
        private boolean sent;
        private long next;
        private long regarde;
        private boolean verre;

        VigilGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private JsonObject k() {
            return m.baseSpecies().behavior.getAsJsonObject("vigil");
        }

        @Override
        public boolean canUse() {
            long now = m.level().getGameTime();
            if (now < next || Math.floorMod(now - m.getId(), 5L) >= 2) {
                return false;
            }
            if (now >= regarde) {
                regarde = now + 200;
                verre = longueVue(m);
            }
            seen = seen(m, verre ? GUET : f(m.baseSpecies().behavior, "detect", 18.0F));
            return seen != null;
        }

        @Override
        public void start() {
            start = m.level().getGameTime();
            lost = false;
            sent = false;
            m.getNavigation().stop();
            m.perform(0, m.yawTo(seen.position()), k().get("clip").getAsString());
            m.playKind("spot");
        }

        @Override
        public boolean canContinueToUse() {
            return m.level().getGameTime() - start < m.species().duration(k().get("clip").getAsString()) * 20.0F && m.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            float t = (m.level().getGameTime() - start) / 20.0F;
            if (seen == null || !seen.isAlive() || seen.isSpectator() || !m.getSensing().hasLineOfSight(seen)) {
                lost = true;
            } else if (!sent) {
                m.setLockedYaw(Mth.approachDegrees(m.getYRot(), m.yawTo(seen.position()), 10.0F));
            }
            if (!sent && t >= f(k(), "at", 1.98F)) {
                sent = true;
                ServerLevel level = (ServerLevel) m.level();
                Vec3 lantern = m.position().add(forward(m.yBodyRot).scale(0.4)).add(0, 2.4, 0);
                if (!lost && seen != null) {
                    int called = 0;
                    for (BehemoonCreature o : level.getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(f(k(), "radius", 24.0F)), LegionBrain::legion)) {
                        if (o != m && !o.baseSpecies().behavior.has("vigil") && o.getTarget() == null) {
                            o.setTarget(seen);
                            called++;
                        }
                    }
                    ALARMS.put(m.getUUID(), called);
                    level.playSound(null, lantern.x, lantern.y, lantern.z, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 3.0F, 1.1F);
                    dust(level, lantern, 1.0F, 0.35F, 0.05F, 1.8F, 30, 0.3);
                    level.sendParticles(ParticleTypes.FLAME, lantern.x, lantern.y, lantern.z, 12, 0.1, 0.4, 0.1, 0.05);
                } else {
                    // the lens still shows behind the shutter, but nothing is passed on
                    ALARMS.put(m.getUUID(), -1);
                    dust(level, lantern, 1.0F, 0.6F, 0.2F, 1.0F, 6, 0.1);
                }
            }
        }

        @Override
        public void stop() {
            next = m.level().getGameTime() + (sent && !lost ? (long) f(k(), "cooldown", 240.0F) : 60L);
            seen = null;
        }
    }

    /** For the CI: what the last signal of a Vigie did (allies called, -1 = out of sight, no alarm). */
    public static final Map<UUID, Integer> ALARMS = new HashMap<>();

    // ------------------------------------------------------------------ patrols and posts

    /**
     * A patrol: its leader walks from point to point on dry ground with halts on guard; the others keep their place
     * behind it. A member without a living leader becomes its own leader.
     */
    static final class PatrolGoal extends Goal {
        private final BehemoonCreature m;
        private Vec3 to;
        private long until;

        PatrolGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private BehemoonCreature leader() {
            var tag = m.getPersistentData();
            if (!tag.hasUUID("LegionLeader") || tag.getUUID("LegionLeader").equals(m.getUUID())) {
                return null;
            }
            Entity e = ((ServerLevel) m.level()).getEntity(tag.getUUID("LegionLeader"));
            if (e instanceof BehemoonCreature l && l.isAlive() && l.distanceToSqr(m) < 64 * 64) {
                return l;
            }
            tag.putUUID("LegionLeader", m.getUUID());
            return null;
        }

        @Override
        public boolean canUse() {
            return m.pierre == null && m.owner == null && m.getTarget() == null && !m.busy() && Math.floorMod(m.level().getGameTime() - m.getId(), 20L) < 2 && !(TuskerLife.is(m) && TuskerLife.calmed(m));
        }

        @Override
        public boolean canContinueToUse() {
            return m.getTarget() == null && m.level().getGameTime() < until;
        }

        @Override
        public void start() {
            long now = m.level().getGameTime();
            BehemoonCreature l = leader();
            if (l != null) {
                // its place in the line: behind the leader, a little aside
                int slot = Math.floorMod(m.getUUID().hashCode(), 4);
                Vec3 back = forward(l.yBodyRot).scale(-(2.5 + (slot / 2) * 2.0));
                Vec3 side = forward(l.yBodyRot + 90.0F).scale(slot % 2 == 0 ? 1.6 : -1.6);
                to = l.position().add(back).add(side);
                until = now + 40;
                if (to.distanceToSqr(m.position()) > 2.0) {
                    double speed = l.getNavigation().isInProgress() ? 1.15 : 1.0;
                    m.getNavigation().moveTo(to.x, to.y, to.z, m.walkModifier() * speed);
                }
                return;
            }
            if (m.getRandom().nextInt(3) == 0) {
                // a halt on guard
                to = null;
                until = now + 80 + m.getRandom().nextInt(120);
                m.getNavigation().stop();
                return;
            }
            to = point();
            until = now + 400;
            if (to != null) {
                m.getNavigation().moveTo(to.x, to.y, to.z, m.walkModifier());
            }
        }

        @Override
        public void tick() {
            if (to != null && m.getNavigation().isDone() && leader() == null) {
                until = 0;
            }
        }

        /** A dry point of the scarlet ground 10 to 22 blocks away. */
        private Vec3 point() {
            for (int i = 0; i < 12; i++) {
                double a = m.getRandom().nextDouble() * Math.PI * 2;
                double d = 10 + m.getRandom().nextDouble() * 12;
                int x = Mth.floor(m.getX() + Math.cos(a) * d), z = Mth.floor(m.getZ() + Math.sin(a) * d);
                BlockPos q = BlockPos.containing(x, m.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                if (!m.level().isLoaded(q) || Math.abs(q.getY() - m.getY()) > 6) {
                    continue;
                }
                if (dry(m.level(), q)) {
                    return Vec3.atBottomCenterOf(q);
                }
            }
            return null;
        }
    }

    /** Dry footing for the Legion: a solid block, no fluid, not the Scarlet Magma (its own patrols stay off it). */
    public static boolean dry(Level level, BlockPos feet) {
        BlockState under = level.getBlockState(feet.below());
        return under.isFaceSturdy(level, feet.below(), Direction.UP) && level.getFluidState(feet).isEmpty() && level.getFluidState(feet.below()).isEmpty()
                && !under.is(dev.behemothmoon.registry.BehemoonBlocks.SCARLET_MAGMA.get()) && !under.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK);
    }

    /** Those who guard a place (Titan, Molosse, the Cavalier on its ground) go back to it when there is no one to fight. */
    static final class PostGoal extends Goal {
        private final BehemoonCreature m;

        PostGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (m.home == null) {
                m.home = m.blockPosition();
            }
            if (m.pierre != null || dev.behemothmoon.alliances.Serviteurs.est(m) || m.baseSpecies().behavior.has("patrol") && !(TuskerLife.is(m) && TuskerLife.calmed(m)) || m.isLeashed() || m.baby()) {
                return false;
            }
            // v2.35.0 - those who make rounds (soldiers, golem) come back from beyond them
            float round = place(m, m.baseSpecies().behavior, "round", 0.0F);
            return m.getTarget() == null && !m.busy() && m.home.distSqr(m.blockPosition()) > Math.max(64.0F, (round + 2.0F) * (round + 2.0F)) && Math.floorMod(m.level().getGameTime() - m.getId(), 20L) < 2;
        }

        @Override
        public boolean canContinueToUse() {
            return m.getTarget() == null && m.home != null && m.home.distSqr(m.blockPosition()) > 9 && !m.getNavigation().isDone();
        }

        @Override
        public void start() {
            m.getNavigation().moveTo(m.home.getX() + 0.5, m.home.getY(), m.home.getZ() + 0.5, m.walkModifier());
        }
    }
}
