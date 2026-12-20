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
    static final float SCALE = 1.12F; // v2.34.0 - a little larger (Alexandre)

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
            float[][] at = joints(k, beat);
            float alpha = alpha(k, beat, age);
            float tilt = Mth.lerp(k, 0.18F, 0.05F);
            // v2.34.0 - the membranes billow between the bones (more when spread, more on the down stroke)
            float billow = 0.35F * (0.3F + 0.7F * k) * (1 + 0.5F * Math.max(0, beat));
            for (int t = 0; t < TRIS.length; t++) {
                int[] tri = TRIS[t];
                Vector3f[] v = new Vector3f[SUB_V.length];
                for (int i = 0; i < SUB_V.length; i++) {
                    float a = SUB_V[i][0], b = SUB_V[i][1], c = SUB_V[i][2];
                    float u = a * at[tri[0]][0] + b * at[tri[1]][0] + c * at[tri[2]][0];
                    float w2 = a * at[tri[0]][1] + b * at[tri[1]][1] + c * at[tri[2]][1];
                    float bulge = (1 - k) * (a * BULGE[tri[0]] + b * BULGE[tri[1]] + c * BULGE[tri[2]]);
                    v[i] = place(s, u, w2, billow * SAG[t][i], k, alpha, tilt, bulge);
                }
                for (int[] q : SUB_T) {
                    Vector3f a = v[q[0]], b = v[q[1]], c = v[q[2]];
                    Vector3f nor = new Vector3f(b).sub(a).cross(new Vector3f(c).sub(a));
                    if (nor.lengthSquared() < 1e-12F) {
                        continue;
                    }
                    nor.normalize();
                    if (s < 0) {
                        nor.negate();
                    }
                    put(vc, m, n, a, UVS[t][q[0]], light, overlay, nor);
                    put(vc, m, n, b, UVS[t][q[1]], light, overlay, nor);
                    put(vc, m, n, c, UVS[t][q[2]], light, overlay, nor);
                    put(vc, m, n, c, UVS[t][q[2]], light, overlay, nor);
                }
            }
            // v2.34.0 - the arm and finger bones in relief (Alexandre: "une petite texture 3D")
            float ca = Mth.cos(alpha), sa = Mth.sin(alpha);
            Vector3f wingNormal = new Vector3f(-s * sa, 0, ca);
            for (float[] bone : BONES) {
                int ia = (int) bone[0], ib = (int) bone[1];
                Vector3f pa = place(s, at[ia][0], at[ia][1], 0, k, alpha, tilt, (1 - k) * BULGE[ia]);
                Vector3f pb = place(s, at[ib][0], at[ib][1], 0, k, alpha, tilt, (1 - k) * BULGE[ib]);
                Vector3f d = new Vector3f(pb).sub(pa);
                if (d.lengthSquared() < 1e-8F) {
                    continue;
                }
                d.normalize();
                Vector3f side = new Vector3f(d).cross(wingNormal).normalize();
                Vector3f up = new Vector3f(side).cross(d).normalize();
                float r0 = bone[2] * SCALE, r1 = bone[3] * SCALE;
                for (int q = 0; q < 4; q++) {
                    float[] c0 = RING[q], c1 = RING[(q + 1) % 4];
                    Vector3f a0 = new Vector3f(pa).add(new Vector3f(side).mul(c0[0] * r0)).add(new Vector3f(up).mul(c0[1] * r0));
                    Vector3f b0 = new Vector3f(pb).add(new Vector3f(side).mul(c0[0] * r1)).add(new Vector3f(up).mul(c0[1] * r1));
                    Vector3f b1 = new Vector3f(pb).add(new Vector3f(side).mul(c1[0] * r1)).add(new Vector3f(up).mul(c1[1] * r1));
                    Vector3f a1 = new Vector3f(pa).add(new Vector3f(side).mul(c1[0] * r0)).add(new Vector3f(up).mul(c1[1] * r0));
                    Vector3f nor = new Vector3f(side).mul(c0[0] + c1[0]).add(new Vector3f(up).mul(c0[1] + c1[1])).normalize();
                    float v0 = BONE_V[q], v1 = BONE_V[q + 1];
                    put(vc, m, n, a0, new float[]{BONE_U0, v0}, light, overlay, nor);
                    put(vc, m, n, b0, new float[]{BONE_U1, v0}, light, overlay, nor);
                    put(vc, m, n, b1, new float[]{BONE_U1, v1}, light, overlay, nor);
                    put(vc, m, n, a1, new float[]{BONE_U0, v1}, light, overlay, nor);
                }
            }
        }
    }

    private static void put(VertexConsumer vc, Matrix4f m, Matrix3f n, Vector3f p, float[] uv, int light, int overlay, Vector3f nor) {
        vc.vertex(m, p.x, p.y, p.z).color(1.0F, 1.0F, 1.0F, 1.0F).uv(uv[0], uv[1]).overlayCoords(overlay).uv2(light)
                .normal(n, nor.x, nor.y, nor.z).endVertex();
    }

    /** Bones: from, to, radius at each end (blocks, before the scale). */
    static final float[][] BONES = {{S, E, 0.05F, 0.045F}, {E, W, 0.045F, 0.04F}, {W, T1, 0.035F, 0.012F}, {W, T2, 0.03F, 0.01F},
            {W, T3, 0.03F, 0.01F}, {W, T4, 0.026F, 0.01F}};
    static final float[][] RING = {{1, 1}, {1, -1}, {-1, -1}, {-1, 1}};
    static final float BONE_U0 = 160 / 256F, BONE_U1 = 250 / 256F;
    static final float[] BONE_V = {245 / 256F, 248 / 256F, 251 / 256F, 253 / 256F, 245 / 256F};
    /** The subdivision of each membrane triangle (barycentric vertices and small triangles), its UVs and billow. */
    static final int N = 4;
    static final float[][] SUB_V;
    static final int[][] SUB_T;
    static final float[][][] UVS;
    static final float[][] SAG;

    static {
        java.util.List<float[]> verts = new java.util.ArrayList<>();
        int[][] index = new int[N + 1][N + 1];
        for (int i = 0; i <= N; i++) {
            for (int j = 0; j <= N - i; j++) {
                index[i][j] = verts.size();
                verts.add(new float[]{1 - (i + j) / (float) N, i / (float) N, j / (float) N});
            }
        }
        java.util.List<int[]> tris = new java.util.ArrayList<>();
        for (int i = 0; i < N; i++) {
            for (int j = 0; j < N - i; j++) {
                tris.add(new int[]{index[i][j], index[i + 1][j], index[i][j + 1]});
                if (i + j < N - 1) {
                    tris.add(new int[]{index[i + 1][j], index[i + 1][j + 1], index[i][j + 1]});
                }
            }
        }
        SUB_V = verts.toArray(new float[0][]);
        SUB_T = tris.toArray(new int[0][]);
        UVS = new float[TRIS.length][SUB_V.length][];
        SAG = new float[TRIS.length][SUB_V.length];
        for (int t = 0; t < TRIS.length; t++) {
            int[] tri = TRIS[t];
            for (int i = 0; i < SUB_V.length; i++) {
                float a = SUB_V[i][0], b = SUB_V[i][1], c = SUB_V[i][2];
                UVS[t][i] = new float[]{a * UV[tri[0]][0] + b * UV[tri[1]][0] + c * UV[tri[2]][0], a * UV[tri[0]][1] + b * UV[tri[1]][1] + c * UV[tri[2]][1]};
                float u = a * SPREAD[tri[0]][0] + b * SPREAD[tri[1]][0] + c * SPREAD[tri[2]][0];
                float v = a * SPREAD[tri[0]][1] + b * SPREAD[tri[1]][1] + c * SPREAD[tri[2]][1];
                float d = seg(u, v, SPREAD[S], SPREAD[B]);
                for (float[] bone : BONES) {
                    d = Math.min(d, seg(u, v, SPREAD[(int) bone[0]], SPREAD[(int) bone[1]]));
                }
                SAG[t][i] = Math.min(d, 0.3F);
            }
        }
    }

    private static float seg(float x, float y, float[] a, float[] b) {
        float dx = b[0] - a[0], dy = b[1] - a[1];
        float t = Mth.clamp(((x - a[0]) * dx + (y - a[1]) * dy) / (dx * dx + dy * dy), 0, 1);
        return (float) Math.hypot(x - a[0] - t * dx, y - a[1] - t * dy);
    }

    /** The joints in the wing's plane (u outward, v up) for this spread and beat. */
    static float[][] joints(float k, float beat) {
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
        return at;
    }

    static float alpha(float k, float beat, float age) {
        return (float) Math.toRadians(Mth.lerp(k, 30, 8) - beat * 50 * k + Mth.sin(age * 0.08F) * 2 * (1 - k) + Mth.sin(age * 0.15F) * 3 * k * (beat == 0 ? 1 : 0));
    }

    /** A point of the wing (u, v in its plane, w out of it) in the wearer's body space, with its fold bulge. */
    static Vector3f place(int s, float u, float v, float w, float k, float alpha, float tilt, float bulge) {
        float ca = Mth.cos(alpha), sa = Mth.sin(alpha);
        u *= SCALE;
        v *= SCALE;
        w *= SCALE;
        return new Vector3f(s * (0.09F + u * ca - w * sa), 0.16F - v, 0.14F + u * sa + w * ca + bulge + tilt * Math.max(0, -v));
    }

}
