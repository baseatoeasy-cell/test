package dev.thievestides.client;

import net.minecraft.util.Mth;

/**
 * The swing of the Admiral's coat (the springs of the preview films, tools/blender/admiral_film.py): four panels (side
 * right, back right, back left, side left) of three segments, two empty sleeves of two, each segment a spring in two
 * angles (rx: the hem back, rz: the hem to his right), stiffer at the shoulders, looser at the hem, a little under-damped
 * (it lifts, overshoots and falls back with weight). Driven by his walk's drag, the turns of his body and of his chest
 * (lag, then the cloth flaring out, never into a wing), the legs and arms swinging back into it. Below the epaulettes
 * the cloth stays behind the arms. One per Admiral, kept on the entity (client side), stepped with the real time.
 */
public class AdmiralCloth {
    static final String[] PANELS = {"side_r", "back_r", "back_l", "side_l"};
    private static final float[] SHARE = {0.5F, 0.32F, 0.26F}, STIFF = {60.0F, 42.0F, 30.0F}, DAMP = {8.0F, 6.0F, 4.6F};
    private static final float[] S_SHARE = {0.6F, 0.4F}, S_STIFF = {50.0F, 34.0F}, S_DAMP = {7.0F, 5.0F};
    /** Per panel and segment (p * 3 + k), per sleeve and segment (s * 2 + k): the two angles and their speeds. */
    final float[] ax = new float[12], az = new float[12], sx = new float[4], sz = new float[4];
    private final float[] vx = new float[12], vz = new float[12], svx = new float[4], svz = new float[4];
    /** Ground covered (blocks, from his real positions), the speed now (blocks a tick), where he is in his stride. */
    float speed, phase;
    /** The fade between moves (AdmiralModel.crossFade). */
    float[] lastBase, lastOff, snapBase, snapOff;
    long fadeKey;
    float fadeFrom, fadeLen;
    private double lastX = Double.NaN, lastZ;
    private float lastAge = Float.NaN, lastYaw, lastTwist;
    private boolean twistKnown;

    /** The real time since the last frame (seconds, 0 on the first) and his speed and stride from where he is. */
    float advance(float age, double px, double pz, float bodyYawDeg, float stride) {
        float dt = Float.isNaN(lastAge) ? 0.0F : (age - lastAge) / 20.0F;
        if (Float.isNaN(lastAge)) lastYaw = bodyYawDeg;
        lastAge = age;
        if (dt <= 0.0F) return 0.0F;
        if (!Double.isNaN(lastX)) {
            float step = (float) Math.sqrt((px - lastX) * (px - lastX) + (pz - lastZ) * (pz - lastZ));
            if (step < 3.0F) phase = (phase + step / stride) % 1.0F;
            speed = Mth.lerp(Math.min(1.0F, dt * 8.0F), speed, step / (dt * 20.0F));
        }
        lastX = px;
        lastZ = pz;
        return Math.min(dt, 0.1F);
    }

    /**
     * One step of the springs. dt: seconds; fwd: his speed forward (blocks a tick); bodyYawDeg: the game's body yaw;
     * twist: the turn of his chest from the pose (the pelvis', torso's and chest's ry); the pose (radians, by bone).
     */
    void step(float dt, float fwd, float bodyYawDeg, float twist, float lean, float armRx, float armRz, float armLx, float armLz,
              float thighR, float thighL) {
        if (dt <= 0.0F) return;
        if (!twistKnown) {
            lastTwist = twist;
            twistKnown = true;
        }
        float dYaw = Mth.wrapDegrees(bodyYawDeg - lastYaw) * Mth.DEG_TO_RAD;
        float dTwist = Mth.wrapDegrees((twist - lastTwist) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        lastYaw = bodyYawDeg;
        lastTwist = twist;
        // his turn, + to his left (the game's yaw goes the other way), radians a tick
        float turn = Mth.clamp((-dYaw - dTwist) / (dt * 20.0F), -0.3F, 0.3F);
        float drag = Mth.clamp(fwd * 2.6F, 0.0F, 0.4F);
        float flare = Math.min(0.38F, Math.abs(turn) * 1.5F);
        int sub = Math.max(1, (int) Math.ceil(dt / 0.02F));
        float h = dt / sub;
        for (int p = 0; p < 4; p++) {
            boolean side = p == 0 || p == 3, right = p < 2;
            float out = right ? 1.0F : -1.0F;
            float arm0 = right ? armRx : armLx, arm2 = right ? armRz : armLz, thigh = right ? thighR : thighL;
            float tx = drag * (side ? 0.75F : 1.0F) + (side ? 0.0F : flare * 0.55F);
            float tz = -turn * 1.1F + out * flare * (side ? 0.9F : 0.35F);
            tx += Math.max(0.0F, thigh) * (side ? 0.25F : 0.6F);
            if (side) {
                tx += Math.max(0.0F, arm0) * 0.7F;
                tz += out * Math.max(0.0F, out * arm2) * 0.6F;
            }
            for (int k = 0; k < 3; k++) {
                int i = p * 3 + k;
                float gx = tx * SHARE[k], gz = tz * SHARE[k];
                if (k == 0) gx -= lean * 0.8F;                     // the cloth hangs down whatever his chest does
                for (int n = 0; n < sub; n++) {
                    vx[i] += (STIFF[k] * (gx - ax[i]) - DAMP[k] * vx[i]) * h;
                    ax[i] += vx[i] * h;
                    vz[i] += (STIFF[k] * (gz - az[i]) - DAMP[k] * vz[i]) * h;
                    az[i] += vz[i] * h;
                }
                // never in through the legs or the arms
                if (!side) ax[i] = Math.max(ax[i], k == 0 ? -0.06F : -0.04F);
                else if (out * az[i] < -0.05F) az[i] = -0.05F * out;
            }
        }
        for (int s = 0; s < 2; s++) {
            float out = s == 0 ? 1.0F : -1.0F;
            float arm0 = s == 0 ? armRx : armLx;
            float tx = drag * 0.9F + Math.max(0.0F, arm0) * 0.8F + flare * 0.3F;
            float tz = -turn * 1.0F + out * flare * 0.7F;
            for (int k = 0; k < 2; k++) {
                int i = s * 2 + k;
                float gx = tx * S_SHARE[k], gz = tz * S_SHARE[k];
                if (k == 0) gx -= lean * 0.8F;
                for (int n = 0; n < sub; n++) {
                    svx[i] += (S_STIFF[k] * (gx - sx[i]) - S_DAMP[k] * svx[i]) * h;
                    sx[i] += svx[i] * h;
                    svz[i] += (S_STIFF[k] * (gz - sz[i]) - S_DAMP[k] * svz[i]) * h;
                    sz[i] += svz[i] * h;
                }
            }
        }
    }
}
