package dev.behemothmoon.client.fx;

import dev.behemothmoon.client.ScreenShake;
import dev.behemothmoon.kharzuul.KharZuul;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Between his two lives: the hole opens above him, the sky falls, and every stone of it comes to him. Everything is drawn from the
 * clip's time alone: the same for everyone, and nothing to send.
 */
final class KharZuulTransformation {

    /** Seconds since the fall: the hole opens, the first stones leave the sky, the last one lands. */
    private static final float CHUTE = 11.292F, OUVRE = 6.0F, PREMIERE = 8.6F, DERNIERE = 17.6F;
    private static final int PIERRES = 150, ETOILES = 70, DEBRIS = 46;

    private KharZuulTransformation() {
    }

    private static float instant(KharZuul k, String clip, float c) {
        return clip.equals("chute") ? c : clip.equals("renaissance") ? CHUTE + c : 30;
    }

    static void tick(KharZuul k) {
        String clip = k.clip().substring(KharZuul.PRE.length());
        float t = instant(k, clip, KharZuulScene.depuis(k, 0));
        if (t < OUVRE || t > DERNIERE + 1) {
            return;
        }
        var r = k.getRandom();
        if (r.nextFloat() < (t < PREMIERE ? 0.05F : 0.13F)) {
            double a = r.nextDouble() * Math.PI * 2;
            KharZuulScene.tonnerre(0.45F + 0.5F * r.nextFloat(), new Vec3(Math.cos(a), 0.15 + 0.5 * r.nextDouble(), Math.sin(a)).normalize());
        }
        var p = Minecraft.getInstance().player;
        if (t > PREMIERE && k.tickCount % 6 == 0 && p != null) {
            ScreenShake.start((float) (0.55 * Mth.clamp(1.3 - p.distanceTo(k) / 50, 0.15, 1)), 9);
        }
    }

    /** Where a stone lands on him: anywhere on the body he has at that instant. */
    private static Vec3 corps(KharZuul k, Vec3 o, int i, float t) {
        // (he kneels, then he grows: from two blocks of heart height to ten)
        float u = KharZuulScene.doux((t - 10.4F) / 5.0F), haut = Mth.lerp(u, 3.6F, 15.0F), large = Mth.lerp(u, 1.4F, 3.6F);
        double a = 6.283 * KharZuulScene.alea(i, 201), y = haut * (0.10 + 0.86 * KharZuulScene.alea(i, 202));
        Vec3 f = Vec3.directionFromRotation(0, k.yBodyRot);
        return o.add(f.scale(1.6)).add(Math.cos(a) * large * KharZuulScene.alea(i, 203), y, Math.sin(a) * large * KharZuulScene.alea(i, 203));
    }

    static void dessiner(KharZuulScene.Pinceau g, KharZuul k, String clip, float c, float partial) {
        float t = instant(k, clip, c);
        if (t < OUVRE - 0.5F || t > 24) {
            return;
        }
        Vec3 o = k.getPosition(partial), trou = k.trouLieu(partial);
        float r = Math.max(0.1F, k.trouVue());
        // the falling stars: the whole sky, on one same slant, faster and faster
        float pluie = KharZuulScene.doux((t - OUVRE) / 1.5F) * (1 - KharZuulScene.doux((t - 19) / 3));
        for (int i = 0; i < ETOILES * pluie; i++) {
            float periode = 1.5F + 1.6F * KharZuulScene.alea(i, 211), x = g.t / periode + KharZuulScene.alea(i, 212), u = x % 1.0F, duree = 0.75F + 0.5F * KharZuulScene.alea(i, 213), vie = u * periode;
            if (vie > duree) {
                continue;
            }
            int n = i + 173 * (int) x;
            Vec3 v = new Vec3(0.55, -0.62 - 0.3 * KharZuulScene.alea(n, 214), -0.32).normalize().scale(95 + 50 * KharZuulScene.alea(n, 215));
            Vec3 p = o.add(-95 + 150 * KharZuulScene.alea(n, 216), 70 + 34 * KharZuulScene.alea(n, 217), -80 + 175 * KharZuulScene.alea(n, 218)).add(v.scale(vie));
            float e = Math.min(1, vie / 0.1F) * Mth.clamp((duree - vie) / 0.2F, 0, 1);
            double gros = 0.35 + 0.75 * KharZuulScene.alea(n, 219);
            g.ruban(p.subtract(v.scale(0.16)), p, gros * 0.8, gros, 0, 1, 1, 1, 1, e, 6, n, 26);
            g.lueur(p, gros * 2.6, 1.0F, 0.42F, 0.12F, 0.8F * e, 0.2F);
        }
        // the stones that make him: from all over the sky, each to its place
        float fin = KharZuulScene.doux((t - PREMIERE + 1.4F) / 0.5F);
        for (int i = 0; i < PIERRES && fin > 0; i++) {
            // few at first, a storm of them at the end
            float quand = PREMIERE + (DERNIERE - PREMIERE) * (float) Math.pow(i / (float) PIERRES, 0.72), vol = 1.35F + 0.5F * KharZuulScene.alea(i, 221), u = 1 - (quand - t) / vol;
            if (u < 0 || t > quand + 0.55F) {
                continue;
            }
            Vec3 but = corps(k, o, i, quand);
            double a = 6.283 * KharZuulScene.alea(i, 222), taille = 0.55 + 1.25 * Math.pow(KharZuulScene.alea(i, 224), 2);
            if (u < 1) {
                Vec3 d = new Vec3(Math.cos(a) * 0.9, 0.55 + 0.75 * KharZuulScene.alea(i, 223), Math.sin(a) * 0.9).normalize();
                double l = 88 * (1 - Math.pow(u, 1.55)), l2 = 88 * (1 - Math.pow(Math.max(0, u - 0.05F), 1.55));
                Vec3 p = but.add(d.scale(l));
                g.meteore(p, d.scale(-1), taille, Mth.clamp((l2 - l) * 2.4, 3, 15), Math.min(1, u * 5), i, true);
            } else {
                float v = (t - quand) / 0.55F;
                g.lueur(but, taille * (2.4 + 5 * v), 1.0F, 0.66F, 0.30F, 1 - v, 0.35F);
                g.panneau(but, taille * 5, taille * 5, 1, Math.max(0.05F, 0.92F * (float) Math.sqrt(v)), 0.9F, 0, 0.9F * (1 - v), 14, i, 20);
                for (int j = 0; j < 4; j++) {
                    double b = 6.283 * KharZuulScene.alea(i * 5 + j, 225), w = 5 + 7 * KharZuulScene.alea(i * 5 + j, 226);
                    g.roche(but.add(Math.cos(b) * w * v, (4 - 9 * v) * v * 2, Math.sin(b) * w * v), 0.22 + 0.25 * KharZuulScene.alea(j, 227), 9 * v + j, 1, 1, i + j);
                }
            }
        }
        // what lies on the ground goes up into the hole, round and round
        float monte = KharZuulScene.doux((t - OUVRE - 0.4F) / 1.2F) * (1 - KharZuulScene.doux((t - 18) / 1.0F));
        for (int i = 0; i < DEBRIS * monte; i++) {
            float x = g.t / (2.1F + 1.3F * KharZuulScene.alea(i, 231)) + KharZuulScene.alea(i, 232), u = x % 1.0F;
            int n = i + 97 * (int) x;
            double a = 6.283 * KharZuulScene.alea(n, 233) + 5.5 * u * u, d = Mth.lerp(Math.pow(u, 0.8), 6 + 13 * KharZuulScene.alea(n, 234), r * 0.6), y = Mth.lerp(u * u, 0.2, trou.y - o.y);
            Vec3 p = o.add(Math.cos(a) * d, y, Math.sin(a) * d);
            double s = (0.3 + 0.55 * KharZuulScene.alea(n, 235)) * (1 - 0.6 * u);
            g.roche(p, s, g.t * 2.4F + i, Math.min(1, 6 * u) * Math.min(1, 8 * (1 - u)), 0.35F + 0.65F * u, n);
        }
        // and the hole pours itself into him
        float verse = KharZuulScene.doux((t - 11.6F) / 1.0F) * (1 - KharZuulScene.doux((t - 17.2F) / 0.8F));
        Vec3 coeur = corps(k, o, 7, t).multiply(0, 1, 0).add(o.add(Vec3.directionFromRotation(0, k.yBodyRot).scale(1.4)).multiply(1, 0, 1));
        if (verse > 0.02F) {
            Vec3 h = trou.add(0, -r * 0.9, 0);
            double w = (0.8 + 0.9 * verse) * (1 + 0.1 * Mth.sin(g.t * 31));
            g.ruban(h, coeur, w * 1.5, w * 0.8, 0, (float) h.distanceTo(coeur), 1, 1, 1, verse, 13, 5, 0);
            g.lueur(coeur, 7 * verse, 1.0F, 0.42F, 0.12F, 0.8F * verse, 0.3F);
        }
        // lightning from the hole to the ground around him, and to him
        if (t > OUVRE + 0.6F && t < 18.4F) {
            int n = (int) (g.t * 7), pas = t < PREMIERE ? 3 : 2;
            float dans = (g.t * 7) % 1.0F;
            for (int j = 0; j < 3; j++) {
                int s = n * 3 + j;
                if (s % pas == 0) {
                    double a = 6.283 * KharZuulScene.alea(s, 241), d = 3 + 12 * KharZuulScene.alea(s, 242);
                    Vec3 q = j == 0 ? coeur : o.add(Math.cos(a) * d, 0.1, Math.sin(a) * d), h = trou.add(Math.cos(a) * r * 0.9, -0.3 * r, Math.sin(a) * r * 0.9);
                    g.foudre(h, q, 0.16 + 0.10 * KharZuulScene.alea(s, 243), 1.5, 9, 1.0F, 0.26F, 0.16F, 1 - dans * 0.8F, s);
                    if (j != 0) {
                        g.lueur(q.add(0, 0.6, 0), 3.2, 1.0F, 0.40F, 0.22F, 1 - dans, 0.3F);
                    }
                }
            }
        }
        // rings that run to him along the ground
        for (int i = 0; i < 3 && t > OUVRE + 0.5F && t < 18; i++) {
            float x = (g.t * 0.55F + i / 3.0F) % 1.0F;
            g.sol(o, 26 * (1 - x) + 1.5, 0.89F, 0.7F, 0, 0.75F * Math.min(1, 4 * x) * Math.min(1, 5 * (1 - x)), 15, i, 60);
        }
    }
}
