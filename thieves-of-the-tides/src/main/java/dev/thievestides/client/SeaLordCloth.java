package dev.thievestides.client;

import dev.thievestides.entity.SeaLordEntity;
import net.minecraft.util.Mth;

/**
 * The swing of the Lord of the Seas' coat: four skirts (front right, front left, back right, back left), each a damped
 * spring in two directions (fore-aft and sideways) pulled by what he does: they trail back
 * when he walks or runs, lag behind when he turns or twists into a cut, lift when he falls, and the sea wind plays in
 * them. One per Lord, kept on the entity (client side), stepped with the real time between frames.
 */
public class SeaLordCloth {
    final float[] ax = new float[4], az = new float[4];
    private final float[] vx = new float[4], vz = new float[4];
    /** Forward speed felt by the cloth (blocks a tick, smoothed) and turn rate (radians a tick), for hair and beard too. */
    float drag, turn;
    /** Ground covered (blocks, from his real positions: the steps never slide) and the speed now (blocks a tick). */
    float distance, speed;
    /** Where he is in his stride (cycles, 0..1): the walk and the run share it, so they blend in step (V4.2). */
    float phase;
    /** The fade between moves (SeaLordModel.crossFade): the last pose drawn, the pose it fades from, since when, how long. */
    float[] lastBase, lastOff, snapBase, snapOff;
    long fadeKey;
    float fadeFrom, fadeLen;
    private double lastX = Double.NaN, lastZ;
    private float lastAge = Float.NaN, lastTwist, lastYaw;
    /** The twist of his upper body at the previous frame (set by the model after posing). */
    float lastTwistInput;

    void update(SeaLordEntity e, float age, float twist) {
        float dt = Float.isNaN(lastAge) ? 0.05F : (age - lastAge) / 20.0F;
        float bodyYaw = e.yBodyRot * Mth.DEG_TO_RAD;
        if (Float.isNaN(lastAge)) {
            lastTwist = twist;
            lastYaw = bodyYaw;
        }
        lastAge = age;
        if (dt <= 0.0F) return;
        float partial = age - e.tickCount;
        double px = Mth.lerp(partial, e.xo, e.getX()), pz = Mth.lerp(partial, e.zo, e.getZ());
        if (!Double.isNaN(lastX)) {
            float step = (float) Math.sqrt((px - lastX) * (px - lastX) + (pz - lastZ) * (pz - lastZ));
            if (step < 2.0F) {                             // a teleport is not a step
                distance += step;
                float runW = Mth.clamp((speed - 0.17F) / 0.08F, 0.0F, 1.0F);
                phase = (phase + step / Mth.lerp(runW, SeaLordModel.WALK_STRIDE, SeaLordModel.RUN_STRIDE)) % 1.0F;
            }
            speed = Mth.lerp(Math.min(1.0F, dt * 8.0F), speed, step / (dt * 20.0F));
        }
        lastX = px;
        lastZ = pz;
        dt = Math.min(dt, 0.1F);
        // his own motion, in his frame
        double vxw = e.getX() - e.xo, vzw = e.getZ() - e.zo;
        float fx = -Mth.sin(bodyYaw), fz = Mth.cos(bodyYaw);
        float fwd = (float) (vxw * fx + vzw * fz);
        float side = (float) (vxw * fz - vzw * fx);
        float yawRate = Mth.wrapDegrees((bodyYaw - lastYaw) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD / (dt * 20.0F);
        float twistRate = (twist - lastTwist) / (dt * 20.0F);
        lastYaw = bodyYaw;
        lastTwist = twist;
        drag = Mth.lerp(Math.min(1.0F, dt * 6.0F), drag, Mth.clamp(fwd * 3.2F, -0.5F, 1.1F));
        turn = Mth.lerp(Math.min(1.0F, dt * 6.0F), turn, Mth.clamp(-(yawRate + twistRate) * 3.0F, -0.6F, 0.6F));
        float fall = (float) Mth.clamp(-(e.getY() - e.yo) * 2.0, -0.3, 0.8);
        float time = age / 20.0F;
        for (int p = 0; p < 4; p++) {
            boolean front = p < 2, right = p % 2 == 0;
            // fore-aft: trailing back with speed, the falling lifts them, the wind
            float tx = drag * (front ? 0.55F : 1.0F) + fall * (front ? -0.6F : 0.6F)
                    + Mth.sin(time * 1.3F + p * 1.7F) * 0.03F + Mth.sin(time * 2.1F + p) * 0.015F;
            // sideways: lag behind a turn or a twist, the back ones flare out to their side, a sidestep
            float tz = turn * (front ? 0.8F : 1.1F) + side * 1.5F;
            if (!front) tz += (right ? 1.0F : -1.0F) * (Math.abs(turn) * 0.45F + Math.abs(drag) * 0.15F);
            float k = 55.0F, c = 8.0F;
            vx[p] += ((tx - ax[p]) * k - vx[p] * c) * dt;
            vz[p] += ((tz - az[p]) * k - vz[p] * c) * dt;
            ax[p] = Mth.clamp(ax[p] + vx[p] * dt, -0.9F, 1.3F);
            az[p] = Mth.clamp(az[p] + vz[p] * dt, -0.9F, 0.9F);
        }
    }
}
