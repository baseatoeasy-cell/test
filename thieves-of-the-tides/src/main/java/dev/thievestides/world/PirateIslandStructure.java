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

/** A pirate island, generated in the open ocean only (water deep enough all around). */
public class PirateIslandStructure extends Structure {
    public static final Codec<PirateIslandStructure> CODEC = simpleCodec(PirateIslandStructure::new);

    public PirateIslandStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos chunk = ctx.chunkPos();
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        ChunkGenerator gen = ctx.chunkGenerator();
        int sea = gen.getSeaLevel();
        // open sea all round the island and its bay (the plan reaches some 34 blocks from the centre)
        for (int[] o : new int[][]{{0, 0}, {32, 0}, {-32, 0}, {0, 32}, {0, -32}, {24, 24}, {-24, -24}, {24, -24}, {-24, 24}, {16, 0}, {-16, 0}, {0, 16}, {0, -16}}) {
            int floor = gen.getFirstOccupiedHeight(x + o[0], z + o[1], Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
            if (floor > sea - 4 || floor < sea - 45) return Optional.empty();
        }
        BlockPos center = new BlockPos(x, sea, z);
        long seed = ctx.random().nextLong();
        return Optional.of(new GenerationStub(center, builder -> builder.addPiece(new PirateIslandPiece(seed, center))));
    }

    @Override
    public StructureType<?> type() {
        return ThievesTides.ISLAND_TYPE.get();
    }
}
