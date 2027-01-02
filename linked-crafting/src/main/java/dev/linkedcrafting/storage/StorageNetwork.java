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
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Server-side view of everything one Linked Crafting Table reaches.
 * <p>
 * Three ways to be reached: being a storage within {@code searchRadius} blocks, whatever stands between; touching the table;
 * touching a storage that touches the table, and so on ({@code maxChainDistance}). The furnaces around are reached too, but only
 * for what they have finished cooking. The nearest ones come first.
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
    private final Predicate<BlockPos> allowed;
    private final List<Source> sources = new ArrayList<>();
    private final Set<BlockPos> claimed = new HashSet<>();
    private final Set<IItemHandler> seenHandlers = Collections.newSetFromMap(new IdentityHashMap<>());
    private int storageBlocks;
    private int slots;
    private long lastScanTick = Long.MIN_VALUE;

    public StorageNetwork(Level level, BlockPos origin) {
        this(level, origin, pos -> true);
    }

    /** @param allowed the places that the player may use (spawn protection...) */
    public StorageNetwork(Level level, BlockPos origin, Predicate<BlockPos> allowed) {
        this.level = level;
        this.origin = origin.immutable();
        this.allowed = allowed;
    }

    public BlockPos origin() {
        return origin;
    }

    /** Number of storage blocks (a double chest counts as 2 blocks but 1 inventory). */
    public int storageBlockCount() {
        return storageBlocks;
    }

    /** All the slots that have to be looked at. */
    public int slotCount() {
        return slots;
    }

    public List<Source> sources() {
        return Collections.unmodifiableList(sources);
    }

    /** Looks around again. Cheap: only the block entities of the (at most nine) chunks around are looked at. */
    public void rescan() {
        sources.clear();
        claimed.clear();
        seenHandlers.clear();
        storageBlocks = 0;
        slots = 0;
        lastScanTick = level.getGameTime();

        List<BlockEntity> found = new ArrayList<>(around(LinkedConfig.SEARCH_RADIUS.get()));
        Set<BlockPos> known = new HashSet<>();
        found.forEach(be -> known.add(be.getBlockPos()));
        chain(found, known);

        found.sort(Comparator.<BlockEntity>comparingDouble(be -> be.getBlockPos().distSqr(origin)).thenComparing(BlockEntity::getBlockPos));
        int max = LinkedConfig.MAX_REACHED.get();
        for (BlockEntity be : found) {
            if (storageBlocks >= max) {
                break;
            }
            add(be);
        }
    }

    private List<BlockEntity> around(int radius) {
        List<BlockEntity> found = new ArrayList<>();
        if (radius <= 0) {
            return found;
        }
        for (int x = origin.getX() - radius >> 4; x <= origin.getX() + radius >> 4; x++) {
            for (int z = origin.getZ() - radius >> 4; z <= origin.getZ() + radius >> 4; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : List.copyOf(chunk.getBlockEntities().values())) {
                    BlockPos pos = be.getBlockPos();
                    if (Math.abs(pos.getX() - origin.getX()) <= radius && Math.abs(pos.getY() - origin.getY()) <= radius && Math.abs(pos.getZ() - origin.getZ()) <= radius
                            && !be.isRemoved() && StorageRules.kind(be) != StorageRules.Kind.NOTHING) {
                        found.add(be);
                    }
                }
            }
        }
        return found;
    }

    /** What touches the table, then the storages that touch those: a wall of chests is followed beyond the radius. */
    private void chain(List<BlockEntity> found, Set<BlockPos> known) {
        int maxDistance = LinkedConfig.CHAIN_STORAGES.get() ? LinkedConfig.MAX_CHAIN_DISTANCE.get() : 1;
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<Node> queue = new ArrayDeque<>();
        visited.add(origin);
        queue.add(new Node(origin, Direction.UP, 0));
        while (!queue.isEmpty()) {
            Node node = queue.poll();
            if (node.depth() > 0) {
                if (!level.isLoaded(node.pos())) {
                    continue;
                }
                BlockEntity be = level.getBlockEntity(node.pos());
                StorageRules.Kind kind = be == null || be.isRemoved() ? StorageRules.Kind.NOTHING : StorageRules.kind(be);
                if (kind == StorageRules.Kind.NOTHING) {
                    continue;
                }
                if (known.add(node.pos())) {
                    found.add(be);
                }
                if (kind != StorageRules.Kind.STORAGE) {
                    continue;
                }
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

    private void add(BlockEntity be) {
        BlockPos pos = be.getBlockPos();
        if (!allowed.test(pos)) {
            return;
        }
        IItemHandler handler = StorageRules.kind(be) == StorageRules.Kind.STORAGE ? StorageRules.storage(be) : StorageRules.cooked(be);
        if (handler == null || handler.getSlots() <= 0) {
            return;
        }
        storageBlocks++;
        // The two halves of a double chest expose the same combined inventory through two different
        // wrappers: only keep the first half we meet. Those of other mods expose the very same object.
        BlockPos partner = doubleChestPartner(be.getBlockState(), pos);
        boolean partnerAlreadyUsed = partner != null && claimed.contains(partner);
        claimed.add(pos);
        if (!partnerAlreadyUsed && seenHandlers.add(handler)) {
            sources.add(new Source(pos, be, handler));
            slots += handler.getSlots();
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
     * Inserts a stack, filling existing stacks of the same item first, then empty slots, from the nearest storage
     * to the farthest. Never in a furnace.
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
