package dev.linkedcrafting.menu;

import dev.linkedcrafting.LinkedConfig;
import dev.linkedcrafting.ModAdvancements;
import dev.linkedcrafting.ModRegistry;
import dev.linkedcrafting.network.ModNetwork;
import dev.linkedcrafting.network.SyncStoragePacket;
import dev.linkedcrafting.storage.ItemKey;
import dev.linkedcrafting.storage.StorageEntry;
import dev.linkedcrafting.storage.StorageNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * A 3x3 crafting menu (same slot layout as the vanilla crafting table, shifted right to make room for the
 * storage panel) connected to a {@link StorageNetwork}.
 */
public class LinkedCraftingMenu extends AbstractContainerMenu {

    public static final int RESULT_SLOT = 0;
    public static final int GRID_START = 1;
    public static final int GRID_END = 10;
    public static final int INV_START = 10;
    public static final int HOTBAR_START = 37;
    public static final int HOTBAR_END = 46;

    /** Width of the storage panel drawn left of the crafting area. Slots are shifted by this much. */
    public static final int PANEL_WIDTH = 120;

    // Storage panel actions (client -> server)
    public static final int ACTION_TAKE_STACK = 0;
    public static final int ACTION_TAKE_HALF = 1;
    public static final int ACTION_TAKE_ONE = 2;
    public static final int ACTION_TAKE_TO_INVENTORY = 3;
    public static final int ACTION_DEPOSIT_CARRIED = 4;
    public static final int ACTION_DEPOSIT_ONE = 5;

    // Buttons (client -> server)
    public static final int BUTTON_CLEAR_GRID = 0;
    public static final int BUTTON_DEPOSIT_INVENTORY = 1;

    /** A packet to the client may not be larger than one megabyte: what does not fit goes in the next one. */
    private static final int MAX_PACKET_BYTES = 400_000;

    private final TransientCraftingContainer craftSlots = new TransientCraftingContainer(this, 3, 3);
    private final ResultContainer resultSlots = new ResultContainer();
    private final ContainerLevelAccess access;
    private final Player player;

    // ---- server side ----
    @Nullable
    private final StorageNetwork network;
    private final Map<ItemKey, Integer> keyIds = new HashMap<>();
    private final List<ItemKey> keysById = new ArrayList<>();
    @Nullable
    private Map<ItemKey, Long> lastSent;
    private int lastSentStorageBlocks = -1;
    private int syncTimer;
    private boolean forceSync = true;
    private boolean suppressGridUpdates;

    // ---- client side ----
    private List<StorageEntry> clientEntries = List.of();
    private int clientStorageBlocks;
    private int clientVersion;
    private final Map<Integer, StorageEntry> clientKnown = new LinkedHashMap<>();

    /** Client constructor (from the open-screen packet). */
    public LinkedCraftingMenu(int containerId, Inventory inventory, FriendlyByteBuf buf) {
        this(containerId, inventory, ContainerLevelAccess.NULL);
        if (buf != null && buf.readableBytes() >= 8) {
            buf.readBlockPos();
        }
    }

    public LinkedCraftingMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
        super(ModRegistry.LINKED_CRAFTING_MENU.get(), containerId);
        this.access = access;
        this.player = inventory.player;
        this.network = access.evaluate((level, pos) -> level.isClientSide ? null : new StorageNetwork(level, pos, at -> level.mayInteract(inventory.player, at))).orElse(null);

        int ox = PANEL_WIDTH;
        this.addSlot(new LinkedResultSlot(this, inventory.player, craftSlots, resultSlots, 0, ox + 124, 35));
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 3; ++col) {
                this.addSlot(new Slot(craftSlots, col + row * 3, ox + 30 + col * 18, 17 + row * 18));
            }
        }
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, ox + 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; ++col) {
            this.addSlot(new Slot(inventory, col, ox + 8 + col * 18, 142));
        }

        if (network != null) {
            network.rescan();
        }
    }

    // ------------------------------------------------------------------------------------------------
    // Vanilla crafting behaviour
    // ------------------------------------------------------------------------------------------------

    public TransientCraftingContainer getCraftSlots() {
        return craftSlots;
    }

    @Nullable
    public StorageNetwork getNetwork() {
        return network;
    }

    @Override
    public void slotsChanged(Container container) {
        if (suppressGridUpdates) {
            return;
        }
        access.execute((level, pos) -> updateResult(level));
    }

    private void updateResult(Level level) {
        if (level.isClientSide || level.getServer() == null) {
            return;
        }
        ItemStack result = ItemStack.EMPTY;
        Optional<CraftingRecipe> recipe = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, craftSlots, level);
        if (recipe.isPresent()) {
            CraftingRecipe craftingRecipe = recipe.get();
            boolean allowed = !(player instanceof ServerPlayer sp) || resultSlots.setRecipeUsed(level, sp, craftingRecipe);
            if (allowed) {
                ItemStack assembled = craftingRecipe.assemble(craftSlots, level.registryAccess());
                if (assembled.isItemEnabled(level.enabledFeatures())) {
                    result = assembled;
                }
            }
        }
        resultSlots.setItem(0, result);
        this.setRemoteSlot(0, result);
        if (player instanceof ServerPlayer sp && sp.connection != null) {
            sp.connection.send(new ClientboundContainerSetSlotPacket(this.containerId, this.incrementStateId(), 0, result));
        }
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> this.clearContainer(player, craftSlots));
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModRegistry.LINKED_CRAFTING_TABLE.get());
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != resultSlots && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            if (index == RESULT_SLOT) {
                access.execute((level, pos) -> stack.getItem().onCraftedBy(stack, level, player));
                if (!this.moveItemStackTo(stack, INV_START, HOTBAR_END, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(stack, copy);
            } else if (index >= INV_START && index < HOTBAR_END) {
                if (!this.moveItemStackTo(stack, GRID_START, GRID_END, false)) {
                    if (index < HOTBAR_START) {
                        if (!this.moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false)) {
                            return ItemStack.EMPTY;
                        }
                    } else if (!this.moveItemStackTo(stack, INV_START, HOTBAR_START, false)) {
                        return ItemStack.EMPTY;
                    }
                }
            } else if (!this.moveItemStackTo(stack, INV_START, HOTBAR_END, false)) {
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
            if (index == RESULT_SLOT) {
                player.drop(stack, false);
            }
        }
        return copy;
    }

    // ------------------------------------------------------------------------------------------------
    // Storage sync (server -> client)
    // ------------------------------------------------------------------------------------------------

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (network != null && player instanceof ServerPlayer sp) {
            // a whole warehouse is looked at less often
            if (forceSync || ++syncTimer >= LinkedConfig.SYNC_INTERVAL.get() + network.slotCount() / 1500) {
                syncTimer = 0;
                forceSync = false;
                syncStorage(sp);
            }
        }
    }

    /** Ask for a panel refresh on the next tick (after an action changed the storage). */
    public void markStorageDirty() {
        forceSync = true;
    }

    private void syncStorage(ServerPlayer sp) {
        if (network == null) {
            return;
        }
        network.refresh(20);
        Map<ItemKey, Long> totals = network.aggregate();
        int blocks = network.storageBlockCount();
        ModAdvancements.storage(sp, blocks, totals);
        if (totals.equals(lastSent) && blocks == lastSentStorageBlocks) {
            return;
        }
        // only what changed: the item itself is sent once, then its number is enough
        List<StorageEntry> changes = new ArrayList<>();
        for (Map.Entry<ItemKey, Long> e : totals.entrySet()) {
            ItemKey key = e.getKey();
            Integer id = keyIds.get(key);
            if (id == null) {
                keysById.add(key);
                keyIds.put(key, keysById.size() - 1);
                changes.add(new StorageEntry(keysById.size() - 1, key.toStack(1), e.getValue()));
            } else if (lastSent == null || !e.getValue().equals(lastSent.get(key))) {
                changes.add(new StorageEntry(id, ItemStack.EMPTY, e.getValue()));
            }
        }
        if (lastSent != null) {
            for (ItemKey key : lastSent.keySet()) {
                if (!totals.containsKey(key)) {
                    changes.add(new StorageEntry(keyIds.get(key), ItemStack.EMPTY, 0));
                }
            }
        }
        lastSent = totals;
        lastSentStorageBlocks = blocks;
        for (SyncStoragePacket packet : SyncStoragePacket.split(this.containerId, blocks, changes, MAX_PACKET_BYTES)) {
            ModNetwork.sendToPlayer(sp, packet);
        }
    }

    /** @param last false when the rest comes in the next packet */
    public void addClientStorage(int storageBlocks, List<StorageEntry> changes, boolean last) {
        for (StorageEntry change : changes) {
            StorageEntry known = clientKnown.get(change.id());
            clientKnown.put(change.id(), new StorageEntry(change.id(), change.stack().isEmpty() && known != null ? known.stack() : change.stack(), change.count()));
        }
        if (last) {
            this.clientStorageBlocks = storageBlocks;
            this.clientEntries = clientKnown.values().stream().filter(e -> e.count() > 0 && !e.stack().isEmpty()).toList();
            this.clientVersion++;
        }
    }

    public List<StorageEntry> getClientEntries() {
        return clientEntries;
    }

    public int getClientStorageBlocks() {
        return clientStorageBlocks;
    }

    public int getClientVersion() {
        return clientVersion;
    }

    // ------------------------------------------------------------------------------------------------
    // Storage panel clicks (client -> server)
    // ------------------------------------------------------------------------------------------------

    public void handleStorageClick(ServerPlayer sp, int entryId, int action) {
        if (network == null) {
            return;
        }
        network.ensureValid();
        ItemStack carried = this.getCarried();

        switch (action) {
            case ACTION_DEPOSIT_CARRIED -> {
                if (!carried.isEmpty()) {
                    this.setCarried(network.insert(carried, false));
                }
            }
            case ACTION_DEPOSIT_ONE -> {
                if (!carried.isEmpty()) {
                    ItemStack one = carried.copyWithCount(1);
                    if (network.insert(one, false).isEmpty()) {
                        carried.shrink(1);
                        this.setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
                    }
                }
            }
            case ACTION_TAKE_STACK, ACTION_TAKE_HALF, ACTION_TAKE_ONE, ACTION_TAKE_TO_INVENTORY -> {
                if (entryId < 0 || entryId >= keysById.size()) {
                    return;
                }
                ItemKey key = keysById.get(entryId);
                int max = key.toStack(1).getMaxStackSize();
                if (action == ACTION_TAKE_TO_INVENTORY) {
                    ItemStack got = network.extract(key, max, false);
                    if (!got.isEmpty()) {
                        sp.getInventory().add(got);
                        if (!got.isEmpty()) {
                            ItemStack back = network.insert(got, false);
                            if (!back.isEmpty()) {
                                sp.drop(back, false);
                            }
                        }
                    }
                } else if (action == ACTION_TAKE_ONE) {
                    // Adds one to the cursor (also works when already holding that item).
                    if (carried.isEmpty() || (key.matches(carried) && carried.getCount() < carried.getMaxStackSize())) {
                        ItemStack got = network.extract(key, 1, false);
                        if (!got.isEmpty()) {
                            if (carried.isEmpty()) {
                                this.setCarried(got);
                            } else {
                                carried.grow(got.getCount());
                                this.setCarried(carried);
                            }
                        }
                    }
                } else if (carried.isEmpty()) {
                    int amount = max;
                    if (action == ACTION_TAKE_HALF) {
                        long stored = network.count(key::matches);
                        amount = (int) Math.max(1, Math.min(max, (stored + 1) / 2));
                    }
                    this.setCarried(network.extract(key, amount, false));
                }
            }
            default -> {
            }
        }
        markStorageDirty();
        this.broadcastChanges();
    }

    // ------------------------------------------------------------------------------------------------
    // Buttons (client -> server)
    // ------------------------------------------------------------------------------------------------

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer sp) || network == null) {
            return false;
        }
        network.ensureValid();
        switch (id) {
            case BUTTON_CLEAR_GRID -> clearGridToStorage(sp);
            case BUTTON_DEPOSIT_INVENTORY -> depositInventory(sp);
            default -> {
                return false;
            }
        }
        markStorageDirty();
        return true;
    }

    /** Grid -> storage, then whatever does not fit -> player inventory, then the floor. */
    public void clearGridToStorage(Player player) {
        if (network == null) {
            return;
        }
        suppressGridUpdates = true;
        try {
            for (int i = 0; i < craftSlots.getContainerSize(); i++) {
                ItemStack stack = craftSlots.getItem(i);
                if (stack.isEmpty()) {
                    continue;
                }
                ItemStack rest = network.insert(stack, false);
                if (!rest.isEmpty()) {
                    giveToPlayer(player, rest);
                }
                craftSlots.setItem(i, ItemStack.EMPTY);
            }
        } finally {
            suppressGridUpdates = false;
        }
        slotsChanged(craftSlots);
    }

    /** Main inventory (not the hotbar, not armour) -> storage. */
    public void depositInventory(Player player) {
        if (network == null) {
            return;
        }
        Inventory inv = player.getInventory();
        boolean stored = false;
        for (int i = 9; i < 36; i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty()) {
                int before = stack.getCount();
                ItemStack rest = network.insert(stack, false);
                stored |= rest.getCount() < before;
                inv.setItem(i, rest);
            }
        }
        inv.setChanged();
        if (stored) {
            ModAdvancements.award(player, "tidy_up");
        }
    }

    private static void giveToPlayer(Player player, ItemStack stack) {
        ItemStack copy = stack.copy();
        if (!player.getInventory().add(copy) || !copy.isEmpty()) {
            if (!copy.isEmpty()) {
                player.drop(copy, false);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------
    // Refill after crafting
    // ------------------------------------------------------------------------------------------------

    void refillGrid(ItemStack[] before) {
        if (network == null || !LinkedConfig.REFILL_GRID.get()) {
            return;
        }
        boolean changed = false;
        suppressGridUpdates = true;
        try {
            for (int i = 0; i < before.length; i++) {
                ItemStack previous = before[i];
                if (previous.isEmpty() || !craftSlots.getItem(i).isEmpty()) {
                    continue;
                }
                ItemStack got = network.extract(s -> ItemHandlerHelper.canItemStacksStack(previous, s), 1, false);
                if (!got.isEmpty()) {
                    craftSlots.setItem(i, got);
                    changed = true;
                }
            }
        } finally {
            suppressGridUpdates = false;
        }
        if (changed) {
            ModAdvancements.award(player, "endless_craft");
            markStorageDirty();
            slotsChanged(craftSlots);
        }
    }

    // ------------------------------------------------------------------------------------------------
    // Recipe transfer (JEI "+" button, client -> server)
    // ------------------------------------------------------------------------------------------------

    /**
     * Fills the grid for a recipe. {@code options.get(i)} lists the acceptable stacks for grid slot i
     * (empty list = slot stays empty). Ingredients come from the storage first, then (if enabled) from the
     * player's main inventory, then the hotbar. With {@code maxTransfer}, as many sets as possible are placed.
     */
    public void fillGrid(Player player, List<List<ItemStack>> options, boolean maxTransfer) {
        if (network == null) {
            return;
        }
        network.ensureValid();
        boolean usePlayer = LinkedConfig.USE_PLAYER_INVENTORY.get();

        // 1. Empty the grid (into the storage first, the items most likely came from there).
        clearGridToStorage(player);

        suppressGridUpdates = true;
        try {
            // 2. First set: pick, per slot, the first option that is available.
            int size = Math.min(options.size(), craftSlots.getContainerSize());
            for (int i = 0; i < size; i++) {
                List<ItemStack> slotOptions = options.get(i);
                if (slotOptions == null || slotOptions.isEmpty()) {
                    continue;
                }
                ItemStack got = takeFirstAvailable(player, slotOptions, usePlayer);
                if (!got.isEmpty()) {
                    craftSlots.setItem(i, got);
                }
            }

            // 3. More sets, as many as the storage and the slots allow.
            if (maxTransfer) {
                addMoreSets(player, usePlayer);
            }
        } finally {
            suppressGridUpdates = false;
        }
        markStorageDirty();
        slotsChanged(craftSlots);
        if (!craftSlots.isEmpty()) {
            ModAdvancements.award(player, "one_click");
        }
        this.broadcastChanges();
    }

    private ItemStack takeFirstAvailable(Player player, List<ItemStack> slotOptions, boolean usePlayer) {
        // Exact matches first (same NBT, or no NBT at all), then the same item with any NBT
        // (a damaged tool still matches an ingredient that shows a fresh one).
        for (int pass = 0; pass < 2; pass++) {
            for (ItemStack option : slotOptions) {
                if (option.isEmpty()) {
                    continue;
                }
                Predicate<ItemStack> filter = pass == 0 ? exactMatcher(option) : looseMatcher(option);
                ItemStack got = network.extract(filter, 1, false);
                if (got.isEmpty() && usePlayer) {
                    got = takeFromPlayer(player, filter);
                }
                if (!got.isEmpty()) {
                    return got;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    private void addMoreSets(Player player, boolean usePlayer) {
        // One count of the storage for each kind of item, then everything at once: a set is never half-done.
        Map<ItemKey, Integer> perSet = new HashMap<>();
        long sets = Long.MAX_VALUE;
        for (int i = 0; i < craftSlots.getContainerSize(); i++) {
            ItemStack inGrid = craftSlots.getItem(i);
            if (!inGrid.isEmpty()) {
                sets = Math.min(sets, inGrid.getMaxStackSize() - inGrid.getCount());
                perSet.merge(new ItemKey(inGrid), 1, Integer::sum);
            }
        }
        for (Map.Entry<ItemKey, Integer> e : perSet.entrySet()) {
            if (sets <= 0) {
                return;
            }
            long available = network.count(e.getKey()::matches) + (usePlayer ? countInPlayer(player, e.getKey()::matches) : 0);
            sets = Math.min(sets, available / e.getValue());
        }
        if (perSet.isEmpty() || sets <= 0) {
            return;
        }
        for (int i = 0; i < craftSlots.getContainerSize(); i++) {
            ItemStack inGrid = craftSlots.getItem(i);
            if (inGrid.isEmpty()) {
                continue;
            }
            ItemKey key = new ItemKey(inGrid);
            int missing = (int) sets;
            missing -= network.extract(key, missing, false).getCount();
            while (usePlayer && missing > 0 && !takeFromPlayer(player, key::matches).isEmpty()) {
                missing--;
            }
            inGrid.grow((int) sets - missing);
            craftSlots.setItem(i, inGrid);
        }
    }

    private static Predicate<ItemStack> exactMatcher(ItemStack option) {
        return new ItemKey(option)::matches;
    }

    private static Predicate<ItemStack> looseMatcher(ItemStack option) {
        return s -> s.is(option.getItem());
    }

    private static ItemStack takeFromPlayer(Player player, Predicate<ItemStack> filter) {
        Inventory inv = player.getInventory();
        // main inventory first, hotbar last (that is where the tools in use are)
        for (int pass = 0; pass < 2; pass++) {
            int from = pass == 0 ? 9 : 0;
            int to = pass == 0 ? 36 : 9;
            for (int i = from; i < to; i++) {
                ItemStack s = inv.getItem(i);
                if (!s.isEmpty() && filter.test(s)) {
                    ItemStack taken = inv.removeItem(i, 1);
                    inv.setChanged();
                    return taken;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    private static long countInPlayer(Player player, Predicate<ItemStack> filter) {
        long total = 0;
        Inventory inv = player.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && filter.test(s)) {
                total += s.getCount();
            }
        }
        return total;
    }
}
