package dev.behemothmoon.lieux;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * v2.50.0 - the villages of the Val (Alexandre, 29/12: "façon villageois": the same houses, never the same shape). The very planner
 * of the models (tools/maquette/village.py), brought to the game: streets, plots, relief; the same seed on the same land gives the same
 * village. Knows nothing of the game itself: heights are counted from the village's own ground, x east, z south.
 */
public final class Village {
    /** java.util.Random's own numbers, as the models draw them. */
    static final class Alea {
        private long s;

        Alea(long g) {
            s = (g ^ 0x5DEECE66DL) & ((1L << 48) - 1);
        }

        private int bits(int n) {
            s = (s * 0x5DEECE66DL + 0xB) & ((1L << 48) - 1);
            return (int) (s >> (48 - n));
        }

        int entier(int n) {
            if ((n & -n) == n) {
                return (int) ((n * (long) bits(31)) >> 31);
            }
            while (true) {
                int b = bits(31), v = b % n;
                if (b - v + n - 1 >= 0) {
                    return v;
                }
            }
        }

        double reel() {
            return (((long) bits(26) << 27) + bits(27)) * (1.0 / (1L << 53));
        }

        double entre(double a, double b) {
            return a + (b - a) * reel();
        }

        <T> List<T> melange(List<T> l) {
            for (int i = l.size() - 1; i > 0; i--) {
                Collections.swap(l, i, entier(i + 1));
            }
            return l;
        }
    }

    /** The land it is laid on. */
    public interface Terre {
        /** Height of the ground's top block, from the village's own. */
        double haut(int x, int z);

        default boolean eau(int x, int z) {
            return false;
        }

        /** Top block of the water. */
        default int niveau() {
            return -2;
        }

        /** The bed of a column of water. */
        default int fond(int x, int z) {
            return -4;
        }
    }

    public static final class Piece {
        public final String n;
        public final Plan plan;
        public final int ox, oz, k;
        /** x0, z0, x1, z1. */
        public int[] boite;
        public final int px, pz;
        /** Height of its ground; MIN_VALUE: not known yet. */
        public int y = Integer.MIN_VALUE;
        public boolean etal;

        Piece(String n, Plan plan, int ox, int oz, int k, int[] boite, int px, int pz) {
            this.n = n;
            this.plan = plan;
            this.ox = ox;
            this.oz = oz;
            this.k = k;
            this.boite = boite;
            this.px = px;
            this.pz = pz;
        }

        public int[] corps() {
            int[] c = plan.corps;
            int ax = Plan.tx(c[0], c[1], k) + ox, az = Plan.tz(c[0], c[1], k) + oz, bx = Plan.tx(c[2], c[3], k) + ox, bz = Plan.tz(c[2], c[3], k) + oz;
            return new int[]{Math.min(ax, bx), Math.min(az, bz), Math.max(ax, bx), Math.max(az, bz)};
        }
    }

    static final class Rue {
        final List<double[]> p;
        final int l;
        final String nom;

        Rue(List<double[]> p, int l, String nom) {
            this.p = p;
            this.l = l;
            this.nom = nom;
        }
    }

    /** Someone who stands in its streets or its meadows; y: of its feet. */
    public record Hote(int x, int y, int z, String qui, int yaw) {
    }

    private static final int[][] DV = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}}; // what a house turned k times looks at
    private static final int[][] CCW = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
    static final List<String> METIERS = List.of("tisserand", "cultivateur", "patre", "fleuriste", "forgeron", "veilleur", "astronome", "accordeur", "soigneur", "intendant", "musicien");
    private static final List<String> MAISONS = List.of("chaumiere", "famille", "jumelles", "haute", "longere"), CHAMPS = List.of("champ_orge", "champ_navet", "verger");
    private static final Map<String, Double> LOIN = new HashMap<>();
    public static final List<String> FORMES = List.of("croisee", "rue", "etoile", "ronde", "coteau");

    static {
        Object[] t = {"auberge", .12, "chapelle", .2, "intendant", .25, "haute", .2, "jumelles", .35, "forgeron", .4, "tisserand", .35, "fleuriste", .4, "musicien", .45, "accordeur", .5, "soigneur", .5,
                "famille", .45, "magie", .75, "astronome", .8, "veilleur", .95, "longere", .6, "chaumiere", .7, "patre", .95, "cultivateur", .95, "mine", 1.1, "champ_orge", 1.05, "champ_navet", .95, "verger", .95};
        for (int i = 0; i < t.length; i += 2) {
            LOIN.put((String) t[i], (Double) t[i + 1]);
        }
    }

    /** Half the side of the square everything is kept in. */
    private static final int G = 190, C = 2 * G + 1;
    private static final int PARVIS = 1, NET = 2, RUELLE = 3, SEUIL = 4, SENTIER = 5;

    public final String genre, forme;
    public final long graine;
    public final Terre terre;
    private final Alea r;
    final int metiers, portee;
    public final List<Piece> pieces = new ArrayList<>();
    final List<Rue> rues = new ArrayList<>();
    private final List<int[]> boites = new ArrayList<>();
    public final List<String> manque = new ArrayList<>();
    /** What kind of street a column is (0: none), and the columns in the order they were laid. */
    public final byte[] route = new byte[C * C];
    public final List<int[]> chemin = new ArrayList<>();
    /** The ground's top block once the village is laid, and the columns with half a block on top. */
    public final int[] sol = new int[C * C];
    public final boolean[] dalle = new boolean[C * C], fixe = new boolean[C * C];
    /** Lamps, gates and strollers by the streets, in the order they were set. */
    public final Map<Long, String> bords = new java.util.LinkedHashMap<>();
    public final List<Hote> hotes = new ArrayList<>();
    public final List<int[]> arbres = new ArrayList<>(), rochers = new ArrayList<>();
    public String place;
    /** Top block of the water, from the village's ground. */
    public final int eau;
    /** Columns where the land stays as it was. */
    public final boolean[] garde = new boolean[C * C];
    int rp;
    public int rayon, raides;

    public Village(String genre, String forme, long graine, Terre terre) {
        this.genre = genre;
        this.forme = forme;
        this.graine = graine;
        this.terre = terre;
        eau = terre.niveau();
        r = new Alea(graine);
        int[] t = switch (genre) {
            case "arrivee" -> new int[]{9999, 80};
            case "bourg" -> new int[]{9, 66};
            case "village" -> new int[]{5, 54};
            default -> new int[]{2, 42};
        };
        metiers = t[0];
        portee = t[1];
        placerCentre();
        tracer();
        batir();
        etals();
        border();
        hauteurs();
    }

    public static int c(int x, int z) {
        return (x + G) * C + z + G;
    }

    public static boolean dans(int x, int z) {
        return Math.abs(x) <= G && Math.abs(z) <= G;
    }

    private boolean route(int x, int z) {
        return dans(x, z) && route[c(x, z)] != 0;
    }

    private void paver(int x, int z, int quoi, boolean force) {
        if (dans(x, z)) {
            int i = c(x, z);
            if (route[i] == 0) {
                chemin.add(new int[]{x, z});
            } else if (!force) {
                return;
            }
            route[i] = (byte) quoi;
        }
    }

    private int parGenre(int arrivee, int bourg, int village, int hameau) {
        return switch (genre) {
            case "arrivee" -> arrivee;
            case "bourg" -> bourg;
            case "village" -> village;
            default -> hameau;
        };
    }

    private boolean arrivee() {
        return genre.equals("arrivee");
    }

    private static int rond(double v) {
        return (int) Math.rint(v);
    }

    private static double lisse(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    static double hypot(double a, double b) {
        return Math.sqrt(a * a + b * b);
    }

    // ------------------------------------------------------------------ 1. the square, and the Temple where travellers arrive

    Piece poser(String n, int x, int z, int k) {
        Plan p = Plan.de("val/" + n);
        int ox = x - Plan.tx(p.porte[0], p.porte[1], k), oz = z - Plan.tz(p.porte[0], p.porte[1], k);
        int[] b = p.boite;
        int ax = Plan.tx(b[0], b[1], k) + ox, az = Plan.tz(b[0], b[1], k) + oz, bx = Plan.tx(b[2], b[3], k) + ox, bz = Plan.tz(b[2], b[3], k) + oz;
        return new Piece(n, p, ox, oz, k, new int[]{Math.min(ax, bx), Math.min(az, bz), Math.max(ax, bx), Math.max(az, bz)}, x, z);
    }

    private void ajouter(Piece q) {
        pieces.add(q);
        boites.add(q.boite);
    }

    private void placerCentre() {
        place = arrivee() ? "place_arrivee" : genre.equals("hameau") ? new String[]{"place_fontaine", "place_arbre"}[r.entier(2)] : new String[]{"place_fontaine", "place_arbre", "place_halle"}[r.entier(3)];
        Plan p = Plan.de("val/" + place);
        rp = Math.max(Math.max(-p.boite[0], p.boite[2]), Math.max(-p.boite[1], p.boite[3]));
        ajouter(new Piece(place, p, 0, 0, 0, new int[]{-rp, -rp, rp, rp}, 0, 0));
        if (arrivee()) {
            ajouter(poser("temple", 0, -rp - 4, 0));
        }
    }

    // ------------------------------------------------------------------ 2. the streets

    private static boolean dedans(int[] q, double x, double z, double m) {
        return q[0] - m <= x && x <= q[2] + m && q[1] - m <= z && z <= q[3] + m;
    }

    private List<double[]> marche(double x, double z, double a, double l, int larg, String nom, double tenir) {
        List<double[]> p = new ArrayList<>();
        double b = a;
        for (int i = 0; i < (int) l; i++) {
            p.add(new double[]{x, z});
            b += (r.reel() - .5) * .30 - (b - a) * tenir;
            double X = x + Math.cos(b), Z = z + Math.sin(b);
            if (terre.eau(rond(X + 3 * Math.cos(b)), rond(Z + 3 * Math.sin(b)))) {
                break;
            }
            boolean mur = false;
            for (int k = 1; k < boites.size(); k++) {
                mur |= dedans(boites.get(k), X, Z, 3);
            }
            if (mur) {
                break;
            }
            x = X;
            z = Z;
        }
        if (p.size() > 10) {
            rues.add(new Rue(p, larg, nom));
        }
        return p;
    }

    private List<double[]> branche(double a, double l, int larg, String nom, double tenir) {
        return marche(Math.cos(a) * (rp - 1), Math.sin(a) * (rp - 1), a, l, larg, nom, tenir);
    }

    private void ruelles(List<double[]> p, int n, double l) {
        for (int j = 0; j < n; j++) {
            int i = Math.min((int) (p.size() * (j + 1.0) / (n + .35)), p.size() - 6);
            if (i < 8) {
                continue;
            }
            double a = angle(p, i);
            int c = Math.floorMod(j + graine, 2L) == 1 ? 1 : -1;
            marche(p.get(i)[0], p.get(i)[1], a + c * (Math.PI / 2 + r.entre(-.22, .22)), l, 3, "ruelle", .10);
        }
    }

    private static double angle(List<double[]> p, int i) {
        return Math.atan2(p.get(i)[1] - p.get(i - 4)[1], p.get(i)[0] - p.get(i - 4)[0]);
    }

    private void tracer() {
        double t = portee, pi = Math.PI;
        switch (forme) {
            case "croisee" -> {
                double a0 = r.entre(-.25, .25);
                double[] dirs = arrivee() ? new double[]{a0, a0 + pi / 2, a0 + pi} : new double[]{a0, a0 + pi / 2, a0 + pi, a0 - pi / 2};
                for (double a : dirs) {
                    double b = a + r.entre(-.18, .18);
                    ruelles(branche(b, t * r.entre(.85, 1.1), 4, "rue", .10), t > 50 ? 2 : 1, t * .42);
                }
                if (arrivee()) {
                    for (int c = -1; c <= 1; c += 2) { // (a street on each side of the Temple)
                        List<double[]> p = null;
                        for (Rue q : rues) {
                            if (q.nom.equals("rue") && c * q.p.get(q.p.size() - 1)[0] > 30) {
                                p = q.p;
                                break;
                            }
                        }
                        if (p != null) {
                            int i = 0;
                            for (int k = 1; k < p.size(); k++) {
                                if (Math.abs(p.get(k)[0] - c * 31) < Math.abs(p.get(i)[0] - c * 31)) {
                                    i = k;
                                }
                            }
                            ruelles(marche(p.get(i)[0], p.get(i)[1], -pi / 2 + r.entre(-.04, .04), 92, 4, "rue du Temple", .3), 2, 30);
                        }
                    }
                }
            }
            case "rue" -> {
                double a0 = r.entre(-.5, .5);
                a0 += r.entier(2) != 0 ? pi / 2 : 0;
                for (double a : new double[]{a0, a0 + pi}) {
                    ruelles(branche(a, t * 1.5, 4, "rue", .05), 3, t * .36);
                }
            }
            case "etoile" -> {
                int n = t > 60 ? 5 : 3;
                double a0 = r.entre(0, 2 * pi);
                for (int i = 0; i < n; i++) {
                    double b = a0 + i * 2 * pi / n + r.entre(-.12, .12);
                    ruelles(branche(b, t * r.entre(.8, 1.05), 4, "rue", .10), n == 5 ? 1 : 2, t * .38);
                }
            }
            case "ronde" -> {
                double R = rp + 27 + r.entier(5), a0 = r.entre(0, 2 * pi);
                int n = t > 60 ? 4 : 3, tours = (int) (2 * pi * R);
                double w = r.entre(0, 6);
                List<double[]> a = new ArrayList<>();
                for (int i = 0; i <= tours; i++) {
                    double q = i * 2 * pi / tours, x = (R * (1 + .07 * Math.sin(3 * q + w))) * Math.cos(q), z = (R * (1 + .07 * Math.sin(3 * q + w))) * Math.sin(q);
                    if (!terre.eau(rond(x), rond(z))) {
                        a.add(new double[]{x, z});
                    }
                }
                if (a.size() > 10) {
                    rues.add(new Rue(a, 4, "anneau"));
                }
                for (int i = 0; i < n; i++) {
                    boolean g = i % 2 == 0;
                    List<double[]> p = branche(a0 + i * 2 * pi / n + r.entre(-.15, .15), g ? t * 1.1 : R - rp, g ? 4 : 3, "rue", .10);
                    if (g && p.size() > 45) {
                        int k = p.size() - 14;
                        double b = angle(p, k);
                        for (int c = -1; c <= 1; c += 2) {
                            marche(p.get(k)[0], p.get(k)[1], b + c * pi / 2 + r.entre(-.2, .2), 32, 3, "ruelle", .10);
                        }
                    }
                }
            }
            default -> { // coteau
                double a0 = r.entre(-.12, .12);
                branche(a0, t, 4, "rue", .10);
                branche(a0 + pi, t, 4, "rue", .10);
                List<double[]> m = branche(-pi / 2 + r.entre(-.1, .1), 34, 3, "montée", .10);
                if (!m.isEmpty()) {
                    double[] f = m.get(m.size() - 1);
                    marche(f[0], f[1], a0, t * .8, 4, "rue haute", .10);
                    marche(f[0], f[1], a0 + pi, t * .8, 4, "rue haute", .10);
                }
                branche(pi / 2 + r.entre(-.2, .2), t * .5, 3, "rue", .10);
            }
        }
        for (Rue q : rues) {
            int quoi = switch (q.nom) {
                case "rue", "rue haute", "anneau", "rue du pont" -> NET;
                default -> RUELLE;
            };
            for (int i = 0; i < q.p.size(); i++) {
                double x = q.p.get(i)[0], z = q.p.get(i)[1], l = q.l / 2.0 + (i % 7 < 3 ? .35 : 0);
                for (int a = (int) (x - l) - 1; a <= (int) (x + l) + 1; a++) {
                    for (int b = (int) (z - l) - 1; b <= (int) (z + l) + 1; b++) {
                        if (hypot(a - x, b - z) <= l && Math.max(Math.abs(a), Math.abs(b)) > rp - 2) {
                            boolean mur = false;
                            for (int k = 1; k < boites.size(); k++) {
                                mur |= dedans(boites.get(k), a, b, 1);
                            }
                            if (!mur) {
                                paver(a, b, quoi, true);
                            }
                        }
                    }
                }
            }
        }
        if (arrivee()) { // (the wide way from the square to the Temple's stair)
            for (int x = -5; x <= 5; x++) {
                for (int z = -rp - 5; z < -rp + 3; z++) {
                    paver(x, z, PARVIS, true);
                }
            }
        }
    }

    // ------------------------------------------------------------------ 3. the houses along the streets

    private static boolean touche(int[] b, int[] q, int m) {
        return b[0] - m <= q[2] && b[2] + m >= q[0] && b[1] - m <= q[3] && b[3] + m >= q[1];
    }

    private boolean libre(int[] b) {
        for (int[] q : boites) {
            if (touche(b, q, 2)) {
                return false;
            }
        }
        if (!dans(b[0] - 12, b[1] - 12) || !dans(b[2] + 12, b[3] + 12)) {
            return false;
        }
        double lo = 1e9, hi = -1e9;
        for (int x : new int[]{b[0], Math.floorDiv(b[0] + b[2], 2), b[2]}) {
            for (int z : new int[]{b[1], Math.floorDiv(b[1] + b[3], 2), b[3]}) {
                double h = terre.haut(x, z);
                lo = Math.min(lo, h);
                hi = Math.max(hi, h);
            }
        }
        if (hi - lo > 6) {
            return false;
        }
        for (int x = b[0] - 1; x <= b[2] + 1; x++) {
            for (int z = b[1] - 1; z <= b[3] + 1; z++) {
                if (route(x, z) || terre.eau(x, z)) {
                    return false;
                }
            }
        }
        return true;
    }

    private record Lot(double e, double x, double z, int k, int l) {
    }

    private List<Lot> lots() {
        List<Lot> out = new ArrayList<>();
        for (Rue q : rues) {
            List<double[]> p = q.p;
            for (int i = 3; i < p.size() - 2; i += 2) {
                double tx = p.get(i + 2)[0] - p.get(i - 2)[0], tz = p.get(i + 2)[1] - p.get(i - 2)[1], n = hypot(tx, tz);
                n = n == 0 ? 1 : n;
                tx /= n;
                tz /= n;
                for (int c = -1; c <= 1; c += 2) {
                    double nx = -tz * c, nz = tx * c;
                    int k = Math.abs(nx) > Math.abs(nz) ? nx > 0 ? 1 : 3 : nz > 0 ? 2 : 0; // (its front looks at the street)
                    if (Math.max(Math.abs(nx), Math.abs(nz)) < .74 && i % 4 != 0) {
                        continue;
                    }
                    out.add(new Lot(hypot(p.get(i)[0], p.get(i)[1]) / portee, p.get(i)[0], p.get(i)[1], k, q.l));
                }
            }
        }
        return out;
    }

    private void placer(String n, List<Lot> lots) {
        Piece best = null;
        double note = 0, but = LOIN.getOrDefault(n, .5);
        for (Lot t : lots) {
            double v = Math.abs(t.e - but) + .22 * r.reel();
            if (best != null && v >= note) {
                continue;
            }
            int[] f = DV[t.k];
            for (int d = 0; d < 5; d++) {
                int x = rond(t.x - f[0] * (t.l / 2.0 + 1.6 + d)), z = rond(t.z - f[1] * (t.l / 2.0 + 1.6 + d));
                Piece q = poser(n, x, z, t.k);
                if (libre(q.boite)) {
                    note = v;
                    best = q;
                    break;
                }
            }
        }
        if (best == null) {
            manque.add(n);
        } else {
            ajouter(best);
        }
    }

    private void batir() {
        List<String> q = new ArrayList<>();
        batirEau();
        List<String> met = r.melange(new ArrayList<>(METIERS));
        met = arrivee() ? METIERS : met.subList(0, Math.min(metiers, met.size()));
        if (!genre.equals("hameau")) {
            q.add("auberge");
        }
        if (!arrivee()) {
            q.add("chapelle");
        }
        q.addAll(met);
        List<String> mai = new ArrayList<>();
        for (int i = 0; i < parGenre(10, 8, 6, 5); i++) {
            mai.add(MAISONS.get(i % 5));
        }
        q.addAll(r.melange(mai));
        boolean gros = arrivee() || genre.equals("bourg");
        if (gros || r.entier(3) == 0) {
            q.add("magie");
        }
        if (gros || r.entier(3) == 0) {
            q.add("mine");
        }
        for (int i = parGenre(5, 4, 3, 2); i > 0; i--) {
            q.add(CHAMPS.get(r.entier(3)));
        }
        List<Lot> l = lots();
        q.sort(Comparator.comparingInt(n -> n.equals("auberge") || n.equals("chapelle") || n.equals("mine") ? 0 : MAISONS.contains(n) ? 2 : CHAMPS.contains(n) ? 3 : 1));
        for (String n : q) {
            placer(n, l);
        }
        for (String n : new String[]{"chaumiere", "haute", "haute", "chaumiere"}) { // (one more gap by a street? a small house)
            int k = manque.size();
            placer(n, l);
            while (manque.size() > k) {
                manque.remove(k);
            }
        }
    }

    /** The ferryman and the fisherman: only where the village has water, their east side (turned with the house) in it. */
    private void batirEau() {
        for (String n : new String[]{"passeur", "pecheur"}) {
            Plan p = Plan.de("val/" + n);
            int rive = n.equals("passeur") ? 8 : 6; // (where the bank runs in their plans: val/passeur.py, val/pecheur.py)
            Piece best = null;
            double note = 1e9;
            for (int x = -portee; x <= portee; x += 2) {
                for (int z = -portee; z <= portee; z += 2) {
                    if (!terre.eau(x, z) || hypot(x, z) > portee * 1.1) {
                        continue;
                    }
                    for (int k = 0; k < 4; k++) {
                        // (x, z): the first column of water, in front of the middle of the house
                        int mz = (p.boite[1] + p.boite[3]) / 2, ox = x - Plan.tx(rive, mz, k), oz = z - Plan.tz(rive, mz, k);
                        double v = Math.abs(hypot(x, z) - (n.equals("pecheur") ? 22 : 36));
                        if (v >= note || !auBord(p, rive, ox, oz, k)) {
                            continue;
                        }
                        Piece q = poser(n, ox + Plan.tx(p.porte[0], p.porte[1], k), oz + Plan.tz(p.porte[0], p.porte[1], k), k);
                        boolean pris = !dans(q.boite[0] - 12, q.boite[1] - 12) || !dans(q.boite[2] + 12, q.boite[3] + 12);
                        for (int[] b : boites) {
                            pris |= touche(q.boite, b, 1);
                        }
                        for (int a = q.boite[0] - 1; !pris && a <= q.boite[2] + 1; a++) {
                            for (int b = q.boite[1] - 1; b <= q.boite[3] + 1; b++) {
                                pris |= route(a, b);
                            }
                        }
                        if (!pris) {
                            note = v;
                            best = q;
                        }
                    }
                }
            }
            if (best != null) {
                List<int[]> s = sentier(best);
                if (s == null) {
                    continue; // (nobody could walk to it)
                }
                best.y = eau + 1;
                ajouter(best);
                for (int[] c : s) {
                    paver(c[0], c[1], SENTIER, false);
                }
            }
        }
    }

    private boolean auBord(Plan p, int rive, int ox, int oz, int k) {
        for (int b = p.boite[1]; b <= p.boite[3]; b += 2) {
            for (int a = p.boite[0]; a <= p.boite[2] + 1; a += 2) {
                int x = ox + Plan.tx(a, b, k), z = oz + Plan.tz(a, b, k);
                if (a >= rive + 2 && !terre.eau(x, z)) {
                    return false;
                }
                if (a <= rive - 3 && (terre.eau(x, z) || terre.haut(x, z) > 4 - 0)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** A path from its door to the nearest street. */
    private List<int[]> sentier(Piece q) {
        int[] de = new int[C * C];
        Arrays.fill(de, -2);
        ArrayDeque<int[]> f = new ArrayDeque<>();
        int[] s = {q.px, q.pz};
        de[c(s[0], s[1])] = -1;
        f.add(s);
        while (!f.isEmpty()) {
            int[] a = f.poll();
            if (route(a[0], a[1])) {
                List<int[]> out = new ArrayList<>();
                for (int i = c(a[0], a[1]); i >= 0; i = de[i]) {
                    int x = i / C - G, z = i % C - G;
                    out.add(new int[]{x, z});
                    if (!terre.eau(x - 1, z) && !bati(x - 1, z, q)) {
                        out.add(new int[]{x - 1, z});
                    }
                }
                return out;
            }
            for (int[] d : DV) {
                int x = a[0] + d[0], z = a[1] + d[1];
                if (dans(x, z) && hypot(x, z) < portee * 1.6 && de[c(x, z)] == -2 && !terre.eau(x, z) && !bati(x, z, q) && Math.abs(terre.haut(x, z) - terre.haut(a[0], a[1])) < 2.5) {
                    de[c(x, z)] = c(a[0], a[1]);
                    f.add(new int[]{x, z});
                }
            }
        }
        return null;
    }

    private boolean bati(int x, int z, Piece q) {
        if (dedans(q.boite, x, z, 0)) {
            return true;
        }
        for (int[] b : boites) {
            if (dedans(b, x, z, 0)) {
                return b != boites.get(0);
            }
        }
        return false;
    }

    /** The stalls at the edge of the square, looking at its middle, out of the streets' way. */
    private void etals() {
        Plan p = Plan.de("val/" + place);
        List<Double> axes = new ArrayList<>();
        for (Rue q : rues) {
            double[] a = q.p.get(0);
            if (Math.abs(hypot(a[0], a[1]) - rp + 1) < 1.5) {
                axes.add(Math.atan2(a[1], a[0]));
            }
        }
        if (arrivee()) {
            axes.add(-Math.PI / 2);
        }
        List<int[]> l = new ArrayList<>();
        for (int k = 0; k < 4; k++) {
            for (int t = -rp + 3; t < rp - 2; t++) {
                l.add(new int[]{Plan.tx(t, -rp + 2, k), Plan.tz(t, -rp + 2, k), k});
            }
        }
        r.melange(l);
        l.sort(Comparator.comparing(c -> Math.abs(c[0]) > rp - 5 && Math.abs(c[1]) > rp - 5));
        int n = parGenre(5, 3, 2, 1);
        List<int[]> pris = new ArrayList<>();
        for (int[] c : l) {
            if (pris.size() == n) {
                break;
            }
            int x0 = 999, z0 = 999, x1 = -999, z1 = -999;
            boolean non = false;
            for (int i = -2; i < 3; i++) {
                for (int j = -2; j < 2; j++) {
                    int x = c[0] + Plan.tx(i, j, c[2]), z = c[1] + Plan.tz(i, j, c[2]);
                    x0 = Math.min(x0, x);
                    z0 = Math.min(z0, z);
                    x1 = Math.max(x1, x);
                    z1 = Math.max(z1, z);
                    non |= p.plein(x, z, 1) || habite(p, x, z) || enRue(x, z, axes) || terre.eau(x, z);
                    for (int k = 1; k < boites.size(); k++) {
                        non |= dedans(boites.get(k), x, z, 0);
                    }
                }
            }
            for (int[] a : pris) {
                non |= Math.abs(c[0] - a[0]) + Math.abs(c[1] - a[1]) < 8;
            }
            if (non) {
                continue;
            }
            Piece q = new Piece("etal_" + (pris.size() % 4 + 1), Plan.de("val/etal_" + (pris.size() % 4 + 1)), c[0], c[1], c[2], new int[]{x0, z0, x1, z1}, c[0], c[1]);
            q.etal = true;
            pris.add(c);
            pieces.add(q);
        }
    }

    private static boolean habite(Plan p, int x, int z) {
        for (Plan.Habitant h : p.habitants) {
            if (h.x() == x && h.z() == z && h.y() >= 1) {
                return true;
            }
        }
        return false;
    }

    private boolean enRue(int x, int z, List<Double> axes) {
        if (route(x, z)) {
            return true;
        }
        for (double a : axes) {
            if (x * Math.cos(a) + z * Math.sin(a) > 0 && Math.abs(-x * Math.sin(a) + z * Math.cos(a)) < (!arrivee() || a != -Math.PI / 2 ? 3.2 : 6.5)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ 4. doorsteps, lamps, gates, strollers

    private boolean occupe(int x, int z) {
        for (int[] b : boites) {
            if (dedans(b, x, z, 1)) {
                return true;
            }
        }
        return false;
    }

    private static long cle(int x, int z) {
        return (long) x << 32 ^ z & 0xFFFFFFFFL;
    }

    private void border() {
        for (int i = 1; i < pieces.size(); i++) {
            Piece q = pieces.get(i);
            if (q.n.equals("temple") || q.n.equals("passeur") || q.n.equals("pecheur") || q.etal) {
                continue;
            }
            int[] f = DV[q.k], g = CCW[q.k];
            int x = q.px, z = q.pz;
            for (int j = 0; j < 9; j++) {
                if (route(x, z) && j != 0) {
                    break;
                }
                paver(x, z, SEUIL, false);
                if (j == 0 || !occupe(x + g[0], z + g[1])) {
                    paver(x + g[0], z + g[1], SEUIL, false);
                }
                x += f[0];
                z += f[1];
            }
        }
        int n = 0;
        for (Rue q : rues) {
            List<double[]> p = q.p;
            for (int i = 6; i < p.size() - 3; i += 12) {
                double tx = p.get(i + 1)[0] - p.get(i - 1)[0], tz = p.get(i + 1)[1] - p.get(i - 1)[1], t = hypot(tx, tz);
                t = t == 0 ? 1 : t;
                int c = n % 2 == 1 ? 1 : -1;
                n++;
                for (double d : new double[]{q.l / 2.0 + 1.2, q.l / 2.0 + 2}) {
                    int x = rond(p.get(i)[0] - tz / t * c * d), z = rond(p.get(i)[1] + tx / t * c * d);
                    if (!route(x, z) && !occupe(x, z) && !terre.eau(x, z)) {
                        bords.put(cle(x, z), "lampadaire");
                        break;
                    }
                }
            }
            if (grande(q)) { // two stones at the end of the street
                int i = p.size() - 3;
                double tx = p.get(i + 1)[0] - p.get(i - 1)[0], tz = p.get(i + 1)[1] - p.get(i - 1)[1], t = hypot(tx, tz);
                t = t == 0 ? 1 : t;
                for (int c = -1; c <= 1; c += 2) {
                    int x = rond(p.get(i)[0] - tz / t * c * (q.l / 2.0 + 1.4)), z = rond(p.get(i)[1] + tx / t * c * (q.l / 2.0 + 1.4));
                    if (!route(x, z) && !occupe(x, z) && !terre.eau(x, z)) {
                        bords.put(cle(x, z), "entree");
                    }
                }
            }
            for (int i = 9; i < p.size() - 4; i += 17) {
                if (r.entier(3) != 0) {
                    bords.putIfAbsent(cle(rond(p.get(i)[0]), rond(p.get(i)[1])), "pnj");
                }
            }
        }
    }

    private static boolean grande(Rue q) {
        return (q.nom.equals("rue") || q.nom.equals("rue haute") || q.nom.equals("rue du pont")) && q.p.size() > 30;
    }

    // ------------------------------------------------------------------ 5. the relief: flat plots, and streets where nobody has to jump

    private double[] devant(Piece q, double[] w, boolean[] ok) {
        int x = q.px, z = q.pz;
        int[] f = DV[q.k];
        for (int i = 0; i < 9; i++) {
            if (route(x, z) && route[c(x, z)] != SEUIL && ok[c(x, z)]) {
                return new double[]{w[c(x, z)], i};
            }
            x += f[0];
            z += f[1];
        }
        return new double[]{terre.haut(q.px, q.pz), 2};
    }

    private void hauteurs() {
        double[] w = new double[C * C];
        boolean[] ok = new boolean[C * C];
        List<int[]> sec = new ArrayList<>();
        for (int[] c : chemin) {
            if (!terre.eau(c[0], c[1])) {
                sec.add(c);
                ok[c(c[0], c[1])] = true;
                w[c(c[0], c[1])] = terre.haut(c[0], c[1]);
            }
        }
        for (int i = 0; i < 10; i++) {
            double[] v = w.clone();
            for (int[] c : sec) {
                double s = 0;
                int n = 0;
                for (int a = -1; a < 2; a++) {
                    for (int b = -1; b < 2; b++) {
                        if (dans(c[0] + a, c[1] + b) && ok[c(c[0] + a, c[1] + b)]) {
                            s += w[c(c[0] + a, c[1] + b)];
                            n++;
                        }
                    }
                }
                v[c(c[0], c[1])] = s / n;
            }
            w = v;
        }
        int T = 0;
        for (int i = 0; i < pieces.size(); i++) {
            Piece q = pieces.get(i);
            int[] b = q.boite;
            if (q.y == Integer.MIN_VALUE) {
                List<Double> h = new ArrayList<>();
                for (int a = b[0]; a <= b[2]; a += 2) {
                    for (int c = b[1]; c <= b[3]; c += 2) {
                        h.add(terre.haut(a, c));
                    }
                }
                Collections.sort(h);
                double m = h.get(h.size() / 2);
                double[] d = devant(q, w, ok);
                double e = Math.min(1.2, d[1] * .22);
                q.y = (int) Math.floor((i == 0 ? m : Math.max(d[0] - e, Math.min(d[0] + e, m))) + .5);
            }
            if (i == 0) {
                T = q.y;
            }
        }
        List<int[]> bo = new ArrayList<>();
        int far = 0;
        for (Piece q : pieces) {
            if (q.n.equals("temple") || q.etal) {
                q.y = T;
            }
            if (!q.etal) {
                bo.add(new int[]{q.boite[0], q.boite[1], q.boite[2], q.boite[3], q.y});
                for (int v : q.boite) {
                    far = Math.max(far, Math.abs(v));
                }
            }
        }
        final int m = 9, R = rayon = Math.min(G, far + 10);
        double[] t = new double[C * C];
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                if (terre.eau(x, z)) {
                    t[c(x, z)] = terre.fond(x, z);
                    garde[c(x, z)] = true;
                    continue;
                }
                double reste = 1, haut = 0, poids = 0;
                Integer net = null;
                for (int[] b : bo) {
                    double d = hypot(Math.max(Math.max(b[0] - 1 - x, 0), x - b[2] - 1), Math.max(Math.max(b[1] - 1 - z, 0), z - b[3] - 1));
                    if (d == 0) {
                        net = b[4];
                        break;
                    }
                    if (d < m) {
                        double v = (1 - lisse(d / m)) / (d * d);
                        reste *= lisse(d / m);
                        haut += v * b[4];
                        poids += v;
                    }
                }
                garde[c(x, z)] = net == null && poids == 0;
                t[c(x, z)] = net != null ? net : terre.haut(x, z) * reste + (poids != 0 ? haut / poids : 0) * (1 - reste);
            }
        }
        for (Piece q : pieces) { // (the doorstep is always level with the house)
            if (q != pieces.get(0) && !q.etal && Math.max(Math.abs(q.px), Math.abs(q.pz)) <= R) {
                t[c(q.px, q.pz)] = q.y;
            }
        }
        for (int[] b : bo) {
            for (int x = b[0] - 1; x <= b[2] + 1; x++) {
                for (int z = b[1] - 1; z <= b[3] + 1; z++) {
                    fixe[c(x, z)] = true;
                }
            }
        }
        List<int[]> lib = new ArrayList<>(), dur = new ArrayList<>();
        boolean[] enR = new boolean[C * C], enD = new boolean[C * C];
        for (int[] c : chemin) {
            if (Math.max(Math.abs(c[0]), Math.abs(c[1])) > R) {
                continue;
            }
            int i = c(c[0], c[1]);
            garde[i] = false;
            boolean e = terre.eau(c[0], c[1]);
            if (e) {
                t[i] = eau + 1;
            }
            if (!fixe[i] && !e) {
                lib.add(c);
                enR[i] = true;
            } else {
                dur.add(c);
                enD[i] = true;
            }
        }
        for (int k = 0; k < 14; k++) { // the streets smooth out
            double[] v = t.clone();
            for (int[] c : lib) {
                v[c(c[0], c[1])] = moyenne(t, c, R, true);
            }
            t = v;
        }
        List<int[]> pres = new ArrayList<>();
        boolean[] vu = new boolean[C * C];
        for (int[] c : chemin) {
            for (int a = -3; a < 4; a++) {
                for (int b = -3; b < 4; b++) {
                    int x = c[0] + a, z = c[1] + b;
                    if (Math.max(Math.abs(x), Math.abs(z)) <= R && !vu[c(x, z)]) {
                        vu[c(x, z)] = true;
                        if (route[c(x, z)] == 0 && !fixe[c(x, z)] && !terre.eau(x, z)) {
                            pres.add(new int[]{x, z});
                            garde[c(x, z)] = false;
                        }
                    }
                }
            }
        }
        for (int k = 0; k < 3; k++) { // and the grass follows the street
            double[] v = t.clone();
            for (int[] c : pres) {
                v[c(c[0], c[1])] = moyenne(t, c, R, false);
            }
            t = v;
        }
        int[] demi = new int[C * C];
        for (int[] c : lib) {
            demi[c(c[0], c[1])] = (int) Math.floor(2 * t[c(c[0], c[1])] + .5);
        }
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                sol[c(x, z)] = (int) Math.floor(t[c(x, z)] + .5);
            }
        }
        for (int[] c : dur) {
            demi[c(c[0], c[1])] = 2 * sol[c(c[0], c[1])];
        }
        for (int sens = 1; sens >= -1; sens -= 2) { // never more than half a block from one step to the next: first planed down, then filled up
            ArrayDeque<int[]> f = new ArrayDeque<>(dur);
            f.addAll(lib);
            while (!f.isEmpty()) {
                int[] c = f.poll();
                int h = sens * demi[c(c[0], c[1])];
                for (int[] d : DV) {
                    int x = c[0] + d[0], z = c[1] + d[1];
                    if (dans(x, z) && enR[c(x, z)] && sens * demi[c(x, z)] > h + 1) {
                        demi[c(x, z)] = sens * (h + 1);
                        f.add(new int[]{x, z});
                    }
                }
            }
        }
        raides = 0;
        for (List<int[]> l : List.of(lib, dur)) {
            for (int[] c : l) {
                for (int[] d : DV) {
                    int x = c[0] + d[0], z = c[1] + d[1];
                    if (dans(x, z) && (enR[c(x, z)] || enD[c(x, z)]) && Math.abs(demi[c(x, z)] - demi[c(c[0], c[1])]) > 1) {
                        raides++;
                    }
                }
            }
        }
        for (int[] c : lib) {
            int i = c(c[0], c[1]);
            dalle[i] = Math.floorMod(demi[i], 2) == 1;
            sol[i] = Math.floorDiv(demi[i], 2);
        }
        int[] niv = new int[C * C];
        boolean[] la = new boolean[C * C];
        ArrayDeque<int[]> f = new ArrayDeque<>();
        for (int[] c : chemin) {
            int i = c(c[0], c[1]);
            if (Math.max(Math.abs(c[0]), Math.abs(c[1])) <= R && !terre.eau(c[0], c[1])) {
                niv[i] = enR[i] ? Math.floorDiv(demi[i] + 1, 2) : sol[i];
                la[i] = true;
                f.add(new int[]{c[0], c[1], 0});
            }
        }
        while (!f.isEmpty()) { // the grass level with the street, then one block of bank a step at most
            int[] c = f.poll();
            if (c[2] > 6) {
                continue;
            }
            int h = niv[c(c[0], c[1])];
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = c[0] + d[0], z = c[1] + d[1];
                if (Math.max(Math.abs(x), Math.abs(z)) > R) {
                    continue;
                }
                int i = c(x, z);
                if (la[i] || fixe[i] || terre.eau(x, z)) {
                    continue;
                }
                la[i] = true;
                garde[i] = false;
                niv[i] = sol[i] = c[2] == 0 ? h : Math.max(h - 1, Math.min(h + 1, sol[i]));
                f.add(new int[]{x, z, c[2] + 1});
            }
        }
    }

    private double moyenne(double[] t, int[] c, int R, boolean rue) {
        double s = 0;
        int n = 0;
        for (int a = -1; a < 2; a++) {
            for (int b = -1; b < 2; b++) {
                int x = c[0] + a, z = c[1] + b;
                if (Math.max(Math.abs(x), Math.abs(z)) > R) {
                    continue;
                }
                int i = c(x, z);
                if (rue ? route[i] != 0 || fixe[i] : !terre.eau(x, z)) {
                    s += t[i];
                    n++;
                }
            }
        }
        return s / n;
    }

    // ------------------------------------------------------------------ 6. trees, guards and beasts

    private boolean[] bati;

    /** Is a column taken by something taller than grass? */
    private boolean bati(int x, int z) {
        if (bati == null) {
            bati = new boolean[C * C];
            for (Piece q : pieces) {
                Plan p = q.plan;
                for (int a = p.x0; a < p.x0 + p.larg; a++) {
                    for (int b = p.z0; b < p.z0 + p.prof; b++) {
                        int X = Plan.tx(a, b, q.k) + q.ox, Z = Plan.tz(a, b, q.k) + q.oz;
                        if (dans(X, Z) && p.plein(a, b, 1)) {
                            bati[c(X, Z)] = true;
                        }
                    }
                }
                for (Plan.Habitant h : p.habitants) {
                    int X = Plan.tx(h.x(), h.z(), q.k) + q.ox, Z = Plan.tz(h.x(), h.z(), q.k) + q.oz;
                    if (dans(X, Z)) {
                        bati[c(X, Z)] = true;
                    }
                }
            }
            bords.forEach((k, v) -> {
                int x0 = (int) (k >> 32), z0 = (int) (long) k;
                if (dans(x0, z0)) {
                    bati[c(x0, z0)] = true;
                }
            });
        }
        return bati[c(x, z)];
    }

    private boolean libre(int x, int z, int l) {
        for (int a = -l; a <= l; a++) {
            for (int b = -l; b <= l; b++) {
                int X = x + a, Z = z + b;
                if (Math.max(Math.abs(X), Math.abs(Z)) > rayon || terre.eau(X, Z) || sol[c(X, Z)] != sol[c(x, z)] || bati(X, Z)) {
                    return false;
                }
            }
        }
        return !dalle[c(x, z)];
    }

    private void hote(int x, int z, String qui, double yaw) {
        hotes.add(new Hote(x, sol[c(x, z)] + 1, z, qui, Math.floorMod(rond(yaw), 360)));
    }

    private boolean loin(int x, int z, double d) {
        for (Hote h : hotes) {
            if (hypot(x - h.x, z - h.z) < d) {
                return false;
            }
        }
        return true;
    }

    private double ecart(int x, int z) {
        double d = 999;
        for (Piece q : pieces) {
            int[] b = q.boite;
            d = Math.min(d, hypot(Math.max(Math.max(b[0] - x, 0), x - b[2]), Math.max(Math.max(b[1] - z, 0), z - b[3])));
        }
        return d;
    }

    /** Trees far from the roofs; then the golems, a lancer at the end of each wide street, the rounds, and the beasts of the meadows. */
    public Village peupler() {
        Alea a = new Alea(3);
        List<int[]> corps = new ArrayList<>();
        for (Piece q : pieces) {
            corps.add(q.corps());
        }
        int w = 2 * rayon + 1;
        for (int i = w * w / 60; i > 0; i--) {
            int x = a.entier(w - 10) - rayon + 5, z = a.entier(w - 10) - rayon + 5;
            boolean non = terre.eau(x, z) || route(x, z);
            for (int[] b : corps) {
                non |= dedans(b, x, z, 5);
            }
            for (int[] t : arbres) {
                non |= hypot(x - t[0], z - t[1]) < 7;
            }
            for (int p = -2; p <= 2; p += 2) {
                for (int q = -2; q <= 2; q += 2) {
                    non |= route(x + p, z + q);
                }
            }
            if (non || hypot(x, z) < portee * .7 && a.entier(3) != 0) {
                continue;
            }
            arbres.add(new int[]{x, z, 5 + a.entier(3)});
        }
        bati(0, 0);
        for (int[] t : arbres) {
            bati[c(t[0], t[1])] = true;
        }
        Alea g = new Alea(graine * 31 + 7);
        record Case(int x, int z, double yaw, int l) {
        }
        List<Case> tout = new ArrayList<>(), large = new ArrayList<>();
        for (Rue q : rues) {
            for (int i = 4; i < q.p.size() - 2; i += 2) {
                double[] p = q.p.get(i - 2), s = q.p.get(i + 2);
                tout.add(new Case(rond(q.p.get(i)[0]), rond(q.p.get(i)[1]), -Math.toDegrees(Math.atan2(s[0] - p[0], s[1] - p[1])), q.l));
            }
        }
        g.melange(tout);
        for (int min = 4; min >= 0 && large.isEmpty(); min -= 4) {
            for (Case c : tout) {
                if (c.l >= min && libre(c.x, c.z, 1)) {
                    large.add(c);
                }
            }
        }
        Case g0 = null;
        for (int i = 0; i < parGenre(2, 2, 1, 1) && !large.isEmpty(); i++) {
            Case best = null;
            double v = 1e9;
            for (Case c : large) {
                double d = hypot(c.x, c.z), e = i == 0 ? Math.abs(d - rp - 9) : .3 * Math.abs(d - portee * .6) - Math.min(hypot(c.x - g0.x, c.z - g0.z), portee * 1.1);
                if (e < v) {
                    v = e;
                    best = c;
                }
            }
            g0 = i == 0 ? best : g0;
            hote(best.x, best.z, "golem_de_selenite", best.yaw);
        }
        int lanciers = 0;
        for (Rue q : rues) {
            if (!grande(q)) {
                continue;
            }
            for (int i = q.p.size() - 3; i > q.p.size() - 12; i--) {
                double[] p = q.p.get(i), s = q.p.get(i - 3);
                int x = rond(p[0]), z = rond(p[1]);
                if (dans(x, z) && libre(x, z, 0) && loin(x, z, 4)) {
                    hote(x, z, lanciers++ % 2 == 0 ? "lancier_ivoire" : "lancier_jade", -Math.toDegrees(Math.atan2(p[0] - s[0], p[1] - s[1])));
                    break;
                }
            }
        }
        for (String n : switch (genre) {
            case "arrivee" -> List.of("rempart_ivoire", "archer_jade", "cavalier_ivoire", "eclaireuse_jade", "archer_ivoire", "rempart_jade");
            case "bourg" -> List.of("rempart_jade", "archer_ivoire", "cavalier_jade", "eclaireuse_ivoire");
            case "village" -> List.of("archer_jade", "eclaireuse_jade", "rempart_ivoire");
            default -> List.of("eclaireuse_ivoire", "archer_ivoire");
        }) {
            boolean cav = n.startsWith("cavalier");
            Case c = null;
            for (int d : new int[]{16, 10, 6}) {
                for (Case q : cav ? large : tout) {
                    if (c == null && loin(q.x, q.z, d) && libre(q.x, q.z, cav ? 1 : 0)) {
                        c = q;
                    }
                }
            }
            if (c != null) {
                hote(c.x, c.z, n, c.yaw + (g.entier(2) != 0 ? 180 : 0));
            }
        }
        for (String[] b : new String[][]{{"soigneur", "soigneuse_turquoise"}, {"magie", "prismiste_turquoise"}}) { // before their house
            for (Piece q : pieces) {
                if (!q.n.equals(b[0])) {
                    continue;
                }
                int[] f = DV[q.k], h = CCW[q.k];
                boolean mis = false;
                for (int i = 0; i < 3 && !mis; i++) {
                    for (int j : new int[]{1, -1, 2, -2}) {
                        int x = q.px + f[0] * i + h[0] * j, z = q.pz + f[1] * i + h[1] * j;
                        if (!mis && libre(x, z, 0)) {
                            hote(x, z, b[1], q.k * 90);
                            mis = true;
                        }
                    }
                }
            }
        }
        // ---- the beasts, outside, away from the streets
        List<double[]> pre = new ArrayList<>();
        for (int i = 0; i < 700; i++) {
            int x = g.entier(2 * rayon - 7) - rayon + 4, z = g.entier(2 * rayon - 7) - rayon + 4;
            if (libre(x, z, 1) && !route(x, z)) {
                double d = 999;
                for (int[] c : chemin) {
                    if (Math.floorMod(c[0] + c[1], 3) == 0) {
                        d = Math.min(d, hypot(x - c[0], z - c[1]));
                    }
                }
                pre.add(new double[]{x, z, ecart(x, z), d});
            }
        }
        double[] c = pre(pre, 5, 5, 7);
        if (c != null) {
            Object[][] h = {{"valcorne_male", 0, 0}, {"valcorne_femelle", 3, 1}, {"valcorne_petit", 2, 3}, {"valcorne_femelle", -2, 3}};
            for (Object[] e : h) {
                int x = (int) c[0] + (int) e[1], z = (int) c[1] + (int) e[2];
                if (dans(x, z) && libre(x, z, 0)) {
                    hote(x, z, (String) e[0], g.entier(360));
                }
            }
        }
        double[] lynx = null;
        for (double[] p : pre) {
            if (loin((int) p[0], (int) p[1], 14) && (lynx == null || Math.min(p[2], p[3]) > Math.min(lynx[2], lynx[3]))) {
                lynx = p;
            }
        }
        if (lynx != null && Math.min(lynx[2], lynx[3]) >= 9) {
            hote((int) lynx[0], (int) lynx[1], "lynx_du_val", g.entier(360)); // (as far from the houses as can be: it attacks who stays near)
        }
        for (int i = 0; i < 2; i++) {
            c = pre(pre, 3, 3, 12);
            if (c != null) {
                int x = (int) c[0], z = (int) c[1];
                rochers.add(new int[]{x, z});
                hotes.add(new Hote(x, sol[c(x, z)] + 2, z, "sonde_roche", g.entier(360)));
            }
        }
        for (int i = 0; i < 3; i++) {
            c = pre(pre, 2, 4, 5);
            if (c != null) {
                int x = (int) c[0], z = (int) c[1];
                hotes.add(new Hote(x, sol[c(x, z)] + new int[]{8, 10, 7}[i], z, "oriflamme_du_val", 40 * i));
            }
        }
        int k = 0;
        for (int[] t : arbres) {
            if (k < 2 && loin(t[0], t[1], 12)) {
                hotes.add(new Hote(t[0], sol[c(t[0], t[1])] + t[2] + 5, t[1], "plieur_de_cime", g.entier(360)));
                k++;
            }
        }
        return this;
    }

    private double[] pre(List<double[]> l, double e, double d, double entre) {
        for (double[] p : l) {
            if (p[2] >= e && p[3] >= d && loin((int) p[0], (int) p[1], entre)) {
                return p;
            }
        }
        return null;
    }

    /** What a street is paved with is settled by its kind and how far the column is from the middle of the way. */
    public double milieu(int x, int z) {
        double d = 99;
        for (Rue q : rues) {
            for (int i = 0; i < q.p.size(); i += 3) {
                double a = q.p.get(i)[0] - x, b = q.p.get(i)[1] - z;
                if (Math.abs(a) < 6 && Math.abs(b) < 6) {
                    d = Math.min(d, hypot(a, b) / q.l);
                }
            }
        }
        return d > 90 ? .3 : d;
    }

    public boolean net(int i) {
        return route[i] == NET;
    }

    public boolean parvis(int i) {
        return route[i] == PARVIS;
    }

    public boolean seuil(int i) {
        return route[i] == SEUIL;
    }
}
