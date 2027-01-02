package dev.linkedcrafting.storage;

import dev.linkedcrafting.LinkedConfig;
import dev.linkedcrafting.LinkedCrafting;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Decides which block entities count as "storage" for the table, and how to read them.
 * <p>
 * Order: blacklist (config + tag) &gt; furnaces (only what they have cooked) &gt; vanilla-like chests/barrels/shulkers (and every
 * modded subclass) &gt; whitelist (config + tag) &gt; whatever is a chest, a barrel, a crate... by its tags, its lid or its name &gt;
 * "allowAnyInventory". So a container of a mod that nobody thought of is read all the same.
 */
public final class StorageRules {

    public static final TagKey<Block> STORAGE_TAG = TagKey.create(Registries.BLOCK, LinkedCrafting.id("storage"));
    public static final TagKey<Block> BLACKLIST_TAG = TagKey.create(Registries.BLOCK, LinkedCrafting.id("storage_blacklist"));

    private static volatile List<Predicate<ResourceLocation>> whitelist = List.of();
    private static volatile List<Predicate<ResourceLocation>> blacklist = List.of();
    private static volatile boolean anyInventory = false;
    private static volatile boolean detect = true;
    private static volatile boolean furnaces = true;
    /** One of the words of a block's name (or its end: "goldchest") that tells that it stores items. */
    private static final Set<String> WORDS = Set.of("chest", "barrel", "crate", "drawer", "drawers", "cabinet", "vault", "locker", "box", "trunk", "cupboard", "dresser", "wardrobe",
            "basket", "pantry", "fridge", "refrigerator", "cooler", "safe", "coffer", "strongbox", "shelves", "backpack", "sack", "toolbox", "bin", "silo", "storage", "stash", "footlocker", "desk", "nightstand");
    private static final List<String> ENDINGS = List.of("chest", "barrel", "crate", "drawer", "drawers", "cabinet", "locker", "cupboard", "wardrobe");
    /** Never a storage, whatever its name says. */
    private static final Set<String> NOT = Set.of("trash", "void", "nest", "nesting", "music", "controller", "terminal", "interface", "port", "importer", "exporter", "hopper", "furnace", "smoker", "altar", "loot", "ender");
    /** The furnaces of Iron Furnaces (and those made from them): the results are in the slot 2, and 13 to 18 for a factory. */
    private static final String IRON_FURNACES = "ironfurnaces.tileentity.furnaces.BlockIronFurnaceTileBase";
    private static final ClassValue<Boolean> IS_IRON_FURNACE = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return type != null && type != Object.class && (type.getName().equals(IRON_FURNACES) || IS_IRON_FURNACE.get(type.getSuperclass()));
        }
    };
    private static final Map<Block, Boolean> LOOKS_LIKE_STORAGE = new ConcurrentHashMap<>();

    public enum Kind {
        NOTHING, STORAGE, FURNACE
    }
    private static volatile boolean loaded = false;

    private StorageRules() {
    }

    public static void reload() {
        whitelist = compile(LinkedConfig.WHITELIST.get());
        blacklist = compile(LinkedConfig.BLACKLIST.get());
        anyInventory = LinkedConfig.ANY_INVENTORY.get();
        detect = LinkedConfig.DETECT_STORAGES.get();
        furnaces = LinkedConfig.FURNACE_RESULTS.get();
        LOOKS_LIKE_STORAGE.clear();
        loaded = true;
    }

    private static void ensureLoaded() {
        if (!loaded && LinkedConfig.SPEC.isLoaded()) {
            reload();
        }
    }

    public static Kind kind(BlockEntity be) {
        ensureLoaded();
        BlockState state = be.getBlockState();
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (id == null || state.is(BLACKLIST_TAG) || matchesAny(blacklist, id)) {
            return Kind.NOTHING;
        }
        if (be instanceof AbstractFurnaceBlockEntity || IS_IRON_FURNACE.get(be.getClass())) {
            return furnaces ? Kind.FURNACE : Kind.NOTHING;
        }
        if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity || be instanceof ShulkerBoxBlockEntity) {
            return Kind.STORAGE;
        }
        if (state.is(STORAGE_TAG) || matchesAny(whitelist, id) || anyInventory) {
            return Kind.STORAGE;
        }
        return detect && (be instanceof LidBlockEntity || LOOKS_LIKE_STORAGE.computeIfAbsent(state.getBlock(), block -> looksLikeStorage(state, id))) ? Kind.STORAGE : Kind.NOTHING;
    }

    private static boolean looksLikeStorage(BlockState state, ResourceLocation id) {
        if (state.is(Tags.Blocks.CHESTS) || state.is(Tags.Blocks.BARRELS) || state.is(BlockTags.SHULKER_BOXES)) {
            return true;
        }
        boolean found = false;
        for (String word : id.getPath().split("[_/.]")) {
            if (NOT.contains(word)) {
                return false;
            }
            found |= WORDS.contains(word) || ENDINGS.stream().anyMatch(word::endsWith);
        }
        return found;
    }

    /**
     * What a storage holds. Asked without a side first: a double chest then answers with the same object for its two halves, and a
     * chest whose sides were set in some way shows everything. Mekanism only lets its bins be read that way: it is asked from above.
     */
    @Nullable
    public static IItemHandler storage(BlockEntity be) {
        IItemHandler handler = be.getClass().getName().startsWith("mekanism.") ? null : be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).resolve().orElse(null);
        for (Direction side : SIDES) {
            handler = handler != null ? handler : be.getCapability(ForgeCapabilities.ITEM_HANDLER, side).resolve().orElse(null);
        }
        return handler != null ? handler : be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).resolve().orElse(null);
    }

    private static final Direction[] SIDES = {Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.DOWN};

    /** What a furnace has finished: it can be taken, and nothing can be put back. */
    @Nullable
    public static IItemHandler cooked(BlockEntity be) {
        if (!(be instanceof Container container)) {
            return null;
        }
        return new CookedItems(container, IS_IRON_FURNACE.get(be.getClass()) ? new int[]{2, 13, 14, 15, 16, 17, 18} : new int[]{2});
    }

    private static boolean matchesAny(List<Predicate<ResourceLocation>> rules, ResourceLocation id) {
        for (Predicate<ResourceLocation> rule : rules) {
            if (rule.test(id)) {
                return true;
            }
        }
        return false;
    }

    static List<Predicate<ResourceLocation>> compile(List<? extends String> patterns) {
        List<Predicate<ResourceLocation>> out = new ArrayList<>();
        for (String raw : patterns) {
            String p = raw.trim().toLowerCase(java.util.Locale.ROOT);
            if (p.isEmpty()) {
                continue;
            }
            if (!p.contains(":")) {
                p = "minecraft:" + p;
            }
            if (p.indexOf('*') < 0) {
                String exact = p;
                out.add(id -> id.toString().equals(exact));
            } else {
                StringBuilder regex = new StringBuilder();
                for (String part : p.split("\\*", -1)) {
                    if (!regex.isEmpty()) {
                        regex.append(".*");
                    }
                    regex.append(Pattern.quote(part));
                }
                Pattern compiled = Pattern.compile(regex.toString());
                out.add(id -> compiled.matcher(id.toString()).matches());
            }
        }
        return List.copyOf(out);
    }
}
