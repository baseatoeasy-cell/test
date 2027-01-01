package dev.behemothmoon.lieux;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;

/**
 * v2.51.0 - a building of Béhémoon as it was drawn (tools/maquette/exporter.py writes it): columns of vertical runs. Where a column has a
 * hole, the land is left as it is; "air" digs. Knows nothing of the game, so that the village planner can be tried on its own.
 * Its own axes: x east, z south, y = 0 the ground's top block.
 */
public final class Plan {
    /** Something at a place of the building: the loot of a chest, the troop of a brazier. */
    public record Marque(int x, int y, int z, String quoi) {
    }

    public record Habitant(int x, int y, int z, String qui, String geste, int yaw) {
    }

    private static final Map<String, Plan> CONNUS = new ConcurrentHashMap<>();

    public final String nom;
    public final int x0, y0, z0, larg, haut, prof;
    /** The plot kept flat around it (x0, z0, x1, z1), where one stands before its door, its footprint, its body, its doorstep. */
    public final int[] parcelle = new int[4], depart = new int[3], boite = new int[4], corps = new int[4], porte = new int[2];
    public final String[] palette;
    /** For column i: runs from debut[i] to debut[i + 1], three numbers each (y from the bottom, length, state). */
    private final int[] debut;
    private final short[] tron;
    public final Marque[] butins, levees;
    public final Habitant[] habitants;
    private final int[] fx = new int[4];
    private final short[] fond;

    private Plan(String nom, DataInputStream d) throws IOException {
        this.nom = nom;
        if (d.readInt() != 1) {
            throw new IOException("format");
        }
        x0 = d.readShort();
        y0 = d.readShort();
        z0 = d.readShort();
        larg = d.readShort();
        haut = d.readShort();
        prof = d.readShort();
        for (int[] t : new int[][]{parcelle, depart, boite, corps, porte}) {
            for (int i = 0; i < t.length; i++) {
                t[i] = d.readShort();
            }
        }
        palette = new String[d.readUnsignedShort()];
        for (int i = 0; i < palette.length; i++) {
            palette[i] = d.readUTF();
        }
        debut = new int[larg * prof + 1];
        short[] t = new short[4096];
        int n = 0;
        for (int i = 0; i < larg * prof; i++) {
            debut[i] = n;
            int y = 0;
            for (int k = var(d); k > 0; k--) {
                if (n + 3 > t.length) {
                    t = java.util.Arrays.copyOf(t, t.length * 2);
                }
                y += var(d);
                int l = var(d);
                t[n++] = (short) y;
                t[n++] = (short) l;
                t[n++] = (short) var(d);
                y += l;
            }
        }
        debut[larg * prof] = n;
        tron = java.util.Arrays.copyOf(t, n);
        butins = marques(d);
        levees = marques(d);
        habitants = new Habitant[d.readUnsignedShort()];
        for (int i = 0; i < habitants.length; i++) {
            habitants[i] = new Habitant(d.readShort(), d.readShort(), d.readShort(), d.readUTF(), d.readUTF(), d.readShort());
        }
        for (int i = 0; i < 4; i++) {
            fx[i] = d.readShort();
        }
        fond = new short[fx[2] * fx[3]];
        for (int i = 0; i < fond.length; i++) {
            fond[i] = d.readShort();
        }
    }

    /** The first row (z) where its plan is over the water, in the middle of its plot. */
    public int bord() {
        int x = (parcelle[0] + parcelle[2]) / 2;
        for (int z = parcelle[1]; z <= parcelle[3]; z++) {
            if (fond(x, z) != Integer.MIN_VALUE) {
                return z;
            }
        }
        return parcelle[3];
    }

    /** The bed it asks for in this column (under a quay, a pontoon); MIN_VALUE: the land decides. */
    public int fond(int x, int z) {
        x -= fx[0];
        z -= fx[1];
        if (x < 0 || z < 0 || x >= fx[2] || z >= fx[3] || fond[z * fx[2] + x] == -999) {
            return Integer.MIN_VALUE;
        }
        return fond[z * fx[2] + x];
    }

    private static Marque[] marques(DataInputStream d) throws IOException {
        Marque[] m = new Marque[d.readUnsignedShort()];
        for (int i = 0; i < m.length; i++) {
            m[i] = new Marque(d.readShort(), d.readShort(), d.readShort(), d.readUTF());
        }
        return m;
    }

    private static int var(DataInputStream d) throws IOException {
        int v = 0;
        for (int s = 0; ; s += 7) {
            int b = d.readUnsignedByte();
            v |= (b & 127) << s;
            if (b < 128) {
                return v;
            }
        }
    }

    /** "val/auberge", "legion/port"... */
    public static Plan de(String nom) {
        return CONNUS.computeIfAbsent(nom, k -> {
            try (InputStream in = Plan.class.getResourceAsStream("/data/behemothmoon/lieux/" + k + ".plan")) {
                if (in == null) {
                    throw new IllegalStateException("no such building: " + k);
                }
                return new Plan(k, new DataInputStream(new BufferedInputStream(new GZIPInputStream(in), 1 << 16)));
            } catch (IOException e) {
                throw new IllegalStateException("unreadable building: " + k, e);
            }
        });
    }

    public interface Troncon {
        /** n blocks of this state, from y up. */
        void pose(int y, int n, int etat);
    }

    /** What stands in this column, from the bottom up (nothing outside of the building). */
    public void colonne(int x, int z, Troncon t) {
        x -= x0;
        z -= z0;
        if (x < 0 || z < 0 || x >= larg || z >= prof) {
            return;
        }
        int i = z * larg + x;
        for (int k = debut[i]; k < debut[i + 1]; k += 3) {
            t.pose(y0 + tron[k], tron[k + 1], tron[k + 2] & 0xFFFF);
        }
    }

    /** Where this block is in the building (its first one), or null. */
    public int[] chercher(String bloc) {
        for (int x = x0; x < x0 + larg; x++) {
            for (int z = z0; z < z0 + prof; z++) {
                int[][] r = new int[1][];
                int X = x, Z = z;
                colonne(x, z, (y, n, e) -> r[0] = r[0] == null && palette[e].split("\\[")[0].equals(bloc) ? new int[]{X, y, Z} : r[0]);
                if (r[0] != null) {
                    return r[0];
                }
            }
        }
        return null;
    }

    /** Is there a block of the building (not a hollow) in this column, at this height or above? */
    public boolean plein(int x, int z, int depuis) {
        boolean[] r = new boolean[1];
        colonne(x, z, (y, n, e) -> r[0] |= y + n > depuis && !palette[e].equals("minecraft:air"));
        return r[0];
    }

    /** Does its plan say anything of this very spot? */
    public boolean dit(int x, int y, int z) {
        boolean[] r = new boolean[1];
        colonne(x, z, (b, n, e) -> r[0] |= y >= b && y < b + n);
        return r[0];
    }

    /** Does the building hollow this very spot out? */
    public boolean creux(int x, int y, int z) {
        boolean[] r = new boolean[1];
        colonne(x, z, (b, n, e) -> r[0] |= y >= b && y < b + n && palette[e].equals("minecraft:air"));
        return r[0];
    }

    /** k quarter turns, as the game turns a structure (south goes west). */
    public static int tx(int x, int z, int k) {
        return switch (k & 3) {
            case 0 -> x;
            case 1 -> -z;
            case 2 -> -x;
            default -> z;
        };
    }

    public static int tz(int x, int z, int k) {
        return switch (k & 3) {
            case 0 -> z;
            case 1 -> x;
            case 2 -> -z;
            default -> -x;
        };
    }

    private static final String[] VERS = {"south", "west", "north", "east"};

    /** A state of the palette, turned. */
    public static String tourner(String e, int k) {
        k &= 3;
        int c = e.indexOf('[');
        if (k == 0 || c < 0) {
            return e;
        }
        Map<String, String> p = new java.util.TreeMap<>();
        for (String s : e.substring(c + 1, e.length() - 1).split(",")) {
            int q = s.indexOf('=');
            p.put(s.substring(0, q), s.substring(q + 1));
        }
        int f = java.util.Arrays.asList(VERS).indexOf(p.getOrDefault("facing", ""));
        if (f >= 0) {
            p.put("facing", VERS[(f + k) & 3]);
        }
        if (k % 2 == 1 && p.containsKey("axis") && !p.get("axis").equals("y")) {
            p.put("axis", p.get("axis").equals("x") ? "z" : "x");
        }
        if (k % 2 == 1 && p.containsKey("forme")) { // (the threads of Ysmera: along x, along z, or from corner to corner)
            p.put("forme", switch (p.get("forme")) {
                case "x" -> "z";
                case "z" -> "x";
                case "xz" -> "zx";
                case "zx" -> "xz";
                default -> p.get("forme");
            });
        }
        if (p.getOrDefault("forme", "").startsWith("monte_")) {
            int d = java.util.Arrays.asList(VERS).indexOf(switch (p.get("forme").substring(6)) {
                case "nord" -> "north";
                case "est" -> "east";
                case "sud" -> "south";
                default -> "west";
            });
            p.put("forme", "monte_" + new String[]{"sud", "ouest", "nord", "est"}[(d + k) & 3]);
        }
        if (p.containsKey("north") && p.containsKey("east")) {
            String[] v = {p.get("south"), p.get("west"), p.get("north"), p.get("east")};
            for (int i = 0; i < 4; i++) {
                p.put(VERS[(i + k) & 3], v[i]);
            }
        }
        if (p.containsKey("shape") && (p.get("shape").contains("_") || p.get("shape").contains("north")) && e.contains("rail")) {
            p.put("shape", rail(p.get("shape"), k));
        }
        boolean couche = p.getOrDefault("pose", "").equals("couchee"), rond = e.contains("croissant_cercle");
        if (couche || rond) { // (flat on the ground: its cells change places)
            int i = Integer.parseInt(p.get("part"));
            for (int j = 0; j < k; j++) {
                i = couche ? i / 2 + 2 * (1 - i % 2) : 2 - i / 3 + 3 * (i % 3);
            }
            p.put("part", Integer.toString(i));
        }
        StringBuilder o = new StringBuilder(e.substring(0, c + 1));
        p.forEach((a, b) -> o.append(o.charAt(o.length() - 1) == '[' ? "" : ",").append(a).append('=').append(b));
        return o.append(']').toString();
    }

    private static String rail(String s, int k) {
        for (int i = 0; i < k; i++) {
            s = switch (s) {
                case "north_south" -> "east_west";
                case "east_west" -> "north_south";
                case "ascending_south" -> "ascending_west";
                case "ascending_west" -> "ascending_north";
                case "ascending_north" -> "ascending_east";
                case "ascending_east" -> "ascending_south";
                case "south_east" -> "south_west";
                case "south_west" -> "north_west";
                case "north_west" -> "north_east";
                default -> "south_east";
            };
        }
        return s;
    }
}
