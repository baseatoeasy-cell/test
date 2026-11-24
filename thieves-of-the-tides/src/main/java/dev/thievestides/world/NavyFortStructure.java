package dev.thievestides.world;

import com.mojang.serialization.Codec;
import dev.thievestides.ThievesTides;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/** A small Navy fort on a beach, close to the water. Home of a Navy officer (quests) and marines. */
public class NavyFortStructure extends Structure {
    public static final Codec<NavyFortStructure> CODEC = simpleCodec(NavyFortStructure::new);

    public NavyFortStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos chunk = ctx.chunkPos();
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        ChunkGenerator gen = ctx.chunkGenerator();
        int sea = gen.getSeaLevel();
        int h = gen.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
        if (h < sea || h > sea + 4) return Optional.empty();
        for (int[] o : new int[][]{{6, 6}, {-6, 6}, {6, -6}, {-6, -6}}) {
            int t = gen.getFirstOccupiedHeight(x + o[0], z + o[1], Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
            if (Math.abs(t - h) > 3) return Optional.empty();
        }
        // There must be sea close by.
        boolean water = false;
        for (int[] o : new int[][]{{20, 0}, {-20, 0}, {0, 20}, {0, -20}, {16, 16}, {-16, -16}, {16, -16}, {-16, 16}}) {
            int t = gen.getFirstOccupiedHeight(x + o[0], z + o[1], Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
            if (t < sea - 2) {
                water = true;
                break;
            }
        }
        if (!water) return Optional.empty();
        // the guns face the sea: the plan's north turned towards the lowest sea floor (N, E, S, W = turns 0..3)
        int[][] dirs = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        int rot = 0, lowest = Integer.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            int sum = 0;
            for (int d = 14; d <= 30; d += 8) {
                sum += gen.getFirstOccupiedHeight(x + dirs[i][0] * d, z + dirs[i][1] * d, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
            }
            if (sum < lowest) {
                lowest = sum;
                rot = i;
            }
        }
        // the sea front needs open water: close to the walls, and deep enough a little further out for ships to come
        // (raids, sieges): otherwise the fort is not built here
        int[] d0 = dirs[rot];
        int[] side = {-d0[1], d0[0]};
        for (int d = 18; d <= 30; d += 6) {
            if (gen.getFirstOccupiedHeight(x + d0[0] * d, z + d0[1] * d, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState()) >= sea - 1) {
                return Optional.empty();
            }
        }
        for (int d = 50; d <= 90; d += 20) {
            for (int s = -24; s <= 24; s += 24) {
                int t = gen.getFirstOccupiedHeight(x + d0[0] * d + side[0] * s, z + d0[1] * d + side[1] * s, Heightmap.Types.OCEAN_FLOOR_WG,
                        ctx.heightAccessor(), ctx.randomState());
                if (t >= sea - 4) return Optional.empty();
            }
        }
        BlockPos base = new BlockPos(x, h, z);
        int turn = rot;
        return Optional.of(new GenerationStub(base, builder -> builder.addPiece(new NavyFortPiece(base, turn))));
    }

    @Override
    public StructureType<?> type() {
        return ThievesTides.FORT_TYPE.get();
    }
}
