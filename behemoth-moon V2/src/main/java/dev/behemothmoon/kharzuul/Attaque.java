package dev.behemothmoon.kharzuul;

/**
 * Khar'Zuul's attacks (no Minecraft class here: the brain is tested on its own). Times are seconds of the clip at normal
 * speed; distances are blocks between him and his target.
 */
public enum Attaque {
    // ---- first life: the King
    POING(1, 1, "poing_de_faille", 0.90, 0.0, 6.0, 5, false),
    TAILLE(1, 1, "taille_souveraine", 1.05, 0.0, 9.5, 7, false),
    RUEE(1, 1, "ruee", 1.26, 6.5, 30.0, 6, false),
    TRAITS(1, 1, "trois_traits", 1.55, 7.0, 64.0, 4, false),
    RAFALE(1, 1, "rafale", 0.86, 9.0, 64.0, 7, false),
    BOULES(1, 1, "boules", 0.60, 6.0, 52.0, 7, false),
    ECLAIRS(1, 2, "eclairs", 1.04, 0.0, 52.0, 9, false),
    BOND(1, 1, "bond", 1.0, 0.0, 7.5, 5, false),
    PARADE(1, 1, "parade", 0.20, 0.0, 64.0, 1, false),
    REPOUSSE(1, 1, "repousse", 0.52, 0.0, 7.0, 6, false),
    ESTOC(1, 2, "estoc_du_conquerant", 0.95, 5.0, 15.0, 8, false),
    SAISIE(1, 2, "saisie", 1.15, 0.0, 6.0, 20, true),
    RELEVE(1, 2, "releve_des_morts", 1.45, 0.0, 64.0, 60, false),
    VEINES(1, 3, "veines_de_feu_noir", 1.25, 0.0, 28.0, 14, false),
    OMBRES(1, 3, "ombres", 1.35, 0.0, 64.0, 90, false),
    NUIT(1, 3, "la_nuit", 1.20, 0.0, 64.0, 45, true),
    ONDE(1, 3, "onde_charge", 2.54, 0.0, 64.0, 40, false),
    // ---- second life: the Primordial
    FAILLE(2, 1, "poing_de_faille", 0.90, 0.0, 9.5, 6, false),
    SAUT(2, 1, "saut", 1.55, 9.0, 36.0, 8, false),
    CLAQUE(2, 1, "claque", 1.05, 0.0, 20.0, 8, false),
    METEORITES(2, 1, "meteorites", 1.25, 0.0, 64.0, 15, false),
    PIQUE(2, 1, "pique", 2.69, 7.0, 50.0, 24, false),
    MARTEAU(2, 1, "marteau", 4.52, 0.0, 64.0, 600, false),
    ENVOL(2, 1, "envol", 1.5, 0.0, 64.0, 600, false),
    FOUDRE(2, 2, "foudre", 1.10, 0.0, 64.0, 13, false),
    PORTAILS(2, 2, "portails", 1.30, 13.0, 64.0, 12, false),
    LAME(2, 2, "lame", 3.12, 6.0, 48.0, 26, false),
    AILES(2, 2, "appel", 2.50, 0.0, 64.0, 75, false),
    DEDOUBLEMENT(2, 3, "dedoublement", 1.70, 0.0, 40.0, 30, false),
    RAYON(2, 3, "rayon", 3.20, 10.0, 64.0, 32, false),
    ANEANTISSEMENT(2, 3, "aneantissement", 3.00, 0.0, 64.0, 75, false);

    /** 1 or 2: which life; phase: the phase of that life from which he knows it. */
    public final int vie, phase;
    public final String clip;
    /** When it strikes first, in seconds of the clip. */
    public final double impact;
    public final double min, max;
    /** Seconds before he may use it again. */
    public final int repos;
    /** It takes the control of the target away: never two within two seconds. */
    public final boolean fige;

    Attaque(int vie, int phase, String clip, double impact, double min, double max, int repos, boolean fige) {
        this.vie = vie;
        this.phase = phase;
        this.clip = clip;
        this.impact = impact;
        this.min = min;
        this.max = max;
        this.repos = repos;
        this.fige = fige;
    }

    /** Called by the fight itself (entry of a phase, clock), not drawn among the others. */
    public boolean mecanique() {
        return this == RELEVE || this == OMBRES || this == ONDE || this == AILES || this == MARTEAU || this == ANEANTISSEMENT || this == ENVOL;
    }

    /** An answer to what the player does (his shield), never a choice of his own. */
    public boolean reflexe() {
        return this == PARADE || this == REPOUSSE;
    }

    /** It reaches far: what he keeps to while others fight for him. */
    public boolean distance() {
        return this == TRAITS || this == RAFALE || this == BOULES || this == ECLAIRS || this == VEINES;
    }

    /** No warning is ever shorter than half a second, whatever his speed. */
    public double rythme(double voulu) {
        if (this == MARTEAU || this == ENVOL || reflexe()) {
            // nobody escapes the hammer: the time to get one's life back never gets shorter
            return 1;
        }
        return Math.min(voulu, impact / 0.5);
    }
}
