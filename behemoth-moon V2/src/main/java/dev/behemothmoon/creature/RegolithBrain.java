package dev.behemothmoon.creature;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * v2.22.0 - lot 3: the behaviour of the Mers de Regolithe's creatures, from their sheets (Regolithe-1/2.zip,
 * Sautefaille and Picore-lune V02, Fendecume v01). The beasts that can fight have plenty of health and are aggressive
 * (Alexandre, 09/12: the hardest dimension, players come over-equipped):
 * <ul>
 * <li>Picore-lune: short flights from tree to tree (decollage, vol and its turns, freinage, atterrit-branche / -sol),
 * down to the ground to peck, back to a perch; the alarm sends it up into the trees.</li>
 * <li>Sautefaille: herd, flight from players and wild wolves, leaps (saut-faille then reception).</li>
 * <li>Loup des iles: a pack; growls at whoever comes close standing up, bites whoever insists or strikes (the whole
 * pack answers); hunts the Sautefaille and the Retourne-galet with a leap (bond).</li>
 * <li>Fendecume: guards its refuge (a rock pool), warns (avertissement, 22 ticks), then bites (tick 5, 1.15 blocks) or
 * sweeps with its tail (tick 11, 2.45 blocks); hunts the Retourne-galet within 4.8 blocks; goes back to its refuge.</li>
 * <li>Kraken: hunts a player in the water; saisie: the arm at 1.11 s grabs and holds, a blow from the held one frees him.</li>
 * <li>Meduse-lanterne: drifts; now and then rises under the surface and lets go a bubble (1.19 s) that gives air.</li>
 * <li>Voilier des brisants: near the reef by day; at dusk the sail rises to the surface (remontee, navigation) and the
 * ray reaches the shelter of an island until morning.</li>
 * <li>Fusant: schools (SchoolGoal), hunt at the surface, follow a Pelerin's wake for a while.</li>
 * <li>Pelerin du Croissant: cruise, remontee, veille-surface, souffle (the plume from its vent when out of the water),
 * sillage, plongeon; turns away from a boat (evitement).</li>
 * <li>Rosace des tombants: fixed to an underwater cliff; a diver close by makes it close (repli, fermee), it opens
 * again after a calm while (reouverture).</li>
 * </ul>
 */
public final class RegolithBrain {

    public static final Set<String> IDS = Set.of("picore_lune", "sautefaille_du_croissant", "loup_des_iles", "fendecume",
            "kraken_des_profondeurs", "meduse_lanterne", "voilier_des_brisants", "retourne_galet", "fusant_amethyste",
            "pelerin_du_croissant", "rosace_des_tombants");

    private RegolithBrain() {
    }

    static void install(BehemoonCreature m, GoalSelector goals, GoalSelector targets, String id) {
        switch (id) {
            case "picore_lune" -> goals.addGoal(1, new PerchFlightGoal(m));
            case "sautefaille_du_croissant" -> {
                goals.addGoal(2, new LoveGoal(m)); // v2.23.0: two fed adults come together
                goals.addGoal(3, new CreatureBrain.TemptGoal(m)); // v2.23.0: the Fourrage des iles
                goals.addGoal(4, new CreatureBrain.HerdGoal(m));
            }
            case "loup_des_iles" -> {
                goals.addGoal(0, new TamedWolfGoal(m)); // v2.23.0: the tamed one follows its master, sits
                goals.addGoal(1, new CreatureBrain.MeleeClipGoal(m));
                goals.addGoal(3, new WolfWarnGoal(m));
                goals.addGoal(4, new PackHuntGoal(m)); // v2.22.1: a real hunt, running, the pack together
                goals.addGoal(5, new CreatureBrain.HerdGoal(m));
                targets.addGoal(1, new HurtByTargetGoal(m) {
                    @Override
                    public boolean canUse() {
                        // its master's blow is not answered
                        return !(m.getLastHurtByMob() instanceof Player p && p.getUUID().equals(m.owner)) && super.canUse();
                    }
                });
            }
            case "fendecume" -> {
                goals.addGoal(1, new FendecumeGoal(m));
                targets.addGoal(1, new HurtByTargetGoal(m));
            }
            case "kraken_des_profondeurs" -> {
                goals.addGoal(1, new KrakenGoal(m));
                goals.addGoal(3, new KrakenFeedGoal(m));
                targets.addGoal(1, new HurtByTargetGoal(m));
                targets.addGoal(2, new NearestAttackableTargetGoal<>(m, Player.class, 10, false, false,
                        p -> p.isInWater() && p.distanceTo(m) < 24.0F));
            }
            case "meduse_lanterne" -> {
                goals.addGoal(2, new NightSwarmGoal(m)); // v2.24.0: the luminous night
                goals.addGoal(3, new JellyGoal(m));
            }
            case "voilier_des_brisants" -> {
                goals.addGoal(3, new VoilierGoal(m));
                // v2.22.1 (Alexandre: the sea must live) - by day it hunts the Fusants
                goals.addGoal(4, new SeaHuntGoal(m, java.util.Set.of("fusant_amethyste"), 16.0, 9.0, 1.6, 600, 1200));
            }
            case "fusant_amethyste" -> {
                goals.addGoal(3, new UnderSwarmGoal(m)); // v2.24.0: by night, under the glowing Meduses
                goals.addGoal(4, new WakeGoal(m));
            }
            case "pelerin_du_croissant" -> goals.addGoal(1, new PelerinGoal(m));
            case "rosace_des_tombants" -> goals.addGoal(1, new RosaceGoal(m));
            default -> {
            }
        }
    }

    /** Every server tick, for the Regolithe's creatures: the Kraken's hold, the Rosace's fixed heading. */
    static void tick(BehemoonCreature m) {
        String id = m.baseSpecies().id;
        if (id.equals("kraken_des_profondeurs")) {
            holdTick(m);
        } else if (id.equals("rosace_des_tombants")) {
            m.yBodyRot = m.getYRot();
            m.yHeadRot = m.getYRot();
        }
    }

    /** A blow: the pack answers, the held one is freed, the rosette closes. */
    static void onHurt(BehemoonCreature m, DamageSource source) {
        String id = m.baseSpecies().id;
        Entity attacker = source.getEntity();
        if (id.equals("loup_des_iles") && m.owner == null && attacker instanceof LivingEntity living && !(attacker instanceof Player p && (p.isCreative() || p.isSpectator()))) {
            for (BehemoonCreature mate : CreatureBrain.mates(m, 16.0)) {
                if (mate.getTarget() == null) {
                    mate.setTarget(living);
                }
            }
        }
        if (id.equals("kraken_des_profondeurs") && attacker != null && m.held != null && attacker.getUUID().equals(m.held)) {
            release(m);
        }
    }

    // ------------------------------------------------------------------ helpers

    static boolean water(Level l, BlockPos p) {
        return l.getFluidState(p).is(FluidTags.WATER);
    }

    /** The y of the water's top surface above this point (the top of the highest water block), or NaN out of water. */
    public static double surface(Level l, Vec3 at) {
        BlockPos p = BlockPos.containing(at);
        if (!water(l, p)) {
            return Double.NaN;
        }
        int k = 0;
        while (k < 64 && water(l, p.above())) {
            p = p.above();
            k++;
        }
        return p.getY() + 0.9;
    }

    /** Blocks of water under this point, down to the floor. */
    static int depthBelow(Level l, BlockPos p) {
        int d = 0;
        while (d < 40 && water(l, p.below(d + 1))) {
            d++;
        }
        return d;
    }

    static Player near(BehemoonCreature m, double r) {
        return CreatureBrain.player(m, r);
    }

    // ------------------------------------------------------------------ Sautefaille

    /**
     * v2.23.0 - two Sautefailles in love (Fourrage des iles) walk to each other and stay side by side; the young is born
     * by RegolithGoods.tickSautefaille after 3 s together (CI 2.23.0: moved only when nothing else drove them, the pair
     * never met).
     */
    static final class LoveGoal extends Goal {
        private final BehemoonCreature m;

        LoveGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private BehemoonCreature partner() {
            return m.partner != null && m.level() instanceof net.minecraft.server.level.ServerLevel l
                    && l.getEntity(m.partner) instanceof BehemoonCreature c && c.isAlive() ? c : null;
        }

        @Override
        public boolean canUse() {
            return !m.baby() && m.partner != null && m.level().getGameTime() <= m.loveUntil && !m.fleeing && m.getTarget() == null && partner() != null;
        }

        @Override
        public void start() {
            m.stopActions();
        }

        @Override
        public void stop() {
            m.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            BehemoonCreature o = partner();
            if (o == null) {
                return;
            }
            m.getLookControl().setLookAt(o, 30.0F, 30.0F);
            if (m.distanceTo(o) > 2.2F) {
                if (m.getNavigation().isDone() || m.level().getGameTime() % 10 == 0) {
                    m.getNavigation().moveTo(o, m.walkModifier());
                }
            } else {
                m.getNavigation().stop();
            }
        }
    }

    // ------------------------------------------------------------------ Picore-lune

    /** Tree to tree, down to peck, back up; the alarm (a player rushing, a blow) sends it to a perch away. */
    static final class PerchFlightGoal extends Goal {
        private final BehemoonCreature m;
        private int phase;
        private long phaseStart;
        private Vec3 to;
        private boolean toLeaves;
        private long next;
        private int ticks;
        private boolean alarmed;
        /** v2.23.0 - the Mangeoire or the ripe ear it flies to, and its pecks there. */
        private BlockPos food;
        private int pecks;
        private boolean pecked;

        PerchFlightGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private boolean onLeaves() {
            return CreatureBrain.leaves(m.level().getBlockState(m.blockPosition().below()))
                    || CreatureBrain.leaves(m.level().getBlockState(BlockPos.containing(m.getX(), m.getY() - 0.2, m.getZ())));
        }

        /** The top of a leaf block with room above it, 4 to r blocks away (away from a threat if there is one). */
        private Vec3 perch(int r, Vec3 away) {
            Level l = m.level();
            BlockPos at = m.blockPosition();
            for (int i = 0; i < 40; i++) {
                BlockPos c = at.offset(m.getRandom().nextInt(2 * r + 1) - r, m.getRandom().nextInt(13) - 6, m.getRandom().nextInt(2 * r + 1) - r);
                if (!l.isLoaded(c) || c.distSqr(at) < 16) {
                    continue;
                }
                for (int dy = 4; dy >= -4; dy--) {
                    BlockPos p = c.above(dy);
                    if (CreatureBrain.leaves(l.getBlockState(p)) && l.getBlockState(p.above()).isAir() && l.getBlockState(p.above(2)).isAir()) {
                        Vec3 v = Vec3.atBottomCenterOf(p.above());
                        if (away == null || v.distanceTo(away) > m.position().distanceTo(away) + 3.0) {
                            return v;
                        }
                    }
                }
            }
            return null;
        }

        /** A patch of open ground to peck at, 3 to 8 blocks away (not water, not leaves). */
        private Vec3 ground() {
            Level l = m.level();
            for (int i = 0; i < 20; i++) {
                double a = m.getRandom().nextDouble() * Math.PI * 2.0;
                double d = 3.0 + m.getRandom().nextDouble() * 5.0;
                double x = m.getX() + Math.cos(a) * d, z = m.getZ() + Math.sin(a) * d;
                BlockPos g = BlockPos.containing(x, l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z)), z);
                BlockState under = l.getBlockState(g.below());
                if (l.getFluidState(g.below()).isEmpty() && l.getFluidState(g).isEmpty() && !CreatureBrain.leaves(under) && under.isSolidRender(l, g.below())
                        && l.getBlockState(g).getCollisionShape(l, g).isEmpty()) {
                    return Vec3.atBottomCenterOf(g);
                }
            }
            return null;
        }

        @Override
        public boolean canUse() {
            if (m.isPassenger()) {
                return false;
            }
            long now = m.level().getGameTime();
            Player p = near(m, 8.0);
            // in the water it flies off to a perch at once (CI 2.22.0: some drowned by the shore)
            alarmed = m.isInWater() || now - m.lastAlarm < 40 || (p != null && !p.isShiftKeyDown() && (p.distanceTo(m) < 3.0F || p.isSprinting()));
            if (alarmed) {
                Vec3 threat = p != null ? p.position() : m.threat;
                to = perch(12, threat);
                toLeaves = true;
                food = null;
                return to != null;
            }
            if (!m.busy() && m.onGround() && m.level().getBlockState(m.blockPosition()).getBlock() instanceof dev.behemothmoon.farm.MangeoireBlock) {
                // v2.24.1 (CI: fed, they stayed on the Mangeoire and slid into its tray) - off the feeder once fed
                food = null;
                to = perch(12, null);
                if (to == null) {
                    to = ground();
                }
                toLeaves = to != null && CreatureBrain.leaves(m.level().getBlockState(BlockPos.containing(to).below()));
                return to != null;
            }
            if (m.busy() || now < next) {
                return false;
            }
            // most active at dawn and dusk; still at night
            boolean dusk = CreatureBrain.twilight(m.level());
            next = now + (dusk ? 160 : 360) + m.getRandom().nextInt(dusk ? 240 : 600);
            if (CreatureBrain.night(m.level()) && !dusk) {
                return false;
            }
            // v2.23.0: a filled Mangeoire within 8 blocks first, else a ripe ear of seigle
            food = dev.behemothmoon.farm.RegolithGoods.food(m);
            if (food != null) {
                boolean feeder = m.level().getBlockState(food).getBlock() instanceof dev.behemothmoon.farm.MangeoireBlock;
                rim = -1;
                if (feeder) {
                    // v2.24.1 (Alexandre: they piled up in the middle) - a free place on the tray's rim, its feet on the edge
                    rim = freeRim(food, now);
                    if (rim < 0) {
                        food = null;
                    }
                }
                if (food != null) {
                    to = feeder ? new Vec3(food.getX() + RIM[rim][0], food.getY() + 0.875, food.getZ() + RIM[rim][1]) : Vec3.atBottomCenterOf(food);
                    toLeaves = feeder;
                    next = now + 600 + m.getRandom().nextInt(600); // the next meal in 30 to 60 s
                    return true;
                }
            }
            if (onLeaves() && m.getRandom().nextInt(5) < 2) {
                to = ground();
                toLeaves = false;
            } else {
                to = perch(12, null);
                toLeaves = true;
            }
            return to != null;
        }

        @Override
        public void start() {
            phase = 0;
            ticks = 0;
            pecks = 0;
            pecked = false;
            phaseStart = m.level().getGameTime();
            m.stopActions();
            m.getNavigation().stop();
            if (alarmed) {
                m.play("alerte", false);
                phase = -1;
            } else {
                m.play("decollage", false);
            }
            m.faceYaw(m.yawTo(to), 180.0F);
        }

        @Override
        public boolean canContinueToUse() {
            if (phase >= 5) {
                return false;
            }
            if (phase == 4) {
                // at the food: a player rushing or a blow sends it off (the next canUse takes it to a perch away)
                Player p = near(m, 8.0);
                return m.isAlive() && m.level().getGameTime() - m.lastAlarm >= 40 && !m.isInWater()
                        && (p == null || p.isShiftKeyDown() || p.distanceTo(m) >= 3.0F && !p.isSprinting());
            }
            return phase < 4 && ticks < 240 && m.isAlive();
        }

        @Override
        public void stop() {
            m.setAirborne(false);
            m.motion = null;
            m.flying = false;
            releaseRim();
        }

        /** The 8 places on the Mangeoire's tray rim (the 4 edges' middles, the 4 corners), 1.6 px in from the edge. */
        static final double[][] RIM = {{0.5, 0.1}, {0.5, 0.9}, {0.1, 0.5}, {0.9, 0.5}, {0.15, 0.15}, {0.85, 0.15}, {0.15, 0.85}, {0.85, 0.85}};
        /** Feeder -> each rim place's holder (entity id) and until when. */
        private static final java.util.Map<Long, long[]> RIM_TAKEN = new java.util.HashMap<>();
        private int rim = -1;
        private long rimAt;

        private int freeRim(BlockPos feeder, long now) {
            long[] slots = RIM_TAKEN.computeIfAbsent(feeder.asLong(), k -> new long[16]);
            if (RIM_TAKEN.size() > 256) {
                RIM_TAKEN.keySet().removeIf(k -> k != feeder.asLong());
            }
            java.util.List<Integer> free = new java.util.ArrayList<>();
            for (int i = 0; i < RIM.length; i++) {
                Vec3 p = new Vec3(feeder.getX() + RIM[i][0], feeder.getY() + 0.875, feeder.getZ() + RIM[i][1]);
                boolean taken = slots[i * 2 + 1] > now && slots[i * 2] != m.getId();
                if (!taken && m.level().getEntitiesOfClass(BehemoonCreature.class, new net.minecraft.world.phys.AABB(p, p).inflate(0.3),
                        e -> e != m && e.baseSpecies().id.equals("picore_lune")).isEmpty()) {
                    free.add(i);
                }
            }
            if (free.isEmpty()) {
                return -1;
            }
            int i = free.get(m.getRandom().nextInt(free.size()));
            slots[i * 2] = m.getId();
            slots[i * 2 + 1] = now + 600;
            rimAt = feeder.asLong();
            return i;
        }

        private void releaseRim() {
            if (rim >= 0) {
                long[] slots = RIM_TAKEN.get(rimAt);
                if (slots != null && slots[rim * 2] == m.getId()) {
                    slots[rim * 2 + 1] = 0;
                }
            }
            rim = -1;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            long now = m.level().getGameTime();
            float t = (now - phaseStart) / 20.0F;
            CreatureSpecies s = m.species();
            if (rim >= 0 && (phase == 3 || phase == 4)) {
                // v2.24.1 (CI: one ended 0.2 block inside the tray) - its feet stay on its place on the rim while it pecks
                m.setPos(to.x, to.y, to.z);
                m.setDeltaMovement(Vec3.ZERO);
            }
            double dist = to.distanceTo(m.position());
            switch (phase) {
                case -1 -> {
                    if (t >= Math.min(0.4F, s.duration("alerte"))) {
                        phase = 0;
                        phaseStart = now;
                        m.play("decollage", false);
                    }
                }
                case 0 -> {
                    // depart-du-support at 0.44 of the take-off
                    if (t >= s.duration("decollage") * 0.44F) {
                        m.setAirborne(true);
                        m.flying = true;
                        m.steer(m.position().add(to.subtract(m.position()).multiply(1, 0, 1).normalize().scale(1.5)).add(0, 1.2, 0), 3.0, 20.0F);
                    }
                    if (t >= s.duration("decollage")) {
                        phase = 1;
                        phaseStart = now;
                    }
                }
                case 1 -> {
                    double h = new Vec3(to.x - m.getX(), 0, to.z - m.getZ()).length();
                    Vec3 aim = to.add(0.0, Math.min(2.0, h * 0.25) + 0.3, 0.0);
                    float before = m.getYRot();
                    m.steer(aim, 4.0, 12.0F);
                    float turn = Mth.wrapDegrees(m.yawTo(to) - before);
                    m.motion = Math.abs(turn) > 25.0F ? (turn > 0 ? "vire-droit" : "vire-gauche") : "vol";
                    if (h < 1.6 || m.horizontalCollision && h < 3.0) {
                        phase = 2;
                        phaseStart = now;
                        m.motion = null;
                        m.play("freinage", false);
                    }
                }
                case 2 -> {
                    m.steer(to.add(0, 0.05, 0), Math.max(0.8, dist * 2.0), 20.0F);
                    if (t >= s.duration("freinage") * 0.84F || dist < 0.3) {
                        phase = 3;
                        phaseStart = now;
                        m.setAirborne(false);
                        m.flying = false;
                        m.setDeltaMovement(Vec3.ZERO);
                        if (dist < (rim >= 0 ? 2.5 : 1.2)) {
                            m.setPos(to.x, to.y, to.z);
                        } else if (rim >= 0) {
                            // too far from its place on the rim: no landing in the tray, it tries again later
                            phase = 5;
                            return;
                        }
                        m.play(toLeaves ? "atterrit-branche" : "atterrit-sol", false);
                    }
                }
                case 3 -> {
                    if (t >= s.duration(toLeaves ? "atterrit-branche" : "atterrit-sol")) {
                        phase = food != null && m.position().distanceTo(to) < 1.0 ? 4 : 5;
                        phaseStart = now;
                        if (phase == 4) {
                            m.faceYaw(m.yawTo(Vec3.atCenterOf(food)), 180.0F);
                            m.play("picore", false);
                        }
                    }
                }
                case 4 -> {
                    // the first touch of the beak, at 27 % of the clip: one seed, or the ear back to stage 6
                    if (!pecked && t >= s.duration("picore") * 0.27F) {
                        pecked = true;
                        m.playKind("peck");
                        if (!dev.behemothmoon.farm.RegolithGoods.peck(m, food)) {
                            pecks = 99; // emptied or broken meanwhile: the spot is free for the next one
                        }
                    }
                    if (t >= s.duration("picore")) {
                        pecks++;
                        boolean more = pecks < 2 && m.level().getBlockState(food).getBlock() instanceof dev.behemothmoon.farm.MangeoireBlock
                                && m.level().getBlockState(food).getValue(dev.behemothmoon.farm.MangeoireBlock.GRAINS) > 0;
                        if (more) {
                            phaseStart = now;
                            pecked = false;
                            m.play("picore", false);
                        } else if (rim >= 0) {
                            // fed: it leaves the rim at once for a perch (v2.24.1)
                            releaseRim();
                            food = null;
                            Vec3 away = perch(12, null);
                            if (away == null) {
                                away = ground();
                            }
                            if (away == null) {
                                phase = 5;
                            } else {
                                to = away;
                                toLeaves = CreatureBrain.leaves(m.level().getBlockState(BlockPos.containing(to).below()));
                                phase = 0;
                                ticks = 0;
                                phaseStart = now;
                                m.play("decollage", false);
                                m.faceYaw(m.yawTo(to), 180.0F);
                            }
                        } else {
                            phase = 5;
                        }
                    }
                }
                default -> {
                }
            }
        }
    }

    // ------------------------------------------------------------------ Loup des iles

    /** Whoever comes within 5 blocks standing up is growled at; within 3 after that, bitten. Crouching is tolerated. */
    static final class WolfWarnGoal extends Goal {
        private final BehemoonCreature m;
        private Player who;
        private long warned;

        WolfWarnGoal(BehemoonCreature m) {
            this.m = m;
            // it stops and stares while it growls (CI 2.22.0: wandering off, it let the intruder come within 2 blocks unbitten)
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public void start() {
            m.getNavigation().stop();
        }

        @Override
        public boolean canUse() {
            if (m.getTarget() != null || m.owner != null || Math.floorMod(m.level().getGameTime() - m.getId(), 10L) >= 2) {
                return false;
            }
            Player p = near(m, 5.0);
            if (p == null || p.isShiftKeyDown()) {
                return false;
            }
            long now = m.level().getGameTime();
            if (who != null && who == p && now - warned > 30 && now - warned < 400 && p.distanceTo(m) < 3.5F) {
                m.setTarget(p);
                for (BehemoonCreature mate : CreatureBrain.mates(m, 12.0)) {
                    if (mate.getTarget() == null) {
                        mate.setTarget(p);
                    }
                }
                return false;
            }
            if (now - warned > 200 || who != p) {
                who = p;
                warned = now;
                m.playKind("growl");
                return true;
            }
            return false;
        }

        @Override
        public void tick() {
            if (who != null) {
                m.getLookControl().setLookAt(who, 30.0F, 30.0F);
                if (who.distanceTo(m) < 3.5F && !who.isShiftKeyDown() && m.level().getGameTime() - warned > 30) {
                    // it held its ground and the intruder kept coming: the pack bites
                    m.setTarget(who);
                    for (BehemoonCreature mate : CreatureBrain.mates(m, 12.0)) {
                        if (mate.getTarget() == null) {
                            mate.setTarget(who);
                        }
                    }
                }
            }
        }

        @Override
        public boolean canContinueToUse() {
            return who != null && who.isAlive() && m.level().getGameTime() - warned < 100 && m.getTarget() == null
                    && who.distanceTo(m) < 8.0F;
        }
    }

    // ------------------------------------------------------------------ v2.22.1: hunting (Alexandre, 11/12: the wolves never
    // hunted; the sea must live - the Pelerin eats the Meduses and the Voiliers, the Voiliers hunt the Fusants)

    /** A prey swallowed whole in the sea: a puff of bubbles and lilac scraps, a gulp; the prey is gone (no loot). */
    static void devour(BehemoonCreature predator, LivingEntity prey) {
        if (predator.level() instanceof ServerLevel level) {
            Vec3 c = prey.position().add(0.0, prey.getBbHeight() * 0.5, 0.0);
            level.sendParticles(ParticleTypes.BUBBLE, c.x, c.y, c.z, 20, 0.4, 0.4, 0.4, 0.05);
            level.sendParticles(new DustParticleOptions(new Vector3f(0.72F, 0.6F, 0.95F), 1.0F), c.x, c.y, c.z, 12, 0.3, 0.3, 0.3, 0.0);
            level.playSound(null, c.x, c.y, c.z, net.minecraft.sounds.SoundEvents.GENERIC_EAT, net.minecraft.sounds.SoundSource.NEUTRAL, 0.7F, 0.5F);
        }
        prey.discard();
    }

    /**
     * The wolves' hunt: every 30-90 s a pack that is not busy picks a Sautefaille (or a Retourne-galet) within 24
     * blocks; the pack runs after it together (the run clip), the first within 4 blocks leaps (bond, push at 0.49 s), then
     * they bite (riposte, the bite at 0.76 s) until it falls, or give up after 25 s or 28 blocks. A kill feeds the pack
     * for 3 to 5 minutes. The prey flee the wolves (their flee "wolf").
     */
    static final class PackHuntGoal extends Goal {
        private final BehemoonCreature m;
        private LivingEntity prey;
        private long next;
        private long started;
        private long leapAt;
        private long biteAt;
        private long nextBite;

        PackHuntGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            long now = m.level().getGameTime();
            if (m.getTarget() != null || m.fleeing || m.owner != null || Math.floorMod(now - m.getId(), 20L) >= 2) {
                return false;
            }
            // a mate already on a hunt: join it
            for (BehemoonCreature mate : CreatureBrain.mates(m, 16.0)) {
                if (mate.hunting != null && mate.hunting.isAlive() && mate.owner == null) {
                    prey = mate.hunting;
                    return true;
                }
            }
            if (next == 0) {
                next = now + 600 + m.getRandom().nextInt(1200);
                return false;
            }
            if (now < next || m.busy()) {
                return false;
            }
            next = now + 600 + m.getRandom().nextInt(1200);
            List<BehemoonCreature> list = m.level().getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(24.0, 6.0, 24.0),
                    e -> e.isAlive() && (e.baseSpecies().id.equals("sautefaille_du_croissant") || e.baseSpecies().id.equals("retourne_galet"))
                            && !e.hasCustomName() && m.hasLineOfSight(e));
            if (list.isEmpty()) {
                return false;
            }
            list.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(m)));
            prey = list.get(0);
            return true;
        }

        @Override
        public void start() {
            started = m.level().getGameTime();
            m.hunting = prey;
            leapAt = 0;
            biteAt = 0;
            m.stopActions();
        }

        @Override
        public boolean canContinueToUse() {
            long now = m.level().getGameTime();
            return prey != null && prey.isAlive() && m.getTarget() == null && now - started < 500 && m.distanceTo(prey) < 28.0F;
        }

        @Override
        public void stop() {
            long now = m.level().getGameTime();
            if (prey != null && !prey.isAlive()) {
                next = now + 3600 + m.getRandom().nextInt(2400); // fed
                for (BehemoonCreature mate : CreatureBrain.mates(m, 16.0)) {
                    mate.hunting = null;
                }
            }
            m.hunting = null;
            prey = null;
            m.fleeing = false;
            m.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            long now = m.level().getGameTime();
            double gap = m.distanceTo(prey) - m.getBbWidth() * 0.5 - prey.getBbWidth() * 0.5;
            if (leapAt != 0) {
                if (now >= leapAt) {
                    leapAt = 0;
                    Vec3 to = prey.position().subtract(m.position());
                    double h = Math.sqrt(to.x * to.x + to.z * to.z);
                    m.setDeltaMovement(to.x / Math.max(1.0, h) * Math.min(0.9, h / 6.0), 0.4, to.z / Math.max(1.0, h) * Math.min(0.9, h / 6.0));
                    biteAt = now + 10;
                }
                return;
            }
            if (biteAt != 0 && now >= biteAt) {
                biteAt = 0;
                if (gap < 1.6) {
                    CreatureBrain.hit(m, prey, 1.0F);
                }
            }
            if (m.busy()) {
                return;
            }
            if (gap < 3.5 && gap > 1.2 && now >= nextBite && m.onGround() && m.species().has("bond") && now - started > 20) {
                // the leap
                m.faceYaw(m.yawTo(prey.position()), 90.0F);
                m.play("bond", false);
                leapAt = now + 10;
                nextBite = now + 30;
                return;
            }
            if (gap <= 1.2 && now >= nextBite) {
                m.getNavigation().stop();
                m.perform(0, m.yawTo(prey.position()), "riposte");
                biteAt = now + 15;
                nextBite = now + 22;
                return;
            }
            // runs after it (the run clip through "fleeing": the run speed)
            m.fleeing = true;
            if (m.getNavigation().isDone() || now % 6 < 2) {
                m.getNavigation().moveTo(prey, m.runModifier());
            }
        }
    }

    /**
     * A sea hunter (the Voilier on the Fusants): every {@code min}-{@code max} ticks, by day, a prey within {@code radius};
     * a dash at {@code speed} blocks a second, the prey taken when it is within {@code reach} of the snout; gives up after
     * 10 s. The prey flee (their flee "predators").
     */
    static final class SeaHuntGoal extends Goal {
        private final BehemoonCreature m;
        private final Set<String> preyIds;
        private final double radius, speed, reach;
        private final int min, max;
        private LivingEntity prey;
        private long next;
        private long started;

        SeaHuntGoal(BehemoonCreature m, Set<String> preyIds, double radius, double speed, double reach, int min, int max) {
            this.m = m;
            this.preyIds = preyIds;
            this.radius = radius;
            this.speed = speed;
            this.reach = reach;
            this.min = min;
            this.max = max;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            long now = m.level().getGameTime();
            if (!m.isInWater() || m.fleeing || m.busy() || CreatureBrain.night(m.level()) || Math.floorMod(now - m.getId(), 20L) >= 2) {
                return false;
            }
            if (next == 0) {
                next = now + min / 2 + m.getRandom().nextInt(Math.max(1, max - min));
                return false;
            }
            if (now < next) {
                return false;
            }
            next = now + min + m.getRandom().nextInt(Math.max(1, max - min));
            List<BehemoonCreature> list = m.level().getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(radius),
                    e -> e.isAlive() && e.isInWater() && preyIds.contains(e.baseSpecies().id) && !e.hasCustomName());
            if (list.isEmpty()) {
                return false;
            }
            list.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(m)));
            prey = list.get(0);
            return true;
        }

        @Override
        public void start() {
            started = m.level().getGameTime();
            m.getNavigation().stop();
            m.hunting = prey;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && prey.isAlive() && m.isInWater() && m.level().getGameTime() - started < 200 && m.distanceTo(prey) < radius + 8.0;
        }

        @Override
        public void stop() {
            m.hunting = null;
            prey = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            m.steer(prey.position().add(0.0, prey.getBbHeight() * 0.4, 0.0), speed, 12.0F);
            Vec3 snout = m.position().add(Vec3.directionFromRotation(0.0F, m.getYRot()).scale(m.getBbWidth() * 0.5)).add(0.0, m.getBbHeight() * 0.5, 0.0);
            if (snout.distanceTo(prey.position().add(0.0, prey.getBbHeight() * 0.5, 0.0)) < reach) {
                devour(m, prey);
            }
        }
    }

    /**
     * v2.23.0 - a tamed Loup des iles: sits where it was told (repos), else follows its master (runs if he is far; if he
     * is more than 24 blocks away on firm ground, it joins him, as the Overworld's wolves do); answers the whistle.
     */
    static final class TamedWolfGoal extends Goal {
        private final BehemoonCreature m;

        TamedWolfGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private Player master() {
            return m.owner == null ? null : m.level().getPlayerByUUID(m.owner);
        }

        @Override
        public boolean canUse() {
            if (m.owner == null || m.getTarget() != null) {
                return false;
            }
            if (m.sitting) {
                return true;
            }
            Player p = master();
            return p != null && !p.isSpectator() && (m.distanceTo(p) > 6.0F || m.level().getGameTime() < m.recalled);
        }

        @Override
        public boolean canContinueToUse() {
            Player p = master();
            return m.owner != null && m.getTarget() == null && (m.sitting || p != null && m.distanceTo(p) > 3.0F);
        }

        @Override
        public void stop() {
            m.motion = null;
            m.fleeing = false;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (m.sitting) {
                // v2.24.1 (Alexandre: told to stay, it should sit properly) - the "assis" pose built on its rig
                m.getNavigation().stop();
                m.motion = m.species().has("assis") ? "assis" : "repos";
                return;
            }
            m.motion = null;
            Player p = master();
            if (p == null) {
                return;
            }
            m.getLookControl().setLookAt(p, 20.0F, 20.0F);
            float d = m.distanceTo(p);
            if (d > 24.0F && p.onGround() && m.level().getGameTime() % 20 == 0) {
                for (int i = 0; i < 10; i++) {
                    BlockPos q = p.blockPosition().offset(m.getRandom().nextInt(7) - 3, 0, m.getRandom().nextInt(7) - 3);
                    if (m.level().getBlockState(q.below()).isFaceSturdy(m.level(), q.below(), net.minecraft.core.Direction.UP)
                            && m.level().noCollision(m, m.getBoundingBox().move(q.getX() + 0.5 - m.getX(), q.getY() - m.getY(), q.getZ() + 0.5 - m.getZ()))) {
                        m.moveTo(q.getX() + 0.5, q.getY(), q.getZ() + 0.5, m.getYRot(), 0.0F);
                        m.getNavigation().stop();
                        return;
                    }
                }
            }
            m.fleeing = d > 10.0F; // the run clip
            if (m.getNavigation().isDone() || m.level().getGameTime() % 10 == 0) {
                m.getNavigation().moveTo(p, d > 10.0F ? m.runModifier() : m.walkModifier() * 1.4);
            }
        }
    }

    // ------------------------------------------------------------------ Fendecume

    /** IA/comportement.json: refuge 6, alarm 3.8, tail 2.45 (tick 11, cooldown 44), bite 1.15 (tick 5, cooldown 27), prey 4.8. */
    static final class FendecumeGoal extends Goal {
        private static final double REFUGE = 6.0, ALARM = 3.8, TAIL = 2.45, BITE = 1.15, PREY = 4.8, CHASE = 14.0;
        private final BehemoonCreature m;
        private long warnUntil;
        private long lastWarn = -1000;
        private UUID warned;
        private long hitAt;
        private boolean tail;
        private long nextAttack;
        private long nextPatrol;
        private boolean returning;

        FendecumeGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return m.isAlive();
        }

        @Override
        public boolean canContinueToUse() {
            return m.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private Vec3 home() {
            if (m.home == null) {
                m.home = m.blockPosition();
            }
            return Vec3.atBottomCenterOf(m.home);
        }

        private double gap(LivingEntity t) {
            return m.distanceTo(t) - m.getBbWidth() * 0.5 - t.getBbWidth() * 0.5;
        }

        @Override
        public void tick() {
            long now = m.level().getGameTime();
            LivingEntity target = m.getTarget();
            if (target instanceof Player tp && (tp.isCreative() || tp.isSpectator())) {
                m.setTarget(null);
                target = null;
            }
            // an intruder at the refuge comes before the prey (CI 2.22.0: busy with a Retourne-galet, it let a player in)
            if (target != null && !(target instanceof Player) && warnUntil == 0) {
                Player in = near(m, ALARM + m.getBbWidth() * 0.5 + 0.5);
                if (in != null && in.position().distanceTo(home()) < REFUGE + 4.0) {
                    m.setTarget(null);
                    target = null;
                }
            }
            if (target == null) {
                Player p = near(m, ALARM + m.getBbWidth() * 0.5 + 0.5);
                if (p != null && p.position().distanceTo(home()) < REFUGE + 4.0) {
                    if (warnUntil == 0 && now - lastWarn > 100) {
                        // anchors, flares its gills and warns for 22 ticks
                        warnUntil = now + 22;
                        lastWarn = now;
                        warned = p.getUUID();
                        m.getNavigation().stop();
                        m.perform(0, m.yawTo(p.position()), "fendecume.avertissement");
                    } else if (warnUntil != 0 && now >= warnUntil && p.getUUID().equals(warned)) {
                        m.setTarget(p); // it stayed: the tail, the jaws
                        warnUntil = 0;
                    }
                } else if (warnUntil != 0 && now > warnUntil + 20) {
                    warnUntil = 0; // the intruder left: back to its post
                }
                // no hunting while an intruder is at the refuge (CI 2.22.0: it went for a Retourne-galet in the middle of its warning)
                if (m.getTarget() == null && warnUntil == 0 && p == null && Math.floorMod(now - m.getId(), 20L) < 2) {
                    List<BehemoonCreature> prey = m.level().getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(PREY),
                            e -> e.isAlive() && e.baseSpecies().id.equals("retourne_galet") && m.hasLineOfSight(e));
                    if (!prey.isEmpty()) {
                        m.setTarget(prey.get(0));
                    }
                }
                target = m.getTarget();
            }
            if (target != null) {
                if (!target.isAlive() || target.position().distanceTo(home()) > CHASE || m.position().distanceTo(home()) > CHASE + 2.0) {
                    m.setTarget(null);
                    returning = true;
                    m.fleeing = false;
                    return;
                }
                if (hitAt > 0 && now >= hitAt) {
                    hitAt = 0;
                    double reach = tail ? TAIL : BITE;
                    if (gap(target) <= reach + 0.4) {
                        CreatureBrain.hit(m, target, tail ? 0.6F : 1.0F);
                        Vec3 push = target.position().subtract(m.position()).multiply(1, 0, 1).normalize();
                        double k = tail ? 1.2 : 0.4;
                        target.push(push.x * k, tail ? 0.4 : 0.15, push.z * k);
                        target.hurtMarked = true;
                    }
                }
                if (m.busy()) {
                    return;
                }
                double g = gap(target);
                if (now >= nextAttack && g <= BITE) {
                    tail = false;
                    m.perform(0, m.yawTo(target.position()), "fendecume.morsure");
                    hitAt = now + 5;
                    nextAttack = now + 27;
                    return;
                }
                if (now >= nextAttack && g <= TAIL && target instanceof Player) {
                    tail = true;
                    m.perform(0, m.yawTo(target.position()), "fendecume.queue");
                    hitAt = now + 11;
                    nextAttack = now + 44;
                    return;
                }
                m.fleeing = true;
                if (m.getNavigation().isDone() || now % 10 < 2) {
                    m.getNavigation().moveTo(target, 1.6);
                }
                return;
            }
            m.fleeing = false;
            double fromHome = m.position().distanceTo(home());
            if (returning) {
                if (fromHome < 2.0 || m.getNavigation().isDone() && fromHome < 4.0) {
                    returning = false;
                    m.motion = null;
                } else {
                    m.motion = m.isInWater() ? null : "fendecume.retour";
                    if (m.getNavigation().isDone() || now % 20 < 2) {
                        m.getNavigation().moveTo(home().x, home().y, home().z, 1.0);
                    }
                    return;
                }
            }
            if (!m.busy() && warnUntil == 0 && m.getNavigation().isDone() && now >= nextPatrol) {
                // short patrols around the refuge, then the lookout
                nextPatrol = now + 160 + m.getRandom().nextInt(240);
                Vec3 h = home();
                for (int i = 0; i < 8; i++) {
                    double a = m.getRandom().nextDouble() * Math.PI * 2.0;
                    double d = 1.0 + m.getRandom().nextDouble() * (REFUGE - 1.5);
                    BlockPos p = BlockPos.containing(h.x + Math.cos(a) * d, h.y, h.z + Math.sin(a) * d);
                    for (int dy = 2; dy >= -2; dy--) {
                        BlockPos q = p.above(dy);
                        if ((water(m.level(), q) || m.level().getBlockState(q).getCollisionShape(m.level(), q).isEmpty())
                                && !m.level().getBlockState(q.below()).getCollisionShape(m.level(), q.below()).isEmpty()) {
                            m.getNavigation().moveTo(q.getX() + 0.5, q.getY(), q.getZ() + 0.5, 0.9);
                            return;
                        }
                    }
                }
            }
        }

        @Override
        public void stop() {
            m.motion = null;
            m.fleeing = false;
        }
    }

    // ------------------------------------------------------------------ Kraken

    /** Approach, saisie (the arm at 1.11 s); the held player is drawn against the mantle and squeezed until he strikes. */
    static final class KrakenGoal extends Goal {
        private final BehemoonCreature m;
        private long grabAt;
        private long nextGrab;

        KrakenGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = m.getTarget();
            return t != null && t.isAlive() && !(t instanceof Player p && (p.isCreative() || p.isSpectator())) && m.isInWater();
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity t = m.getTarget();
            return canUse() && t != null && (t.isInWater() || m.held != null) && t.distanceTo(m) < 32.0F;
        }

        @Override
        public void stop() {
            m.setTarget(null);
            m.motion = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity t = m.getTarget();
            long now = m.level().getGameTime();
            if (t == null) {
                return;
            }
            if (grabAt > 0 && now >= grabAt) {
                grabAt = 0;
                Vec3 fwd = Vec3.directionFromRotation(0.0F, m.getYRot());
                Vec3 to = t.position().subtract(m.position());
                double ahead = to.multiply(1, 0, 1).normalize().dot(fwd);
                if (to.length() < 6.5 + m.getBbWidth() * 0.5 && ahead > 0.2 && m.held == null) {
                    CreatureBrain.hit(m, t, 1.0F);
                    m.held = t.getUUID();
                    m.heldUntil = now + 80;
                }
            }
            if (m.held != null) {
                m.getNavigation().stop();
                m.setDeltaMovement(m.getDeltaMovement().scale(0.5));
                m.faceYaw(m.yawTo(t.position()), 6.0F);
                return;
            }
            if (m.busy()) {
                m.faceYaw(m.yawTo(t.position()), 8.0F);
                return;
            }
            double d = m.distanceTo(t);
            if (now >= nextGrab && d < 6.0 + m.getBbWidth() * 0.5) {
                m.perform(0, m.yawTo(t.position()), "saisie");
                grabAt = now + 22; // the leading arm at 1.11 s
                nextGrab = now + 110;
                return;
            }
            // swims at it, a little under it
            m.steer(t.position().add(0.0, -1.0, 0.0), d > 10.0 ? 7.5 : 5.0, 6.0F); // (a swimmer keeps about half the asked speed)
        }
    }

    /**
     * v2.22.1 - the Kraken feeds when no player is in reach: every 60-120 s a Voilier, a Fusant or a Meduse within 20
     * blocks; it swims at it and throws its arm (saisie, 1.11 s); taken if within 6 blocks ahead.
     */
    static final class KrakenFeedGoal extends Goal {
        private final BehemoonCreature m;
        private LivingEntity prey;
        private long next;
        private long grabAt;
        private long started;

        KrakenFeedGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            long now = m.level().getGameTime();
            if (m.getTarget() != null || m.held != null || !m.isInWater() || Math.floorMod(now - m.getId(), 20L) >= 2) {
                return false;
            }
            if (next == 0) {
                next = now + 600 + m.getRandom().nextInt(1200);
                return false;
            }
            if (now < next) {
                return false;
            }
            next = now + 1200 + m.getRandom().nextInt(1200);
            List<BehemoonCreature> list = m.level().getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(20.0),
                    e -> e.isAlive() && e.isInWater() && !e.hasCustomName() && (e.baseSpecies().id.equals("voilier_des_brisants")
                            || e.baseSpecies().id.equals("fusant_amethyste") || e.baseSpecies().id.equals("meduse_lanterne")));
            if (list.isEmpty()) {
                return false;
            }
            prey = list.get(m.getRandom().nextInt(list.size()));
            return true;
        }

        @Override
        public void start() {
            started = m.level().getGameTime();
            grabAt = 0;
            m.hunting = prey;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && prey.isAlive() && m.getTarget() == null && m.level().getGameTime() - started < 400;
        }

        @Override
        public void stop() {
            m.hunting = null;
            prey = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            long now = m.level().getGameTime();
            if (grabAt > 0) {
                m.faceYaw(m.yawTo(prey.position()), 8.0F);
                if (now >= grabAt) {
                    grabAt = 0;
                    Vec3 to = prey.position().subtract(m.position());
                    if (to.length() < 6.5 + m.getBbWidth() * 0.5 && to.multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0.0F, m.getYRot())) > 0.2) {
                        devour(m, prey);
                    }
                }
                return;
            }
            if (m.busy()) {
                return;
            }
            if (m.distanceTo(prey) < 5.5 + m.getBbWidth() * 0.5) {
                m.perform(0, m.yawTo(prey.position()), "saisie");
                grabAt = now + 22;
                return;
            }
            m.steer(prey.position().add(0.0, -1.0, 0.0), 4.0, 6.0F);
        }
    }

    /** The Kraken's hold: the held one is drawn in front of the mantle, squeezed every second; released at the end. */
    static void holdTick(BehemoonCreature m) {
        if (m.held == null || !(m.level() instanceof ServerLevel level)) {
            return;
        }
        Entity e = level.getEntity(m.held);
        long now = level.getGameTime();
        if (!(e instanceof LivingEntity t) || !t.isAlive() || now > m.heldUntil || !m.isAlive() || t.distanceTo(m) > 12.0F
                || t instanceof Player p && (p.isCreative() || p.isSpectator()) || !t.isInWater()) {
            release(m);
            return;
        }
        Vec3 fwd = Vec3.directionFromRotation(0.0F, m.getYRot());
        Vec3 anchor = m.position().add(fwd.scale(m.getBbWidth() * 0.5 + 1.0)).add(0.0, 1.4, 0.0);
        Vec3 pull = anchor.subtract(t.position());
        t.setDeltaMovement(pull.scale(0.25));
        t.hurtMarked = true;
        if ((now - m.heldUntil) % 20 == 0) {
            CreatureBrain.hit(m, t, 0.25F);
            m.playKind("hold");
        }
    }

    static void release(BehemoonCreature m) {
        m.held = null;
        m.heldUntil = 0;
    }

    // ------------------------------------------------------------------ Meduse-lanterne

    /** Now and then: up under the surface, relache-bulle (the bubble at 1.19 s: air for whoever is in it), then down. */
    static final class JellyGoal extends Goal {
        private static final Map<UUID, Long> GIVEN = new HashMap<>();
        private final BehemoonCreature m;
        private long next;
        private int phase;
        private long bubbleAt;
        private Vec3 to;
        private int ticks;

        JellyGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            long now = m.level().getGameTime();
            if (next == 0) {
                next = now + 200 + m.getRandom().nextInt(600);
            }
            if (now < next || m.busy() || !m.isInWater() || m.fleeing) {
                return false;
            }
            next = now + 600 + m.getRandom().nextInt(900);
            double s = surface(m.level(), m.position());
            if (Double.isNaN(s) || s - m.getY() > 12.0) {
                return false;
            }
            to = new Vec3(m.getX(), s - 1.6, m.getZ());
            return true;
        }

        @Override
        public void start() {
            phase = 0;
            ticks = 0;
            m.getNavigation().stop();
        }

        @Override
        public boolean canContinueToUse() {
            return phase < 3 && ticks < 500 && m.isInWater();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            long now = m.level().getGameTime();
            switch (phase) {
                case 0 -> {
                    m.steer(to, 1.6, 4.0F);
                    if (m.position().distanceTo(to) < 0.6 || ticks > 300) {
                        phase = 1;
                        m.perform(0, Float.NaN, "relache-bulle");
                        bubbleAt = now + 24;
                    }
                }
                case 1 -> {
                    if (now >= bubbleAt) {
                        bubble(m);
                        phase = 2;
                        to = m.position().add(0.0, -3.0, 0.0);
                    }
                }
                case 2 -> {
                    if (!m.busy()) {
                        m.steer(to, 1.2, 4.0F);
                        if (m.position().distanceTo(to) < 0.8 || ticks > 480) {
                            phase = 3;
                        }
                    }
                }
                default -> {
                }
            }
        }

        static void bubble(BehemoonCreature m) {
            if (!(m.level() instanceof ServerLevel level)) {
                return;
            }
            Vec3 c = m.position().add(0.0, m.getBbHeight() * 0.8, 0.0);
            level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, c.x, c.y, c.z, 24, 0.25, 0.4, 0.25, 0.05);
            level.sendParticles(ParticleTypes.BUBBLE, c.x, c.y + 0.6, c.z, 16, 0.3, 0.6, 0.3, 0.02);
            long now = level.getGameTime();
            for (Player p : level.getEntitiesOfClass(Player.class, m.getBoundingBox().inflate(2.0, 3.0, 2.0))) {
                // a little air, once every 10 s per player (no endless breathing under a school)
                Long last = GIVEN.get(p.getUUID());
                if (p.isEyeInFluid(FluidTags.WATER) && (last == null || now - last > 200)) {
                    GIVEN.put(p.getUUID(), now);
                    p.setAirSupply(Math.min(p.getMaxAirSupply(), p.getAirSupply() + 90));
                }
            }
            if (GIVEN.size() > 256) {
                GIVEN.clear();
            }
        }
    }

    // ------------------------------------------------------------------ Voilier des brisants

    /** Dusk: the sail rises to the surface and the ray reaches the shelter of an island; morning: down to the reef. */
    static final class VoilierGoal extends Goal {
        private final BehemoonCreature m;
        private Vec3 shelter;
        private int phase;
        private long phaseStart;
        private long nextLook;

        VoilierGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean evening() {
            long t = CreatureBrain.dayTime(m.level());
            return t > 12000 && t < 23000;
        }

        /** A water column at the surface with land within 3 blocks: the shelter of an island, within 32 blocks. */
        private Vec3 findShelter() {
            Level l = m.level();
            Vec3 best = null;
            double bd = Double.MAX_VALUE;
            for (int i = 0; i < 48; i++) {
                double a = m.getRandom().nextDouble() * Math.PI * 2.0;
                double d = 6.0 + m.getRandom().nextDouble() * 26.0;
                int x = Mth.floor(m.getX() + Math.cos(a) * d), z = Mth.floor(m.getZ() + Math.sin(a) * d);
                double s = surface(l, new Vec3(x + 0.5, m.getY(), z + 0.5));
                if (Double.isNaN(s)) {
                    continue;
                }
                BlockPos top = BlockPos.containing(x, s - 0.5, z);
                if (depthBelow(l, top) < 2) {
                    continue;
                }
                boolean land = false;
                for (BlockPos q : BlockPos.betweenClosed(top.offset(-3, 0, -3), top.offset(3, 1, 3))) {
                    if (!water(l, q) && l.getBlockState(q).isSolidRender(l, q)) {
                        land = true;
                        break;
                    }
                }
                if (land) {
                    Vec3 v = new Vec3(x + 0.5, s - 1.64, z + 0.5);
                    double dd = v.distanceTo(m.position());
                    if (dd < bd) {
                        bd = dd;
                        best = v;
                    }
                }
            }
            return best;
        }

        @Override
        public boolean canUse() {
            long now = m.level().getGameTime();
            if (!m.isInWater() || m.fleeing || !evening() || now < nextLook) {
                return false;
            }
            nextLook = now + 200;
            shelter = findShelter();
            return shelter != null;
        }

        @Override
        public void start() {
            phase = 0;
            phaseStart = m.level().getGameTime();
            m.getNavigation().stop();
            m.play("remontee", false);
        }

        @Override
        public boolean canContinueToUse() {
            return m.isInWater() && !m.fleeing && phase < 3;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            long now = m.level().getGameTime();
            double s = surface(m.level(), m.position());
            double y = Double.isNaN(s) ? m.getY() : s - 1.64;
            switch (phase) {
                case 0 -> {
                    // the sail rises (the clip lifts the model 0.64 block: the body only climbs to its sailing depth)
                    m.steer(new Vec3(m.getX(), y, m.getZ()), 2.0, 4.0F);
                    if (now - phaseStart >= m.species().duration("remontee") * 20.0F) {
                        phase = 1;
                    }
                }
                case 1 -> {
                    m.motion = "navigation";
                    m.steer(new Vec3(shelter.x, y, shelter.z), 2.4, 3.0F);
                    if (new Vec3(shelter.x - m.getX(), 0, shelter.z - m.getZ()).length() < 1.5) {
                        phase = 2;
                    }
                }
                case 2 -> {
                    // in the cove until morning, the sail at the surface
                    m.motion = "navigation";
                    m.steer(new Vec3(shelter.x, y, shelter.z), 0.6, 2.0F);
                    if (!evening()) {
                        phase = 3;
                    }
                }
                default -> {
                }
            }
        }

        @Override
        public void stop() {
            m.motion = null;
            if (m.isAlive() && m.isInWater()) {
                // down to the reef again
                m.getNavigation().moveTo(m.getX(), m.getY() - 4.0, m.getZ(), 1.0);
            }
        }
    }

    // ------------------------------------------------------------------ Fusant d'amethyste

    /** A Pelerin that has just surfaced: the school takes free places in its wake for a while, then leaves it. */
    static final class WakeGoal extends Goal {
        private final BehemoonCreature m;
        private BehemoonCreature pilgrim;

        WakeGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!m.isInWater() || m.fleeing || Math.floorMod(m.level().getGameTime() - m.getId(), 20L) >= 2) {
                return false;
            }
            long now = m.level().getGameTime();
            for (BehemoonCreature p : m.level().getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(24.0),
                    e -> e.baseSpecies().id.equals("pelerin_du_croissant") && e.wakeUntil > now)) {
                pilgrim = p;
                return true;
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return pilgrim != null && pilgrim.isAlive() && pilgrim.wakeUntil > m.level().getGameTime() && m.isInWater() && !m.fleeing;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (m.level().getGameTime() % 10 >= 2) {
                return;
            }
            Vec3 back = Vec3.directionFromRotation(0.0F, pilgrim.getYRot()).scale(-(7.0 + (m.getId() % 5)));
            Vec3 side = new Vec3(-back.z, 0, back.x).normalize().scale((m.getId() % 3 - 1) * 1.5);
            Vec3 p = pilgrim.position().add(back).add(side).add(0.0, 0.5 + (m.getId() % 2) * 0.6, 0.0);
            m.getNavigation().moveTo(p.x, p.y, p.z, m.walkModifier() * 1.4);
        }

        @Override
        public void stop() {
            pilgrim = null;
        }
    }

    // ------------------------------------------------------------------ the luminous night (v2.24.0)

    /**
     * By night the Meduses-lanternes rise together just under the surface, drift as one swarm (each keeps near the
     * swarm's middle, 1.5 to 3 blocks down) and glow: points of light around them. The Fusants gather under them and
     * the Pelerin comes up to feed on them.
     */
    static final class NightSwarmGoal extends Goal {
        private final BehemoonCreature m;
        private Vec3 to;
        private long nextPick;

        NightSwarmGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return CreatureBrain.night(m.level()) && m.isInWater() && !m.fleeing && !m.busy() && Math.floorMod(m.level().getGameTime() - m.getId(), 20L) < 2;
        }

        @Override
        public boolean canContinueToUse() {
            return CreatureBrain.night(m.level()) && m.isInWater() && !m.fleeing;
        }

        @Override
        public void start() {
            to = null;
            nextPick = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            long now = m.level().getGameTime();
            if (to == null || now >= nextPick || m.position().distanceTo(to) < 0.8) {
                double s = surface(m.level(), m.position());
                if (Double.isNaN(s)) {
                    return;
                }
                Vec3 c = m.position();
                int n = 1;
                for (BehemoonCreature o : m.level().getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(12.0),
                        e -> e != m && e.isAlive() && e.baseSpecies().id.equals("meduse_lanterne"))) {
                    c = c.add(o.position());
                    n++;
                }
                c = c.scale(1.0 / n);
                double ox = (m.getRandom().nextDouble() - 0.5) * 6.0, oz = (m.getRandom().nextDouble() - 0.5) * 6.0;
                double depth = 1.5 + (Math.floorMod(m.getId(), 4)) * 0.5;
                to = new Vec3(c.x + ox, s - depth, c.z + oz);
                if (!water(m.level(), BlockPos.containing(to))) {
                    to = new Vec3(m.getX(), s - depth, m.getZ());
                }
                nextPick = now + 60 + m.getRandom().nextInt(80);
            }
            m.steer(to, 0.9, 3.0F);
            if (m.level() instanceof net.minecraft.server.level.ServerLevel level && Math.floorMod(now - m.getId(), 6L) == 0) {
                level.sendParticles(ParticleTypes.GLOW, m.getX(), m.getY() + m.getBbHeight() * 0.6, m.getZ(), 1, 0.35, 0.3, 0.35, 0.0);
                if (m.getRandom().nextInt(3) == 0) {
                    level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.78F, 0.62F, 1.0F), 0.9F),
                            m.getX(), m.getY() + m.getBbHeight() * 0.4, m.getZ(), 2, 0.5, 0.4, 0.5, 0.0);
                }
            }
        }
    }

    /** By night the Fusants gather 2 to 3 blocks under the nearest glowing Meduse within 24 blocks. */
    static final class UnderSwarmGoal extends Goal {
        private final BehemoonCreature m;
        private BehemoonCreature jelly;

        UnderSwarmGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!CreatureBrain.night(m.level()) || !m.isInWater() || m.fleeing || Math.floorMod(m.level().getGameTime() - m.getId(), 20L) >= 2) {
                return false;
            }
            BehemoonCreature best = null;
            double bd = Double.MAX_VALUE;
            for (BehemoonCreature o : m.level().getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(24.0, 16.0, 24.0),
                    e -> e.isAlive() && e.isInWater() && e.baseSpecies().id.equals("meduse_lanterne"))) {
                double d = o.distanceToSqr(m);
                if (d < bd) {
                    bd = d;
                    best = o;
                }
            }
            jelly = best;
            return best != null;
        }

        @Override
        public boolean canContinueToUse() {
            return jelly != null && jelly.isAlive() && CreatureBrain.night(m.level()) && m.isInWater() && !m.fleeing && jelly.distanceToSqr(m) < 32 * 32;
        }

        @Override
        public void stop() {
            jelly = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (m.level().getGameTime() % 10 >= 2) {
                return;
            }
            double a = (m.getId() % 7) * 0.9 + m.level().getGameTime() * 0.01;
            Vec3 p = jelly.position().add(Math.cos(a) * 1.8, -2.0 - (m.getId() % 3) * 0.5, Math.sin(a) * 1.8);
            m.getNavigation().moveTo(p.x, p.y, p.z, m.walkModifier() * 1.2);
        }
    }

    // ------------------------------------------------------------------ Pelerin du Croissant

    /** croisiere -> remontee -> veille-surface -> souffle -> sillage -> plongeon, again; evitement for a boat ahead. */
    static final class PelerinGoal extends Goal {
        private final BehemoonCreature m;
        private int phase;
        private long phaseStart;
        private Vec3 way;
        private long cruiseUntil;
        private boolean blown;
        private long nextAvoid;
        private long nextMeal;
        private LivingEntity meal;
        private boolean opened;

        PelerinGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return m.isInWater();
        }

        @Override
        public boolean canContinueToUse() {
            return m.isInWater() && m.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            phase = 0;
            phaseStart = m.level().getGameTime();
            cruiseUntil = phaseStart + 300 + m.getRandom().nextInt(600);
            nextMeal = phaseStart + 400 + m.getRandom().nextInt(600);
            way = null;
        }

        @Override
        public void stop() {
            m.motion = null;
        }

        /** A point of deep, open water 24-56 blocks ahead-ish, 5 blocks under the surface. */
        private Vec3 waypoint(float yaw) {
            Level l = m.level();
            for (int i = 0; i < 16; i++) {
                float a = yaw + (m.getRandom().nextFloat() - 0.5F) * 140.0F;
                Vec3 dir = Vec3.directionFromRotation(0.0F, a);
                Vec3 p = m.position().add(dir.scale(24.0 + m.getRandom().nextDouble() * 32.0));
                double s = surface(l, new Vec3(p.x, Math.min(m.getY(), 62.0), p.z));
                if (Double.isNaN(s)) {
                    s = surface(l, new Vec3(p.x, m.getY(), p.z));
                }
                if (Double.isNaN(s)) {
                    continue;
                }
                BlockPos at = BlockPos.containing(p.x, s - 5.5, p.z);
                if (water(l, at) && depthBelow(l, at) >= 3) {
                    return new Vec3(p.x, s - 5.5, p.z);
                }
            }
            return null;
        }

        private double surfaceY() {
            double s = surface(m.level(), m.position());
            return Double.isNaN(s) ? m.getY() + 3.0 : s;
        }

        @Override
        public void tick() {
            long now = m.level().getGameTime();
            float t = (now - phaseStart) / 20.0F;
            CreatureSpecies s = m.species();
            // a boat ahead: palettes open, turn away
            if (phase != 3 && phase != 6 && now >= nextAvoid) {
                Vec3 fwd = Vec3.directionFromRotation(0.0F, m.getYRot());
                for (Boat b : m.level().getEntitiesOfClass(Boat.class, m.getBoundingBox().inflate(12.0, 6.0, 12.0))) {
                    Vec3 to = b.position().subtract(m.position()).multiply(1, 0, 1);
                    if (to.length() < 12.0 && to.normalize().dot(fwd) > 0.6) {
                        nextAvoid = now + 200;
                        m.play("evitement", false);
                        way = m.position().add(Vec3.directionFromRotation(0.0F, m.getYRot() + (m.getRandom().nextBoolean() ? 90.0F : -90.0F)).scale(30.0));
                        way = new Vec3(way.x, Math.min(way.y, surfaceY() - 5.5), way.z);
                        if (phase == 1 || phase == 2 || phase == 4) {
                            phase = 5;
                            phaseStart = now;
                        }
                        break;
                    }
                }
            }
            switch (phase) {
                case 0 -> {
                    // croisiere: slow, deep, wide turns
                    if (way == null || way.distanceTo(m.position()) < 4.0 || m.horizontalCollision && m.getRandom().nextInt(10) == 0) {
                        way = waypoint(m.horizontalCollision ? m.getYRot() + 180.0F : m.getYRot());
                        if (way == null) {
                            way = m.position().add(Vec3.directionFromRotation(0.0F, m.getYRot() + 120.0F).scale(20.0));
                        }
                    }
                    float before = m.getYRot();
                    m.steer(way, 2.8, 1.5F);
                    if (!m.busy()) {
                        m.motion = Math.abs(Mth.wrapDegrees(m.yawTo(way) - before)) > 20.0F ? "virage" : null;
                    }
                    if (now >= nextMeal && !m.busy() && now % 20 < 2) {
                        // v2.22.1 - it feeds: a Meduse (often) or a Voilier (sometimes) within 28 blocks
                        // v2.24.0 - by night it comes up to the glowing swarms: Meduses only, from 40 blocks, more often
                        boolean nightFeed = CreatureBrain.night(m.level());
                        double reach = nightFeed ? 40.0 : 28.0;
                        List<BehemoonCreature> food = m.level().getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(reach, nightFeed ? 20.0 : 12.0, reach),
                                e -> e.isAlive() && e.isInWater() && !e.hasCustomName()
                                        && (e.baseSpecies().id.equals("meduse_lanterne") || !nightFeed && e.baseSpecies().id.equals("voilier_des_brisants")));
                        nextMeal = now + (nightFeed ? 200 + m.getRandom().nextInt(300) : 400 + m.getRandom().nextInt(600));
                        if (!food.isEmpty()) {
                            food.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(m) * (e.baseSpecies().id.equals("meduse_lanterne") ? 1.0 : 2.5)));
                            meal = food.get(0);
                            m.hunting = meal;
                            phase = 6;
                            phaseStart = now;
                            m.motion = null;
                            return;
                        }
                    }
                    if (now >= cruiseUntil && !m.busy()) {
                        phase = 1;
                        phaseStart = now;
                        m.motion = null;
                        m.play("remontee", false);
                    }
                }
                case 6 -> {
                    // the chase: wide, slow turns; the mouth opens (evitement: its palettes open) when it is close
                    if (meal == null || !meal.isAlive() || t > 30.0F) {
                        meal = null;
                        m.hunting = null;
                        phase = 0;
                        phaseStart = now;
                        way = null;
                        return;
                    }
                    m.steer(meal.position().add(0.0, -0.5, 0.0), 4.5, 3.0F);
                    Vec3 mouth = m.position().add(Vec3.directionFromRotation(0.0F, m.getYRot()).scale(4.0)).add(0.0, 1.2, 0.0);
                    double dm = mouth.distanceTo(meal.position().add(0.0, meal.getBbHeight() * 0.5, 0.0));
                    if (dm < 6.0 && !m.busy() && m.species().has("evitement") && !opened) {
                        opened = true;
                        m.play("evitement", false);
                    }
                    if (dm < 2.6) {
                        devour(m, meal);
                        meal = null;
                        m.hunting = null;
                        opened = false;
                        phase = 0;
                        phaseStart = now;
                        way = null;
                    }
                }
                case 1 -> {
                    // remontee: the crests break the surface
                    Vec3 up = m.position().add(Vec3.directionFromRotation(0.0F, m.getYRot()).scale(2.0));
                    m.steer(new Vec3(up.x, surfaceY() - 1.0, up.z), 2.4, 1.5F);
                    if (t >= s.duration("remontee")) {
                        phase = 2;
                        phaseStart = now;
                        m.motion = "veille-surface";
                    }
                }
                case 2 -> {
                    m.steer(new Vec3(m.getX(), surfaceY() - 1.0, m.getZ()), 0.6, 1.0F);
                    if (t >= s.duration("veille-surface")) {
                        phase = 3;
                        phaseStart = now;
                        blown = false;
                        m.motion = null;
                        m.play("souffle", false);
                    }
                }
                case 3 -> {
                    m.steer(new Vec3(m.getX(), surfaceY() - 1.0, m.getZ()), 0.6, 1.0F);
                    if (!blown && t >= 0.8F) {
                        blown = true;
                        blow();
                    }
                    if (t >= s.duration("souffle")) {
                        phase = 4;
                        phaseStart = now;
                        m.play("sillage", false);
                        m.wakeUntil = now + 240; // the Fusants of the area may take its wake
                    }
                }
                case 4 -> {
                    Vec3 ahead = m.position().add(Vec3.directionFromRotation(0.0F, m.getYRot()).scale(4.0));
                    m.steer(new Vec3(ahead.x, surfaceY() - 1.0, ahead.z), 2.0, 1.0F);
                    if (t >= s.duration("sillage")) {
                        phase = 5;
                        phaseStart = now;
                        m.play("plongeon", false);
                    }
                }
                case 5 -> {
                    Vec3 down = m.position().add(Vec3.directionFromRotation(0.0F, m.getYRot()).scale(4.0));
                    m.steer(new Vec3(down.x, surfaceY() - 6.0, down.z), 2.8, 1.5F);
                    if (t >= Math.max(s.duration("plongeon"), s.duration("evitement"))) {
                        phase = 0;
                        phaseStart = now;
                        cruiseUntil = now + 900 + m.getRandom().nextInt(1500);
                        way = null;
                    }
                }
                default -> {
                }
            }
        }

        /** The plume from souffle_fx (0, 1.22, 2.63 in the model) if the vent is out of the water; a brief lilac halo. */
        private void blow() {
            if (!(m.level() instanceof ServerLevel level)) {
                return;
            }
            Vec3 vent = m.fxWorld(new float[]{0.0F, 1.22F, 2.63F, 0.0F, 1.0F, 0.0F}, m.getYRot())[0];
            if (water(level, BlockPos.containing(vent.add(0.0, 0.3, 0.0)))) {
                return;
            }
            level.sendParticles(ParticleTypes.CLOUD, vent.x, vent.y + 0.5, vent.z, 30, 0.25, 1.2, 0.25, 0.08);
            level.sendParticles(ParticleTypes.SPLASH, vent.x, vent.y + 0.8, vent.z, 60, 0.4, 1.0, 0.4, 0.3);
            level.sendParticles(new DustParticleOptions(new Vector3f(0.78F, 0.66F, 1.0F), 1.6F), vent.x, vent.y + 0.3, vent.z, 24, 1.2, 0.4, 1.2, 0.0);
        }
    }

    // ------------------------------------------------------------------ Rosace des tombants

    /** Open (filtration, now and then courant-fort or onde-lumineuse); a diver close by: repli, fermee; calm: reouverture. */
    static final class RosaceGoal extends Goal {
        private final BehemoonCreature m;
        private boolean closed;
        private long calmSince;
        private long nextShow;

        RosaceGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return m.isAlive();
        }

        @Override
        public boolean canContinueToUse() {
            return m.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        /**
         * v2.22.1 (Alexandre: spawned in front of him, it never moved): a blow, a diver touching it (1.5 blocks), or a
         * diver moving within 3.5 blocks makes it close; a diver keeping still beside it lets it open again.
         */
        private boolean disturbed() {
            long now = m.level().getGameTime();
            if (now - m.lastAlarm < 40) {
                return true;
            }
            for (Player p : m.level().getEntitiesOfClass(Player.class, m.getBoundingBox().inflate(3.5))) {
                if (p.isSpectator()) {
                    continue;
                }
                double moved = p.position().distanceTo(new Vec3(p.xo, p.yo, p.zo));
                if (p.distanceTo(m) < 1.5F + m.getBbWidth() * 0.5F || moved > 0.12) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public void tick() {
            long now = m.level().getGameTime();
            boolean d = disturbed();
            if (d) {
                calmSince = now;
            }
            if (!closed) {
                if (d) {
                    // the lights go out, the arms curl in, from the pose it is in
                    closed = true;
                    m.stopActions();
                    m.play("repli", false);
                    m.motion = "fermee";
                    return;
                }
                if (!m.busy() && now >= nextShow && m.clip().equals("filtration")) {
                    nextShow = now + 400 + m.getRandom().nextInt(800);
                    if (nextShow > 0 && m.getRandom().nextInt(3) == 0) {
                        m.play(m.getRandom().nextBoolean() ? "onde-lumineuse" : "courant-fort", false);
                    }
                }
                return;
            }
            if (!d && now - calmSince > 100) {
                closed = false;
                m.motion = null;
                m.play("reouverture", false);
                nextShow = now + 300;
            }
        }
    }

    /** The CI's check of the Meduse's bubble (the air it gives), without waiting for its turn. */
    public static void testBubble(BehemoonCreature m) {
        JellyGoal.bubble(m);
    }

    /** Is this the hunt config of the species (prey ids, leap clip, take-off time)? */
    static JsonObject hunt(BehemoonCreature m) {
        JsonObject beh = m.species().behavior;
        return beh.has("hunt") ? beh.getAsJsonObject("hunt") : null;
    }

    /** v2.22.0 - a wild wolf of the islands within r (its prey flee it, the Retourne-galet tucks in). */
    static Vec3 wolfNear(BehemoonCreature m, double r) {
        for (BehemoonCreature w : m.level().getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(r),
                e -> e.isAlive() && e.baseSpecies().id.equals("loup_des_iles"))) {
            return w.position();
        }
        return null;
    }

    static boolean regolithGround(BlockState st) {
        return st.is(BlockTags.SAND) || st.is(BlockTags.BASE_STONE_OVERWORLD) || CreatureBrain.rocky(st);
    }
}
