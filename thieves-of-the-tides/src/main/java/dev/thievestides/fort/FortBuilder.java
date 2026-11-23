package dev.thievestides.fort;

import dev.thievestides.ThievesTides;
import dev.thievestides.block.PirateCannonBlock;
import dev.thievestides.block.PirateCannonBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Builds on a Navy fort at runtime (same layout as {@link dev.thievestides.world.NavyFortPiece}): taller and stronger
 * battlements, more cannons, repairs after a bombardment, and the flag (Navy or pirate).
 */
public final class FortBuilder {
    public static final int R = 7;
    /** Cannon spots: the 4 of the fort, then 2 more per upgrade level. {dx, dz, facing} */
    private static final int[][] GUNS = {
            {0, -R + 1, 2}, {R - 1, 0, 3}, {-R + 1, 0, 1}, {R - 2, R - 1, 0},
            {R - 1, -4, 3}, {-R + 1, -4, 1},
            {R - 1, 4, 3}, {-R + 1, 4, 1},
            {-4, -R + 1, 2}, {4, -R + 1, 2}};
    private static final Direction[] FACING = {Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST};
    private static final int FLAGS = Block.UPDATE_ALL;

    private FortBuilder() {}

    private static boolean gate(int x, int z) {
        return z == R && Math.abs(x) <= 1;
    }

    private static boolean free(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.isAir() || s.liquid() || s.is(Blocks.FIRE) || s.canBeReplaced();
    }

    /** Battlements for a wall level (0 = as built). @param repairOnly only fills what is missing */
    public static void walls(ServerLevel level, BlockPos base, int lvl, boolean repairOnly) {
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) != R || gate(x, z)) continue;
                boolean corner = Math.abs(x) == R && Math.abs(z) == R;
                BlockState[] column = column(lvl, corner);
                for (int y = 1; y <= 4; y++) {
                    BlockPos p = base.offset(x, y, z);
                    BlockState want = y - 1 < column.length ? column[y - 1] : Blocks.AIR.defaultBlockState();
                    if (repairOnly) {
                        if (!want.isAir() && free(level, p)) level.setBlock(p, want, FLAGS);
                    } else if (!level.getBlockState(p).equals(want)) {
                        level.setBlock(p, want, FLAGS);
                    }
                }
            }
        }
    }

    private static BlockState[] column(int lvl, boolean corner) {
        BlockState lantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false);
        return switch (lvl) {
            case 0 -> corner ? new BlockState[]{Blocks.STONE_BRICKS.defaultBlockState(), lantern}
                    : new BlockState[]{Blocks.STONE_BRICK_WALL.defaultBlockState()};
            case 1 -> corner ? new BlockState[]{Blocks.STONE_BRICKS.defaultBlockState(), Blocks.STONE_BRICKS.defaultBlockState(), lantern}
                    : new BlockState[]{Blocks.STONE_BRICKS.defaultBlockState(), Blocks.STONE_BRICK_WALL.defaultBlockState()};
            case 2 -> corner ? new BlockState[]{Blocks.DEEPSLATE_TILES.defaultBlockState(), Blocks.DEEPSLATE_TILES.defaultBlockState(),
                    Blocks.DEEPSLATE_TILES.defaultBlockState(), lantern}
                    : new BlockState[]{Blocks.DEEPSLATE_TILES.defaultBlockState(), Blocks.DEEPSLATE_TILES.defaultBlockState(), Blocks.DEEPSLATE_TILE_WALL.defaultBlockState()};
            default -> corner ? new BlockState[]{Blocks.OBSIDIAN.defaultBlockState(), Blocks.OBSIDIAN.defaultBlockState(),
                    Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), lantern}
                    : new BlockState[]{Blocks.OBSIDIAN.defaultBlockState(), Blocks.OBSIDIAN.defaultBlockState(), Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState()};
        };
    }

    /** Everything that a bombardment or a fight may have knocked down: floor, battlements, tower, door, guns, flag. */
    public static void repair(ServerLevel level, FortData.Fort f) {
        BlockPos base = f.base;
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                BlockPos p = base.offset(x, 0, z);
                if (free(level, p)) level.setBlock(p, Math.max(Math.abs(x), Math.abs(z)) == R ? Blocks.STONE_BRICKS.defaultBlockState()
                        : Blocks.POLISHED_ANDESITE.defaultBlockState(), FLAGS);
            }
        }
        walls(level, base, f.walls, true);
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                boolean edge = Math.abs(x) == 2 || Math.abs(z) == 2;
                for (int y = 1; y <= 5; y++) {
                    if (!edge || (x == 0 && z == 2 && y <= 2)) continue;         // the door
                    BlockPos p = base.offset(x, y, z);
                    boolean window = y == 3 && (x == 0 || z == 0);
                    if (free(level, p)) level.setBlock(p, window ? Blocks.GLASS_PANE.defaultBlockState()
                            : y == 5 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState(), FLAGS);
                }
                BlockPos roof = base.offset(x, 6, z);
                if (free(level, roof)) level.setBlock(roof, edge ? Blocks.STONE_BRICK_SLAB.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState(), FLAGS);
            }
        }
        BlockPos door = base.offset(0, 1, 2);
        if (free(level, door) && free(level, door.above())) {
            BlockState d = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
            level.setBlock(door, d.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), FLAGS);
            level.setBlock(door.above(), d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), FLAGS);
        }
        cannons(level, f, f.fallen ? PirateCannonBlockEntity.Crew.PIRATE : PirateCannonBlockEntity.Crew.NAVY);
        flag(level, base, f.fallen);
    }

    /** The guns for the cannon level (4 + 2 per level), put back if missing; all manned by the given crew. */
    public static void cannons(ServerLevel level, FortData.Fort f, PirateCannonBlockEntity.Crew crew) {
        int n = Math.min(GUNS.length, 4 + 2 * f.cannons);
        for (int i = 0; i < n; i++) {
            Direction facing = FACING[GUNS[i][2]];
            BlockPos head = f.base.offset(GUNS[i][0], 1, GUNS[i][1]);
            BlockPos foot = head.relative(facing.getOpposite());
            if (!level.getBlockState(head).is(ThievesTides.CANNON.get()) && free(level, head) && free(level, foot)) {
                BlockState gun = ThievesTides.CANNON.get().defaultBlockState().setValue(PirateCannonBlock.FACING, facing);
                level.setBlock(head, gun, FLAGS);
                level.setBlock(foot, gun.setValue(PirateCannonBlock.PART, BedPart.FOOT), FLAGS);
            }
            if (level.getBlockEntity(head) instanceof PirateCannonBlockEntity cannon) cannon.setCrew(crew);
        }
    }

    public static int cannonCount(FortData.Fort f) {
        return Math.min(GUNS.length, 4 + 2 * f.cannons);
    }

    /** The flag on the tower: the Navy's (blue, white stripe) or the pirates' (black with a white skull). */
    public static void flag(ServerLevel level, BlockPos base, boolean pirate) {
        for (int y = 7; y <= 12; y++) {
            BlockPos p = base.offset(0, y, 0);
            if (free(level, p)) level.setBlock(p, Blocks.OAK_FENCE.defaultBlockState(), FLAGS);
        }
        for (int k = 1; k <= 3; k++) {
            for (int y = 10; y <= 12; y++) {
                BlockState wool = pirate ? (k == 2 && y == 11 ? Blocks.WHITE_WOOL : Blocks.BLACK_WOOL).defaultBlockState()
                        : (y == 11 ? Blocks.WHITE_WOOL : Blocks.BLUE_WOOL).defaultBlockState();
                BlockPos p = base.offset(k, y, 0);
                BlockState now = level.getBlockState(p);
                if (free(level, p) || now.is(net.minecraft.tags.BlockTags.WOOL)) level.setBlock(p, wool, FLAGS);
            }
        }
    }

    /** True if this looks like a fort built by the structure (officer's lectern and the tower around base). */
    public static boolean looksLikeFort(ServerLevel level, BlockPos base) {
        return level.getBlockState(base.offset(0, 1, -1)).is(Blocks.LECTERN) || level.getBlockState(base.offset(0, 5, 2)).is(Blocks.STONE_BRICKS)
                || level.getBlockState(base.offset(2, 5, 0)).is(Blocks.STONE_BRICKS);
    }
}
