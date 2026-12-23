package dev.behemothmoon.kharzuul;

import dev.behemothmoon.block.StatueBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The memory of the stone (Alexandre, 23/12): a small room, a long corridor, a closed arena; round it, what is left of the world he
 * broke. Everything is told by a function of the place: the same pass builds it the first time and puts it back afterwards.
 * Coordinates from the middle of the arena's floor; the corridor comes from the north (z below zero).
 */
final class Lieu {

    /** The floor one fights on; the outside of the wall; how high nothing goes out. */
    static final int RAYON = 46, MUR = 51, HAUT = 64;
    /** The gate, the end of the corridor, the middle of the room. */
    static final int PORTE = -48, SEUIL = -50, FOND = -112, SALLE = -121;
    /** Where the statue of the room has its lowest corner. */
    private static final BlockPos STATUE = new BlockPos(-2, 1, SALLE - 9);

    private static Map<BlockPos, BlockState> statue;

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

    /** Dressed stone, worn. */
    private static BlockState mur(int x, int y, int z) {
        double k = u(x, y, z);
        return b(k < 0.17 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : k < 0.27 ? Blocks.BLACKSTONE : k < 0.285 ? Blocks.GILDED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS);
    }

    /** A brazier: a stone that glows, and the fire on it. */
    private static BlockState braise() {
        return b(Blocks.MAGMA_BLOCK);
    }

    private static BlockState lanterne() {
        return b(Blocks.LANTERN).setValue(LanternBlock.HANGING, true);
    }

    // ------------------------------------------------------------------ what stands where

    static boolean dedans(int x, int z) {
        return x * x + z * z <= (MUR + 2) * (MUR + 2) || Math.abs(x) <= 7 && z <= SEUIL && z >= FOND || Math.abs(x) <= 12 && z <= FOND && z >= SALLE - 12;
    }

    /** How high the column has something, or could have been given something by a player. */
    static int haut(int x, int z) {
        return x * x + z * z <= (MUR + 2) * (MUR + 2) && z > SEUIL ? HAUT : 16;
    }

    /** null: nothing. */
    static BlockState bloc(int x, int y, int z) {
        return z <= FOND ? salle(x, y, z) : z <= SEUIL && Math.abs(x) <= 7 ? couloir(x, y, z) : arene(x, y, z);
    }

    private static BlockState arene(int x, int y, int z) {
        double r = Math.sqrt(x * x + z * z);
        if (r > MUR + 1.5) {
            return null;
        }
        double an = Math.toDegrees(Math.atan2(x, z));            // 0: south, 180: the corridor
        double rayon = an - 30 * Math.round(an / 30);            // from the nearest ray (and window)
        double pilier = an - 15 - 30 * Math.round((an - 15) / 30); // from the nearest pillar
        double ecart = Math.abs(rayon) * Math.PI / 180 * r, ecartP = Math.abs(pilier) * Math.PI / 180 * r;
        boolean entree = z < 0 && Math.abs(x) <= 4;
        if (y < 0) {
            return y >= -2 && r <= MUR ? b(y == -2 ? Blocks.BASALT : Blocks.BLACKSTONE) : null;
        }
        if (y == 0) {
            if (r > MUR) {
                return null;
            }
            // the hole in the middle, its rings, twelve rays of embers
            if (r < 3.6) {
                return b(Blocks.BLACK_CONCRETE);
            }
            if (r < 4.7) {
                return b(Blocks.GILDED_BLACKSTONE);
            }
            if (r < 5.7) {
                return b(Blocks.CRYING_OBSIDIAN);
            }
            if (r > 8 && r < 44 && ecart < 0.62) {
                return b(((int) r) % 8 == 4 ? Blocks.SHROOMLIGHT : Blocks.RED_NETHER_BRICKS);
            }
            if (Math.abs(r - 15) < 0.6 || Math.abs(r - 30) < 0.6) {
                return b(Blocks.POLISHED_BASALT);
            }
            if (Math.abs(r - 16.2) < 0.55 || Math.abs(r - 28.8) < 0.55 || Math.abs(r - 43.4) < 0.6) {
                return b(Blocks.CHISELED_POLISHED_BLACKSTONE);
            }
            double k = u(x, 0, z);
            return b(k < 0.16 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : k < 0.20 ? Blocks.BLACKSTONE : (Math.floorDiv(x, 3) + Math.floorDiv(z, 3) & 1) == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE);
        }
        if (r <= 43.9) {
            return null;
        }
        // the gate and its frame
        if (z < 0 && Math.abs(x) <= (r > 45.3 ? 7 : 4)) {
            int c = Math.abs(x) == 4 ? 7 : Math.abs(x) == 3 ? 8 : 9;
            if (entree && y <= c) {
                return null;
            }
            if (y <= 14 && r <= MUR) {
                return Math.abs(x) == 5 && y < 11 ? b(y % 4 == 1 ? Blocks.GILDED_BLACKSTONE : Blocks.CHISELED_POLISHED_BLACKSTONE)
                        : y >= 11 && y <= 12 && Math.abs(x) <= 1 ? b(Blocks.CRYING_OBSIDIAN) : y == 10 && Math.abs(x) <= 5 ? b(Blocks.CHISELED_POLISHED_BLACKSTONE) : mur(x, y, z);
            }
            return y > 14 && r > 48 && r < 49.4 ? b(Blocks.BARRIER) : null;
        }
        // braziers at the foot of the pillars
        if (r <= 45.4 && ecartP < 1.3) {
            return y <= 2 ? b(Blocks.POLISHED_BLACKSTONE_BRICKS) : y == 3 ? b(Blocks.CHISELED_POLISHED_BLACKSTONE) : y == 4 && r > 44 && ecartP < 0.8 ? braise() : y == 5 && r > 44 && ecartP < 0.8 ? b(Blocks.FIRE) : null;
        }
        if (r <= RAYON) {
            return y == 1 && r > 44.7 ? b(Blocks.POLISHED_BLACKSTONE) : null;
        }
        // twelve pillars, broken at different heights
        if (ecartP < 3.0) {
            double haut = 20 + 13 * u((int) Math.round((an - 15) / 30), 7, 3) - 5 * u(x, 5, z);
            if (r <= MUR + 0.9 && y < haut) {
                boolean bord = ecartP > 2.2;
                return y % 7 == 0 ? b(bord ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.GILDED_BLACKSTONE) : bord ? b(Blocks.POLISHED_BASALT) : mur(x, y, z);
            }
            return r > 48 && r < 49.4 ? b(Blocks.BARRIER) : null;
        }
        if (r > MUR) {
            return null;
        }
        // the wall, open on the void between the pillars
        double ogive = 3 + 9.5 * Math.sqrt(Math.max(0, 1 - ecart * ecart / 36.0));
        if (y >= 4 && y < ogive && ecart < 6.0) {
            return r > 48 && r < 49.4 ? b(Blocks.BARRIER) : y == 4 && r > 47 && r < 48 ? b(Blocks.CHAIN).setValue(net.minecraft.world.level.block.ChainBlock.AXIS, Math.abs(Math.sin(Math.toRadians(an))) > 0.7 ? Direction.Axis.Z : Direction.Axis.X) : null;
        }
        double haut = 15 - 2.4 * u(x / 2, 11, z / 2);
        if (y < haut) {
            return y == 1 || y == 13 ? b(Blocks.CHISELED_POLISHED_BLACKSTONE) : Math.abs(y - ogive) < 1.0 && ecart < 7 && y > 4 ? b(Blocks.RED_NETHER_BRICKS) : mur(x, y, z);
        }
        return r > 48 && r < 49.4 ? b(Blocks.BARRIER) : null;
    }

    private static BlockState couloir(int x, int y, int z) {
        int a = Math.abs(x), k = Math.floorMod(z, 8), plafond = a >= 4 ? 8 : a == 3 ? 9 : a == 2 ? 10 : 11;
        boolean pilier = k == 0 || k == 1, fenetre = k == 4 || k == 5;
        if (y < 0) {
            return y >= -2 && a <= 6 ? b(Blocks.BLACKSTONE) : null;
        }
        if (y == 0) {
            return a > 6 ? null : a <= 1 ? b(Blocks.RED_NETHER_BRICKS) : a == 2 ? b(k == 4 ? Blocks.GILDED_BLACKSTONE : Blocks.POLISHED_BASALT) : u(x, 0, z) < 0.2 ? b(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS) : b(Blocks.POLISHED_BLACKSTONE_BRICKS);
        }
        if (a <= 4 && y < plafond) {
            if (a == 4 && pilier) {
                return b(y == 1 || y == 7 ? Blocks.CHISELED_POLISHED_BLACKSTONE : Blocks.POLISHED_BASALT);
            }
            if (pilier && y == plafond - 1) {
                return b(Blocks.POLISHED_BLACKSTONE_BRICKS); // (the ribs)
            }
            if (a == 3 && k == 0) {
                return y == 1 ? b(Blocks.CHISELED_POLISHED_BLACKSTONE) : y == 2 ? braise() : null;
            }
            return x == 0 && k == 4 && Math.floorMod(z, 16) == 4 && y >= 8 ? y == 8 ? lanterne() : b(Blocks.CHAIN) : null;
        }
        if (a <= 6 && y <= 13 - Math.max(0, a - 3) && y >= (a <= 4 ? plafond : 1)) {
            if (fenetre && a >= 5 && y >= 3 && y <= 6) {
                return a == 5 ? b(Blocks.RED_STAINED_GLASS) : null; // (the void, and the red sky)
            }
            return a == 5 && (y == 2 || y == 7) ? b(Blocks.CHISELED_POLISHED_BLACKSTONE) : mur(x, y, z);
        }
        return null;
    }

    private static BlockState salle(int x, int y, int z) {
        int a = Math.abs(x), c = Math.abs(z - SALLE), s = a + c;
        double r = Math.sqrt(a * a + c * c);
        boolean dans = a <= 9 && c <= 9 && s <= 13, coque = a <= 11 && c <= 11 && s <= 16;
        if (!dans && z >= SALLE + 8 && a <= 6 && z <= FOND) {
            // the passage to the corridor
            int p = a == 2 ? 4 : a <= 1 ? 5 : 0;
            if (y == 0) {
                return a <= 1 ? b(Blocks.RED_NETHER_BRICKS) : b(Blocks.POLISHED_BLACKSTONE_BRICKS);
            }
            if (y > 0 && y <= p) {
                return null;
            }
            return y < 0 ? y >= -2 ? b(Blocks.BLACKSTONE) : null : y > 13 ? null : a == 3 && y <= 5 || y == p + 1 && a <= 2 ? b(Blocks.CHISELED_POLISHED_BLACKSTONE) : mur(x, y, z);
        }
        if (!coque) {
            return null;
        }
        if (y < 0) {
            return y >= -2 ? b(Blocks.BLACKSTONE) : null;
        }
        if (y == 0) {
            return b(r < 1.5 ? Blocks.BLACK_CONCRETE : r < 2.6 ? Blocks.GILDED_BLACKSTONE : r < 3.5 ? Blocks.CRYING_OBSIDIAN : Math.abs(r - 6.5) < 0.5 ? Blocks.RED_NETHER_BRICKS : a <= 1 && z > SALLE ? Blocks.RED_NETHER_BRICKS
                    : u(x, 0, z) < 0.2 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS);
        }
        int plafond = 13 - Math.max(0, (s - 6) / 3);
        if (dans && y < plafond) {
            if (statue == null) {
                statue = StatueBlock.entiere(dev.behemothmoon.registry.ModBlocks.STATUE_KHAR_ZUUL.get(), Direction.SOUTH);
            }
            BlockState t = statue.get(new BlockPos(x - STATUE.getX(), y - STATUE.getY(), z - STATUE.getZ()));
            if (t != null) {
                return t;
            }
            if (a == 6 && c == 6) {
                return y <= 1 ? b(Blocks.CHISELED_POLISHED_BLACKSTONE) : y == 2 ? braise() : y == 3 ? b(Blocks.FIRE) : null;
            }
            return a == 5 && c == 0 && y >= plafond - 4 ? y == plafond - 4 ? lanterne() : b(Blocks.CHAIN) : null;
        }
        return y <= plafond + 1 ? y == 1 || y == 8 ? b(Blocks.CHISELED_POLISHED_BLACKSTONE) : mur(x, y, z) : null;
    }

    /** What closes the way behind those who have come in, row by row. */
    static List<BlockPos> rangee(int y) {
        List<BlockPos> l = new ArrayList<>();
        for (int x = -4; x <= 4; x++) {
            if (y <= (Math.abs(x) == 4 ? 7 : Math.abs(x) == 3 ? 8 : 9)) {
                l.add(new BlockPos(x, y, PORTE));
            }
        }
        return l;
    }

    static BlockState porte(BlockPos p) {
        // his black heart, in its ring of gold, sealed in the stone
        int a = Math.abs(p.getX()), y = p.getY(), d = a + Math.abs(y - 5);
        boolean bord = y == (a == 4 ? 7 : a == 3 ? 8 : 9) || a == 4 || y == 1;
        return b(d <= 1 ? Blocks.CRYING_OBSIDIAN : d == 2 ? Blocks.OBSIDIAN : d == 3 ? Blocks.GILDED_BLACKSTONE : bord ? Blocks.CHISELED_POLISHED_BLACKSTONE : (a & 1) == 0 ? Blocks.POLISHED_BASALT : Blocks.POLISHED_BLACKSTONE_BRICKS);
    }

    /** The braziers of the corridor, from the room to the arena, two by two. */
    static List<BlockPos> braseros() {
        List<BlockPos> l = new ArrayList<>();
        for (int z = FOND + 1; z <= SEUIL; z++) {
            if (Math.floorMod(z, 8) == 0) {
                l.add(new BlockPos(-3, 3, z));
                l.add(new BlockPos(3, 3, z));
            }
        }
        return l;
    }

    static BlockState brasero() {
        return b(Blocks.FIRE);
    }

    // ------------------------------------------------------------------ the work

    /** What is left of his world, drifting round the arena. */
    private static List<Object[]> iles() {
        List<Object[]> l = new ArrayList<>();
        for (int i = 0; i < 18; i++) {
            double an = 2 * Math.PI * (i + 0.7 * u(i, 1, 0)) / 18, d = 78 + 52 * u(i, 2, 0);
            int cx = (int) Math.round(Math.sin(an) * d), cz = (int) Math.round(Math.cos(an) * d), cy = (int) (-22 + 50 * u(i, 3, 0));
            double r = 5 + 8 * u(i, 4, 0);
            if (cz < 0 && Math.abs(cx) < 30) {
                continue; // (where the corridor comes)
            }
            int k = (int) Math.ceil(r);
            for (int x = -k; x <= k; x++) {
                for (int z = -k; z <= k; z++) {
                    double q = Math.sqrt(x * x + z * z) / r + 0.22 * (u(x / 2 + cx, 0, z / 2 + cz) - 0.5);
                    if (q >= 1) {
                        continue;
                    }
                    int haut = (int) Math.round(1.6 * u((x + 40) / 3, i, (z + 40) / 3)), bas = (int) Math.round((1 - q * q) * r * 1.5 + 2.5 * u(x, i, z));
                    for (int y = -bas; y <= haut; y++) {
                        double m = u(x + cx, y, z + cz);
                        l.add(new Object[]{new BlockPos(cx + x, cy + y, cz + z), b(m < 0.012 ? Blocks.SHROOMLIGHT : m < 0.05 ? Blocks.MAGMA_BLOCK : m < 0.30 ? Blocks.BASALT : m < 0.36 ? Blocks.CRYING_OBSIDIAN : Blocks.BLACKSTONE)});
                    }
                    if (q < 0.7 && h(x + cx, 77, z + cz) % 41 == 0) {
                        for (int y = 1; y < 3 + h(x, 78, z) % 7; y++) {
                            l.add(new Object[]{new BlockPos(cx + x, cy + haut + y, cz + z), b(Blocks.POLISHED_BASALT)});
                        }
                    }
                }
            }
        }
        l.sort(java.util.Comparator.comparingLong(o -> net.minecraft.world.level.ChunkPos.asLong((BlockPos) o[0])));
        return l;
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
