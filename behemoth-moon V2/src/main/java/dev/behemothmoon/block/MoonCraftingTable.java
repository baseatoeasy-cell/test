package dev.behemothmoon.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A crafting table of one of Behemoon's woods (v2.15.0): the game's crafting grid. The game's menu closes when its
 * block is not the oak crafting table, so this one checks for its own block.
 */
public class MoonCraftingTable extends CraftingTableBlock {

    private static final Component TITLE = Component.translatable("container.crafting");

    public MoonCraftingTable(Properties properties) {
        super(properties);
    }

    @Override
    public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return new SimpleMenuProvider((id, inventory, player) -> new Menu(id, inventory, ContainerLevelAccess.create(level, pos), this), TITLE);
    }

    public static class Menu extends CraftingMenu {

        private final ContainerLevelAccess access;
        private final Block block;

        public Menu(int id, Inventory inventory, ContainerLevelAccess access, Block block) {
            super(id, inventory, access);
            this.access = access;
            this.block = block;
        }

        @Override
        public boolean stillValid(Player player) {
            return stillValid(access, player, block);
        }
    }
}
