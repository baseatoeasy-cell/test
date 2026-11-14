package dev.thievestides.client;

import dev.thievestides.entity.Seafarer;
import net.minecraft.util.Mth;

/**
 * Keyframed sword moves of the crews. A pose is
 * {rightArm x, y, z, leftArm x, y, z, body yaw, body pitch (lean), rightLeg x, leftLeg x} (radians, arm yaw relative to the body).
 * For two-handed moves the left arm values are an offset from the right arm (second hand on the grip).
 * Each move: guard -> wind-up -> fast cut (lands at Seafarer.hitTick) -> follow-through -> back to guard.
 */
public final class MeleeMoves {
    private MeleeMoves() {}

    /** One-handed guard: saber forward and up, off hand out for balance, right foot forward. */
    public static final float[] GUARD_1H = {-0.95F, -0.2F, 0.12F, -0.35F, 0.0F, -0.35F, -0.2F, 0.05F, -0.3F, 0.25F};
    /** Two-handed guard: hilt at the waist, blade raised in front. */
    public static final float[] GUARD_2H = {-0.85F, -0.35F, 0.0F, 0.0F, 0.75F, -0.15F, -0.3F, 0.08F, -0.35F, 0.3F};

    private record Key(float t, float[] v) {}

    private static Key k(float t, float... v) {
        return new Key(t, v);
    }

    private static float hit(int anim) {
        return (float) Seafarer.hitTick(anim) / Seafarer.duration(anim);
    }

    // ------------------------------------------------------------------ one-handed
    private static final Key[] SLASH_R = {          // forehand: raised over the right shoulder, diagonal cut down to the left
            k(0.0F, GUARD_1H),
            k(0.30F, -2.75F, 0.55F, 0.55F, -0.7F, 0.0F, -0.45F, 0.45F, -0.05F, -0.15F, 0.25F),
            k(hit(Seafarer.SLASH_R), -1.0F, -0.75F, -0.25F, -0.2F, 0.0F, -0.3F, -0.45F, 0.12F, -0.55F, 0.35F),
            k(0.62F, -0.35F, -1.0F, -0.35F, 0.1F, 0.0F, -0.25F, -0.6F, 0.15F, -0.55F, 0.35F),
            k(1.0F, GUARD_1H)};
    private static final Key[] SLASH_L = {          // backhand: blade across the chest, cut out to the right
            k(0.0F, GUARD_1H),
            k(0.30F, -1.55F, -1.35F, -0.3F, -0.3F, 0.0F, -0.2F, -0.55F, 0.0F, -0.2F, 0.2F),
            k(hit(Seafarer.SLASH_L), -1.25F, 0.85F, 0.35F, -0.6F, 0.0F, -0.5F, 0.45F, 0.1F, -0.5F, 0.3F),
            k(0.64F, -1.0F, 1.15F, 0.45F, -0.5F, 0.0F, -0.45F, 0.55F, 0.1F, -0.45F, 0.3F),
            k(1.0F, GUARD_1H)};
    private static final Key[] OVERHEAD = {         // straight chop: arm high and back, lean back, then drive down with a step
            k(0.0F, GUARD_1H),
            k(0.38F, -3.05F, -0.1F, 0.1F, -1.0F, 0.0F, -0.5F, 0.05F, -0.12F, -0.1F, 0.2F),
            k(hit(Seafarer.OVERHEAD), -0.55F, -0.15F, 0.05F, 0.3F, 0.0F, -0.35F, -0.1F, 0.3F, -0.7F, 0.45F),
            k(0.7F, -0.35F, -0.15F, 0.05F, 0.3F, 0.0F, -0.3F, -0.1F, 0.28F, -0.65F, 0.4F),
            k(1.0F, GUARD_1H)};
    private static final Key[] THRUST = {           // fencing lunge: draw back, then the arm straight out, back arm behind
            k(0.0F, GUARD_1H),
            k(0.28F, -1.1F, 0.45F, 0.15F, -0.2F, 0.0F, -0.5F, 0.55F, -0.05F, 0.0F, 0.2F),
            k(hit(Seafarer.THRUST), -1.62F, -0.12F, 0.0F, 0.75F, 0.0F, -0.9F, -0.4F, 0.2F, -0.95F, 0.55F),
            k(0.66F, -1.6F, -0.1F, 0.0F, 0.7F, 0.0F, -0.85F, -0.35F, 0.18F, -0.9F, 0.5F),
            k(1.0F, GUARD_1H)};
    private static final Key[] LUNGE = {            // long lunge, the whole body forward
            k(0.0F, GUARD_1H),
            k(0.3F, -1.2F, 0.3F, 0.1F, -0.3F, 0.0F, -0.4F, 0.35F, -0.05F, 0.1F, 0.1F),
            k(hit(Seafarer.LUNGE), -1.7F, -0.1F, 0.0F, 0.9F, 0.0F, -1.0F, -0.35F, 0.35F, -1.2F, 0.7F),
            k(0.72F, -1.65F, -0.1F, 0.0F, 0.85F, 0.0F, -0.95F, -0.3F, 0.32F, -1.1F, 0.65F),
            k(1.0F, GUARD_1H)};
    private static final Key[] FLOURISH = {         // captain: quick cut down to the left, then back up to the right (two blows)
            k(0.0F, GUARD_1H),
            k(0.18F, -2.6F, 0.6F, 0.5F, -0.6F, 0.0F, -0.4F, 0.4F, -0.05F, -0.2F, 0.25F),
            k(5.0F / 16.0F, -0.8F, -0.85F, -0.3F, -0.2F, 0.0F, -0.3F, -0.45F, 0.1F, -0.5F, 0.3F),
            k(0.47F, -0.9F, -1.1F, -0.4F, -0.3F, 0.0F, -0.3F, -0.55F, 0.08F, -0.5F, 0.3F),
            k(10.0F / 16.0F, -2.2F, 0.75F, 0.6F, -0.5F, 0.0F, -0.45F, 0.5F, 0.05F, -0.55F, 0.35F),
            k(0.8F, -2.0F, 0.6F, 0.4F, -0.5F, 0.0F, -0.4F, 0.35F, 0.0F, -0.45F, 0.3F),
            k(1.0F, GUARD_1H)};
    private static final Key[] SPIN = {             // spinning cut (the renderer turns the whole body)
            k(0.0F, GUARD_1H),
            k(0.25F, -1.5F, 0.9F, 0.6F, -0.3F, 0.0F, -1.2F, 0.3F, 0.0F, -0.2F, 0.2F),
            k(0.5F, -1.5F, -0.6F, 1.2F, -0.3F, 0.0F, -1.3F, 0.0F, 0.05F, -0.3F, 0.3F),
            k(0.75F, -1.4F, -0.9F, 1.1F, -0.3F, 0.0F, -1.2F, -0.3F, 0.05F, -0.3F, 0.3F),
            k(1.0F, GUARD_1H)};

    // ------------------------------------------------------------------ two-handed (great saber)
    private static final Key[] CLEAVE = {           // both hands over the head, then a crushing blow with a step
            k(0.0F, GUARD_2H),
            k(0.42F, -3.0F, 0.0F, 0.0F, 0.0F, 0.6F, -0.2F, 0.0F, -0.15F, -0.15F, 0.25F),
            k(hit(Seafarer.CLEAVE), -0.55F, -0.15F, 0.0F, 0.0F, 0.65F, -0.15F, -0.1F, 0.35F, -0.8F, 0.5F),
            k(0.75F, -0.4F, -0.15F, 0.0F, 0.0F, 0.65F, -0.15F, -0.1F, 0.32F, -0.75F, 0.45F),
            k(1.0F, GUARD_2H)};
    private static final Key[] SWEEP = {            // wide horizontal sweep from the right, the hips turning through
            k(0.0F, GUARD_2H),
            k(0.36F, -1.45F, 1.15F, 0.3F, 0.0F, 0.55F, -0.2F, 0.85F, 0.0F, -0.2F, 0.3F),
            k(hit(Seafarer.SWEEP), -1.45F, -0.55F, -0.2F, 0.0F, 0.55F, -0.2F, -0.75F, 0.12F, -0.6F, 0.4F),
            k(0.72F, -1.3F, -1.0F, -0.3F, 0.0F, 0.55F, -0.2F, -0.95F, 0.1F, -0.6F, 0.4F),
            k(1.0F, GUARD_2H)};
    private static final Key[] THRUST_2H = {        // two-handed thrust from the hip
            k(0.0F, GUARD_2H),
            k(0.3F, -1.05F, 0.2F, 0.0F, 0.0F, 0.6F, -0.15F, 0.35F, -0.05F, 0.0F, 0.2F),
            k(hit(Seafarer.THRUST), -1.55F, -0.25F, 0.0F, 0.0F, 0.55F, -0.15F, -0.3F, 0.22F, -0.95F, 0.55F),
            k(0.66F, -1.5F, -0.25F, 0.0F, 0.0F, 0.55F, -0.15F, -0.3F, 0.2F, -0.9F, 0.5F),
            k(1.0F, GUARD_2H)};
    private static final Key[] SPIN_2H = {
            k(0.0F, GUARD_2H),
            k(0.3F, -1.5F, 1.0F, 0.4F, 0.0F, 0.55F, -0.2F, 0.4F, 0.0F, -0.2F, 0.2F),
            k(0.55F, -1.5F, -0.4F, 0.8F, 0.0F, 0.55F, -0.2F, 0.0F, 0.05F, -0.3F, 0.3F),
            k(0.8F, -1.4F, -0.8F, 0.6F, 0.0F, 0.55F, -0.2F, -0.3F, 0.05F, -0.3F, 0.3F),
            k(1.0F, GUARD_2H)};

    public static boolean has(int anim) {
        return switch (anim) {
            case Seafarer.SLASH_R, Seafarer.SLASH_L, Seafarer.OVERHEAD, Seafarer.THRUST, Seafarer.LUNGE, Seafarer.FLOURISH, Seafarer.SPIN,
                 Seafarer.CLEAVE, Seafarer.SWEEP -> true;
            default -> false;
        };
    }

    private static Key[] keys(int anim, boolean twoHanded) {
        return switch (anim) {
            case Seafarer.SLASH_R -> twoHanded ? SWEEP : SLASH_R;
            case Seafarer.SLASH_L -> twoHanded ? SWEEP : SLASH_L;
            case Seafarer.OVERHEAD -> twoHanded ? CLEAVE : OVERHEAD;
            case Seafarer.THRUST, Seafarer.LUNGE -> twoHanded ? THRUST_2H : anim == Seafarer.LUNGE ? LUNGE : THRUST;
            case Seafarer.FLOURISH -> FLOURISH;
            case Seafarer.SPIN -> twoHanded ? SPIN_2H : SPIN;
            case Seafarer.CLEAVE -> twoHanded ? CLEAVE : OVERHEAD;
            case Seafarer.SWEEP -> twoHanded ? SWEEP : SLASH_R;
            default -> new Key[]{k(0.0F, GUARD_1H), k(1.0F, GUARD_1H)};
        };
    }

    /** Pose at progress p (0..1). The cut itself (key before the hit) is fast: ease-in towards the blow, ease-out after. */
    public static float[] sample(int anim, float p, boolean twoHanded) {
        Key[] ks = keys(anim, twoHanded);
        int i = 0;
        while (i < ks.length - 2 && p > ks[i + 1].t) i++;
        Key a = ks[i], b = ks[i + 1];
        float u = Mth.clamp((p - a.t) / Math.max(1.0E-4F, b.t - a.t), 0.0F, 1.0F);
        // wind-ups decelerate (ease out), blows accelerate (ease in), the rest is smooth
        boolean blow = i >= 1 && i < ks.length - 2 && Math.abs(b.v[0] - a.v[0]) + Math.abs(b.v[1] - a.v[1]) > 1.2F;
        float e = blow ? u * u : i == 0 ? 1.0F - (1.0F - u) * (1.0F - u) : u * u * (3.0F - 2.0F * u);
        float[] out = new float[10];
        for (int j = 0; j < 10; j++) out[j] = Mth.lerp(e, a.v[j], b.v[j]);
        return out;
    }
}
