package dev.thievestides.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** Shared behaviour of every pirate, Navy man and merchant: look variant, combat animations, aiming, rum. */
public interface Seafarer {
    int SLASH_R = 1, SLASH_L = 2, OVERHEAD = 3, THRUST = 4, SPIN = 5, LUNGE = 6, SHOOT = 7, RELOAD = 8, DRINK = 9, RALLY = 10;
    /** Captain's double cut, and the two-handed blows of the great saber. */
    int FLOURISH = 11, CLEAVE = 12, SWEEP = 13;
    int EVENT_BASE = 70;

    static int duration(int anim) {
        return switch (anim) {
            case SLASH_R, SLASH_L, LUNGE -> 12;
            case OVERHEAD -> 14;
            case THRUST -> 11;
            case SPIN, CLEAVE -> 18;
            case FLOURISH, SWEEP -> 16;
            case SHOOT -> 8;
            case RELOAD -> 34;
            case DRINK -> 36;
            case RALLY -> 30;
            default -> 10;
        };
    }

    /** Tick of the animation at which a blow lands. */
    static int hitTick(int anim) {
        return switch (anim) {
            case OVERHEAD -> 7;
            case SPIN -> 9;
            case CLEAVE -> 10;
            case SWEEP -> 8;
            case LUNGE -> 6;
            default -> 5;
        };
    }

    /** Second blow of a combo animation, or -1. */
    static int secondHitTick(int anim) {
        return anim == FLOURISH ? 10 : -1;
    }

    /** Musicians of Tortuga's cabaret: 0 none, 1 at the piano, 2 the fiddle, 3 the lute. */
    int ROLE_PIANO = 1, ROLE_FIDDLE = 2, ROLE_LUTE = 3;

    default int role() {
        return 0;
    }

    CrewState crew();

    int getVariant();

    boolean isAiming();

    void setAiming(boolean aiming);

    /** Still has a bottle on the belt. */
    boolean hasRum();

    default void useRum() {}

    /** A target worth swinging or shooting at: alive, present, visible, hurtable, not a creative/spectator player. */
    static boolean worthFighting(net.minecraft.world.entity.LivingEntity t) {
        if (t == null || t.isRemoved() || !t.isAlive() || t.isDeadOrDying() || t.getHealth() <= 0.0F) return false;
        if (t.isInvisible() || t.isInvulnerable() || !t.isPickable()) return false;
        return !(t instanceof net.minecraft.world.entity.player.Player p) || !p.isCreative() && !p.isSpectator();
    }

    /**
     * In a brawl, fight whoever is closest instead of staying locked on one foe while others cut you down: every
     * second or so (not instantly), switch to a visible enemy clearly closer than the current one, or to one who is
     * hitting you while your own foe keeps his distance.
     */
    static void retargetNearest(Mob self, java.util.function.Predicate<LivingEntity> enemy) {
        LivingEntity cur = self.getTarget();
        if (cur == null || self.tickCount % 20 != (self.getId() % 20) || self.getRandom().nextInt(3) == 0) return;
        double curScore = score(self, cur);
        LivingEntity best = null;
        double bestScore = curScore - 1.5;
        for (LivingEntity e : self.level().getEntitiesOfClass(LivingEntity.class, self.getBoundingBox().inflate(14.0),
                e -> e != self && e != cur && worthFighting(e) && enemy.test(e))) {
            double s = score(self, e);
            if (s < bestScore && self.getSensing().hasLineOfSight(e)) {
                bestScore = s;
                best = e;
            }
        }
        if (best != null) self.setTarget(best);
    }

    /** Distance, counted shorter for someone who hit us in the last 3 seconds. */
    private static double score(Mob self, LivingEntity e) {
        double d = Math.sqrt(self.distanceToSqr(e));
        if (e == self.getLastHurtByMob() && self.tickCount - self.getLastHurtByMobTimestamp() < 60) d -= 2.5;
        return d;
    }

    /** A creature this side's blows cannot hurt (protected by another mod): ignored for a minute. */
    static void markUntouchable(Mob self, LivingEntity t) {
        t.getPersistentData().putLong(untouchableKey(self), self.level().getGameTime() + 1200L);
    }

    static boolean untouchable(Mob self, @org.jetbrains.annotations.Nullable LivingEntity t) {
        return t != null && t.getPersistentData().getLong(untouchableKey(self)) > self.level().getGameTime();
    }

    private static String untouchableKey(Mob self) {
        return self instanceof PirateEntity ? "thieves_tides_untouchable_pirate" : "thieves_tides_untouchable_crown";
    }

    default void playAnim(int anim) {
        Mob self = (Mob) this;
        self.level().broadcastEntityEvent(self, (byte) (EVENT_BASE + anim));
    }

    /** Weapon put away: nothing to fight right now. */
    default boolean isSheathed() {
        Mob self = (Mob) this;
        return !self.isAggressive() && !isAiming() && crew().anim == 0;
    }

    /** Picks the next melee move. */
    default int chooseAttack(int[] moves, int count, LivingEntity target) {
        return moves[count % moves.length];
    }

    default void strike(int anim, LivingEntity target) {
        ((Mob) this).doHurtTarget(target);
    }

    default void fireGun(LivingEntity target) {}
}
