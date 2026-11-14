package dev.thievestides.entity.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * Hurt and out of the fight: the sailor goes to a free bed or hammock nearby (the berths in the hold), lies down and
 * heals, and gets up when he is well again or the moment he is attacked.
 */
public class RestGoal extends Goal {
    private final PathfinderMob mob;
    @Nullable private BlockPos bed;
    private int ticks;

    public RestGoal(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    private boolean hurt() {
        return mob.getHealth() < mob.getMaxHealth() * 0.75F;
    }

    @Override
    public boolean canUse() {
        if (mob.tickCount % 40 != 0 || !hurt() || mob.getTarget() != null || mob.isPassenger() || mob.isInWater()) return false;
        bed = findBed();
        return bed != null;
    }

    @Override
    public boolean canContinueToUse() {
        return bed != null && mob.getTarget() == null && mob.hurtTime == 0 && mob.getHealth() < mob.getMaxHealth() && ticks < 20 * 120
                && free(bed, mob.level().getBlockState(bed));
    }

    @Override
    public void start() {
        ticks = 0;
        mob.getNavigation().moveTo(bed.getX() + 0.5, bed.getY(), bed.getZ() + 0.5, 0.8);
    }

    @Override
    public void stop() {
        if (mob.isSleeping()) mob.stopSleeping();
        bed = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ticks++;
        if (mob.isSleeping()) {
            if (ticks % 20 == 0) mob.heal(1.0F);
            mob.getNavigation().stop();
            return;
        }
        if (mob.blockPosition().closerThan(bed, 1.8)) {
            mob.getNavigation().stop();
            mob.startSleeping(bed);
        } else if (ticks % 20 == 0) {
            mob.getNavigation().moveTo(bed.getX() + 0.5, bed.getY(), bed.getZ() + 0.5, 0.8);
        }
    }

    private boolean free(BlockPos pos, BlockState state) {
        if (mob.isSleeping() && mob.getSleepingPos().map(pos::equals).orElse(false)) return true;
        return state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD && !state.getValue(BedBlock.OCCUPIED);
    }

    @Nullable
    private BlockPos findBed() {
        BlockPos at = mob.blockPosition();
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-16, -5, -16), at.offset(16, 5, 16))) {
            BlockState s = mob.level().getBlockState(p);
            if (s.getBlock() instanceof BedBlock && free(p, s)) {
                double d = p.distSqr(at);
                if (d < bd) {
                    bd = d;
                    best = p.immutable();
                }
            }
        }
        return best;
    }
}
