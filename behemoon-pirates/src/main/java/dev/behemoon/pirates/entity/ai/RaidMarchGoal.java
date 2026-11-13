package dev.behemoon.pirates.entity.ai;

import dev.behemoon.pirates.entity.PirateEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Raiders walk from the beach to the place they are raiding. */
public class RaidMarchGoal extends Goal {
    private final PirateEntity pirate;
    private int repath;

    public RaidMarchGoal(PirateEntity pirate) {
        this.pirate = pirate;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    private boolean active() {
        BlockPos target = pirate.getRaidTarget();
        return pirate.isRaider() && !pirate.isFleeing() && pirate.getTarget() == null && target != null
                && !pirate.blockPosition().closerThan(target, 6.0);
    }

    @Override
    public boolean canUse() {
        return active() && pirate.getRandom().nextInt(10) == 0;
    }

    @Override
    public boolean canContinueToUse() {
        return active() && !pirate.getNavigation().isDone();
    }

    @Override
    public void start() {
        repath = 0;
        path();
    }

    @Override
    public void tick() {
        if (++repath >= 40) {
            repath = 0;
            path();
        }
    }

    private void path() {
        BlockPos t = pirate.getRaidTarget();
        if (t != null) pirate.getNavigation().moveTo(t.getX() + 0.5, t.getY(), t.getZ() + 0.5, 1.0);
    }
}
