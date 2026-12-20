package dev.behemothmoon.val;

import dev.behemothmoon.network.BMNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * v2.33.0 - the Val's musicians (ChatGPT's lot "musiciens", Integration/ValConcert.java and 01-SYNCHRONISATION.md):
 * one trade, three instruments (the lyre, the pan flute, the drum: the outfit of the Sélénien), three looks each. At a
 * work round a musician opens a concert at his stool: the free musicians within 16 blocks, one per instrument, come to
 * their places (the lyre sits on the stool, the others stand 1.32 blocks on either side, all facing the way the stool
 * faces), tune ("accord"), get ready 36 ticks before the first note, play "Les rives d'Ilun" once or twice (14.4 s a
 * round, the three parts from the same tick), and bow together. No concert starts within 16 blocks of a playing
 * phonograph (a player's choice first), an alarm stops it. The players listening within 16 blocks get Regeneration I
 * (Alexandre: "petit bonus").
 */
public final class ValMusic {

    public enum Part {
        LYRE, FLUTE, TAMBOUR;

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final int PREPARE = 36, PLAY = 288, BOW = 48, TUNE = 72;
    /** Gesture kinds sent to the clients (ValGestureFx): tuning, getting ready, playing (looped), bowing. */
    public static final int ACCORD = 20, PREPARER = 21, JOUER = 22, SALUER = 23;

    /** The instrument of a musician: his outfit (plain the lyre, scarf the flute, finery the drum). */
    public static Part part(ValLife.Look look) {
        return Part.values()[look.outfit()];
    }

    private static final class Concert {
        final BlockPos stool;
        final float yaw;
        final long first;
        final int rounds;
        final Map<Villager, Vec3> players = new HashMap<>();
        int sent = -1;

        Concert(BlockPos stool, float yaw, long first, int rounds) {
            this.stool = stool;
            this.yaw = yaw;
            this.first = first;
            this.rounds = rounds;
        }

        long end() {
            return first + (long) PLAY * rounds;
        }
    }

    private static final Map<Villager, Concert> IN = new WeakHashMap<>();
    private static final Map<Villager, Integer> STAGE = new WeakHashMap<>();

    static boolean busy(Villager v) {
        return IN.containsKey(v);
    }

    /** v2.34.0 - a concert is held at this stool (whoever sits on it gets up). */
    static boolean uses(BlockPos stool) {
        for (Concert c : IN.values()) {
            if (c.stool.equals(stool)) {
                return true;
            }
        }
        return false;
    }

    static void tick(Villager v, ServerLevel level, long now, boolean round) {
        Concert c = IN.get(v);
        if (c == null) {
            if (round) {
                open(v, level, now);
            }
            return;
        }
        var b = v.getBrain();
        boolean danger = v.hurtTime > 0 || b.isActive(Activity.PANIC) || v.isSleeping() || !v.isAlive();
        if (danger || now > c.end() + BOW + 2 || !(level.getBlockEntity(c.stool) instanceof ValInnBlocks.Piece)) {
            close(c, level, danger);
            return;
        }
        Vec3 spot = c.players.get(v);
        b.eraseMemory(MemoryModuleType.WALK_TARGET);
        b.setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(BlockPos.containing(spot.add(Vec3.directionFromRotation(0, c.yaw).scale(4)))));
        double dx = spot.x - v.getX(), dz = spot.z - v.getZ(), d = Math.sqrt(dx * dx + dz * dz);
        int stage;
        if (now < c.first - PREPARE) {
            if (d > 0.4 && now < c.first - PREPARE - 8) {
                if (v.getNavigation().isDone()) {
                    v.getNavigation().moveTo(spot.x, spot.y, spot.z, 0.5);
                }
                STAGE.put(v, 0);
                return;
            }
            stage = ACCORD;
        } else if (now < c.first) {
            stage = PREPARER;
        } else if (now < c.end()) {
            stage = JOUER;
        } else {
            stage = SALUER;
        }
        v.getNavigation().stop();
        v.setPos(v.getX() + dx * 0.4, v.getY(), v.getZ() + dz * 0.4);
        v.setDeltaMovement(0, v.getDeltaMovement().y, 0);
        v.setYRot(c.yaw);
        v.setYBodyRot(c.yaw);
        v.setYHeadRot(c.yaw);
        Integer was = STAGE.put(v, stage);
        if (was == null || was != stage) {
            long start = switch (stage) {
                case PREPARER -> c.first - PREPARE;
                case JOUER -> c.first;
                case SALUER -> c.end();
                default -> now;
            };
            int ticks = switch (stage) {
                case PREPARER -> PREPARE;
                case JOUER -> PLAY * c.rounds;
                case SALUER -> BOW;
                default -> (int) Math.max(1, c.first - PREPARE - now) + TUNE;
            };
            BMNetwork.valGesture(v, stage, start, ticks, c.yaw);
        }
        // the listeners
        if (stage == JOUER && now % 40 == 0 && c.players.keySet().iterator().next() == v) {
            for (ServerPlayer p : level.getPlayers(p -> p.distanceToSqr(c.stool.getX() + 0.5, c.stool.getY(), c.stool.getZ() + 0.5) < 256 && !p.isSpectator())) {
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, true));
                dev.behemothmoon.advancement.ModTriggers.award(p, "concert");
            }
        }
    }

    /** A concert at his stool, with the free musicians around (one per instrument). */
    private static void open(Villager v, ServerLevel level, long now) {
        GlobalPos site = v.getBrain().getMemory(MemoryModuleType.JOB_SITE).orElse(null);
        ValLife.Look look = ValCitizens.look(v);
        if (site == null || look == null || site.dimension() != level.dimension() || !(level.getBlockEntity(site.pos()) instanceof ValInnBlocks.Piece)) {
            return;
        }
        BlockPos stool = site.pos();
        for (BlockPos p : BlockPos.betweenClosed(stool.offset(-16, -4, -16), stool.offset(16, 4, 16))) {
            if (level.getBlockEntity(p) instanceof PhonoEntite ph && ph.lecteur().etat().lecture()) {
                return; // a record plays: the player's choice first
            }
        }
        for (Concert other : IN.values()) {
            if (other.stool.distSqr(stool) < 24 * 24) {
                return;
            }
        }
        Direction face = ValInnBlocks.face(level.getBlockState(stool));
        float yaw = face.toYRot();
        Map<Part, Villager> band = new HashMap<>();
        band.put(part(look), v);
        for (Villager o : level.getEntitiesOfClass(Villager.class, new net.minecraft.world.phys.AABB(stool).inflate(16),
                o -> o != v && ValCitizens.job(o) == ValBrain.Job.MUSICIEN && ValCitizens.look(o) != null && !IN.containsKey(o) && !o.isSleeping() && !o.isBaby())) {
            band.putIfAbsent(part(ValCitizens.look(o)), o);
        }
        Concert c = new Concert(stool.immutable(), yaw, now + 80 + PREPARE, band.size() == 3 ? 2 : 1);
        Vec3 centre = new Vec3(stool.getX() + 0.5, stool.getY(), stool.getZ() + 0.5);
        Vec3 side = new Vec3(-face.getStepZ(), 0, face.getStepX());
        List<Vec3> standing = new ArrayList<>(List.of(centre.add(side.scale(1.32)), centre.add(side.scale(-1.32))));
        for (var e : band.entrySet()) {
            Vec3 spot = e.getKey() == Part.LYRE ? centre : standing.remove(0);
            if (e.getKey() != Part.LYRE && band.get(Part.LYRE) == null && standing.size() == 1) {
                spot = centre; // no lyre: the first of the others takes the middle (standing at the stool)
            }
            c.players.put(e.getValue(), spot);
            IN.put(e.getValue(), c);
            e.getValue().getNavigation().moveTo(spot.x, spot.y, spot.z, 0.5);
        }
    }

    private static void close(Concert c, ServerLevel level, boolean cut) {
        for (Villager m : c.players.keySet()) {
            IN.remove(m);
            STAGE.remove(m);
            BMNetwork.valGesture(m, 0, 0, 0, 0);
        }
    }

    private ValMusic() {
    }
}
