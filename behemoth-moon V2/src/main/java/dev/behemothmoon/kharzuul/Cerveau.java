package dev.behemothmoon.kharzuul;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.DoubleSupplier;

/**
 * Khar'Zuul's mind. He gives every attack he knows a mark for the situation in front of him, draws among the three best,
 * remembers what missed, how the target dodges, and changes his mind accordingly. No Minecraft class: the same code is
 * run against thousands of simulated fights before it meets a player.
 */
public final class Cerveau {

    /** How he moves between two attacks. */
    public enum Allure { TENIR, MARCHER, CONTOURNER }

    /** One player as he judges them when he picks his target. */
    public record Rival(UUID id, double distance, double degats, boolean soigne, boolean visible, double sante) {
    }

    private static final class Souvenir {
        int pret;
        boolean vu;
        double lances = 1.0, touches = 0.5;
    }

    private final Map<Attaque, Souvenir> memoire = new EnumMap<>(Attaque.class);
    private Attaque derniere, avant, encoreAvant;
    private int pause, dernierFige = -1000, prochaineCible;
    private int enchaine;
    /** The side of the last dodges: +1 his left, -1 his right. */
    private int cote, suite;
    /** Share of the warning the target lets pass before moving (1: at the last moment). */
    private double patience = 0.6;
    /** Phases of the second life in which the hammer has fallen, and in which the wyverns were called: once each, never more. */
    private int marteaux, appels, vols;
    /** Blows struck close to you since he last used his bow or his fire. */
    private int pres;
    /** How hard he fights: shorter rests, and attacks of the phases to come. */
    private double repos = 1;
    private int avance;
    /** What is left of him when he asks for the hammer, and when he leaves the ground: phases 4, 5 and 6. */
    private static final double[] MARTEAU = {0.88, 0.56, 0.30}, VOL = {0.80, 0.46, 0.22};

    public Cerveau() {
        oublier();
    }

    /** A new fight, or a new life: what he learned of your habits stays, his clocks start again. */
    public void oublier() {
        for (Attaque a : Attaque.values()) {
            memoire.computeIfAbsent(a, k -> new Souvenir()).pret = 0;
        }
        derniere = avant = encoreAvant = null;
        pause = 0;
        enchaine = 0;
        dernierFige = -1000;
        marteaux = appels = vols = 0;
    }

    public void durcir(Durete d) {
        repos = d.repos;
        avance = d.avance;
    }

    public boolean marteauDonne(int phase) {
        return (marteaux >> phase & 1) != 0;
    }

    public boolean volFait(int phase) {
        return (vols >> phase & 1) != 0;
    }

    /** For the save: nine bits. */
    public int faits() {
        return marteaux >> 1 | appels >> 1 << 3 | vols >> 1 << 6;
    }

    public void faits(int b) {
        marteaux = (b & 7) << 1;
        appels = (b >> 3 & 7) << 1;
        vols = (b >> 6 & 7) << 1;
    }

    /** He has just stopped an arrow, or thrown someone back: he does not wait to answer. */
    public void riposte(int tick) {
        pause = Math.min(pause, tick + 2);
        memoire.get(Attaque.RUEE).pret = Math.min(memoire.get(Attaque.RUEE).pret, tick);
        memoire.get(Attaque.TRAITS).pret = Math.min(memoire.get(Attaque.TRAITS).pret, tick);
    }

    /** The dead or the shadows fight for him: he keeps away from the player, and strikes from there. */
    public static boolean retrait(Vue v) {
        return v.vie() == 1 && (v.morts() > 0 || v.ombres() > 0);
    }

    /** Wyverns of the phase: two, then four, counting those that still fly. */
    public static int ailes(int phase) {
        return phase == 2 ? 2 : phase >= 3 ? 4 : 0;
    }

    public Attaque derniere() {
        return derniere;
    }

    public boolean attend(int tick) {
        return tick < pause;
    }

    // ------------------------------------------------------------------ choice

    /** The attack to launch now, or null when he should rather move or wait. */
    public Attaque choisir(Vue v, DoubleSupplier hasard) {
        Attaque m = mecanique(v);
        if (m != null) {
            return m;
        }
        boolean urgence = v.soigne() && v.tick() >= pause - 14;
        if (v.tick() < pause && !urgence) {
            return null;
        }
        List<Attaque> connues = new ArrayList<>();
        List<Double> notes = new ArrayList<>();
        for (Attaque a : Attaque.values()) {
            double n = note(a, v);
            if (n > 0.02) {
                int k = 0;
                while (k < notes.size() && notes.get(k) >= n) {
                    k++;
                }
                notes.add(k, n);
                connues.add(k, a);
            }
        }
        if (connues.isEmpty()) {
            return null;
        }
        // among the three best only, the better the likelier; a weak third choice is left out
        int n = Math.min(3, connues.size());
        while (n > 1 && notes.get(n - 1) < notes.get(0) * 0.28) {
            n--;
        }
        double total = 0;
        for (int i = 0; i < n; i++) {
            total += notes.get(i) * notes.get(i);
        }
        double tirage = hasard.getAsDouble() * total;
        for (int i = 0; i < n; i++) {
            tirage -= notes.get(i) * notes.get(i);
            if (tirage <= 0) {
                return connues.get(i);
            }
        }
        return connues.get(0);
    }

    /** The turning points of the fight come by themselves, in their order. */
    private Attaque mecanique(Vue v) {
        if (v.tick() < pause && v.sante() > 0.20) {
            return null;
        }
        if (v.vie() == 1) {
            if (v.phase() == 2 && v.morts() == 0 && pret(Attaque.RELEVE, v.tick())) {
                return Attaque.RELEVE;
            }
            if (v.phase() == 3 && v.ombres() == 0 && pret(Attaque.OMBRES, v.tick())) {
                return Attaque.OMBRES;
            }
            if (v.phase() == 3 && v.ombres() == 0 && pret(Attaque.ONDE, v.tick()) && derniere != Attaque.OMBRES) {
                return Attaque.ONDE;
            }
        } else if (v.phase() == 3 && v.sante() <= 0.15 && pret(Attaque.ANEANTISSEMENT, v.tick())) {
            return Attaque.ANEANTISSEMENT;
        } else if (v.phase() >= 2 && (appels >> v.phase() & 1) == 0 && v.sante() > 0.15) {
            // two in the fifth phase, four in the sixth: one call each
            return Attaque.AILES;
        } else if (!marteauDonne(v.phase()) && v.sante() <= MARTEAU[v.phase() - 1] - (v.ailes() > 0 ? 0.06 : 0)) {
            // it falls once in each phase; he would rather wait for his wyverns to be dead, but not for long
            return Attaque.MARTEAU;
        } else if (!volFait(v.phase()) && v.sante() <= VOL[v.phase() - 1]) {
            return Attaque.ENVOL;
        }
        return null;
    }

    public boolean pret(Attaque a, int tick) {
        return tick >= memoire.get(a).pret;
    }

    /** 1 inside its range, fading over three blocks outside of it. */
    private static double portee(Attaque a, double d) {
        double hors = d < a.min ? a.min - d : d > a.max ? d - a.max : 0;
        return Math.max(0, 1 - hors / (d > a.max ? 1.5 : 3.0));
    }

    /** The mark of one attack for this situation; 0: out of the question. */
    double note(Attaque a, Vue v) {
        if (a.vie != v.vie() || a.phase > v.phase() + avance || a.mecanique() || a.reflexe() || a == derniere || !pret(a, v.tick())) {
            return 0;
        }
        if (a.fige && v.tick() - dernierFige < 40) {
            return 0;
        }
        double n = portee(a, v.distance());
        if (n <= 0) {
            return 0;
        }
        boolean dos = Math.abs(v.angle()) > 80, face = Math.abs(v.angle()) < 40, perche = v.hauteur() > 3.0 || !v.auSol() && v.hauteur() > 2.0;
        switch (a) {
            case POING, FAILLE -> n *= face ? 1.35 : dos ? 0.15 : 0.6;
            case TAILLE -> n *= (dos ? 2.0 : 0.75) * (v.proches() > 1 ? 1.7 : 1) * (v.derriere() > 1.5 ? 1.8 : 1);
            // whoever keeps away and shoots sees him cross the arena at once
            case RUEE -> n *= (v.fleches() > 0 ? 2.1 : 1.35) * (v.recul() > 2.0 || v.loin() > 3 ? 1.5 : 1) * (v.voie() ? 1 : 0.1) * (v.soigne() ? 2.0 : 1) * (perche ? 0.1 : 1);
            case TRAITS -> n *= (v.distance() > 12 ? 1.5 : 0.8) * (perche ? 1.8 : 1) * (v.visible() || v.abri() ? 1 : 0.05) * (v.soigne() ? 1.5 : 1);
            case RAFALE -> n *= (v.distance() > 14 ? 1.7 : 1.0) * (v.vitesse() > 3 ? 1.4 : 1) * (perche ? 1.8 : 1) * (v.visible() || v.abri() ? 1 : 0.05) * (v.fleches() > 0 ? 1.4 : 1);
            case BOULES -> n *= (v.distance() > 10 ? 1.4 : 0.9) * (v.immobile() > 0.8 ? 1.6 : 1) * (perche ? 1.7 : 1) * (v.abri() ? 2.0 : 1);
            case ECLAIRS -> n *= (v.loin() > 2 || v.distance() > 12 ? 1.5 : 0.7) * (perche ? 1.8 : 1) * (v.joueurs() > 1 ? 1.4 : 1) * (v.cache() > 1.5 ? 1.6 : 1);
            case BOND -> n *= !v.recule() ? 0 : retrait(v) ? 4.0 : pres >= 2 ? 1.8 : v.coups() >= 2 ? 0.7 : 0.12;
            case ESTOC -> n *= (v.recul() > 2.0 ? 2.0 : 1.1) * (v.voie() ? 1 : 0.1) * (v.soigne() ? 2.2 : 1) * (perche ? 0.1 : 1);
            case SAISIE -> n *= (v.bouclier() ? 2.6 : 0.35) * (v.joueurs() == 1 || v.proches() == 1 ? 1 : 0.3) * (face ? 1 : 0.1);
            case VEINES -> n *= (v.joueurs() > 1 && v.ecart() > 8 ? 2.0 : 0.8) * (v.immobile() > 1.2 ? 2.0 : 1) * (perche ? 0.15 : 1);
            case NUIT -> n *= v.ombres() > 0 ? 0 : v.loin() > 4 || v.soigne() ? 2.4 : 0.45;
            case SAUT -> n *= (v.recul() > 2.0 ? 1.7 : 1.1) * (v.voie() ? 1 : 0.5) * (v.soigne() ? 2.0 : 1);
            case CLAQUE -> n *= (face ? 1.3 : 0.25) * (v.distance() < 10 ? 1.4 : 0.9) * (v.fleches() >= 2 ? 1.7 : 1) * (v.proches() > 1 ? 1.5 : 1);
            case METEORITES -> n *= (v.immobile() > 1.2 ? 1.8 : 0.9) * (v.joueurs() > 1 ? 1.5 : 1) * (v.cache() > 2 ? 1.6 : 1);
            case PIQUE -> n *= (v.distance() > 18 ? 1.6 : 1.0) * (v.cache() > 2 || !v.voie() ? 1.7 : 1) * (v.immobile() > 1.0 ? 1.4 : 1);
            case FOUDRE -> n *= (v.vitesse() < 2.0 ? 1.7 : 1.0) * (v.loin() > 3 ? 1.5 : 1) * (perche ? 1.8 : 1) * (v.soigne() ? 1.8 : 1);
            case PORTAILS -> n *= (v.distance() > 20 ? 1.9 : 1.1) * (v.loin() > 3 ? 1.6 : 1) * (v.cache() > 2 ? 1.8 : 1);
            case LAME -> n *= (v.recul() > 2.0 ? 1.7 : 1.0) * (v.joueurs() > 1 && v.ecart() < 8 ? 1.6 : 1) * (perche ? 0.3 : 1);
            case DEDOUBLEMENT -> n *= v.joueurs() > 1 ? 1.7 : 1.2;
            case RAYON -> n *= (v.distance() > 16 ? 1.7 : 1.0) * (v.immobile() > 1.0 ? 1.4 : 1);
            default -> {
            }
        }
        if (retrait(v)) {
            // he does not mix with those who fight for him, unless he is caught with his back to the void
            n *= a.distance() ? 1.6 : a == Attaque.BOND ? 1 : v.recule() || v.distance() > 6.5 ? 0.03 : 0.8;
        }
        if (v.vie() == 1 && a.distance()) {
            // two blows at close quarters, a leap back, and his bow: he does not stay glued to you
            n *= derniere == Attaque.BOND ? 2.6 : pres >= 2 ? 1.7 : 1.15;
        }
        if (v.abri() && (a == Attaque.POING || a == Attaque.TAILLE || a == Attaque.RUEE)) {
            n *= 1.8;
        }
        // hidden: he does not strike at a wall, except with what goes over it or through it; and he goes through what you have built
        if (!v.visible() && !v.abri() && a != Attaque.ECLAIRS && a != Attaque.NUIT && a != Attaque.METEORITES && a != Attaque.PIQUE && a != Attaque.PORTAILS && a != Attaque.VEINES && a != Attaque.FOUDRE) {
            n *= 0.35;
        }
        // what keeps missing is used less, what works a little more; what nobody has seen yet comes out sooner
        Souvenir s = memoire.get(a);
        n *= (0.55 + 0.9 * s.touches / s.lances) * (s.vu ? 1 : 1.7);
        if (a == avant) {
            n *= 0.25;
        } else if (a == encoreAvant) {
            n *= 0.6;
        }
        return n;
    }

    // ------------------------------------------------------------------ what happened

    /** He starts it: its clock runs, and how long he will wait after it is decided now. */
    public void lance(Attaque a, int tick, int phase) {
        Souvenir s = memoire.get(a);
        s.pret = tick + a.repos * 20;
        s.vu = true;
        s.lances = s.lances * 0.85 + 1;
        s.touches *= 0.85;
        if (!a.mecanique() && !a.reflexe()) {
            encoreAvant = avant;
            avant = derniere;
            derniere = a;
        }
        if (a.fige) {
            dernierFige = tick;
        }
        if (a == Attaque.MARTEAU) {
            marteaux |= 1 << phase;
        } else if (a == Attaque.AILES) {
            appels |= 1 << phase;
        } else if (a == Attaque.ENVOL) {
            vols |= 1 << phase;
        }
        if (a.distance()) {
            pres = 0;
        } else if (a != Attaque.BOND && !a.reflexe() && !a.mecanique()) {
            pres++;
        }
        if (a == Attaque.OMBRES) {
            // the wave never comes on top of the shadows
            memoire.get(Attaque.ONDE).pret = Math.max(memoire.get(Attaque.ONDE).pret, tick + 160);
        }
    }

    public void touche(Attaque a) {
        Souvenir s = memoire.get(a);
        s.touches = Math.min(s.lances, s.touches + 1);
    }

    /** It is over. The later the phase, the shorter the rest; and sometimes no rest at all: two blows in a row, never three. */
    public void fini(int tick, int phase, boolean ouvert, DoubleSupplier hasard) {
        double[] repos = {0.75, 0.55, 0.40};
        int p = Math.max(1, Math.min(3, phase));
        boolean suivi = !ouvert && enchaine < 1 && hasard.getAsDouble() < 0.10 + 0.15 * p;
        enchaine = suivi ? enchaine + 1 : 0;
        pause = tick + (suivi ? 3 : (int) Math.round((repos[p - 1] + 0.4 * hasard.getAsDouble()) * 20 * this.repos));
    }

    /** Something else held him (a phase, his heart): he gets his breath back. */
    public void souffle(int tick, double secondes) {
        pause = Math.max(pause, tick + (int) (secondes * 20));
    }

    /** The target left the line of a blow: to which side, and how late in the warning (0 to 1). */
    public void esquive(int cote, double moment) {
        suite = cote == this.cote ? suite + 1 : 1;
        this.cote = cote;
        patience = patience * 0.7 + 0.3 * Math.max(0, Math.min(1, moment));
    }

    // ------------------------------------------------------------------ aim

    /**
     * Where he aims, in blocks to his left (+) or right (-) of the target, before his blow is locked: he leads a target that
     * runs across, a little more when it has dodged twice to that same side. Whoever stands still is struck where he stands.
     */
    public double visee(int phase, double lateral, double delai) {
        if (Math.abs(lateral) < 0.9) {
            return 0;
        }
        double a = lateral * delai * (0.45 + 0.15 * Math.max(1, Math.min(3, phase)));
        if (suite >= 2 && lateral * cote > 0) {
            a += cote * Math.min(1.6, 0.4 * suite);
        }
        return Math.max(-5.0, Math.min(5.0, a));
    }

    /** Against someone who dodges as soon as he raises his arm, he sometimes holds the blow back a little (speed of the clip). */
    public double feinte(Attaque a, int phase, DoubleSupplier hasard) {
        if (phase < 2 || a.mecanique() || patience > 0.45) {
            return 1.0;
        }
        return hasard.getAsDouble() < 0.18 * phase ? 0.78 : 1.0;
    }

    // ------------------------------------------------------------------ move, target

    public Allure allure(Vue v) {
        double tient = retrait(v) ? 30 : v.vie() == 1 ? 3.6 : 6.0;
        if (v.distance() > tient) {
            return Allure.MARCHER;
        }
        return Math.abs(v.angle()) > 60 ? Allure.CONTOURNER : Allure.TENIR;
    }

    /** Every 12 to 20 seconds, or when the target is gone: whoever heals first, then whoever hurts him most, then the closest. */
    public UUID cible(Collection<Rival> rivaux, UUID actuelle, int tick, DoubleSupplier hasard) {
        boolean la = false;
        Rival mieux = null;
        double note = -1;
        for (Rival r : rivaux) {
            la |= r.id().equals(actuelle);
            double n = 1.0 / (1 + r.distance() / 12) + r.degats() / 60 + (r.soigne() ? 1.2 : 0) + (r.visible() ? 0.4 : 0) + (r.sante() < 0.35 ? 0.35 : 0) - (r.id().equals(actuelle) ? 0.5 : 0) + 0.2 * hasard.getAsDouble();
            if (n > note) {
                note = n;
                mieux = r;
            }
        }
        if (mieux == null) {
            return null;
        }
        if (la && (tick < prochaineCible || rivaux.size() == 1)) {
            return actuelle;
        }
        prochaineCible = tick + 240 + (int) (160 * hasard.getAsDouble());
        return mieux.id();
    }
}
