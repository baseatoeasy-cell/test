package dev.thievestides.world;

import com.mojang.serialization.Codec;
import dev.thievestides.ThievesTides;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/** Tortuga: rare, in the open ocean only (deep water all over the island's 230 blocks, and no land for 200 blocks around it). */
public class TortugaStructure extends Structure {
    public static final Codec<TortugaStructure> CODEC = simpleCodec(TortugaStructure::new);

    public TortugaStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos chunk = ctx.chunkPos();
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        ChunkGenerator gen = ctx.chunkGenerator();
        int sea = gen.getSeaLevel();
        for (int r : new int[]{0, 40, 80, 112}) {
            int n = r == 0 ? 1 : 8;
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                int fx = x + (int) Math.round(Math.cos(a) * r), fz = z + (int) Math.round(Math.sin(a) * r);
                int floor = gen.getFirstOccupiedHeight(fx, fz, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
                if (floor > sea - 6 || floor < sea - 60) return Optional.empty();
            }
        }
        // open sea all around: no other island, no coast within 200 blocks of its shores
        for (int r : new int[]{150, 190, 230, 270, 315}) {
            int n = 16 + r / 20;
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * (i + (r % 3) * 0.33) / n;
                int fx = x + (int) Math.round(Math.cos(a) * r), fz = z + (int) Math.round(Math.sin(a) * r);
                int floor = gen.getFirstOccupiedHeight(fx, fz, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
                if (floor > sea - 4) return Optional.empty();
            }
        }
        BlockPos center = new BlockPos(x, sea, z);
        Rotation rot = Rotation.getRandom(ctx.random());
        return Optional.of(new GenerationStub(center, builder -> builder.addPiece(new TortugaPiece(center, rot))));
    }

    @Override
    public StructureType<?> type() {
        return ThievesTides.TORTUGA_TYPE.get();
    }
}
