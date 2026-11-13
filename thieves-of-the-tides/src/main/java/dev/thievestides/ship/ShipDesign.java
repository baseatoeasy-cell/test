package dev.thievestides.ship;

import dev.thievestides.ThievesTides;
import dev.thievestides.block.PirateCannonBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A ship built out of ordinary blocks, generated from its class. Local frame: +z is the bow (forward), +x is
 * the port side, y=0 is the keel. The renderer draws these blocks and the entity uses the cannon mounts and seats.
 */
public final class ShipDesign {
    private static final Map<ShipClass, ShipDesign> CACHE = new EnumMap<>(ShipClass.class);

    public record Cannon(Vec3 local, int side) {}

    public final ShipClass cls;
    public final Map<BlockPos, BlockState> blocks = new HashMap<>();
    public final List<Cannon> cannons = new ArrayList<>();
    public final List<Vec3> seats = new ArrayList<>();
    /** Y (local, blocks) of the main deck surface. */
    public final int deckTop;
    /** How deep the hull sits in the water. */
    public final double draft;
    public final int minZ, maxZ;

    public static ShipDesign get(ShipClass cls) {
        synchronized (CACHE) {
            return CACHE.computeIfAbsent(cls, ShipDesign::new);
        }
    }

    /** Converts a block coordinate of the design into a local position relative to the entity origin (waterline, centre). */
    public Vec3 toLocal(double bx, double by, double bz) {
        return new Vec3(bx, by - draft, bz);
    }

    private ShipDesign(ShipClass cls) {
        this.cls = cls;
        int len = cls.length;
        int depth = cls.depth;
        this.minZ = -len / 2;
        this.maxZ = minZ + len - 1;
        this.deckTop = depth + 1;
        this.draft = depth * 0.55;

        BlockState hull = cls.hull().defaultBlockState();
        BlockState trim = cls.trim().defaultBlockState();
        BlockState keel = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState deck = (cls.faction == Faction.PIRATE ? Blocks.SPRUCE_PLANKS : Blocks.BIRCH_PLANKS).defaultBlockState();
        Block fence = cls.faction == Faction.PIRATE ? Blocks.DARK_OAK_FENCE : Blocks.SPRUCE_FENCE;
        BlockState glass = Blocks.GLASS.defaultBlockState();

        Map<Integer, Integer> halfWidth = new HashMap<>();
        for (int z = minZ; z <= maxZ; z++) {
            double t = (double) (z - minZ) / (len - 1);           // 0 stern -> 1 bow
            double f;
            if (t < 0.12) f = 0.78 + 0.22 * (t / 0.12);
            else if (t <= 0.58) f = 1.0;
            else f = 1.0 - Math.pow((t - 0.58) / 0.42, 1.7) * 0.92;
            double hw = (cls.beam / 2.0) * f;
            halfWidth.put(z, (int) Math.max(1, Math.round(hw)));
            int sheer = t > 0.88 ? 1 : 0; // the bow rises a little
            for (int y = 0; y <= depth + sheer; y++) {
                double shape = 0.45 + 0.55 * Math.sqrt(Math.min(1.0, (double) y / depth));
                int xr = (int) Math.max(0, Math.round(hw * shape));
                for (int x = -xr; x <= xr; x++) {
                    boolean shell = Math.abs(x) == xr || y == 0 || z == minZ || z == maxZ;
                    BlockState state;
                    if (y == depth && !shell) state = deck;
                    else if (!shell) continue;
                    else if (y <= 1) state = keel;
                    else if (y == depth - 1) state = trim;
                    else state = hull;
                    blocks.put(new BlockPos(x, y, z), state);
                }
            }
        }

        // Quarterdeck (raised stern with the captain's cabin) and forecastle.
        int quarterLen = Math.max(0, (int) Math.round(len * 0.22));
        for (int z = minZ; z < minZ + quarterLen && cls.quarterDeck > 0; z++) {
            int xr = halfWidth.get(z);
            for (int h = 1; h <= cls.quarterDeck; h++) {
                int y = depth + h;
                for (int x = -xr; x <= xr; x++) {
                    boolean edge = Math.abs(x) == xr || z == minZ || z == minZ + quarterLen - 1;
                    if (h == cls.quarterDeck) {
                        blocks.put(new BlockPos(x, y, z), edge ? trim : deck);
                    } else if (edge) {
                        boolean window = h == 1 && (z == minZ ? Math.abs(x) % 2 == 1 : (Math.abs(x) == xr && (z - minZ) % 2 == 1));
                        boolean door = z == minZ + quarterLen - 1 && x == 0 && h <= 2;
                        if (door) continue;
                        blocks.put(new BlockPos(x, y, z), window ? glass : hull);
                    }
                }
            }
        }
        int topQuarter = depth + Math.max(cls.quarterDeck, 0);

        // Railings around the decks.
        for (int z = minZ; z <= maxZ; z++) {
            int xr = halfWidth.get(z);
            boolean onQuarter = z < minZ + quarterLen && cls.quarterDeck > 0;
            int y = (onQuarter ? topQuarter : depth) + 1;
            int sheer = (double) (z - minZ) / (len - 1) > 0.88 ? 1 : 0;
            y += onQuarter ? 0 : sheer;
            blocks.put(new BlockPos(xr, y, z), fence.defaultBlockState());
            blocks.put(new BlockPos(-xr, y, z), fence.defaultBlockState());
            if (z == minZ || z == maxZ) {
                for (int x = -xr; x <= xr; x++) blocks.put(new BlockPos(x, y, z), fence.defaultBlockState());
            }
        }
        // Lanterns on the stern.
        int lanternY = (cls.quarterDeck > 0 ? topQuarter : depth) + 2;
        int sternXr = halfWidth.get(minZ);
        blocks.put(new BlockPos(sternXr, lanternY, minZ), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        blocks.put(new BlockPos(-sternXr, lanternY, minZ), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));

        // Bowsprit.
        BlockState spritLog = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        int spritLen = Math.max(2, len / 6);
        for (int k = 1; k <= spritLen; k++) blocks.put(new BlockPos(0, depth + 1 + (k > spritLen / 2 ? 1 : 0), maxZ + k), spritLog);

        // Masts, yards and sails.
        double[] mastT = switch (cls.masts) {
            case 1 -> new double[]{0.55};
            case 2 -> new double[]{0.38, 0.68};
            default -> new double[]{0.30, 0.52, 0.74};
        };
        BlockState mastLog = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        BlockState yardLog = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState sail = cls.sail().defaultBlockState();
        int mainMastZ = 0;
        int mainTop = 0;
        int foreMastZ = 0;
        int foreTop = 0;
        for (int i = 0; i < mastT.length; i++) {
            int mz = minZ + (int) Math.round(mastT[i] * (len - 1));
            boolean main = mastT.length == 1 || i == mastT.length / 2;
            int height = main ? cls.mastHeight : (int) Math.round(cls.mastHeight * 0.85);
            int top = depth + height;
            for (int y = 1; y <= top; y++) blocks.put(new BlockPos(0, y, mz), mastLog);
            if (main) {
                mainMastZ = mz;
                mainTop = top;
            }
            if (i == mastT.length - 1) {
                foreMastZ = mz;
                foreTop = top;
            }
            int sailBottom = depth + 3;
            int span = (top - 1) - sailBottom;
            if (cls.masts == 1) {
                // Sloop: fore-and-aft (gaff) mainsail with a boom, along the centre line.
                int boom = Math.max(3, (int) Math.round(len * 0.42));
                BlockState boomLog = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
                for (int k = 1; k <= boom; k++) blocks.put(new BlockPos(0, sailBottom, mz - k), boomLog);
                for (int y = sailBottom + 1; y <= top - 2; y++) {
                    double f = (double) (y - sailBottom) / Math.max(1, top - 2 - sailBottom);
                    int reach = (int) Math.round(boom * (1.0 - 0.45 * f));
                    for (int k = 1; k <= reach; k++) blocks.put(new BlockPos(0, y, mz - k), sail);
                }
                continue;
            }
            int rows = cls.sailRows;
            int rowHeight = Math.max(2, span / rows);
            int halfSpan = Math.max(2, cls.beam / 2 + 1);
            for (int r = 0; r < rows; r++) {
                int y0 = sailBottom + r * rowHeight;
                int y1 = y0 + rowHeight - 1;
                int sw = Math.max(1, (int) Math.round(halfSpan * (1.0 - 0.18 * r)));
                for (int x = -sw - 1; x <= sw + 1; x++) blocks.put(new BlockPos(x, y1 + 1, mz), yardLog);
                for (int y = y0; y <= y1; y++) {
                    for (int x = -sw; x <= sw; x++) {
                        boolean belly = Math.abs(x) <= sw / 2 && y > y0 && y < y1;
                        blocks.put(new BlockPos(x, y, mz + (belly ? 2 : 1)), sail);
                        if (belly) blocks.remove(new BlockPos(x, y, mz + 1));
                    }
                }
            }
            // Crow's nest on big masts.
            if (main && cls.mastHeight >= 14) {
                int ny = top - 3;
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    blocks.put(new BlockPos(dx, ny, mz + dz), Blocks.SPRUCE_SLAB.defaultBlockState());
                    blocks.put(new BlockPos(dx, ny + 1, mz + dz), fence.defaultBlockState());
                }
            }
        }
        // Jib: triangular sail from the foremast down to the tip of the bowsprit.
        int tipZ = maxZ + spritLen;
        int tipY = depth + 2;
        int jibTop = foreTop - 2;
        for (int z = foreMastZ + 3; z < tipZ; z++) {
            double f = (double) (z - foreMastZ) / (tipZ - foreMastZ);
            int yTop = (int) Math.round(jibTop + (tipY - jibTop) * f);
            int sheer = z >= maxZ - 1 ? 1 : 0;
            for (int y = depth + 3 + sheer; y <= yTop; y++) blocks.putIfAbsent(new BlockPos(0, y, z), sail);
        }

        // Flag streaming aft from the main mast.
        for (int k = 1; k <= 3; k++) {
            for (int h = 1; h <= 2; h++) {
                boolean mark = k == 2 && h == 2;
                blocks.put(new BlockPos(0, mainTop + h, mainMastZ - k), (mark ? cls.flagMark() : cls.flag()).defaultBlockState());
            }
        }

        // Cannons: on the main deck behind the rail, and gun ports on the lower deck for two-deck ships.
        for (int side = -1; side <= 1; side += 2) {
            for (int c = 0; c < cls.cannonsPerSide; c++) {
                double t = cls.cannonsPerSide == 1 ? 0.5 : 0.28 + 0.48 * c / (cls.cannonsPerSide - 1);
                int z = minZ + (int) Math.round(t * (len - 1));
                int xr = halfWidth.get(z);
                Direction facing = side > 0 ? Direction.EAST : Direction.WEST;
                BlockState cannon = ThievesTides.CANNON.get().defaultBlockState().setValue(PirateCannonBlock.FACING, facing);
                blocks.put(new BlockPos(side * (xr - 1), depth + 1, z), cannon);
                blocks.remove(new BlockPos(side * xr, depth + 1, z)); // gap in the railing
                cannons.add(new Cannon(new Vec3(side * (xr + 0.6), depth + 1.6, z), side));
                if (cls.gunDecks >= 2) {
                    int lowY = depth - 2;
                    blocks.put(new BlockPos(side * xr, lowY, z), cannon);
                    cannons.add(new Cannon(new Vec3(side * (xr + 1.1), lowY + 0.6, z), side));
                }
            }
        }

        // Fences connect to their neighbours.
        for (Map.Entry<BlockPos, BlockState> e : new ArrayList<>(blocks.entrySet())) {
            if (e.getValue().getBlock() instanceof FenceBlock) {
                BlockPos p = e.getKey();
                BlockState s = e.getValue()
                        .setValue(CrossCollisionBlock.NORTH, connects(p.north()))
                        .setValue(CrossCollisionBlock.SOUTH, connects(p.south()))
                        .setValue(CrossCollisionBlock.EAST, connects(p.east()))
                        .setValue(CrossCollisionBlock.WEST, connects(p.west()));
                blocks.put(p, s);
            }
        }

        // Crew seats: captain on the quarterdeck, the others spread over the main deck.
        int sternZ = minZ + Math.max(1, quarterLen / 2);
        seats.add(new Vec3(0.5, (cls.quarterDeck > 0 ? topQuarter : depth) + 1, sternZ + 0.5));
        for (int i = 0; i < 12; i++) {
            double t = 0.3 + 0.55 * ((i / 2) / 5.0);
            int z = minZ + (int) Math.round(t * (len - 1));
            int xr = halfWidth.get(z);
            int x = (i % 2 == 0 ? 1 : -1) * Math.max(1, xr - 2);
            seats.add(new Vec3(x + 0.5, depth + 1, z + 0.5));
        }
    }

    private boolean connects(BlockPos p) {
        BlockState s = blocks.get(p);
        return s != null && (s.getBlock() instanceof FenceBlock || s.canOcclude() && !(s.getBlock() instanceof PirateCannonBlock));
    }
}
