package dev.behemothmoon.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * v2.33.0 - the Vesh elytra's wings, redone (Alexandre: "des vraies ailes de dragon, bien placées dans le dos, avec
 * de vraies animations de battement"). Each wing is one painted dragon wing (tools/vesh/wings2.py: scarlet membranes
 * with a scalloped trailing edge, grey finger bones, ember streaks) on a fan of six triangles hinged on the shoulder,
 * the elbow and the wrist. Folded, it hangs down the back like the item's icon (wrist claw at the shoulder, fingers
 * gathered down to the thighs); gliding, the arm swings out and the fingers fan open (3 blocks of span); a wing beat
 * sweeps it down, then half-folds it on the way up. Model space of the wearer's body (y down, +z behind).
 */
public final class VeshWingsMesh {
    /** S shoulder, E elbow, W wrist, T1..T4 finger tips, B the membrane's root on the flank. */
    static final int S = 0, E = 1, W = 2, T1 = 3, T2 = 4, T3 = 5, T4 = 6, B = 7;
    static final float[][] SPREAD = {
            {0.0F, 0.03F},
            {0.42F, 0.25F},
            {0.85F, 0.45F},
            {1.56F, 0.31F},
            {1.46F, -0.3F},
            {1.1F, -0.8F},
            {0.62F, -1.05F},
            {0.02F, -0.8F}};
    static final float[][] UV = {
            {0.03125F, 0.31055F},
            {0.27734F, 0.18164F},
            {0.52930F, 0.06445F},
            {0.94531F, 0.14648F},
            {0.88672F, 0.50391F},
            {0.67578F, 0.79688F},
            {0.39453F, 0.94336F},
            {0.04297F, 0.79688F}};
    /** Folded joints, as (length, angle in degrees) from their parent: E from S, W from E, the tips from W. */
    static final int[] PARENT = {-1, S, E, W, W, W, W, -1};
    static final float[][] FOLDED = {null, {0.22F, 40}, {0.15F, 100}, {1.08F, -62}, {1.17F, -71}, {1.21F, -80}, {1.17F, -91}, null};
    /** How far each joint stands off the back when folded (the elbow sticks out). */
    static final float[] BULGE = {0, 0.10F, 0.07F, 0, 0.012F, 0.024F, 0.036F, 0};
    static final int[][] TRIS = {{S, E, B}, {E, W, B}, {W, T4, B}, {W, T3, T4}, {W, T2, T3}, {W, T1, T2}};
    static final float SCALE = 0.9F;

    private VeshWingsMesh() {
    }

    /**
     * @param k     spread, 0 (folded) to 1 (gliding)
     * @param beat  the wing beat, +1 full down stroke, -1 full up stroke, 0 none
     */
    public static void render(PoseStack ps, VertexConsumer vc, int light, int overlay, float k, float beat, float age) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        for (int s = -1; s <= 1; s += 2) {
            Vector3f[] p = pose(s, k, beat, age);
            for (int[] t : TRIS) {
                Vector3f a = p[t[0]], b = p[t[1]], c = p[t[2]];
                Vector3f nor = new Vector3f(b).sub(a).cross(new Vector3f(c).sub(a));
                if (nor.lengthSquared() < 1e-10F) {
                    continue;
                }
                nor.normalize();
                if (s < 0) {
                    nor.negate();
                }
                put(vc, m, n, a, t[0], light, overlay, nor);
                put(vc, m, n, b, t[1], light, overlay, nor);
                put(vc, m, n, c, t[2], light, overlay, nor);
                put(vc, m, n, c, t[2], light, overlay, nor);
            }
        }
    }

    private static void put(VertexConsumer vc, Matrix4f m, Matrix3f n, Vector3f p, int i, int light, int overlay, Vector3f nor) {
        vc.vertex(m, p.x, p.y, p.z).color(1.0F, 1.0F, 1.0F, 1.0F).uv(UV[i][0], UV[i][1]).overlayCoords(overlay).uv2(light)
                .normal(n, nor.x, nor.y, nor.z).endVertex();
    }

    static Vector3f[] pose(int s, float k, float beat, float age) {
        // the up stroke half-folds the wing
        float kk = Math.max(0, k - Math.max(0, -beat) * 0.3F * k);
        float[][] at = new float[8][];
        at[S] = SPREAD[S];
        at[B] = SPREAD[B];
        for (int i = 1; i < 7; i++) {
            float[] par = at[PARENT[i]];
            float[] sp0 = SPREAD[PARENT[i]], sp1 = SPREAD[i];
            float sl = (float) Math.hypot(sp1[0] - sp0[0], sp1[1] - sp0[1]);
            float sa = (float) Math.toDegrees(Math.atan2(sp1[1] - sp0[1], sp1[0] - sp0[0]));
            float l = Mth.lerp(kk, FOLDED[i][0], sl), a = (float) Math.toRadians(Mth.lerp(kk, FOLDED[i][1], sa));
            at[i] = new float[]{par[0] + l * Mth.cos(a), par[1] + l * Mth.sin(a)};
        }
        float alpha = (float) Math.toRadians(Mth.lerp(k, 30, 8) - beat * 50 * k + Mth.sin(age * 0.08F) * 2 * (1 - k) + Mth.sin(age * 0.15F) * 3 * k * (beat == 0 ? 1 : 0));
        float tilt = Mth.lerp(k, 0.18F, 0.05F);
        float ca = Mth.cos(alpha), sa = Mth.sin(alpha);
        Vector3f[] out = new Vector3f[8];
        for (int i = 0; i < 8; i++) {
            float u = at[i][0] * SCALE, v = at[i][1] * SCALE;
            out[i] = new Vector3f(s * (0.09F + u * ca), 0.16F - v, 0.14F + u * sa + (1 - k) * BULGE[i] + tilt * Math.max(0, -v));
        }
        return out;
    }
}
