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

/**
 * The Admiral's base (Alexandre's Navy fortress, 04/12): as rare as Tortuga and as far out, in the open ocean only (the
 * sea floor deep enough all under its 150 blocks) with no land for 200 blocks around it. Never near a Tortuga
 * (structure_set: exclusion zone).
 */
public class NavyBaseStructure extends Structure {
    public static final Codec<NavyBaseStructure> CODEC = simpleCodec(NavyBaseStructure::new);

    public NavyBaseStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos chunk = ctx.chunkPos();
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        ChunkGenerator gen = ctx.chunkGenerator();
        int sea = gen.getSeaLevel();
        // under the fortress: open sea, deep enough for its prison (dug into the rock it brings) but not an abyss
        for (int r : new int[]{0, 40, 80}) {
            int n = r == 0 ? 1 : 8;
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                int fx = x + (int) Math.round(Math.cos(a) * r), fz = z + (int) Math.round(Math.sin(a) * r);
                int floor = gen.getFirstOccupiedHeight(fx, fz, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
                if (floor > sea - 8 || floor < sea - 60) return Optional.empty();
            }
        }
        // 200 blocks of sea from its shores (about 80 from its middle): no island, no coast
        for (int r : new int[]{130, 170, 210, 250, 290}) {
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
        return Optional.of(new GenerationStub(center, builder -> builder.addPiece(new NavyBasePiece(center, rot))));
    }

    @Override
    public StructureType<?> type() {
        return ThievesTides.NAVY_BASE_TYPE.get();
    }
}
