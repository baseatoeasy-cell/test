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
        return mob.isInWater() && !mob.isPassenger() && mob.tickCount % 10 == 0 && think();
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
            double best = 56 * 56;
            for (ShipEntity s : mob.level().getEntitiesOfClass(ShipEntity.class, mob.getBoundingBox().inflate(56))) {
                if (s.cls.faction != side || s.sinkingTicks() > 0) continue;
                Vec3 g = s.nearestGangway(mob.position());
                double d = g == null ? Double.MAX_VALUE : g.distanceToSqr(mob.position());
                if (d < best) {
                    best = d;
                    ship = s;
                    goal = g;
                }
            }
        } else {
            goal = shore();
        }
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
            if (goal.subtract(mob.position()).horizontalDistanceSqr() < 2.4 * 2.4 && ship.takeAboard(mob)) {
                goal = null;
                return;
            }
        }
        Vec3 d = goal.subtract(mob.position());
        Vec3 h = new Vec3(d.x, 0, d.z);
        if (h.lengthSqr() > 1.0E-4) {
            mob.setDeltaMovement(mob.getDeltaMovement().add(h.normalize().scale(0.035)));
            mob.getLookControl().setLookAt(goal.x, mob.getEyeY(), goal.z);
        }
        if (mob.getRandom().nextFloat() < 0.8F) mob.getJumpControl().jump();   // keep the head above water
    }
}
