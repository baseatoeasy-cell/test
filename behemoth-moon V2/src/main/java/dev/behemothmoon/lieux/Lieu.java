package dev.behemothmoon.lieux;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** v2.51.0 - one place, where it stands: its building's own (0, 0, 0) is at (x, y, z), turned k quarter turns; or a whole village. */
public final class Lieu {
    public final Genre genre;
    public final int x, y, z, k;
    @Nullable
    public final Plan plan;
    @Nullable
    public final Village village;
    /** What it touches, land around included: x0, z0, x1, z1. */
    public final int[] zone = new int[4];

    Lieu(Genre genre, Plan plan, int x, int y, int z, int k) {
        this.genre = genre;
        this.plan = plan;
        this.village = null;
        this.x = x;
        this.y = y;
        this.z = z;
        this.k = k;
        int[] p = plan.parcelle;
        int a = Math.min(plan.x0, p[0]), b = Math.min(plan.z0, p[1]), c = Math.max(plan.x0 + plan.larg - 1, p[2]), d = Math.max(plan.z0 + plan.prof - 1, p[3]), m = genre.marge + 1;
        int ax = Plan.tx(a, b, k), az = Plan.tz(a, b, k), bx = Plan.tx(c, d, k), bz = Plan.tz(c, d, k);
        zone[0] = x + Math.min(ax, bx) - m;
        zone[1] = z + Math.min(az, bz) - m;
        zone[2] = x + Math.max(ax, bx) + m;
        zone[3] = z + Math.max(az, bz) + m;
    }

    Lieu(Genre genre, Village v, int x, int y, int z) {
        this.genre = genre;
        this.plan = null;
        this.village = v;
        this.x = x;
        this.y = y;
        this.z = z;
        this.k = 0;
        zone[0] = x - v.rayon;
        zone[1] = z - v.rayon;
        zone[2] = x + v.rayon;
        zone[3] = z + v.rayon;
    }

    public boolean touche(int x0, int z0, int x1, int z1) {
        return zone[0] <= x1 && zone[2] >= x0 && zone[1] <= z1 && zone[3] >= z0;
    }

    public String nom() {
        return plan != null ? plan.nom : village.genre;
    }

    /** Where one is set down to see it: before its door, or on the village's square. */
    public BlockPos devant() {
        if (village != null) {
            return new BlockPos(x, y + village.pieces.get(0).y + 2, z + 6);
        }
        int[] d = plan.depart;
        return new BlockPos(x + Plan.tx(d[0], d[2], k), y + d[1], z + Plan.tz(d[0], d[2], k));
    }

    /** One building of this place: where its own (0, 0, 0) is, and how it is turned. */
    public record Corps(Plan plan, int x, int y, int z, int k) {
        public int wx(int a, int c) {
            return x + Plan.tx(a, c, k);
        }

        public int wz(int a, int c) {
            return z + Plan.tz(a, c, k);
        }

        /** Touches this square of columns? */
        boolean touche(int x0, int z0, int x1, int z1) {
            int ax = wx(plan.x0, plan.z0), az = wz(plan.x0, plan.z0), bx = wx(plan.x0 + plan.larg - 1, plan.z0 + plan.prof - 1), bz = wz(plan.x0 + plan.larg - 1, plan.z0 + plan.prof - 1);
            return Math.min(ax, bx) <= x1 && Math.max(ax, bx) >= x0 && Math.min(az, bz) <= z1 && Math.max(az, bz) >= z0;
        }
    }

    public List<Corps> corps() {
        if (plan != null) {
            return List.of(new Corps(plan, x, y, z, k));
        }
        List<Corps> l = new ArrayList<>();
        for (Village.Piece p : village.pieces) {
            l.add(new Corps(p.plan, x + p.ox, y + p.y, z + p.oz, p.k));
            if (p.n.equals("intendant") && village.genre.equals("arrivee")) {
                l.add(new Corps(Plan.de("val/intendant_memoires"), x + p.ox, y + p.y, z + p.oz, p.k));
            }
        }
        return l;
    }
}
