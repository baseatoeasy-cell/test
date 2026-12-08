package dev.behemothmoon.worldgen;

import dev.behemothmoon.registry.BehemoonBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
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
        if (!level.getBlockState(origin.below()).is(BlockTags.DIRT)) {
            return false;
        }
        for (int y = 0; y < 10; y++) {
            if (!free(level.getBlockState(origin.above(y)))) {
                return false;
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
                Vec3 p = new Vec3(origin.getX() + 0.5 + dx * out, origin.getY() + y, origin.getZ() + 0.5 + dz * out);
                tree.ball(p, s < length * 0.5 ? 1.0 : 0.7, Math.abs(dx) > Math.abs(dz) ? LogAxis.X : LogAxis.Z, true);
                if (y < -2.5) {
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
     * 4.7 high when it stands): a long hollow dug under the roots, its floor 5 blocks down, its axis pointing away from
     * the trunk, a ramp climbing to the open air, a roof of roots where it rises above the ground. Everything inside is
     * cleared (roots included) except the trunk itself; the dragon is put on the floor only where its box is free.
     * The origin must be the middle of the decorated chunk (JadeDenFeature): the den writes up to 23 blocks around it.
     */
    private static void den(WorldGenLevel level, BlockPos origin, RandomSource random, double base) {
        final int reach = Boolean.getBoolean("behemothmoon.den.always") ? 40 : 23;
        double a = random.nextDouble() * Math.PI * 2.0;
        double dx = Math.cos(a), dz = Math.sin(a);
        double ra = 7.5, rc = 5.0, rv = 7.0;
        double cx = origin.getX() + 0.5 + dx * (base + 4.0), cz = origin.getZ() + 0.5 + dz * (base + 4.0);
        int floorY = origin.getY() - 5;
        double cy = floorY + 2.5;
        BlockState air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        BlockState root = BehemoonBlocks.JADE_LOG.get().defaultBlockState();
        BlockState moss = dev.behemothmoon.registry.MoonSets.JADE_MOSS.get().defaultBlockState();
        BlockState vine = dev.behemothmoon.registry.MoonSets.JADE_VINES.get().defaultBlockState();
        java.util.function.Predicate<BlockPos> inReach = p -> Math.abs(p.getX() - origin.getX()) <= reach
                && Math.abs(p.getZ() - origin.getZ()) <= reach && !level.isOutsideBuildHeight(p);
        int ir = (int) Math.ceil(ra * 1.3) + 1;
        for (int x = -ir; x <= ir; x++) {
            for (int z = -ir; z <= ir; z++) {
                for (int y = -2; y <= (int) Math.ceil(rv * 2.4); y++) {
                    BlockPos p = new BlockPos((int) Math.floor(cx + x), floorY - 1 + y, (int) Math.floor(cz + z));
                    if (!inReach.test(p)) {
                        continue;
                    }
                    double ox = p.getX() + 0.5 - cx, oz = p.getZ() + 0.5 - cz;
                    double along = ox * dx + oz * dz, across = -ox * dz + oz * dx;
                    double oy = p.getY() + 0.5 - cy;
                    double e = Math.sqrt(along * along / (ra * ra) + across * across / (rc * rc) + Math.max(0.0, oy) * Math.max(0.0, oy) / (rv * rv * 0.25));
                    double tx = p.getX() + 0.5 - origin.getX() - 0.5, tz = p.getZ() + 0.5 - origin.getZ() - 0.5;
                    boolean trunk = p.getY() >= origin.getY() && tx * tx + tz * tz < (base - 0.3) * (base - 0.3);
                    if (trunk) {
                        continue;
                    }
                    if (p.getY() < floorY) {
                        if (e < 1.0 && p.getY() == floorY - 1) {
                            level.setBlock(p, moss, 2);
                        }
                        continue;
                    }
                    if (e < 1.0) {
                        level.setBlock(p, air, 2);
                    } else if (e < 1.22 && along < ra * 0.55) {
                        // walls and roof: roots lying outward from the trunk where it shows, earth elsewhere
                        BlockState here = level.getBlockState(p);
                        boolean open = here.isAir() || free(here);
                        if ((open && p.getY() >= origin.getY() - 1) || (!open && random.nextInt(3) == 0)) {
                            Direction.Axis axis = Math.abs(dx) > Math.abs(dz) ? Direction.Axis.X : Direction.Axis.Z;
                            level.setBlock(p, root.setValue(RotatedPillarBlock.AXIS, axis), 2);
                        }
                    }
                }
            }
        }
        // the ramp: from the far end of the den up to the ground, 7 wide and 6 high above it
        int ground = origin.getY();
        double s0 = ra * 0.4, s1 = ra + 9.0;
        for (double st = s0; st <= s1; st += 0.4) {
            int rampY = floorY + (int) Math.round(Math.max(0.0, (st - s0) / (s1 - s0)) * (ground - floorY));
            for (double w = -3.4; w <= 3.4; w += 0.5) {
                BlockPos col = BlockPos.containing(cx + dx * st - dz * w, rampY, cz + dz * st + dx * w);
                if (!inReach.test(col)) {
                    continue;
                }
                for (int y = rampY; y < rampY + 6; y++) {
                    BlockPos q = new BlockPos(col.getX(), y, col.getZ());
                    double tx = q.getX() - origin.getX(), tz = q.getZ() - origin.getZ();
                    if (tx * tx + tz * tz > base * base || y < origin.getY()) {
                        level.setBlock(q, air, 2);
                    }
                }
                BlockPos under = new BlockPos(col.getX(), rampY - 1, col.getZ());
                if (level.getBlockState(under).isAir()) {
                    level.setBlock(under, moss, 2);
                }
            }
        }
        // jade vines from the roof, their tips glowing
        for (int i = 0; i < 8; i++) {
            BlockPos v = BlockPos.containing(cx + (random.nextDouble() - 0.5) * ra, floorY + 3, cz + (random.nextDouble() - 0.5) * rc);
            while (inReach.test(v) && level.getBlockState(v).isAir() && v.getY() < floorY + 10) {
                v = v.above();
            }
            if (inReach.test(v) && !level.getBlockState(v).isAir() && level.getBlockState(v.below()).isAir()
                    && level.getBlockState(v.below(2)).isAir() && v.getY() - floorY > 5) {
                level.setBlock(v.below(), vine, 2);
            }
        }
        lastDen = new Vec3(cx, floorY, cz);
        lastDenDir = new Vec3(dx, 0, dz);
        // the dragon, lying in the den facing the way out, where its box is free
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
        } catch (RuntimeException ex) {
            dev.behemothmoon.BehemothMoon.LOGGER.warn("Behemoth Moon: no dragon in the den at {}", origin, ex);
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
