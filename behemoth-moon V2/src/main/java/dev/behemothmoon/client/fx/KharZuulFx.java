package dev.behemothmoon.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.behemothmoon.client.glb.Glb;
import dev.behemothmoon.client.glb.GlbModels;
import dev.behemothmoon.client.glb.GlbPose;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.kharzuul.KharZuul;
import dev.behemothmoon.kharzuul.Ombre;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Khar'Zuul's aura (his own stones, swollen, in flames that climb) and the black hole that hangs exactly above the Primordial. */
public final class KharZuulFx {

    private static final ResourceLocation AURA = new ResourceLocation("behemothmoon", "textures/entity/khar_zuul_aura.png");
    private static final ResourceLocation DISQUE = new ResourceLocation("behemothmoon", "textures/entity/khar_zuul_disque.png");
    private static final ResourceLocation PLAIN = new ResourceLocation("behemothmoon", "textures/entity/glb_plain.png");
    private static final int SEGMENTS = 48;

    private KharZuulFx() {
    }

    /** They carry their own light: never lost in the dark. */
    public static int lumiere(BehemoonCreature e, int light) {
        int min = e instanceof KharZuul ? 11 : (e.state() & KharZuul.CENDRE) != 0 ? 8 : 0;
        return min == 0 ? light : LightTexture.pack(Math.max(min, LightTexture.block(light)), LightTexture.sky(light));
    }

    /** In the model's own frame, after the body. */
    public static void corps(BehemoonCreature e, GlbModels.Loaded model, GlbPose pose, PoseStack ps, MultiBufferSource buffers, float partial) {
        float a = e instanceof KharZuul k ? k.auraVue() : e instanceof Ombre ? 0.75F : (e.state() & KharZuul.CENDRE) != 0 ? 0.55F : 0.0F;
        if (a < 0.02F || e.deathTime > 0) {
            return;
        }
        float t = (e.tickCount + partial) / 20.0F;
        boolean grand = model.glb.nodes.size() < 300;
        float k = grand ? 1.8F : 1.0F;
        coque(model.glb, pose, ps, buffers, t, 0.10F * k * (0.7F + 0.5F * a), Math.min(1.0F, 0.95F * a), 0.0F);
        if (a > 0.4F) {
            coque(model.glb, pose, ps, buffers, t * 1.3F + 5, 0.24F * k * (0.6F + 0.5F * a), Math.min(1.0F, 0.85F * (a - 0.2F)), 0.16F * k * a);
        }
    }

    private static void coque(Glb glb, GlbPose pose, PoseStack ps, MultiBufferSource buffers, float t, float gonfle, float force, float monte) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        VertexConsumer out = buffers.getBuffer(RenderType.energySwirl(AURA, 0.03F * Mth.sin(t * 0.7F), (t * 0.55F) % 1.0F));
        for (int i = 0; i < glb.nodes.size(); i++) {
            Glb.Node node = glb.nodes.get(i);
            if (node.mesh < 0) {
                continue;
            }
            Glb.Mesh mesh = glb.meshes.get(node.mesh);
            for (int p = 0; p < mesh.primitives.size(); p++) {
                int[] idx = mesh.primitives.get(p).indices;
                float[] pos = pose.positions[node.mesh][p], nor = pose.normals[node.mesh][p];
                for (int q = 0; q + 2 < idx.length; q += 3) {
                    // the faces turned away make the halo around him; those in front barely glow, or his body would be lost in fire
                    int o = idx[q] * 3;
                    float ax = m.m00() * pos[o] + m.m10() * pos[o + 1] + m.m20() * pos[o + 2] + m.m30(), ay = m.m01() * pos[o] + m.m11() * pos[o + 1] + m.m21() * pos[o + 2] + m.m31(),
                            az = m.m02() * pos[o] + m.m12() * pos[o + 1] + m.m22() * pos[o + 2] + m.m32();
                    float bx = n.m00() * nor[o] + n.m10() * nor[o + 1] + n.m20() * nor[o + 2], by = n.m01() * nor[o] + n.m11() * nor[o + 1] + n.m21() * nor[o + 2],
                            bz = n.m02() * nor[o] + n.m12() * nor[o + 1] + n.m22() * nor[o + 2];
                    float f = ax * bx + ay * by + az * bz > 0 ? force : force * 0.10F;
                    for (int c = 0; c < 4; c++) {
                        int v = idx[q + Math.min(c, 2)] * 3;
                        float nx = nor[v], ny = nor[v + 1], nz = nor[v + 2];
                        float x = pos[v] + nx * gonfle, y = pos[v + 1] + ny * gonfle + monte, z = pos[v + 2] + nz * gonfle;
                        // the flames run over him as over a wall: laid flat on each face
                        float u = Math.abs(nx) > 0.7F ? z : x, w = Math.abs(ny) > 0.7F ? z : y;
                        out.vertex(m.m00() * x + m.m10() * y + m.m20() * z + m.m30(), m.m01() * x + m.m11() * y + m.m21() * z + m.m31(), m.m02() * x + m.m12() * y + m.m22() * z + m.m32(),
                                f, f * 0.86F, f * 0.8F, 1.0F, u * 0.21F, w * 0.21F, OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT,
                                n.m00() * nx + n.m10() * ny + n.m20() * nz, n.m01() * nx + n.m11() * ny + n.m21() * nz, n.m02() * nx + n.m12() * ny + n.m22() * nz);
                    }
                }
            }
        }
    }

    /** In the entity's frame (no rotation): the hole, on the very vertical of his feet. */
    public static void ciel(BehemoonCreature e, PoseStack ps, MultiBufferSource buffers, float partial) {
        if (!(e instanceof KharZuul k) || e.deathTime > 0) {
            return;
        }
        float r = k.trouVue();
        if (r < 0.05F) {
            return;
        }
        float t = (e.tickCount + partial) / 20.0F;
        ps.pushPose();
        ps.translate(0.0, k.trouHaut(partial) + 0.25 * Mth.sin(t * 0.9F), 0.0);
        // the black ball
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(PLAIN));
        for (int i = 0; i < 12; i++) {
            for (int j = 0; j < 24; j++) {
                for (int c = 0; c < 4; c++) {
                    double a = Math.PI * (i + (c == 1 || c == 2 ? 1 : 0)) / 12 - Math.PI / 2, b = 2 * Math.PI * (j + (c >= 2 ? 1 : 0)) / 24;
                    sommet(out, m, n, (float) (Math.cos(a) * Math.cos(b) * r), (float) (Math.sin(a) * r), (float) (Math.cos(a) * Math.sin(b) * r), 0, 0, 0, 0.5F, 0.5F);
                }
            }
        }
        // the ring of light, always facing whoever looks
        ps.pushPose();
        ps.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        anneau(ps, buffers.getBuffer(RenderType.energySwirl(PLAIN, 0, 0)), r * 1.0F, r * 1.07F, 0, 1.0F, 0.86F, 0.55F, false);
        anneau(ps, buffers.getBuffer(RenderType.energySwirl(PLAIN, 0, 0)), r * 1.07F, r * 1.22F, 0, 0.55F, 0.20F, 0.06F, false);
        ps.popPose();
        // what falls into it
        ps.mulPose(Axis.XP.rotationDegrees(9));
        ps.mulPose(Axis.ZP.rotationDegrees(5));
        for (int c = 0; c < 2; c++) {
            VertexConsumer d = buffers.getBuffer(RenderType.energySwirl(DISQUE, 0, (t * (0.11F + 0.05F * c)) % 1.0F));
            anneau(ps, d, r * (1.12F + 0.25F * c), r * (2.9F + 0.7F * c), 0.05F * c, 1.0F, 0.95F, 0.9F, true);
        }
        ps.popPose();
    }

    private static void anneau(PoseStack ps, VertexConsumer out, float a, float b, float h, float red, float green, float blue, boolean couche) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        for (int i = 0; i < SEGMENTS; i++) {
            for (int c = 0; c < 4; c++) {
                boolean loin = c == 1 || c == 2;
                int j = i + (c >= 2 ? 1 : 0);
                double an = 2 * Math.PI * j / SEGMENTS;
                float r = loin ? b : a, x = (float) Math.cos(an) * r, y = (float) Math.sin(an) * r;
                sommet(out, m, n, x, couche ? h : y, couche ? y : h, red, green, blue, couche ? loin ? 0.98F : 0.02F : 0.5F, couche ? 2.0F * j / SEGMENTS : 0.5F);
            }
        }
    }

    private static void sommet(VertexConsumer out, Matrix4f m, Matrix3f n, float x, float y, float z, float r, float g, float b, float u, float v) {
        out.vertex(m, x, y, z).color(r, g, b, 1.0F).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(n, 0, 1, 0).endVertex();
    }
}
