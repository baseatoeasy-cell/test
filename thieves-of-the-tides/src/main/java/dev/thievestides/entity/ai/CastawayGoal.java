package dev.thievestides.entity.ai;

import dev.thievestides.ship.Faction;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * Overboard (their ship sank, or they fell): sailors swim to the nearest ship of their own side and climb her boarding
 * ladder back aboard; merchants (faction null here) swim for the nearest dry land instead.
 */
public class CastawayGoal extends Goal {
    private final PathfinderMob mob;
    @Nullable private final Faction side;
    @Nullable private ShipEntity ship;
    @Nullable private Vec3 goal;
    private int rethink;
    /** Ticks spent hauling himself up at the edge of a bank (then he is put on it). */
    private int hoist;

    public CastawayGoal(PathfinderMob mob, @Nullable Faction side) {
        this.mob = mob;
        this.side = side;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return mob.isInWater() && !mob.isPassenger() && mob.tickCount % 5 == 0 && think();
    }

    @Override
    public boolean canContinueToUse() {
        return mob.isInWater() && !mob.isPassenger() && goal != null;
    }

    @Override
    public void stop() {
        ship = null;
        goal = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    private boolean think() {
        ship = null;
        goal = null;
        // a quay, a landing or a bank close by (a harbour): get out there, unless one's own ship is nearer
        Vec3 bank = bank(14);
        double bankDist = bank == null ? Double.MAX_VALUE : bank.distanceToSqr(mob.position());
        if (side != null) {
            double best = Math.min(96 * 96, bankDist);
            for (ShipEntity s : mob.level().getEntitiesOfClass(ShipEntity.class, mob.getBoundingBox().inflate(96))) {
                if (s.cls.faction != side || s.sinkingTicks() > 0) continue;
                Vec3 g = s.nearestGangway(mob.position());
                double d = g == null ? Double.MAX_VALUE : g.distanceToSqr(mob.position());
                if (d < best) {
                    best = d;
                    ship = s;
                    goal = g;
                }
            }
        }
        if (goal == null) goal = bank;
        if (goal == null) goal = shore();      // no ship of ours around (or a merchant): the nearest dry land
        return goal != null;
    }

    /**
     * The nearest place to climb out within r blocks, around his own height (not the sea level: a harbour may lie
     * anywhere): a solid block with room for two above, beside the water, at most two and a half blocks above him.
     */
    @Nullable
    private Vec3 bank(int r) {
        var level = mob.level();
        BlockPos at = mob.blockPosition();
        Vec3 best = null;
        double bestScore = Double.MAX_VALUE;
        BlockPos.MutableBlockPos g = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double flat = dx * dx + dz * dz;
                if (flat > r * r || flat >= bestScore) continue;
                for (int dy = -1; dy <= 2; dy++) {
                    g.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz);
                    if (!level.hasChunkAt(g) || level.getFluidState(g).is(FluidTags.WATER)) continue;
                    var shape = level.getBlockState(g).getCollisionShape(level, g);
                    if (shape.isEmpty() || shape.max(net.minecraft.core.Direction.Axis.Y) < 0.5) continue;
                    BlockPos up = g.above(), up2 = g.above(2);
                    if (!level.getBlockState(up).getCollisionShape(level, up).isEmpty() || level.getFluidState(up).is(FluidTags.WATER)
                            || !level.getBlockState(up2).getCollisionShape(level, up2).isEmpty()) continue;
                    if (!besideWater(g)) continue;
                    double top = g.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
                    double score = flat + 4.0 * Math.max(0.0, top - mob.getY() - 1.0);
                    if (score < bestScore) {
                        bestScore = score;
                        best = new Vec3(g.getX() + 0.5, top, g.getZ() + 0.5);
                    }
                }
            }
        }
        return best;
    }

    private boolean besideWater(BlockPos g) {
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            for (int dy = -1; dy <= 0; dy++) {
                if (mob.level().getFluidState(g.relative(d).above(dy)).is(FluidTags.WATER)) return true;
            }
        }
        return false;
    }

    /** The nearest dry ground at sea level within 40 blocks (a few rings, cheap). */
    @Nullable
    private Vec3 shore() {
        int sea = mob.level().getSeaLevel();
        BlockPos at = mob.blockPosition();
        for (int r = 4; r <= 40; r += 4) {
            for (int a = 0; a < 32; a++) {
                double t = a * Math.PI * 2 / 32;
                BlockPos p = new BlockPos(at.getX() + (int) Math.round(Math.cos(t) * r), sea, at.getZ() + (int) Math.round(Math.sin(t) * r));
                if (!mob.level().hasChunkAt(p)) continue;
                for (int dy = -1; dy <= 2; dy++) {
                    BlockPos g = p.above(dy);
                    if (mob.level().getBlockState(g).isSolid() && !mob.level().getFluidState(g).is(FluidTags.WATER)
                            && mob.level().getBlockState(g.above()).isAir() && mob.level().getBlockState(g.above(2)).isAir()) {
                        return Vec3.atBottomCenterOf(g.above());
                    }
                }
            }
        }
        return null;
    }

    private int climbing;

    @Override
    public void tick() {
        if (climbing == 0 && ++rethink % 40 == 0) think();
        if (goal == null) return;
        if (ship != null && ship.isAlive()) {
            Vec3 g = ship.nearestGangway(mob.position());
            if (g != null) goal = g;
            double dist = goal.subtract(mob.position()).horizontalDistanceSqr();
            if (ship.isAnchored()) {
                // at anchor: he swims to her boarding ladder and climbs it, rung by rung, up to her deck
                if (dist < 1.5 * 1.5 || climbing > 0 || dist < 3.0 * 3.0 && mob.horizontalCollision) {
                    climbing++;
                    Vec3 h = new Vec3(goal.x - mob.getX(), 0, goal.z - mob.getZ());
                    Vec3 v = h.lengthSqr() > 0.04 ? h.normalize().scale(0.1) : Vec3.ZERO;
                    mob.getNavigation().stop();
                    mob.setDeltaMovement(v.x, 0.2, v.z);
                    mob.fallDistance = 0.0F;
                    if (mob.getY() >= goal.y - 0.4 || climbing > 90) {
                        climbing = 0;
                        if (ship.takeAboard(mob)) goal = null;
                    }
                    return;
                }
            } else if ((dist < 3.2 * 3.2 || dist < 6.0 * 6.0 && mob.horizontalCollision) && ship.takeAboard(mob)) {
                // under sail: at the ladder, or against the hull close to it (the hull bulges out below the gangway)
                goal = null;
                return;
            }
        }
        // Swim like a player does (2 blocks a second, head out of the water), whatever the pathfinder thinks
        mob.getNavigation().stop();
        Vec3 d = goal.subtract(mob.position());
        if (ship == null && d.horizontalDistance() < 1.7 && d.y < 2.6) {
            // at the edge of the bank: he hauls himself up (and, should the kick not do it, gets there anyway)
            Vec3 h = new Vec3(d.x, 0, d.z);
            Vec3 v = h.lengthSqr() > 1.0E-4 ? h.normalize().scale(0.18) : Vec3.ZERO;
            mob.setDeltaMovement(v.x, 0.42, v.z);
            if (++hoist > 10) {
                mob.moveTo(goal.x, goal.y, goal.z, mob.getYRot(), mob.getXRot());
                mob.setDeltaMovement(Vec3.ZERO);
                hoist = 0;
                goal = null;
            }
            return;
        }
        hoist = 0;
        Vec3 h = new Vec3(d.x, 0, d.z);
        double up = mob.isEyeInFluid(FluidTags.WATER) ? 0.07 : Math.min(mob.getDeltaMovement().y, 0.02);
        if (h.lengthSqr() > 1.0E-4) {
            Vec3 v = h.normalize().scale(0.11);
            if (mob.horizontalCollision) up = 0.2;   // the bank or a step: climb out
            mob.setDeltaMovement(v.x, up, v.z);
            float yaw = (float) (net.minecraft.util.Mth.atan2(v.z, v.x) * net.minecraft.util.Mth.RAD_TO_DEG) - 90.0F;
            mob.setYRot(yaw);
            mob.yBodyRot = yaw;
            mob.yHeadRot = yaw;
        } else {
            mob.setDeltaMovement(mob.getDeltaMovement().x, up, mob.getDeltaMovement().z);
        }
    }
}
