package dev.behemothmoon.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.behemothmoon.client.glb.GlbPose;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.kharzuul.KharZuul;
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

/** What a blow does to his body, where he looks, and the pieces of light that his throne and his farewell are drawn with (his aura, the hole and his blows: KharZuulScene). */
public final class KharZuulFx {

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

    /** His eyes follow whoever he looks at: the neck first, then the head, never further than a neck goes. */
    public static void regard(BehemoonCreature e, GlbPose pose, java.util.Map<String, Integer> os, float partial) {
        if (!(e instanceof KharZuul k)) {
            return;
        }
        float[] v = k.regard(partial);
        Integer cou = os.get("cou"), tete = os.get("tete");
        if (v[2] < 0.01F || cou == null || tete == null) {
            return;
        }
        // (a heading grows to his right; the model's angles grow to his left)
        float y = -v[0] * Mth.DEG_TO_RAD, x = -v[1] * Mth.DEG_TO_RAD, d = v[2] * v[2] * (3 - 2 * v[2]);
        Integer thorax = os.get("thorax");
        if (thorax != null) {
            // his shoulders come a little with it
            org.joml.Quaternionf t = pose.turned(thorax, new org.joml.Quaternionf());
            pose.face(thorax, new org.joml.Quaternionf().rotateY(0.16F * y).mul(t), d);
        }
        org.joml.Quaternionf c = pose.turned(cou, new org.joml.Quaternionf());
        pose.face(cou, c.slerp(new org.joml.Quaternionf().rotateY(0.52F * y).rotateX(0.42F * x), 0.75F), d);
        pose.face(tete, new org.joml.Quaternionf().rotateY(0.96F * y).rotateX(x), d);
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

    /** In the entity's frame (no rotation): the hole, on the very vertical of his feet. */
    public static void ciel(BehemoonCreature e, PoseStack ps, MultiBufferSource buffers, float partial) {
        if (e instanceof KharZuul z && z.adieu()) {
            AdieuFx.dessiner(z, ps, buffers, partial);
            return;
        }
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
            VertexConsumer d = buffers.getBuffer(RenderType.energySwirl(KharZuulTeinte.de(DISQUE, KharZuulTeinte.Matiere.LUEUR, KharZuulTeinte.niveau()), 0, (t * (0.11F + 0.05F * c)) % 1.0F));
            anneau(ps, d, r * (1.12F + 0.25F * c), r * (2.9F + 0.7F * c), 0.05F * c, l, 0.95F * l, 0.9F * l, true);
        }
    }

    /** Where whoever looks stands, in the entity's frame. */
    static Vec3 oeil(KharZuul k, float partial) {
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(k.getPosition(partial));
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
        float[] c = KharZuulTeinte.rgb(r, g, b);
        out.vertex(m, x, y, z).color(Math.min(c[0], 1.0F), Math.min(c[1], 1.0F), Math.min(c[2], 1.0F), 1.0F).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(n, 0, 1, 0).endVertex();
    }
}
