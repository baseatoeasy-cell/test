package dev.linkedcrafting;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.Collections;
import java.util.List;

/**
 * config/linkedcrafting-common.toml — shared by single player (integrated server) and dedicated servers.
 */
public final class LinkedConfig {

    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue CHAIN_STORAGES;
    public static final ForgeConfigSpec.IntValue MAX_CHAIN_DISTANCE;
    public static final ForgeConfigSpec.IntValue SEARCH_RADIUS;
    public static final ForgeConfigSpec.IntValue MAX_REACHED;
    public static final ForgeConfigSpec.BooleanValue DETECT_STORAGES;
    public static final ForgeConfigSpec.BooleanValue FURNACE_RESULTS;
    public static final ForgeConfigSpec.BooleanValue ANY_INVENTORY;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> WHITELIST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> BLACKLIST;
    public static final ForgeConfigSpec.BooleanValue REFILL_GRID;
    public static final ForgeConfigSpec.BooleanValue USE_PLAYER_INVENTORY;
    public static final ForgeConfigSpec.IntValue SYNC_INTERVAL;

    static final List<String> DEFAULT_WHITELIST = List.of(
            "ironchest:*",
            "sophisticatedstorage:*",
            "sophisticatedbackpacks:backpack",
            "dimstorage:dimensional_chest",
            "create:item_vault",
            "mekanism:*_bin",
            "farmersdelight:*_cabinet",
            "farmingforblockheads:fridge",
            "storagedrawers:*",
            "functionalstorage:*"
    );

    static final List<String> DEFAULT_BLACKLIST = List.of(
            // Loot chests must stay per-player loot, not a free buffet.
            "lootr:*",
            // Locked / owned containers keep their protection.
            "securitycraft:*",
            "mekanism:personal_*",
            // Controllers and links expose the storages they are connected to: the items would be counted twice.
            "sophisticatedstorage:controller",
            "sophisticatedstorage:storage_link",
            "sophisticatedstorage:storage_io",
            "sophisticatedstorage:storage_input",
            "sophisticatedstorage:storage_output",
            "storagedrawers:controller",
            "storagedrawers:controller_slave",
            "functionalstorage:storage_controller",
            "functionalstorage:framed_storage_controller",
            "functionalstorage:controller_extension",
            "functionalstorage:framed_controller_extension",
            // Storage networks have their own terminals.
            "ae2:*",
            "refinedstorage:*",
            "extendedae:*",
            "expatternprovider:*",
            "appflux:*",
            "merequester:*",
            "packagedauto:*",
            "packageddraconic:*"
    );

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("Which blocks the Linked Crafting Table can use.").push("storage");

        CHAIN_STORAGES = b
                .comment("If true, storages touching a connected storage are connected too (a whole wall of chests works).",
                        "If false, only the blocks directly touching the table, and those of searchRadius.")
                .define("chainStorages", true);

        MAX_CHAIN_DISTANCE = b
                .comment("How many blocks away from the table a chained storage can be (counted block by block along the chain).")
                .defineInRange("maxChainDistance", 8, 1, 32);

        SEARCH_RADIUS = b
                .comment("Every storage within this many blocks of the table is used, whatever stands between (0 = only what touches it, and the chains).")
                .defineInRange("searchRadius", 8, 0, 24);

        MAX_REACHED = b
                .comment("Maximum number of storage blocks a single table uses, the nearest first.")
                .defineInRange("maxStorageBlocks", 192, 1, 1024);

        DETECT_STORAGES = b
                .comment("If true, the chests, barrels, crates, drawers, cabinets... of every mod are recognised by themselves (by their tags, their lid or their name).",
                        "If false, only those of the game and of the whitelist below.")
                .define("detectStorages", true);

        FURNACE_RESULTS = b
                .comment("If true, what the furnaces have finished cooking can be seen and used too. What is cooking, and the fuel, are never touched.")
                .define("furnaceResults", true);

        ANY_INVENTORY = b
                .comment("If true, ANY block with an item inventory counts as storage (furnaces, machines, hoppers...).",
                        "Not recommended: the 'clear grid' and 'deposit inventory' buttons would push items into machines.")
                .define("allowAnyInventory", false);

        WHITELIST = b
                .comment("Extra storage blocks, besides every chest, trapped chest, barrel and shulker box (vanilla or modded).",
                        "Format: 'modid:block', with '*' as a wildcard ('ironchest:*', 'mekanism:*_bin').",
                        "Datapacks / KubeJS can also use the block tag #linkedcrafting:storage.")
                .defineListAllowEmpty(Collections.singletonList("whitelist"), () -> DEFAULT_WHITELIST, o -> o instanceof String);

        BLACKLIST = b
                .comment("Blocks that are never used, even if they are chests. Wins over everything else.",
                        "Same format as the whitelist. Block tag: #linkedcrafting:storage_blacklist.")
                .defineListAllowEmpty(Collections.singletonList("blacklist"), () -> DEFAULT_BLACKLIST, o -> o instanceof String);

        b.pop();

        b.comment("Crafting behaviour.").push("crafting");

        REFILL_GRID = b
                .comment("After each craft, refill emptied grid slots with the same item from the connected storage.",
                        "Shift-clicking the result then crafts as long as there are ingredients.")
                .define("refillGrid", true);

        USE_PLAYER_INVENTORY = b
                .comment("JEI '+' button: also take missing ingredients from the player's inventory (after the storage).")
                .define("jeiUsePlayerInventory", true);

        SYNC_INTERVAL = b
                .comment("How often (in ticks) the side panel is refreshed while the table is open. 20 ticks = 1 second.")
                .defineInRange("syncInterval", 10, 2, 100);

        b.pop();

        SPEC = b.build();
    }

    private LinkedConfig() {
    }
}
