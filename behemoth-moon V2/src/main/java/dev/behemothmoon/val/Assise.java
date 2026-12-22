package dev.behemothmoon.val;

import net.minecraft.world.level.block.state.BlockState;

/** v2.35.0 - a block one sits on ({@link ValSeat}): the seat's height in the block, or a negative number for none here. */
public interface Assise {
    double siege(BlockState state);
}
