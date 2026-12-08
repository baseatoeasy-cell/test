package dev.behemothmoon.creature;

import dev.behemothmoon.block.MoonVineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v2.21.0 - the Papillon des voutes (delivery "Faune des grottes", IA/Reglages.json): it lives on the hanging vines of
 * the Vale's caves. Perched head up on a vine (perche), it sips at a flowering tip (butinage: a Paillette de voute may
 * fall on a ledge under it, see FaunaGoods), then takes off (envol), flies with uneven beats (vol) to another free
 * vine within 3.2 blocks - never straight back to the last one -, brakes (approche) and lands (pose: the legs grip at
 * tick 7, the wings fold). The perch is reserved before it flies and checked again before it lands; the way there must
 * be clear. A player running nearby, a hit or a lost vine: fuite, to another free vine farther away. The server moves
 * it; the clips do not carry it.
 */
final class MothGoal extends Goal {

    private enum State { SEEK, PERCHED, TAKEOFF, FLY, APPROACH, LAND, FLEE }

    /** Reserved perches: vine block + side -> the entity holding it. */
    private static final Map<Long, Integer> RESERVED = new ConcurrentHashMap<>();

    private static final float HOP = 3.2F;
    private static final double CLING = 0.12;

    private final BehemoonCreature m;
    private State state = State.SEEK;
    private BlockPos vine;
    private Direction side;
    private BlockPos last;
    private long key = Long.MIN_VALUE;
    private int ticks;
    private int next;
    private Vec3 from;
    private boolean fleeing;

    MothGoal(BehemoonCreature m) {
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

    @Override
    public void start() {
        m.setAirborne(true);
        state = State.SEEK;
        ticks = 0;
    }

    @Override
    public void stop() {
        release();
    }

    // ---------------------------------------------------------------- perches

    static boolean isVine(BlockState s) {
        return s.getBlock() instanceof MoonVineBlock;
    }

    private static long keyOf(BlockPos vine, Direction side) {
        return vine.asLong() * 4 + side.get2DDataValue();
    }

    private Vec3 spot(BlockPos vine, Direction side) {
        // the thorax a little out of the vine's stem, on the free side, half way down the block
        return Vec3.atCenterOf(vine).add(side.getStepX() * CLING, -0.1, side.getStepZ() * CLING);
    }

    private boolean free(Level l, BlockPos vine, Direction side) {
        Integer who = RESERVED.get(keyOf(vine, side));
        if (who != null && who != m.getId() && l.getEntity(who) instanceof BehemoonCreature o && o.isAlive()) {
            return false;
        }
        BlockPos out = vine.relative(side);
        return isVine(l.getBlockState(vine)) && l.getBlockState(out).getCollisionShape(l, out).isEmpty();
    }

    /** A flowering vine: its glowing tip within two blocks under the perch. */
    static boolean flowering(Level l, BlockPos vine) {
        for (int k = 0; k <= 2; k++) {
            BlockState s = l.getBlockState(vine.below(k));
            if (!isVine(s)) {
                return false;
            }
            if (s.getValue(MoonVineBlock.TIP)) {
                return true;
            }
        }
        return false;
    }

    /** The best free perch within reach (away from a threat if any), with a clear way to it. */
    private boolean choose(float reach, Vec3 threat) {
        Level l = m.level();
        BlockPos at = m.blockPosition();
        int r = (int) Math.ceil(reach);
        List<Object[]> found = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, -r, -r), at.offset(r, r, r))) {
            if (!isVine(l.getBlockState(p)) || p.equals(vine) || p.equals(last)) {
                continue;
            }
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (!free(l, p, d)) {
                    continue;
                }
                Vec3 s = spot(p, d);
                double dist = s.distanceTo(m.position());
                if (dist > reach || dist < (threat != null ? 3.0 : 1.0)) {
                    continue;
                }
                Vec3 approach = s.add(d.getStepX() * 0.7, 0.15, d.getStepZ() * 0.7);
                if (l.clip(new ClipContext(m.position().add(0, 0.1, 0), approach, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, m)).getType() != HitResult.Type.MISS) {
                    continue;
                }
                double score = (flowering(l, p) ? 2.0 : 0.0) + m.getRandom().nextDouble();
                if (threat != null) {
                    score += s.distanceTo(threat) * 0.5;
                }
                found.add(new Object[]{p.immutable(), d, score});
            }
        }
        if (found.isEmpty()) {
            return false;
        }
        found.sort((a, b) -> Double.compare((double) b[2], (double) a[2]));
        release();
        vine = (BlockPos) found.get(0)[0];
        side = (Direction) found.get(0)[1];
        key = keyOf(vine, side);
        RESERVED.put(key, m.getId());
        return true;
    }

    private void release() {
        if (key != Long.MIN_VALUE) {
            RESERVED.remove(key, m.getId());
            key = Long.MIN_VALUE;
        }
    }

    // ---------------------------------------------------------------- dangers

    private Vec3 danger() {
        long now = m.level().getGameTime();
        if (now - m.lastAlarm < 40 && m.threat != null) {
            return m.threat;
        }
        Player p = CreatureBrain.player(m, 6.0);
        if (p != null && p.isSprinting()) {
            return p.position();
        }
        return null;
    }

    // ---------------------------------------------------------------- the day of a moth

    @Override
    public void tick() {
        ticks++;
        Level l = m.level();
        m.setAirborne(true);
        Vec3 threat = danger();
        if (threat != null && state != State.FLEE && state != State.TAKEOFF && !fleeing) {
            flee(threat);
            return;
        }
        switch (state) {
            case SEEK -> {
                if (ticks > 40) {
                    fleeing = false;
                }
                m.motion = "papillon.vol";
                m.setBodyPitch(0.0F);
                hover();
                if (ticks % 10 == 0 && (choose(HOP * 2.5F, null) || choose(12.0F, null))) {
                    go(State.FLY);
                }
            }
            case PERCHED -> {
                hold();
                if (vine == null || !isVine(l.getBlockState(vine))) {
                    // its vine is gone: off again
                    flee(m.position().add(0, -1, 0));
                    return;
                }
                if (ticks >= next && !m.busy()) {
                    if (flowering(l, vine) && m.getRandom().nextInt(5) < 2) {
                        m.play("papillon.butinage", false);
                        next = ticks + 32 + 60 + m.getRandom().nextInt(140);
                    } else {
                        BlockPos was = vine;
                        if (choose(HOP, null)) {
                            last = was;
                            m.play("papillon.envol", false);
                            from = m.position();
                            go(State.TAKEOFF);
                        } else {
                            next = ticks + 100 + m.getRandom().nextInt(200);
                        }
                    }
                }
            }
            case TAKEOFF -> {
                // the legs push off the vine, the wings open: out and a little up, the body levels
                m.setBodyPitch(-90.0F + Math.min(90.0F, ticks * 6.0F));
                Vec3 old = last == null ? m.position() : Vec3.atCenterOf(last);
                Vec3 away = m.position().subtract(old).multiply(1, 0, 1);
                away = away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize();
                m.setDeltaMovement(away.scale(0.03).add(0, 0.015, 0));
                if (ticks >= 16) {
                    go(State.FLY);
                }
            }
            case FLY -> {
                m.motion = "papillon.vol";
                m.setBodyPitch(0.0F);
                if (vine == null || !free(l, vine, side)) {
                    if (!choose(fleeing ? 10.0F : HOP * 2.0F, fleeing ? m.threat : null)) {
                        go(State.SEEK);
                        return;
                    }
                }
                Vec3 approach = spot(vine, side).add(side.getStepX() * 0.7, 0.15, side.getStepZ() * 0.7);
                // uneven beats: a small wavering around the line
                double wob = Math.sin((ticks + m.getId()) * 0.45) * 0.25;
                Vec3 to = approach.add(0, wob * 0.5, 0);
                m.steer(to, fleeing ? 3.0 : 1.6, 14.0F);
                if (m.position().distanceTo(approach) < 0.35) {
                    m.motion = null;
                    m.play("papillon.approche", false);
                    from = m.position();
                    go(State.APPROACH);
                } else if (ticks > 200) {
                    go(State.SEEK);
                }
            }
            case APPROACH -> {
                // brakes, the six legs reach out: the last stretch to the vine, the body rising head up
                if (!free(l, vine, side)) {
                    go(State.FLY);
                    return;
                }
                float k = Math.min(1.0F, ticks / 13.0F);
                Vec3 s = spot(vine, side);
                m.setPos(from.lerp(s.add(side.getStepX() * 0.15, 0, side.getStepZ() * 0.15), k));
                m.setDeltaMovement(Vec3.ZERO);
                faceVine();
                m.setBodyPitch(-60.0F * k);
                if (ticks >= 13) {
                    m.play("papillon.pose", false);
                    from = m.position();
                    go(State.LAND);
                }
            }
            case LAND -> {
                // contact at tick 7, then the wings fold (pose, 0.9 s)
                Vec3 s = spot(vine, side);
                float k = Math.min(1.0F, ticks / 7.0F);
                m.setPos(from.lerp(s, k));
                m.setDeltaMovement(Vec3.ZERO);
                faceVine();
                m.setBodyPitch(-60.0F - 30.0F * k);
                if (ticks >= 18) {
                    fleeing = false;
                    next = 60 + m.getRandom().nextInt(160);
                    go(State.PERCHED);
                    ticks = 0;
                }
            }
            case FLEE -> {
                m.setBodyPitch(Math.min(0.0F, m.bodyPitch() + 15.0F));
                Vec3 away = m.position().subtract(m.threat == null ? m.position() : m.threat);
                away = away.lengthSqr() < 1.0E-4 ? new Vec3(0, 0.3, 0) : away.normalize();
                m.setDeltaMovement(away.scale(0.12).add(0, 0.03, 0));
                if (ticks >= 16) {
                    go(State.FLY);
                }
            }
        }
    }

    private Vec3 vineCentre() {
        return vine == null ? m.position() : Vec3.atCenterOf(vine);
    }

    private void faceVine() {
        if (side != null) {
            m.faceYaw(m.yawTo(m.position().subtract(side.getStepX(), 0, side.getStepZ())), 30.0F);
        }
    }

    /** Clinging: no drift, head up, facing the vine. */
    private void hold() {
        m.setDeltaMovement(Vec3.ZERO);
        if (vine != null && side != null) {
            Vec3 s = spot(vine, side);
            if (m.position().distanceToSqr(s) > 0.0025) {
                m.setPos(s);
            }
            faceVine();
        }
        m.setBodyPitch(-90.0F);
        m.motion = null;
    }

    /** Lost, no perch in sight: drifts slowly about, under the ceiling. */
    private void hover() {
        double a = (ticks + m.getId() * 7) * 0.04;
        Vec3 drift = new Vec3(Math.cos(a), Math.sin(a * 0.7) * 0.3, Math.sin(a)).scale(0.05);
        m.setDeltaMovement(m.getDeltaMovement().lerp(drift, 0.1));
        Vec3 v = m.getDeltaMovement();
        if (v.horizontalDistanceSqr() > 1.0E-4) {
            m.faceYaw((float) (Math.atan2(v.z, v.x) * (180.0 / Math.PI)) - 90.0F, 10.0F);
        }
    }

    private void flee(Vec3 threat) {
        m.threat = threat;
        fleeing = true;
        m.stopActions();
        BlockPos was = vine;
        boolean found = choose(10.0F, threat);
        last = was;
        m.play("papillon.fuite", false);
        go(found ? State.FLEE : State.SEEK);
        if (!found) {
            state = State.FLEE; // off the vine anyway, then it looks around
            vine = null;
        }
    }

    private void go(State s) {
        state = s;
        ticks = 0;
    }

    /** For the test captures: the perched papillons. */
    boolean perched() {
        return state == State.PERCHED;
    }
}
