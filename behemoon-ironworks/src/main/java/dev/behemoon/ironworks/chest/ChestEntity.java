package dev.behemoon.ironworks.chest;

import dev.behemoon.ironworks.IWConfig;
import dev.behemoon.ironworks.Ironworks;
import dev.behemoon.ironworks.Tier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.world.ForgeChunkManager;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** What the chests hold, and their powers. */
public class ChestEntity extends BaseContainerBlockEntity implements LidBlockEntity {

    /** What the Selenite Chest must leave as it is, though it is a tool, a weapon or an armor. */
    public static final TagKey<Item> NOT_REPAIRED = ItemTags.create(Ironworks.id("not_repaired"));

    public final Tier tier;
    private NonNullList<ItemStack> items;
    private boolean magnet = true;
    private boolean refill = true;
    @Nullable
    private UUID owner;
    private int age;

    private final ChestLidController lid = new ChestLidController();
    private final ContainerOpenersCounter openers = new ContainerOpenersCounter() {
        @Override
        protected void onOpen(Level level, BlockPos pos, BlockState state) {
            sound(level, pos, true);
        }

        @Override
        protected void onClose(Level level, BlockPos pos, BlockState state) {
            sound(level, pos, false);
        }

        @Override
        protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int before, int now) {
            level.blockEvent(pos, state.getBlock(), 1, now);
        }

        @Override
        protected boolean isOwnContainer(Player player) {
            return player.containerMenu instanceof ChestMenu menu && menu.container() == ChestEntity.this && !menu.remote;
        }
    };

    /** The two switches, for the screen. */
    public final ContainerData switches = new ContainerData() {
        @Override
        public int get(int index) {
            return (index == 0 ? magnet : refill) ? 1 : 0;
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) {
                magnet = value != 0;
            } else {
                refill = value != 0;
            }
            setChanged();
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public ChestEntity(BlockPos pos, BlockState state) {
        super(Ironworks.CHEST_ENTITY.get(), pos, state);
        this.tier = Tier.of(state);
        this.items = NonNullList.withSize(tier.slots, ItemStack.EMPTY);
    }

    public static ParticleOptions particle(Tier tier) {
        return switch (tier) {
            case ENDERITE -> ParticleTypes.REVERSE_PORTAL;
            case LUNAR_SILVER -> ParticleTypes.END_ROD;
            case SANGUINITE -> ParticleTypes.CRIMSON_SPORE;
            case SELENITE -> ParticleTypes.GLOW;
            case HELIORITE -> ParticleTypes.WAX_ON;
        };
    }

    // ---- opening

    /** @param remote opened from afar with an Ender Link: the lid does not move, and the distance does not matter */
    public void open(ServerPlayer player, boolean remote) {
        if (!canOpen(player)) {
            return;
        }
        NetworkHooks.openScreen(player, new SimpleMenuProvider((id, inventory, p) -> new ChestMenu(id, inventory, this, tier, remote, switches), getDisplayName()),
                data -> {
                    data.writeEnum(tier);
                    data.writeBoolean(remote);
                });
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new ChestMenu(id, inventory, this, tier, false, switches);
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    public boolean isStillThere() {
        return !isRemoved() && level != null && level.isLoaded(worldPosition) && level.getBlockEntity(worldPosition) == this;
    }

    @Override
    public void startOpen(Player player) {
        if (!remove && !player.isSpectator()) {
            openers.incrementOpeners(player, level, worldPosition, getBlockState());
        }
    }

    @Override
    public void stopOpen(Player player) {
        if (!remove && !player.isSpectator()) {
            openers.decrementOpeners(player, level, worldPosition, getBlockState());
        }
    }

    public void recheckOpen() {
        if (!remove) {
            openers.recheckOpeners(level, worldPosition, getBlockState());
        }
    }

    private static void sound(Level level, BlockPos pos, boolean open) {
        level.playSound(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, open ? SoundEvents.CHEST_OPEN : SoundEvents.CHEST_CLOSE,
                SoundSource.BLOCKS, 0.5F, level.random.nextFloat() * 0.1F + 0.9F);
    }

    @Override
    public boolean triggerEvent(int id, int value) {
        if (id == 1) {
            lid.shouldBeOpen(value > 0);
            return true;
        }
        return super.triggerEvent(id, value);
    }

    @Override
    public float getOpenNess(float partialTick) {
        return lid.getOpenness(partialTick);
    }

    public static void lid(Level level, BlockPos pos, BlockState state, ChestEntity chest) {
        chest.lid.tickLid();
    }

    // ---- the powers

    public static void work(Level level, BlockPos pos, BlockState state, ChestEntity chest) {
        chest.age++;
        if (chest.age % 10 == 0 && chest.magnet && chest.tier.has(Tier.LUNAR_SILVER) && IWConfig.MAGNET_RADIUS.get() > 0) {
            chest.draw((ServerLevel) level, pos);
        }
        if (chest.age % 10 == 5 && chest.refill && chest.owner != null && chest.tier.has(Tier.SANGUINITE)) {
            chest.refillOwner(level, pos);
        }
        if (chest.age % 20 == 7 && chest.tier.has(Tier.SELENITE) && IWConfig.REPAIR.get() > 0.0D) {
            chest.repair();
        }
    }

    /** Lunar Silver: the items dropped around it come in. */
    private void draw(ServerLevel level, BlockPos pos) {
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(IWConfig.MAGNET_RADIUS.get()),
                e -> e.isAlive() && !e.hasPickUpDelay() && !e.getPersistentData().contains("PreventRemoteMovement"))) {
            ItemStack stack = item.getItem();
            int before = stack.getCount();
            ItemStack rest = insert(stack.copy());
            if (rest.getCount() == before) {
                continue;
            }
            level.sendParticles(particle(tier), item.getX(), item.getY() + 0.25D, item.getZ(), 4, 0.1D, 0.1D, 0.1D, 0.02D);
            level.sendParticles(particle(tier), pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 2, 0.2D, 0.05D, 0.2D, 0.02D);
            if (rest.isEmpty()) {
                item.discard();
            } else {
                item.setItem(rest);
            }
        }
    }

    /** Sanguinite: the stacks in the hands and the hotbar of its owner stay full, while it has some more of them. */
    private void refillOwner(Level level, BlockPos pos) {
        int radius = IWConfig.REFILL_RADIUS.get();
        Player player = radius <= 0 ? null : level.getPlayerByUUID(owner);
        if (player == null || player.isSpectator() || player.containerMenu != player.inventoryMenu
                || player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > radius * radius) {
            return;
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i <= Inventory.getSelectionSize(); i++) {
            ItemStack stack = inventory.getItem(i < Inventory.getSelectionSize() ? i : Inventory.SLOT_OFFHAND);
            int missing = stack.getMaxStackSize() - stack.getCount();
            if (!stack.isEmpty() && stack.isStackable() && missing > 0) {
                stack.grow(take(stack, missing));
            }
        }
    }

    private int take(ItemStack like, int count) {
        int taken = 0;
        for (int i = items.size() - 1; i >= 0 && taken < count; i--) {
            ItemStack stack = items.get(i);
            if (!stack.isEmpty() && ItemStack.isSameItemSameTags(stack, like)) {
                taken += removeItem(i, count - taken).getCount();
            }
        }
        return taken;
    }

    /** Selenite: the tools, the weapons and the armors it holds mend. */
    private void repair() {
        boolean changed = false;
        for (ItemStack stack : items) {
            if (stack.isDamaged() && canRepair(stack)) {
                stack.setDamageValue(Math.max(0, stack.getDamageValue() - Math.max(1, (int) (stack.getMaxDamage() * IWConfig.REPAIR.get()))));
                changed = true;
            }
        }
        if (changed) {
            setChanged();
        }
    }

    /** Only true tools, weapons and armors: an item whose uses are counted by its durability keeps its count. */
    public static boolean canRepair(ItemStack stack) {
        Item item = stack.getItem();
        return !stack.is(NOT_REPAIRED) && (item instanceof TieredItem || item instanceof ArmorItem || item instanceof ProjectileWeaponItem || item instanceof ShieldItem
                || item instanceof TridentItem || item instanceof ElytraItem || item instanceof FishingRodItem || item instanceof ShearsItem || item instanceof FlintAndSteelItem);
    }

    /** Heliorite: its chunk stays loaded, so that it can be opened (and filled) from anywhere. */
    public static void keepLoaded(ServerLevel level, BlockPos pos, boolean keep) {
        ForgeChunkManager.forceChunk(level, Ironworks.MODID, pos, pos.getX() >> 4, pos.getZ() >> 4, keep, false);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server && tier.has(Tier.HELIORITE) && IWConfig.HELIORITE_KEEPS_LOADED.get()) {
            BlockPos pos = worldPosition;
            server.getServer().tell(new net.minecraft.server.TickTask(server.getServer().getTickCount(), () -> {
                if (!isRemoved()) {
                    keepLoaded(server, pos, true);
                }
            }));
        }
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    // ---- what it holds

    /** Puts the stack in, first with its like: what does not fit is returned. */
    public ItemStack insert(ItemStack stack) {
        for (int pass = stack.isStackable() ? 0 : 1; pass < 2 && !stack.isEmpty(); pass++) {
            for (int i = 0; i < items.size() && !stack.isEmpty(); i++) {
                ItemStack there = items.get(i);
                if (pass == 0 ? !there.isEmpty() && ItemStack.isSameItemSameTags(there, stack) : there.isEmpty()) {
                    int room = Math.min(getMaxStackSize(), stack.getMaxStackSize()) - there.getCount();
                    int moved = Math.min(room, stack.getCount());
                    if (moved > 0) {
                        if (there.isEmpty()) {
                            items.set(i, stack.split(moved));
                        } else {
                            there.grow(moved);
                            stack.shrink(moved);
                        }
                        setChanged();
                    }
                }
            }
        }
        return stack;
    }

    /** Stacks together what can be, then puts everything in order: by mod, by name. */
    public void sort() {
        List<ItemStack> all = new ArrayList<>();
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                all.add(stack);
            }
        }
        items.replaceAll(s -> ItemStack.EMPTY);
        all.sort(Comparator.comparing((ItemStack s) -> String.valueOf(ForgeRegistries.ITEMS.getKey(s.getItem()))).thenComparing(s -> String.valueOf(s.getTag()))
                .thenComparing(ItemStack::getCount, Comparator.reverseOrder()));
        all.forEach(this::insert);
        setChanged();
    }

    public void copyFrom(Container container) {
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (i < items.size()) {
                items.set(i, container.getItem(i).copy());
            }
        }
        setChanged();
    }

    public void copySettings(ChestEntity other) {
        magnet = other.magnet;
        refill = other.refill;
        owner = other.owner;
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack stack = ContainerHelper.removeItem(items, slot, count);
        if (!stack.isEmpty()) {
            setChanged();
        }
        return stack;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return isStillThere() && Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.replaceAll(s -> ItemStack.EMPTY);
    }

    /** Not the game's own way: it counts the slots on one byte, and there are more than 256 of them here. */
    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (int i = 0; i < items.size(); i++) {
            if (!items.get(i).isEmpty()) {
                CompoundTag item = new CompoundTag();
                items.get(i).save(item);
                item.putInt("IWSlot", i);
                list.add(item);
            }
        }
        tag.put("IWItems", list);
        tag.putBoolean("Magnet", magnet);
        tag.putBoolean("Refill", refill);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.replaceAll(s -> ItemStack.EMPTY);
        ListTag list = tag.getList("IWItems", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            int slot = list.getCompound(i).getInt("IWSlot");
            if (slot >= 0 && slot < items.size()) {
                items.set(slot, ItemStack.of(list.getCompound(i)));
            }
        }
        magnet = !tag.contains("Magnet") || tag.getBoolean("Magnet");
        refill = !tag.contains("Refill") || tag.getBoolean("Refill");
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }
}
