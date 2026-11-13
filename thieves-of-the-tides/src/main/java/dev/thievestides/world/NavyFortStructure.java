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
        BlockPos base = new BlockPos(x, h, z);
        return Optional.of(new GenerationStub(base, builder -> builder.addPiece(new NavyFortPiece(base))));
    }

    @Override
    public StructureType<?> type() {
        return ThievesTides.FORT_TYPE.get();
    }
}
