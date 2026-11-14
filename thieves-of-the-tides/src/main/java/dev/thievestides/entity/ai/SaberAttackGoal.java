package dev.thievestides.entity.ai;

import dev.thievestides.entity.Seafarer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.phys.Vec3;

import java.util.function.BooleanSupplier;

/**
 * Melee with a short wind-up: the animation starts, the blow lands a few ticks later (it can be dodged by stepping back),
 * then the next attack can start right after the recovery. Thrusts and lunges carry the fighter forward.
 * interval = ticks between the starts of two attacks (a zombie attacks every 20 ticks).
 */
public class SaberAttackGoal extends MeleeAttackGoal {
    private final PathfinderMob owner;
    private final Seafarer crew;
    private final int interval;
    private final BooleanSupplier enabled;
    private final int[] moves;
    private int cooldown;
    private int animTick = -1;
    private int hitAnim;
    private int count;

    public SaberAttackGoal(PathfinderMob mob, double speed, int interval, BooleanSupplier enabled, int... moves) {
        super(mob, speed, false);
        this.owner = mob;
        this.crew = (Seafarer) mob;
        this.interval = interval;
        this.enabled = enabled;
        this.moves = moves;
    }

    @Override
    public boolean canUse() {
        return enabled.getAsBoolean() && Seafarer.worthFighting(owner.getTarget()) && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return enabled.getAsBoolean() && Seafarer.worthFighting(owner.getTarget()) && !Seafarer.untouchable(owner, owner.getTarget()) && super.canContinueToUse();
    }

    @Override
    public void start() {
        super.start();
        cooldown = 4;
    }

    @Override
    public void stop() {
        super.stop();
        animTick = -1;
    }

    private int stuck;
    private int wasted;

    @Override
    public void tick() {
        super.tick();
        if (cooldown > 0) cooldown--;
        // a foe out of reach (in the sea below the rail, behind a wall): give up instead of piling up against the side
        LivingEntity foe = owner.getTarget();
        if (foe != null && owner.getNavigation().isDone() && owner.distanceToSqr(foe) > 3.5 * 3.5) {
            if (++stuck > 60) {
                owner.setTarget(null);
                stuck = 0;
                return;
            }
        } else {
            stuck = 0;
        }
        if (animTick < 0) return;
        animTick++;
        LivingEntity target = owner.getTarget();
        if (!Seafarer.worthFighting(target)) {
            animTick = -1;
            return;
        }
        owner.getLookControl().setLookAt(target, 60.0F, 30.0F);
        int hit = Seafarer.hitTick(hitAnim), hit2 = Seafarer.secondHitTick(hitAnim);
        if (animTick == hit - 1 && (hitAnim == Seafarer.THRUST || hitAnim == Seafarer.LUNGE || hitAnim == Seafarer.CLEAVE)) {
            Vec3 d = target.position().subtract(owner.position()).multiply(1, 0, 1);
            if (d.lengthSqr() > 1.0E-4) owner.setDeltaMovement(owner.getDeltaMovement().add(d.normalize().scale(hitAnim == Seafarer.LUNGE ? 0.45 : 0.28)));
        }
        if (animTick == hit || animTick == hit2) {
            if (owner.distanceToSqr(target) <= reach(target) * 1.6 + 1.5) {
                float before = target.getHealth();
                int hurt = target.hurtTime;
                crew.strike(hitAnim, target);
                // Blows that never land (another mod protects that creature, e.g. the truce of a Behemoth Moon):
                // after three, leave it alone for a minute instead of swinging at it forever.
                if (target.getHealth() >= before && target.hurtTime == hurt && target.isAlive()) {
                    if (++wasted >= 3) {
                        Seafarer.markUntouchable(owner, target);
                        owner.setTarget(null);
                        wasted = 0;
                        animTick = -1;
                        return;
                    }
                } else {
                    wasted = 0;
                }
            }
        }
        if (animTick >= Seafarer.duration(hitAnim)) animTick = -1;
    }

    @Override
    protected void checkAndPerformAttack(LivingEntity target, double distSqr) {
        if (!Seafarer.worthFighting(target)) return;
        if (cooldown <= 0 && animTick < 0 && distSqr <= reach(target)) {
            hitAnim = crew.chooseAttack(moves, count++, target);
            crew.playAnim(hitAnim);
            animTick = 0;
            cooldown = Math.max(interval, Seafarer.duration(hitAnim) + 2);
        }
    }

    private double reach(LivingEntity target) {
        float w = owner.getBbWidth() * 2.0F;
        return w * w + target.getBbWidth() + 2.2;
    }

    @Override
    protected double getAttackReachSqr(LivingEntity target) {
        return reach(target);
    }
}
