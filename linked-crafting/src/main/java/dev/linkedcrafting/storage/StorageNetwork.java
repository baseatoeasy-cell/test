package dev.linkedcrafting.storage;

import dev.linkedcrafting.LinkedConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Server-side view of every storage connected to one Linked Crafting Table.
 * <p>
 * Storages are found with a breadth-first walk: the 6 neighbours of the table, then (if chaining is on)
 * storages touching those, up to {@code maxChainDistance} blocks and {@code maxStorages} storages.
 * Only storage blocks propagate the walk, so a chest behind a furnace is not reached.
 * <p>
 * Every read or write first checks that no connected block entity was removed: a broken chest is never
 * used through a stale handler (that would duplicate the items it dropped).
 */
public final class StorageNetwork {

    public record Source(BlockPos pos, BlockEntity blockEntity, IItemHandler handler) {
    }

    private record Node(BlockPos pos, Direction face, int depth) {
    }

    private final Level level;
    private final BlockPos origin;
    private final List<Source> sources = new ArrayList<>();
    private int storageBlocks;
    private long lastScanTick = Long.MIN_VALUE;

    public StorageNetwork(Level level, BlockPos origin) {
        this.level = level;
        this.origin = origin.immutable();
    }

    public BlockPos origin() {
        return origin;
    }

    /** Number of storage blocks (a double chest counts as 2 blocks but 1 inventory). */
    public int storageBlockCount() {
        return storageBlocks;
    }

    public List<Source> sources() {
        return Collections.unmodifiableList(sources);
    }

    /** Re-walks the neighbourhood. Cheap: only storage blocks are expanded. */
    public void rescan() {
        sources.clear();
        storageBlocks = 0;
        lastScanTick = level.getGameTime();

        boolean chain = LinkedConfig.CHAIN_STORAGES.get();
        int maxDistance = chain ? LinkedConfig.MAX_CHAIN_DISTANCE.get() : 1;
        int maxStorages = LinkedConfig.MAX_STORAGES.get();

        Set<BlockPos> visited = new HashSet<>();
        Set<BlockPos> claimed = new HashSet<>();
        Set<IItemHandler> seenHandlers = Collections.newSetFromMap(new IdentityHashMap<>());
        ArrayDeque<Node> queue = new ArrayDeque<>();

        visited.add(origin);
        for (Direction dir : Direction.values()) {
            BlockPos next = origin.relative(dir);
            visited.add(next);
            queue.add(new Node(next, dir.getOpposite(), 1));
        }

        while (!queue.isEmpty() && storageBlocks < maxStorages) {
            Node node = queue.poll();
            if (!level.isLoaded(node.pos())) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(node.pos());
            if (be == null || be.isRemoved()) {
                continue;
            }
            BlockState state = be.getBlockState();
            if (!StorageRules.isStorage(state, be)) {
                continue;
            }

            IItemHandler handler = be.getCapability(ForgeCapabilities.ITEM_HANDLER, node.face()).resolve().orElse(null);
            if (handler == null) {
                handler = be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).resolve().orElse(null);
            }
            if (handler == null || handler.getSlots() <= 0) {
                continue;
            }

            storageBlocks++;
            // The two halves of a double chest expose the same combined inventory through two different
            // wrappers: only keep the first half we meet.
            BlockPos partner = doubleChestPartner(state, node.pos());
            boolean partnerAlreadyUsed = partner != null && claimed.contains(partner);
            claimed.add(node.pos());
            if (!partnerAlreadyUsed && seenHandlers.add(handler)) {
                sources.add(new Source(node.pos(), be, handler));
            }

            if (node.depth() < maxDistance) {
                for (Direction dir : Direction.values()) {
                    BlockPos next = node.pos().relative(dir);
                    if (visited.add(next)) {
                        queue.add(new Node(next, dir.getOpposite(), node.depth() + 1));
                    }
                }
            }
        }
    }

    private static BlockPos doubleChestPartner(BlockState state, BlockPos pos) {
        if (state.getBlock() instanceof ChestBlock && state.hasProperty(ChestBlock.TYPE)
                && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            return pos.relative(ChestBlock.getConnectedDirection(state));
        }
        return null;
    }

    /** Rescans if a connected block entity disappeared, or if the last scan is older than {@code maxAgeTicks}. */
    public void refresh(int maxAgeTicks) {
        if (level.getGameTime() - lastScanTick >= maxAgeTicks || isStale()) {
            rescan();
        }
    }

    /** Makes sure every handler is still backed by a live block entity. */
    public void ensureValid() {
        if (lastScanTick == Long.MIN_VALUE || isStale()) {
            rescan();
        }
    }

    private boolean isStale() {
        for (Source s : sources) {
            if (s.blockEntity().isRemoved() || level.getBlockEntity(s.pos()) != s.blockEntity()) {
                return true;
            }
        }
        return false;
    }

    /** All stored items merged by kind, in a stable order (first seen first). */
    public Map<ItemKey, Long> aggregate() {
        ensureValid();
        Map<ItemKey, Long> totals = new LinkedHashMap<>();
        for (Source s : sources) {
            IItemHandler h = s.handler();
            int slots = h.getSlots();
            for (int i = 0; i < slots; i++) {
                ItemStack stack = h.getStackInSlot(i);
                if (!stack.isEmpty()) {
                    totals.merge(new ItemKey(stack), (long) stack.getCount(), Long::sum);
                }
            }
        }
        return totals;
    }

    public long count(Predicate<ItemStack> filter) {
        ensureValid();
        long total = 0;
        for (Source s : sources) {
            IItemHandler h = s.handler();
            for (int i = 0; i < h.getSlots(); i++) {
                ItemStack stack = h.getStackInSlot(i);
                if (!stack.isEmpty() && filter.test(stack)) {
                    total += stack.getCount();
                }
            }
        }
        return total;
    }

    /**
     * Extracts up to {@code amount} items. The first stack matching {@code filter} decides the exact kind
     * (item + NBT); further stacks are only taken if they can stack with it.
     */
    public ItemStack extract(Predicate<ItemStack> filter, int amount, boolean simulate) {
        ensureValid();
        if (amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack result = ItemStack.EMPTY;
        for (Source s : sources) {
            IItemHandler h = s.handler();
            int slots = h.getSlots();
            for (int i = 0; i < slots; i++) {
                ItemStack inSlot = h.getStackInSlot(i);
                if (inSlot.isEmpty()) {
                    continue;
                }
                if (result.isEmpty() ? !filter.test(inSlot) : !ItemHandlerHelper.canItemStacksStack(result, inSlot)) {
                    continue;
                }
                ItemStack got = h.extractItem(i, amount - result.getCount(), simulate);
                if (got.isEmpty()) {
                    continue;
                }
                if (result.isEmpty()) {
                    result = got.copy();
                } else {
                    result.grow(got.getCount());
                }
                if (result.getCount() >= amount) {
                    return result;
                }
            }
        }
        return result;
    }

    public ItemStack extract(ItemKey key, int amount, boolean simulate) {
        return extract(key::matches, amount, simulate);
    }

    /**
     * Inserts a stack, filling existing stacks of the same item first, then empty slots.
     *
     * @return what did not fit
     */
    public ItemStack insert(ItemStack stack, boolean simulate) {
        ensureValid();
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack remaining = stack.copy();
        for (Source s : sources) {
            IItemHandler h = s.handler();
            for (int i = 0; i < h.getSlots() && !remaining.isEmpty(); i++) {
                if (ItemHandlerHelper.canItemStacksStack(h.getStackInSlot(i), remaining)) {
                    remaining = h.insertItem(i, remaining, simulate);
                }
            }
            if (remaining.isEmpty()) {
                return ItemStack.EMPTY;
            }
        }
        for (Source s : sources) {
            IItemHandler h = s.handler();
            for (int i = 0; i < h.getSlots() && !remaining.isEmpty(); i++) {
                if (h.getStackInSlot(i).isEmpty()) {
                    remaining = h.insertItem(i, remaining, simulate);
                }
            }
            if (remaining.isEmpty()) {
                return ItemStack.EMPTY;
            }
        }
        return remaining;
    }
}
