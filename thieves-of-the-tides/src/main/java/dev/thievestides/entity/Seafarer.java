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
