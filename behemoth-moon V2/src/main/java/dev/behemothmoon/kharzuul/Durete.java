package dev.behemothmoon.kharzuul;

/**
 * How hard he fights (Alexandre, 23/12: chosen before going in; the harder, the more experience). Not a thicker skin alone: he strikes
 * harder and sooner, guards more, calls more, and in the nightmare he begins with what he usually keeps for later. No Minecraft class.
 */
public enum Durete {
    /** The true fight, on his island. */
    PREMIERE("premiere", 1.0, 1.0, 1.0, 1.0, 0, 1.0 / 3, 1.0, 0, 1.0, 0.0, 240_000, 0),
    NORMAL("normal", 1.0, 1.0, 1.0, 1.0, 0, 1.0 / 3, 1.0, 0, 1.0, 0.0, 240_000, 0),
    DIFFICILE("difficile", 1.35, 0.80, 1.08, 0.75, 0, 0.45, 0.85, 1, 1.25, 0.06, 600_000, 0),
    CAUCHEMAR("cauchemar", 1.80, 0.60, 1.18, 0.50, 1, 0.60, 0.70, 2, 1.5, 0.12, 0, 500);

    public final String nom;
    /** His blows; what is left of yours; the speed of his gestures; his rests. */
    public final double degats, subi, rythme, repos;
    /** How many phases early he uses his attacks. */
    public final int avance;
    /** One arrow out of how many he stops; how long his heart stays open. */
    public final double garde, coeur;
    /** More wyverns; more of the dead and of the small ones; more of the hammer. */
    public final int ailes;
    public final double foule, marteau;
    /** What each of those who beat him receives: points (the first Ender Dragon gives 12 000), or whole levels. */
    public final int points, niveaux;

    Durete(String nom, double degats, double subi, double rythme, double repos, int avance, double garde, double coeur, int ailes, double foule, double marteau, int points, int niveaux) {
        this.nom = nom;
        this.degats = degats;
        this.subi = subi;
        this.rythme = rythme;
        this.repos = repos;
        this.avance = avance;
        this.garde = garde;
        this.coeur = coeur;
        this.ailes = ailes;
        this.foule = foule;
        this.marteau = marteau;
        this.points = points;
        this.niveaux = niveaux;
    }

    /** The colours of its titles: his name, and the word under it. */
    public int nomEn() {
        return this == CAUCHEMAR ? 0x9B3BFF : this == DIFFICILE ? 0xF02222 : 0xAA0000;
    }

    public int motEn() {
        return this == CAUCHEMAR ? 0xF08CFF : this == DIFFICILE ? 0xFF8C6E : 0xFFAA00;
    }

    public static Durete de(int i) {
        Durete[] d = values();
        return d[Math.max(0, Math.min(d.length - 1, i))];
    }
}
