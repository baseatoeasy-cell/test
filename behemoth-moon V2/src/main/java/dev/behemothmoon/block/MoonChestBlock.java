package dev.behemothmoon.block;

import dev.behemothmoon.batir.Partage;
import dev.behemothmoon.registry.MoonSets;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * A chest of one of Behemoon's woods (v2.15.0): the game's chest - single or double, its lid, its 27 or 54 slots -
 * drawn with its wood's textures (textures/entity/chest/&lt;wood&gt;[_left|_right].png, client/MoonChestRenderer).
 * v2.51.0: with Lootr, a chest of the world gives each player his own share and keeps its looks (batir/Partage).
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

    /** (Two halves with loot open one by one: each has its own table.) */
    @Nullable
    @Override
    public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof Entity e && e.partage.actif() && !isChestBlockedAt(level, pos) ? e : super.getMenuProvider(state, level, pos);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level.getBlockEntity(pos) instanceof Entity e) {
            e.partage.casser(player);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    public static class Entity extends ChestBlockEntity {
        final Partage partage = new Partage(this);

        public Entity(BlockPos pos, BlockState state) {
            super(MoonSets.CHEST_ENTITY.get(), pos, state);
        }

        @Override
        public void setLootTable(ResourceLocation table, long seed) {
            partage.table(table, seed);
        }

        @Override
        public void unpackLootTable(@Nullable Player player) {
            if (partage != null) {
                partage.remplir(player, this);
            }
        }

        @Override
        protected boolean tryLoadLootTable(CompoundTag tag) {
            return partage.lire(tag);
        }

        @Override
        protected boolean trySaveLootTable(CompoundTag tag) {
            return partage.ecrire(tag);
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
            return partage.actif() ? ChestMenu.threeRows(id, inventory, partage.part(inventory.player)) : super.createMenu(id, inventory);
        }
    }
}
