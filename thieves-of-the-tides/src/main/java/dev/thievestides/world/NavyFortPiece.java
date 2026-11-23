package dev.thievestides.world;

import dev.thievestides.ThievesTides;
import dev.thievestides.block.PirateCannonBlock;
import dev.thievestides.block.PirateCannonBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** Stone platform with battlements, four friendly cannons, a watch tower with the officer's office and the Navy flag. */
public class NavyFortPiece extends StructurePiece {
    private static final int R = 7;
    private final BlockPos base;

    public NavyFortPiece(BlockPos base) {
        super(ThievesTides.FORT_PIECE.get(), 0, new BoundingBox(base.getX() - R - 1, base.getY() - 10, base.getZ() - R - 1,
                base.getX() + R + 1, base.getY() + 16, base.getZ() + R + 1));
        this.base = base;
    }

    public NavyFortPiece(CompoundTag tag) {
        super(ThievesTides.FORT_PIECE.get(), tag);
        this.base = new BlockPos(tag.getInt("BX"), tag.getInt("BY"), tag.getInt("BZ"));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("BX", base.getX());
        tag.putInt("BY", base.getY());
        tag.putInt("BZ", base.getZ());
    }

    private void put(WorldGenLevel level, BoundingBox box, int dx, int dy, int dz, BlockState state) {
        BlockPos pos = base.offset(dx, dy, dz);
        if (box.isInside(pos)) level.setBlock(pos, state, 2);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
                            BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        BlockState bricks = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState mossy = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        BlockState wall = Blocks.STONE_BRICK_WALL.defaultBlockState();
        BlockState floor = Blocks.POLISHED_ANDESITE.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        // Foundation and floor.
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                for (int y = -1; y >= -10; y--) {
                    BlockPos p = base.offset(x, y, z);
                    if (!box.isInside(p)) continue;
                    BlockState here = level.getBlockState(p);
                    if (y < -1 && here.isSolid() && here.getFluidState().isEmpty()) break;
                    level.setBlock(p, (x + z * 3 + y) % 5 == 0 ? mossy : bricks, 2);
                }
                put(level, box, x, 0, z, Math.abs(x) == R || Math.abs(z) == R ? bricks : floor);
                for (int y = 1; y <= 8; y++) put(level, box, x, y, z, air);
            }
        }
        // Battlements, gap for the entrance on the south side.
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                boolean edge = Math.abs(x) == R || Math.abs(z) == R;
                boolean corner = Math.abs(x) == R && Math.abs(z) == R;
                boolean gate = z == R && Math.abs(x) <= 1;
                if (!edge || gate) continue;
                put(level, box, x, 1, z, corner ? bricks : wall);
                if (corner) put(level, box, x, 2, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
            }
        }
        // Steps down from the gate.
        for (int x = -1; x <= 1; x++) put(level, box, x, 0, R + 1, Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));

        // Cannons, one on each side.
        cannon(level, box, 0, -R + 1, Direction.NORTH);
        cannon(level, box, R - 1, 0, Direction.EAST);
        cannon(level, box, -R + 1, 0, Direction.WEST);
        cannon(level, box, R - 2, R - 1, Direction.SOUTH);

        // Watch tower (5x5) with the officer's office.
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                boolean edge = Math.abs(x) == 2 || Math.abs(z) == 2;
                for (int y = 1; y <= 5; y++) {
                    if (edge) {
                        boolean window = y == 3 && (x == 0 || z == 0);
                        put(level, box, x, y, z, window ? Blocks.GLASS_PANE.defaultBlockState() : (y == 5 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : bricks));
                    }
                }
                put(level, box, x, 6, z, edge ? Blocks.STONE_BRICK_SLAB.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
                if (!edge) put(level, box, x, 5, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        // Door (south).
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
        put(level, box, 0, 1, 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        put(level, box, 0, 2, 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        // Office.
        put(level, box, 0, 1, -1, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.SOUTH));
        put(level, box, -1, 1, -1, Blocks.BARREL.defaultBlockState());
        put(level, box, 1, 1, -1, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
        put(level, box, 0, 4, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        BlockEntity be = level.getBlockEntity(base.offset(-1, 1, -1));
        if (be instanceof RandomizableContainerBlockEntity chest && box.isInside(base.offset(-1, 1, -1))) {
            chest.setLootTable(ThievesTides.id("chests/navy_fort"), random.nextLong());
        }
        // Flag pole and flag (blue with a white stripe).
        for (int y = 7; y <= 12; y++) put(level, box, 0, y, 0, Blocks.OAK_FENCE.defaultBlockState());
        for (int k = 1; k <= 3; k++) {
            put(level, box, k, 12, 0, Blocks.BLUE_WOOL.defaultBlockState());
            put(level, box, k, 11, 0, Blocks.WHITE_WOOL.defaultBlockState());
            put(level, box, k, 10, 0, Blocks.BLUE_WOOL.defaultBlockState());
        }

        // Garrison.
        spawn(level, box, ThievesTides.NAVY_OFFICER.get(), 0, 1, 0, 5);
        spawn(level, box, ThievesTides.MARINE.get(), -4, 1, 4, R);
        spawn(level, box, ThievesTides.NAVY_SWORDSMAN.get(), 4, 1, -4, R);
        spawn(level, box, ThievesTides.MARINE.get(), 4, 1, 4, R);
        spawn(level, box, ThievesTides.NAVY_SWORDSMAN.get(), -4, 1, -4, R);
    }

    private void cannon(WorldGenLevel level, BoundingBox box, int dx, int dz, Direction facing) {
        BlockPos pos = base.offset(dx, 1, dz);
        if (!box.isInside(pos)) return;
        level.setBlock(pos, ThievesTides.CANNON.get().defaultBlockState().setValue(PirateCannonBlock.FACING, facing), 2);
        BlockPos foot = pos.relative(facing.getOpposite());
        if (box.isInside(foot)) level.setBlock(foot, ThievesTides.CANNON.get().defaultBlockState().setValue(PirateCannonBlock.FACING, facing)
                .setValue(PirateCannonBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT), 2);
        if (level.getBlockEntity(pos) instanceof PirateCannonBlockEntity cannon) cannon.setCrew(PirateCannonBlockEntity.Crew.NAVY);
    }

    private void spawn(WorldGenLevel level, BoundingBox box, EntityType<? extends PathfinderMob> type, int dx, int dy, int dz, int radius) {
        BlockPos pos = base.offset(dx, dy, dz);
        if (!box.isInside(pos)) return;
        Mob mob = type.create(level.getLevel());
        if (mob == null) return;
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null, null);
        mob.setPersistenceRequired();
        if (mob instanceof PathfinderMob pm) pm.restrictTo(base.offset(0, 1, 0), radius);
        if (mob instanceof dev.thievestides.entity.NavyOfficerEntity) mob.getPersistentData().putLong(dev.thievestides.fort.Forts.FORT_KEY, base.asLong());
        level.addFreshEntityWithPassengers(mob);
    }
}
