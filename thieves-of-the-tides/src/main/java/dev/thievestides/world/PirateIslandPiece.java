package dev.thievestides.world;

import dev.thievestides.ThievesTides;
import dev.thievestides.block.PirateCannonBlock;
import dev.thievestides.entity.PirateEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Builds the whole island in code: sand mound rising from the sea floor, palm trees, the captain's hut,
 * a camp, a flag, a dock, cannons on the shore and the crew. Everything is derived from the island seed so
 * that each chunk builds its own part consistently.
 */
public class PirateIslandPiece extends StructurePiece {
    public static final ResourceLocation TREASURE = ThievesTides.id("chests/pirate_treasure");
    public static final ResourceLocation SUPPLIES = ThievesTides.id("chests/pirate_supplies");

    public static final ResourceLocation SHIP_HOLD = ThievesTides.id("chests/ship_cargo");
    public static final ResourceLocation HOARD = ThievesTides.id("chests/medium/pirate_hoard");

    private final long seed;
    private final BlockPos center;
    private final int radius;
    /** 2: the island of tools/make_island.py (24/11); 1: the first island, built in code (pieces saved before keep it). */
    private final int version;

    public PirateIslandPiece(long seed, BlockPos center) {
        super(ThievesTides.ISLAND_PIECE.get(), 0, planBox(center, rotation(seed)));
        this.seed = seed;
        this.center = center;
        this.radius = radiusFor(seed);
        this.version = 2;
    }

    public PirateIslandPiece(CompoundTag tag) {
        super(ThievesTides.ISLAND_PIECE.get(), tag);
        this.seed = tag.getLong("Seed");
        this.center = new BlockPos(tag.getInt("CX"), tag.getInt("CY"), tag.getInt("CZ"));
        this.radius = radiusFor(seed);
        this.version = tag.contains("V") ? tag.getInt("V") : 1;
    }

    private static net.minecraft.world.level.block.Rotation rotation(long seed) {
        return net.minecraft.world.level.block.Rotation.values()[(int) Math.floorMod(seed >> 24, 4L)];
    }

    /** The plan's bounds turned and set at the island's centre, from the sea floor up. */
    private static BoundingBox planBox(BlockPos c, net.minecraft.world.level.block.Rotation rot) {
        dev.thievestides.fort.FortPlans.Plan plan = dev.thievestides.fort.FortPlans.island();
        BlockPos a = dev.thievestides.fort.FortPlans.world(c, rot, new BlockPos(plan.minX, 0, plan.minZ));
        BlockPos b = dev.thievestides.fort.FortPlans.world(c, rot, new BlockPos(plan.maxX, 0, plan.maxZ));
        return new BoundingBox(Math.min(a.getX(), b.getX()) - 1, c.getY() - 50, Math.min(a.getZ(), b.getZ()) - 1,
                Math.max(a.getX(), b.getX()) + 1, c.getY() + plan.top + 2, Math.max(a.getZ(), b.getZ()) + 1);
    }

    private static int radiusFor(long seed) {
        return 18 + (int) Math.floorMod(seed, 7L);
    }

    private static BoundingBox box(BlockPos c, int r) {
        int e = r + 12;
        return new BoundingBox(c.getX() - e, c.getY() - 50, c.getZ() - e, c.getX() + e, c.getY() + 24, c.getZ() + e);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putLong("Seed", seed);
        tag.putInt("CX", center.getX());
        tag.putInt("CY", center.getY());
        tag.putInt("CZ", center.getZ());
        tag.putInt("V", version);
    }

    // ------------------------------------------------------------------ shape

    private int sea() {
        return center.getY();
    }

    /** Height of the flat camp area (top block). */
    private int campY() {
        return sea() + 5;
    }

    private static final int CAMP_RADIUS = 11;

    /** Shoreline distance in this direction (wobbly coast). */
    private double shoreAt(int x, int z) {
        double a = Math.atan2(z - center.getZ(), x - center.getX());
        double s1 = (seed & 0xFF) / 40.0, s2 = ((seed >> 8) & 0xFF) / 40.0;
        return radius * (1.0 + 0.12 * Math.sin(3 * a + s1) + 0.07 * Math.sin(5 * a + s2));
    }

    /** Normalised distance from the centre (1 = shoreline). */
    private double shape(int x, int z) {
        double dx = x - center.getX(), dz = z - center.getZ();
        return Math.sqrt(dx * dx + dz * dz) / shoreAt(x, z);
    }

    /** Top block Y of the island at this column, or Integer.MIN_VALUE when outside. */
    private int top(int x, int z) {
        double dx = x - center.getX(), dz = z - center.getZ();
        double d = Math.sqrt(dx * dx + dz * dz);
        double shore = shoreAt(x, z);
        if (d > shore * 1.25) return Integer.MIN_VALUE;
        if (d > shore) return sea() - 2;               // shallow sand shelf under water
        if (d <= CAMP_RADIUS) return campY();           // flat camp
        double t = Mth.clamp((shore - d) / Math.max(1.0, shore - CAMP_RADIUS), 0.0, 1.0);
        return sea() + (int) Math.round(t * 5.0);
    }

    // ------------------------------------------------------------------ placement helpers

    private void put(WorldGenLevel level, BoundingBox chunkBox, BlockPos pos, BlockState state) {
        if (chunkBox.isInside(pos)) level.setBlock(pos, state, 2);
    }

    private void put(WorldGenLevel level, BoundingBox chunkBox, int x, int y, int z, BlockState state) {
        put(level, chunkBox, new BlockPos(x, y, z), state);
    }

    // ------------------------------------------------------------------ generation

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        if (version >= 2) {
            fromPlan(level, chunkBox, random);
            return;
        }
        Random rnd = new Random(seed);
        terrain(level, chunkBox);
        palms(level, chunkBox, rnd);
        hut(level, chunkBox, random);
        camp(level, chunkBox, random);
        flag(level, chunkBox);
        dock(level, chunkBox, rnd);
        cannons(level, chunkBox, rnd);
        crew(level, chunkBox, rnd);
    }

    // ------------------------------------------------------------------ the island of the plan

    /** Lowest block of each plan column (plan space), to carry the ground (or a pile) down to the sea floor. */
    private static java.util.Map<Long, BlockState> lowest;

    private static synchronized java.util.Map<Long, BlockState> lowest(dev.thievestides.fort.FortPlans.Plan plan) {
        if (lowest != null) return lowest;
        java.util.Map<Long, Integer> y = new java.util.HashMap<>();
        java.util.Map<Long, BlockState> st = new java.util.HashMap<>();
        for (dev.thievestides.fort.FortPlans.Entry e : plan.blocks) {
            long k = BlockPos.asLong(e.pos().getX(), 0, e.pos().getZ());
            if (!y.containsKey(k) || e.pos().getY() < y.get(k)) {
                y.put(k, e.pos().getY());
                st.put(k, e.pos().getY() == plan.minY ? e.state() : null);
            }
        }
        st.values().removeIf(java.util.Objects::isNull);
        lowest = st;
        return lowest;
    }

    private void fromPlan(WorldGenLevel level, BoundingBox chunkBox, RandomSource random) {
        dev.thievestides.fort.FortPlans.Plan plan = dev.thievestides.fort.FortPlans.island();
        net.minecraft.world.level.block.Rotation rot = rotation(seed);
        int sea = sea();
        // under the plan: sandstone (or the pier's piles) down to the sea floor
        for (java.util.Map.Entry<Long, BlockState> e : lowest(plan).entrySet()) {
            BlockPos col = dev.thievestides.fort.FortPlans.world(center, rot, BlockPos.of(e.getKey()));
            if (!chunkBox.isInside(new BlockPos(col.getX(), chunkBox.minY(), col.getZ()))) continue;
            BlockState fill = e.getValue().is(Blocks.SPRUCE_LOG) ? Blocks.SPRUCE_LOG.defaultBlockState() : Blocks.SANDSTONE.defaultBlockState();
            int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, col.getX(), col.getZ());
            for (int yy = Math.max(floor, sea - 48); yy < sea + plan.minY; yy++) put(level, chunkBox, col.getX(), yy, col.getZ(), fill);
        }
        // the island, its buildings and the moored sloop
        java.util.Set<Long> placed = new java.util.HashSet<>();
        for (dev.thievestides.fort.FortPlans.Entry e : plan.blocks) {
            BlockPos w = dev.thievestides.fort.FortPlans.world(center, rot, e.pos());
            if (!chunkBox.isInside(w)) continue;
            level.setBlock(w, e.state().rotate(level, w, rot), 2);
            placed.add(w.asLong());
        }
        // nothing left standing on the land (snow, ice, kelp out of the water)
        for (long[] c : plan.footprint) {
            BlockPos col = dev.thievestides.fort.FortPlans.world(center, rot, new BlockPos((int) c[0], 0, (int) c[1]));
            for (int yy = sea; yy <= sea + plan.top + 2; yy++) {
                BlockPos p = new BlockPos(col.getX(), yy, col.getZ());
                if (!chunkBox.isInside(p) || placed.contains(p.asLong())) continue;
                if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        // the chests' loot, then the crew
        for (dev.thievestides.fort.FortPlans.Marker m : plan.markers) {
            BlockPos w = dev.thievestides.fort.FortPlans.world(center, rot, m.pos());
            if (!chunkBox.isInside(w)) continue;
            switch (m.kind()) {
                case "loot" -> {
                    ResourceLocation table = switch (m.arg()) {
                        case "treasure" -> TREASURE;
                        case "ship" -> SHIP_HOLD;
                        case "hoard" -> HOARD;
                        default -> SUPPLIES;
                    };
                    RandomizableContainerBlockEntity.setLootTable(level, random, w, table);
                }
                case "captain", "pirate", "pirate_gunner" -> {
                    EntityType<? extends PirateEntity> type = m.kind().equals("captain") ? ThievesTides.PIRATE_CAPTAIN.get()
                            : m.kind().equals("pirate_gunner") ? ThievesTides.PIRATE_GUNNER.get() : ThievesTides.PIRATE.get();
                    PirateEntity pirate = type.create(level.getLevel());
                    if (pirate == null) continue;
                    pirate.moveTo(w.getX() + 0.5, w.getY(), w.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                    pirate.finalizeSpawn(level, level.getCurrentDifficultyAt(w), MobSpawnType.STRUCTURE, null, null);
                    pirate.setHome(m.kind().equals("captain") ? w : new BlockPos(center.getX(), sea + 4, center.getZ()), m.kind().equals("captain") ? 12 : 32);
                    level.addFreshEntityWithPassengers(pirate);
                }
                default -> {
                }
            }
        }
    }

    private void terrain(WorldGenLevel level, BoundingBox chunkBox) {
        int sea = sea();
        for (int x = chunkBox.minX(); x <= chunkBox.maxX(); x++) {
            for (int z = chunkBox.minZ(); z <= chunkBox.maxZ(); z++) {
                int top = top(x, z);
                if (top == Integer.MIN_VALUE) continue;
                int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
                double r = shape(x, z);
                boolean grassy = top >= sea + 3 && r < 0.8;
                for (int y = Math.min(floor, top); y <= top; y++) {
                    BlockState state;
                    if (y == top && grassy) state = Blocks.GRASS_BLOCK.defaultBlockState();
                    else if (grassy && y >= top - 2) state = Blocks.DIRT.defaultBlockState();
                    else if (y >= top - 3) state = Blocks.SAND.defaultBlockState();
                    else state = Blocks.SANDSTONE.defaultBlockState();
                    put(level, chunkBox, x, y, z, state);
                }
                // Clear what stands on the island (kelp, seagrass...) and keep the air dry above the beach.
                for (int y = top + 1; y <= sea + 12; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!chunkBox.isInside(p)) continue;
                    BlockState old = level.getBlockState(p);
                    if (y < sea && top < sea) {
                        if (!old.getFluidState().isEmpty() && !old.is(Blocks.WATER)) level.setBlock(p, Blocks.WATER.defaultBlockState(), 2);
                    } else if (!old.isAir()) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    private void palms(WorldGenLevel level, BoundingBox chunkBox, Random rnd) {
        int count = 5 + rnd.nextInt(4);
        BlockState log = Blocks.JUNGLE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        BlockState leaves = Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int i = 0; i < count; i++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            double d = radius * (0.4 + rnd.nextDouble() * 0.45);
            int x = center.getX() + (int) Math.round(Math.cos(a) * d);
            int z = center.getZ() + (int) Math.round(Math.sin(a) * d);
            int base = top(x, z);
            int height = 5 + rnd.nextInt(3);
            Direction lean = Direction.from2DDataValue(rnd.nextInt(4));
            if (base == Integer.MIN_VALUE || base < sea()) continue;
            int tx = x, tz = z;
            for (int h = 1; h <= height; h++) {
                if (h > 2 && h % 2 == 1) {
                    tx += lean.getStepX();
                    tz += lean.getStepZ();
                }
                put(level, chunkBox, tx, base + h, tz, log);
            }
            int cy = base + height + 1;
            put(level, chunkBox, tx, cy, tz, leaves);
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                for (int k = 1; k <= 3; k++) {
                    int y = k == 3 ? cy - 1 : cy;
                    put(level, chunkBox, tx + dir.getStepX() * k, y, tz + dir.getStepZ() * k, leaves);
                }
                Direction side = dir.getClockWise();
                put(level, chunkBox, tx + dir.getStepX() + side.getStepX(), cy, tz + dir.getStepZ() + side.getStepZ(), leaves);
            }
            put(level, chunkBox, tx, cy + 1, tz, leaves);
        }
    }

    /** The captain's hut: 7x5 spruce cabin, wooden door (pirates open and close it), treasure chest inside. */
    private void hut(WorldGenLevel level, BoundingBox chunkBox, RandomSource random) {
        int y = campY();
        int x0 = center.getX() - 3, x1 = center.getX() + 3;
        int z0 = center.getZ() - 9, z1 = center.getZ() - 5;
        BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState log = Blocks.SPRUCE_LOG.defaultBlockState();
        BlockState slab = Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                put(level, chunkBox, x, y, z, planks);
                boolean edgeX = x == x0 || x == x1, edgeZ = z == z0 || z == z1;
                for (int h = 1; h <= 3; h++) {
                    BlockState s = Blocks.AIR.defaultBlockState();
                    if (edgeX && edgeZ) s = log;
                    else if (edgeX || edgeZ) s = (h == 2 && (x == center.getX() - 2 || x == center.getX() + 2 || z == z0 + 2))
                            ? Blocks.SPRUCE_FENCE.defaultBlockState() : planks;
                    put(level, chunkBox, x, y + h, z, s);
                }
            }
        }
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = z0 - 1; z <= z1 + 1; z++) put(level, chunkBox, x, y + 4, z, slab);
        }
        // Door on the south wall, facing the camp.
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
        put(level, chunkBox, center.getX(), y + 1, z1, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, chunkBox, center.getX(), y + 2, z1, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        put(level, chunkBox, center.getX(), y + 3, z0 + 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // Treasure + supplies.
        BlockPos chest = new BlockPos(center.getX() - 2, y + 1, z0 + 1);
        if (chunkBox.isInside(chest)) {
            createChest(level, chunkBox, random, chest, TREASURE, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
        }
        barrel(level, chunkBox, random, new BlockPos(center.getX() + 2, y + 1, z0 + 1));
        put(level, chunkBox, center.getX() + 2, y + 1, z0 + 3, Blocks.CRAFTING_TABLE.defaultBlockState());
    }

    private void barrel(WorldGenLevel level, BoundingBox chunkBox, RandomSource random, BlockPos pos) {
        if (!chunkBox.isInside(pos)) return;
        level.setBlock(pos, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP), 2);
        RandomizableContainerBlockEntity.setLootTable(level, random, pos, SUPPLIES);
    }

    private void camp(WorldGenLevel level, BoundingBox chunkBox, RandomSource random) {
        int y = campY() + 1;
        int cx = center.getX(), cz = center.getZ() + 1;
        put(level, chunkBox, cx, y, cz, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        BlockState bench = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        put(level, chunkBox, cx - 1, y, cz + 2, bench);
        put(level, chunkBox, cx, y, cz + 2, bench);
        put(level, chunkBox, cx + 1, y, cz + 2, bench);
        BlockState bench2 = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        put(level, chunkBox, cx - 2, y, cz - 1, bench2);
        put(level, chunkBox, cx - 2, y, cz, bench2);
        barrel(level, chunkBox, random, new BlockPos(cx + 3, y, cz - 1));
        barrel(level, chunkBox, random, new BlockPos(cx + 3, y, cz));
        put(level, chunkBox, cx + 3, y + 1, cz, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
    }

    private void flag(WorldGenLevel level, BoundingBox chunkBox) {
        int y = campY() + 1;
        int x = center.getX() - 5, z = center.getZ() + 3;
        for (int h = 0; h < 8; h++) put(level, chunkBox, x, y + h, z, Blocks.SPRUCE_FENCE.defaultBlockState());
        for (int dx = 1; dx <= 4; dx++) {
            for (int dy = 5; dy <= 7; dy++) {
                boolean skull = (dx == 2 || dx == 3) && dy == 6;
                put(level, chunkBox, x + dx, y + dy, z, (skull ? Blocks.WHITE_WOOL : Blocks.BLACK_WOOL).defaultBlockState());
            }
        }
    }

    /** Wooden dock going out to sea, where a ship can moor. */
    private void dock(WorldGenLevel level, BoundingBox chunkBox, Random rnd) {
        Direction dir = Direction.from2DDataValue((int) Math.floorMod(seed >> 16, 4L));
        if (dir == Direction.NORTH) dir = Direction.EAST; // the hut is on the north side
        int y = sea();
        Direction side = dir.getClockWise();
        int start = (int) (radius * 0.75);
        int end = radius + 9;
        for (int k = start; k <= end; k++) {
            for (int w = -1; w <= 1; w++) {
                int x = center.getX() + dir.getStepX() * k + side.getStepX() * w;
                int z = center.getZ() + dir.getStepZ() * k + side.getStepZ() * w;
                if (top(x, z) >= y) continue; // on land
                put(level, chunkBox, x, y, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
                if (w != 0 && k % 3 == 0) {
                    int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                    for (int py = Math.max(floor, y - 30); py < y; py++) put(level, chunkBox, x, py, z, Blocks.SPRUCE_LOG.defaultBlockState());
                    put(level, chunkBox, x, y + 1, z, Blocks.SPRUCE_FENCE.defaultBlockState());
                }
            }
        }
    }

    private List<BlockPos> cannonSpots(Random rnd) {
        List<BlockPos> spots = new ArrayList<>();
        int n = 3 + rnd.nextInt(2);
        double offset = rnd.nextDouble() * Math.PI * 2;
        for (int i = 0; i < n; i++) {
            double a = offset + i * Math.PI * 2 / n;
            for (double d = radius * 0.9; d > radius * 0.5; d -= 1.0) {
                int x = center.getX() + (int) Math.round(Math.cos(a) * d);
                int z = center.getZ() + (int) Math.round(Math.sin(a) * d);
                int t = top(x, z);
                if (t != Integer.MIN_VALUE && t >= sea()) {
                    spots.add(new BlockPos(x, t + 1, z));
                    break;
                }
            }
        }
        return spots;
    }

    private void cannons(WorldGenLevel level, BoundingBox chunkBox, Random rnd) {
        for (BlockPos pos : cannonSpots(rnd)) {
            double a = Math.atan2(pos.getZ() - center.getZ(), pos.getX() - center.getX());
            Direction facing = Direction.fromYRot(Math.toDegrees(a) - 90.0);
            put(level, chunkBox, pos.below(), Blocks.SPRUCE_PLANKS.defaultBlockState());
            put(level, chunkBox, pos, ThievesTides.CANNON.get().defaultBlockState().setValue(PirateCannonBlock.FACING, facing));
            BlockPos foot = pos.relative(facing.getOpposite());
            put(level, chunkBox, foot.below(), Blocks.SPRUCE_PLANKS.defaultBlockState());
            put(level, chunkBox, foot, ThievesTides.CANNON.get().defaultBlockState().setValue(PirateCannonBlock.FACING, facing)
                    .setValue(PirateCannonBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        }
    }

    private void crew(WorldGenLevel level, BoundingBox chunkBox, Random rnd) {
        List<BlockPos> spots = new ArrayList<>();
        List<EntityType<? extends PirateEntity>> types = new ArrayList<>();
        int y = campY() + 1;
        spots.add(new BlockPos(center.getX(), y, center.getZ() - 7));
        types.add(ThievesTides.PIRATE_CAPTAIN.get());
        int sailors = 4 + rnd.nextInt(3);
        for (int i = 0; i < sailors; i++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            double d = 2 + rnd.nextDouble() * radius * 0.45;
            int x = center.getX() + (int) Math.round(Math.cos(a) * d);
            int z = center.getZ() + (int) Math.round(Math.sin(a) * d);
            int t = top(x, z);
            if (t == Integer.MIN_VALUE || t < sea()) continue;
            spots.add(new BlockPos(x, t + 1, z));
            types.add(i % 3 == 1 ? ThievesTides.PIRATE_GUNNER.get() : ThievesTides.PIRATE.get());
        }
        for (int i = 0; i < spots.size(); i++) {
            BlockPos pos = spots.get(i);
            if (!chunkBox.isInside(pos)) continue;
            PirateEntity pirate = types.get(i).create(level.getLevel());
            if (pirate == null) continue;
            pirate.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, rnd.nextFloat() * 360.0F, 0.0F);
            pirate.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null, null);
            pirate.setHome(new BlockPos(center.getX(), y, center.getZ()), radius);
            level.addFreshEntityWithPassengers(pirate);
        }
    }
}
