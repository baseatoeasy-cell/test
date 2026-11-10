package dev.linkedcrafting.menu;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Vanilla result slot, plus: after the ingredients are consumed, the emptied grid slots are refilled
 * from the connected storage. Because the result is recomputed, shift-clicking keeps crafting.
 */
public class LinkedResultSlot extends ResultSlot {

    private final LinkedCraftingMenu menu;
    private final CraftingContainer grid;

    public LinkedResultSlot(LinkedCraftingMenu menu, Player player, CraftingContainer grid, Container result, int index, int x, int y) {
        super(player, grid, result, index, x, y);
        this.menu = menu;
        this.grid = grid;
    }

    @Override
    public void onTake(Player player, ItemStack stack) {
        ItemStack[] before = new ItemStack[grid.getContainerSize()];
        for (int i = 0; i < before.length; i++) {
            before[i] = grid.getItem(i).copy();
        }
        super.onTake(player, stack);
        if (!player.level().isClientSide) {
            menu.refillGrid(before);
        }
    }
}
