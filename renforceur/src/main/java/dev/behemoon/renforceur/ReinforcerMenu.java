package dev.behemoon.renforceur;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ReinforcerMenu extends AbstractContainerMenu {
    public static final int TARGET = 0, FIRST = 1, SECOND = 2;
    private static final int INV_START = 3, HOTBAR_START = 30, INV_END = 39;

    // data, twice (ordinary gear, then Behemoon's): levels, firstId low/high, firstCount, secondId low/high, secondCount
    // (ids are split in two because container data is sent as 16-bit values)
    private final ContainerData data;
    private final ContainerLevelAccess access;
    private final Player player;
    private final Container input = new SimpleContainer(3) {
        @Override
        public void setChanged() {
            super.setChanged();
            ReinforcerMenu.this.slotsChanged(this);
        }
    };

    /** Client side. */
    public ReinforcerMenu(int id, Inventory inv) {
        this(id, inv, ContainerLevelAccess.NULL, new SimpleContainerData(14));
    }

    /** Server side. */
    public ReinforcerMenu(int id, Inventory inv, ContainerLevelAccess access) {
        this(id, inv, access, fromConfig());
    }

    private ReinforcerMenu(int id, Inventory inv, ContainerLevelAccess access, ContainerData data) {
        super(Renforceur.MENU.get(), id);
        checkContainerDataCount(data, 14);
        this.data = data;
        this.access = access;
        this.player = inv.player;

        addSlot(new Slot(input, TARGET, 26, 35) {
            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addSlot(new Slot(input, FIRST, 62, 35));
        addSlot(new Slot(input, SECOND, 80, 35));

        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; ++col) {
            addSlot(new Slot(inv, col, 8 + col * 18, 142));
        }
        addDataSlots(data);
    }

    private static ContainerData fromConfig() {
        SimpleContainerData d = new SimpleContainerData(14);
        for (int k = 0; k < 14; k += 7) {
            Reinforcement.Cost c = RenforceurConfig.cost(k > 0);
            int a = BuiltInRegistries.ITEM.getId(c.first());
            int b = BuiltInRegistries.ITEM.getId(c.second());
            d.set(k, c.levels());
            d.set(k + 1, a & 0xFFFF);
            d.set(k + 2, a >>> 16);
            d.set(k + 3, c.firstCount());
            d.set(k + 4, b & 0xFFFF);
            d.set(k + 5, b >>> 16);
            d.set(k + 6, c.secondCount());
        }
        return d;
    }

    private Item itemFrom(int low, int high, int count) {
        if (count <= 0) return Items.AIR;
        int id = (data.get(low) & 0xFFFF) | ((data.get(high) & 0xFFFF) << 16);
        return BuiltInRegistries.ITEM.byId(id);
    }

    /** The price of what lies in the first slot. */
    public Reinforcement.Cost cost() {
        return cost(Reinforcement.isBehemoth(input.getItem(TARGET)));
    }

    private Reinforcement.Cost cost(boolean behemoon) {
        int k = behemoon ? 7 : 0;
        int firstCount = data.get(k + 3);
        int secondCount = data.get(k + 6);
        return new Reinforcement.Cost(data.get(k),
                itemFrom(k + 1, k + 2, firstCount), firstCount,
                itemFrom(k + 4, k + 5, secondCount), secondCount);
    }

    public Reinforcement.Status status(Player who) {
        return Reinforcement.status(input.getItem(TARGET), input.getItem(FIRST), input.getItem(SECOND), cost(), who);
    }

    @Override
    public boolean clickMenuButton(Player who, int id) {
        if (id != 0) return false;
        Reinforcement.Status status = status(who);
        if (status != Reinforcement.Status.READY) {
            if (status != Reinforcement.Status.EMPTY) {
                who.displayClientMessage(Component.translatable(status.key()).withStyle(ChatFormatting.RED), false);
                access.execute((level, pos) -> level.playSound(null, pos, Renforceur.DENY_SOUND.get(), SoundSource.BLOCKS, 1.0F, 1.0F));
                if (who instanceof ServerPlayer sp) {
                    if (status == Reinforcement.Status.ALREADY) Renforceur.TRIGGER.trigger(sp, "already", 0);
                }
            }
            return false;
        }
        Reinforcement.Cost c = cost();
        ItemStack result = input.getItem(TARGET).copy();
        Reinforcement.setReinforced(result);
        input.setItem(TARGET, result);
        if (c.firstCount() > 0) input.removeItem(FIRST, c.firstCount());
        if (c.secondCount() > 0) input.removeItem(SECOND, c.secondCount());
        if (!who.getAbilities().instabuild && c.levels() > 0) who.giveExperienceLevels(-c.levels());

        access.execute((level, pos) -> {
            level.playSound(null, pos, Renforceur.REINFORCE_SOUND.get(), SoundSource.BLOCKS, 1.5F, 1.0F);
            level.blockEvent(pos, Renforceur.REINFORCER.get(), ReinforcerBlock.EVENT_FLASH, 0);
            if (level instanceof ServerLevel server) {
                double x = pos.getX() + 0.5, y = pos.getY() + 1.4, z = pos.getZ() + 0.5;
                server.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y, z, 80, 0.2, 0.2, 0.2, 0.6);
                server.sendParticles(ParticleTypes.END_ROD, x, y, z, 30, 0.1, 0.1, 0.1, 0.25);
                server.sendParticles(ParticleTypes.REVERSE_PORTAL, x, pos.getY() + 1.0, z, 60, 0.5, 0.1, 0.5, 0.1);
                server.sendParticles(ParticleTypes.FLASH, x, y, z, 1, 0, 0, 0, 0);
            }
        });
        if (who instanceof ServerPlayer sp) {
            CompoundTag data = sp.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
            int total = data.getInt("RenforceurTotal") + 1;
            data.putInt("RenforceurTotal", total);
            sp.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
            Renforceur.TRIGGER.trigger(sp, "success", total);
            if (Reinforcement.isBehemoth(result)) Renforceur.TRIGGER.trigger(sp, "behemoth", 0);
        }
        who.displayClientMessage(Component.translatable("gui.renforceur.done", result.getHoverName()).withStyle(ChatFormatting.GOLD), false);
        broadcastChanges();
        return true;
    }

    @Override
    public void removed(Player who) {
        super.removed(who);
        access.execute((level, pos) -> clearContainer(who, input));
    }

    @Override
    public boolean stillValid(Player who) {
        return stillValid(access, who, Renforceur.REINFORCER.get());
    }

    @Override
    public ItemStack quickMoveStack(Player who, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < INV_START) {
            if (!moveItemStackTo(stack, INV_START, INV_END, true)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            // the price of the item already laid down; without one, either price
            boolean known = slots.get(TARGET).hasItem(), high = known && Reinforcement.isBehemoth(input.getItem(TARGET));
            for (boolean behemoon : known ? new boolean[]{high} : new boolean[]{false, true}) {
                Reinforcement.Cost c = cost(behemoon);
                if (!moved && c.firstCount() > 0 && stack.is(c.first())) moved = moveItemStackTo(stack, FIRST, FIRST + 1, false);
                if (!moved && c.secondCount() > 0 && stack.is(c.second())) moved = moveItemStackTo(stack, SECOND, SECOND + 1, false);
            }
            if (!moved && !slots.get(TARGET).hasItem()) moved = moveItemStackTo(stack, TARGET, TARGET + 1, false);
            if (!moved) {
                moved = index < HOTBAR_START
                        ? moveItemStackTo(stack, HOTBAR_START, INV_END, false)
                        : moveItemStackTo(stack, INV_START, HOTBAR_START, false);
            }
            if (!moved) return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(who, stack);
        return original;
    }
}
