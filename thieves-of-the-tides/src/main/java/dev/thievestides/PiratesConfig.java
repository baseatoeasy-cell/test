package dev.thievestides;

import net.minecraftforge.common.ForgeConfigSpec;

public final class PiratesConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue RAIDS_ENABLED;
    public static final ForgeConfigSpec.IntValue RAID_MIN_DAY;
    public static final ForgeConfigSpec.DoubleValue RAID_CHANCE;
    public static final ForgeConfigSpec.IntValue RAID_COOLDOWN;
    public static final ForgeConfigSpec.IntValue RAID_MIN_SIZE;
    public static final ForgeConfigSpec.IntValue RAID_MAX_SIZE;
    public static final ForgeConfigSpec.IntValue RAID_DURATION;
    public static final ForgeConfigSpec.IntValue CAPTAIN_MIN_DAY;
    public static final ForgeConfigSpec.BooleanValue LOOT_CHESTS;
    public static final ForgeConfigSpec.BooleanValue SHIPS_ENABLED;
    public static final ForgeConfigSpec.DoubleValue SHIP_CHANCE;
    public static final ForgeConfigSpec.IntValue MAX_SHIPS;
    public static final ForgeConfigSpec.DoubleValue HUNT_COOLDOWN_SCALE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Pirate raids: groups of pirates landing near players the pirates hold a grudge against, close to the sea").push("raids");
        RAIDS_ENABLED = b.define("enabled", true);
        RAID_MIN_DAY = b.comment("No raid before this in-game day").defineInRange("minimumDay", 5, 0, 10000);
        RAID_CHANCE = b.comment("Chance per minute and per player near the coast (doubled at night)").defineInRange("chancePerMinute", 0.03, 0.0, 1.0);
        RAID_COOLDOWN = b.comment("Minimum minutes between two raids on the same player").defineInRange("cooldownMinutes", 30, 0, 100000);
        RAID_MIN_SIZE = b.defineInRange("minPirates", 3, 1, 20);
        RAID_MAX_SIZE = b.defineInRange("maxPirates", 6, 1, 30);
        RAID_DURATION = b.comment("Seconds before the raiders run back to the sea with their loot").defineInRange("durationSeconds", 300, 30, 3600);
        CAPTAIN_MIN_DAY = b.comment("From this day a captain can lead a raid").defineInRange("captainMinimumDay", 12, 0, 10000);
        b.pop();
        b.comment("Ships sailing the oceans (merchants, Navy, pirates) and pirate hunters sent after players they hold a grudge against").push("ships");
        SHIPS_ENABLED = b.define("enabled", true);
        SHIP_CHANCE = b.comment("Chance every 20 seconds that a ship appears near a player at sea").defineInRange("spawnChance", 0.12, 0.0, 1.0);
        MAX_SHIPS = b.comment("Maximum ships around one player").defineInRange("maxShipsPerPlayer", 3, 0, 20);
        HUNT_COOLDOWN_SCALE = b.comment("Multiplier of the time between two hunter ships (grudge 1: 20 min, 2: 15, 3: 12, 4: 9)")
                .defineInRange("hunterCooldownScale", 1.0, 0.05, 100.0);
        b.pop();
        b.push("pirates");
        LOOT_CHESTS = b.comment("Pirates open nearby chests and barrels and steal what is inside").define("lootChests", true);
        b.pop();
        SPEC = b.build();
    }

    private PiratesConfig() {}
}
