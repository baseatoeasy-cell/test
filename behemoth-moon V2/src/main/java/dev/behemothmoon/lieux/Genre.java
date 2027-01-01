package dev.behemothmoon.lieux;

import java.util.List;

/**
 * v2.51.0 - the kinds of places of Béhémoon, the most important first: a place never stands on one that comes before it in this list.
 * pas: one place at most in each square of so many chunks; rayon: half of its longest side, in blocks; marge: how far its ground joins the
 * land around; pente: the greatest difference of height it is set on.
 */
public enum Genre {
    ARRIVEE(Pays.VAL, Sol.VILLAGE, 0, 120, 9, 18, 1),
    /** Thalven's cave (never turned: charts and arrows count on it, thalven/Sanctuaires). */
    THALVEN(Pays.CROISSANT, Sol.SOUS_ILE, 48, 64, 6, 9, 1, "croissant/grotte_de_thalven"),
    CHATEAU(Pays.LEGION, Sol.PLAT, 128, 124, 26, 46, 1, "legion/chateau"),
    BAGNE(Pays.LEGION, Sol.PLAT, 112, 84, 22, 40, 1, "legion/prison"),
    BASTION(Pays.LEGION, Sol.PLAT, 104, 82, 20, 36, 1, "legion/tribunal_de_korvath"),
    FUSEAU(Pays.LEGION, Sol.PLAT, 104, 58, 18, 32, 1, "legion/fuseau_d_ysmera"),
    FOSSE(Pays.LEGION, Sol.PLAT, 80, 33, 14, 18, 1, "legion/grande_fosse"),
    PORT(Pays.LEGION, Sol.PORT, 56, 49, 12, 16, 1, "legion/port"),
    CAMP(Pays.LEGION, Sol.PLAT, 46, 31, 14, 16, 1, "legion/camp_armee"),
    MINE(Pays.LEGION, Sol.COLLINE, 36, 44, 9, 12, 1, "legion/mine"),
    MINE_DU_CROISSANT(Pays.CROISSANT, Sol.PLAT, 40, 21, 9, 10, 1, "legion/mine_du_croissant"),
    REFUGE(Pays.CROISSANT, Sol.SOUS_ILE, 38, 46, 6, 9, 1, "croissant/refuge"),
    VILLAGE(Pays.VAL, Sol.VILLAGE, 34, 105, 9, 20, 1),
    AVANT_POSTE(Pays.LEGION, Sol.PLAT, 30, 27, 10, 11, 1, "legion/avant_poste"),
    PUITS_ABANDONNE(Pays.LEGION, Sol.PLAT, 34, 15, 8, 9, 1, "legion/puits_abandonne"),
    TOUR(Pays.LEGION, Sol.COTE, 20, 17, 7, 12, 1, "legion/tour_de_garde"),
    GRAND_CERCLE(Pays.CROISSANT, Sol.PLAT, 34, 26, 8, 10, 1, "croissant/grand_cercle"),
    CAMPEMENT(Pays.CROISSANT, Sol.PLAT, 20, 21, 8, 10, 1, "croissant/campement"),
    CHANTIER(Pays.CROISSANT, Sol.RIVE, 20, 19, 9, 13, 1, "croissant/chantier_du_radeau"),
    PONTON(Pays.CROISSANT, Sol.RIVE, 24, 13, 7, 7, 1, "croissant/ponton"),
    /** The first ones come more often: a broken cart deceives no one if it is rarer than a refuge. */
    PETIT_CROISSANT(Pays.CROISSANT, Sol.PLAT, 12, 15, 7, 7, 4, "croissant/caleche_brisee", "croissant/halte", "croissant/cercle_de_veille", "croissant/lanternes", "croissant/champ_perdu"),
    RADEAU(Pays.CROISSANT, Sol.LARGE, 13, 11, 0, 99, 3, "croissant/radeau_habite", "croissant/radeau_du_pecheur", "croissant/radeau_double", "croissant/radeau_epave"),
    NAVIRE(Pays.LEGION, Sol.LARGE, 26, 26, 0, 99, 1, "legion/navire_de_guerre"),
    /** The small places of the Vale; the first ones come more often than the last. */
    PETIT_VAL(Pays.VAL, Sol.PLAT, 11, 20, 8, 8, 4, "val/abri_voyageur", "val/oratoire", "val/puits", "val/champ_abandonne", "val/bucheron", "val/ferme_isolee", "val/estive", "val/cabane_arbre", "val/moulin",
            "val/cercle_pierres", "val/tour_ruine", "val/ponton", "val/ferme_brulee");

    public enum Pays {
        VAL("selenian_vale"), LEGION("scarlet_wastes", "scarlet_sea"), CROISSANT("regolith_seas");

        public final List<String> biomes;

        Pays(String... b) {
            biomes = List.of(b);
        }
    }

    /** PLAT: dry ground; RIVE: its front in the sea, its ground at the water's level; SOUS_ILE: a cave, only its mouth is seen; COLLINE: the same, with higher ground behind it; COTE: its front on the sea; PORT: its back in the sea; LARGE: on deep water. */
    public enum Sol {
        PLAT, COLLINE, COTE, PORT, LARGE, VILLAGE, RIVE, SOUS_ILE
    }

    public final Pays pays;
    public final Sol sol;
    public final int pas, rayon, marge, pente, rare;
    public final String[] plans;

    /** rare: one square in so many has none... of each (rare - 1) squares out of rare that do (1: every square). */
    Genre(Pays pays, Sol sol, int pas, int rayon, int marge, int pente, int rare, String... plans) {
        this.pays = pays;
        this.sol = sol;
        this.pas = pas;
        this.rayon = rayon;
        this.marge = marge;
        this.pente = pente;
        this.rare = rare;
        this.plans = plans;
    }

    public String cle() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
