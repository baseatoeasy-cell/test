package dev.thievestides.entity.ai;

import dev.thievestides.entity.Seafarer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;
import java.util.function.BooleanSupplier;

/** Firearm: get in range, take aim, fire, then reload before the next shot. */
public class GunAttackGoal extends Goal {
    private final PathfinderMob mob;
    private final Seafarer crew;
    private final double speed;
    private final float range;
    private final int aimTicks;
    private final int reloadTicks;
    private final BooleanSupplier enabled;
    private int aim;
    private int reload;
    private int seeTime;

    public GunAttackGoal(PathfinderMob mob, double speed, float range, int aimTicks, int reloadTicks, BooleanSupplier enabled) {
        this.mob = mob;
        this.crew = (Seafarer) mob;
        this.speed = speed;
        this.range = range;
        this.aimTicks = aimTicks;
        this.reloadTicks = reloadTicks;
        this.enabled = enabled;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive() && enabled.getAsBoolean();
    }

    @Override
    public void start() {
        mob.setAggressive(true);
        aim = 0;
    }

    @Override
    public void stop() {
        crew.setAiming(false);
        mob.setAggressive(false);
        mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null) return;
        double d2 = mob.distanceToSqr(target);
        boolean see = mob.getSensing().hasLineOfSight(target);
        seeTime = see ? seeTime + 1 : 0;
        if (!mob.isPassenger()) {
            if (d2 > range * range * 0.75 || seeTime < 5) mob.getNavigation().moveTo(target, speed);
            else mob.getNavigation().stop();
        }
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (reload > 0) {
            if (reload == reloadTicks - 9) crew.playAnim(Seafarer.RELOAD);
            reload--;
            crew.setAiming(false);
            return;
        }
        if (see && d2 <= range * range) {
            mob.lookAt(target, 30.0F, 30.0F);
            crew.setAiming(true);
            if (++aim >= aimTicks) {
                crew.fireGun(target);
                crew.playAnim(Seafarer.SHOOT);
                aim = 0;
                reload = reloadTicks;
            }
        } else {
            aim = Math.max(0, aim - 1);
            if (aim == 0) crew.setAiming(false);
        }
    }
}
