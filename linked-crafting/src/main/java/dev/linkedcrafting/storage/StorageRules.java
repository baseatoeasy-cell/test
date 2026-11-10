package dev.linkedcrafting.storage;

import dev.linkedcrafting.LinkedConfig;
import dev.linkedcrafting.LinkedCrafting;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * Decides which block entities count as "storage" for the table.
 * <p>
 * Order: blacklist (config + tag) &gt; vanilla-like chests/barrels/shulkers (and every modded subclass) &gt;
 * whitelist (config + tag) &gt; "allowAnyInventory".
 */
public final class StorageRules {

    public static final TagKey<Block> STORAGE_TAG = TagKey.create(Registries.BLOCK, LinkedCrafting.id("storage"));
    public static final TagKey<Block> BLACKLIST_TAG = TagKey.create(Registries.BLOCK, LinkedCrafting.id("storage_blacklist"));

    private static volatile List<Predicate<ResourceLocation>> whitelist = List.of();
    private static volatile List<Predicate<ResourceLocation>> blacklist = List.of();
    private static volatile boolean anyInventory = false;
    private static volatile boolean loaded = false;

    private StorageRules() {
    }

    public static void reload() {
        whitelist = compile(LinkedConfig.WHITELIST.get());
        blacklist = compile(LinkedConfig.BLACKLIST.get());
        anyInventory = LinkedConfig.ANY_INVENTORY.get();
        loaded = true;
    }

    private static void ensureLoaded() {
        if (!loaded && LinkedConfig.SPEC.isLoaded()) {
            reload();
        }
    }

    public static boolean isStorage(BlockState state, BlockEntity be) {
        ensureLoaded();
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (id == null) {
            return false;
        }
        if (state.is(BLACKLIST_TAG) || matchesAny(blacklist, id)) {
            return false;
        }
        if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity || be instanceof ShulkerBoxBlockEntity) {
            return true;
        }
        if (state.is(STORAGE_TAG) || matchesAny(whitelist, id)) {
            return true;
        }
        return anyInventory;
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
