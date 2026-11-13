package dev.thievestides.entity.ai;

import dev.thievestides.entity.Seafarer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

import java.util.function.BooleanSupplier;

/** Melee with wind-up: the animation starts first and the blow lands a few ticks later, so it can be dodged. */
public class SaberAttackGoal extends MeleeAttackGoal {
    private final PathfinderMob owner;
    private final Seafarer crew;
    private final int interval;
    private final BooleanSupplier enabled;
    private final int[] moves;
    private int cooldown;
    private int hitDelay = -1;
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
        return enabled.getAsBoolean() && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return enabled.getAsBoolean() && super.canContinueToUse();
    }

    @Override
    public void stop() {
        super.stop();
        hitDelay = -1;
    }

    @Override
    public void tick() {
        super.tick();
        if (cooldown > 0) cooldown--;
        if (hitDelay >= 0 && hitDelay-- == 0) {
            LivingEntity target = owner.getTarget();
            if (target != null && target.isAlive() && owner.distanceToSqr(target) <= getAttackReachSqr(target) * 1.5 + 1.0) {
                crew.strike(hitAnim, target);
            }
        }
    }

    @Override
    protected void checkAndPerformAttack(LivingEntity target, double distSqr) {
        if (cooldown <= 0 && hitDelay < 0 && distSqr <= getAttackReachSqr(target)) {
            hitAnim = crew.chooseAttack(moves, count++, target);
            crew.playAnim(hitAnim);
            hitDelay = Seafarer.hitTick(hitAnim);
            cooldown = interval;
        }
    }

    @Override
    protected double getAttackReachSqr(LivingEntity target) {
        float w = owner.getBbWidth() * 2.0F;
        return w * w + target.getBbWidth() + 1.6;
    }
}
