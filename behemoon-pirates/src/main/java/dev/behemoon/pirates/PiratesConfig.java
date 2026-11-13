package dev.behemoon.pirates;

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

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Pirate raids: groups of pirates landing near players who are close to the sea").push("raids");
        RAIDS_ENABLED = b.define("enabled", true);
        RAID_MIN_DAY = b.comment("No raid before this in-game day").defineInRange("minimumDay", 5, 0, 10000);
        RAID_CHANCE = b.comment("Chance per minute and per player near the coast (doubled at night)").defineInRange("chancePerMinute", 0.03, 0.0, 1.0);
        RAID_COOLDOWN = b.comment("Minimum minutes between two raids on the same player").defineInRange("cooldownMinutes", 30, 0, 100000);
        RAID_MIN_SIZE = b.defineInRange("minPirates", 3, 1, 20);
        RAID_MAX_SIZE = b.defineInRange("maxPirates", 6, 1, 30);
        RAID_DURATION = b.comment("Seconds before the raiders run back to the sea with their loot").defineInRange("durationSeconds", 300, 30, 3600);
        CAPTAIN_MIN_DAY = b.comment("From this day a captain can lead a raid").defineInRange("captainMinimumDay", 12, 0, 10000);
        b.pop();
        b.push("pirates");
        LOOT_CHESTS = b.comment("Pirates open nearby chests and barrels and steal what is inside").define("lootChests", true);
        b.pop();
        SPEC = b.build();
    }

    private PiratesConfig() {}
}
