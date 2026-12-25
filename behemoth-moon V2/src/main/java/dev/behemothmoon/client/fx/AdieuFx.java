package dev.behemothmoon.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.kharzuul.KharZuul;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** The black hole of the beaten god: it trembles, it comes down behind him, it opens into a red door; he goes in, it closes. */
public final class AdieuFx {

    private static final ResourceLocation PLAIN = new ResourceLocation("behemothmoon", "textures/entity/glb_plain.png");
    private static final ResourceLocation DISQUE = new ResourceLocation("behemothmoon", "textures/entity/khar_zuul_disque.png");
    /** Half width, half height, height of the middle of the door (blocks). */
    private static final float L = 6.8F, H = 9.2F, Y = 8.5F;
    private static final float OUVRE = (float) KharZuul.OUVRE, FERME = (float) KharZuul.FERME;

    private AdieuFx() {
    }

    private static float doux(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * x * (x * (x * 6 - 15) + 10);
    }

    /** Where the door cuts him, in the model's own depth. */
    public static float coupe(BehemoonCreature e, float partial) {
        if (!(e instanceof KharZuul k) || !k.adieu() || k.adieuDepuis(partial) < OUVRE + 1.3F) {
            return -1.0E9F;
        }
        Vec3 d = k.porte().subtract(k.getPosition(partial));
        Vec3 f = Vec3.directionFromRotation(0, k.adieuCap());
        return (float) (d.x * f.x + d.z * f.z);
    }

    public static void dessiner(KharZuul k, PoseStack ps, MultiBufferSource buffers, float partial) {
        float t = (float) k.adieuDepuis(partial);
        float horloge = (k.tickCount + partial) / 20.0F;
        if (t < FERME) {
            KharZuulFx.filantes(k, ps, buffers, partial, horloge, 5.6F);
        }
        // from the ball above him, that trembles and shrinks, to the door behind him
        float va = doux((t - OUVRE) / 1.05F), ouvre = doux((t - OUVRE - 0.75F) / 1.0F), fermeL = 1 - doux((t - FERME) / 0.62F), fermeH = 1 - doux((t - FERME - 0.38F) / 0.5F);
        if (t > FERME + 0.95F) {
            eclat(k, ps, buffers, partial, t - FERME - 0.85F);
            return;
        }
        float boule = k.trouVue() * (1 + 0.05F * Mth.sin(t * 23) * Mth.clamp(t, 0, 1));
        Vec3 haut = new Vec3(0, k.trouHaut(partial) + 0.25 * Mth.sin(horloge * 0.9F) * (1 - va), 0), porte = k.porte().subtract(k.getPosition(partial)).add(0, Y, 0);
        Vec3 c = haut.lerp(porte, va).add(0, 5.0 * Mth.sin(Mth.PI * va), 0);
        float reste = 1 - doux((t - OUVRE - 0.2F) / 1.2F);
        if (reste > 0.01F) {
            ps.pushPose();
            ps.translate(c.x, c.y, c.z);
            KharZuulFx.trou(ps, buffers, horloge, boule * (1 - 0.35F * va), reste, t < OUVRE);
            ps.popPose();
        }
        if (t < OUVRE + 1.7F) {
            // it loses hold of itself
            float force = Mth.clamp((t - 0.6F) / 3, 0, 1);
            for (int i = 0; i < 1 + (int) (3 * force); i++) {
                int g = (int) (t * 13) * 7 + i;
                if (KharZuulFx.alea(g, 51) < 0.35F + 0.4F * force) {
                    Vec3 d = au(g, 52), f = au(g, 55);
                    foudre(k, ps, buffers, partial, c.add(d.scale(boule)), c.add(d.scale(boule * 1.6)).add(f.scale(boule * 1.7)), g, 0.09F);
                }
            }
        }
        if (t < OUVRE) {
            return;
        }
        sort(k, ps, buffers, partial, t - (float) KharZuul.SORT);
        float a = Mth.lerp(ouvre, boule * (1 - 0.35F * va), L) * Math.max(0.012F, fermeL), b = Mth.lerp(ouvre, boule * (1 - 0.35F * va), H) * Math.max(0.012F, fermeH), ep = Mth.lerp(doux((t - OUVRE - 0.5F) / 0.9F), boule, 0.05F);
        if (ouvre > 0.9F && fermeL > 0.5F) {
            Vec3 f = Vec3.directionFromRotation(0, k.adieuCap()), x = new Vec3(f.z, 0, -f.x);
            for (int i = 0; i < 2; i++) {
                int g = (int) (t * 10) * 5 + i;
                if (KharZuulFx.alea(g, 61) < 0.40F) {
                    float an = 6.2832F * KharZuulFx.alea(g, 62), m = 1.3F + 0.5F * KharZuulFx.alea(g, 63);
                    Vec3 de = c.add(x.scale(Math.cos(an) * L)).add(0, Math.sin(an) * H, 0);
                    foudre(k, ps, buffers, partial, de, c.add(x.scale(Math.cos(an) * L * m)).add(0, Math.max(-Y + 0.2, Math.sin(an) * H * m), 0).add(f.scale(4 * KharZuulFx.alea(g, 64))), g, 0.08F);
                }
            }
        }
        ps.pushPose();
        ps.translate(c.x, c.y, c.z);
        ps.mulPose(Axis.YP.rotationDegrees(-k.adieuCap()));
        noir(ps, buffers, a, b, Math.min(ep, Math.max(a, 0.05F)));
        float bat = 0.85F + 0.15F * Mth.sin(t * 5.2F) + 0.35F * Mth.clamp(1 - Math.abs(t - OUVRE - 1.7F) / 0.35F, 0, 1);
        // the rim, on both sides
        for (float z : new float[]{0.10F + ep, -0.10F - ep}) {
            if (ouvre < 0.02F) {
                break;
            }
            ps.pushPose();
            ps.translate(0, 0, ouvre > 0.98F ? Math.copySign(0.12F, z) : z);
            ps.scale(a, b, 1);
            VertexConsumer vif = buffers.getBuffer(RenderType.energySwirl(PLAIN, 0, 0)); // (asked for again each time: another texture closes the batch)
            KharZuulFx.anneau(ps, vif, 0.975F, 1.035F, 0, 1.0F * bat, 0.62F * bat, 0.36F * bat, false);
            KharZuulFx.anneau(ps, vif, 1.035F, 1.13F, 0, 0.85F * bat * ouvre, 0.13F * bat * ouvre, 0.07F * bat * ouvre, false);
            // what turns inside, dark red, slower towards the middle
            for (int i = 0; i < 3; i++) {
                float r0 = 0.10F + 0.28F * i, l = (0.24F + 0.16F * i) * ouvre;
                VertexConsumer d = buffers.getBuffer(RenderType.energySwirl(KharZuulTeinte.de(DISQUE, KharZuulTeinte.Matiere.LUEUR, KharZuulTeinte.niveau()), 0, (t * (0.05F + 0.05F * i) * (z > 0 ? 1 : -1)) % 1.0F));
                spirale(ps, d, r0, r0 + 0.36F, 1.0F * l, 0.10F * l, 0.09F * l, 0.35F * i + t * 0.12F);
            }
            VertexConsumer d = buffers.getBuffer(RenderType.energySwirl(KharZuulTeinte.de(DISQUE, KharZuulTeinte.Matiere.LUEUR, KharZuulTeinte.niveau()), 0, (-t * 0.11F) % 1.0F));
            spirale(ps, d, 1.02F, 1.46F, 0.95F * ouvre, 0.30F * ouvre, 0.20F * ouvre, t * 0.07F);
            ps.popPose();
        }
        ps.popPose();
        // the light it draws from everything around
        if (ouvre > 0.3F && fermeL > 0.05F) {
            Vec3 f = Vec3.directionFromRotation(0, k.adieuCap()), x = new Vec3(f.z, 0, -f.x), vue = KharZuulFx.oeil(k, partial);
            VertexConsumer vif = buffers.getBuffer(RenderType.energySwirl(PLAIN, 0, 0));
            for (int i = 0; i < 40; i++) {
                float per = 1.1F + 1.3F * KharZuulFx.alea(i, 41), v = t / per + KharZuulFx.alea(i, 42);
                int tour = (int) v;
                float u = v - tour, an = 6.2832F * KharZuulFx.alea(i + 53 * tour, 43), loin = 1.15F + 1.5F * KharZuulFx.alea(i + 17 * tour, 44);
                float r = Mth.lerp(u * u, loin, 0.96F), e = Mth.sin(Mth.PI * u) * ouvre * fermeL, dz = 5.5F * (1 - u) * (KharZuulFx.alea(i + 29 * tour, 45) - 0.25F);
                Vec3 p = c.add(x.scale(Math.cos(an) * L * r)).add(0, Math.sin(an) * H * r, 0).add(f.scale(dz)), q = c.add(x.scale(Math.cos(an - 0.10F) * L * (r + 0.13F))).add(0, Math.sin(an - 0.10F) * H * (r + 0.13F), 0).add(f.scale(dz * 1.15F));
                if (p.y > 0.1) {
                    KharZuulFx.trait(ps, vif, q, p, vue, 0.06F, 1.0F * e, 0.30F * e, 0.14F * e);
                }
            }
        }
    }

    /** His last spell: from his heart to his open hand, from his hand to the moons. */
    private static void sort(KharZuul k, PoseStack ps, MultiBufferSource buffers, float partial, float d) {
        if (d < -0.9F || d > 1.8F) {
            return;
        }
        float ta = (float) KharZuul.SORT + d;
        Vec3 m = repere(k, "@main_d", ta), h = repere(k, "@coeur", ta), vue = KharZuulFx.oeil(k, partial);
        float monte = Mth.clamp(d / 0.9F + 1, 0, 1), e = Mth.clamp((1.8F - d) / 0.9F, 0, 1);
        if (d < 0.5F) {
            for (int i = 0; i < 3; i++) {
                foudre(k, ps, buffers, partial, h, h.lerp(m, monte * Math.sqrt(monte)), (int) (ta * 18) * 5 + i, 0.10F * monte + 0.02F);
            }
        }
        if (d < 0) {
            return;
        }
        VertexConsumer vif = buffers.getBuffer(RenderType.energySwirl(PLAIN, 0, 0));
        float haut = Math.min(d / 0.16F, 1) * 130, g = (1 + 0.8F * (float) Math.exp(-d * 9)) * (0.3F + 0.7F * e);
        int n = 26;
        for (int i = 0; i < n; i++) {
            Vec3 a = m.add(0, haut * i / n, 0), b = m.add(0, haut * (i + 1) / n, 0);
            float l = e * (1 - 0.5F * i / n);
            KharZuulFx.trait(ps, vif, a, b, vue, 0.75F * g, 0.55F * l, 0.05F * l, 0.04F * l);
            KharZuulFx.trait(ps, vif, a, b, vue, 0.36F * g, 1.0F * l, 0.24F * l, 0.12F * l);
            KharZuulFx.trait(ps, vif, a, b, vue, 0.14F * g, 1.0F * l, 0.88F * l, 0.76F * l);
            for (int s = -1; s < 2; s += 2) {
                double p = 0.55 * haut * i / n + ta * 9, q = 0.55 * haut * (i + 1) / n + ta * 9;
                KharZuulFx.trait(ps, vif, a.add(s * Math.sin(p) * 0.95, 0, s * Math.cos(p) * 0.95), b.add(s * Math.sin(q) * 0.95, 0, s * Math.cos(q) * 0.95), vue, 0.11F, 1.0F * l, 0.30F * l, 0.16F * l);
            }
        }
        ps.pushPose();
        ps.translate(m.x, m.y, m.z);
        for (int i = 0; i < 3; i++) {
            float dd = d - 0.10F * i, f = Math.max(1 - d / 1.1F, 0);
            if (dd > 0 && f > 0) {
                float r = 1 + 20 * dd;
                for (int s = 0; s < 36; s++) {
                    double p = Math.PI * 2 * s / 36, q = Math.PI * 2 * (s + 1) / 36;
                    KharZuulFx.trait(ps, vif, new Vec3(Math.cos(p) * r, 0.4 * i, Math.sin(p) * r), new Vec3(Math.cos(q) * r, 0.4 * i, Math.sin(q) * r), vue.subtract(m), 0.20F * f, 1.0F * f, 0.33F * f, 0.16F * f);
                }
            }
        }
        ps.popPose();
    }

    /** A point of the clip, in the entity's frame (no rotation), in blocks from his feet. */
    private static Vec3 repere(KharZuul k, String nom, float t) {
        float[] q = k.species().fxAt(KharZuul.ADIEU + nom, t);
        if (q == null) {
            return new Vec3(0, 12, 0);
        }
        return k.fxWorld(q, k.adieuCap())[0].subtract(k.position());
    }

    private static Vec3 au(int g, int graine) {
        return new Vec3(KharZuulFx.alea(g, graine) - 0.5, KharZuulFx.alea(g, graine + 1) - 0.5, KharZuulFx.alea(g, graine + 2) - 0.5).add(1.0e-4, 0, 0).normalize();
    }

    private static void foudre(KharZuul k, PoseStack ps, MultiBufferSource buffers, float partial, Vec3 de, Vec3 a, int graine, float large) {
        VertexConsumer vif = buffers.getBuffer(RenderType.energySwirl(PLAIN, 0, 0));
        Vec3 vue = KharZuulFx.oeil(k, partial), p = de;
        double l = a.subtract(de).length() * 0.16;
        for (int i = 1; i <= 7; i++) {
            Vec3 q = de.lerp(a, i / 7.0).add(i == 7 ? Vec3.ZERO : au(graine * 11 + i, 71).scale(l));
            KharZuulFx.trait(ps, vif, p, q, vue, large * (1.2F - 0.1F * i), 1.0F, 0.55F, 0.42F);
            p = q;
        }
    }

    private static void noir(PoseStack ps, MultiBufferSource buffers, float a, float b, float c) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(PLAIN));
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        for (int i = 0; i < 14; i++) {
            for (int j = 0; j < 32; j++) {
                for (int q = 0; q < 4; q++) {
                    double u = Math.PI * (i + (q == 1 || q == 2 ? 1 : 0)) / 14 - Math.PI / 2, v = 2 * Math.PI * (j + (q >= 2 ? 1 : 0)) / 32;
                    KharZuulFx.sommet(out, m, n, (float) (Math.cos(u) * Math.cos(v) * a), (float) (Math.cos(u) * Math.sin(v) * b), (float) (Math.sin(u) * c), 0.02F, 0, 0.004F, 0.5F, 0.5F);
                }
            }
        }
    }

    private static void spirale(PoseStack ps, VertexConsumer out, float a, float b, float r, float g, float bl, float tourne) {
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        for (int i = 0; i < 40; i++) {
            for (int c = 0; c < 4; c++) {
                boolean loin = c == 1 || c == 2;
                int j = i + (c >= 2 ? 1 : 0);
                double an = 2 * Math.PI * j / 40 + tourne + (loin ? 0 : 0.5);
                float q = loin ? b : a;
                KharZuulFx.sommet(out, m, n, (float) Math.cos(an) * q, (float) Math.sin(an) * q, 0, r, g, bl, loin ? 0.98F : 0.02F, 2.0F * j / 40);
            }
        }
    }

    /** It closes: a blade of light, then a ring, then nothing. */
    private static void eclat(KharZuul k, PoseStack ps, MultiBufferSource buffers, float partial, float d) {
        if (d < 0 || d > 0.7F) {
            return;
        }
        float l = (1 - d / 0.7F) * (1 - d / 0.7F);
        Vec3 c = k.porte().subtract(k.getPosition(partial)).add(0, Y, 0);
        VertexConsumer vif = buffers.getBuffer(RenderType.energySwirl(PLAIN, 0, 0));
        ps.pushPose();
        ps.translate(c.x, c.y, c.z);
        ps.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        KharZuulFx.anneau(ps, vif, 0, 1.6F * (1 - d / 0.7F), 0, l, 0.72F * l, 0.50F * l, false);
        KharZuulFx.anneau(ps, vif, 16 * d, 16 * d + 0.8F * l + 0.05F, 0, l, 0.24F * l, 0.12F * l, false);
        ps.popPose();
    }
}
