package dev.behemothmoon.kharzuul;

import dev.behemothmoon.block.StatueBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The memory of the stone (Alexandre, 23/12; in the Legion's own stones since 26/12): a small room where those who served him are
 * remembered, a long nave whose fires wake as one walks, an arena held in the void by its chains, under the points of his crown; round
 * it, what is left of the world he broke. Everything is told by a function of the place: the same pass builds it the first time and puts
 * it back afterwards. Coordinates from the middle of the arena's floor; the nave comes from the north (z below zero).
 */
final class Lieu {

    /** The floor one fights on; the outside of the wall; how high nothing goes out. */
    static final int RAYON = 46, MUR = 51, HAUT = 64;
    /** The gate, the end of the nave, its beginning, the middle of the room. */
    static final int PORTE = -48, SEUIL = -50, FOND = -112, SALLE = -121;
    /** The nave: half of its width, its first pair of columns, from one to the next, how many. */
    private static final int NEF = 6, PREMIERE = -108, TRAVEE = 8, COLONNES = 8;
    /** Where the statue of the room has its lowest corner. */
    private static final BlockPos STATUE = new BlockPos(-2, 1, SALLE - 9);
    private static final int PILIERS = 12;

    private static Map<BlockPos, BlockState> objets;

    private Lieu() {
    }

    private static int h(int x, int y, int z) {
        int n = x * 374761393 + y * 668265263 + z * 1274126177;
        n = (n ^ n >>> 13) * 1103515245;
        return (n ^ n >>> 16) & 0xFFFF;
    }

    private static double u(int x, int y, int z) {
        return h(x, y, z) / 65536.0;
    }

    private static BlockState b(Block b) {
        return b.defaultBlockState();
    }

    private static BlockState e(String s) {
        return Etats.de(s);
    }

    /** Which way something against the wall looks: to the middle. */
    private static String dedansDe(double x, double z) {
        return Math.abs(x) > Math.abs(z) ? x > 0 ? "west" : "east" : z > 0 ? "north" : "south";
    }

    /** The Legion's rampart, worn by what it has seen. */
    private static BlockState mur(int x, int y, int z) {
        double k = u(x, y, z);
        return k < 0.07 ? b(Blocks.CRACKED_DEEPSLATE_BRICKS) : k < 0.095 ? e("scorched_rock") : k < 0.16 ? e("legion_pave") : e("legion_rempart");
    }

    // ------------------------------------------------------------------ what stands where

    static boolean dedans(int x, int z) {
        return x * x + z * z <= (MUR + 2) * (MUR + 2) || Math.abs(x) <= NEF + 3 && z <= SEUIL && z >= FOND || Math.abs(x) <= 12 && z <= FOND && z >= SALLE - 12;
    }

    /** How high the column has something, or could have been given something by a player. */
    static int haut(int x, int z) {
        return x * x + z * z <= (MUR + 2) * (MUR + 2) && z > SEUIL ? HAUT : 18;
    }

    /** null: nothing. */
    static BlockState bloc(int x, int y, int z) {
        BlockState o = objets().get(new BlockPos(x, y, z));
        return o != null ? o : z <= FOND ? salle(x, y, z) : z <= SEUIL && Math.abs(x) <= NEF + 2 ? nef(x, y, z) : arene(x, y, z);
    }

    // ------------------------------------------------------------------ the arena

    /** Where the pillar i stands (degrees; 0: south, 180: the gate), and how high it still is; the whole ones bear a point of the crown. */
    private static double angle(int i) {
        return 15 + 30.0 * i;
    }

    private static boolean entier(int i) {
        return i != 2 && i != 4 && i != 9;
    }

    private static BlockState arene(int x, int y, int z) {
        double r = Math.sqrt(x * x + z * z);
        if (r > MUR + 1.5) {
            return null;
        }
        double an = Math.toDegrees(Math.atan2(x, z));            // 0: south, 180: the nave
        double rayon = an - 30 * Math.round(an / 30);            // from the nearest ray (and window)
        int ip = Math.floorMod((int) Math.round((an - 15) / 30), PILIERS);
        double pilier = an - 15 - 30 * Math.round((an - 15) / 30); // from the nearest pillar
        double ecart = Math.abs(rayon) * Math.PI / 180 * r, ecartP = Math.abs(pilier) * Math.PI / 180 * r;
        if (y < 0) {
            return y >= -2 && r <= MUR ? y == -2 ? b(Blocks.BASALT) : e("scorched_rock") : null;
        }
        if (y == 0) {
            return r > MUR ? null : dallage(x, z, r, ecart, rayon);
        }
        if (r <= 34) {
            return null;
        }
        // the points of his crown: they leave the whole pillars and close over the arena
        if (y >= 22 && entier(ip)) {
            double k = (y - 22) / 30.0, m = 49.2 - 12.5 * k * k, gros = 2.5 - 1.9 * k, large = 2.7 - 2.1 * k;
            if (k <= 1 && Math.abs(r - m) < gros && ecartP < large) {
                return y >= 49 ? e("scarlet_crystal_block") : y % 7 == 0 ? e("legion_plaque") : r < m - gros + 1.05 && ecartP < 0.75 ? e("scarlet_magma") : ecartP > large - 1.0 ? b(Blocks.POLISHED_DEEPSLATE) : mur(x, y, z);
            }
        }
        if (r <= 43.9) {
            return null;
        }
        boolean barriere = r > 48 && r < 49.4;
        // the gate and its frame
        if (z < 0 && Math.abs(x) <= (r > 45.3 ? 8 : 4)) {
            return entree(x, y, z, r, barriere);
        }
        // a step along the wall, and the plinths of the great fires
        if (r <= RAYON) {
            if (r <= 45.7 && ecartP < 1.9) {
                return y == 1 ? e("legion_rempart") : y == 2 ? e("legion_frise") : null;
            }
            return y == 1 && r > 44.7 ? e("legion_pave") : null;
        }
        // twelve pillars; three of them have broken
        if (ecartP < 3.0) {
            double haut = entier(ip) ? 24 : 13 + 6 * u(ip, 7, 3) - 4 * u(x, 5, z);
            if (r <= MUR + 0.9 && y < haut) {
                boolean bord = ecartP > 2.2;
                return y % 7 == 0 ? e(bord ? "legion_plaque" : "legion_frise") : bord ? b(Blocks.POLISHED_DEEPSLATE) : ecartP < 0.75 && r < 47.3 && y > 3 ? e("scarlet_magma") : mur(x, y, z);
            }
            return barriere ? b(Blocks.BARRIER) : null;
        }
        if (r > MUR) {
            return null;
        }
        // the wall, open on the void between the pillars
        double ogive = 3 + 9.5 * Math.sqrt(Math.max(0, 1 - ecart * ecart / 36.0));
        if (y >= 4 && y < ogive && ecart < 6.0) {
            return barriere ? b(Blocks.BARRIER) : y == 4 && r > 47 && r < 48 ? e("legion_barreaux[facing=" + dedansDe(x, z) + "]") : null;
        }
        double haut = 15 - 2.4 * u(x / 2, 11, z / 2);
        if (y < haut) {
            return y == 2 ? e("legion_frise") : y == 13 ? e("legion_frise") : Math.abs(y - ogive) < 1.0 && ecart < 7 && y > 4 ? e("legion_tuile") : mur(x, y, z);
        }
        if (y < haut + 1 && r > 49.6 && u(x, 3, z) < 0.8) {
            return e("legion_merlon[facing=" + dedansDe(-x, -z) + "]");
        }
        return barriere ? b(Blocks.BARRIER) : null;
    }

    /** The floor: the hole in the middle, its rings, and the veins of fire that all run to it. */
    private static BlockState dallage(int x, int z, double r, double ecart, double rayon) {
        if (r < 3.6) {
            return b(Blocks.BLACK_CONCRETE);
        }
        if (r < 4.7) {
            return e("legion_plaque");
        }
        if (r < 5.7) {
            return e("scarlet_magma");
        }
        if (r < 6.7) {
            return e("legion_tuile");
        }
        if (r > 8 && r < 44 && ecart < 0.62) {
            return ((int) r) % 9 == 6 ? e("legion_plaque") : e("legion_conduit[facing=" + dedansDe(x, z) + "]");
        }
        if (Math.abs(r - 15) < 0.6 || Math.abs(r - 30) < 0.6) {
            return e("legion_tuile");
        }
        if (Math.abs(r - 16.2) < 0.55 || Math.abs(r - 28.8) < 0.55) {
            return b(Blocks.POLISHED_DEEPSLATE);
        }
        if (Math.abs(r - 43.4) < 0.6) {
            return e("legion_plaque");
        }
        double k = u(x, 0, z);
        boolean sombre = r > 16 && r < 29 ? (Math.floorDiv(x, 3) + Math.floorDiv(z, 3) & 1) == 0 : r < 15 || Math.abs(Math.abs(rayon) - 15) < 3;
        return k < 0.05 ? b(Blocks.CRACKED_DEEPSLATE_BRICKS) : k < 0.08 ? e("scorched_rock") : e(sombre ? "legion_rempart" : "legion_pave");
    }

    /** The gate, seen from the arena: a black gable, and his heart over it. */
    private static BlockState entree(int x, int y, int z, double r, boolean barriere) {
        int a = Math.abs(x);
        if (a <= 4 && y <= 9) {
            return null;
        }
        if (r <= MUR && y <= 19 - a && (r > 45.3 || a <= 4)) {
            int d = a + Math.abs(y - 13);
            return a == 5 && y <= 9 ? y == 1 ? e("legion_plaque") : y == 9 ? e("legion_plaque") : e("legion_tuile")
                    : y == 10 ? e("legion_frise") : d <= 2 ? e("scarlet_crystal_block") : d == 3 ? e("legion_plaque") : y >= 18 - a ? e("legion_tuile") : mur(x, y, z);
        }
        return barriere ? b(Blocks.BARRIER) : null;
    }

    // ------------------------------------------------------------------ the nave

    private static int voute(int a) {
        return a >= 6 ? 9 : a == 5 ? 10 : a == 4 ? 11 : a == 3 ? 12 : 13;
    }

    private static BlockState nef(int x, int y, int z) {
        int a = Math.abs(x), k = Math.floorMod(z - PREMIERE, TRAVEE), t = Math.floorDiv(z - PREMIERE, TRAVEE);
        boolean bout = z >= SEUIL - 1, debut = z <= FOND + 1;
        if (y < 0) {
            return y >= -2 && a <= NEF + 1 ? e("scorched_rock") : null;
        }
        if (y == 0) {
            if (a > NEF + 1) {
                return null;
            }
            double q = u(x, 0, z);
            return a <= 1 ? e("legion_tuile") : a == 2 ? k == 0 ? e("legion_plaque") : b(Blocks.POLISHED_DEEPSLATE) : q < 0.08 ? b(Blocks.CRACKED_DEEPSLATE_BRICKS) : e(a <= 4 ? "legion_pave" : "legion_rempart");
        }
        if (debut || bout) {
            // the two ends: a wall, and the way through it
            if (bout ? a <= 4 && y <= 9 : a <= 2 && y <= (a == 2 ? 4 : 5)) {
                return null;
            }
            int d = a + Math.abs(y - 12);
            return y > 15 - Math.max(0, a - 3) ? null : bout && y == 10 && a <= 5 || debut && (y == 6 && a <= 2 || a == 3 && y <= 6) ? e("legion_frise") : bout && a == 5 && y < 10 ? e("legion_tuile") : bout && d == 0 ? e("scarlet_crystal_block") : bout && d == 1 ? e("legion_plaque") : mur(x, y, z);
        }
        boolean colonne = k == 0, fenetre = !colonne && (t & 1) == 1, ouvert = t == 2 || t == 5;
        int v = voute(a);
        if (a <= NEF && y < v) {
            if (colonne && a == 5) {
                return y == 1 ? e("legion_socle") : y == 8 ? e("legion_chapiteau[facing=" + (x > 0 ? "west" : "east") + "]") : y == 9 ? e("legion_frise") : e("legion_pilier");
            }
            if (colonne && a == NEF) {
                return e(y == 8 ? "legion_frise" : "legion_rempart");
            }
            if (colonne && y == v - 1) {
                return a == 0 ? e("legion_plaque") : b(Blocks.POLISHED_DEEPSLATE); // (the ribs)
            }
            return null;
        }
        // the vault; two bays have lost theirs, and one sees what he has done to the sky
        if (a <= NEF && y <= v + 1) {
            if (ouvert && !colonne && a <= 3 + (int) (1.7 * u(x, 1, z)) && k >= 1 + (int) (1.6 * u(x, 2, z)) && k <= 7 - (int) (1.6 * u(x, 3, z))) {
                return y == v + 1 ? b(Blocks.BARRIER) : null;
            }
            return y == v && a == 0 && k == 4 ? e("legion_plaque") : mur(x, y, z);
        }
        if (a <= NEF + 2 && y <= 11) {
            if (fenetre && k >= 3 && k <= 5 && y >= 3 && y <= 7) {
                boolean verre = y >= 4 && y <= 6;
                return a == NEF + 1 ? verre ? e("legion_rosace[facing=" + (x > 0 ? "west" : "east") + ",part=" + (3 * (y - 4) + (x > 0 ? k - 3 : 5 - k)) + "]") : e("legion_tuile") : verre ? null : mur(x, y, z);
            }
            if (!colonne && !fenetre && a == NEF + 1 && k >= 3 && k <= 5 && y >= 1 && y <= (k == 4 ? 5 : 4)) {
                return null; // (the niche of a guard)
            }
            return y == 1 ? e("legion_rempart") : y == 8 && a == NEF + 1 ? e("legion_frise") : (k == 2 || k == 6) && a == NEF + 1 && y < 8 ? b(Blocks.POLISHED_DEEPSLATE) : mur(x, y, z);
        }
        return null;
    }

    // ------------------------------------------------------------------ the room

    private static BlockState salle(int x, int y, int z) {
        int a = Math.abs(x), c = Math.abs(z - SALLE), s = a + c;
        double r = Math.sqrt(a * a + c * c);
        boolean dans = a <= 9 && c <= 9 && s <= 13, coque = a <= 11 && c <= 11 && s <= 16;
        if (!dans && z >= SALLE + 8 && a <= 6 && z <= FOND) {
            // the passage to the nave
            int p = a == 2 ? 4 : a <= 1 ? 5 : 0;
            if (y == 0) {
                return e(a <= 1 ? "legion_tuile" : "legion_rempart");
            }
            if (y > 0 && y <= p) {
                return null;
            }
            return y < 0 ? y >= -2 ? e("scorched_rock") : null : y > 13 ? null : a == 3 && y <= 5 || y == p + 1 && a <= 2 ? e("legion_frise") : mur(x, y, z);
        }
        if (!coque) {
            return null;
        }
        if (y < 0) {
            return y >= -2 ? e("scorched_rock") : null;
        }
        if (y == 0) {
            return r < 1.5 ? b(Blocks.BLACK_CONCRETE) : r < 2.6 ? e("legion_plaque") : r < 3.5 ? e("legion_conduit[facing=" + dedansDe(x, z - SALLE) + "]") : Math.abs(r - 6.5) < 0.5 || a <= 1 && z > SALLE ? e("legion_tuile")
                    : u(x, 0, z) < 0.1 ? b(Blocks.CRACKED_DEEPSLATE_BRICKS) : e((x + z & 1) == 0 ? "legion_pave" : "legion_rempart");
        }
        int plafond = 13 - Math.max(0, (s - 6) / 3);
        if (dans && y < plafond) {
            return null;
        }
        return y <= plafond + 1 ? y == 1 ? e("legion_pave") : y == 8 ? e("legion_frise") : dans && y == plafond && r < 1.5 ? e("legion_plaque") : mur(x, y, z) : null;
    }

    // ------------------------------------------------------------------ what is set down in it

    private static void met(Map<BlockPos, BlockState> m, int x, int y, int z, String s) {
        m.put(new BlockPos(x, y, z), e(s));
    }

    /** Two blocks high. */
    private static void double_(Map<BlockPos, BlockState> m, int x, int y, int z, String s, String sens) {
        met(m, x, y, z, s + "[facing=" + sens + ",part=0]");
        met(m, x, y + 1, z, s + "[facing=" + sens + ",part=1]");
    }

    private static Map<BlockPos, BlockState> objets() {
        if (objets != null) {
            return objets;
        }
        Map<BlockPos, BlockState> m = new HashMap<>();
        // the room: his statue; the seals and the colours of those who served him; four fires
        StatueBlock.entiere(dev.behemothmoon.registry.ModBlocks.STATUE_KHAR_ZUUL.get(), Direction.SOUTH).forEach((p, s) -> m.put(p.offset(STATUE), s));
        for (int g = -1; g <= 1; g += 2) {
            String sens = g > 0 ? "west" : "east";
            met(m, 8 * g, 1, SALLE, "legion_sceau[facing=" + sens + ",signe=" + (g < 0 ? 1 : 2) + "]");
            double_(m, 9 * g, 4, SALLE, g < 0 ? "legion_banniere_korvath" : "legion_banniere_ysmera", sens);
            for (int c = -2; c <= 2; c += 4) {
                met(m, 9 * g, 1, SALLE + c, "legion_socle");
                for (int y = 2; y < 8; y++) {
                    met(m, 9 * g, y, SALLE + c, "legion_pilier");
                }
            }
            double_(m, 5 * g, 5, SALLE - 8, "legion_banniere_chef", "south");
            met(m, 4 * g, 1, SALLE - 6, "legion_autel[facing=south,lit=true]");
            met(m, 5 * g, 1, SALLE - 8, "legion_prisme");
            for (int c = -1; c <= 1; c += 2) {
                met(m, 6 * g, 1, SALLE + 5 * c, "legion_socle");
                met(m, 6 * g, 2, SALLE + 5 * c, "feu_legion[facing=" + sens + ",lit=true]");
            }
            met(m, 4 * g, 9, SALLE + 1, "legion_lanterne_haute");
            for (int y = 10; y < 13; y++) {
                met(m, 4 * g, y, SALLE + 1, "legion_chaine");
            }
        }
        // the nave: a carpet to the gate; on each side fires that sleep, windows, guards of iron in their niches
        for (int z = FOND + 2; z <= SEUIL - 2; z++) {
            met(m, 0, 1, z, "legion_tapis[facing=south]");
        }
        for (int i = 0; i < COLONNES; i++) {
            int z = PREMIERE + TRAVEE * i;
            for (int g = -1; g <= 1; g += 2) {
                String sens = g > 0 ? "west" : "east";
                met(m, 4 * g, 1, z, "legion_socle");
                met(m, 4 * g, 2, z, "feu_legion[facing=" + sens + ",lit=false]");
                if (i == COLONNES - 1) {
                    continue;
                }
                if ((i & 1) == 1) {
                    met(m, NEF * g, 1, z + 4, "legion_bassin");
                    double_(m, NEF * g, 5, z + 2, "legion_banniere_chef", sens);
                    double_(m, NEF * g, 5, z + 6, "legion_banniere_chef", sens);
                } else {
                    met(m, (NEF + 1) * g, 1, z + 4, "legion_socle");
                    double_(m, (NEF + 1) * g, 2, z + 4, "legion_sentinelle", sens);
                    met(m, NEF * g, 5, z + 2, "legion_tusker[facing=" + sens + "]");
                    met(m, NEF * g, 5, z + 6, "legion_tusker[facing=" + sens + "]");
                }
            }
            if ((i & 1) == 1 && i < COLONNES - 1 && i != 5) {
                met(m, 0, 9, z + 4, "legion_fanal[facing=south,lit=false]");
                for (int y = 10; y < 13; y++) {
                    met(m, 0, y, z + 4, "legion_chaine");
                }
            }
        }
        // the arena: a great fire at the foot of each pillar, asleep until the gate has closed; two guards at the gate; his son's colours
        for (int i = 0; i < PILIERS; i++) {
            int[] p = foyer(i);
            met(m, p[0], 3, p[1], "scarlet_magma");
            met(m, p[0], 4, p[1], "feu_legion[facing=" + dedansDe(p[0], p[1]) + ",lit=false]");
            for (int g = -1; g <= 1; g += 2) {
                double w = Math.toRadians(angle(i)), x = Math.sin(w) * 44.9 + Math.cos(w) * 1.5 * g, z = Math.cos(w) * 44.9 - Math.sin(w) * 1.5 * g;
                met(m, (int) Math.round(x), 3, (int) Math.round(z), "legion_brasero[facing=" + dedansDe(x, z) + ",lit=false]");
            }
        }
        for (int g = -1; g <= 1; g += 2) {
            met(m, 6 * g, 1, -44, "legion_socle");
            double_(m, 6 * g, 2, -44, "legion_sentinelle", "south");
        }
        objets = m;
        return m;
    }

    /** The middle of the fire at the foot of the pillar i. */
    private static int[] foyer(int i) {
        double w = Math.toRadians(angle(i));
        return new int[]{(int) Math.round(Math.sin(w) * 44.9), (int) Math.round(Math.cos(w) * 44.9)};
    }

    /** The great fires of the arena. */
    static List<BlockPos> foyers() {
        List<BlockPos> l = new ArrayList<>();
        for (int i = 0; i < PILIERS; i++) {
            l.add(new BlockPos(foyer(i)[0], 4, foyer(i)[1]));
        }
        return l;
    }

    // ------------------------------------------------------------------ what wakes

    /** Something that lights up: where it is counted from (z), and all its blocks. */
    record Eveil(int z, List<BlockPos> feux, Map<BlockPos, BlockState> blocs) {
    }

    /** The fires of the nave, two by two, each with the vein that runs from it to the next. In the nightmare they burn violet. */
    static List<Eveil> nef(boolean nuit) {
        List<Eveil> l = new ArrayList<>();
        for (int i = 0; i < COLONNES; i++) {
            int z = PREMIERE + TRAVEE * i;
            Map<BlockPos, BlockState> m = new HashMap<>();
            List<BlockPos> f = new ArrayList<>();
            for (int g = -1; g <= 1; g += 2) {
                BlockPos p = new BlockPos(4 * g, 2, z);
                f.add(p);
                m.put(p, e((nuit ? "feu_croissants" : "feu_legion") + "[facing=" + (g > 0 ? "west" : "east") + ",lit=true]"));
                for (int k = 1; k < TRAVEE && z + k <= SEUIL - 2; k++) {
                    met(m, 2 * g, 0, z + k, "legion_conduit[facing=south]");
                }
            }
            if ((i & 1) == 1 && i < COLONNES - 1 && i != 5) {
                met(m, 0, 9, z + 4, "legion_fanal[facing=south,lit=true]");
            }
            l.add(new Eveil(z, f, m));
        }
        return l;
    }

    /** The fires of the arena, two by two, from the gate round to the other side, where he sits. */
    static List<Eveil> arene(boolean nuit) {
        List<Eveil> l = new ArrayList<>();
        for (int i = 0; i < PILIERS / 2; i++) {
            Map<BlockPos, BlockState> m = new HashMap<>();
            List<BlockPos> f = new ArrayList<>();
            for (int k : new int[]{PILIERS / 2 - 1 - i, PILIERS / 2 + i}) {
                int[] p = foyer(k);
                BlockPos q = new BlockPos(p[0], 4, p[1]);
                f.add(q);
                m.put(q, e((nuit ? "feu_croissants" : "feu_legion") + "[facing=" + dedansDe(p[0], p[1]) + ",lit=true]"));
                for (int g = -1; g <= 1; g += 2) {
                    double w = Math.toRadians(angle(k)), x = Math.sin(w) * 44.9 + Math.cos(w) * 1.5 * g, z = Math.cos(w) * 44.9 - Math.sin(w) * 1.5 * g;
                    met(m, (int) Math.round(x), 3, (int) Math.round(z), "legion_brasero[facing=" + dedansDe(x, z) + ",lit=true]");
                }
            }
            l.add(new Eveil(0, f, m));
        }
        return l;
    }

    // ------------------------------------------------------------------ the gate

    /** What closes the way behind those who have come in, row by row: the Legion's portcullis, and behind it a wall that was not there. */
    static List<BlockPos> rangee(int y) {
        List<BlockPos> l = new ArrayList<>();
        for (int x = -4; x <= 4 && y <= 9; x++) {
            l.add(new BlockPos(x, y, PORTE));
            l.add(new BlockPos(x, y, PORTE + 1));
        }
        return l;
    }

    static BlockState porte(BlockPos p) {
        int y = p.getY();
        if (p.getZ() > PORTE) {
            return e("legion_herse[facing=south,part=" + ((p.getX() + 4) % 3 + 3 * ((y - 1) % 3)) + ",open=false]");
        }
        // his black heart, in its ring of gold, sealed in the stone
        int a = Math.abs(p.getX()), d = a + Math.abs(y - 5);
        return d <= 2 ? e("scarlet_crystal_block") : d == 3 ? e("legion_plaque") : a == 4 || y == 1 || y == 9 ? e("legion_frise") : e((a & 1) == 0 ? "legion_rempart" : "legion_tuile");
    }

    // ------------------------------------------------------------------ the work

    /** What is left of his world, drifting round the arena; and the chains that hold it. */
    private static List<Object[]> iles() {
        List<Object[]> l = new ArrayList<>();
        for (int i = 0; i < 18; i++) {
            double an = 2 * Math.PI * (i + 0.7 * u(i, 1, 0)) / 18, d = 78 + 52 * u(i, 2, 0);
            int cx = (int) Math.round(Math.sin(an) * d), cz = (int) Math.round(Math.cos(an) * d), cy = (int) (-22 + 50 * u(i, 3, 0));
            double r = 5 + 8 * u(i, 4, 0);
            if (cz < 0 && Math.abs(cx) < 30) {
                continue; // (where the nave comes)
            }
            ile(l, cx, cy, cz, r, i);
        }
        // six chains: from the shoulder of a pillar to a rock out there
        int[] tenus = {0, 3, 5, 6, 8, 11};
        for (int i : tenus) {
            double w = Math.toRadians(angle(i)), s = Math.sin(w), c = Math.cos(w), loin = 96 + 10 * u(i, 21, 0), monte = i % 2 == 0 ? 30 : 20;
            chaine(l, new double[]{s * 52.5, 20, c * 52.5}, new double[]{s * loin, 20 + monte, c * loin});
            ile(l, (int) Math.round(s * (loin + 7)), (int) (20 + monte), (int) Math.round(c * (loin + 7)), 9 + 3 * u(i, 22, 0), 40 + i);
        }
        l.sort(java.util.Comparator.comparingLong(o -> net.minecraft.world.level.ChunkPos.asLong((BlockPos) o[0])));
        return l;
    }

    private static void ile(List<Object[]> l, int cx, int cy, int cz, double r, int i) {
        int k = (int) Math.ceil(r), top = 0;
        for (int x = -k; x <= k; x++) {
            for (int z = -k; z <= k; z++) {
                double q = Math.sqrt(x * x + z * z) / r + 0.22 * (u(x / 2 + cx, 0, z / 2 + cz) - 0.5);
                if (q >= 1) {
                    continue;
                }
                int haut = (int) Math.round(1.6 * u((x + 40) / 3, i, (z + 40) / 3)), bas = (int) Math.round((1 - q * q) * r * 1.5 + 2.5 * u(x, i, z));
                top = x == 0 && z == 0 ? haut : top;
                for (int y = -bas; y <= haut; y++) {
                    double m = u(x + cx, y, z + cz);
                    l.add(new Object[]{new BlockPos(cx + x, cy + y, cz + z), m < 0.07 ? e("scarlet_magma") : m < 0.12 ? e("roche_de_braise") : y == haut && m < 0.45 ? e("scarlet_ash") : m < 0.40 ? b(Blocks.BASALT) : e("scorched_rock")});
                }
            }
        }
        if (r < 7.5) {
            return;
        }
        // on the larger ones, what the Legion had built: a gate still up, columns, a stretch of wall
        int s = h(i, 31, 0) % 3;
        for (int g = -1; g <= 1; g += 2) {
            int n = s == 0 ? 6 : 2 + h(i, 32 + g, 0) % 5;
            for (int y = 1; y <= n + 1; y++) {
                l.add(new Object[]{new BlockPos(cx + 3 * g, cy + top + y, cz), e(y == 1 ? "legion_socle" : y == n + 1 && s == 0 ? "legion_chapiteau" : "legion_pilier")});
            }
        }
        for (int x = -4; x <= 4; x++) {
            if (s == 0) {
                l.add(new Object[]{new BlockPos(cx + x, cy + top + 8, cz), e("legion_frise")});
                if (Math.abs(x) < 3) {
                    l.add(new Object[]{new BlockPos(cx + x, cy + top + 9, cz), e(x == 0 ? "legion_plaque" : "legion_tuile")});
                }
            } else if (s == 1) {
                for (int y = 1; y < 2 + 5 * u(x, 33, i); y++) {
                    l.add(new Object[]{new BlockPos(cx + x, cy + top + y, cz + 3), e(y == 4 ? "legion_frise" : "legion_rempart")});
                }
            }
        }
        if (s == 2) {
            for (int y = 1; y < 5; y++) {
                for (int q = 0; q < (y < 3 ? 3 : 1); q++) {
                    l.add(new Object[]{new BlockPos(cx + (q == 1 ? 1 : 0), cy + top + y, cz + 2 + (q == 2 ? 1 : 0)), e("scarlet_crystal_block")});
                }
            }
        }
    }

    /** A chain of great links between two points, one flat, one upright, as chains are. */
    private static void chaine(List<Object[]> l, double[] a, double[] b) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], n = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double[] d = {dx / n, dy / n, dz / n}, c = {-d[2], 0, d[0]};
        double m = Math.sqrt(c[0] * c[0] + c[2] * c[2]);
        c[0] /= m;
        c[2] /= m;
        double[] v = {c[1] * d[2] - c[2] * d[1], c[2] * d[0] - c[0] * d[2], c[0] * d[1] - c[1] * d[0]};
        java.util.Set<BlockPos> vus = new java.util.HashSet<>();
        int k = 0;
        for (double t = 0; t < n - 4; t += 5.4, k++) {
            double[] s = (k & 1) == 0 ? c : v;
            for (double w = 0; w < 2 * Math.PI; w += 0.10) {
                // (a link: longer than wide, its ends round; the chain hangs a little)
                double x = Math.cos(w), y = Math.sin(w), lg = 4.4 * Math.signum(x) * Math.pow(Math.abs(x), 0.55), la = 1.9 * Math.signum(y) * Math.pow(Math.abs(y), 0.55), q = t + 3.6 + lg, creux = 7 * (q / n) * (1 - q / n) * 2;
                BlockPos p = new BlockPos((int) Math.round(a[0] + d[0] * q + s[0] * la), (int) Math.round(a[1] + d[1] * q + s[1] * la - creux), (int) Math.round(a[2] + d[2] * q + s[2] * la));
                if (vus.add(p)) {
                    l.add(new Object[]{p, b(h(p.getX(), p.getY(), p.getZ()) % 9 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.NETHERITE_BLOCK)});
                }
            }
        }
    }

    /** Builds it, or puts everything back in its place: a little on each tick. */
    static final class Chantier {
        private final List<int[]> colonnes = new ArrayList<>();
        private final List<Object[]> iles;
        private int i, j;
        int poses;

        Chantier() {
            // chunk by chunk
            for (int cx = -4; cx <= 3; cx++) {
                for (int cz = -9; cz <= 3; cz++) {
                    for (int x = 0; x < 16; x++) {
                        for (int z = 0; z < 16; z++) {
                            if (dedans(cx * 16 + x, cz * 16 + z)) {
                                colonnes.add(new int[]{cx * 16 + x, cz * 16 + z});
                            }
                        }
                    }
                }
            }
            iles = iles();
        }

        /** True when it is done. */
        boolean avancer(ServerLevel w, BlockPos centre, long nanos) {
            long fin = System.nanoTime() + nanos;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            BlockState air = Blocks.AIR.defaultBlockState();
            while (i < colonnes.size()) {
                int[] c = colonnes.get(i++);
                for (int y = -2, h = haut(c[0], c[1]); y <= h; y++) { // (from below: a fire needs its stone)
                    BlockState voulu = bloc(c[0], y, c[1]);
                    voulu = voulu == null ? air : voulu;
                    if (w.getBlockState(p.set(centre.getX() + c[0], centre.getY() + y, centre.getZ() + c[1])) != voulu) {
                        w.setBlock(p, voulu, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
                        poses++;
                    }
                }
                if ((i & 7) == 0 && System.nanoTime() > fin) {
                    return false;
                }
            }
            while (j < iles.size()) {
                Object[] o = iles.get(j++);
                BlockPos q = centre.offset((BlockPos) o[0]);
                if (w.getBlockState(q).isAir()) {
                    w.setBlock(q, (BlockState) o[1], Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    poses++;
                }
                if ((j & 15) == 0 && System.nanoTime() > fin) {
                    return false;
                }
            }
            return true;
        }
    }
}
