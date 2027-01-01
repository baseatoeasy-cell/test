package dev.behemothmoon.creature;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.behemothmoon.entity.ValBolt;
import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * v2.35.0 - the arts of the Val's seven soldiers (Garde d'Ilun, ChatGPT's lot V3): arrows, bolts and selenite shards that
 * never touch an ally, the crystal fault that runs along the ground, the prism ray, the step of mist, and the healer's
 * two cares. The server decides; the clients draw the light (client/fx/ValSpells) from one message by spell.
 */
public final class ValArts {

    public static final int SOIN = 0, AURA = 1, ECLATS = 2, GEODE = 3, PRISME = 4, BRUME = 5;

    private ValArts() {
    }

    private static String look(JsonObject a) {
        for (String k : new String[]{"bolts", "beam", "geode"}) {
            if (a.has(k) && a.getAsJsonObject(k).has("look")) {
                return a.getAsJsonObject(k).get("look").getAsString();
            }
        }
        return "";
    }

    /** The first gesture of an attack: the spells the clients draw from it. */
    static void cast(BehemoonCreature m, JsonObject a, LivingEntity t) {
        switch (look(a)) {
            case "eclats" -> BMNetwork.valSpell(m, ECLATS, t == null ? List.of() : List.of(t.getId()), List.of());
            case "prisme" -> BMNetwork.valSpell(m, PRISME, t == null ? List.of() : List.of(t.getId()), List.of());
            default -> {
            }
        }
    }

    /** Arrows, bolts, shards: each leaves at its time, from the hand, if the foe is still there and in sight. */
    static void bolts(BehemoonCreature m, JsonObject k, float time, LivingEntity t, Set<Integer> done) {
        JsonArray times = k.getAsJsonArray("times");
        for (int i = 0; i < times.size(); i++) {
            if (time < times.get(i).getAsFloat() || !done.add(500 + i) || t == null || !t.isAlive()) {
                continue;
            }
            float[] local = m.species().fxAt(k.get("fx").getAsString(), times.get(i).getAsFloat());
            Vec3 from = local != null ? m.fxWorld(local, m.yBodyRot)[0] : m.getEyePosition();
            int kind = LegionBrain.f(k, "kind", 0) == 0 ? ValBolt.ARROW : (int) LegionBrain.f(k, "kind", 0);
            if (kind == ValBolt.SHARD) { // the three prisms wait in a fan over the hand
                from = from.add(LegionBrain.forward(m.yBodyRot + 90).scale((1 - i) * 0.19)).add(0, 0.49 - Math.abs(i - 1) * 0.1, 0);
            }
            Vec3 heart = t.position().add(0, t.getBbHeight() * 0.6, 0);
            if (!LegionBrain.clear(m.level(), from, heart, m) && !m.getSensing().hasLineOfSight(t)) {
                continue;
            }
            double speed = LegionBrain.f(k, "speed", 2.2F), drop = LegionBrain.f(k, "gravity", 0.0F);
            double ticks = from.distanceTo(heart) / speed;
            Vec3 aim = heart.add(new Vec3(t.getX() - t.xo, 0, t.getZ() - t.zo).scale(Math.min(ticks, 12)));
            ValBolt b = new ValBolt(ModEntities.VAL_BOLT.get(), m.level());
            b.setup(m, kind, (float) (LegionBrain.attack(m) * LegionBrain.f(k, "dmg", 1.0F)), LegionBrain.f(k, "reach", 26.0F), (float) drop);
            b.setPos(from);
            // (aimed over the foe by what the arrow falls on the way)
            b.launch(aim.subtract(from).normalize().scale(speed).add(0, drop * ticks * 0.5, 0));
            m.level().addFreshEntity(b);
            m.playKind("tir");
        }
    }

    /** The crystal fault: nine sprays along the ground toward the foe, one after the other, cut short by a wall. */
    static void geode(BehemoonCreature m, JsonObject k, float time, LivingEntity t, float yaw, Set<Integer> done) {
        if (time < LegionBrain.f(k, "t", 1.03F) || !(m.level() instanceof ServerLevel level)) {
            return;
        }
        if (done.add(600)) {
            double len = Mth.clamp((t != null ? m.distanceTo(t) : 8.0) + 1.5, 5.0, LegionBrain.f(k, "length", 15.0F));
            List<Vec3> points = new ArrayList<>();
            Vec3 dir = LegionBrain.forward(yaw), side = LegionBrain.forward(yaw + 90);
            double y = m.getY();
            for (int i = 0; i < 9; i++) {
                double d = 1.6 + (len - 1.6) * i / 8.0;
                Vec3 q = m.position().add(dir.scale(d)).add(side.scale((i % 2 == 0 ? 1 : -1) * (0.27 + i * 0.05)));
                Double floor = floor(level, q.x, y, q.z);
                if (floor == null || !LegionBrain.clear(level, new Vec3(m.getX(), Math.max(y, floor) + 0.7, m.getZ()), new Vec3(q.x, floor + 0.7, q.z), m) && i > 1) {
                    break;
                }
                y = floor;
                points.add(new Vec3(q.x, floor, q.z));
            }
            m.arts = points;
            BMNetwork.valSpell(m, GEODE, List.of(), points);
        }
        for (int i = 0; m.arts != null && i < m.arts.size(); i++) {
            if (time < LegionBrain.f(k, "t", 1.03F) + 0.086F * i || !done.add(610 + i)) {
                continue;
            }
            Vec3 c = m.arts.get(i);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(1.7, 1.2, 1.7).expandTowards(0, 1.2, 0), e -> LegionBrain.foe(m, e))) {
                if (done.add(100000 + e.getId()) && LegionBrain.hurt(m, e, LegionBrain.attack(m) * LegionBrain.f(k, "dmg", 0.9F), 0.0)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, (int) LegionBrain.f(k, "hold", 50.0F), 5), m);
                    e.setDeltaMovement(e.getDeltaMovement().multiply(0.1, 1, 0.1));
                    e.hurtMarked = true;
                }
            }
        }
    }

    private static Double floor(ServerLevel level, double x, double y, double z) {
        for (int dy = 2; dy >= -3; dy--) {
            BlockPos p = BlockPos.containing(x, y + dy - 0.5, z);
            var shape = level.getBlockState(p).getCollisionShape(level, p);
            if (!shape.isEmpty() && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) {
                return p.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
            }
        }
        return null;
    }

    /** The step of mist: rings close where the mage was, open where it comes. */
    static void mist(BehemoonCreature m, Vec3 from) {
        BMNetwork.valSpell(m, BRUME, List.of(), List.of(from, m.position()));
    }

    // ------------------------------------------------------------------ the healer

    static boolean patient(BehemoonCreature m, LivingEntity e) {
        if (e == m || !e.isAlive() || e.getHealth() >= e.getMaxHealth() - 0.5F) {
            return false;
        }
        if (e instanceof Player p) {
            Long until = RoyalGuard.ANGER.get(p.getUUID());
            return !p.isSpectator() && !p.isCreative() && (until == null || until < m.level().getGameTime());
        }
        return RoyalGuard.friend(e);
    }

    /**
     * The Soigneuse du Jardin: no foe of her own. She keeps behind, runs from what comes at her, mends the most wounded
     * ally in sight (guards, Séléniens, players and their pets), or opens the garden circle when two or more stand in it.
     */
    static final class CareGoal extends Goal {
        private final BehemoonCreature m;
        private LivingEntity one;
        private boolean circle;
        private long start, ready, circleReady, repath;
        private boolean given;
        private boolean casting;

        CareGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private JsonObject k() {
            return m.baseSpecies().behavior.getAsJsonObject("care");
        }

        private List<LivingEntity> wounded(double r) {
            List<LivingEntity> l = m.level().getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(r, 6, r), e -> patient(m, e));
            l.sort((a, b) -> Float.compare(a.getHealth() / a.getMaxHealth(), b.getHealth() / b.getMaxHealth()));
            return l;
        }

        private LivingEntity threat() {
            LivingEntity best = null;
            for (LivingEntity e : m.level().getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(6, 3, 6), e -> RoyalGuard.foe(m, e))) {
                if (best == null || e.distanceToSqr(m) < best.distanceToSqr(m)) {
                    best = e;
                }
            }
            return best;
        }

        @Override
        public boolean canUse() {
            if (Math.floorMod(m.level().getGameTime() - m.getId(), 10L) > 1) {
                return false;
            }
            return threat() != null || !wounded(18).isEmpty();
        }

        @Override
        public boolean canContinueToUse() {
            return casting || threat() != null || !wounded(20).isEmpty();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            casting = false;
            m.fleeing = false;
            m.getNavigation().stop();
        }

        @Override
        public void tick() {
            long now = m.level().getGameTime();
            LivingEntity foe = Math.floorMod(now, 5L) == 0 || casting ? threat() : null;
            if (casting) {
                String clip = circle ? "aura" : "soin";
                float time = (now - start) / 20.0F;
                if (foe != null && foe.distanceToSqr(m) < 12 && !given || !clip.equals(m.clip()) && time > 0.2F) {
                    m.stopActions(); // she breaks off and runs
                    casting = false;
                    ready = now + 20;
                    return;
                }
                if (one != null && one.isAlive() && !given) {
                    m.setLockedYaw(Mth.approachDegrees(m.getYRot(), m.yawTo(one.position()), 12));
                }
                if (!given && time >= (circle ? 1.8F : 1.9F)) {
                    given = true;
                    give(now);
                }
                if (time >= m.species().duration(clip)) {
                    casting = false;
                    ready = now + (long) LegionBrain.f(k(), "rest", 20.0F);
                }
                return;
            }
            if (foe != null) {
                if (now >= repath) {
                    repath = now + 10;
                    Vec3 away = m.position().subtract(foe.position()).multiply(1, 0, 1).normalize().scale(8).add(m.position());
                    m.fleeing = true;
                    m.getNavigation().moveTo(away.x, away.y, away.z, m.runModifier());
                }
                return;
            }
            if (m.fleeing && !m.getNavigation().isDone()) {
                return;
            }
            m.fleeing = false;
            List<LivingEntity> all = wounded(20);
            if (all.isEmpty() || now < ready) {
                return;
            }
            float r = LegionBrain.f(k(), "radius", 4.5F);
            long near = all.stream().filter(e -> e.distanceToSqr(m) <= r * r).count();
            LivingEntity p = all.get(0);
            if (near >= 2 && now >= circleReady) {
                begin(null, now);
            } else if (p.distanceToSqr(m) <= 81 && m.getSensing().hasLineOfSight(p)) {
                begin(p, now);
            } else if (now >= repath) {
                repath = now + 10;
                m.getNavigation().moveTo(p, m.runModifier());
            }
        }

        private void begin(LivingEntity p, long now) {
            circle = p == null;
            one = p;
            start = now;
            given = false;
            casting = true;
            m.getNavigation().stop();
            m.perform(0, p != null ? m.yawTo(p.position()) : m.getYRot(), circle ? "aura" : "soin");
            BMNetwork.valSpell(m, circle ? AURA : SOIN, p == null ? List.of() : List.of(p.getId()), List.of());
        }

        private void give(long now) {
            JsonObject k = k();
            if (circle) {
                circleReady = now + (long) LegionBrain.f(k, "circle_cooldown", 140.0F);
                float r = LegionBrain.f(k, "radius", 4.5F);
                for (LivingEntity e : wounded(r)) {
                    if (e.distanceToSqr(m) <= r * r) {
                        mend(e, LegionBrain.f(k, "circle", 6.0F), LegionBrain.f(k, "circle_share", 0.08F));
                    }
                }
            } else if (one != null && one.isAlive() && one.distanceToSqr(m) <= 144) {
                mend(one, LegionBrain.f(k, "one", 8.0F), LegionBrain.f(k, "one_share", 0.14F));
            }
        }

        private void mend(LivingEntity e, float flat, float share) {
            e.heal(Math.max(flat, e.getMaxHealth() * share));
            e.removeEffect(MobEffects.POISON);
            e.removeEffect(MobEffects.WITHER);
        }
    }

    /**
     * At peace: short rounds about its post, with stops (the soldiers, the golem). Where the Val's patrol paving is laid
     * (pavés de ronde), a soldier walks from one to the next, all the way round, turns back at the end of a line; those
     * near him fall in behind (after RondeDuVal, ChatGPT's architecture lot: two blocks apart, he waits for the last one).
     */
    static final class RoundGoal extends Goal {
        private final BehemoonCreature m;
        private long next;
        private final java.util.ArrayDeque<BlockPos> walked = new java.util.ArrayDeque<>();
        private BlockPos stone;
        private BehemoonCreature chief;
        private long repath;
        private long look;

        RoundGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean marker(BlockPos p) {
            return m.level().isLoaded(p) && m.level().getBlockState(p).is(PATROL);
        }

        /** The next paving stone: near, ahead rather than behind, not one of the last walked. */
        private BlockPos following() {
            BlockPos here = stone != null ? stone : m.blockPosition().below();
            BlockPos last = walked.size() > 1 ? walked.stream().skip(1).findFirst().orElse(null) : null;
            double hx = last == null ? 0 : here.getX() - last.getX(), hz = last == null ? 0 : here.getZ() - last.getZ(), hl = Math.max(0.1, Math.sqrt(hx * hx + hz * hz));
            BlockPos best = null;
            double score = Double.MAX_VALUE;
            for (BlockPos q : BlockPos.betweenClosed(here.offset(-12, -3, -12), here.offset(12, 3, 12))) {
                double dx = q.getX() - here.getX(), dz = q.getZ() - here.getZ(), d = Math.sqrt(dx * dx + dz * dz);
                if (d < 1.5 || d > 12.5 || !marker(q) || walked.contains(q)) {
                    continue;
                }
                double turn = last == null ? 0 : 1 - (dx * hx + dz * hz) / (d * hl);
                if (d + turn * 2.5 < score && LegionBrain.dry(m.level(), q.above())) {
                    score = d + turn * 2.5;
                    best = q.immutable();
                }
            }
            return best;
        }

        private BehemoonCreature leader() {
            for (BehemoonCreature o : m.level().getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(9, 3, 9), RoyalGuard::is)) {
                if (o.patrol && o != m && o.getId() < m.getId() && o.getTarget() == null) {
                    return o;
                }
            }
            return null;
        }

        @Override
        public boolean canUse() {
            long now = m.level().getGameTime();
            if (next == 0) {
                next = now + 40 + m.getRandom().nextInt(80);
            }
            if (m.pierre != null || now < next || m.getTarget() != null || m.busy() || m.isLeashed() || m.sitting) {
                return false;
            }
            if (m.home == null) {
                m.home = m.blockPosition();
            }
            chief = null;
            if (!m.baseSpecies().behavior.has("golem")) {
                chief = leader();
                if (chief == null && walked.isEmpty()) {
                    walked.addFirst(m.blockPosition().below()); // (it goes on from where it stands, and does not come back on it at once)
                }
                BlockPos to = chief == null ? following() : null;
                if (chief == null && to == null && stone != null) {
                    walked.clear(); // the end of the line: back the other way
                    walked.addFirst(stone);
                    to = following();
                }
                if (chief != null || to != null) {
                    m.patrol = true;
                    stone = to;
                    return true;
                }
            }
            m.patrol = false;
            if (m.owner == null && dev.behemothmoon.val.GolemDuVal.is(m)) {
                // the golem of a village walks its streets, from one end to the other
                next = now + 60 + m.getRandom().nextInt(120);
                Vec3 to = dev.behemothmoon.val.GolemDuVal.stroll(m, LegionBrain.place(m, m.baseSpecies().behavior, "round", 10.0F));
                return to != null && m.getNavigation().moveTo(to.x, to.y, to.z, m.walkModifier());
            }
            next = now + 120 + m.getRandom().nextInt(200);
            float r = LegionBrain.f(m.baseSpecies().behavior, "round", 10.0F);
            Vec3 home = Vec3.atBottomCenterOf(m.home);
            for (int i = 0; i < 8; i++) {
                Vec3 to = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPos(m, 9, 3);
                if (to != null && to.distanceToSqr(home) <= r * r && LegionBrain.dry(m.level(), BlockPos.containing(to))
                        && !(m.level().getBlockState(BlockPos.containing(to).below()).getBlock() instanceof net.minecraft.world.level.block.FarmBlock)) {
                    return m.getNavigation().moveTo(to.x, to.y, to.z, m.walkModifier());
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            if (m.getTarget() != null) {
                return false;
            }
            if (chief != null) {
                return chief.isAlive() && chief.patrol && chief.distanceToSqr(m) < 200;
            }
            return stone != null ? marker(stone) && m.level().getGameTime() - repath < 400 : !m.getNavigation().isDone();
        }

        @Override
        public void start() {
            repath = m.level().getGameTime();
            if (stone != null) {
                m.getNavigation().moveTo(m.getNavigation().createPath(stone.above(), 0), m.walkModifier() * 1.15);
            }
        }

        @Override
        public void tick() {
            long now = m.level().getGameTime();
            if (chief != null) {
                m.home = chief.home;
                double d = m.distanceTo(chief);
                if (d > 2.6 && now >= repath) {
                    repath = now + 8;
                    m.getNavigation().moveTo(chief, m.walkModifier() * (d > 5 ? 1.5 : 1.15));
                } else if (d < 2.0) {
                    m.getNavigation().stop();
                }
                return;
            }
            if (stone == null) {
                return;
            }
            double dx = stone.getX() + 0.5 - m.getX(), dz = stone.getZ() + 0.5 - m.getZ();
            if (dx * dx + dz * dz < 1.5) {
                walked.addFirst(stone);
                while (walked.size() > 24) {
                    walked.removeLast();
                }
                m.home = stone.above();
                BlockPos to = following();
                if (to == null) {
                    next = now + 60; // a stop, then the way back
                    m.getNavigation().stop();
                    BlockPos end = stone;
                    walked.clear();
                    walked.addFirst(end);
                    to = following();
                }
                stone = to;
                repath = now;
                start();
            } else if (now >= look) {
                look = now + 20;
                // the last of his file more than six blocks behind: he waits
                boolean late = false;
                for (BehemoonCreature o : m.level().getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(12, 3, 12), RoyalGuard::is)) {
                    late |= o.patrol && o != m && o.getId() > m.getId() && o.distanceTo(m) > 6 && o.getTarget() == null;
                }
                if (late) {
                    m.getNavigation().stop();
                } else if (m.getNavigation().isDone()) {
                    m.getNavigation().moveTo(m.getNavigation().createPath(stone.above(), 0), m.walkModifier() * 1.15);
                }
            }
        }

        @Override
        public void stop() {
            m.getNavigation().stop();
            if (chief == null && stone == null) {
                m.patrol = false;
            }
            chief = null;
        }
    }

    /** The paving that marks a patrol's way (the Val's "Pavé de ronde"). */
    static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> PATROL = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.BLOCK, dev.behemothmoon.BehemothMoon.id("pave_de_ronde"));
}
