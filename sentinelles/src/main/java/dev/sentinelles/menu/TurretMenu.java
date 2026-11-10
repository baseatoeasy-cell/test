package dev.sentinelles.menu;

import dev.sentinelles.item.UpgradeItem;
import dev.sentinelles.registry.ModMenus;
import dev.sentinelles.turret.TurretBlock;
import dev.sentinelles.turret.TurretBlockEntity;
import dev.sentinelles.turret.TurretInventory;
import dev.sentinelles.turret.TurretType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;

import javax.annotation.Nullable;

/**
 * Turret menu: 4 ammo / fuel slots, 4 module slots, the player's inventory, and 5 buttons
 * (hostiles, passives, players, priority, redstone) sent through vanilla's clickMenuButton.
 */
public class TurretMenu extends AbstractContainerMenu {

    public static final int AMMO_X = 9;
    public static final int AMMO_Y = 19;
    public static final int UPGRADE_Y = 41;
    public static final int FUEL_Y = 63;
    public static final int INVENTORY_Y = 142;
    public static final int HOTBAR_Y = 200;
    private static final int TURRET_SLOTS = TurretInventory.SIZE;
    private static final int PLAYER_SLOTS = 36;

    private final BlockPos pos;
    private final TurretType type;
    private final TurretInventory inventory;
    private final ContainerData data;
    @Nullable
    private final TurretBlockEntity turret;

    /** Client side: built from the block position sent by the server. */
    public TurretMenu(int windowId, Inventory playerInventory, BlockPos pos) {
        this(windowId, playerInventory, pos, clientType(playerInventory, pos), null);
    }

    /** Server side. */
    public TurretMenu(int windowId, Inventory playerInventory, TurretBlockEntity turret) {
        this(windowId, playerInventory, turret.getBlockPos(), turret.type(), turret);
    }

    private TurretMenu(int windowId, Inventory playerInventory, BlockPos pos, TurretType type, @Nullable TurretBlockEntity turret) {
        super(ModMenus.TURRET.get(), windowId);
        this.pos = pos;
        this.type = type;
        this.turret = turret;
        this.inventory = turret != null ? turret.inventory() : new TurretInventory(type, () -> {
        });
        this.data = turret != null ? turret.data() : new SimpleContainerData(TurretBlockEntity.DATA_COUNT);

        for (int i = 0; i < TurretInventory.AMMO_SLOTS; i++) {
            addSlot(new SlotItemHandler(inventory, i, AMMO_X + i * 18, AMMO_Y) {
                @Override
                public boolean isActive() {
                    return TurretMenu.this.type.usesItems();
                }
            });
        }
        for (int i = 0; i < TurretInventory.UPGRADE_SLOTS; i++) {
            addSlot(new SlotItemHandler(inventory, TurretInventory.AMMO_SLOTS + i, AMMO_X + i * 18, UPGRADE_Y));
        }
        for (int i = 0; i < TurretInventory.FUEL_SLOTS; i++) {
            addSlot(new SlotItemHandler(inventory, TurretInventory.FIRST_FUEL + i, AMMO_X + i * 18, FUEL_Y) {
                @Override
                public boolean isActive() {
                    return TurretMenu.this.type.needsFuel();
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, HOTBAR_Y));
        }
        addDataSlots(data);
    }

    private static TurretType clientType(Inventory playerInventory, BlockPos pos) {
        return playerInventory.player.level().getBlockState(pos).getBlock() instanceof TurretBlock block
                ? block.type() : TurretType.CROSSBOW;
    }

    public TurretType type() {
        return type;
    }

    public BlockPos pos() {
        return pos;
    }

    public int data(int index) {
        return data.get(index);
    }

    public IItemHandler turretInventory() {
        return inventory;
    }

    public int modules(UpgradeItem.Kind kind) {
        return inventory.countUpgrades(kind);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (turret == null || !turret.canAccess(player)) {
            return false;
        }
        turret.handleButton(id);
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        if (turret != null) {
            return !turret.isRemoved() && turret.canAccess(player)
                    && player.distanceToSqr(Vec3.atCenterOf(pos)) <= 64.0;
        }
        return player.distanceToSqr(Vec3.atCenterOf(pos)) <= 64.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < TURRET_SLOTS) {
            if (!moveItemStackTo(stack, TURRET_SLOTS, TURRET_SLOTS + PLAYER_SLOTS, true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.getItem() instanceof UpgradeItem) {
            if (!moveItemStackTo(stack, TurretInventory.FIRST_UPGRADE, TurretInventory.FIRST_FUEL, false)) {
                return ItemStack.EMPTY;
            }
        } else if (type.acceptsAmmo(stack)) {
            if (!moveItemStackTo(stack, 0, TurretInventory.AMMO_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
        } else if (inventory.isFuel(stack)) {
            if (!moveItemStackTo(stack, TurretInventory.FIRST_FUEL, TurretInventory.SIZE, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == copy.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return copy;
    }
}
