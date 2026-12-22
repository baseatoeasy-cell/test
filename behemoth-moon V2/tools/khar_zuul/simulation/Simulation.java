import dev.behemothmoon.kharzuul.*;
import java.util.*;

/** Thousands of fights between his mind and players of every kind, on a flat ring, without the game. */
public class Simulation {
    static final double[] DUREE = {2.79, 3.67, 3.54, 3.29, 2.75, 4.0, 3.17, 3.71, 3.88, 6.2, 6.5, 3.25, 3.0, 2.29, 2.62, 5.79, 8.25, 3.33, 3.33, 5.54, 6.7, 4.5, 7.21, 8.58};
    static final int[] MARTEAUX = new int[4], APPELS = new int[4];
    enum Joueur { MELEE, ARCHER, TOURNEUR, BUVEUR, BOUCLIER, CACHE, FUYARD, ESQUIVE_GAUCHE, TRIO }

    public static void main(String[] x) {
        int n = x.length > 0 ? Integer.parseInt(x[0]) : 400;
        for (int vie = 1; vie <= 2; vie++) {
            System.out.println("==== vie " + vie);
            for (Joueur j : Joueur.values()) {
                int[] compte = new int[Attaque.values().length];
                double[] pire = {0}, tenu = {0}, total = {0}, hors = {0};
                int[] doubles = {0}, coups = {0}, touches = {0}, fige = {0};
                for (int k = 0; k < n; k++) {
                    combat(vie, j, new Random(1000L * vie + 77L * j.ordinal() + k), compte, pire, tenu, total, hors, doubles, coups, touches, fige);
                }
                StringBuilder s = new StringBuilder();
                for (Attaque a : Attaque.values()) {
                    if (a.vie == vie) {
                        s.append(String.format(" %s %.0f%%", a.name().toLowerCase(), 100.0 * compte[a.ordinal()] / Math.max(1, coups[0])));
                    }
                }
                System.out.printf("%-15s%s%n%15s attaques/min %.1f | touche %.0f%% | meme attaque deux fois %d | hors portee %.1f%% | plus longue attente %.1f s | deux prises a la suite %d%n", j, s, "",
                        coups[0] / total[0] * 60, 100.0 * touches[0] / coups[0], doubles[0], 100 * hors[0] / coups[0], pire[0], fige[0]);
            }
        }
        System.out.println("par combat, marteau en phases 4 5 6 : " + Arrays.toString(Arrays.stream(MARTEAUX).skip(1).mapToDouble(v -> v / (double) (n * Joueur.values().length)).toArray()) + "  appels des wyvernes : " + Arrays.toString(Arrays.stream(APPELS).skip(1).mapToDouble(v -> v / (double) (n * Joueur.values().length)).toArray()));
    }

    static void combat(int vie, Joueur j, Random r, int[] compte, double[] pire, double[] tenu, double[] total, double[] hors, int[] doubles, int[] coups, int[] touches, int[] fige) {
        Cerveau c = new Cerveau();
        double bx = 0, bz = 0, cap = 0, px = 0, pz = 14, vx = 0, vz = 0, sante = 1;
        int phase = 1, fin = -1, debut = 0, dernierCoup = 0, morts = 0, finMorts = 0, ombres = 0, finOmbres = 0, ailes = 0, finAiles = 0, dernierFige = -999;
        double immobile = 0, derriere = 0, cache = 0, loin = 0;
        Attaque a = null, prec = null;
        boolean juge = false;
        int nb = j == Joueur.TRIO ? 3 : 1;
        for (int t = 0; t < 20 * 240; t++) {
            sante -= 1.0 / (20 * 240);
            int p = sante > .70 ? 1 : sante > .35 ? 2 : 3;
            if (p != phase) {
                phase = p;
                c.souffle(t, 1.5);
            }
            morts = t < finMorts ? 4 : 0;
            ombres = t < finOmbres ? 2 : 0;
            ailes = t < finAiles ? Cerveau.ailes(phase) : 0;
            // the player
            double dx = px - bx, dz = pz - bz, d = Math.hypot(dx, dz), wx = 0, wz = 0;
            boolean soigne = j == Joueur.BUVEUR && t % 160 < 32, bouclier = j == Joueur.BOUCLIER && t % 60 < 45, tire = j == Joueur.ARCHER, visible = j != Joueur.CACHE || t % 400 < 120;
            double veut = switch (j) { case MELEE, BOUCLIER, ESQUIVE_GAUCHE, TRIO -> 4; case ARCHER -> 24; case TOURNEUR -> 5; case BUVEUR -> 10; case CACHE -> 15; case FUYARD -> 60; };
            double s = d < veut - 1 ? 1 : d > veut + 1 ? -1 : 0, vit = soigne ? 1.2 : 4.4;
            wx = s * dx / d; wz = s * dz / d;
            if (j == Joueur.TOURNEUR || j == Joueur.TRIO && t % 80 < 40) { wx += dz / d; wz -= dx / d; }
            boolean alerte = a != null && t - debut > (j == Joueur.ESQUIVE_GAUCHE ? 6 : 12) && (t - debut) / 20.0 < a.impact && r.nextInt(100) < 70;
            if (alerte && j != Joueur.CACHE) { double g = j == Joueur.ESQUIVE_GAUCHE ? 1 : (t / 50) % 2 * 2 - 1; wx = g * dz / d; wz = -g * dx / d; vit = 5.6; }
            double l = Math.hypot(wx, wz);
            if (l > 1e-6) { wx *= vit / l; wz *= vit / l; }
            vx += (wx - vx) * .3; vz += (wz - vz) * .3;
            px += vx / 20; pz += vz / 20;
            double R = Math.hypot(px, pz);
            if (R > 40) { px *= 40 / R; pz *= 40 / R; }
            dx = px - bx; dz = pz - bz; d = Math.max(.3, Math.hypot(dx, dz));
            double vers = Math.toDegrees(Math.atan2(dx, dz)), ang = Math.IEEEremainder(vers - cap, 360), v = Math.hypot(vx, vz), recul = (vx * dx + vz * dz) / d;
            immobile = v < .6 ? immobile + .05 : 0; derriere = Math.abs(ang) > 100 ? derriere + .05 : 0; cache = visible ? 0 : cache + .05; loin = d > 20 ? loin + .05 : 0;
            Vue w = new Vue(t, vie, phase, sante, d, ang, 0, v, recul, visible, true, bouclier, soigne, tire, nb, nb == 3 ? (d < 10 ? 2 : 1) : d < 10 ? 1 : 0, nb == 3 ? 10 : 0, morts, ombres, ailes, d < 6 && t % 90 < 50 ? 2 : 0, tire && d > 10 ? 2 : 0, immobile, derriere, cache, loin, true);
            if (a != null) {
                double e = (t - debut) / 20.0;
                if (!juge && e >= a.impact) {
                    juge = true;
                    boolean ok = Math.abs(ang) < 30 && d < a.max && r.nextInt(100) < (a.mecanique() ? 30 : alerte ? 25 : 60);
                    if (ok) { c.touche(a); touches[0]++; } else c.esquive(vx * dz - vz * dx > 0 ? 1 : -1, j == Joueur.ESQUIVE_GAUCHE ? .3 : .7);
                }
                if (e < a.impact - .2) cap += Math.max(-6, Math.min(6, ang));
                if (t >= fin) { c.fini(t, phase, false, r::nextDouble); a = null; dernierCoup = t; }
                continue;
            }
            Attaque n = c.choisir(w, r::nextDouble);
            if (n != null && (Math.abs(ang) < 45 || n == Attaque.TAILLE || n.mecanique())) {
                if (n == prec) doubles[0]++;
                if (n.fige && t - dernierFige < 40) fige[0]++;
                if (n.fige) dernierFige = t;
                if (d < n.min - 3.01 || d > n.max + 1.51) hors[0]++;
                pire[0] = Math.max(pire[0], (t - dernierCoup) / 20.0);
                c.lance(n, t, phase); a = n; prec = n.mecanique() ? prec : n; debut = t; juge = false; fin = t + (int) (DUREE[n.ordinal()] * 20 / n.rythme(1 + Deroule.BONUS[phase - 1])); if (n == Attaque.MARTEAU) MARTEAUX[phase]++; if (n == Attaque.AILES) APPELS[phase]++; compte[n.ordinal()]++; coups[0]++;
                if (n == Attaque.RELEVE) finMorts = fin + 500;
                if (n == Attaque.OMBRES) finOmbres = fin + 600;
                if (n == Attaque.AILES) finAiles = fin + 900;
                if (n == Attaque.SAUT || n == Attaque.PIQUE || n == Attaque.ESTOC || n == Attaque.NUIT) { double k = Math.max(0, d - 3) / d; bx += dx * k; bz += dz * k; }
                continue;
            }
            cap += Math.max(-8, Math.min(8, ang));
            if (c.allure(w) != Cerveau.Allure.TENIR) { double q = (vie == 1 ? 3.75 : 4.25) * (1 + Deroule.BONUS[phase - 1]) / 20; bx += dx / d * q; bz += dz / d * q; } else tenu[0] += .05;
        }
        total[0] += 240;
    }
}
