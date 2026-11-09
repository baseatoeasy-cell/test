package fr.arthagame.rottweilercompanions.entity;

/**
 * Statistiques améliorables du Rottweiler (onglet « Stats » du menu).
 * Chaque niveau gagné donne 1 point ; chaque rang coûte 1 point.
 * L'ordre est sauvegardé (index) : ajouter les nouvelles stats à la fin.
 */
public enum DogStat {
    /** + points de vie max. */
    VITALITY("vitality", 3.0D),
    /** + dégâts de morsure. */
    STRENGTH("strength", 0.8D),
    /** + armure (et un peu de résistance au recul). */
    TOUGHNESS("toughness", 1.5D),
    /** + vitesse de déplacement (en fraction de la vitesse adulte). */
    AGILITY("agility", 0.02D),
    /** + vitesse de récupération quand il est couché (en fraction de la récupération de base). */
    RECOVERY("recovery", 0.20D);

    public static final int MAX_RANK = 15;
    /** Résistance au recul gagnée par rang de Robustesse. */
    public static final double KNOCKBACK_RES_PER_TOUGHNESS = 0.04D;

    private final String id;
    private final double perRank;

    DogStat(String id, double perRank) {
        this.id = id;
        this.perRank = perRank;
    }

    public String id() { return id; }

    public double perRank() { return perRank; }

    public String translationKey() { return "stat.rottweilercompanions." + id; }

    public String descriptionKey() { return "stat.rottweilercompanions." + id + ".desc"; }

    public static DogStat byIndex(int index) {
        DogStat[] values = values();
        return index >= 0 && index < values.length ? values[index] : null;
    }
}
