package dev.behemoon.pirates.entity.ai;

import dev.behemoon.pirates.entity.PirateEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** When the raid is over (time out or pockets full), raiders run back to where they landed. */
public class RaidFleeGoal extends Goal {
    private final PirateEntity pirate;
    private int repath;

    public RaidFleeGoal(PirateEntity pirate) {
        this.pirate = pirate;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    private boolean active() {
        BlockPos landing = pirate.getLanding();
        return pirate.isRaider() && pirate.isFleeing() && landing != null && !pirate.blockPosition().closerThan(landing, 3.0);
    }

    @Override
    public boolean canUse() {
        return active();
    }

    @Override
    public boolean canContinueToUse() {
        return active();
    }

    @Override
    public void start() {
        repath = 0;
        path();
    }

    @Override
    public void tick() {
        if (++repath >= 30 || pirate.getNavigation().isDone()) {
            repath = 0;
            path();
        }
    }

    private void path() {
        BlockPos l = pirate.getLanding();
        if (l != null) pirate.getNavigation().moveTo(l.getX() + 0.5, l.getY(), l.getZ() + 0.5, 1.25);
    }
}
