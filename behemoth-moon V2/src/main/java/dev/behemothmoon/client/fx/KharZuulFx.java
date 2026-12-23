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
import net.minecraft.world.phys.Vec3;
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

    private static final String[] TORSE = {"colonne_basse", "colonne_haute", "thorax", "cou", "tete", "clavicule_g", "clavicule_d"};

    /** What a blow does to him, whatever he is doing: the chest gives way under it, the head follows late, the shoulders last. */
    public static void sursaut(BehemoonCreature e, GlbPose pose, java.util.Map<String, Integer> os, float partial) {
        if (!(e instanceof KharZuul k)) {
            return;
        }
        float[] s = k.sursaut(partial);
        if (Math.abs(s[0]) + Math.abs(s[1]) + Math.abs(s[2]) + Math.abs(s[3]) < 1.0E-3F) {
            return;
        }
        float[] part = {0.22F, 0.34F, 0.44F, 0.0F, 0.0F, 0.12F, 0.12F};
        for (int i = 0; i < TORSE.length; i++) {
            Integer b = os.get(TORSE[i]);
            if (b == null) {
                continue;
            }
            // the head lags: it is thrown the other way first, then catches up
            float x = i == 3 ? 0.35F * s[0] - 0.75F * (s[0] - s[2]) : i == 4 ? 0.25F * s[0] - 1.10F * (s[0] - s[2]) : part[i] * s[0], z = i == 3 ? 0.30F * s[1] - 0.75F * (s[1] - s[3]) : i == 4 ? 0.20F * s[1] - 1.10F * (s[1] - s[3]) : part[i] * s[1];
            pose.rotateLocal(b, 1, 0, 0, x);
            pose.rotateLocal(b, 0, 0, 1, z);
            if (i == 2) {
                pose.rotateLocal(b, 0, 1, 0, -0.45F * z);
            }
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
        if (e instanceof KharZuul z && z.adieu()) {
            AdieuFx.dessiner(z, ps, buffers, partial);
            return;
        }
        if (!(e instanceof KharZuul k) || e.deathTime > 0) {
            return;
        }
        KharZuulLumiere.dessiner(k, ps, buffers, partial);
        float r = k.trouVue();
        if (r < 0.05F) {
            return;
        }
        float t = (e.tickCount + partial) / 20.0F;
        appel(k, ps, buffers, partial, t, r);
        filantes(k, ps, buffers, partial, t, r);
        ps.pushPose();
        ps.translate(0.0, k.trouHaut(partial) + 0.25 * Mth.sin(t * 0.9F), 0.0);
        trou(ps, buffers, t, r, 1.0F, true);
        ps.popPose();
    }

    /** The hole itself, around the origin: its ball, its ring of light, what falls into it. l: how bright. */
    static void trou(PoseStack ps, MultiBufferSource buffers, float t, float r, float l, boolean boule) {
        // the black ball
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(PLAIN));
        for (int i = 0; boule && i < 12; i++) {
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
        anneau(ps, buffers.getBuffer(RenderType.energySwirl(PLAIN, 0, 0)), r * 1.0F, r * 1.07F, 0, l, 0.86F * l, 0.55F * l, false);
        anneau(ps, buffers.getBuffer(RenderType.energySwirl(PLAIN, 0, 0)), r * 1.07F, r * 1.22F, 0, 0.55F * l, 0.20F * l, 0.06F * l, false);
        ps.popPose();
        // what falls into it
        ps.mulPose(Axis.XP.rotationDegrees(9));
        ps.mulPose(Axis.ZP.rotationDegrees(5));
        for (int c = 0; c < 2; c++) {
            VertexConsumer d = buffers.getBuffer(RenderType.energySwirl(DISQUE, 0, (t * (0.11F + 0.05F * c)) % 1.0F));
            anneau(ps, d, r * (1.12F + 0.25F * c), r * (2.9F + 0.7F * c), 0.05F * c, l, 0.95F * l, 0.9F * l, true);
        }
    }

    // ------------------------------------------------------------------ the call of the wyverns, the falling stars

    /** Where whoever looks stands, in the entity's frame. */
    static Vec3 oeil(KharZuul k, float partial) {
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(k.getPosition(partial));
    }

    /** From each open palm a double thread of light climbs into the hole; each birth throws rings around it. */
    private static void appel(KharZuul k, PoseStack ps, MultiBufferSource buffers, float partial, float t, float r) {
        if (!k.clip().equals(KharZuul.PRE + "appel")) {
            return;
        }
        float c = (k.level().getGameTime() - k.clipStart() + partial) / 20.0F * k.clipRate();
        float f = Mth.clamp((c - 0.6F) / 0.9F, 0, 1) * Mth.clamp((3.7F - c) / 0.5F, 0, 1);
        Vec3 vue = oeil(k, partial), trou = new Vec3(0, k.trouHaut(partial), 0);
        VertexConsumer out = buffers.getBuffer(RenderType.energySwirl(PLAIN, 0, 0));
        if (f > 0.01F) {
            for (String main : new String[]{"@main_g", "@main_d"}) {
                float[] m = k.species().fxAt(k.clip() + main, c);
                if (m == null) {
                    continue;
                }
                Vec3 o = k.fxWorld(m, Mth.rotLerp(partial, k.yBodyRotO, k.yBodyRot))[0].subtract(k.position()).add(0, 0.9, 0);
                for (int b = 0; b < 3; b++) {
                    Vec3 avant = null;
                    for (int i = 0; i <= 30; i++) {
                        float s = i / 30.0F, an = 7.0F * s + 2.6F * t + 2.094F * b, large = 1.0F * Mth.sin(Mth.PI * s);
                        Vec3 q = o.lerp(trou, Math.pow(s, 1.2)).add(Mth.cos(an) * large, 3.0 * Mth.sin(Mth.PI * s), Mth.sin(an) * large);
                        if (avant != null) {
                            float e = f * (0.55F + 0.45F * Mth.sin(9 * t - 14 * s + b));
                            trait(ps, out, avant, q, vue, 0.11F * (1.2F - s), 1.0F * e, 0.40F * e, 0.14F * e);
                        }
                        avant = q;
                    }
                }
            }
        }
        for (float naissance : new float[]{2.50F, 3.10F}) {
            float d = c - naissance;
            if (d < 0 || d > 0.9F) {
                continue;
            }
            ps.pushPose();
            ps.translate(trou.x, trou.y, trou.z);
            ps.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            for (int i = 0; i < 3; i++) {
                float x = d - 0.07F * i, e = 1 - d / 0.9F;
                if (x > 0) {
                    anneau(ps, out, r * (1.1F + 5.5F * x), r * (1.1F + 5.5F * x) + 0.55F * e + 0.05F, 0, 1.0F * e, (0.62F - 0.2F * i) * e, (0.30F - 0.1F * i) * e, false);
                }
            }
            ps.popPose();
        }
    }

    /** The sky of the Primordial falls: some stars come out of the hole, the others rain on one same slant. More with each phase. */
    static void filantes(KharZuul k, PoseStack ps, MultiBufferSource buffers, float partial, float t, float r) {
        Vec3 vue = oeil(k, partial);
        VertexConsumer out = buffers.getBuffer(RenderType.energySwirl(PLAIN, 0, 0));
        int n = (int) Mth.clamp((r - 4.0F) * 26.0F, 0, 84);
        for (int i = 0; i < n; i++) {
            float periode = 2.6F + 2.2F * alea(i, 1), u = (t / periode + alea(i, 2)) % 1.0F;
            int tour = (int) (t / periode + alea(i, 2));
            float vie = u * periode, duree = 0.55F + 0.6F * alea(i, 3);
            if (vie > duree) {
                continue;
            }
            float a = 6.2832F * alea(i + 97 * tour, 4), grand = alea(i, 5) < 0.18F ? 1.9F : 1.0F;
            Vec3 p, v;
            if (i % 5 < 2) {
                v = new Vec3(Mth.cos(a), -0.30F + 0.36F * alea(i + tour, 6), Mth.sin(a)).normalize().scale(74 + 60 * alea(i, 7));
                p = new Vec3(0, k.trouHaut(partial) + 6, 0).add(v.normalize().scale(r * 2.2));
            } else {
                v = new Vec3(0.62, -0.46 - 0.3 * alea(i, 8), -0.35).normalize().scale(82 + 60 * alea(i, 7));
                p = new Vec3(-70 + 120 * alea(i + 31 * tour, 9), 58 + 34 * alea(i + 7 * tour, 10), -70 + 140 * alea(i + 13 * tour, 11));
            }
            float e = Math.min(1, vie / 0.08F) * Mth.clamp((duree - vie) / 0.2F, 0, 1), queue = (0.09F + 0.05F * alea(i, 12)) * grand;
            Vec3 tete = p.add(v.scale(vie)), milieu = tete.subtract(v.scale(queue * 0.35)), bout = tete.subtract(v.scale(queue));
            trait(ps, out, milieu, tete, vue, 0.17F * grand, e, 0.86F * e, 0.62F * e);
            trait(ps, out, bout, milieu, vue, 0.10F * grand, 0.9F * e, 0.26F * e, 0.09F * e);
        }
    }

    static float alea(int i, int graine) {
        int h = i * 374761393 + graine * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65536.0F;
    }

    /** A flat streak that always shows its width to whoever looks. */
    static void trait(PoseStack ps, VertexConsumer out, Vec3 a, Vec3 b, Vec3 vue, float large, float red, float green, float blue) {
        Vec3 l = b.subtract(a).cross(vue.subtract(a));
        if (l.lengthSqr() < 1.0E-6) {
            return;
        }
        l = l.normalize().scale(large);
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        Vec3[] q = {a.subtract(l), a.add(l), b.add(l), b.subtract(l)};
        for (Vec3 p : q) {
            sommet(out, m, n, (float) p.x, (float) p.y, (float) p.z, red, green, blue, 0.5F, 0.5F);
        }
    }

    static void anneau(PoseStack ps, VertexConsumer out, float a, float b, float h, float red, float green, float blue, boolean couche) {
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

    static void sommet(VertexConsumer out, Matrix4f m, Matrix3f n, float x, float y, float z, float r, float g, float b, float u, float v) {
        out.vertex(m, x, y, z).color(Math.min(r, 1.0F), Math.min(g, 1.0F), Math.min(b, 1.0F), 1.0F).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(n, 0, 1, 0).endVertex();
    }
}
