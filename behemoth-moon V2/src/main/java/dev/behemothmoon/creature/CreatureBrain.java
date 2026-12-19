package dev.behemothmoon.creature;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.behemothmoon.registry.BehemoonBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * v2.18.0 - how the creatures of the Selenian Vale live, from their sheets (02-IA-SPAWNS-ET-INTERACTIONS and each
 * Comportement / Integration file). Routine actions come from the "behavior" block of the species files (clip
 * sequences, their conditions and weights); the movements and reactions particular to a species are goals here.
 * Distances, delays and damages are test values, like the statistics.
 */
public final class CreatureBrain {

    private CreatureBrain() {
    }

    public static void install(BehemoonCreature m, GoalSelector goals, GoalSelector targets) {
        CreatureSpecies b = m.baseSpecies();
        String id = b.id;
        String move = b.move();
        JsonObject beh = b.behavior;
        if (beh.has("flee")) {
            goals.addGoal(2, new FleeGoal(m, beh.getAsJsonObject("flee")));
        }
        switch (id) {
            case "valcorne" -> {
                goals.addGoal(1, new MeleeClipGoal(m));
                goals.addGoal(3, new TemptGoal(m));
                goals.addGoal(4, new HerdGoal(m));
                targets.addGoal(1, new HurtByTargetGoal(m) {
                    @Override
                    public boolean canUse() {
                        // the young and the female do not fight for themselves: they flee
                        return m.species().id.equals("valcorne_male") && super.canUse();
                    }
                });
            }
            case "lynx_du_val" -> {
                goals.addGoal(1, new MeleeClipGoal(m));
                goals.addGoal(4, new HuntGoal(m));
                targets.addGoal(1, new HurtByTargetGoal(m) {
                    @Override
                    public boolean canUse() {
                        return m.getHealth() > m.getMaxHealth() * 0.25F && super.canUse();
                    }
                });
                // v2.22.1 - the Vale is peaceful (Alexandre, 11/12): it fights when struck, or when someone lingers by it
                // (8 blocks for 10 s, or 4 blocks for 4 s; it hisses first)
                goals.addGoal(2, new LingerGoal(m, 8.0, 4.0, 200, 80, "feule"));
            }
            case "dragon_de_jade" -> {
                goals.addGoal(1, new DragonAttackGoal(m));
                // v2.22.1 - peaceful until disturbed: struck, or someone staying by it (12 blocks for 12 s, 6 blocks for 5 s)
                goals.addGoal(2, new LingerGoal(m, 12.0, 6.0, 240, 100, "avertissement"));
                goals.addGoal(5, new FlightGoal(m));
                // v2.22.1 (CI: struck, then the player out of sight up the den's tunnel - after 3 s the game's goal let
                // it go and the dragon stayed below): it keeps whoever struck it 20 s out of sight
                targets.addGoal(1, new HurtByTargetGoal(m).setUnseenMemoryTicks(400));
            }
            case "echassier_ilun" -> goals.addGoal(3, new FlightGoal(m));
            case "plieur_de_cime" -> {
                goals.addGoal(3, new GlideGoal(m));
                goals.addGoal(4, new ClimbGoal(m));
            }
            case "oriflamme_du_val" -> goals.addGoal(5, new HoverGoal(m));
            // v2.21.0 - the caves of the Vale
            case "papillon_des_voutes" -> goals.addGoal(1, new MothGoal(m));
            default -> {
            }
        }
        // v2.22.0 - the land creatures swim up instead of drowning, as the Overworld's do
        if (!b.aquatic && !"fixed".equals(move) && !"hover".equals(move) && !"moth".equals(move)) {
            m.getNavigation().setCanFloat(true);
            goals.addGoal(0, new net.minecraft.world.entity.ai.goal.FloatGoal(m));
        }
        // v2.25.0 - lot 4a: the Scarlet Legion
        if (beh.has("legion")) {
            LegionBrain.install(m, goals, targets);
        }
        // v2.33.0 - the Val's royal guards
        if (beh.has("guard")) {
            RoyalGuard.install(m, goals, targets);
        }
        // v2.25.1 - the scarlet region's wildlife
        if (beh.has("predator") || beh.has("shore") || beh.has("scavenger") || beh.has("detritivore") || beh.has("roost") || beh.has("gecko")
                || beh.has("decoy") || beh.has("drake")) {
            ScarletFauna.install(m, goals, targets);
        }
        // v2.22.0 - lot 3: the Mers de Regolithe
        if (RegolithBrain.IDS.contains(id)) {
            RegolithBrain.install(m, goals, targets, id);
        }
        if ("swim".equals(move) && !beh.has("solitary")) {
            goals.addGoal(5, new SchoolGoal(m));
        }
        goals.addGoal(6, new ActionGoal(m));
        if (!"hover".equals(move) && !"moth".equals(move) && !"perch".equals(move) && !"fixed".equals(move) && !beh.has("vigil") && !beh.has("patrol")
                && !beh.has("drake") && !beh.has("golem") && !beh.has("guard")) {
            goals.addGoal(7, new WanderGoal(m));
        }
        if (!"swim".equals(move) && !"hover".equals(move) && !"moth".equals(move) && !"fixed".equals(move)) {
            goals.addGoal(8, new LookAtPlayerGoal(m, Player.class, 8.0F));
            goals.addGoal(9, new RandomLookAroundGoal(m));
        }
    }

    // ------------------------------------------------------------------ events

    /** Valcorne: the Fourrage du Val held out by a player (sheet 03): see ValcorneLife. */
    public static InteractionResult interact(BehemoonCreature m, Player player, InteractionHand hand) {
        if (ValcorneLife.is(m)) {
            return ValcorneLife.feed(m, player, hand);
        }
        if (TuskerLife.is(m)) {
            return TuskerLife.feed(m, player, hand); // v2.26.0: the Ration de siege
        }
        // v2.23.0 - the Sautefaille's fodder, the Loup des iles' taming
        InteractionResult r = dev.behemothmoon.farm.RegolithGoods.feedSautefaille(m, player, hand);
        return r != null ? r : dev.behemothmoon.farm.RegolithGoods.wolfInteract(m, player, hand);
    }

    /** Someone tempting it with its fodder (Valcorne: Fourrage du Val; Sautefaille: Fourrage des iles). */
    static boolean tempts(BehemoonCreature m, Player p) {
        return ValcorneLife.tempting(m, p) || dev.behemothmoon.farm.RegolithGoods.tempting(m, p);
    }

    public static void onHurt(BehemoonCreature m, DamageSource source) {
        m.lastAlarm = m.level().getGameTime();
        Entity attacker = source.getEntity();
        CreatureSpecies s = m.species();
        if (!m.busy() && s.has(s.hurt) && !m.airborne()) {
            m.play(s.hurt, false);
        }
        if (attacker instanceof LivingEntity living) {
            m.threat = living.position();
            // the herd hears it; a hurt young is defended by the nearest male
            if (m.baseSpecies().id.equals("valcorne")) {
                for (BehemoonCreature mate : mates(m, 20.0)) {
                    mate.lastAlarm = m.lastAlarm;
                    mate.threat = m.threat;
                    if (m.species().id.equals("valcorne_petit") && !mate.species().id.equals("valcorne_petit")
                            && mate.getTarget() == null && mate.distanceTo(m) < 14.0F) {
                        mate.setTarget(living);
                    }
                }
            }
            if (m.baseSpecies().id.equals("oriflamme_du_val")) {
                m.riseUntil = m.level().getGameTime() + 60;
            }
            RegolithBrain.onHurt(m, source);
        }
    }

    // ------------------------------------------------------------------ helpers

    static List<BehemoonCreature> mates(BehemoonCreature m, double r) {
        return m.level().getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(r),
                e -> e != m && e.isAlive() && e.getType() == m.getType());
    }

    static boolean is(BlockState st, net.minecraftforge.registries.RegistryObject<? extends net.minecraft.world.level.block.Block> b) {
        return st.is(b.get());
    }

    static boolean leaves(BlockState st) {
        return st.is(BlockTags.LEAVES);
    }

    static long dayTime(Level level) {
        return Math.floorMod(level.getDayTime(), 24000L);
    }

    static boolean night(Level level) {
        long t = dayTime(level);
        return t > 13000 && t < 23000;
    }

    static boolean twilight(Level level) {
        long t = dayTime(level);
        return (t > 11000 && t < 14000) || t > 22000 || t < 1000;
    }

    /** A threat close by: the nearest player not in creative or spectator mode, within r. */
    static Player player(BehemoonCreature m, double r) {
        Player p = m.level().getNearestPlayer(m, r);
        return p != null && !p.isSpectator() && !p.isCreative() ? p : null;
    }

    /** A water block within r around the feet (for drinking, wading, pecking), or null. */
    static BlockPos near(BehemoonCreature m, int r, java.util.function.Predicate<BlockPos> ok) {
        BlockPos at = m.blockPosition();
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, -1, -r), at.offset(r, 1, r))) {
            if (ok.test(p)) {
                double d = p.distSqr(at);
                if (d < bd && d > 0.5) {
                    bd = d;
                    best = p.immutable();
                }
            }
        }
        return best;
    }

    static BlockPos water(BehemoonCreature m, int r) {
        Level l = m.level();
        return near(m, r, p -> l.getFluidState(p).is(net.minecraft.tags.FluidTags.WATER) && l.getBlockState(p.above()).isAir());
    }

    static BlockPos wall(BehemoonCreature m) {
        Level l = m.level();
        BlockPos at = m.blockPosition();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int k = 1; k <= 2; k++) {
                BlockPos p = at.relative(d, k);
                // v2.19.0: a rock at the height of its cheek is enough (outcrops on the surface)
                if (l.getBlockState(p).isSolidRender(l, p) && (rocky(l.getBlockState(p)) || l.getBlockState(p.above()).isSolidRender(l, p.above()))) {
                    return p;
                }
            }
        }
        return null;
    }

    /** v2.21.0 - a flowering vine (its glowing tip within two blocks under this one). */
    public static boolean flowering(Level l, BlockPos vine) {
        return MothGoal.flowering(l, vine);
    }

    /**
     * v2.21.0 - a recess to hide in (Mousselet): a standing place with rock on three sides or a low ceiling, reachable,
     * the farthest from the threat within r blocks.
     */
    static Vec3 refuge(BehemoonCreature m, Vec3 threat, int r) {
        Level l = m.level();
        BlockPos at = m.blockPosition();
        BlockPos best = null;
        double bestScore = -1.0;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, -2, -r), at.offset(r, 2, r))) {
            if (!l.getBlockState(p).getCollisionShape(l, p).isEmpty() || !l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP)
                    || !l.getFluidState(p).isEmpty()) {
                continue;
            }
            int walls = 0;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (l.getBlockState(p.relative(d)).isSolidRender(l, p.relative(d))) {
                    walls++;
                }
            }
            boolean roof = l.getBlockState(p.above()).isSolidRender(l, p.above()) || l.getBlockState(p.above(2)).isSolidRender(l, p.above(2));
            if (walls < 3 && !(walls >= 2 && roof)) {
                continue;
            }
            double score = Vec3.atBottomCenterOf(p).distanceTo(threat) - Vec3.atBottomCenterOf(p).distanceTo(m.position()) * 0.3;
            if (score > bestScore && m.getNavigation().createPath(p, 0) != null) {
                bestScore = score;
                best = p.immutable();
            }
        }
        return best == null ? null : Vec3.atBottomCenterOf(best);
    }

    /** v2.21.0 - a rock right beside the body, at the height of its flank, with room to stand along it. */
    public static BlockPos flankRock(BehemoonCreature m) {
        Level l = m.level();
        BlockPos at = m.blockPosition();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos p = at.relative(d);
            BlockState st = l.getBlockState(p);
            if (st.isSolidRender(l, p) && (rocky(st) || st.getSoundType() == net.minecraft.world.level.block.SoundType.MOSS)) {
                return p;
            }
        }
        return null;
    }

    /** Bare mineral ground: sand, gravel, stone of any kind (the Sonde-roche's ground). */
    static boolean rocky(BlockState st) {
        return st.is(BlockTags.SAND) || st.is(BlockTags.BASE_STONE_OVERWORLD) || st.is(net.minecraft.world.level.block.Blocks.GRAVEL)
                || st.is(BehemoonBlocks.PALE_SAND.get()) || st.is(dev.behemothmoon.registry.ModBlocks.LUNAR_STONE.get())
                || st.is(dev.behemothmoon.registry.ModBlocks.REGOLITH.get()) || st.is(BehemoonBlocks.SELENIAN_SOIL.get())
                || st.getSoundType() == net.minecraft.world.level.block.SoundType.STONE;
    }

    static boolean dragonNear(BehemoonCreature m, double r) {
        return !m.level().getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(r),
                e -> e.baseSpecies().id.equals("dragon_de_jade")).isEmpty();
    }

    static double ground(Level l, double x, double z) {
        return l.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
    }

    static void hit(BehemoonCreature m, LivingEntity target, float factor) {
        float dmg = (float) m.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * factor;
        target.hurt(m.damageSources().mobAttack(m), dmg);
    }

    static float range(JsonObject o, String k, float d) {
        return o.has(k) ? o.get(k).getAsFloat() : d;
    }

    static String str(JsonObject o, String k) {
        return o.has(k) ? o.get(k).getAsString() : "";
    }

    // ------------------------------------------------------------------ routine actions

    /**
     * Routine actions of the species file: {"seq": ["se-couche", "sommeil*", "se-releve"], "hold": [40, 120] seconds for
     * the starred clip, "weight": 3, "when": ["night", "grass", "water", ...]}. The body stops and keeps its heading
     * (or faces the water / the wall the action needs).
     */
    static final class ActionGoal extends Goal {
        private final BehemoonCreature m;

        ActionGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            JsonObject beh = m.species().behavior;
            if (!beh.has("actions") || m.busy() || m.getTarget() != null || m.motion != null || m.fleeing
                    || (m.airborne() && !"hover".equals(m.baseSpecies().move()))) {
                return false;
            }
            boolean settled = m.onGround() || (m.swimmer() && m.isInWater()) || "hover".equals(m.baseSpecies().move());
            int interval = beh.has("action_interval") ? beh.get("action_interval").getAsInt() : 160;
            return settled && m.getNavigation().isDone() && m.getRandom().nextInt(Math.max(1, interval)) == 0 && pick(true);
        }

        private JsonObject chosen;
        private float facing;

        private boolean pick(boolean choose) {
            List<JsonObject> ok = new ArrayList<>();
            List<Float> facings = new ArrayList<>();
            int total = 0;
            for (JsonElement e : m.species().behavior.getAsJsonArray("actions")) {
                JsonObject a = e.getAsJsonObject();
                float[] face = {Float.NaN};
                if (allowed(a, face)) {
                    ok.add(a);
                    facings.add(face[0]);
                    total += a.has("weight") ? a.get("weight").getAsInt() : 1;
                }
            }
            if (ok.isEmpty() || !choose) {
                return !ok.isEmpty();
            }
            int roll = m.getRandom().nextInt(Math.max(1, total));
            for (int i = 0; i < ok.size(); i++) {
                roll -= ok.get(i).has("weight") ? ok.get(i).get("weight").getAsInt() : 1;
                if (roll < 0) {
                    chosen = ok.get(i);
                    facing = facings.get(i);
                    return true;
                }
            }
            return false;
        }

        private boolean allowed(JsonObject a, float[] face) {
            if (!a.has("when")) {
                return true;
            }
            Level l = m.level();
            for (JsonElement e : a.getAsJsonArray("when")) {
                String c = e.getAsString();
                boolean ok = switch (c) {
                    case "day" -> !night(l);
                    case "night" -> night(l);
                    case "twilight" -> twilight(l);
                    case "grass" -> {
                        BlockState below = l.getBlockState(m.blockPosition().below());
                        if (below.is(BlockTags.DIRT) || is(below, BehemoonBlocks.SELENIAN_GRASS_BLOCK)
                                || l.getBlockState(m.blockPosition()).is(BehemoonBlocks.SELENIAN_GRASS.get())) {
                            yield true;
                        }
                        // v2.22.0 - the Sautefaille grazes the young shoots and the moon violets of the islands
                        BlockPos f = near(m, 1, p -> l.getBlockState(p).is(BehemoonBlocks.VIOLET_TUFT.get()) || l.getBlockState(p).is(BehemoonBlocks.MOON_VIOLET.get()));
                        if (f != null) {
                            face[0] = m.yawTo(Vec3.atCenterOf(f));
                        }
                        yield f != null;
                    }
                    case "ground" -> m.onGround() && !leaves(l.getBlockState(m.blockPosition().below())) && !m.isInWater();
                    case "surface" -> {
                        double sf = RegolithBrain.surface(l, m.position());
                        yield !Double.isNaN(sf) && sf - m.getY() < 2.5;
                    }
                    case "beach" -> {
                        // v2.22.0 - the Retourne-galet: on mineral ground at the water's edge
                        BlockPos w = water(m, 3);
                        yield m.onGround() && w != null && rocky(l.getBlockState(m.blockPosition().below())) && RegolithBrain.wolfNear(m, 6.0) == null;
                    }
                    case "water" -> {
                        BlockPos w = water(m, 2);
                        if (w != null) {
                            face[0] = m.yawTo(Vec3.atCenterOf(w));
                        }
                        yield w != null;
                    }
                    case "in_water" -> m.isInWater();
                    case "dry" -> !m.isInWater();
                    case "wall" -> {
                        BlockPos w = wall(m);
                        if (w != null) {
                            // the first tap is with the left cheek: the wall a little to the left of the muzzle
                            face[0] = m.yawTo(Vec3.atCenterOf(w)) + 25.0F;
                        }
                        yield w != null;
                    }
                    case "shore" -> {
                        BlockPos w = near(m, 2, p -> l.getFluidState(p).isEmpty() && l.getBlockState(p).isSolidRender(l, p)
                                && l.getBlockState(p.above()).isAir());
                        if (w != null) {
                            face[0] = m.yawTo(Vec3.atCenterOf(w));
                        }
                        yield w != null;
                    }
                    case "leaves" -> leaves(l.getBlockState(m.blockPosition().below()));
                    case "young_near" -> mates(m, 8.0).stream().anyMatch(o -> o.species().id.equals("valcorne_petit"));
                    case "herd_far" -> mates(m, 14.0).isEmpty() && !mates(m, 40.0).isEmpty();
                    case "no_dragon" -> !dragonNear(m, 24.0);
                    case "frond" -> near(m, 3, p -> l.getBlockState(p).is(BehemoonBlocks.LUMEN_FROND.get())) != null;
                    // v2.21.0 - the Mousselet: a fern (or a tuft of Selenian grass) at the muzzle, a rock at the flank
                    case "fern" -> {
                        BlockPos f = near(m, 1, p -> l.getBlockState(p).is(BehemoonBlocks.JADE_FERN.get())
                                || l.getBlockState(p).is(BehemoonBlocks.SELENIAN_GRASS.get()));
                        if (f != null) {
                            face[0] = m.yawTo(Vec3.atCenterOf(f));
                        }
                        yield f != null;
                    }
                    case "flank_wall" -> {
                        BlockPos w = flankRock(m);
                        if (w != null) {
                            // the flank to the rock: the rock on its right
                            face[0] = m.yawTo(Vec3.atCenterOf(w)) - 90.0F;
                        }
                        yield w != null;
                    }
                    case "calm" -> player(m, 10.0) == null;
                    default -> true;
                };
                if (!ok) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public void start() {
            if (chosen == null) {
                return;
            }
            List<String> seq = new ArrayList<>();
            chosen.getAsJsonArray("seq").forEach(e -> seq.add(e.getAsString()));
            int hold = 100;
            if (chosen.has("hold")) {
                JsonArray h = chosen.getAsJsonArray("hold");
                float lo = h.get(0).getAsFloat();
                float hi = h.size() > 1 ? h.get(1).getAsFloat() : lo;
                hold = (int) ((lo + m.getRandom().nextFloat() * (hi - lo)) * 20.0F);
            }
            m.getNavigation().stop();
            m.perform(hold, facing, seq.toArray(new String[0]));
            chosen = null;
        }

        @Override
        public boolean canContinueToUse() {
            return m.busy();
        }

        @Override
        public void stop() {
            if (m.busy() && (m.fleeing || m.getTarget() != null)) {
                m.stopActions();
            }
        }
    }

    /** Wandering at the clip's own pace, where the species lives: open ground, shallows, branches, galleries, water. */
    static final class WanderGoal extends Goal {
        private final BehemoonCreature m;

        WanderGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (m.busy() || m.airborne() || m.fleeing || m.getTarget() != null || !m.getNavigation().isDone()) {
                return false;
            }
            JsonObject beh = m.species().behavior;
            int interval = beh.has("wander_interval") ? beh.get("wander_interval").getAsInt()
                    : beh.has("cruise") ? beh.getAsJsonObject("cruise").get("interval").getAsInt() : 120;
            if (night(m.level()) && beh.has("rests_at_night")) {
                interval *= 4;
            }
            if (m.swimmer() && !SchoolGoal.leads(m)) {
                return false;
            }
            return m.getRandom().nextInt(Math.max(1, interval)) == 0;
        }

        @Override
        public void start() {
            Vec3 p = target();
            if (p != null) {
                m.getNavigation().moveTo(p.x, p.y, p.z, m.walkModifier());
            }
        }

        private Vec3 target() {
            Level l = m.level();
            String id = m.baseSpecies().id;
            if (m.swimmer() && m.species().behavior.has("cruise")) {
                // v2.28.0 (Alexandre: the Mosasaure stayed still, half in the sea floor) - a great swimmer cruises far,
                // in open water: clear of the floor and under the surface
                JsonObject c = m.species().behavior.getAsJsonObject("cruise");
                int range = c.get("range").getAsInt(), floor = c.get("floor").getAsInt();
                for (int i = 0; i < 24; i++) {
                    double a = m.getRandom().nextDouble() * Math.PI * 2, r = range * (0.5 + 0.5 * m.getRandom().nextDouble());
                    BlockPos p = BlockPos.containing(m.getX() + Math.cos(a) * r, m.getY() + m.getRandom().nextInt(9) - 4, m.getZ() + Math.sin(a) * r);
                    boolean open = true;
                    for (int k = -floor; k <= 2 && open; k++) {
                        open = l.getFluidState(p.above(k)).is(net.minecraft.tags.FluidTags.WATER);
                    }
                    if (open) {
                        return Vec3.atCenterOf(p);
                    }
                }
                return null;
            }
            if (m.swimmer()) {
                boolean bank = id.equals("deux_rames");
                for (int i = 0; i < 16; i++) {
                    BlockPos p = m.blockPosition().offset(m.getRandom().nextInt(17) - 8, m.getRandom().nextInt(7) - 3, m.getRandom().nextInt(17) - 8);
                    if (!l.getFluidState(p).is(net.minecraft.tags.FluidTags.WATER)) {
                        continue;
                    }
                    // below the surface (a fish does not wander up to the air), the Deux-Rames along the banks
                    if (!l.getFluidState(p.above()).is(net.minecraft.tags.FluidTags.WATER) && l.getFluidState(p.below()).is(net.minecraft.tags.FluidTags.WATER)) {
                        continue;
                    }
                    if (bank && near(m.level(), p, 3, q -> l.getBlockState(q).isSolidRender(l, q) && l.getFluidState(q.above()).isEmpty()) == null) {
                        continue;
                    }
                    return Vec3.atCenterOf(p);
                }
                return null;
            }
            if ("glide".equals(m.baseSpecies().move()) && leaves(l.getBlockState(m.blockPosition().below()))) {
                for (int i = 0; i < 16; i++) {
                    BlockPos p = m.blockPosition().offset(m.getRandom().nextInt(9) - 4, m.getRandom().nextInt(5) - 2, m.getRandom().nextInt(9) - 4);
                    if (leaves(l.getBlockState(p.below())) && l.getBlockState(p).isAir() && l.getBlockState(p.above()).isAir()) {
                        return Vec3.atBottomCenterOf(p);
                    }
                }
                return null;
            }
            if (m.baseSpecies().behavior.has("wade") && m.getRandom().nextInt(3) > 0 && (twilight(l) || m.getRandom().nextBoolean())) {
                for (int i = 0; i < 20; i++) {
                    BlockPos p = m.blockPosition().offset(m.getRandom().nextInt(21) - 10, m.getRandom().nextInt(5) - 2, m.getRandom().nextInt(21) - 10);
                    // shallow: one block of water over a floor, air above
                    if (l.getFluidState(p).is(net.minecraft.tags.FluidTags.WATER) && l.getBlockState(p.above()).isAir()
                            && l.getBlockState(p.below()).isSolidRender(l, p.below())) {
                        return Vec3.atBottomCenterOf(p);
                    }
                }
            }
            if (m.baseSpecies().behavior.has("rocky")) {
                // v2.19.0: it keeps to bare ground - beaches, rocks sticking out, galleries
                for (int i = 0; i < 12; i++) {
                    Vec3 v = LandRandomPos.getPos(m, 10, 4);
                    if (v != null && rocky(l.getBlockState(BlockPos.containing(v).below()))) {
                        return v;
                    }
                }
                return null;
            }
            if (m.home != null && m.baseSpecies().behavior.has("territory")) {
                float r = range(m.baseSpecies().behavior, "territory", 12.0F);
                if (m.position().distanceTo(Vec3.atCenterOf(m.home)) > r) {
                    return DefaultRandomPos.getPosTowards(m, 10, 5, Vec3.atBottomCenterOf(m.home), Math.PI / 2);
                }
            }
            Vec3 v = LandRandomPos.getPos(m, 10, 7);
            if (v != null && l.getFluidState(BlockPos.containing(v)).is(net.minecraft.tags.FluidTags.WATER) && !m.baseSpecies().behavior.has("wade")) {
                return null;
            }
            return v;
        }

        @Override
        public boolean canContinueToUse() {
            return !m.getNavigation().isDone() && !m.busy() && !m.fleeing;
        }
    }

    static BlockPos near(Level l, BlockPos at, int r, java.util.function.Predicate<BlockPos> ok) {
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, -1, -r), at.offset(r, 1, r))) {
            if (ok.test(p)) {
                return p.immutable();
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ reactions

    /**
     * Flight from a threat: a running player close by, any player too close (Valcorne: less with the trust gained), a
     * hit, the herd's alarm, a Dragon nearby. First the alert clip (facing the threat), then away at the run pace -
     * or in the air for the flyers. Config: radius, near, alert, pre, after, distance, dragon, fly, step_aside.
     */
    static final class FleeGoal extends Goal {
        private final BehemoonCreature m;
        private final JsonObject cfg;
        private int ticks;
        private boolean started;
        private boolean stepAside;

        FleeGoal(BehemoonCreature m, JsonObject cfg) {
            this.m = m;
            this.cfg = cfg;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (m.getTarget() != null || m.airborne() || m.isDeadOrDying() || m.flying || m.flightTarget != null) {
                return false;
            }
            long now = m.level().getGameTime();
            float radius = range(cfg, "radius", 10.0F);
            float near = range(cfg, "near", 3.0F) - m.habituation * 0.4F;
            stepAside = false;
            if (now - m.lastAlarm < 60 && m.threat != null) {
                return true;
            }
            if (cfg.has("predators")) {
                // v2.22.1 - the sea's food chain: a hunter of theirs within the flee radius, coming for one of them
                java.util.Set<String> ids = new java.util.HashSet<>();
                cfg.getAsJsonArray("predators").forEach(e -> ids.add(e.getAsString()));
                double pr = range(cfg, "radius", 6.0F);
                for (BehemoonCreature h : m.level().getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(pr),
                        e -> e.isAlive() && ids.contains(e.baseSpecies().id) && e.hunting != null)) {
                    m.threat = h.position();
                    return true;
                }
            }
            if (cfg.has("wolf")) {
                // v2.22.0 - a wild Loup des iles close by (the Sautefaille's and the Retourne-galet's predator)
                Vec3 w = RegolithBrain.wolfNear(m, 8.0);
                if (w != null) {
                    m.threat = w;
                    return true;
                }
            }
            if (cfg.has("dragon") && !m.baseSpecies().id.equals("dragon_de_jade")) {
                for (BehemoonCreature d : m.level().getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(16.0),
                        e -> e.baseSpecies().id.equals("dragon_de_jade"))) {
                    m.threat = d.position();
                    return true;
                }
            }
            Player p = player(m, radius);
            if (p == null || tempts(m, p)) {
                return false; // v2.21.0: fodder in the hand (or the horn's call): it comes instead
            }
            double d = p.distanceTo(m);
            boolean fast = p.isSprinting() || (m.swimmer() && p.isInWater() && d < radius * 0.6);
            if ((fast && !p.isShiftKeyDown()) || (d < near && !p.isShiftKeyDown())) {
                m.threat = p.position();
                stepAside = !fast && cfg.has("step_aside");
                return true;
            }
            return false;
        }

        @Override
        public void start() {
            ticks = 0;
            started = false;
            m.stopActions();
            m.getNavigation().stop();
            String alert = stepAside ? "" : str(cfg, m.species().id.equals("valcorne_petit") ? "alert_young" : "alert");
            String pre = stepAside ? "" : str(cfg, "pre");
            // v2.21.0 - asleep, it wakes up before it flees (Mousselet: reveil)
            if (cfg.has("wake") && m.clip().contains("sommeil")) {
                pre = str(cfg, "wake");
            }
            if (!alert.isEmpty() || !pre.isEmpty()) {
                m.perform(0, m.yawTo(m.threat), alert.isEmpty() ? pre : alert);
            }
            if (!stepAside && m.baseSpecies().id.equals("valcorne")) {
                // the herd takes the alarm
                for (BehemoonCreature mate : mates(m, 20.0)) {
                    if (m.level().getGameTime() - mate.lastAlarm > 40) {
                        mate.lastAlarm = m.level().getGameTime();
                        mate.threat = m.threat;
                    }
                }
            }
        }

        @Override
        public void tick() {
            ticks++;
            if (m.busy()) {
                return;
            }
            if (!started) {
                started = true;
                float dist = range(cfg, "distance", 14.0F);
                if (cfg.has("fly") && !stepAside) {
                    Vec3 away = m.position().subtract(m.threat).multiply(1, 0, 1);
                    away = away.lengthSqr() < 1.0E-3 ? new Vec3(1, 0, 0) : away.normalize();
                    away = away.yRot((m.getRandom().nextFloat() - 0.5F) * 1.2F);
                    m.flightTarget = m.position().add(away.scale(dist + m.getRandom().nextFloat() * 6.0F));
                    m.flightLow = true;
                    started = true;
                    ticks = 1000;
                    return;
                }
                Vec3 to = cfg.has("refuge") && !stepAside ? refuge(m, m.threat, (int) dist) : null;
                if (to == null) {
                    to = DefaultRandomPos.getPosAway(m, (int) (stepAside ? 5 : dist), 7, m.threat);
                }
                if (to == null && m.swimmer()) {
                    to = m.position().add(m.position().subtract(m.threat).normalize().scale(6.0));
                }
                if (to != null && m.swimmer() && cfg.has("dive")) {
                    to = to.add(0.0, -3.0, 0.0); // v2.22.0 - the Voilier dives away
                }
                if (to != null) {
                    m.fleeing = !stepAside;
                    m.getNavigation().moveTo(to.x, to.y, to.z, stepAside ? m.walkModifier() : m.runModifier());
                }
            }
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < 160 && (m.busy() || !started || !m.getNavigation().isDone());
        }

        @Override
        public void stop() {
            boolean was = m.fleeing;
            m.fleeing = false;
            m.getNavigation().stop();
            String after = str(cfg, m.species().id.equals("valcorne_petit") ? "after_young" : "after");
            if (was && !after.isEmpty() && !m.airborne() && m.isAlive()) {
                m.perform(0, Float.NaN, after);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }

    /**
     * Fighting with its own clip (Lynx: coup-de-patte; Valcorne male: avertit-du-sabot then coup-de-bois; female:
     * repousse-de-cote): reach the target at the run pace, face it, hit at the clip's contact time, a push.
     */
    static final class MeleeClipGoal extends Goal {
        private final BehemoonCreature m;
        private long hitAt;
        private long until;
        private int cooldown;
        private boolean warned;

        MeleeClipGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private JsonObject cfg() {
            JsonObject beh = m.species().behavior;
            return beh.has("attack") ? beh.getAsJsonObject("attack") : null;
        }

        @Override
        public boolean canUse() {
            LivingEntity t = m.getTarget();
            return cfg() != null && t != null && t.isAlive() && !(t instanceof Player p && (p.isCreative() || p.isSpectator()));
        }

        @Override
        public void start() {
            m.stopActions();
            warned = false;
            hitAt = 0;
            until = m.level().getGameTime() + 400;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity t = m.getTarget();
            return canUse() && m.level().getGameTime() < until && t != null && t.distanceTo(m) < 20.0F;
        }

        @Override
        public void stop() {
            m.setTarget(null);
            m.getNavigation().stop();
            m.fleeing = false;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            JsonObject c = cfg();
            LivingEntity t = m.getTarget();
            if (c == null || t == null) {
                return;
            }
            long now = m.level().getGameTime();
            float reach = range(c, "reach", 2.2F) + m.getBbWidth() * 0.5F;
            if (hitAt > 0 && now >= hitAt) {
                hitAt = 0;
                if (m.distanceTo(t) < reach + 1.0F) {
                    hit(m, t, 1.0F);
                    Vec3 push = t.position().subtract(m.position()).multiply(1, 0, 1).normalize();
                    t.push(push.x * 0.6, 0.25, push.z * 0.6);
                }
            }
            if (m.busy()) {
                return;
            }
            if (cooldown > 0) {
                cooldown--;
            }
            double d = m.distanceTo(t);
            if (d > reach) {
                m.fleeing = true;
                if (m.getNavigation().isDone() || now % 10 < 2) {
                    m.getNavigation().moveTo(t, m.runModifier());
                }
                return;
            }
            m.fleeing = false;
            m.getNavigation().stop();
            if (cooldown > 0) {
                m.faceYaw(m.yawTo(t.position()), 20.0F);
                return;
            }
            String warn = str(c, "warn");
            String clip = str(c, "clip");
            if (!warned && !warn.isEmpty()) {
                warned = true;
                m.perform(0, m.yawTo(t.position()), warn, clip);
                hitAt = now + (long) (m.species().duration(warn) * 20.0F + range(c, "hit", 0.4F) * 20.0F);
            } else {
                m.perform(0, m.yawTo(t.position()), clip);
                hitAt = now + (long) (range(c, "hit", 0.4F) * 20.0F);
            }
            cooldown = 20;
        }
    }

    // ------------------------------------------------------------------ Valcorne

    /** The herd keeps together; the young keeps an adult (its mother first) within reach. */
    /**
     * v2.21.0 - the Valcorne follows a player holding Fourrage du Val (10 blocks), or the one who called it with the
     * herder's horn (48 blocks, 30 s), as the Overworld's cows follow wheat; it stops 2.5 blocks away and looks at them.
     */
    static final class TemptGoal extends Goal {
        private final BehemoonCreature m;
        private Player player;
        private int recalc;

        TemptGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private Player find() {
            long now = m.level().getGameTime();
            Player caller = m.calledBy != null && now < m.calledUntil ? m.level().getPlayerByUUID(m.calledBy) : null;
            if (caller != null && !caller.isSpectator() && caller.distanceToSqr(m) < 64.0 * 64.0) {
                return caller;
            }
            for (Player p : m.level().players()) {
                if (!p.isSpectator() && p.distanceToSqr(m) < 100.0 && tempts(m, p)) {
                    return p;
                }
            }
            return null;
        }

        @Override
        public boolean canUse() {
            if (m.fleeing || m.getTarget() != null || m.partner != null || m.isPassenger()) {
                return false;
            }
            player = find();
            if (player != null && m.busy() && m.clip().equals("prend-fourrage")) {
                return false; // eating what it was given
            }
            if (player != null && m.busy()) {
                // grazing, drinking, resting: it leaves that for the fodder (CI 2.21.0: a stag grazing 12 s let the player go)
                m.stopActions();
            }
            return player != null;
        }

        @Override
        public boolean canContinueToUse() {
            return player != null && player.isAlive() && !m.fleeing && m.getTarget() == null && m.partner == null && find() == player;
        }

        @Override
        public void start() {
            recalc = 0;
        }

        @Override
        public void tick() {
            m.getLookControl().setLookAt(player, 30.0F, m.getMaxHeadXRot());
            double d = m.distanceToSqr(player);
            if (d < 2.5 * 2.5) {
                m.getNavigation().stop();
                return;
            }
            if (--recalc <= 0) {
                recalc = 10;
                double speed = d > 12.0 * 12.0 ? m.runModifier() : m.walkModifier();
                if (!m.getNavigation().moveTo(player, speed)) {
                    // no path found (a big stag among fences and water): straight toward the player
                    m.getMoveControl().setWantedPosition(player.getX(), player.getY(), player.getZ(), speed);
                }
            }
        }

        @Override
        public void stop() {
            player = null;
            m.getNavigation().stop();
        }
    }

    static final class HerdGoal extends Goal {
        private final BehemoonCreature m;
        private BehemoonCreature lead;
        private Vec3 center;
        private long lastCall;

        HerdGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (m.busy() || m.fleeing || m.getTarget() != null || Math.floorMod(m.level().getGameTime() - m.getId(), 20L) >= 2) {
                return false;
            }
            List<BehemoonCreature> mates = mates(m, 32.0);
            if (mates.isEmpty()) {
                return false;
            }
            if (m.species().id.equals("valcorne_petit")) {
                lead = null;
                double best = Double.MAX_VALUE;
                for (BehemoonCreature a : mates) {
                    if (a.species().id.equals("valcorne_petit")) {
                        continue;
                    }
                    double d = a.distanceToSqr(m) * (a.species().id.equals("valcorne_femelle") ? 0.5 : 1.0);
                    if (d < best) {
                        best = d;
                        lead = a;
                    }
                }
                return lead != null && lead.distanceTo(m) > 6.0F;
            }
            Vec3 c = Vec3.ZERO;
            for (BehemoonCreature a : mates) {
                c = c.add(a.position());
            }
            center = c.scale(1.0 / mates.size());
            return center.distanceTo(m.position()) > 10.0;
        }

        @Override
        public void start() {
            long now = m.level().getGameTime();
            if (lead != null) {
                if (lead.distanceTo(m) > 12.0F && now - lastCall > 400) {
                    lastCall = now;
                    m.perform(0, m.yawTo(lead.position()), "cherche-adulte");
                }
                return;
            }
            if (center.distanceTo(m.position()) > 18.0 && now - lastCall > 600) {
                lastCall = now;
                m.perform(0, m.yawTo(center), "appel-troupeau");
            }
        }

        @Override
        public void tick() {
            if (m.busy()) {
                return;
            }
            if (lead != null) {
                if (m.getNavigation().isDone() || m.level().getGameTime() % 10 < 2) {
                    m.getNavigation().moveTo(lead, lead.distanceTo(m) > 10.0F ? m.runModifier() : m.walkModifier());
                }
            } else if (m.getNavigation().isDone()) {
                m.getNavigation().moveTo(center.x, center.y, center.z, m.walkModifier());
            }
        }

        @Override
        public boolean canContinueToUse() {
            if (m.fleeing || m.getTarget() != null) {
                return false;
            }
            if (lead != null) {
                return lead.isAlive() && lead.distanceTo(m) > 3.5F;
            }
            return m.busy() || (!m.getNavigation().isDone() && center.distanceTo(m.position()) > 5.0);
        }

        @Override
        public void stop() {
            m.getNavigation().stop();
            lead = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }

    // ------------------------------------------------------------------ Lynx

    /** traque -> elan -> bond -> reception toward a small creature (Plieur on a low branch, Picore-lune), now and then. */
    static final class HuntGoal extends Goal {
        private final BehemoonCreature m;
        private LivingEntity prey;
        private long next;
        private int phase;
        private long phaseEnd;
        private long leapAt;

        HuntGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            long now = m.level().getGameTime();
            if (now < next || m.busy() || m.getTarget() != null || m.fleeing) {
                return false;
            }
            if (next == 0) {
                next = now + 600 + m.getRandom().nextInt(1200);
                return false;
            }
            // v2.22.0 - the prey of the species file ("hunt": {"prey": [...]}); the Lynx: Plieurs and Picore-lunes
            JsonObject h = RegolithBrain.hunt(m);
            java.util.Set<String> preyIds = new java.util.HashSet<>();
            if (h != null && h.has("prey")) {
                h.getAsJsonArray("prey").forEach(e -> preyIds.add(e.getAsString()));
            } else {
                preyIds.add("plieur_de_cime");
                preyIds.add("picore_lune");
            }
            List<BehemoonCreature> list = m.level().getEntitiesOfClass(BehemoonCreature.class, m.getBoundingBox().inflate(16.0, 3.0, 16.0),
                    e -> e.isAlive() && preyIds.contains(e.baseSpecies().id));
            next = now + 1200 + m.getRandom().nextInt(2400);
            if (list.isEmpty()) {
                return false;
            }
            prey = list.get(m.getRandom().nextInt(list.size()));
            return m.hasLineOfSight(prey);
        }

        @Override
        public void start() {
            phase = 0;
            leapAt = 0;
            m.motion = m.species().has("traque") ? "traque" : null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && prey.isAlive() && phase < 4 && m.distanceTo(prey) < 22.0F && m.getTarget() == null && !m.fleeing;
        }

        @Override
        public void stop() {
            m.motion = null;
            prey = null;
            m.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            long now = m.level().getGameTime();
            double d = m.distanceTo(prey);
            switch (phase) {
                case 0 -> {
                    if (d > 5.0) {
                        if (m.getNavigation().isDone() || now % 10 < 2) {
                            m.getNavigation().moveTo(prey, m.modifierFor(0.6F));
                        }
                    } else {
                        m.motion = null;
                        m.perform(0, m.yawTo(prey.position()), "elan");
                        phase = 1;
                    }
                }
                case 1 -> {
                    JsonObject hc = RegolithBrain.hunt(m);
                    if (hc != null && hc.has("leap") && leapAt == 0 && !m.busy()) {
                        // v2.22.0 - the Loup des iles: its bond clip, the push at its take-off (0.49 s)
                        m.faceYaw(m.yawTo(prey.position()), 90.0F);
                        m.play(hc.get("leap").getAsString(), false);
                        leapAt = now + (long) (range(hc, "leap_at", 0.4F) * 20.0F);
                        return;
                    }
                    if (leapAt != 0 && now < leapAt) {
                        m.faceYaw(m.yawTo(prey.position()), 30.0F);
                        return;
                    }
                    if (leapAt != 0 || !m.busy()) {
                        boolean own = leapAt != 0;
                        leapAt = 0;
                        Vec3 to = prey.position().subtract(m.position());
                        double h = Math.sqrt(to.x * to.x + to.z * to.z);
                        m.faceYaw(m.yawTo(prey.position()), 90.0F);
                        m.setDeltaMovement(to.x / Math.max(1.0, h) * Math.min(0.9, h / 9.0), 0.42 + Math.max(0.0, to.y) * 0.12,
                                to.z / Math.max(1.0, h) * Math.min(0.9, h / 9.0));
                        if (!own) {
                            m.play("bond", false);
                        }
                        phase = 2;
                        phaseEnd = now + 14;
                    }
                }
                case 2 -> {
                    if (now >= phaseEnd && m.onGround()) {
                        if (d < 2.0) {
                            hit(m, prey, 1.0F);
                        }
                        m.perform(0, Float.NaN, "reception");
                        phase = 3;
                    }
                }
                default -> {
                    if (!m.busy()) {
                        phase = 4;
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ Dragon de jade

    /**
     * It tolerates the edge of its territory; closer, it turns and warns; after two warnings it fights. v2.21.1
     * (Alexandre: the hardest dimension, the beasts that can fight must be dangerous): one warning only, from 16
     * blocks; whoever comes within 12 after it, or within 6 at once, is attacked.
     */
    /**
     * v2.22.1 - the Vale is a peaceful land (its documentation, Alexandre 11/12): a beast that can fight attacks only if
     * it is struck (HurtByTargetGoal) or if a player lingers by it: within {@code near} blocks for {@code nearTicks}, or
     * within {@code close} blocks for {@code closeTicks}. It warns first (wakes up if it sleeps). Leaving resets it.
     */
    static final class LingerGoal extends Goal {
        private final BehemoonCreature m;
        private final double near, close;
        private final int nearTicks, closeTicks;
        private final String warn;
        private java.util.UUID who;
        private long insideSince, closeSince, lastWarn = -10000;

        LingerGoal(BehemoonCreature m, double near, double close, int nearTicks, int closeTicks, String warn) {
            this.m = m;
            this.near = near;
            this.close = close;
            this.nearTicks = nearTicks;
            this.closeTicks = closeTicks;
            this.warn = warn;
        }

        @Override
        public boolean canUse() {
            long now = m.level().getGameTime();
            if (m.getTarget() != null || m.airborne() || Math.floorMod(now - m.getId(), 10L) >= 2) {
                return false;
            }
            Player p = player(m, near + 4.0);
            if (p == null) {
                who = null;
                insideSince = 0;
                closeSince = 0;
                return false;
            }
            if (who == null || !who.equals(p.getUUID())) {
                who = p.getUUID();
                insideSince = 0;
                closeSince = 0;
            }
            float d = p.distanceTo(m);
            insideSince = d < near ? (insideSince == 0 ? now : insideSince) : 0;
            closeSince = d < close ? (closeSince == 0 ? now : closeSince) : 0;
            if (insideSince != 0 && now - insideSince > nearTicks || closeSince != 0 && now - closeSince > closeTicks) {
                m.setTarget(p); // it stayed too long: the beast defends its place
                insideSince = 0;
                closeSince = 0;
                return false;
            }
            if (!m.busy() && now - lastWarn > 300 && (insideSince != 0 || closeSince != 0) && m.species().has(warn)) {
                lastWarn = now;
                if (m.clip().equals("sommeil") && m.species().has("reveil")) {
                    m.perform(0, m.yawTo(p.position()), "reveil", "se-releve", warn);
                } else {
                    m.perform(0, m.yawTo(p.position()), warn);
                }
            }
            return false;
        }
    }

    static final class TerritoryGoal extends Goal {
        private final BehemoonCreature m;
        private int warnings;
        private long lastWarn;

        TerritoryGoal(BehemoonCreature m) {
            this.m = m;
        }

        @Override
        public boolean canUse() {
            return m.getTarget() == null && !m.airborne() && m.level().getGameTime() % 10 < 2 && player(m, 18.0) != null;
        }

        @Override
        public void start() {
            Player p = player(m, 18.0);
            long now = m.level().getGameTime();
            if (p == null) {
                return;
            }
            if (now - lastWarn > 600) {
                warnings = 0;
            }
            float d = p.distanceTo(m);
            if (d < 6.0F || warnings >= 1 && d < 12.0F && now - lastWarn > 40) {
                m.setTarget(p);
                return;
            }
            if (!m.busy() && now - lastWarn > 80 && d < 16.0F) {
                if (m.clip().equals("sommeil")) {
                    m.perform(0, m.yawTo(p.position()), "reveil", "se-releve", "avertissement");
                } else {
                    m.perform(0, m.yawTo(p.position()), "avertissement");
                }
                warnings++;
                lastWarn = now;
            }
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }
    }

    /**
     * Its two attacks from the sheet and Effets-et-evenements.json: the jade breath (cone of 12 blocks, half-angle 14
     * degrees, from 1.04 s to 2.76 s, a contact every 6 ticks) and the crystal wave (six columns from 4.38 to 16 blocks,
     * the direction locked at the start). Chases up to 40 blocks around its anchor (28 before v2.21.1), then goes back.
     */
    static final class DragonAttackGoal extends Goal {
        private static final float[][] ZONES = {
                {-0.3F, 4.38F, 2.25F, 0.8F, 1.78F}, {0.6F, 6.58F, 2.9F, 0.9F, 2.09F}, {-0.46F, 8.84F, 3.68F, 1.02F, 2.4F},
                {0.78F, 11.16F, 4.56F, 1.11F, 2.71F}, {-0.68F, 13.54F, 5.38F, 1.22F, 3.02F}, {0.2F, 16.0F, 6.2F, 1.32F, 3.33F}};
        private final BehemoonCreature m;
        private String attack = "";
        private long start;
        private float yaw;
        private int cooldown;
        private boolean crystalsNext;
        private final java.util.Set<Integer> hitZones = new java.util.HashSet<>();

        DragonAttackGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        /** v2.22.1 - the way out of its den, block by block, when what it chases is up in the open (BFS through the air). */
        private java.util.List<BlockPos> exit;
        private int exitIdx;
        private long exitAt;
        private boolean exiting;
        /** v2.23.0 - in the open, no way on foot to what it chases (CI: landed at its tunnel's mouth, it idled 15 blocks
         *  from its attacker): it flies there. */
        private boolean flyingTo;
        private long flyAt;
        private int noWay;

        @Override
        public boolean canUse() {
            LivingEntity t = m.getTarget();
            return t != null && t.isAlive() && (!m.airborne() || exiting || flyingTo) && !(t instanceof Player p && (p.isCreative() || p.isSpectator()));
        }

        private void endFlight() {
            if (flyingTo) {
                flyingTo = false;
                m.setAirborne(false);
                m.flying = false;
                m.motion = null;
                if (m.species().has("atterrit")) {
                    m.play("atterrit", false);
                }
            }
        }

        private boolean underground() {
            return !m.level().canSeeSky(BlockPos.containing(m.getX(), m.getY() + m.getBbHeight() + 0.5, m.getZ()));
        }

        /**
         * The shortest way through the air from the dragon to a place under the open sky (its den's mouth): 2 blocks of
         * clearance, at most 48 blocks around, 16 000 steps. Null if there is none.
         */
        private java.util.List<BlockPos> exitPath(ServerLevel level) {
            BlockPos start = m.blockPosition().above();
            java.util.Map<Long, Long> parent = new java.util.HashMap<>();
            java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
            parent.put(start.asLong(), Long.MIN_VALUE);
            queue.add(start);
            BlockPos found = null;
            while (!queue.isEmpty() && parent.size() < 16000) {
                BlockPos c = queue.poll();
                if (level.canSeeSky(c) && c.getY() > start.getY()) {
                    found = c;
                    break;
                }
                for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
                    BlockPos n = c.relative(dir);
                    if (parent.containsKey(n.asLong()) || n.distManhattan(start) > 48 || !level.isLoaded(n)) {
                        continue;
                    }
                    if (level.getBlockState(n).getCollisionShape(level, n).isEmpty() && level.getBlockState(n.above()).getCollisionShape(level, n.above()).isEmpty()
                            && level.getFluidState(n).isEmpty()) {
                        parent.put(n.asLong(), c.asLong());
                        queue.add(n);
                    }
                }
            }
            if (found == null) {
                return null;
            }
            java.util.LinkedList<BlockPos> path = new java.util.LinkedList<>();
            for (long k = found.asLong(); k != Long.MIN_VALUE; k = parent.get(k)) {
                path.addFirst(BlockPos.of(k));
            }
            // and a few blocks up into the open
            BlockPos top = path.getLast();
            path.add(top.above(2));
            java.util.List<BlockPos> thin = new java.util.ArrayList<>();
            for (int i = 0; i < path.size(); i++) {
                if (i % 2 == 1 || i == path.size() - 1) {
                    thin.add(path.get(i));
                }
            }
            return thin;
        }

        private void endExit() {
            if (exiting) {
                exiting = false;
                m.noPhysics = false;
                m.setAirborne(false);
                m.flying = false;
                m.motion = null;
            }
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity t = m.getTarget();
            if (!attack.isEmpty()) {
                return true;
            }
            return canUse() && t != null && (m.home == null || t.position().distanceTo(Vec3.atCenterOf(m.home)) < 40.0); // v2.21.1: 40 (28 before)
        }

        @Override
        public void start() {
            m.stopActions();
            attack = "";
            cooldown = 10;
        }

        @Override
        public void stop() {
            endExit();
            endFlight();
            noWay = 0;
            exit = null;
            m.setTarget(null);
            attack = "";
            if (m.home != null) {
                m.getNavigation().moveTo(m.home.getX() + 0.5, m.home.getY(), m.home.getZ() + 0.5, m.walkModifier());
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private Vec3 forward(float yaw) {
            float r = yaw * Mth.DEG_TO_RAD;
            return new Vec3(-Mth.sin(r), 0.0, Mth.cos(r));
        }

        @Override
        public void tick() {
            ServerLevel level = (ServerLevel) m.level();
            long now = level.getGameTime();
            LivingEntity t = m.getTarget();
            if (!attack.isEmpty()) {
                float time = (now - start) / 20.0F;
                if (attack.equals("souffle-vert")) {
                    breath(level, time, now);
                } else if (attack.equals("morsure")) {
                    bite(level, time, t);
                } else {
                    crystals(level, time);
                }
                if (!m.busy()) {
                    cooldown = attack.equals("morsure") ? 14 + m.getRandom().nextInt(16) : 40 + m.getRandom().nextInt(40);
                    attack = "";
                }
                return;
            }
            if (t == null) {
                return;
            }
            // v2.22.1 (Alexandre: struck from its den's mouth, it did not come up): out of the den by its tunnel, flying
            // (only when what it chases is out under the sky: one in the den with it, behind a root, is not a reason to leave)
            if (underground() && m.level().canSeeSky(t.blockPosition().above()) && (t.getY() > m.getY() + 3.0 || !m.hasLineOfSight(t)) && !m.busy()) {
                if (exit == null || now - exitAt > 200) {
                    exit = exitPath(level);
                    exitIdx = 0;
                    exitAt = now;
                }
                if (exit != null && exitIdx < exit.size()) {
                    exiting = true;
                    m.getNavigation().stop();
                    m.setAirborne(true);
                    m.flying = true;
                    m.noPhysics = true; // its 2.6 blocks brush the tunnel's sides: it does not get caught on them
                    m.motion = m.species().has("vol") ? "vol" : null;
                    Vec3 c = Vec3.atBottomCenterOf(exit.get(exitIdx));
                    m.steer(c, 5.0, 25.0F);
                    if (m.position().distanceTo(c) < 1.4) {
                        exitIdx++;
                    }
                    return;
                }
            }
            if (exiting && !underground()) {
                endExit();
                exit = null;
            }
            if (flyingTo) {
                // over the obstacle, it lands by its prey (its body's reach from it; it gives up the flight after 6 s)
                double h = new Vec3(t.getX() - m.getX(), 0.0, t.getZ() - m.getZ()).length();
                m.motion = m.species().has("vol") ? "vol" : null;
                m.steer(t.position().add(0.0, h > 6.0 ? 3.0 : 0.5, 0.0), 6.0, 20.0F);
                if (h < 4.0 + m.getBbWidth() * 0.5 || now - flyAt > 120) {
                    endFlight();
                    noWay = 0;
                }
                return;
            }
            if (cooldown > 0) {
                cooldown--;
            }
            double d = m.distanceTo(t);
            // v2.19.0: close up it bites (Alexandre), further it breathes or raises the crystals
            boolean biteOk = d < 5.0 && t.getY() - m.getY() < m.getBbHeight() + 1.0 && m.species().has("morsure");
            boolean breathOk = d < 11.0 && !biteOk;
            boolean crystalOk = d > 5.0 && d < 16.0;
            if (cooldown == 0 && (biteOk || breathOk || crystalOk) && m.hasLineOfSight(t)) {
                attack = biteOk ? "morsure" : crystalOk && (crystalsNext || !breathOk) ? "colonnes-cristal" : "souffle-vert";
                if (!attack.equals("morsure")) {
                    crystalsNext = !attack.equals("colonnes-cristal");
                }
                yaw = m.yawTo(t.position());
                start = now;
                hitZones.clear();
                // v2.23.0 (CI: only its first bite of a fight ever hurt - the flag was reset at time < 0.05 s, and the
                // first tick of an attack is already at 0.05 s): a new bite, a new contact
                bitten = false;
                m.getNavigation().stop();
                m.perform(0, yaw, attack);
                if (attack.equals("colonnes-cristal")) {
                    // six marks light up on the ground before the columns
                    for (float[] z : ZONES) {
                        Vec3 c = zone(z);
                        level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.35F, 1.0F, 0.75F), 1.6F),
                                c.x, c.y + 0.1, c.z, 12, z[3] * 0.5, 0.02, z[3] * 0.5, 0.0);
                    }
                }
                return;
            }
            if (d > 4.5 || !m.hasLineOfSight(t)) {
                if (m.getNavigation().isDone() || now % 20 < 2) {
                    boolean ok = m.getNavigation().moveTo(t, m.walkModifier() * 1.6);
                    var path = m.getNavigation().getPath();
                    noWay = ok && path != null && path.canReach() ? 0 : noWay + 1;
                }
                // no way on foot for 2 s, under the open sky, and far enough for a flight to bring it closer (CI: by a
                // player 4 blocks off on a root, it took off and landed again and again instead of biting): it flies there
                double flat = new Vec3(t.getX() - m.getX(), 0.0, t.getZ() - m.getZ()).length();
                if (noWay >= 2 && !underground() && !m.busy() && flat > 6.0 + m.getBbWidth() * 0.5) {
                    m.getNavigation().stop();
                    flyingTo = true;
                    flyAt = now;
                    m.setAirborne(true);
                    m.flying = true;
                    if (m.species().has("decolle")) {
                        m.play("decolle", false);
                    }
                }
            } else {
                m.getNavigation().stop();
                m.faceYaw(m.yawTo(t.position()), 6.0F);
            }
        }

        private Vec3 zone(float[] z) {
            Vec3 f = forward(yaw);
            Vec3 right = new Vec3(-f.z, 0.0, f.x);
            Vec3 c = m.position().add(f.scale(z[1])).add(right.scale(z[0]));
            double y = m.getY();
            BlockPos p = BlockPos.containing(c.x, y + 2, c.z);
            for (int i = 0; i < 6 && m.level().getBlockState(p.below()).isAir(); i++) {
                p = p.below();
            }
            return new Vec3(c.x, p.getY(), c.z);
        }

        private void breath(ServerLevel level, float time, long now) {
            if (time < 1.04F || time > 2.76F) {
                return;
            }
            // v2.19.0: from the mouth (bouche_fx) along the breath axis (axe_souffle_fx) of the clip, not from the body
            float[] local = m.species().fxAt("souffle-vert", time);
            Vec3 mouth;
            Vec3 f;
            if (local != null) {
                Vec3[] w = m.fxWorld(local, yaw);
                mouth = w[0];
                f = w[1];
            } else {
                f = forward(yaw);
                mouth = m.position().add(f.scale(m.getBbWidth() * 0.6 + 0.8)).add(0.0, m.getBbHeight() * 0.55, 0.0);
            }
            for (int i = 0; i < 8; i++) {
                double k = 0.3 + m.getRandom().nextDouble() * 11.5;
                double spread = k * 0.22;
                Vec3 p = mouth.add(f.scale(k)).add((m.getRandom().nextDouble() - 0.5) * spread, (m.getRandom().nextDouble() - 0.5) * spread,
                        (m.getRandom().nextDouble() - 0.5) * spread);
                Vec3 v = f.scale(0.25 + m.getRandom().nextDouble() * 0.2);
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 0, v.x, v.y, v.z, 1.0);
                level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.3F, 0.95F, 0.5F), 1.4F),
                        p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.0);
            }
            if ((now - start) % 6 != 0) {
                return;
            }
            double cos = Math.cos(Math.toRadians(14.0));
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(mouth, mouth).inflate(12.5), e -> e != m && e.isAlive())) {
                Vec3 to = e.getBoundingBox().getCenter().subtract(mouth);
                double len = to.length();
                if (len > 12.0 || len < 1.0E-3) {
                    continue;
                }
                double c = to.normalize().dot(f);
                if (c < cos - e.getBbWidth() / Math.max(2.0, len)) {
                    continue;
                }
                HitResult hr = level.clip(new ClipContext(mouth, e.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, m));
                if (hr.getType() == HitResult.Type.BLOCK) {
                    continue;
                }
                hit(m, e, 0.5F);
            }
        }

        /** The bite: the jaws close at 0.56 s on what is within reach of the mouth. */
        private boolean bitten;

        private void bite(ServerLevel level, float time, LivingEntity target) {
            if (bitten || time < 0.52F) {
                return;
            }
            bitten = true;
            float[] local = m.species().fxAt("morsure", 0.55F);
            Vec3 mouth = local != null ? m.fxWorld(local, yaw)[0] : m.position().add(forward(yaw).scale(3.5)).add(0, 1.8, 0);
            Vec3 f = forward(yaw);
            // v2.22.1 (Alexandre: the bite did no damage): whatever stands between its chest and its jaws, in a 50-degree
            // cone ahead, is bitten - not only what the jaws' tip touches (a player close in was behind the tip)
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(5.5, 3.0, 5.5), e -> e != m && e.isAlive())) {
                Vec3 to = e.position().subtract(m.position()).multiply(1, 0, 1);
                double ahead = to.length() < 0.01 ? 1.0 : to.normalize().dot(f);
                // it rears its head: what stands up to its height above its feet is in reach (CI: a player on a root
                // 3 blocks up was bitten at the air, again and again)
                double dy = e.getY() - m.getY();
                boolean inCone = to.length() < 5.5 + e.getBbWidth() * 0.5 && ahead > 0.64 && dy > -3.0 && dy < m.getBbHeight() + 1.0;
                if (inCone || e.getBoundingBox().inflate(1.0).contains(mouth) || e.getBoundingBox().getCenter().distanceTo(mouth) < 2.2) {
                    hit(m, e, 1.3F);
                    Vec3 push = e.position().subtract(m.position()).multiply(1, 0, 1).normalize();
                    e.push(push.x * 0.8, 0.3, push.z * 0.8);
                    e.hurtMarked = true;
                }
            }
        }

        private void crystals(ServerLevel level, float time) {
            for (int i = 0; i < ZONES.length; i++) {
                float[] z = ZONES[i];
                if (time < z[4] || hitZones.contains(i)) {
                    continue;
                }
                hitZones.add(i);
                Vec3 c = zone(z);
                level.sendParticles(ParticleTypes.END_ROD, c.x, c.y + z[2] * 0.5, c.z, 14, z[3] * 0.4, z[2] * 0.35, z[3] * 0.4, 0.02);
                level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,
                        net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK.defaultBlockState()), c.x, c.y + 0.2, c.z, 20, z[3] * 0.5, 0.1, z[3] * 0.5, 0.1);
                level.playSound(null, c.x, c.y, c.z, net.minecraft.sounds.SoundEvents.AMETHYST_CLUSTER_BREAK,
                        net.minecraft.sounds.SoundSource.HOSTILE, 1.2F, 0.7F + i * 0.06F);
                AABB box = new AABB(c.x - z[3], c.y, c.z - z[3], c.x + z[3], c.y + z[2], c.z + z[3]);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != m && e.isAlive())) {
                    hit(m, e, 1.2F);
                    e.push(0.0, 0.6, 0.0);
                    e.hurtMarked = true;
                }
            }
        }
    }

    // ------------------------------------------------------------------ flight (Dragon, Echassier)

    /**
     * Takes off, flies and lands. The Dragon now and then flies to another point of its territory from an open spot;
     * the Echassier flies low along the water when it flees (FleeGoal sets flightTarget). Clips: decolle, vol / plane
     * (Dragon) or vol-rase (Echassier), virage-gauche / virage-droite / virage, atterrit.
     */
    static final class FlightGoal extends Goal {
        private final BehemoonCreature m;
        private int phase;
        private long phaseStart;
        private Vec3 target;
        private long nextAuto;
        private int ticks;

        FlightGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private boolean dragon() {
            return m.baseSpecies().id.equals("dragon_de_jade");
        }

        @Override
        public boolean canUse() {
            if (m.flightTarget != null) {
                return m.onGround() || m.isInWater();
            }
            if (!dragon() || m.getTarget() != null || m.busy() || !m.onGround()) {
                return false;
            }
            long now = m.level().getGameTime();
            if (nextAuto == 0) {
                nextAuto = now + 2400 + m.getRandom().nextInt(3600);
            }
            if (now < nextAuto || night(m.level())) {
                return false;
            }
            nextAuto = now + 3600 + m.getRandom().nextInt(4800);
            // an open spot: sky above, room for the wings
            if (!m.level().canSeeSky(m.blockPosition().above(4)) || !roomy(m.blockPosition())) {
                return false;
            }
            Vec3 anchor = m.home != null ? Vec3.atBottomCenterOf(m.home) : m.position();
            for (int i = 0; i < 12; i++) {
                double a = m.getRandom().nextDouble() * Math.PI * 2.0;
                double r = 10.0 + m.getRandom().nextDouble() * 12.0;
                double x = anchor.x + Math.cos(a) * r;
                double z = anchor.z + Math.sin(a) * r;
                BlockPos g = BlockPos.containing(x, ground(m.level(), x, z), z);
                if (m.level().getFluidState(g.below()).isEmpty() && !leaves(m.level().getBlockState(g.below())) && roomy(g)) {
                    m.flightTarget = Vec3.atBottomCenterOf(g);
                    m.flightLow = false;
                    return true;
                }
            }
            return false;
        }

        private boolean roomy(BlockPos at) {
            int r = dragon() ? 2 : 1;
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, 0, -r), at.offset(r, dragon() ? 3 : 2, r))) {
                if (!m.level().getBlockState(p).getCollisionShape(m.level(), p).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public void start() {
            target = m.flightTarget;
            m.flightTarget = null;
            m.stopActions();
            m.getNavigation().stop();
            phase = 0;
            ticks = 0;
            phaseStart = m.level().getGameTime();
            m.flying = true;
            m.play("decolle", false);
            m.faceYaw(m.yawTo(target), 180.0F);
        }

        @Override
        public boolean canContinueToUse() {
            return phase < 3 && ticks < 700 && m.isAlive();
        }

        @Override
        public void stop() {
            m.setAirborne(false);
            m.flying = false;
            m.motion = null;
            target = null;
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
            double cruise = dragon() ? 9.0 : 2.5;
            double speed = dragon() ? 6.0 : 5.0;
            Vec3 flat = new Vec3(target.x - m.getX(), 0.0, target.z - m.getZ());
            double horizontal = flat.length();
            switch (phase) {
                case 0 -> {
                    // take-off: the push leaves the ground at 0.95 s (Dragon) / 0.6 s (Echassier)
                    float lift = dragon() ? 0.95F : 0.6F;
                    if (t >= lift) {
                        m.setAirborne(true);
                        Vec3 up = m.position().add(flat.normalize().scale(3.0)).add(0.0, dragon() ? 5.0 : 2.5, 0.0);
                        m.steer(up, speed * 0.6, 6.0F);
                    }
                    if (t >= s.duration("decolle")) {
                        phase = 1;
                        phaseStart = now;
                    }
                }
                case 1 -> {
                    double gy = Math.max(ground(m.level(), m.getX(), m.getZ()), ground(m.level(), m.getX() + flat.normalize().x * 4, m.getZ() + flat.normalize().z * 4));
                    Vec3 aim = new Vec3(target.x, gy + cruise, target.z);
                    if (m.horizontalCollision) {
                        aim = aim.add(0.0, 3.0, 0.0);
                    }
                    float before = m.getYRot();
                    m.steer(aim, speed, dragon() ? 3.0F : 5.0F);
                    float turn = Mth.wrapDegrees(m.yawTo(target) - before);
                    if (Math.abs(turn) > 35.0F && s.has("virage")) {
                        m.motion = "virage";
                    } else if (Math.abs(turn) > 35.0F && s.has("virage-gauche")) {
                        // Minecraft's yaw grows clockwise: a positive turn is to the right
                        m.motion = turn > 0 ? "virage-droite" : "virage-gauche";
                    } else if (dragon()) {
                        m.motion = m.getDeltaMovement().y < -0.02 || (t > 3.0F && m.getRandom().nextInt(200) == 0) ? "plane"
                                : m.motion != null && m.motion.equals("plane") && m.getDeltaMovement().y < 0.02 ? "plane" : "vol";
                    } else {
                        m.motion = "vol-rase";
                    }
                    if (horizontal < (dragon() ? 7.0 : 4.0)) {
                        phase = 2;
                        phaseStart = now;
                        m.motion = null;
                        m.play("atterrit", false);
                    }
                }
                case 2 -> {
                    float d = Math.max(0.5F, s.duration("atterrit") - (dragon() ? 1.0F : 0.7F));
                    double gy = ground(m.level(), target.x, target.z);
                    Vec3 aim = new Vec3(target.x, gy, target.z);
                    m.steer(aim, Math.max(1.0, aim.distanceTo(m.position()) / Math.max(0.2, d - t)), 4.0F);
                    if (m.onGround() || m.getY() <= gy + 0.05 || t >= d + 0.6F) {
                        m.setAirborne(false);
                        m.setDeltaMovement(Vec3.ZERO);
                        if (t >= s.duration("atterrit") || m.onGround()) {
                            phase = 3;
                        }
                    }
                }
                default -> {
                }
            }
        }
    }

    // ------------------------------------------------------------------ Plieur de cime

    /** perche -> planer toward a lower perch within gliding reach -> atterrissage; also when a player rushes onto its branch. */
    static final class GlideGoal extends Goal {
        private final BehemoonCreature m;
        private Vec3 to;
        private int ticks;

        GlideGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (m.busy() || !m.onGround() || !leaves(m.level().getBlockState(m.blockPosition().below()))) {
                return false;
            }
            Player p = player(m, 6.0);
            boolean scared = p != null && p.isSprinting();
            // v2.21.0 (Alexandre: tree to tree, gliding): every 8 s or so by day
            if (!scared && (night(m.level()) || m.getRandom().nextInt(160) != 0)) {
                return false;
            }
            Level l = m.level();
            // another tree's crown, 5 to 16 blocks away, lower or level
            for (int i = 0; i < 40; i++) {
                double a = m.getRandom().nextDouble() * Math.PI * 2.0;
                double r = 5.0 + m.getRandom().nextDouble() * 11.0;
                BlockPos c = BlockPos.containing(m.getX() + Math.cos(a) * r, m.getY() - m.getRandom().nextInt(10), m.getZ() + Math.sin(a) * r);
                for (int dy = 0; dy < 4; dy++) {
                    BlockPos q = c.above(dy);
                    BlockState below = l.getBlockState(q.below());
                    if ((leaves(below) || below.is(BehemoonBlocks.JADE_LOG.get())) && l.getBlockState(q).isAir() && l.getBlockState(q.above()).isAir()) {
                        Vec3 dest = Vec3.atBottomCenterOf(q);
                        Vec3 from = m.position().add(0.0, 0.5, 0.0);
                        if (l.clip(new ClipContext(from, dest.add(0.0, 0.5, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, m)).getType() == HitResult.Type.MISS) {
                            to = dest;
                            return true;
                        }
                    }
                }
            }
            // none in reach: a glide that falls short, to the ground near a trunk - it walks there and climbs up
            for (int i = 0; i < 12; i++) {
                double a = m.getRandom().nextDouble() * Math.PI * 2.0;
                double r = 5.0 + m.getRandom().nextDouble() * 9.0;
                int x = Mth.floor(m.getX() + Math.cos(a) * r), z = Mth.floor(m.getZ() + Math.sin(a) * r);
                int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos q = new BlockPos(x, y, z);
                if (y < m.getY() - 1 && l.getBlockState(q).isAir() && l.getFluidState(q.below()).isEmpty()) {
                    Vec3 dest = Vec3.atBottomCenterOf(q);
                    if (l.clip(new ClipContext(m.position().add(0.0, 0.5, 0.0), dest.add(0.0, 0.5, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, m)).getType() == HitResult.Type.MISS) {
                        to = dest;
                        return true;
                    }
                }
            }
            return false;
        }

        @Override
        public void start() {
            ticks = 0;
            m.getNavigation().stop();
            m.faceYaw(m.yawTo(to), 180.0F);
            m.setAirborne(true);
            m.motion = "planer";
            m.setDeltaMovement(m.getDeltaMovement().add(0.0, 0.15, 0.0));
        }

        @Override
        public boolean canContinueToUse() {
            return to != null && ticks < 200 && m.airborne();
        }

        @Override
        public void tick() {
            ticks++;
            if (to == null) {
                // landed during the previous tick: the goal ends at its next check
                return;
            }
            m.steer(to.add(0.0, 0.2, 0.0), 3.0, 8.0F);
            if (m.position().distanceTo(to) < 1.0 || (ticks > 10 && m.verticalCollision && m.getDeltaMovement().y <= 0.0)) {
                m.setAirborne(false);
                m.setDeltaMovement(Vec3.ZERO);
                m.perform(0, Float.NaN, "atterrissage");
                to = null;
            }
        }

        @Override
        public void stop() {
            if (m.airborne()) {
                m.setAirborne(false);
            }
            m.motion = null;
            to = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }

    /** On the ground, the Plieur goes back up: to the nearest jade trunk, up its bark, onto the canopy. */
    static final class ClimbGoal extends Goal {
        private final BehemoonCreature m;
        private BlockPos log;
        private int ticks;

        ClimbGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            Level l = m.level();
            if (m.busy() || m.airborne() || !m.onGround() || leaves(l.getBlockState(m.blockPosition().below()))
                    || m.getRandom().nextInt(40) != 0) {
                return false;
            }
            log = near(m, 14, p -> l.getBlockState(p).is(BehemoonBlocks.JADE_LOG.get()) && l.getBlockState(p.below()).isSolidRender(l, p.below())
                    && !l.getBlockState(p.below()).is(BehemoonBlocks.JADE_LOG.get()));
            return log != null;
        }

        @Override
        public void start() {
            ticks = 0;
            m.getNavigation().moveTo(log.getX() + 0.5, log.getY(), log.getZ() + 0.5, m.walkModifier());
        }

        @Override
        public boolean canContinueToUse() {
            return log != null && ticks < 400 && !leaves(m.level().getBlockState(m.blockPosition().below())) && !m.airborne();
        }

        @Override
        public void tick() {
            ticks++;
            if (log == null) {
                return;
            }
            Vec3 c = Vec3.atBottomCenterOf(log);
            if (m.position().multiply(1, 0, 1).distanceTo(c.multiply(1, 0, 1)) < 1.6) {
                m.getMoveControl().setWantedPosition(c.x, m.getY() + 1.0, c.z, m.walkModifier());
                if (m.verticalCollision && !m.onGround()) {
                    // under the canopy: onto the leaves next to the trunk
                    Level l = m.level();
                    BlockPos top = near(l, m.blockPosition().above(2), 4, p -> leaves(l.getBlockState(p.below())) && l.getBlockState(p).isAir() && l.getBlockState(p.above()).isAir());
                    if (top != null) {
                        m.teleportTo(top.getX() + 0.5, top.getY(), top.getZ() + 0.5);
                        log = null;
                    }
                }
            } else if (m.getNavigation().isDone()) {
                m.getNavigation().moveTo(c.x, c.y, c.z, m.walkModifier());
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }

    // ------------------------------------------------------------------ Oriflamme du Val

    /**
     * Floats 6 to 15 blocks above the meadows with its group: flotte when still, derive when it moves; rises (ascension)
     * when hit or when a player comes too close; now and then a dispersion, whose seeds come down.
     */
    static final class HoverGoal extends Goal {
        private final BehemoonCreature m;
        private Vec3 to;
        private int still;
        private long nextDispersion;

        HoverGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE));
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

        @Override
        public void tick() {
            Level l = m.level();
            long now = l.getGameTime();
            if (!m.isNoGravity()) {
                m.setNoGravity(true);
            }
            Player p = player(m, 4.0);
            if (p != null && now > m.riseUntil + 40) {
                m.riseUntil = now + 50;
            }
            if (now < m.riseUntil) {
                m.motion = "ascension";
                double top = ground(l, m.getX(), m.getZ()) + 15.0;
                m.steer(new Vec3(m.getX(), Math.min(top, m.getY() + 3.0), m.getZ()), 1.6, 4.0F);
                to = null;
                return;
            }
            if (m.motion != null && m.motion.equals("ascension")) {
                m.motion = null;
            }
            if (m.clip().equals("dispersion")) {
                float t = m.clipTime();
                if (t > 0.8F && t < 2.4F && l instanceof ServerLevel sl && now % 3 == 0) {
                    sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, m.getX(), m.getY() + 0.3, m.getZ(), 3, 0.4, 0.2, 0.4, 0.0);
                }
            }
            if (m.busy()) {
                m.setDeltaMovement(m.getDeltaMovement().scale(0.9));
                return;
            }
            if (nextDispersion == 0) {
                nextDispersion = now + 600 + m.getRandom().nextInt(1800);
            }
            if (now > nextDispersion && !night(l)) {
                nextDispersion = now + 1200 + m.getRandom().nextInt(2400);
                m.perform(0, Float.NaN, "dispersion");
                return;
            }
            double gy = ground(l, m.getX(), m.getZ());
            if (to == null) {
                if (still > 0) {
                    still--;
                    m.motion = null;
                    // holds its height in the air: a slow bob toward 6-15 blocks above the ground
                    double y = Mth.clamp(m.getY(), gy + 6.0, gy + 15.0);
                    m.steer(new Vec3(m.getX(), y, m.getZ()), 0.3, 2.0F);
                    return;
                }
                Vec3 center = m.position();
                List<BehemoonCreature> group = mates(m, 16.0);
                if (!group.isEmpty()) {
                    Vec3 c = Vec3.ZERO;
                    for (BehemoonCreature o : group) {
                        c = c.add(o.position());
                    }
                    center = c.scale(1.0 / group.size()).lerp(m.position(), 0.5);
                }
                double a = m.getRandom().nextDouble() * Math.PI * 2.0;
                double r = 3.0 + m.getRandom().nextDouble() * 8.0;
                double x = center.x + Math.cos(a) * r;
                double z = center.z + Math.sin(a) * r;
                double g = ground(l, x, z);
                to = new Vec3(x, g + 6.0 + m.getRandom().nextDouble() * (night(l) ? 3.0 : 9.0), z);
            }
            m.motion = "derive";
            m.steer(to, 0.5, 2.0F);
            if (m.position().distanceTo(to) < 0.8 || m.horizontalCollision) {
                to = null;
                still = 60 + m.getRandom().nextInt(140);
            }
        }
    }

    // ------------------------------------------------------------------ fish schools

    /** Schools: the lowest id of the group leads (and wanders); the others keep near it, a little apart. */
    static final class SchoolGoal extends Goal {
        private final BehemoonCreature m;
        private BehemoonCreature lead;

        SchoolGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        static BehemoonCreature leaderOf(BehemoonCreature m) {
            BehemoonCreature best = m;
            for (BehemoonCreature o : mates(m, 10.0)) {
                if (o.getId() < best.getId() && o.isInWater()) {
                    best = o;
                }
            }
            return best;
        }

        static boolean leads(BehemoonCreature m) {
            return leaderOf(m) == m;
        }

        @Override
        public boolean canUse() {
            if (!m.isInWater() || m.fleeing || m.busy() || Math.floorMod(m.level().getGameTime() - m.getId(), 10L) >= 2) {
                return false;
            }
            lead = leaderOf(m);
            return lead != m && lead.distanceTo(m) > 2.5F;
        }

        @Override
        public void tick() {
            if (m.level().getGameTime() % 10 < 2) {
                Vec3 offset = new Vec3((m.getId() % 5 - 2) * 0.7, (m.getId() % 3 - 1) * 0.4, ((m.getId() / 5) % 5 - 2) * 0.7);
                Vec3 p = lead.position().add(offset);
                m.getNavigation().moveTo(p.x, p.y, p.z, lead.distanceTo(m) > 6.0F ? m.runModifier() : m.walkModifier());
            }
        }

        @Override
        public boolean canContinueToUse() {
            return lead != null && lead.isAlive() && m.isInWater() && !m.fleeing && lead.distanceTo(m) > 1.8F;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }
}
