package dev.behemothmoon.kharzuul;

/** Two lives of three phases, what each gives him, and the three braces of the Black Heart. No Minecraft class. */
public final class Deroule {

    public static final double[] SEUILS = {0.70, 0.35, 0.0};
    public static final double[] BONUS = {0.0, 0.20, 0.40};
    public static final double COEUR = 1.5;

    private int vie = 1, phase = 1, brides;
    private int ouvertJusqua = -1;

    public int vie() {
        return vie;
    }

    public int phase() {
        return phase;
    }

    /** The braces already broken: bits 1, 2, 4. */
    public int brides() {
        return brides;
    }

    /** Resistance, damage, speed and speed of attack of the phase; each phase replaces the one before. */
    public double bonus() {
        return BONUS[phase - 1];
    }

    /** No blow, however great, takes him past the end of a phase: his health stops there. */
    public double plancher() {
        return SEUILS[phase - 1];
    }

    /** What is left of a blow: his phase protects him, unless his heart is open. */
    public double subit(double coup, int tick) {
        return ouvert(tick) ? coup * COEUR : coup * (1 - bonus());
    }

    /** True once at each threshold; the third one ends the life. */
    public boolean franchit(double sante) {
        return sante <= plancher() + 1.0e-4;
    }

    /** Next phase of this life; false when the life is over. */
    public boolean avance() {
        if (phase >= 3) {
            return false;
        }
        phase++;
        return true;
    }

    public void renait() {
        vie = 2;
        phase = 1;
        brides = 0;
        ouvertJusqua = -1;
    }

    /**
     * His heart opens. The brace that breaks does not come back; the same feat again in the same phase opens it for less.
     * Returns how long, in seconds.
     */
    public double ouvre(int bride, double secondes, int tick) {
        int bit = 1 << (bride - 1);
        double d = (brides & bit) != 0 && vie == 1 ? Math.min(secondes, 2.5) : secondes;
        brides |= bit;
        ouvertJusqua = tick + (int) Math.round(d * 20);
        return d;
    }

    public boolean ouvert(int tick) {
        return tick < ouvertJusqua;
    }

    public void referme() {
        ouvertJusqua = -1;
    }

    /** The dead he raises: eight, two more by player beyond the first, fourteen at most. */
    public static int morts(int joueurs) {
        return Math.min(14, 8 + 2 * Math.max(0, joueurs - 1));
    }

    /** What the dead give back to his heart in one second, as a share of his health: 1.2 % when all of them stand. */
    public static double lien(int debout, int releves) {
        return releves <= 0 ? 0 : 0.012 * debout / releves;
    }

    public void restaure(int vie, int phase, int brides) {
        this.vie = Math.max(1, Math.min(2, vie));
        this.phase = Math.max(1, Math.min(3, phase));
        this.brides = brides & 7;
        ouvertJusqua = -1;
    }
}
