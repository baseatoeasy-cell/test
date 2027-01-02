package dev.linkedcrafting.storage;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

import java.util.Arrays;

/** The result slots of a furnace, and nothing else of it. */
final class CookedItems implements IItemHandler {

    private final Container furnace;
    private final int[] results;

    CookedItems(Container furnace, int[] results) {
        this.furnace = furnace;
        this.results = Arrays.stream(results).filter(slot -> slot < furnace.getContainerSize()).toArray();
    }

    @Override
    public int getSlots() {
        return results.length;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return furnace.getItem(results[slot]);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return stack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        ItemStack there = furnace.getItem(results[slot]);
        if (there.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        if (simulate) {
            return there.copyWithCount(Math.min(amount, there.getCount()));
        }
        ItemStack taken = furnace.removeItem(results[slot], amount);
        furnace.setChanged();
        return taken;
    }

    @Override
    public int getSlotLimit(int slot) {
        return furnace.getMaxStackSize();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return false;
    }
}
