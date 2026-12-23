package dev.behemothmoon.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.behemothmoon.BehemothMoon;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * v2.36.0 - Ysmera asleep on her vigil stone: a cocoon of blood woven round her (two layers of thread that breathe out of step,
 * veins alight), held to the ground by eleven stretched threads. In her body's own frame, one block a unit.
 */
public final class SangCocon {
    private static final ResourceLocation WEB = BehemothMoon.id("textures/entity/cocon_sang.png"), VEINS = BehemothMoon.id("textures/entity/cocon_sang_lueur.png");
    private static final int ROUND = 18, TALL = 14;

    private SangCocon() {
    }

    private static void shell(VertexConsumer v, Matrix4f m, Matrix3f n, double t, float rx, float ry, float cy, float spin, float alpha, int light) {
        float[][][] p = new float[TALL + 1][ROUND + 1][];
        for (int j = 0; j <= TALL; j++) {
            double b = Math.PI * j / TALL;
            // (an egg: wider below, drawn to a point above)
            double wide = Math.sin(b) * (1 + 0.20 * Math.cos(b * 0.9 + 0.9)), y = -Math.cos(b);
            for (int i = 0; i <= ROUND; i++) {
                double a = 2 * Math.PI * (i % ROUND) / ROUND + spin, beat = 1 + 0.018 * Math.sin(t * 2.1 + j * 0.5) + 0.022 * Math.sin(a * 3 + j * 1.3);
                p[j][i] = new float[]{(float) (Math.sin(a) * wide * rx * beat), cy + (float) (y * ry), (float) (Math.cos(a) * wide * rx * beat), (float) (Math.sin(a) * wide), (float) y * 0.5F, (float) (Math.cos(a) * wide)};
            }
        }
        for (int j = 0; j < TALL; j++) {
            for (int i = 0; i < ROUND; i++) {
                int[][] q = {{j, i}, {j, i + 1}, {j + 1, i + 1}, {j + 1, i}};
                for (int[] c : q) {
                    float[] o = p[c[0]][c[1]];
                    v.vertex(m, o[0], o[1], o[2]).color(1.0F, 1.0F, 1.0F, alpha).uv(c[1] * 2.0F / ROUND, 1 - c[0] / (float) TALL).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, o[3], o[4], o[5]).endVertex();
                }
            }
        }
    }

    public static void draw(PoseStack ps, MultiBufferSource buffers, double now, int light) {
        double t = now / 20.0;
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        shell(buffers.getBuffer(RenderType.entityTranslucent(WEB)), m, n, t, 1.12F, 2.16F, 2.10F, 0, 0.92F, light);
        shell(buffers.getBuffer(RenderType.entityTranslucent(WEB)), m, n, t + 1.4, 1.24F, 2.28F, 2.12F, 0.17F, 0.55F, light);
        float glow = 0.55F + 0.35F * (float) Math.sin(t * 2.1);
        shell(buffers.getBuffer(RenderType.entityTranslucentEmissive(VEINS)), m, n, t, 1.135F, 2.175F, 2.10F, 0, glow, LightTexture.FULL_BRIGHT);
        // the threads that hold it
        VertexConsumer v = buffers.getBuffer(RenderType.entityTranslucentEmissive(VEINS));
        for (int i = 0; i < 11; i++) {
            double a = i * 2.39996, far = 2.6 + 0.9 * ((i * 7) % 5) / 5.0, y0 = 1.1 + 2.3 * ((i * 3) % 11) / 11.0, r0 = 1.02 * Math.sin(Math.acos(Mth.clamp((y0 - 2.1) / 2.16, -1, 1)));
            float px = 0, py = 0, pz = 0;
            for (int k = 0; k <= 8; k++) {
                double f = k / 8.0, r = Mth.lerp(f, r0, far), sag = -0.35 * Math.sin(Math.PI * f) + 0.03 * Math.sin(t * 3 + i + f * 6);
                float x = (float) (Math.sin(a) * r), y = (float) (Mth.lerp(f, y0, 0.03) + sag * (1 - f * 0.6)), z = (float) (Math.cos(a) * r), w = 0.035F;
                y = Math.max(0.03F, y);
                if (k > 0) {
                    float sx = (float) Math.cos(a) * w, sz = (float) -Math.sin(a) * w;
                    float[][] c = {{px - sx, py, pz - sz}, {px + sx, py, pz + sz}, {x + sx, y, z + sz}, {x - sx, y, z - sz}, {px, py - w, pz}, {px, py + w, pz}, {x, y + w, z}, {x, y - w, z}};
                    for (float[] o : c) {
                        v.vertex(m, o[0], o[1], o[2]).color(1.0F, 0.75F, 0.75F, 0.95F).uv(0.02F, 0.02F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(n, 0, 1, 0).endVertex();
                    }
                }
                px = x;
                py = y;
                pz = z;
            }
        }
    }
}
