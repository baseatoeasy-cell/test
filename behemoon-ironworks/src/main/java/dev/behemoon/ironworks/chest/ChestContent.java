package dev.behemoon.ironworks.chest;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;
import net.p3pp3rf1y.sophisticatedcore.util.WorldHelper;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageWrapper;

/** What a chest holds, when it is moved as one: out of the world with the half that is broken, back into it if nothing was broken after all. */
public final class ChestContent {

    private ChestContent() {
    }

    /** The half that holds everything. */
    public static ChestBlockEntity main(ChestBlockEntity half) {
        ChestBlockEntity main = half.getMainChestBlockEntity();
        return main == null ? half : main;
    }

    public static boolean isEmpty(ChestBlockEntity chest) {
        return InventoryHelper.isEmpty(chest.getStorageWrapper().getInventoryHandler()) && InventoryHelper.isEmpty(chest.getStorageWrapper().getUpgradeHandler());
    }

    static void copyExtras(ChestBlockEntity from, ChestBlockEntity to) {
        if (from != to) {
            ChestPowers.copy(from, to);
            if (from.hasCustomName()) {
                to.setCustomName(from.getCustomName());
            }
        }
    }

    private static void move(ChestBlockEntity from, ChestBlockEntity to) {
        to.getStorageWrapper().load(from.getStorageWrapper().save(new CompoundTag()));
        CompoundTag nothing = new CompoundTag();
        nothing.put(StorageWrapper.CONTENTS_TAG, new CompoundTag());
        from.getStorageWrapper().load(nothing);
    }

    /** Everything goes with this half, which is about to become an item. @return false when there is nothing to keep */
    static boolean take(ChestBlockEntity half) {
        ChestBlockEntity main = main(half);
        if (half.isPacked()) {
            return true;
        }
        if (main.isLinkedStorage() || isEmpty(main)) {
            return false;
        }
        if (main != half) {
            copyExtras(main, half);
            move(main, half);
        }
        half.setPacked(true);
        return true;
    }

    /** The chest was asked what it would drop, and is still there. */
    static void giveBack(ChestBlockEntity half) {
        half.setPacked(false);
        ChestBlockEntity main = main(half);
        if (main != half && !isEmpty(half)) {
            move(half, main);
            WorldHelper.notifyBlockUpdate(main);
        }
        half.setChanged();
        WorldHelper.notifyBlockUpdate(half);
    }

    static void fill(ChestBlockEntity chest, Map<Integer, ItemStack> stacks) {
        InventoryHandler inventory = chest.getStorageWrapper().getInventoryHandler();
        Map<Integer, ItemStack> fitting = new HashMap<>();
        stacks.forEach((slot, stack) -> {
            if (slot >= 0 && slot < inventory.getSlots() && !stack.isEmpty()) {
                fitting.put(slot, stack);
            }
        });
        inventory.setSlotStacks(fitting, fitting.keySet());
    }

    /** What the chests of the version 1.0.0 wrote. */
    static void fillFromFirstVersion(ChestBlockEntity chest, CompoundTag tag) {
        Map<Integer, ItemStack> stacks = new HashMap<>();
        ListTag list = tag.getList("IWItems", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            stacks.put(list.getCompound(i).getInt("IWSlot"), ItemStack.of(list.getCompound(i)));
        }
        fill(chest, stacks);
        ChestPowers.fromFirstVersion(chest, tag);
        if (tag.contains("CustomName", Tag.TAG_STRING)) {
            chest.setCustomName(Component.Serializer.fromJson(tag.getString("CustomName")));
        }
    }
}
