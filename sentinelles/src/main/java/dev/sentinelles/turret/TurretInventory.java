package dev.sentinelles.turret;

import dev.sentinelles.item.UpgradeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;

/** Slots 0-3: ammunition / fuel. Slots 4-7: upgrade modules (one per slot). */
public class TurretInventory extends ItemStackHandler {

    public static final int AMMO_SLOTS = 4;
    public static final int UPGRADE_SLOTS = 4;
    public static final int SIZE = AMMO_SLOTS + UPGRADE_SLOTS;

    private final TurretType type;
    private final Runnable onChange;

    public TurretInventory(TurretType type, Runnable onChange) {
        super(SIZE);
        this.type = type;
        this.onChange = onChange;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        if (slot < AMMO_SLOTS) {
            return type.acceptsAmmo(stack);
        }
        return stack.getItem() instanceof UpgradeItem;
    }

    @Override
    public int getSlotLimit(int slot) {
        return slot < AMMO_SLOTS ? 64 : 1;
    }

    @Override
    protected void onContentsChanged(int slot) {
        onChange.run();
    }

    public int countUpgrades(UpgradeItem.Kind kind) {
        int n = 0;
        for (int i = AMMO_SLOTS; i < SIZE; i++) {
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
}
