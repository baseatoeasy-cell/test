package dev.thievestides;

import net.minecraftforge.common.ForgeConfigSpec;

public final class PiratesConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue RAIDS_ENABLED;
    public static final ForgeConfigSpec.DoubleValue RAID_COOLDOWN_SCALE;
    public static final ForgeConfigSpec.IntValue RAID_DURATION;
    public static final ForgeConfigSpec.DoubleValue RAID_SIZE_SCALE;
    public static final ForgeConfigSpec.IntValue GRUDGE_DECAY;
    public static final ForgeConfigSpec.BooleanValue LOOT_CHESTS;
    public static final ForgeConfigSpec.BooleanValue SHIPS_ENABLED;
    public static final ForgeConfigSpec.DoubleValue SHIP_CHANCE;
    public static final ForgeConfigSpec.IntValue MAX_SHIPS;
    public static final ForgeConfigSpec.DoubleValue RANSOM_CHANCE;
    public static final ForgeConfigSpec.BooleanValue BOMBARD;
    public static final ForgeConfigSpec.BooleanValue BOMBARD_BREAKS;
    public static final ForgeConfigSpec.IntValue GROUP_RADIUS;
    public static final ForgeConfigSpec.IntValue FORT_RAID_MINUTES;
    public static final ForgeConfigSpec.IntValue RAID_MIN_STAY;
    public static final ForgeConfigSpec.IntValue FORT_RAID_MAX_ASHORE;
    public static final ForgeConfigSpec.IntValue RAIDS_FROM_PALIER;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Raids: once the pirates hold a grudge against a player (0-100 points, 5 levels), they come for him.",
                "By ship on the coast, by ship at sea when the player sails, or on foot far from the sea.").push("raids");
        RAIDS_ENABLED = b.define("enabled", true);
        RAID_COOLDOWN_SCALE = b.comment("Multiplier of the time between two raids (level 1: 25 min, 2: 20, 3: 16, 4: 13, 5: 10)")
                .defineInRange("cooldownScale", 1.0, 0.02, 100.0);
        RAID_SIZE_SCALE = b.comment("Multiplier of the number of pirates in a raid (10 points: 5, 50 points: 11, 100 points: 23)")
                .defineInRange("sizeScale", 1.0, 0.2, 3.0);
        RAID_DURATION = b.comment("Seconds before the raiders run back to their ship with their loot").defineInRange("durationSeconds", 300, 30, 3600);
        GRUDGE_DECAY = b.comment("Grudge points forgotten every in-game day").defineInRange("grudgeDecayPerDay", 2, 0, 100);
        RAID_MIN_STAY = b.comment("Seconds raiders stay ashore at least, even with their pockets full, before running back to their boat")
                .defineInRange("raidMinStaySeconds", 180, 0, 3600);
        RANSOM_CHANCE = b.comment("Chance that a pirate emissary comes first with a white flag and offers to spare you for a ransom in doubloons (raids on land only)")
                .defineInRange("ransomChance", 0.6, 0.0, 1.0);
        BOMBARD = b.comment("Raid ships bombard the coast from the sea before landing their party").define("bombardment", true);
        BOMBARD_BREAKS = b.comment("The bombardment breaks blocks (never containers, nor blocks as strong as obsidian)").define("bombardmentBreaksBlocks", true);
        GROUP_RADIUS = b.comment("Players within this many blocks of each other get one raid together, their grudges added up (0 = never)")
                .defineInRange("groupRadius", 64, 0, 256);
        FORT_RAID_MINUTES = b.comment("Minutes between two pirate raids on a Navy fort a player has taken charge of (the first comes after half of it).",
                "A raid waits for the player to be within 160 blocks of the fort.").defineInRange("fortRaidIntervalMinutes", 30, 5, 600);
        FORT_RAID_MAX_ASHORE = b.comment("Most pirates of a fort raid's land party ashore at once; the others come in waves as they fall.",
                "Lower it if the endgame raids (up to 50 pirates ashore, plus the ships' crews) slow the game down.")
                .defineInRange("fortRaidMaxAshore", 60, 5, 200);
        RAIDS_FROM_PALIER = b.comment("With the Behemoon : Paliers mod: no pirate raid (on a player or on his fort) before he reaches this tier.",
                "0 Beginner, 1 Adventurer, 2 Expert, 3 Master, 4 Legend. Without Paliers, raids come whatever happens.")
                .defineInRange("raidsFromPalier", 2, 0, 6);
        b.pop();
        b.comment("Ships sailing the oceans: merchants, the Navy and pirates").push("ships");
        SHIPS_ENABLED = b.define("enabled", true);
        SHIP_CHANCE = b.comment("Chance every 20 seconds that a ship appears near a player at sea").defineInRange("spawnChance", 0.12, 0.0, 1.0);
        MAX_SHIPS = b.comment("Maximum ships around one player").defineInRange("maxShipsPerPlayer", 3, 0, 20);
        b.pop();
        b.push("pirates");
        LOOT_CHESTS = b.comment("Raiders open nearby chests and barrels and steal what is inside").define("lootChests", true);
        b.pop();
        SPEC = b.build();
    }

    private PiratesConfig() {}
}
