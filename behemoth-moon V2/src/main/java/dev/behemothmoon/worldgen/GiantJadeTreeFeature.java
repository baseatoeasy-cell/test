package dev.behemothmoon.worldgen;

import dev.behemothmoon.registry.BehemoonBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.Vec3;

/**
 * The great jade trees of the Selenian vale (v2.10.0): 35 to 55 blocks high on a trunk 6 to 8 blocks wide that leans a
 * little and tapers, with roots arching into the ground, great branches climbing out and up, each carrying a wide
 * cloud of leaves, a crown at the top, curtains of leaves hanging under the canopies, and blossoms that glow at night.
 * Everything stays within 15 blocks of the trunk (the reach of a feature).
 */
public class GiantJadeTreeFeature extends Feature<NoneFeatureConfiguration> {

    private static final int REACH = 15;

    public GiantJadeTreeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return grow(context.level(), context.origin(), context.random(), Boolean.getBoolean("behemothmoon.den.always"));
    }

    /** A great jade at origin; with a den (and its dragon) when asked - see JadeDenFeature. */
    public static boolean grow(WorldGenLevel level, BlockPos origin, RandomSource random, boolean withDen) {
        return grow(level, origin, random, withDen, false);
    }

    /** sited: a den's site, already checked (JadeDens.site) and cleared - it grows. */
    public static boolean grow(WorldGenLevel level, BlockPos origin, RandomSource random, boolean withDen, boolean sited) {
        if (!sited) {
            if (!level.getBlockState(origin.below()).is(BlockTags.DIRT)) {
                return false;
            }
            // v2.21.0 (Alexandre: half a tree floating over a cliff) - only on ground that is nearly level around the foot
            if (!levelGround(level, origin, 6, 4)) {
                return false;
            }
            for (int y = 0; y < 10; y++) {
                if (!free(level.getBlockState(origin.above(y)))) {
                    return false;
                }
            }
        }
        Tree tree = new Tree(level, origin, random);
        int height = 34 + random.nextInt(20);
        double base = 2.7 + random.nextDouble() * 0.9;
        double leanX = (random.nextDouble() - 0.5) * 5.0;
        double leanZ = (random.nextDouble() - 0.5) * 5.0;

        // the trunk, anchored three blocks into the ground, flaring at the foot
        for (int y = -3; y <= height; y++) {
            double t = Math.max(0, y) / (double) height;
            double r = Mth.lerp(t, base, 1.1) + Math.max(0.0, 1.8 * (1.0 - y / 5.0));
            Vec3 c = tree.centre(y, height, leanX, leanZ);
            tree.disc(c, r, y, LogAxis.Y);
        }
        // v2.21.0 - where the ground falls away under the flared foot, the trunk goes down to it (no floating bark)
        double foot = base + 1.8;
        int fr = Mth.ceil(foot);
        for (int dx = -fr; dx <= fr; dx++) {
            for (int dz = -fr; dz <= fr; dz++) {
                if (dx * dx + dz * dz > foot * foot) {
                    continue;
                }
                int x = origin.getX() + dx, z = origin.getZ() + dz;
                int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                for (int y = origin.getY() - 4; y >= ground - 2 && y > origin.getY() - 16; y--) {
                    tree.log(new BlockPos(x, y, z), LogAxis.Y, true);
                }
            }
        }

        // roots: arching out and down into the ground
        int roots = 5 + random.nextInt(3);
        for (int i = 0; i < roots; i++) {
            double angle = (i + random.nextDouble() * 0.6) * Math.PI * 2.0 / roots;
            double dx = Math.cos(angle), dz = Math.sin(angle);
            double length = 4.0 + random.nextDouble() * 4.0;
            double start = 2.0 + random.nextDouble() * 2.5;
            for (double s = 0; s <= length + 3.0; s += 0.5) {
                double out = base + s;
                double y = start - Math.pow(s / length, 1.6) * (start + 2.0);
                double px = origin.getX() + 0.5 + dx * out, pz = origin.getZ() + 0.5 + dz * out;
                // v2.21.0 - the root follows the ground down a slope instead of reaching out into the air
                int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, Mth.floor(px), Mth.floor(pz)) - origin.getY();
                y += Math.min(0, ground) * Math.min(1.0, Math.pow(s / length, 1.2));
                Vec3 p = new Vec3(px, origin.getY() + y, pz);
                tree.ball(p, s < length * 0.5 ? 1.0 : 0.7, Math.abs(dx) > Math.abs(dz) ? LogAxis.X : LogAxis.Z, true);
                if (y < Math.min(0, ground) - 2.5) {
                    break;
                }
            }
        }

        // v2.18.1 (Alexandre): one great jade in four keeps a den among its roots, and its Jade Dragon
        if (withDen) {
            den(level, origin, random, base);
        }

        // great branches, each with its cloud of leaves
        int branches = 5 + random.nextInt(4);
        for (int i = 0; i < branches; i++) {
            double angle = (i + random.nextDouble() * 0.5) * Math.PI * 2.0 / branches;
            double rise = Math.toRadians(20 + random.nextInt(25));
            int from = (int) (height * (0.48 + random.nextDouble() * 0.38));
            Vec3 start = tree.centre(from, height, leanX, leanZ);
            double length = 6.0 + random.nextDouble() * 4.0;
            Vec3 dir = new Vec3(Math.cos(angle) * Math.cos(rise), Math.sin(rise), Math.sin(angle) * Math.cos(rise));
            Vec3 end = start;
            for (double s = 0; s <= length; s += 0.5) {
                // they curve upward toward their tips
                Vec3 d = dir.add(0, s / length * 0.35, 0).normalize();
                end = start.add(d.scale(s));
                tree.ball(end, Mth.lerp(s / length, 1.2, 0.6), Math.abs(d.x) > Math.abs(d.z) ? LogAxis.X : LogAxis.Z, false);
            }
            double rx = 4.0 + random.nextDouble() * 2.5;
            tree.canopy(end.add(0, 0.5, 0), rx, 2.2 + random.nextDouble() * 1.3);
        }
        // the crown
        Vec3 top = tree.centre(height, height, leanX, leanZ);
        tree.canopy(top.add(0, 1.0, 0), 5.5 + random.nextDouble() * 1.5, 3.2 + random.nextDouble());
        return true;
    }

    /** v2.21.0 - the ground within r blocks of the foot rises or falls at most by maxDrop blocks (12 points of a ring). */
    static boolean levelGround(WorldGenLevel level, BlockPos origin, int r, int maxDrop) {
        int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX(), origin.getZ());
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI * 2.0 / 12;
            for (int k : new int[]{r / 2, r}) {
                int x = origin.getX() + (int) Math.round(Math.cos(a) * k), z = origin.getZ() + (int) Math.round(Math.sin(a) * k);
                if (Math.abs(level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - y) > maxDrop) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Last den made (for the CI captures): its floor centre and the direction it opens to. */
    public static volatile Vec3 lastDen;
    public static volatile Vec3 lastDenDir;

    /** v2.19.0: territories of 320 blocks (Alexandre: still too many dragons with 192). */
    public static final int TERRITORY = 320;

    /**
     * One territory, one dragon (the sheet): the world is cut in cells, each with one spot drawn from the seed, where
     * JadeDenFeature grows a great jade with its den.
     */
    public static BlockPos denSlot(long seed, int cellX, int cellZ) {
        long h = seed ^ (cellX * 0x9E3779B97F4A7C15L) ^ (cellZ * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        int span = TERRITORY - 64;
        return new BlockPos(cellX * TERRITORY + 32 + (int) Math.floorMod(h, (long) span), 0,
                cellZ * TERRITORY + 32 + (int) Math.floorMod(h >>> 20, (long) span));
    }

    /**
     * v2.19.0 - the den, sized for the dragon (body about 11 blocks from tail to muzzle, 7 wide with its wings folded,
     * 4.7 high standing): a chamber under the roots of the great jade (15 x 10 x 6 blocks, its floor 10 blocks down,
     * 4 blocks of earth between its roof and the trunk), roots hanging from its roof, jade moss on its floor, vines;
     * a tunnel 6 wide and 6 high climbs from it to the open air. The dragon is put on the floor only where its box is
     * free. The origin must be the middle of the decorated chunk (JadeDenFeature): the den writes up to 23 blocks
     * around it.
     */
    private static void den(WorldGenLevel level, BlockPos origin, RandomSource random, double base) {
        final int reach = Boolean.getBoolean("behemothmoon.den.always") ? 40 : 23;
        double a = random.nextDouble() * Math.PI * 2.0;
        double dx = Math.cos(a), dz = Math.sin(a);
        double ra = 7.5, rc = 5.0;
        int floorY = origin.getY() - 10;
        int height = 6;
        double cx = origin.getX() + 0.5 + dx * 1.5, cz = origin.getZ() + 0.5 + dz * 1.5;
        BlockState air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        BlockState root = BehemoonBlocks.JADE_LOG.get().defaultBlockState();
        BlockState moss = dev.behemothmoon.registry.MoonSets.JADE_MOSS.get().defaultBlockState();
        BlockState vine = dev.behemothmoon.registry.MoonSets.JADE_VINES.get().defaultBlockState();
        java.util.function.Predicate<BlockPos> inReach = p -> Math.abs(p.getX() - origin.getX()) <= reach
                && Math.abs(p.getZ() - origin.getZ()) <= reach && !level.isOutsideBuildHeight(p);
        // the chamber: an ellipse on the ground, a vault of 6 (5 at its rim)
        int ir = (int) Math.ceil(ra) + 1;
        for (int x = -ir; x <= ir; x++) {
            for (int z = -ir; z <= ir; z++) {
                double ox = x + 0.5 - (cx - Math.floor(cx)), oz = z + 0.5 - (cz - Math.floor(cz));
                double along = ox * dx + oz * dz, across = -ox * dz + oz * dx;
                double e = along * along / (ra * ra) + across * across / (rc * rc);
                if (e >= 1.0) {
                    continue;
                }
                int top = floorY + height - (e > 0.6 ? 1 : 0) - (e > 0.85 ? 1 : 0);
                BlockPos col = new BlockPos((int) Math.floor(cx) + x, floorY, (int) Math.floor(cz) + z);
                if (!inReach.test(col)) {
                    continue;
                }
                level.setBlock(col.below(), moss, 2);
                for (int y = floorY; y < top; y++) {
                    level.setBlock(new BlockPos(col.getX(), y, col.getZ()), air, 2);
                }
            }
        }
        // roots: columns of jade wood from the trunk down through the roof, some hanging into the chamber
        for (int i = 0; i < 14; i++) {
            double ang = random.nextDouble() * Math.PI * 2.0;
            double r = random.nextDouble() * (base + 2.5);
            int x = (int) Math.floor(origin.getX() + 0.5 + Math.cos(ang) * r);
            int z = (int) Math.floor(origin.getZ() + 0.5 + Math.sin(ang) * r);
            BlockPos p = new BlockPos(x, origin.getY() - 1, z);
            if (!inReach.test(p)) {
                continue;
            }
            double ox = x + 0.5 - cx, oz = z + 0.5 - cz;
            double along = ox * dx + oz * dz, across = -ox * dz + oz * dx;
            boolean overChamber = along * along / (ra * ra) + across * across / (rc * rc) < 0.8;
            // hanging roots stay off the middle, where the dragon lies
            boolean middle = along * along / 9.0 + across * across / 6.25 < 1.0;
            int bottom = overChamber && !middle ? floorY + height - 1 - random.nextInt(3) : floorY + height;
            for (int y = origin.getY() - 1; y >= bottom; y--) {
                BlockPos q = new BlockPos(x, y, z);
                level.setBlock(q, root, 2);
            }
        }
        // v2.21.1 (Alexandre: "on voit les marches de très loin", it must look dug by the dragon) - the tunnel is a
        // burrow: a round bore of about 6 blocks, uneven, bending a little, climbing from the chamber's far end to the
        // surface under a crust of earth; it only opens to the sky at its mouth, an oval hole with the spoil heaped
        // on both sides and a root arching over it.
        double bend = (random.nextDouble() - 0.5) * 5.0;
        double ph1 = random.nextDouble() * 6.3, ph2 = random.nextDouble() * 6.3;
        double s0 = ra * 0.6, len = 13.0;
        double ax0 = cx + dx * s0, az0 = cz + dz * s0;
        double ex = ax0 + dx * len, ez = az0 + dz * len;
        int exitGround = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, (int) Math.floor(ex), (int) Math.floor(ez));
        double y0 = floorY + 2.6, y1 = exitGround + 0.8;
        BlockState soil = BehemoonBlocks.SELENIAN_SOIL.get().defaultBlockState();
        java.util.Set<BlockPos> floor = new java.util.HashSet<>();
        double mouthFrom = Double.MAX_VALUE;
        for (double st = 0.0; st <= len; st += 0.3) {
            double k = st / len;
            // gentle out of the chamber, steepest at the end (about 45 degrees): the mouth stays short
            double sm = Math.pow(k, 1.6);
            double side = Math.sin(k * Math.PI) * bend;
            double px = ax0 + dx * st - dz * side, pz = az0 + dz * st + dx * side;
            double py = Mth.lerp(sm, y0, y1);
            double r = 3.0 + 0.45 * Math.sin(st * 0.9 + ph1) + 0.3 * Math.sin(st * 2.3 + ph2);
            int ir2 = (int) Math.ceil(r) + 1;
            for (int ox = -ir2; ox <= ir2; ox++) {
                for (int oz = -ir2; oz <= ir2; oz++) {
                    for (int oy = -ir2; oy <= ir2; oy++) {
                        BlockPos q = BlockPos.containing(px + ox, py + oy, pz + oz);
                        if (!inReach.test(q)) {
                            continue;
                        }
                        double qx = q.getX() + 0.5 - px, qy = q.getY() + 0.5 - py, qz = q.getZ() + 0.5 - pz;
                        // a bore a little wider than high, its floor flattened for the dragon's feet
                        if (qx * qx / (r * r * 1.1) + qy * qy / (r * r * 0.9) + qz * qz / (r * r * 1.1) >= 1.0 || qy < -2.2) {
                            continue;
                        }
                        int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, q.getX(), q.getZ()) - 1;
                        boolean mouth = py + 2.0 > top - 1;
                        if (mouth) {
                            mouthFrom = Math.min(mouthFrom, st);
                        }
                        // under a crust of earth (two blocks) until the mouth
                        if (!mouth && q.getY() >= top - 1) {
                            continue;
                        }
                        BlockState here = level.getBlockState(q);
                        double fromTrunk = Math.hypot(q.getX() + 0.5 - origin.getX() - 0.5, q.getZ() + 0.5 - origin.getZ() - 0.5);
                        // the roots it dug through are cut; the trunk is not
                        if (here.isAir() || here.is(BlockTags.LOGS) && fromTrunk < base + 2.0) {
                            continue;
                        }
                        level.setBlock(q, air, 2);
                        if (qy < -1.2) {
                            floor.add(q.below());
                        }
                    }
                }
            }
        }
        // the floor: jade moss inside, trodden earth toward the mouth
        for (BlockPos f : floor) {
            BlockState st2 = level.getBlockState(f);
            if (!st2.isAir() && level.getBlockState(f.above()).isAir() && !st2.is(BlockTags.LOGS)) {
                boolean open = level.canSeeSkyFromBelowWater(f.above());
                level.setBlock(f, open ? soil : moss, 2);
            }
        }
        // nothing left floating around the mouth (tufts, flowers, a block of earth over the void)
        for (int ox = -6; ox <= 6; ox++) {
            for (int oz = -6; oz <= 6; oz++) {
                BlockPos col = BlockPos.containing(ex + ox, exitGround, ez + oz);
                if (!inReach.test(col)) {
                    continue;
                }
                for (int y = exitGround + 3; y >= floorY; y--) {
                    BlockPos q = new BlockPos(col.getX(), y, col.getZ());
                    BlockState st2 = level.getBlockState(q);
                    if (st2.isAir() || st2.is(BlockTags.LOGS) || !level.getBlockState(q.below()).isAir()) {
                        continue;
                    }
                    int open = 0;
                    for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                        if (level.getBlockState(q.relative(d)).isAir()) {
                            open++;
                        }
                    }
                    // a tuft or a flower over the void, or a lump of earth hanging alone; the crust stays
                    if (st2.canBeReplaced() || open >= 3) {
                        level.setBlock(q, air, 2);
                    }
                }
            }
        }
        // the spoil: heaps of dug earth on both sides of the mouth, lower toward the outside
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            double hx = ex - dx * 1.5 - dz * sgn * 4.2, hz = ez - dz * 1.5 + dx * sgn * 4.2;
            for (int ox = -3; ox <= 3; ox++) {
                for (int oz = -3; oz <= 3; oz++) {
                    double d2 = (ox * ox + oz * oz) / 9.0 + random.nextDouble() * 0.25;
                    if (d2 >= 1.0) {
                        continue;
                    }
                    int x = (int) Math.floor(hx) + ox, z = (int) Math.floor(hz) + oz;
                    int h = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                    BlockPos q = new BlockPos(x, h, z);
                    if (!inReach.test(q) || !level.getBlockState(q.below()).is(BlockTags.DIRT)) {
                        continue;
                    }
                    level.setBlock(q.below(), soil, 2);
                    if (d2 < 0.45 && level.getBlockState(q).canBeReplaced()) {
                        level.setBlock(q, soil, 2);
                    }
                }
            }
        }
        // a root arching over the mouth, from one bank to the other
        {
            double mx = ex - dx * 2.0, mz = ez - dz * 2.0;
            for (double t = 0.0; t <= 1.0; t += 0.05) {
                double w = (t - 0.5) * 9.0;
                double h = Math.sin(t * Math.PI) * 2.4;
                BlockPos q = BlockPos.containing(mx - dz * w, exitGround + h - 0.4, mz + dx * w);
                if (inReach.test(q) && level.getBlockState(q).canBeReplaced() || inReach.test(q) && level.getBlockState(q).isAir()) {
                    level.setBlock(q, root.setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS,
                            Math.abs(dx) > Math.abs(dz) ? net.minecraft.core.Direction.Axis.Z : net.minecraft.core.Direction.Axis.X), 2);
                }
            }
        }
        // jade vines from the roof, their tips glowing
        for (int i = 0; i < 10; i++) {
            BlockPos v = BlockPos.containing(cx + (random.nextDouble() - 0.5) * ra * 1.6, floorY + height - 1, cz + (random.nextDouble() - 0.5) * rc * 1.6);
            if (inReach.test(v) && level.getBlockState(v).isAir() && !level.getBlockState(v.above()).isAir()) {
                level.setBlock(v, vine, 2);
            }
        }
        lastDen = new Vec3(cx, floorY, cz);
        lastDenDir = new Vec3(dx, 0, dz);
        // the dragon, lying in the chamber facing the tunnel, where its box is free
        try {
            var type = dev.behemothmoon.registry.ModCreatures.TYPES.get("dragon_de_jade").get();
            dev.behemothmoon.creature.BehemoonCreature dragon = type.create(level.getLevel());
            if (dragon != null) {
                for (double back = 0.0; back <= 3.0; back += 1.0) {
                    BlockPos at = BlockPos.containing(cx - dx * back, floorY, cz - dz * back);
                    dragon.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F, 0.0F);
                    if (!boxFree(level, dragon.getBoundingBox().inflate(0.3, 0.0, 0.3))) {
                        continue;
                    }
                    dragon.home = at;
                    dragon.setPersistenceRequired();
                    dragon.finalizeSpawn(level, level.getCurrentDifficultyAt(at), net.minecraft.world.entity.MobSpawnType.STRUCTURE, null, null);
                    level.addFreshEntityWithPassengers(dragon);
                    dev.behemothmoon.BehemothMoon.LOGGER.info("Behemoth Moon: jade dragon den at {}", at);
                    break;
                }
            }
        } catch (RuntimeException failure) {
            dev.behemothmoon.BehemothMoon.LOGGER.warn("Behemoth Moon: no dragon in the den at {}", origin, failure);
        }
    }

    private static boolean boxFree(WorldGenLevel level, net.minecraft.world.phys.AABB box) {
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static boolean free(BlockState state) {
        return state.isAir() || state.canBeReplaced() || state.is(BlockTags.LEAVES) || state.is(BlockTags.REPLACEABLE_BY_TREES);
    }

    private enum LogAxis {X, Y, Z}

    private static final class Tree {
        private final WorldGenLevel level;
        private final BlockPos origin;
        private final RandomSource random;
        private final BlockState leaves;
        private final BlockState blossom;

        Tree(WorldGenLevel level, BlockPos origin, RandomSource random) {
            this.level = level;
            this.origin = origin;
            this.random = random;
            this.leaves = BehemoonBlocks.JADE_LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
            this.blossom = BehemoonBlocks.JADE_BLOSSOM_LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        }

        Vec3 centre(int y, int height, double leanX, double leanZ) {
            double t = Math.max(0, y) / (double) height;
            return new Vec3(origin.getX() + 0.5 + leanX * t * t, origin.getY() + y, origin.getZ() + 0.5 + leanZ * t * t);
        }

        private boolean inReach(BlockPos p) {
            return Math.abs(p.getX() - origin.getX()) <= REACH && Math.abs(p.getZ() - origin.getZ()) <= REACH
                    && !level.isOutsideBuildHeight(p);
        }

        private void log(BlockPos p, LogAxis axis, boolean intoGround) {
            if (!inReach(p)) {
                return;
            }
            BlockState here = level.getBlockState(p);
            if (!(free(here) || here.is(BlockTags.LOGS) || intoGround && (here.is(BlockTags.DIRT) || here.is(BlockTags.SAND)))) {
                return;
            }
            Direction.Axis a = axis == LogAxis.X ? Direction.Axis.X : axis == LogAxis.Z ? Direction.Axis.Z : Direction.Axis.Y;
            level.setBlock(p, BehemoonBlocks.JADE_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, a), 2);
        }

        void disc(Vec3 c, double r, int y, LogAxis axis) {
            int ir = Mth.ceil(r);
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    double px = Math.floor(c.x) + dx + 0.5 - c.x, pz = Math.floor(c.z) + dz + 0.5 - c.z;
                    if (px * px + pz * pz <= r * r) {
                        log(BlockPos.containing(c.x + dx, origin.getY() + y, c.z + dz), axis, y < 1);
                    }
                }
            }
        }

        void ball(Vec3 c, double r, LogAxis axis, boolean intoGround) {
            int ir = Mth.ceil(r);
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dy = -ir; dy <= ir; dy++) {
                    for (int dz = -ir; dz <= ir; dz++) {
                        if (dx * dx + dy * dy + dz * dz <= r * r + 0.3) {
                            log(BlockPos.containing(c.x + dx, c.y + dy, c.z + dz), axis, intoGround);
                        }
                    }
                }
            }
        }

        /**
         * A wide, slightly flattened cloud of leaves with a ragged edge, glowing blossoms, and curtains hanging under it.
         * v2.15.0: only the leaves joined to the heart of the cloud are kept (the ragged edge left lone blocks in the
         * air), and each curtain hangs from the lowest leaf of its own column (they used to start below the cloud's
         * middle, leaving a gap under the outer columns).
         */
        void canopy(Vec3 c, double rx, double ry) {
            double max = REACH - Math.max(Math.abs(c.x - origin.getX() - 0.5), Math.abs(c.z - origin.getZ() - 0.5));
            rx = Math.max(2.5, Math.min(rx, max));
            int ix = Mth.ceil(rx), iy = Mth.ceil(ry);
            java.util.Set<BlockPos> cloud = new java.util.HashSet<>();
            for (int dx = -ix; dx <= ix; dx++) {
                for (int dz = -ix; dz <= ix; dz++) {
                    for (int dy = -iy; dy <= iy; dy++) {
                        double fy = dy < 0 ? dy / (ry * 0.55) : dy / ry;
                        double d = (dx * dx + dz * dz) / (rx * rx) + fy * fy;
                        if (d > 1.0 - random.nextDouble() * 0.22) {
                            continue;
                        }
                        cloud.add(BlockPos.containing(c.x + dx, c.y + dy, c.z + dz));
                    }
                }
            }
            // keep what is joined to the heart (6 neighbours), the rest would float
            BlockPos heart = BlockPos.containing(c.x, c.y, c.z);
            cloud.add(heart);
            java.util.Set<BlockPos> kept = new java.util.HashSet<>();
            java.util.ArrayDeque<BlockPos> open = new java.util.ArrayDeque<>();
            open.add(heart);
            kept.add(heart);
            while (!open.isEmpty()) {
                BlockPos p = open.poll();
                for (Direction dir : Direction.values()) {
                    BlockPos n = p.relative(dir);
                    if (cloud.contains(n) && kept.add(n)) {
                        open.add(n);
                    }
                }
            }
            java.util.Map<Long, Integer> lowest = new java.util.HashMap<>();
            for (BlockPos p : kept) {
                if (leaf(p)) {
                    lowest.merge(BlockPos.asLong(p.getX(), 0, p.getZ()), p.getY(), Math::min);
                }
            }
            // curtains of leaves under the canopy, hanging from the bottom of their column
            for (int dx = -ix; dx <= ix; dx++) {
                for (int dz = -ix; dz <= ix; dz++) {
                    if ((dx * dx + dz * dz) >= rx * rx * 0.75 || random.nextInt(7) != 0) {
                        continue;
                    }
                    int x = Mth.floor(c.x + dx), z = Mth.floor(c.z + dz);
                    Integer bottom = lowest.get(BlockPos.asLong(x, 0, z));
                    if (bottom == null) {
                        continue;
                    }
                    int length = 2 + random.nextInt(6);
                    for (int k = 1; k <= length; k++) {
                        if (!leaf(new BlockPos(x, bottom - k, z))) {
                            break;
                        }
                    }
                }
            }
        }

        private boolean leaf(BlockPos p) {
            if (!inReach(p)) {
                return false;
            }
            BlockState here = level.getBlockState(p);
            if (here.getBlock() instanceof LeavesBlock) {
                return true;
            }
            if (!here.isAir() && !here.canBeReplaced()) {
                return false;
            }
            level.setBlock(p, random.nextInt(28) == 0 ? blossom : leaves, 2);
            return true;
        }
    }
}
