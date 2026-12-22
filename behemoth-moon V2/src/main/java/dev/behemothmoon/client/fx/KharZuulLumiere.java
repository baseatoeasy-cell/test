package dev.behemothmoon.client.fx;

import dev.behemothmoon.kharzuul.Attaque;
import dev.behemothmoon.kharzuul.KharZuul;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

/**
 * The light Khar'Zuul fights with, drawn from his clip and its time alone: embers and tongues of fire of the aura (none, a little, a lot,
 * as the phase goes), the wake of a fist, the shock of a blow on the ground, the thunderclap, the ray, the last sphere.
 */
final class KharZuulLumiere {

    private static final int BLANC = 0xFFF4DA, OR = 0xFFC45A, BRAISE = 0xFF7A22, ROUGE = 0xE82C0C, SANG = 0x7A0D08;

    private KharZuulLumiere() {
    }

    /** In the entity's frame, no rotation. */
    static void dessiner(KharZuul k, PoseStack ps, MultiBufferSource buffers, float partial) {
        Camera cam = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vector3f droite = new Vector3f(1, 0, 0).rotate(cam.rotation()), haut = new Vector3f(0, 1, 0).rotate(cam.rotation());
        LightPart g = new LightPart(buffers.getBuffer(LightPart.Type.SOLID), buffers.getBuffer(LightPart.Type.GLOW), ps.last().pose(), droite, haut);
        g.eye = cam.getPosition().subtract(k.getPosition(partial));
        boolean grand = k.species().id.equals("khar_zuul_ii");
        float t = (k.tickCount + partial) / 20.0F, yaw = Mth.rotLerp(partial, k.yBodyRotO, k.yBodyRot);
        braises(g, k.auraVue(), grand, t);
        String clip = k.clip().startsWith(KharZuul.PRE) ? k.clip().substring(KharZuul.PRE.length()) : "";
        float c = (k.level().getGameTime() - k.clipStart() + partial) / 20.0F * k.clipRate();
        Attaque a = attaque(clip, grand ? 2 : 1);
        if (a == null || c > 10) {
            return;
        }
        float i = (float) a.impact;
        switch (a) {
            case FAILLE, SAUT, PIQUE, POING -> {
                sillage(g, k, "@main_d", c, i - 0.32F, i + 0.05F, yaw, grand);
                choc(g, k, main(k, "@main_d", i, yaw), c - i, grand ? a == Attaque.FAILLE ? 1.0F : 1.5F : 0.5F, t);
            }
            case CLAQUE -> {
                sillage(g, k, "@main_d", c, i - 0.26F, i + 0.04F, yaw, true);
                sillage(g, k, "@main_g", c, i - 0.26F, i + 0.04F, yaw, true);
                claque(g, main(k, "@main_d", i, yaw).add(main(k, "@main_g", i, yaw)).scale(0.5), yaw, c - i);
            }
            case LAME -> lame(g, yaw, c - i);
            case MARTEAU -> marteau(g, k, c, i, yaw, partial, t);
            case FOUDRE, METEORITES, PORTAILS -> mains(g, k, c, i, yaw, t);
            case RAYON -> rayon(g, k, c, yaw, t);
            case ANEANTISSEMENT -> fin(g, k, c, i, partial, t);
            case ONDE -> charge(g, main(k, "@coeur", c, yaw), Mth.clamp(c / 2.0F, 0, 1) * Mth.clamp((i - c) / 0.15F, 0, 1), 9, t);
            default -> {
            }
        }
    }

    private static Attaque attaque(String clip, int vie) {
        for (Attaque a : Attaque.values()) {
            if (a.vie == vie && a.clip.equals(clip)) {
                return a;
            }
        }
        return null;
    }

    private static Vec3 main(KharZuul k, String piste, float c, float yaw) {
        float[] m = k.species().fxAt(k.clip() + piste, c);
        return m == null ? new Vec3(0, 1, 0) : k.fxWorld(m, yaw)[0].subtract(k.position());
    }

    private static float alea(int i, int graine) {
        int h = i * 374761393 + graine * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65536.0F;
    }

    private static int feu(float u) {
        return u < 0.30F ? OR : u < 0.66F ? BRAISE : u < 0.88F ? ROUGE : SANG;
    }

    // ------------------------------------------------------------------ the aura

    private static void braises(LightPart g, float a, boolean grand, float t) {
        if (a < 0.03F) {
            return;
        }
        float e = grand ? 1.0F : 0.52F;
        // the glow he stands in
        for (int i = 0; i < 3; i++) {
            g.light(new Vec3(0, (3.4 + 3.6 * i) * e, 0), i == 1 ? BRAISE : ROUGE, (185 + 14 * Mth.sin(3.1F * t + 2 * i)) * e, 0.42F * Math.min(a, 1.4F));
        }
        int n = (int) (Math.min(a, 1.5F) * (grand ? 150 : 90));
        for (int i = 0; i < n; i++) {
            float periode = 0.8F + 1.1F * alea(i, 1), x = t / periode + alea(i, 2), u = x % 1.0F;
            int tour = i + 131 * (int) x;
            float an = Mth.TWO_PI * alea(tour, 3) + 0.9F * u, bas = alea(tour, 4), rayon = (3.0F + 2.6F * alea(tour, 5) + 0.8F * u) * e;
            Vec3 p = new Vec3(Mth.cos(an) * rayon, (0.4F + 13.0F * bas + (2.2F + 4.0F * alea(tour, 6)) * u) * e, Mth.sin(an) * rayon);
            double d = p.distanceTo(g.eye);
            if (d < 2.5) {
                continue;
            }
            float s = (grand ? 6.5F : 3.6F) * (0.5F + 0.9F * alea(tour, 7)) * (1 - u) * Math.min(1, u * 9) * (float) Math.min(1, (d - 2.5) / 4);
            g.box(feu(u), p, s, s, s, new Matrix3f().rotateXYZ(2.1F * x, 3.3F * x, 1.7F * x));
            if (i % 5 == 0) {
                g.light(p, u < 0.5F ? BRAISE : ROUGE, s * 5.5F, 0.42F * (1 - u));
            }
        }
        // tongues that lick the sky, behind the shoulders and round the legs
        int m = (int) (Math.min(a, 1.5F) * 80);
        for (int i = 0; i < m; i++) {
            float x = t * (1.1F + 0.6F * alea(i, 8)) + alea(i, 9), u = x % 1.0F;
            int tour = i + 97 * (int) x;
            float an = Mth.TWO_PI * alea(tour, 10), y0 = 12.5F * alea(tour, 12), r = ((y0 > 6 ? 4.4F : 3.1F) + 1.1F * alea(tour, 11)) * e, y = y0 * e, h = (3.2F + 5.2F * alea(tour, 13)) * e * Mth.sin(Mth.PI * Math.min(1, u * 1.15F));
            Vec3 p = new Vec3(Mth.cos(an) * r, y + 1.6F * u * e, Mth.sin(an) * r);
            // round him and behind him: the fire never hides his gestures
            if (h < 0.1F || p.distanceTo(g.eye) < 4 || p.x * g.eye.x + p.z * g.eye.z > 0.30 * r * Math.hypot(g.eye.x, g.eye.z)) {
                continue;
            }
            Vec3 q = p.add(0.3 * Mth.sin(7 * t + i), h * 0.55, 0.3 * Mth.cos(6 * t + i)), z = p.add(0.5 * Mth.sin(5 * t + i), h, 0.5 * Mth.cos(6 * t + i));
            float w = (grand ? 13.0F : 6.5F) * (1 - 0.7F * u);
            g.line(ROUGE, p, q, w);
            g.line(BRAISE, p, p.lerp(q, 0.8), w * 0.5F);
            g.line(ROUGE, q, z, w * 0.5F);
        }
    }

    // ------------------------------------------------------------------ the blows

    /** The wake of a hand while it strikes. */
    private static void sillage(LightPart g, KharZuul k, String piste, float c, float a, float b, float yaw, boolean grand) {
        if (c < a || c > b + 0.22F) {
            return;
        }
        Vec3 avant = null;
        for (int i = 0; i <= 16; i++) {
            float x = c - 0.24F * i / 16;
            Vec3 p = x < a || x > b ? null : main(k, piste, x, yaw);
            if (p != null && avant != null && p.distanceToSqr(avant) > 1.0E-4) {
                float w = (grand ? 15.0F : 8.0F) * (1 - i / 16.0F);
                g.line(ROUGE, avant, p, w * 1.5F);
                g.line(i < 5 ? BLANC : OR, avant, p, w * 0.7F);
            }
            avant = p;
        }
    }

    /** A blow on the ground: rings that run, cracks that glow, shards thrown up. */
    private static void choc(LightPart g, KharZuul k, Vec3 main, float d, float force, float t) {
        if (d < 0 || d > 1.7F) {
            return;
        }
        Vec3 o = new Vec3(main.x, 0.12, main.z);
        for (int j = 0; j < 3; j++) {
            float x = d - 0.07F * j;
            if (x > 0 && x < 0.75F) {
                float u = x / 0.75F, r = (2 + 21 * (1 - (1 - u) * (1 - u))) * force * (1 - 0.13F * j);
                g.ring(o.add(0, 0.25 * j, 0), r * 16, new int[]{BLANC, OR, ROUGE}[j], (9 - 2 * j) * force * (1 - u), 44, 0, null);
            }
        }
        if (d < 0.3F) {
            g.light(o.add(0, 1.2, 0), OR, 150 * force * (0.4F + 2 * d), 1.5F * (1 - d / 0.3F));
        }
        for (int j = 0; j < 11; j++) {
            float an = Mth.TWO_PI * (j + 0.6F * alea(j, 20)) / 11, l = (6 + 11 * alea(j, 21)) * force * Math.min(1, d / 0.16F), w = 5.5F * force * Math.min(1, (1.7F - d) / 1.1F);
            Vec3 p = o;
            for (int q = 1; q <= 5; q++) {
                float b = an + 0.34F * (alea(j * 7 + q, 22) - 0.5F) * q;
                Vec3 z = o.add(Mth.cos(b) * l * q / 5, 0.02, Mth.sin(b) * l * q / 5);
                g.line(d < 0.18F ? BLANC : d < 0.7F ? BRAISE : ROUGE, p, z, w * (1.15F - q / 5.0F));
                p = z;
            }
        }
        for (int j = 0; j < 26 && d < 0.95F; j++) {
            float an = Mth.TWO_PI * alea(j, 23), v = (4 + 12 * alea(j, 24)) * force, u = d / 0.95F;
            Vec3 p = o.add(Mth.cos(an) * v * d, (9 + 11 * alea(j, 25)) * force * d - 13 * d * d, Mth.sin(an) * v * d);
            float s = 7 * force * (1 - u) * (float) Mth.clamp((p.distanceTo(g.eye) - 3) / 5, 0, 1);
            g.box(feu(u), p, s, s, s, new Matrix3f().rotateXYZ(5 * d + j, 7 * d, 3 * d));
        }
    }

    /** The thunderclap: walls of light that leave his palms straight ahead. */
    private static void claque(LightPart g, Vec3 o, float yaw, float d) {
        if (d < 0 || d > 0.8F) {
            return;
        }
        float r = yaw * Mth.DEG_TO_RAD;
        Vec3 av = new Vec3(-Mth.sin(r), 0, Mth.cos(r));
        Matrix3f m = new Matrix3f().rotateY(-r).rotateX(Mth.HALF_PI);
        for (int j = 0; j < 4; j++) {
            float x = d - 0.05F * j;
            if (x > 0 && x < 0.6F) {
                float u = x / 0.6F;
                g.ring(o.add(av.scale(26 * u)), (1.5F + 13 * (float) Math.sqrt(u)) * 16, new int[]{BLANC, OR, BRAISE, ROUGE}[j], 11 * (1 - u) * (1 - 0.15F * j), 40, 40 * u, m);
            }
        }
        if (d < 0.25F) {
            g.light(o, BLANC, 190 * (0.5F + 3 * d), 1.7F * (1 - d / 0.25F));
            for (int j = 0; j < 14; j++) {
                float a = Mth.TWO_PI * j / 14;
                Vec3 v = new Vec3(Mth.cos(a) * Mth.cos(r), Mth.sin(a), Mth.cos(a) * Mth.sin(r));
                g.line(BLANC, o.add(v.scale(10 * d + 1)), o.add(v.scale(44 * d + 2)), 7 * (1 - d / 0.25F));
            }
        }
    }

    /** The great blade falls: the ground opens straight ahead of him. */
    private static void lame(LightPart g, float yaw, float d) {
        if (d < 0 || d > 1.9F) {
            return;
        }
        float r = yaw * Mth.DEG_TO_RAD, loin = 44 * Math.min(1, d / 0.2F), e = Math.min(1, (1.9F - d) / 1.3F);
        Vec3 av = new Vec3(-Mth.sin(r), 0, Mth.cos(r)), co = new Vec3(av.z, 0, -av.x), p = av.scale(5).add(0, 0.14, 0);
        for (int j = 1; j <= 14; j++) {
            Vec3 q = av.scale(5 + (loin - 5) * j / 14).add(co.scale(1.5 * (alea(j, 30) - 0.5))).add(0, 0.14, 0);
            g.line(ROUGE, p, q, 26 * e);
            g.line(d < 0.3F ? BLANC : OR, p, q, 11 * e);
            if (d < 0.7F) {
                g.line(BRAISE, q, q.add(co.scale((alea(j, 31) - 0.5) * 3)).add(0, (5 + 9 * alea(j, 32)) * Mth.sin(Mth.PI * d / 0.7F), 0), 9 * (1 - d / 0.7F));
            }
            p = q;
        }
    }

    /** Light in his hands while he calls the sky. */
    private static void mains(LightPart g, KharZuul k, float c, float i, float yaw, float t) {
        float e = Mth.clamp(c / 0.7F, 0, 1) * Mth.clamp((i + 0.6F - c) / 0.6F, 0, 1);
        if (e < 0.02F) {
            return;
        }
        for (String m : new String[]{"@main_g", "@main_d"}) {
            charge(g, main(k, m, c, yaw), e, 5, t);
        }
    }

    /** What the air gives up runs into a point that swells. */
    private static void charge(LightPart g, Vec3 o, float e, float rayon, float t) {
        if (e < 0.02F) {
            return;
        }
        for (int i = 0; i < 26; i++) {
            float x = t * (1.5F + alea(i, 40)) + alea(i, 41), u = x % 1.0F;
            int tour = i + 53 * (int) x;
            float a = Mth.TWO_PI * alea(tour, 42), b = Mth.PI * (alea(tour, 43) - 0.5F), r = rayon * (1 - u * u);
            Vec3 v = new Vec3(Mth.cos(a) * Mth.cos(b), Mth.sin(b), Mth.sin(a) * Mth.cos(b));
            g.line(u > 0.6F ? BLANC : BRAISE, o.add(v.scale(r)), o.add(v.scale(Math.max(0, r - rayon * 0.25F))), 3.0F * e * u);
        }
        g.light(o, BRAISE, 16 * rayon * (0.35F + 0.4F * e) * (1 + 0.08F * Mth.sin(31 * t)), 1.2F * e);
        g.light(o, BLANC, 7 * rayon * e, 1.6F * e);
    }

    /** The ray of the Black Heart. */
    private static void rayon(LightPart g, KharZuul k, float c, float yaw, float t) {
        Vec3 o = main(k, "@main_g", c, yaw).add(main(k, "@main_d", c, yaw)).scale(0.5);
        if (c < 3.2F) {
            charge(g, o, Mth.clamp((c - 0.7F) / 2.2F, 0, 1), 13, t);
            return;
        }
        if (c > 6.25F) {
            return;
        }
        Vec3 fin = k.visee().subtract(k.position()), d = fin.subtract(o);
        double l = d.length();
        if (l < 1 || l > 120) {
            return;
        }
        Vec3 n = d.scale(1 / l);
        float e = Mth.clamp((c - 3.2F) / 0.12F, 0, 1) * Mth.clamp((6.25F - c) / 0.2F, 0, 1) * (1 + 0.10F * Mth.sin(47 * t));
        // whoever stands in it still sees him: the light thins out round the eyes
        Vec3 pres = o.add(d.scale(Mth.clamp(g.eye.subtract(o).dot(d) / (l * l), 0, 1)));
        g.fade = (float) Mth.clamp(g.eye.distanceTo(pres) / 9, 0.22, 1);
        g.line(ROUGE, o, fin, 46 * e);
        g.line(BRAISE, o, fin, 33 * e);
        g.line(OR, o, fin, 21 * e);
        g.line(BLANC, o, fin, 11 * e);
        Matrix3f m = new Matrix3f().rotateY((float) Math.atan2(n.x, n.z)).rotateX((float) Math.acos(Mth.clamp(n.y, -1, 1)));
        for (int j = 0; j < 7; j++) {
            float s = (j / 7.0F + 1.7F * t) % 1.0F;
            g.ring(o.add(d.scale(s)), (2.0F + 1.4F * s) * 16 * e, j % 2 == 0 ? OR : ROUGE, 4 * e * Mth.sin(Mth.PI * s), 26, 300 * t, m);
        }
        for (int j = 0; j < 3; j++) {
            Vec3 avant = null;
            for (int i = 0; i <= 26; i++) {
                float s = i / 26.0F, a = 11 * s - 15 * t + 2.094F * j;
                Vector3f w = m.transform(new Vector3f(Mth.cos(a), 0, Mth.sin(a)).mul((1.7F + 0.5F * Mth.sin(5 * s + 9 * t)) * e));
                Vec3 p = o.add(d.scale(s)).add(w.x, w.y, w.z);
                if (avant != null) {
                    g.line(BRAISE, avant, p, 3.2F * e);
                }
                avant = p;
            }
        }
        Vec3 sol = fin.add(0, 0.2, 0);
        g.light(sol.add(0, 1, 0), OR, 120 * e, 1.5F);
        g.light(o, BLANC, 70 * e, 1.7F);
        for (int j = 0; j < 3; j++) {
            float u = (2.6F * t + j / 3.0F) % 1.0F;
            g.ring(sol, (1 + 8 * u) * 16, j == 0 ? BLANC : BRAISE, 7 * (1 - u), 34, 0, null);
        }
        for (int j = 0; j < 22; j++) {
            float u = (2.2F * t + alea(j, 50)) % 1.0F, a = Mth.TWO_PI * alea(j, 51) + 2.4F * (int) (2.2F * t);
            Vec3 p = sol.add(Mth.cos(a) * 7 * u, 6 * u * (1 - u) * (2 + 2 * alea(j, 52)), Mth.sin(a) * 7 * u);
            float s = 8 * (1 - u) * (float) Mth.clamp((p.distanceTo(g.eye) - 4) / 6, 0, 1);
            g.box(feu(u), p, s, s, s, new Matrix3f().rotateXYZ(9 * u, 7 * u, j));
        }
    }

    /**
     * The hammer: threads from the hole to his hand; then the hole goes into the head, rings close in on him and lightning runs along the
     * handle; then the pillar, the wave that crosses the whole arena, and the ground that stays open.
     */
    private static void marteau(LightPart g, KharZuul k, float c, float i, float yaw, float partial, float t) {
        Vec3 trou = new Vec3(0, k.trouHaut(partial), 0), tete = main(k, "@marteau", Math.min(c, 6.9F), yaw), sol = main(k, "@marteau", i, yaw).multiply(1, 0, 1).add(0, 0.15, 0);
        float d = c - i;
        if (c > 0.2F && c < 1.3F) {
            float e = Mth.sin(Mth.PI * (c - 0.2F) / 1.1F);
            Vec3 m = main(k, "@main_d", c, yaw);
            for (int j = 0; j < 3; j++) {
                Vec3 avant = null;
                for (int q = 0; q <= 14; q++) {
                    float s = q / 14.0F, a = 7 * s + 3 * t + 2.09F * j, r = 1.1F * Mth.sin(Mth.PI * s);
                    Vec3 p = m.lerp(trou, s).add(Mth.cos(a) * r, 0, Mth.sin(a) * r);
                    if (avant != null) {
                        g.line(j == 0 ? OR : BRAISE, avant, p, 3.2F * e);
                    }
                    avant = p;
                }
            }
        }
        if (c > 1.15F && c < 1.55F) {
            g.light(main(k, "@main_d", c, yaw), BLANC, 110 * (0.5F + 2 * (c - 1.15F)), 1.6F * (1 - (c - 1.15F) / 0.4F));
        }
        float monte = Mth.clamp((c - 2.15F) / 1.5F, 0, 1) * Mth.clamp((i - c) / 0.06F, 0, 1);
        if (monte > 0.02F) {
            charge(g, tete, monte, 15, t);
            g.light(tete, OR, 150 * monte * (1 + 0.1F * Mth.sin(37 * t)), 1.1F * monte);
            float u = Mth.clamp((c - 2.15F) / (i - 2.15F), 0, 1), f = 6.5F * (float) Math.pow(u, 1.8);
            for (int j = 0; j < 6; j++) {
                float s = (f + j / 6.0F) % 1.0F;
                g.ring(new Vec3(0, 0.15, 0), (4 + 60 * (float) Math.pow(1 - s, 1.35)) * 16, s > 0.7F ? BLANC : s > 0.35F ? OR : ROUGE, (4 + 7 * s) * monte * (0.4F + 0.6F * u), 64, 0, null);
            }
            g.ring(sol, 6.4F * 16 * Math.min(1, monte * 2), c > i - 0.5F ? BLANC : ROUGE, 6 * monte, 40, 40 * t, null);
            for (int j = 0; j < 2 + (int) (5 * u); j++) {
                eclair(g, tete, (int) (t * 15) * 7 + j, 7 + 9 * u, 3.4F * monte);
            }
        }
        if (d > -0.22F && d < 0.2F) {
            sillage(g, k, "@marteau", c, i - 0.24F, i + 0.02F, yaw, true);
        }
        if (d < 0 || d > 5) {
            return;
        }
        if (d < 0.9F) {
            float e = (float) Math.pow(1 - d / 0.9F, 1.4);
            Vec3 haut = sol.add(0, 120, 0);
            for (int j = 0; j < 4; j++) {
                g.line(new int[]{ROUGE, BRAISE, OR, BLANC}[j], sol, haut, new float[]{150, 108, 68, 34}[j] * e * (1 + 0.07F * Mth.sin(47 * t + j)));
            }
            g.light(sol.add(0, 2, 0), OR, 420 * (0.4F + d), 1.7F * e);
            for (int j = 0; j < 3; j++) {
                g.ring(sol.add(0, 10 + 13 * j + 15 * d, 0), (4 + (56 - 11 * j) * d) * 16, new int[]{OR, BRAISE, ROUGE}[j], (15 - 3 * j) * e, 48, 0, null);
            }
        }
        float r = 2 + 84 * d;
        if (r < 100) {
            // the wave: walls of fire one behind the other, and torn stone that burns at the crest
            float e = Mth.clamp(1.25F - r / 90, 0, 1);
            for (int j = 0; j < 5; j++) {
                float q = r - 2.2F * j;
                if (q > 1) {
                    g.ring(sol.add(0, 0.2 + 0.8 * (4 - j) * e, 0), q * 16, new int[]{OR, BRAISE, BRAISE, ROUGE, SANG}[j], (20 - 2.5F * j) * e * (float) Mth.clamp(0.35 + Math.abs(q - Math.hypot(g.eye.x - sol.x, g.eye.z - sol.z)) / 14, 0.35, 1), 88, 0, null);
                }
            }
            for (int j = 0; j < 120; j++) {
                float a = Mth.TWO_PI * (j + 0.7F * alea(j, 70)) / 120, q = r - 2.5F * alea(j, 71), h = (1.0F + 3.4F * alea(j, 72)) * e;
                Vec3 p = sol.add(Mth.cos(a) * q, h * 0.7, Mth.sin(a) * q);
                double loin = p.distanceTo(g.eye);
                if (loin > 3) {
                    float s = (9 + 15 * alea(j, 73)) * e * (float) Math.min(1, (loin - 3) / 5);
                    g.box(feu(alea(j, 74)), p, s, s * 1.5F, s, new Matrix3f().rotateXYZ(6 * d + j, a, 4 * d));
                }
            }
        }
        // cracks across the arena, that cool slowly
        float fini = Mth.clamp((5 - d) / 2.2F, 0, 1);
        for (int j = 0; j < 13; j++) {
            float an = Mth.TWO_PI * (j + 0.55F * alea(j, 80)) / 13;
            Vec3 p = sol.add(Mth.cos(an) * 2, 0, Mth.sin(an) * 2);
            float fait = 2;
            for (int q = 0; q < 16 && fait < r; q++) {
                float pas = 2.2F + 1.6F * alea(j * 31 + q, 81), b = an + 0.85F * (alea(j * 31 + q, 82) - 0.5F), l = Math.min(pas, r - fait), w = (10 * (1 - q / 17.0F) + 1.6F) * fini;
                Vec3 z = p.add(Mth.cos(b) * l, 0, Mth.sin(b) * l);
                g.line(d < 0.35F ? BLANC : d < 1.5F ? OR : BRAISE, p, z, w * (d < 0.35F ? 0.9F : 0.55F));
                g.line(ROUGE, p, z, w);
                if (alea(j * 31 + q, 83) < 0.45F) {
                    float x = b + (alea(j * 31 + q, 84) < 0.5F ? -0.9F : 0.9F), m = 1.6F + 3 * alea(j * 31 + q, 85);
                    g.line(d < 1.0F ? BRAISE : ROUGE, z, z.add(Mth.cos(x) * m, 0, Mth.sin(x) * m), w * 0.5F);
                }
                p = z;
                fait += pas;
            }
        }
        for (float x : new float[]{5.78F, 6.34F}) {
            choc(g, k, sol, c - x, 0.55F, t);
        }
    }

    /** A bolt that jumps out of a point. */
    private static void eclair(LightPart g, Vec3 o, int graine, float l, float w) {
        float a = Mth.TWO_PI * alea(graine, 90), b = 2.2F * (alea(graine, 91) - 0.62F);
        Vec3 v = new Vec3(Mth.cos(a) * Mth.cos(b), Mth.sin(b), Mth.sin(a) * Mth.cos(b)), p = o.add(v.scale(3));
        for (int q = 1; q <= 5; q++) {
            Vec3 z = o.add(v.scale(3 + l * q / 5)).add((alea(graine * 7 + q, 92) - 0.5F) * 3.2, (alea(graine * 7 + q, 93) - 0.5F) * 3.2, (alea(graine * 7 + q, 94) - 0.5F) * 3.2);
            g.line(ROUGE, p, z, w * 2 * (1.2F - q / 5.0F));
            g.line(BLANC, p, z, w * (1.2F - q / 5.0F));
            p = z;
        }
    }

    /** Annihilation: the sky pours into the hole, then everything comes out of it. */
    private static void fin(LightPart g, KharZuul k, float c, float i, float partial, float t) {
        Vec3 trou = new Vec3(0, k.trouHaut(partial), 0);
        float monte = Mth.clamp((c - 0.4F) / 2.0F, 0, 1) * Mth.clamp((i - c) / 0.12F, 0, 1), d = c - i;
        if (monte > 0.02F) {
            for (int j = 0; j < 54; j++) {
                float x = t * (0.9F + 0.6F * alea(j, 60)) + alea(j, 61), u = x % 1.0F;
                int tour = j + 71 * (int) x;
                float a = Mth.TWO_PI * alea(tour, 62) + 1.6F * u, r = 46 * (1 - u) * (1 - u) + 3;
                Vec3 p = trou.add(Mth.cos(a) * r, (alea(tour, 63) - 0.75F) * 26 * (1 - u), Mth.sin(a) * r), q = trou.add(Mth.cos(a + 0.10F) * r * 0.82, (alea(tour, 63) - 0.75F) * 26 * (1 - u) * 0.82, Mth.sin(a + 0.10F) * r * 0.82);
                g.line(u > 0.7F ? BLANC : u > 0.4F ? OR : ROUGE, p, q, 5.5F * monte * u);
            }
            g.light(trou, BRAISE, 230 * monte, 1.2F * monte);
        }
        if (d > 0 && d < 3.4F) {
            float f = Mth.clamp(d / 0.1F, 0, 1) * Mth.clamp((3.4F - d) / 0.8F, 0, 1);
            Vec3 bas = new Vec3(0, 0.2, 0);
            for (int j = 0; j < 4; j++) {
                g.line(new int[]{ROUGE, BRAISE, OR, BLANC}[j], trou, bas, new float[]{130, 95, 62, 32}[j] * f * (1 + 0.06F * Mth.sin(39 * t + j)));
            }
            for (int j = 0; j < 6; j++) {
                float x = d - 0.42F * j;
                if (x > 0 && x < 1.5F) {
                    float u = x / 1.5F;
                    g.ring(bas.add(0, 0.3 + 0.5 * j, 0), (3 + 62 * u) * 16, new int[]{BLANC, OR, BRAISE}[j % 3], 20 * (1 - u), 72, 0, null);
                }
            }
            g.light(trou, BLANC, 300 * f, 1.6F * f);
        }
    }
}
