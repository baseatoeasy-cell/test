package dev.behemothmoon.alliances.aura;

import de.ellpeck.naturesaura.api.aura.chunk.IAuraChunk;
import dev.behemothmoon.registry.BehemoonBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** v2.49.0 - the jade trees breathe out aura (Nature's Aura). Loaded only when it is there. */
public final class AuraDuJade {

    /** What a leaf gives, what a tree that grows gives; the air never gets thicker than this around them (an ordinary place holds a million). */
    public static final int FEUILLE = 4_000, ARBRE = 150_000, PLEIN = 2_000_000;

    private AuraDuJade() {
    }

    public static boolean feuille(BlockState s) {
        return s.is(BehemoonBlocks.JADE_LEAVES.get()) || s.is(BehemoonBlocks.JADE_BLOSSOM_LEAVES.get());
    }

    public static int autour(ServerLevel w, BlockPos at) {
        return IAuraChunk.getAuraInArea(w, at, 24);
    }

    /** One leaf breathes. */
    public static boolean souffle(ServerLevel w, BlockPos at, int combien) {
        if (autour(w, at) >= PLEIN) {
            return false;
        }
        BlockPos q = IAuraChunk.getLowestSpot(w, at, 20, at);
        IAuraChunk.getAuraChunk(w, q).storeAura(q, combien);
        if (w.random.nextInt(3) == 0) {
            w.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + 0.5, at.getY() - 0.2, at.getZ() + 0.5, 2, 0.3, 0.2, 0.3, 0);
        }
        return true;
    }
}
