package dev.behemothmoon.block;

import dev.behemothmoon.registry.MoonSets;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A chest of one of Behemoon's woods (v2.15.0): the game's chest - single or double, its lid, its 27 or 54 slots -
 * drawn with its wood's textures (textures/entity/chest/&lt;wood&gt;[_left|_right].png, client/MoonChestRenderer).
 */
public class MoonChestBlock extends ChestBlock {

    public final int wood;

    public MoonChestBlock(Properties properties, int wood) {
        super(properties, () -> MoonSets.CHEST_ENTITY.get());
        this.wood = wood;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    public static class Entity extends ChestBlockEntity {
        public Entity(BlockPos pos, BlockState state) {
            super(MoonSets.CHEST_ENTITY.get(), pos, state);
        }
    }
}
