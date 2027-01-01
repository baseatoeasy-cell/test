package dev.behemoon.ironworks.chest;

import dev.behemoon.ironworks.Ironworks;
import dev.behemoon.ironworks.Tier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** All the slots of a chest, twelve a row. The screen shows a part of them and moves them about: here their place means nothing. */
public class ChestMenu extends AbstractContainerMenu {

    public static final int MAGNET = 0;
    public static final int REFILL = 1;
    public static final int SORT = 2;

    public final Tier tier;
    public final boolean remote;
    private final Container container;
    private final ContainerData switches;

    /** On the player's side. */
    public ChestMenu(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory, data.readEnum(Tier.class), data.readBoolean());
    }

    private ChestMenu(int id, Inventory inventory, Tier tier, boolean remote) {
        this(id, inventory, new SimpleContainer(tier.slots), tier, remote, new SimpleContainerData(2));
    }

    public ChestMenu(int id, Inventory inventory, Container container, Tier tier, boolean remote, ContainerData switches) {
        super(Ironworks.CHEST_MENU.get(), id);
        this.container = container;
        this.tier = tier;
        this.remote = remote;
        this.switches = switches;
        if (!remote) {
            container.startOpen(inventory.player);
        }
        for (int i = 0; i < tier.slots; i++) {
            addSlot(new ChestSlot(container, i, 8 + i % Tier.COLUMNS * 18, 21 + i / Tier.COLUMNS * 18));
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, 35 + column * 18, 0));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 35 + column * 18, 0));
        }
        addDataSlots(switches);
    }

    public Container container() {
        return container;
    }

    public boolean isOn(int button) {
        return switches.get(button) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button == SORT && container instanceof ChestEntity chest) {
            chest.sort();
            return true;
        }
        if (button == MAGNET && tier.has(Tier.LUNAR_SILVER) || button == REFILL && tier.has(Tier.SANGUINITE)) {
            switches.set(button, isOn(button) ? 0 : 1);
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return remote && container instanceof ChestEntity chest ? chest.isStillThere() && player.isAlive() : container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < tier.slots ? !moveItemStackTo(stack, tier.slots, slots.size(), true) : !moveItemStackTo(stack, 0, tier.slots, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!remote) {
            container.stopOpen(player);
        }
    }

    /** A slot of the chest: the screen hides it when it is scrolled out of sight, or when it is not what is searched for. */
    public static class ChestSlot extends Slot {

        public boolean shown = true;

        public ChestSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean isActive() {
            return shown;
        }
    }
}
