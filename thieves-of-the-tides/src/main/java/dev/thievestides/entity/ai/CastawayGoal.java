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
        if (side != null) {
            double best = 96 * 96;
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
        if (goal == null) goal = shore();      // no ship of ours around (or a merchant): the nearest dry land
        return goal != null;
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

    @Override
    public void tick() {
        if (++rethink % 40 == 0) think();
        if (goal == null) return;
        if (ship != null && ship.isAlive()) {
            Vec3 g = ship.nearestGangway(mob.position());
            if (g != null) goal = g;
            double dist = goal.subtract(mob.position()).horizontalDistanceSqr();
            // at the ladder, or against the hull close to it (the hull bulges out below the gangway)
            if ((dist < 3.2 * 3.2 || dist < 6.0 * 6.0 && mob.horizontalCollision) && ship.takeAboard(mob)) {
                goal = null;
                return;
            }
        }
        // Swim like a player does (2 blocks a second, head out of the water), whatever the pathfinder thinks
        mob.getNavigation().stop();
        Vec3 d = goal.subtract(mob.position());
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
