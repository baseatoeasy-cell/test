package dev.behemothmoon.creature;

import net.minecraft.core.BlockPos;

/** v2.36.0 - a boss that waits asleep on its vigil stone (block/VeilleBlock) until someone enters its circle. */
public interface Veilleur {
    BlockPos vigil();

    void sleepAt(BlockPos stone);
}
