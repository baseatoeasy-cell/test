package dev.behemothmoon.creature;

import com.google.gson.JsonObject;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * v2.25.1 - the life of the scarlet region besides the Legion (Alexandre, 12/12: the land, the sea and the caves): the
 * sheets of the delivery "Terres et Mer ecarlates" and "Grottes ecarlates".
 * <ul>
 *   <li>Lava Golem: asleep curled in a recess; wakes at a block mined within 12, a sprint within 7, a blow or a fall within
 *   9, or struck; breaks through what stands between it and its prey; back to sleep after 8 s with no signal.</li>
 *   <li>Gecko des lianes: climbs the walls, flees, jumps to a vine; a Tarantula's bite on its tail takes only the tail
 *   (one decoy that wriggles 2 s), which grows back in 120 s.</li>
 *   <li>Roussette des fumerolles: hangs under the vaults in colonies, flies off together when disturbed, takes another
 *   roost within 8 blocks.</li>
 *   <li>Charognard ecarlate: circles over a fight or a patrol, lands by the remains, pecks and leaves the bones.</li>
 *   <li>Detritivore volcanique: digs through the remains on the ground (they go), buries itself when in danger.</li>
 *   <li>Prionosuchus des greves: basks on the shore, dives when disturbed, comes back; bites back when struck.</li>
 * </ul>
 * The Tarantula hears the steps (10 blocks); the Fauchecendre, the Mosasaure and the Golem fight with LegionBrain's fight.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class ScarletFauna {

    private ScarletFauna() {
    }

    public static void install(BehemoonCreature m, GoalSelector goals, GoalSelector targets) {
        JsonObject b = m.baseSpecies().behavior;
        if (b.has("predator") || b.has("shore")) {
            LegionBrain.installPredator(m, goals, targets);
        }
        if (b.has("vibration")) {
            targets.addGoal(2, new VibrationGoal(m));
        }
        if (b.has("golem")) {
            goals.addGoal(0, new GolemGoal(m));
        }
        if (b.has("shore")) {
            goals.addGoal(2, new ShoreGoal(m));
        }
        if (b.has("scavenger")) {
            goals.addGoal(2, new ScavengerGoal(m));
        }
        if (b.has("detritivore")) {
            goals.addGoal(2, new DetritivoreGoal(m));
        }
        if (b.has("roost")) {
            goals.addGoal(2, new RoostGoal(m));
        }
        if (b.has("gecko")) {
            goals.addGoal(2, new GeckoGoal(m));
        }
        if (b.has("decoy")) {
            goals.addGoal(0, new DecoyGoal(m));
        }
    }

    static boolean is(LivingEntity e, String id) {
        return e instanceof BehemoonCreature c && c.baseSpecies().id.equals(id);
    }

    /** A Lava Golem asleep does not see, hear nor fight until something wakes it. */
    public static boolean dormant(BehemoonCreature m) {
        return (m.state() & 4) != 0;
    }

    static Player near(BehemoonCreature m, double r, boolean sneakersToo) {
        Player best = null;
        double bd = r * r;
        for (Player p : m.level().players()) {
            if (p.isSpectator() || p.isCreative() || !p.isAlive() || !sneakersToo && p.isShiftKeyDown()) {
                continue;
            }
            double d = p.distanceToSqr(m);
            if (d < bd) {
                bd = d;
                best = p;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ events: deaths for the scavengers, noises for the golems

    /** Recent deaths on the scarlet lands: where and when (the Charognards circle over them). */
    static final List<long[]> DEATHS = new ArrayList<>();

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        if (!(e.level() instanceof ServerLevel level) || !level.dimension().equals(Behemoon.LEVEL) || e.getBbWidth() < 0.5F) {
            return;
        }
        synchronized (DEATHS) {
            DEATHS.add(new long[]{e.blockPosition().asLong(), level.getGameTime(), 0});
            if (DEATHS.size() > 64) {
                DEATHS.remove(0);
            }
        }
        alarm(level, e.position(), 9.0, null);
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension().equals(Behemoon.LEVEL) && event.getPlayer() != null) {
            alarm(level, Vec3.atCenterOf(event.getPos()), 12.0, null);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity e = event.getEntity();
        // v2.26.0 - the noise of a fight (a blow, a shot), not a burn on the magma nor a fall
        if (e.level() instanceof ServerLevel level && level.dimension().equals(Behemoon.LEVEL) && event.getSource().getEntity() != null) {
            alarm(level, e.position(), 9.0, e);
        }
    }

    /** A noise for the sleeping golems within r blocks (not their own blows). */
    static void alarm(ServerLevel level, Vec3 at, double r, LivingEntity source) {
        for (BehemoonCreature g : level.getEntitiesOfClass(BehemoonCreature.class, new AABB(at, at).inflate(r), c -> c.baseSpecies().behavior.has("golem"))) {
            if (g == source || source != null && source.getLastHurtByMob() == g) {
                continue;
            }
            g.lastSignal = level.getGameTime();
            g.signalAt = at;
            LegionBrain.trace("golem signalled at " + BlockPos.containing(at).toShortString() + (source != null ? " by " + source.getType().toShortString() : ""));
        }
    }

    /**
     * Before the damage: a Tarantula's bite on a Gecko still tailed takes only the tail (the decoy appears where it came
     * off, the Tarantula turns to it); true when the blow is taken by that.
     */
    public static boolean intercept(BehemoonCreature m, DamageSource source) {
        if (m.baseSpecies().behavior.has("golem") && dormant(m)) {
            m.lastSignal = m.level().getGameTime();
            m.signalAt = source.getEntity() != null ? source.getEntity().position() : m.position();
        }
        if (!m.baseSpecies().behavior.has("gecko") || (m.state() & 1) != 0 || !(source.getEntity() instanceof BehemoonCreature t)
                || !t.baseSpecies().id.equals("tarantule_des_failles")) {
            return false;
        }
        ServerLevel level = (ServerLevel) m.level();
        m.setState(1, true);
        m.tailAt = level.getGameTime();
        m.perform(0, m.getYRot(), "gecko.autotomie");
        m.playKind("autotomy");
        Vec3 back = LegionBrain.forward(m.getYRot()).scale(-0.45);
        var decoy = dev.behemothmoon.registry.ModCreatures.TYPES.get("queue_de_gecko").get().create(level);
        if (decoy != null) {
            decoy.moveTo(m.getX() + back.x, m.getY(), m.getZ() + back.z, m.getYRot(), 0.0F);
            level.addFreshEntity(decoy);
            t.setTarget(decoy);
        }
        m.lastAlarm = level.getGameTime();
        m.threat = t.position();
        return true;
    }

    // ------------------------------------------------------------------ the Tarantula hears the steps

    /** Steps within 10 blocks (a player walking or running, not sneaking; a Gecko moving): its prey and its signal. */
    static final class VibrationGoal extends net.minecraft.world.entity.ai.goal.target.TargetGoal {
        private final BehemoonCreature m;
        private final java.util.Map<Integer, Vec3> was = new java.util.HashMap<>();

        VibrationGoal(BehemoonCreature m) {
            super(m, false);
            this.m = m;
        }

        @Override
        public boolean canUse() {
            long now = m.level().getGameTime();
            if (Math.floorMod(now - m.getId(), 5L) >= 2) {
                return false;
            }
            JsonObject v = m.baseSpecies().behavior.getAsJsonObject("vibration");
            float r = LegionBrain.f(v, "range", 10.0F);
            LivingEntity best = null;
            double bd = r * r;
            for (LivingEntity e : m.level().getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(r), e -> e != m && e.isAlive())) {
                boolean prey = e instanceof Player p ? !p.isCreative() && !p.isSpectator() : is(e, "gecko_des_lianes");
                if (!prey) {
                    continue;
                }
                Vec3 before = was.put(e.getId(), e.position());
                boolean stepping = before != null && before.distanceToSqr(e.position()) > 0.01 && e.onGround() && !e.isShiftKeyDown();
                double d = e.distanceToSqr(m);
                if (stepping && d < bd) {
                    bd = d;
                    best = e;
                }
            }
            if (was.size() > 64) {
                was.clear();
            }
            if (best == null) {
                return false;
            }
            if (now - m.lastSignal > 40 && m.getTarget() == null && !m.busy()) {
                m.perform(0, m.yawTo(best.position()), v.get("listen").getAsString());
                m.playKind("listen");
            }
            m.lastSignal = now;
            m.signalAt = best.position();
            if (m.getTarget() != best) {
                LegionBrain.trace("tarantula hears " + best.getType().toShortString() + String.format(" at %.1f", best.distanceTo(m)));
            }
            m.setTarget(best);
            return false;
        }
    }

    // ------------------------------------------------------------------ Lava Golem

    static final class GolemGoal extends Goal {
        private final BehemoonCreature m;
        private long wakeEnd;
        private Player waker;
        private long breachStart = -1;
        private final List<BlockPos> breach = new ArrayList<>();
        private long nextBreachCheck;
        private boolean home;
        // v2.27.0 - its roar on waking (ground shaking, fire spat), and the long road after its foe
        private long roarAt = -1;
        private boolean trek;

        GolemGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (m.home == null) {
                m.home = m.blockPosition();
            }
            long now = m.level().getGameTime();
            if (dormant(m)) {
                return true;
            }
            if (now < wakeEnd || breachStart >= 0 || roarAt >= 0) {
                return true;
            }
            // v2.27.0 (Alexandre: once a player has woken it, it never stops hunting him; the only way out is to kill
            // it) - its grudge: whoever it has fought, it goes after again and again, as far as he goes in this world
            Player grudge = grudge();
            if (m.getTarget() instanceof Player p && grudge == null) {
                m.getPersistentData().putUUID(GRUDGE, p.getUUID());
                grudge = p;
            }
            if (grudge != null) {
                if (m.getTarget() == null) {
                    m.setTarget(grudge);
                }
                if (grudge.distanceTo(m) > 72.0F) {
                    trek = true;
                    return true;
                }
            }
            // nothing heard, nobody to fight for 8 s: back to its recess, to sleep
            if (grudge == null && m.getTarget() == null && now - m.lastSignal > 160 && now - m.lastAlarm > 160) {
                home = true;
                return true;
            }
            return m.getTarget() != null && now >= nextBreachCheck && needsBreach();
        }

        private static final String GRUDGE = "GolemGrudge";

        private Player grudge() {
            if (!m.getPersistentData().hasUUID(GRUDGE)) {
                return null;
            }
            Player p = m.level().getPlayerByUUID(m.getPersistentData().getUUID(GRUDGE));
            return p != null && p.isAlive() && !p.isCreative() && !p.isSpectator() ? p : null;
        }

        @Override
        public boolean canContinueToUse() {
            long now = m.level().getGameTime();
            if (trek) {
                Player g = grudge();
                trek = g != null && g.distanceTo(m) > 56.0F;
                return trek;
            }
            return dormant(m) || now < wakeEnd || breachStart >= 0 || roarAt >= 0 || home && m.getTarget() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            home = false;
            m.motion = null;
        }

        @Override
        public void tick() {
            ServerLevel level = (ServerLevel) m.level();
            long now = level.getGameTime();
            if (dormant(m)) {
                m.getNavigation().stop();
                m.motion = "lava_golem.sleep";
                Player sprinter = near(m, 7.0, false);
                // v2.29.0: a Lynx-fur lining muffles the running (never the mining nor the blows: the signals)
                boolean heard = now - m.lastSignal < 20 || sprinter != null && sprinter.isSprinting()
                        && sprinter.distanceTo(m) < 7.0 * dev.behemothmoon.camp.Loom.hearing(sprinter);
                if (heard) {
                    LegionBrain.trace("golem wakes: " + (sprinter != null && sprinter.isSprinting() ? "a sprinter at " + String.format("%.1f", sprinter.distanceTo(m)) : "a signal " + (now - m.lastSignal) + " ticks ago"));
                    // it uncurls, turns to the noise: about 46 ticks before it can strike (sheet)
                    m.setState(4, false);
                    m.motion = null;
                    Vec3 to = sprinter != null && sprinter.isSprinting() ? sprinter.position() : m.signalAt != null ? m.signalAt : m.position();
                    m.perform(0, m.yawTo(to), "lava_golem.wake");
                    m.playKind("wake");
                    wakeEnd = now + 46;
                    m.lastSignal = now;
                    waker = sprinter != null && sprinter.isSprinting() ? sprinter : null;
                }
                return;
            }
            if (now < wakeEnd) {
                if (now == wakeEnd - 1) {
                    // v2.26.0 - the one whose running woke it is its foe (it felt him through the stone), else who it sees
                    Player p = waker != null && waker.isAlive() && !waker.isCreative() && !waker.isSpectator() && waker.distanceTo(m) < 24.0F ? waker : LegionBrain.seen(m, 16.0F);
                    if (p == null && m.signalAt != null) {
                        // v2.27.0 - who mined by it, even unseen: the nearest player to the noise
                        Player q = level.getNearestPlayer(m.signalAt.x, m.signalAt.y, m.signalAt.z, 16.0, e -> e instanceof Player pl && !pl.isCreative() && !pl.isSpectator());
                        p = q;
                    }
                    waker = null;
                    LegionBrain.trace("golem awake, foe " + (p != null ? p.getName().getString() : "none"));
                    if (p != null) {
                        m.setTarget(p);
                        m.getPersistentData().putUUID(GRUDGE, p.getUUID());
                    } else if (m.signalAt != null) {
                        m.getNavigation().moveTo(m.signalAt.x, m.signalAt.y, m.signalAt.z, m.walkModifier());
                    }
                    // the roar
                    roarAt = now;
                    m.perform(0, p != null ? m.yawTo(p.position()) : m.getYRot(), "lava_golem.rugissement");
                }
                return;
            }
            if (roarAt >= 0) {
                roar(level, now);
                return;
            }
            if (trek) {
                // its foe is far: it takes the road toward him, a stretch at a time
                Player g = grudge();
                if (g != null && (m.getNavigation().isDone() || now % 60 == 0)) {
                    Vec3 dir = g.position().subtract(m.position()).normalize();
                    Vec3 to = m.position().add(dir.scale(32.0));
                    m.getNavigation().moveTo(to.x, to.y, to.z, m.runModifier());
                }
                return;
            }
            if (breachStart >= 0) {
                tickBreach(level, now);
                return;
            }
            if (home) {
                if (m.getTarget() != null) {
                    home = false;
                    return;
                }
                if (m.home.distSqr(m.blockPosition()) > 4) {
                    if (m.getNavigation().isDone() || now % 40 == 0) {
                        m.getNavigation().moveTo(m.home.getX() + 0.5, m.home.getY(), m.home.getZ() + 0.5, m.walkModifier());
                    }
                    if (now - m.lastSignal > 1200) {
                        m.home = m.blockPosition(); // no way back: its recess is here now
                    }
                    return;
                }
                m.getNavigation().stop();
                m.setState(4, true);
                LegionBrain.trace("golem back to sleep");
                home = false;
                return;
            }
            if (needsBreach()) {
                startBreach(level, now);
            }
        }

        /**
         * The roar (lava_golem.rugissement, 2.6 s): at 0.95 s the ground shakes for those within 20 blocks, dust falls from
         * the vault, and it roars fire from its head until 1.9 s (burns what stands before it).
         */
        private void roar(ServerLevel level, long now) {
            float time = (now - roarAt) / 20.0F;
            if (now - roarAt == 19) {
                m.playKind("wake");
                level.playSound(null, m.getX(), m.getY(), m.getZ(), net.minecraft.sounds.SoundEvents.RAVAGER_ROAR, net.minecraft.sounds.SoundSource.HOSTILE, 3.0F, 0.5F);
                level.playSound(null, m.getX(), m.getY(), m.getZ(), net.minecraft.sounds.SoundEvents.BLAZE_SHOOT, net.minecraft.sounds.SoundSource.HOSTILE, 2.0F, 0.5F);
                dev.behemothmoon.network.BMNetwork.shake(level, m.position(), 20.0, 3.5F, 40);
                // dust and grit from the vault, rock dust from the floor
                for (int i = 0; i < 24; i++) {
                    double x = m.getX() + (m.getRandom().nextDouble() - 0.5) * 14, z = m.getZ() + (m.getRandom().nextDouble() - 0.5) * 14;
                    BlockPos c = BlockPos.containing(x, m.getY() + 2, z);
                    for (int k = 0; k < 10; k++, c = c.above()) {
                        BlockState above = level.getBlockState(c.above());
                        if (!above.isAir()) {
                            level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.FALLING_DUST, above), x, c.getY() + 0.9, z, 3, 0.4, 0.0, 0.4, 0.0);
                            break;
                        }
                    }
                }
                BlockState under = level.getBlockState(m.blockPosition().below());
                if (!under.isAir()) {
                    level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, under), m.getX(), m.getY() + 0.2, m.getZ(), 60, 3.0, 0.2, 3.0, 0.15);
                }
            }
            if (time >= 0.95F && time <= 1.9F) {
                float[] local = m.species().fxAt("lava_golem.rugissement@T", time);
                Vec3 mouth;
                Vec3 dir;
                if (local != null) {
                    Vec3[] w = m.fxWorld(local, m.getYRot());
                    mouth = w[0];
                    dir = w[1];
                } else {
                    mouth = m.position().add(LegionBrain.forward(m.getYRot()).scale(1.0)).add(0, 2.0, 0);
                    dir = LegionBrain.forward(m.getYRot());
                }
                dir = new Vec3(dir.x, Math.max(dir.y, 0.05), dir.z).normalize();
                for (int q = 0; q < 5; q++) {
                    double sp = 0.6 + m.getRandom().nextDouble() * 0.3;
                    Vec3 v = dir.scale(sp).add((m.getRandom().nextDouble() - 0.5) * 0.18, (m.getRandom().nextDouble() - 0.5) * 0.18, (m.getRandom().nextDouble() - 0.5) * 0.18);
                    level.sendParticles(dev.behemothmoon.registry.ModParticles.FLAMME_DRAKE.get(), mouth.x, mouth.y, mouth.z, 0, v.x, v.y, v.z, 1.0);
                }
                level.sendParticles(dev.behemothmoon.registry.ModParticles.BRAISE.get(), mouth.x, mouth.y, mouth.z, 3, 0.3, 0.3, 0.3, 0.25);
                if (now % 5 == 0) {
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(mouth, mouth.add(dir.scale(7.0))).inflate(1.5), e -> e != m && LegionBrain.foe(m, e))) {
                        Vec3 rel = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(mouth);
                        double along = rel.dot(dir);
                        if (along > 0 && along < 7.5 && rel.subtract(dir.scale(along)).length() < 1.0 + along * 0.25) {
                            LegionBrain.hurt(m, e, LegionBrain.attack(m) * 0.3F, 0.0);
                            e.setSecondsOnFire(4);
                        }
                    }
                }
            }
            if (time >= m.species().duration("lava_golem.rugissement")) {
                roarAt = -1;
            }
        }

        /** Its prey within 20 blocks and no way to it but through the rock. */
        private boolean needsBreach() {
            LivingEntity t = m.getTarget();
            long now = m.level().getGameTime();
            if (t == null || m.busy() || m.distanceTo(t) > 20.0F || m.distanceTo(t) < 3.0F) {
                return false;
            }
            nextBreachCheck = now + 15;
            var path = m.getNavigation().createPath(t, 1);
            if (path != null && path.canReach()) {
                return false;
            }
            breach.clear();
            breach.addAll(wall(t));
            return !breach.isEmpty() && net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(m.level(), m);
        }

        /** The blocks in front of it toward its prey that close the way for its body (3 wide, 3 high). */
        private List<BlockPos> wall(LivingEntity t) {
            List<BlockPos> out = new ArrayList<>();
            Vec3 dir = t.position().subtract(m.position()).multiply(1, 0, 1).normalize();
            Vec3 side = new Vec3(-dir.z, 0, dir.x);
            int dy0 = t.getY() > m.getY() + 1.5 ? 1 : t.getY() < m.getY() - 1.5 ? -1 : 0;
            // v2.26.0 - the first wall ahead within its reach, not only the blocks touching its front (a gap of a block
            // or two between it and the wall kept it standing there)
            for (double ahead = m.getBbWidth() * 0.5 + 0.4; ahead <= m.getBbWidth() * 0.5 + 2.45 && out.isEmpty(); ahead += 0.5) {
                wallAt(out, m.position().add(dir.scale(ahead)), side, dy0);
            }
            return out;
        }

        private void wallAt(List<BlockPos> out, Vec3 front, Vec3 side, int dy0) {
            for (int s = -1; s <= 1; s++) {
                for (int y = 0; y < 3; y++) {
                    BlockPos q = BlockPos.containing(front.add(side.scale(s)).add(0, y + dy0, 0));
                    BlockState st = m.level().getBlockState(q);
                    float hard = st.getDestroySpeed(m.level(), q);
                    if (!st.isAir() && hard >= 0.0F && hard < 30.0F && st.getFluidState().isEmpty() && !st.getCollisionShape(m.level(), q).isEmpty()) {
                        out.add(q);
                    }
                }
            }
        }

        private void startBreach(ServerLevel level, long now) {
            LivingEntity t = m.getTarget();
            breachStart = now;
            m.drillUntil = now + 100;
            m.getNavigation().stop();
            m.perform(0, t != null ? m.yawTo(t.position()) : m.getYRot(), "lava_golem.breach");
            m.playKind("breach");
        }

        private void tickBreach(ServerLevel level, long now) {
            long k = now - breachStart;
            if ((k == 19 || k == 42) && net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(level, m)) {
                LivingEntity t = m.getTarget();
                List<BlockPos> now2 = t != null ? wall(t) : breach;
                int n = 0;
                // v2.27.0 (Alexandre: it breaks blocks faster) - the whole wall at each blow (ticks 19 and 42 of "breach"),
                // the next layer behind it at the second
                for (BlockPos q : now2) {
                    if (level.destroyBlock(q, true, m)) {
                        n++;
                    }
                }
                if (n > 0) {
                    Vec3 p = m.position().add(LegionBrain.forward(m.getYRot()).scale(1.6)).add(0, 1.2, 0);
                    level.sendParticles(ParticleTypes.LAVA, p.x, p.y, p.z, 6, 0.6, 0.6, 0.6, 0.1);
                }
            }
            if (k > m.species().duration("lava_golem.breach") * 20.0F || k > 50 && m.getTarget() != null && wall(m.getTarget()).isEmpty()) {
                if (k <= m.species().duration("lava_golem.breach") * 20.0F) {
                    m.stopActions();
                }
                breachStart = -1;
                breach.clear();
            }
        }
    }

    // ------------------------------------------------------------------ Gecko des lianes and its tail

    static final class GeckoGoal extends Goal {
        private final BehemoonCreature m;
        private long next;

        GeckoGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        private LivingEntity threat() {
            LivingEntity best = null;
            double bd = 36.0;
            for (LivingEntity e : m.level().getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(8), e -> e != m && e.isAlive())) {
                boolean bad = e instanceof Player p ? !p.isSpectator() && !p.isCreative() && !p.isShiftKeyDown() : is(e, "tarantule_des_failles");
                double d = e.distanceToSqr(m);
                double r = e instanceof Player ? 25.0 : 64.0;
                if (bad && d < Math.min(bd, r)) {
                    bd = d;
                    best = e;
                }
            }
            return best;
        }

        @Override
        public boolean canUse() {
            long now = m.level().getGameTime();
            if ((m.state() & 1) != 0 && now - m.tailAt > 2400) {
                // the tail has grown back (120 s): the defence is ready again
                m.setState(1, false);
                m.tailAt = -1;
                if (!m.busy()) {
                    m.perform(0, m.getYRot(), "gecko.repousse");
                }
            }
            if (m.onClimbable() && !m.onGround()) {
                m.motion = "gecko.paroi";
            } else if ("gecko.paroi".equals(m.motion)) {
                m.motion = null;
            }
            if (now < next || Math.floorMod(now - m.getId(), 5L) >= 2) {
                return false;
            }
            return threat() != null || now - m.lastAlarm < 40;
        }

        @Override
        public void start() {
            long now = m.level().getGameTime();
            LivingEntity t = threat();
            Vec3 from = t != null ? t.position() : m.threat != null ? m.threat : m.position();
            Vec3 away = m.position().subtract(from).multiply(1, 0, 1);
            away = away.lengthSqr() < 1.0E-4 ? LegionBrain.forward(m.getYRot()) : away.normalize();
            m.fleeing = true;
            // a vine within its jump (2.25 blocks), the way away: it springs to it
            BlockPos vine = vine(away);
            if (vine != null && !m.busy()) {
                Vec3 to = Vec3.atCenterOf(vine).subtract(m.position());
                m.perform(0, m.yawTo(Vec3.atCenterOf(vine)), "gecko.bond", "gecko.prise");
                m.setDeltaMovement(to.x * 0.28, 0.42 + Math.max(0.0, to.y) * 0.12, to.z * 0.28);
                m.playKind("step");
            } else {
                Vec3 p = m.position().add(away.scale(7.0));
                m.getNavigation().moveTo(p.x, p.y, p.z, m.runModifier());
            }
            next = now + 30;
        }

        @Override
        public boolean canContinueToUse() {
            return !m.getNavigation().isDone() && m.level().getGameTime() < next + 40;
        }

        @Override
        public void stop() {
            m.fleeing = false;
        }

        private BlockPos vine(Vec3 away) {
            var liane = dev.behemothmoon.registry.ScarletFarm.LIANE.get();
            BlockPos best = null;
            double bd = 99;
            for (BlockPos q : BlockPos.betweenClosed(m.blockPosition().offset(-2, -1, -2), m.blockPosition().offset(2, 2, 2))) {
                if (m.level().getBlockState(q).is(liane)) {
                    Vec3 rel = Vec3.atCenterOf(q).subtract(m.position());
                    double d = rel.length();
                    if (d > 0.8 && d <= 2.25 && rel.multiply(1, 0, 1).normalize().dot(away) > 0.2 && d < bd) {
                        bd = d;
                        best = q.immutable();
                    }
                }
            }
            return best;
        }
    }

    /** The dropped tail: it wriggles about 2 s (45 ticks) and is gone. */
    static final class DecoyGoal extends Goal {
        private final BehemoonCreature m;

        DecoyGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (m.tickCount > 45) {
                m.discard();
            }
            return false;
        }
    }

    // ------------------------------------------------------------------ Roussette des fumerolles

    /** Roosts taken (ceiling blocks), one bat each. */
    static final Set<Long> ROOSTS = new HashSet<>();

    static final class RoostGoal extends Goal {
        private final BehemoonCreature m;
        private BlockPos roost;
        private int mode; // 0 hanging, 1 waking, 2 flying, 3 landing
        private long modeAt;
        private long flyUntil;
        private Vec3 way;
        private boolean gripping;

        RoostGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return true;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private BehemoonCreature leader() {
            var tag = m.getPersistentData();
            if (!tag.hasUUID("Colony") || tag.getUUID("Colony").equals(m.getUUID())) {
                return null;
            }
            var e = ((ServerLevel) m.level()).getEntity(tag.getUUID("Colony"));
            return e instanceof BehemoonCreature b && b.isAlive() && b.distanceToSqr(m) < 48 * 48 ? b : null;
        }

        /** A free vault within 8 blocks: a solid block with 2 blocks of air under it. */
        private BlockPos findRoost() {
            // the vault right above first (where it was born or where it flies under)
            for (int dy = 0; dy < 3; dy++) {
                BlockPos q = BlockPos.containing(m.getX(), m.getY() + 0.5 + dy, m.getZ());
                BlockState st = m.level().getBlockState(q);
                if (!st.isAir()) {
                    if (st.isFaceSturdy(m.level(), q, Direction.DOWN) && !ROOSTS.contains(q.asLong())) {
                        return q.immutable();
                    }
                    break;
                }
            }
            for (int i = 0; i < 40; i++) {
                BlockPos home = m.home != null && m.home.distSqr(m.blockPosition()) < 48 * 48 && i < 25 ? m.home.below(4) : m.blockPosition();
                BlockPos c = home.offset(m.getRandom().nextInt(17) - 8, 0, m.getRandom().nextInt(17) - 8);
                for (int dy = 0; dy < 10; dy++) {
                    BlockPos q = c.above(dy);
                    if (!m.level().isLoaded(q)) {
                        break;
                    }
                    BlockState st = m.level().getBlockState(q);
                    if (!st.isAir()) {
                        if (st.isFaceSturdy(m.level(), q, Direction.DOWN) && m.level().getBlockState(q.below()).isAir() && m.level().getBlockState(q.below(2)).isAir()
                                && !m.level().canSeeSky(q.below()) && !ROOSTS.contains(q.asLong())) {
                            return q.immutable();
                        }
                        break;
                    }
                }
            }
            return null;
        }

        private void hang() {
            m.setNoGravity(true);
            m.setAirborne(false);
            m.flying = false;
            m.setDeltaMovement(Vec3.ZERO);
            m.setPos(roost.getX() + 0.5, roost.getY() - 0.40, roost.getZ() + 0.5);
            if (m.home == null) {
                m.home = roost.immutable();
            }
        }

        @Override
        public void tick() {
            ServerLevel level = (ServerLevel) m.level();
            long now = level.getGameTime();
            switch (mode) {
                case 0 -> {
                    if (roost == null) {
                        roost = findRoost();
                        if (roost == null) {
                            mode = 2;
                            flyUntil = now + 200;
                            return;
                        }
                        ROOSTS.add(roost.asLong());
                    }
                    if (!m.level().getBlockState(roost).isFaceSturdy(level, roost, Direction.DOWN)) {
                        // its vault is gone: it flies again
                        ROOSTS.remove(roost.asLong());
                        roost = null;
                        takeOff(now);
                        return;
                    }
                    hang();
                    BehemoonCreature lead = leader();
                    boolean colonyFlew = lead != null && lead.lastAlarm > now - 40;
                    Player p = near(m, 6.0, false);
                    if (p == null) {
                        p = near(m, 2.5, true);
                    }
                    if (p != null || now - m.lastAlarm < 20 || colonyFlew) {
                        m.lastAlarm = now;
                        m.threat = p != null ? p.position() : m.threat;
                        m.perform(0, m.getYRot(), "roussette.eveil", "roussette.envol");
                        // v2.26.0 - the whole colony goes up with it (sheet: they leave together)
                        var tag = m.getPersistentData();
                        java.util.UUID colony = tag.hasUUID("Colony") ? tag.getUUID("Colony") : m.getUUID();
                        for (BehemoonCreature o : level.getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(16.0), o -> o != m
                                && o.baseSpecies().behavior.has("roost") && colony.equals(o.getPersistentData().hasUUID("Colony") ? o.getPersistentData().getUUID("Colony") : o.getUUID()))) {
                            if (o.lastAlarm < now - 40) {
                                o.lastAlarm = now - 1 - m.getRandom().nextInt(6);
                            }
                        }
                        LegionBrain.trace("roussette wakes: player " + (p != null) + ", alarm " + (now - m.lastAlarm < 20) + ", colony " + colonyFlew);
                        mode = 1;
                        modeAt = now;
                        m.playKind("cry");
                    }
                }
                case 1 -> {
                    // it lets go at tick 3 of "envol", after the eye opening
                    hang();
                    float wake = m.species().duration("roussette.eveil");
                    if (now - modeAt >= (long) (wake * 20.0F) + 3) {
                        ROOSTS.remove(roost.asLong());
                        roost = null;
                        takeOff(now);
                    }
                }
                case 2 -> fly(level, now);
                case 3 -> land(level, now);
                default -> {
                }
            }
        }

        private void takeOff(long now) {
            m.setNoGravity(true);
            m.setAirborne(true);
            m.flying = true;
            mode = 2;
            modeAt = now;
            flyUntil = now + 240 + m.getRandom().nextInt(300);
            way = null;
        }

        private void fly(ServerLevel level, long now) {
            BehemoonCreature lead = leader();
            Vec3 to;
            if (lead != null && lead.flying) {
                // the followers keep a gap aside and below, a little behind (sheet)
                int slot = Math.floorMod(m.getUUID().hashCode(), 5);
                Vec3 back = LegionBrain.forward(lead.getYRot()).scale(-1.4 - slot * 0.4);
                Vec3 side = LegionBrain.forward(lead.getYRot() + 90.0F).scale(slot % 2 == 0 ? 1.3 : -1.3);
                to = lead.position().add(back).add(side).add(0, -0.4 * (slot % 3), 0);
            } else {
                if (way == null || way.distanceToSqr(m.position()) < 2.0 || now % 80 == 0) {
                    way = air(level);
                }
                to = way != null ? way : m.position().add(0, 0.5, 0);
            }
            Player p = near(m, 4.0, true);
            if (p != null) {
                to = m.position().add(m.position().subtract(p.position()).normalize().scale(4.0));
                if (!m.busy()) {
                    m.perform(0, m.getYRot(), "roussette.fuite");
                }
            }
            m.steer(to, 8.0, 14.0F);
            m.motion = m.getDeltaMovement().y < -0.05 && m.getRandom().nextInt(4) == 0 ? "roussette.plane" : "roussette.vol";
            if (now % 24 == 0) {
                m.playKind("wings");
            }
            if (now > flyUntil && (lead == null || !lead.flying || lead.distanceToSqr(m) < 100)) {
                roost = findRoost();
                if (roost != null) {
                    ROOSTS.add(roost.asLong());
                    mode = 3;
                    modeAt = now;
                }
            }
        }

        private void land(ServerLevel level, long now) {
            Vec3 at = new Vec3(roost.getX() + 0.5, roost.getY() - 0.45, roost.getZ() + 0.5);
            double d = at.distanceTo(m.position());
            if (!level.getBlockState(roost).isFaceSturdy(level, roost, Direction.DOWN) || now - modeAt > 300) {
                ROOSTS.remove(roost.asLong());
                roost = null;
                takeOff(now);
                return;
            }
            if (d > 0.7) {
                m.steer(at, d > 3 ? 7.0 : 3.0, 18.0F);
                m.motion = "roussette.vol";
                return;
            }
            if (!gripping) {
                // brakes under the vault, turns its feet up and grips (ticks 13-15 of "prise"), folds its wings
                gripping = true;
                m.motion = null;
                m.perform(0, m.getYRot(), "roussette.approche", "roussette.prise", "roussette.repli");
                m.playKind("grip");
            }
            hang();
            if (!m.busy()) {
                gripping = false;
                mode = 0;
                LegionBrain.trace("roussette hangs again at " + roost.toShortString());
            }
        }

        /** A point of open cave air within 14 blocks, rather up (the warm currents rise). */
        private Vec3 air(ServerLevel level) {
            for (int i = 0; i < 16; i++) {
                // v2.26.0 - the colony flies about its vault, it does not drift away for good
                BlockPos c = m.home != null && m.home.distSqr(m.blockPosition()) < 48 * 48 ? m.home.below(3) : m.blockPosition();
                BlockPos q = c.offset(m.getRandom().nextInt(29) - 14, m.getRandom().nextInt(9) - 3, m.getRandom().nextInt(29) - 14);
                if (level.isLoaded(q) && level.getBlockState(q).isAir() && level.getBlockState(q.above()).isAir() && level.getBlockState(q.below()).isAir()
                        && LegionBrain.clear(level, m.position(), Vec3.atCenterOf(q), m)) {
                    return Vec3.atCenterOf(q);
                }
            }
            return null;
        }

        @Override
        public void stop() {
            if (roost != null) {
                ROOSTS.remove(roost.asLong());
            }
        }
    }

    // ------------------------------------------------------------------ Charognard ecarlate

    static final class ScavengerGoal extends Goal {
        private final BehemoonCreature m;
        private int mode; // 0 on the ground, 1 circling, 2 landing, 3 feeding
        private Vec3 centre;
        private long[] carcass;
        private double angle;
        private long modeAt;
        private long next;
        private int pecks;

        ScavengerGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return true;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private void air(boolean on) {
            m.setAirborne(on);
            m.flying = on;
            m.setNoGravity(on);
        }

        @Override
        public void tick() {
            ServerLevel level = (ServerLevel) m.level();
            long now = level.getGameTime();
            if (m.home == null) {
                m.home = m.blockPosition();
            }
            if (!started) {
                // v2.27.0 - come in the sky over a place of death: it circles over it straight away
                started = true;
                int g = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, m.getBlockX(), m.getBlockZ());
                if (mode == 0 && m.getY() - g > 6) {
                    long[] dead = carcass(level, now);
                    circle(level, now, dead != null ? Vec3.atCenterOf(BlockPos.of(dead[0])).add(0, 14, 0) : m.position(), dead);
                    return;
                }
            }
            switch (mode) {
                case 0 -> {
                    air(false);
                    Player p = near(m, 6.0, false);
                    if (p != null || now - m.lastAlarm < 20) {
                        circle(level, now, Vec3.atCenterOf(m.home).add(0, 18, 0), null);
                        return;
                    }
                    if (now >= next) {
                        next = now + 100 + m.getRandom().nextInt(200);
                        long[] dead = carcass(level, now);
                        net.minecraft.world.entity.item.ItemEntity item = dead == null ? ScavengerHoard.spot(m, 32) : null;
                        if (item != null) {
                            goFor(level, now, item);
                        } else if (dead != null) {
                            circle(level, now, Vec3.atCenterOf(BlockPos.of(dead[0])).add(0, 14, 0), dead);
                        } else {
                            Vec3 over = interest(level);
                            if (over != null || m.getRandom().nextInt(3) == 0) {
                                circle(level, now, over != null ? over.add(0, 16, 0) : Vec3.atCenterOf(m.home).add(0, 20, 0), null);
                            } else if (!m.busy() && m.getRandom().nextBoolean()) {
                                m.perform(0, m.getYRot(), "charognard.picore");
                            }
                        }
                    }
                }
                case 1 -> {
                    angle += 0.045;
                    double r = 10.0;
                    Vec3 to = centre.add(Math.cos(angle) * r, Math.sin(angle * 0.5) * 1.5, Math.sin(angle) * r);
                    m.steer(to, 9.0, 8.0F);
                    m.motion = (now / 60) % 3 == 0 ? "charognard.battement" : "charognard.plane";
                    if (now % 30 == 0 && "charognard.battement".equals(m.motion)) {
                        m.playKind("wings");
                    }
                    long circling = now - modeAt;
                    if (carcass == null && loot == null && now % 40 == 0) {
                        net.minecraft.world.entity.item.ItemEntity item = ScavengerHoard.spot(m, 40);
                        if (item != null) {
                            goFor(level, now, item);
                            return;
                        }
                    }
                    if (carcass != null && circling > 400) {
                        mode = 2;
                        modeAt = now;
                    } else if (carcass == null && circling > 600) {
                        // follows the patrol or the hunter if it is still there, else comes down
                        Vec3 over = interest(level);
                        if (over != null && circling < 2400) {
                            centre = over.add(0, 16, 0);
                        } else {
                            BlockPos g = ground(level, BlockPos.containing(centre.x, centre.y, centre.z));
                            if (g != null) {
                                carcass = null;
                                landAt = Vec3.atBottomCenterOf(g);
                                mode = 2;
                                modeAt = now;
                            }
                        }
                    }
                }
                case 2 -> {
                    if (loot != null) {
                        if (loot.isRemoved()) {
                            loot = null;
                            mode = 1;
                            return;
                        }
                        landAt = loot.position();
                    }
                    Vec3 at = carcass != null ? Vec3.atBottomCenterOf(ground2(level, BlockPos.of(carcass[0]))) : landAt;
                    if (at == null) {
                        mode = 1;
                        return;
                    }
                    double d = at.distanceTo(m.position());
                    m.steer(at.add(0, 0.2, 0), d > 6 ? 8.0 : 3.0, 12.0F);
                    m.motion = "charognard.plane";
                    if (d < 1.4 || now - modeAt > 400) {
                        air(false);
                        m.motion = null;
                        m.perform(0, m.getYRot(), "charognard.atterrissage");
                        mode = 3;
                        modeAt = now;
                        pecks = 0;
                    }
                }
                case 3 -> {
                    Player p = near(m, 6.0, false);
                    if (p != null || now - m.lastAlarm < 20) {
                        m.lastAlarm = now;
                        m.perform(0, m.getYRot(), "charognard.decollage");
                        circle(level, now, m.position().add(0, 18, 0), null);
                        return;
                    }
                    if (!m.busy() && loot != null) {
                        if (loot.isRemoved() || loot.distanceToSqr(m) > 6.25) {
                            loot = null;
                        } else {
                            float yaw = m.yawTo(loot.position());
                            m.setYRot(yaw);
                            m.yBodyRot = yaw;
                            m.perform(0, yaw, "charognard.picore");
                            m.playKind("peck");
                            if (++pecks >= 2) {
                                ScavengerHoard.take(m, loot);
                                loot = null;
                            }
                            return;
                        }
                    }
                    if (!m.busy()) {
                        if (carcass != null && pecks < (carcass[2] == 1 ? 4 : 2)) {
                            float yaw = m.yawTo(Vec3.atBottomCenterOf(BlockPos.of(carcass[0])));
                            m.setYRot(yaw);
                            m.yBodyRot = yaw;
                            m.perform(0, yaw, "charognard.picore");
                            m.playKind("peck");
                            pecks++;
                            if (pecks == 2 && carcass[2] == 0) {
                                // the bones stay after its visit (sheet)
                                carcass[2] = 1;
                                ItemEntity bones = new ItemEntity(level, m.getX(), m.getY() + 0.2, m.getZ(), new ItemStack(Items.BONE, 1 + m.getRandom().nextInt(2)));
                                bones.getPersistentData().putBoolean(ScavengerHoard.LEFT, true); // its own leftovers: not picked up again
                                level.addFreshEntity(bones);
                            }
                        } else if (now - modeAt > 300 + m.getRandom().nextInt(300)) {
                            m.perform(0, m.getYRot(), "charognard.decollage");
                            carcass = null;
                            circle(level, now, Vec3.atCenterOf(m.home).add(0, 16, 0), null);
                        } else {
                            mode = 0;
                            next = now + 200;
                        }
                    }
                }
                default -> {
                }
            }
        }

        private Vec3 landAt;
        /** v2.32.0 - an item on the ground it goes to peck and take (Alexandre: "qu'ils picorent les items aussi"). */
        private net.minecraft.world.entity.item.ItemEntity loot;

        private void goFor(ServerLevel level, long now, net.minecraft.world.entity.item.ItemEntity item) {
            circle(level, now, item.position().add(0, 12, 0), null);
            loot = item;
            landAt = item.position();
            mode = 2;
            modeAt = now;
            pecks = 0;
        }

        private void circle(ServerLevel level, long now, Vec3 over, long[] dead) {
            air(true);
            centre = over;
            carcass = dead;
            mode = 1;
            modeAt = now;
            angle = Math.atan2(m.getZ() - over.z, m.getX() - over.x);
        }

        private boolean started;

        /**
         * A recent death within 48 blocks no one has visited (2 minutes); else (v2.27.0) remains on the ground by its
         * place (a skeleton, a carcass, bones within 24 blocks of it): its feeding ground, which it comes back to.
         */
        private long[] carcass(ServerLevel level, long now) {
            synchronized (DEATHS) {
                for (long[] d : DEATHS) {
                    if (d[2] == 0 && now - d[1] < 2400 && BlockPos.of(d[0]).distSqr(m.blockPosition()) < 48 * 48) {
                        return d;
                    }
                }
            }
            java.util.List<BlockPos> bodies = dev.behemothmoon.world.ScarletLife.remains(level, m.home, 24, 1);
            if (!bodies.isEmpty()) {
                BlockPos b = bodies.get(m.getRandom().nextInt(Math.min(3, bodies.size())));
                return new long[]{b.asLong(), now, 1};
            }
            return null;
        }

        /** A patrol of the Legion or a great hunter within 48 blocks: they follow it from afar. */
        private Vec3 interest(ServerLevel level) {
            for (BehemoonCreature c : level.getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(48),
                    c -> c.getPersistentData().getBoolean("LegionPatrol") || c.baseSpecies().id.equals("fauchecendre") || c.baseSpecies().id.equals("tusker"))) {
                return c.position();
            }
            return null;
        }

        private BlockPos ground(ServerLevel level, BlockPos at) {
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
            BlockPos q = new BlockPos(at.getX(), y, at.getZ());
            return LegionBrain.dry(level, q) ? q : null;
        }

        private BlockPos ground2(ServerLevel level, BlockPos dead) {
            BlockPos g = ground(level, dead.offset(1, 0, 1));
            return g != null ? g : dead;
        }

        @Override
        public void stop() {
            air(false);
        }
    }

    // ------------------------------------------------------------------ Detritivore volcanique

    static boolean organic(ItemStack s) {
        return s.isEdible() || s.is(Items.BONE) || s.is(Items.ROTTEN_FLESH) || s.is(Items.SPIDER_EYE) || s.is(Items.LEATHER) || s.is(Items.FEATHER);
    }

    static final class DetritivoreGoal extends Goal {
        private final BehemoonCreature m;
        private ItemEntity food;
        private long next;
        private long quiet;
        private int eaten;

        DetritivoreGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean buried() {
            return (m.state() & 2) != 0;
        }

        @Override
        public boolean canUse() {
            long now = m.level().getGameTime();
            if (buried()) {
                return true;
            }
            if (danger(5.0) && m.onGround()) {
                return true;
            }
            if (now < next || m.busy()) {
                return false;
            }
            next = now + 40;
            for (ItemEntity e : m.level().getEntitiesOfClass(ItemEntity.class, m.getBoundingBox().inflate(8), e -> organic(e.getItem()))) {
                food = e;
                return true;
            }
            return false;
        }

        private boolean danger(double r) {
            return near(m, r, false) != null || m.level().getGameTime() - m.lastAlarm < 20;
        }

        @Override
        public boolean canContinueToUse() {
            return buried() || food != null && food.isAlive();
        }

        @Override
        public void start() {
            if (!buried() && danger(5.0)) {
                // into the ash: only its eyes show (sheet)
                food = null;
                m.getNavigation().stop();
                m.perform(0, m.getYRot(), "detritivore.enfouissement");
                m.setState(2, true);
                quiet = 0;
                ServerLevel level = (ServerLevel) m.level();
                BlockState under = level.getBlockState(m.blockPosition().below());
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), m.getX(), m.getY() + 0.1, m.getZ(), 20, 0.3, 0.05, 0.3, 0.05);
                m.playKind("dig");
            }
        }

        @Override
        public void tick() {
            ServerLevel level = (ServerLevel) m.level();
            if (buried()) {
                m.getNavigation().stop();
                if (!m.busy()) {
                    m.motion = "detritivore.surveillance";
                }
                quiet = danger(8.0) ? 0 : quiet + 1;
                if (quiet > 100) {
                    m.motion = null;
                    m.setState(2, false);
                    m.perform(0, m.getYRot(), "detritivore.emergence");
                    m.playKind("dig");
                }
                return;
            }
            if (danger(5.0) && m.onGround() && !m.busy()) {
                // v2.26.0 - a player comes while it digs through remains: into the ash at once
                start();
                return;
            }
            if (food == null || !food.isAlive()) {
                return;
            }
            if (m.distanceTo(food) > 1.3) {
                if (m.getNavigation().isDone()) {
                    m.getNavigation().moveTo(food, m.walkModifier());
                }
                return;
            }
            if (!m.busy()) {
                // it digs through the remains: one goes; every third, the ground keeps the rest (bone meal)
                m.perform(0, m.yawTo(food.position()), "detritivore.fouille");
                ItemStack s = food.getItem();
                s.shrink(1);
                if (s.isEmpty()) {
                    food.discard();
                } else {
                    food.setItem(s);
                }
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(m.blockPosition().below())), m.getX(), m.getY() + 0.1, m.getZ(), 8, 0.3, 0.05, 0.3, 0.05);
                if (++eaten % 3 == 0) {
                    level.addFreshEntity(new ItemEntity(level, m.getX(), m.getY() + 0.2, m.getZ(), new ItemStack(Items.BONE_MEAL)));
                }
                food = null;
            }
        }

        @Override
        public void stop() {
            if (!buried()) {
                m.motion = null;
            }
        }
    }

    // ------------------------------------------------------------------ Prionosuchus des greves

    static final class ShoreGoal extends Goal {
        private final BehemoonCreature m;
        private int mode; // 0 basking, 1 to the water, 2 in the water, 3 back to the shore
        private long until;
        private long shoreAt;
        private Vec3 to;

        ShoreGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return m.getTarget() == null && Math.floorMod(m.level().getGameTime() - m.getId(), 10L) < 2;
        }

        @Override
        public boolean canContinueToUse() {
            return m.getTarget() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ServerLevel level = (ServerLevel) m.level();
            long now = level.getGameTime();
            boolean wet = m.isInWater();
            Player p = near(m, 7.0, false);
            switch (mode) {
                case 0 -> {
                    if (wet) {
                        mode = 2;
                        until = now + 400 + m.getRandom().nextInt(800);
                        return;
                    }
                    if (p != null || now - m.lastAlarm < 40) {
                        to = water(level, p != null ? p.position() : m.position());
                        if (to != null) {
                            mode = 1;
                            m.fleeing = true;
                            m.getNavigation().moveTo(to.x, to.y, to.z, m.runModifier());
                        }
                        return;
                    }
                    // v2.27.0 (Alexandre: it never moved until struck) - its day on its own: it basks a while, shifts its
                    // place along the bank, goes for a swim and comes back (sheet: warms on a rock by a way into the water)
                    if (until == 0L) {
                        until = now + 300 + m.getRandom().nextInt(600);
                    }
                    if (now > until && !m.busy() && m.getNavigation().isDone()) {
                        until = now + 400 + m.getRandom().nextInt(800);
                        if (m.getRandom().nextInt(5) < 2) {
                            to = water(level, m.position());
                            if (to != null) {
                                mode = 1;
                                m.fleeing = false;
                                m.getNavigation().moveTo(to.x, to.y, to.z, m.walkModifier());
                            }
                        } else {
                            Vec3 bank = shore(level);
                            if (bank != null) {
                                m.getNavigation().moveTo(bank.x, bank.y, bank.z, m.walkModifier());
                            }
                        }
                    }
                }
                case 1 -> {
                    if (wet) {
                        m.fleeing = false;
                        mode = 2;
                        until = now + 400 + m.getRandom().nextInt(800);
                        Vec3 away = p != null ? m.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(8.0) : Vec3.ZERO;
                        Vec3 q = m.position().add(away);
                        m.getNavigation().moveTo(q.x, q.y - 1, q.z, m.runModifier());
                    } else if (m.getNavigation().isDone()) {
                        mode = 0;
                    }
                }
                case 2 -> {
                    if (!wet && m.onGround()) {
                        mode = 0;
                        until = now + 400 + m.getRandom().nextInt(600);
                        return;
                    }
                    if (now <= until && m.getNavigation().isDone() && m.getRandom().nextInt(60) == 0) {
                        // it swims about (v2.27.0)
                        for (int i = 0; i < 8; i++) {
                            BlockPos q = m.blockPosition().offset(m.getRandom().nextInt(21) - 10, m.getRandom().nextInt(3) - 1, m.getRandom().nextInt(21) - 10);
                            if (level.getFluidState(q).is(net.minecraft.tags.FluidTags.WATER) && level.getFluidState(q.above()).is(net.minecraft.tags.FluidTags.WATER)) {
                                m.getNavigation().moveTo(q.getX() + 0.5, q.getY(), q.getZ() + 0.5, m.walkModifier() * 2.0);
                                break;
                            }
                        }
                    }
                    if (now > until && p == null) {
                        to = shore(level);
                        if (to != null) {
                            mode = 3;
                            shoreAt = now;
                            m.getNavigation().moveTo(to.x, to.y, to.z, m.walkModifier());
                        } else {
                            until = now + 400;
                        }
                    }
                }
                case 3 -> {
                    if (!wet && m.onGround()) {
                        // the front feet then the back ones on the bank (sheet)
                        m.perform(0, m.getYRot(), "prionosuchus.sortie_eau");
                        mode = 0;
                        until = now + 400 + m.getRandom().nextInt(600);
                    } else if (m.getNavigation().isDone() || now - shoreAt > 200) {
                        // v2.28.0 - no way up there in 10 s: it swims off and tries another bank later
                        m.getNavigation().stop();
                        mode = 2;
                        until = now + 300 + m.getRandom().nextInt(300);
                    }
                }
                default -> {
                }
            }
        }

        /** The nearest water within 12 blocks, rather away from the threat. */
        private Vec3 water(ServerLevel level, Vec3 from) {
            BlockPos best = null;
            double bd = Double.MAX_VALUE;
            for (BlockPos q : BlockPos.betweenClosed(m.blockPosition().offset(-12, -3, -12), m.blockPosition().offset(12, 2, 12))) {
                if (level.getFluidState(q).is(net.minecraft.tags.FluidTags.WATER) && level.getFluidState(q.below()).is(net.minecraft.tags.FluidTags.WATER)) {
                    double d = q.distSqr(m.blockPosition()) - q.distSqr(BlockPos.containing(from)) * 0.3;
                    if (d < bd) {
                        bd = d;
                        best = q.immutable();
                    }
                }
            }
            return best == null ? null : Vec3.atCenterOf(best);
        }

        /** A dry bank by the water within 14 blocks. */
        private Vec3 shore(ServerLevel level) {
            for (int i = 0; i < 30; i++) {
                int x = m.getBlockX() + m.getRandom().nextInt(29) - 14, z = m.getBlockZ() + m.getRandom().nextInt(29) - 14;
                BlockPos q = new BlockPos(x, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                if (LegionBrain.dry(level, q) && Math.abs(q.getY() - m.getY()) < 5) {
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        // v2.28.0 - a low bank: the water's surface right at its foot (no wall to climb)
                        if (level.getFluidState(q.relative(d).below()).is(net.minecraft.tags.FluidTags.WATER)
                                && !level.getFluidState(q.relative(d)).is(net.minecraft.tags.FluidTags.WATER)) {
                            return Vec3.atBottomCenterOf(q);
                        }
                    }
                }
            }
            return null;
        }
    }
}
