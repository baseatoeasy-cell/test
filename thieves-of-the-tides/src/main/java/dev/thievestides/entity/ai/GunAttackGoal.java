package dev.thievestides.entity.ai;

import dev.thievestides.entity.Seafarer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.function.BooleanSupplier;

/**
 * Firearm: get in range, take aim, fire, then reload before the next shot. Never fires at a dead or hidden target.
 * With keepDistance, a shooter caught too close steps back to shoot again (a few times, then holds its ground).
 */
public class GunAttackGoal extends Goal {
    private final PathfinderMob mob;
    private final Seafarer crew;
    private final double speed;
    private final float range;
    private final int aimTicks;
    private final int reloadTicks;
    private final BooleanSupplier enabled;
    private float keepDistance;
    private int aim;
    private int reload;
    private int seeTime;
    private int retreats;
    private int retreatTimer;
    private LivingEntity lastTarget;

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

    /** Steps back when the target comes closer than this (0 = never). */
    public GunAttackGoal keepDistance(float blocks) {
        this.keepDistance = blocks;
        return this;
    }

    private static boolean valid(LivingEntity target) {
        return Seafarer.worthFighting(target);
    }

    @Override
    public boolean canUse() {
        return valid(mob.getTarget()) && enabled.getAsBoolean();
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
        lastTarget = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    private boolean clearShot(LivingEntity target) {
        Vec3 look = mob.getViewVector(1.0F);
        Vec3 from = mob.getEyePosition().add(0, -0.3, 0).add(look.x * 0.4, 0, look.z * 0.4);
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.6, 0);
        var hit = mob.level().clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, mob));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (!valid(target)) {
            crew.setAiming(false);
            aim = 0;
            return;
        }
        if (target != lastTarget) {
            lastTarget = target;
            aim = 0;
        }
        if (mob.tickCount % 600 == 0) retreats = 0;
        double d2 = mob.distanceToSqr(target);
        // a clear line from the muzzle (lower than the eyes, so a rail or a crate in front counts) to the target
        boolean see = mob.getSensing().hasLineOfSight(target) && clearShot(target);
        seeTime = see ? seeTime + 1 : 0;
        if (!mob.isPassenger()) {
            if (retreatTimer > 0) {
                retreatTimer--;
            } else if (keepDistance > 0 && d2 < keepDistance * keepDistance && retreats < 3) {
                Vec3 away = DefaultRandomPos.getPosAway(mob, 8, 4, target.position());
                if (away != null) {
                    mob.getNavigation().moveTo(away.x, away.y, away.z, speed * 1.2);
                    retreatTimer = 30;
                    retreats++;
                }
            } else if (d2 > range * range * 0.7 || seeTime < 5) {
                mob.getNavigation().moveTo(target, speed);
            } else {
                mob.getNavigation().stop();
            }
        }
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (reload > 0) {
            if (reload == reloadTicks - 9) crew.playAnim(Seafarer.RELOAD);
            reload--;
            crew.setAiming(false);
            return;
        }
        if (see && d2 <= range * range && retreatTimer <= 10) {
            mob.lookAt(target, 30.0F, 30.0F);
            crew.setAiming(true);
            if (++aim >= aimTicks) {
                aim = 0;
                if (valid(target) && mob.getSensing().hasLineOfSight(target) && clearShot(target)) {
                    crew.fireGun(target);
                    crew.playAnim(Seafarer.SHOOT);
                    reload = reloadTicks;
                }
            }
        } else {
            aim = Math.max(0, aim - 2);
            if (aim == 0) crew.setAiming(false);
        }
    }
}
