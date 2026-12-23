package dev.behemothmoon.kharzuul;

/** What he sees of the fight at one instant. Filled by the entity, read by the brain. */
public record Vue(
        int tick, int vie, int phase,
        /* his own health, 0 to 1 */ double sante,
        /* the target: blocks away, degrees from straight ahead (signed), blocks above him */ double distance, double angle, double hauteur,
        /* its speed (blocks per second), and the part of it that takes it away from him */ double vitesse, double recul,
        boolean visible, boolean auSol, boolean bouclier, boolean soigne, boolean arme,
        /* players in the fight, players within ten blocks of him, blocks between the two that are furthest apart */ int joueurs, int proches, double ecart,
        /* the dead that still stand, the shadows, the wyverns of ash */ int morts, int ombres, int ailes,
        /* blows and arrows taken in the last two seconds */ int coups, int fleches,
        /* seconds the target has stayed still, stayed behind him, stayed hidden, stayed beyond twenty blocks */ double immobile, double derriere, double cache, double loin,
        /* the way is clear up to the target */ boolean voie,
        /* the target hides behind what it has built itself: stone he breaks */ boolean abri,
        /* there is ground behind him to leap back to */ boolean recule) {
}
