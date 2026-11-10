package dev.sentinelles.turret;

import dev.sentinelles.item.UpgradeItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.items.ItemStackHandler;

/** Slots 0-3: ammunition / fuel. Slots 4-7: upgrade modules (one per slot). Slots 8-9: furnace fuel. */
public class TurretInventory extends ItemStackHandler {

    public static final int AMMO_SLOTS = 4;
    public static final int UPGRADE_SLOTS = 4;
    public static final int FUEL_SLOTS = 2;
    public static final int FIRST_UPGRADE = AMMO_SLOTS;
    public static final int FIRST_FUEL = AMMO_SLOTS + UPGRADE_SLOTS;
    public static final int SIZE = AMMO_SLOTS + UPGRADE_SLOTS + FUEL_SLOTS;

    private final TurretType type;
    private final Runnable onChange;

    public TurretInventory(TurretType type, Runnable onChange) {
        super(SIZE);
        this.type = type;
        this.onChange = onChange;
    }

    public static boolean isFuelSlot(int slot) {
        return slot >= FIRST_FUEL && slot < SIZE;
    }

    public static boolean isUpgradeSlot(int slot) {
        return slot >= FIRST_UPGRADE && slot < FIRST_FUEL;
    }

    /** Furnace fuel of any mod (coal, wood, blaze rods, coke...). */
    public static int burnTime(ItemStack stack) {
        return stack.isEmpty() ? 0 : ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
    }

    public boolean isFuel(ItemStack stack) {
        return type.needsFuel() && burnTime(stack) > 0 && !type.acceptsAmmo(stack);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        if (slot < AMMO_SLOTS) {
            return type.acceptsAmmo(stack);
        }
        if (isUpgradeSlot(slot)) {
            return stack.getItem() instanceof UpgradeItem;
        }
        return isFuel(stack);
    }

    @Override
    public int getSlotLimit(int slot) {
        return isUpgradeSlot(slot) ? 1 : 64;
    }

    @Override
    protected void onContentsChanged(int slot) {
        onChange.run();
    }

    /** Turrets saved by version 1.0 had 8 slots: keep the current size so the fuel slots exist. */
    @Override
    public void deserializeNBT(CompoundTag nbt) {
        CompoundTag copy = nbt.copy();
        copy.putInt("Size", SIZE);
        super.deserializeNBT(copy);
    }

    public int countUpgrades(UpgradeItem.Kind kind) {
        int n = 0;
        for (int i = FIRST_UPGRADE; i < FIRST_FUEL; i++) {
            if (getStackInSlot(i).getItem() instanceof UpgradeItem upgrade && upgrade.kind() == kind) {
                n++;
            }
        }
        return n;
    }

    public int countAmmo() {
        int n = 0;
        for (int i = 0; i < AMMO_SLOTS; i++) {
            n += getStackInSlot(i).getCount();
        }
        return n;
    }

    public int countFuel() {
        int n = 0;
        for (int i = FIRST_FUEL; i < SIZE; i++) {
            n += getStackInSlot(i).getCount();
        }
        return n;
    }

    /** First ammo stack (without removing it), or empty. */
    public ItemStack peekAmmo() {
        for (int i = 0; i < AMMO_SLOTS; i++) {
            ItemStack stack = getStackInSlot(i);
            if (!stack.isEmpty()) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Removes up to {@code amount} ammo items, starting with the first slot. Returns how many were removed. */
    public int consumeAmmo(int amount) {
        int left = amount;
        for (int i = 0; i < AMMO_SLOTS && left > 0; i++) {
            ItemStack taken = extractItem(i, left, false);
            left -= taken.getCount();
        }
        return amount - left;
    }

    /**
     * Burns one fuel item and returns its burn time (0 if there is none). Containers stay behind
     * (a lava bucket leaves an empty bucket in the slot).
     */
    public int burnOneFuel() {
        for (int i = FIRST_FUEL; i < SIZE; i++) {
            ItemStack stack = getStackInSlot(i);
            int time = burnTime(stack);
            if (time <= 0) {
                continue;
            }
            ItemStack remainder = stack.getCraftingRemainingItem();
            if (stack.getCount() == 1 && !remainder.isEmpty()) {
                setStackInSlot(i, remainder.copy());
            } else {
                ItemStack rest = stack.copy();
                rest.shrink(1);
                setStackInSlot(i, rest);
            }
            return time;
        }
        return 0;
    }
}
