package dev.behemothmoon.camp;

import dev.behemothmoon.registry.CampFarm;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * v2.30.0 - a regional anvil's own container (ChatGPT's screens): the piece, the second item, the player's inventory at
 * the theme's places. The result is only shown (no slot to take it from): the action puts it in the piece's place. The
 * tab is the client's choice, told to the server (the rename tab refuses a second item); switching tabs keeps the items.
 */
public class AtelierMenu extends AbstractContainerMenu {
    public final RegionAnvil.Kind kind;
    final ContainerLevelAccess access;
    public final SimpleContainer input = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            AtelierMenu.this.slotsChanged(this);
        }
    };
    public int tab;

    public AtelierMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, ContainerLevelAccess.NULL, RegionAnvil.Kind.values()[buf.readByte()]);
    }

    public AtelierMenu(int id, Inventory inv, ContainerLevelAccess access, RegionAnvil.Kind kind) {
        super(CampFarm.ENCLUME_MENU.get(), id);
        this.kind = kind;
        this.access = access;
        this.tab = AnvilWork.defaultTab(kind);
        int[] s = AnvilWork.slots(kind);
        addSlot(new Slot(input, 0, s[0], s[1]) {
            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addSlot(new Slot(input, 1, s[2], s[3]) {
            @Override
            public boolean mayPlace(ItemStack st) {
                return mode() != AnvilWork.Mode.RENAME;
            }
        });
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new Slot(inv, c + r * 9 + 9, 48 + c * 18, 136 + r * 18));
            }
        }
        for (int c = 0; c < 9; c++) {
            addSlot(new Slot(inv, c, 48 + c * 18, 194));
        }
    }

    public AnvilWork.Mode mode() {
        AnvilWork.Mode[] m = AnvilWork.modes(kind);
        return m[Math.max(0, Math.min(m.length - 1, tab))];
    }

    @Override
    public boolean clickMenuButton(Player p, int id) {
        if (id >= 0 && id < AnvilWork.modes(kind).length) {
            tab = id;
            return true;
        }
        return false;
    }

    @Override
    public void slotsChanged(Container c) {
        super.slotsChanged(c);
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack s = slot.getItem();
        ItemStack copy = s.copy();
        if (index < 2) {
            if (!moveItemStackTo(s, 2, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!slots.get(0).hasItem() && (s.isDamageableItem() || s.isEnchantable() || s.getCount() == 1)) {
            if (!moveItemStackTo(s, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (mode() != AnvilWork.Mode.RENAME) {
            if (!moveItemStackTo(s, 1, 2, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        if (s.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        access.execute((level, pos) -> clearContainer(p, input));
    }

    @Override
    public boolean stillValid(Player p) {
        return access.evaluate((level, pos) -> level.getBlockState(pos).getBlock() instanceof RegionAnvil.AnvilBlock
                && p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0, true);
    }
}
