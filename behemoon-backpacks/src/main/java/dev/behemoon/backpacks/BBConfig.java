package dev.behemoon.backpacks;

import net.minecraftforge.common.ForgeConfigSpec;

public final class BBConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue ENDERITE_SLOTS;
    public static final ForgeConfigSpec.IntValue ENDERITE_UPGRADES;
    public static final ForgeConfigSpec.IntValue BEHEMOTH_SLOTS;
    public static final ForgeConfigSpec.IntValue BEHEMOTH_UPGRADES;
    public static final ForgeConfigSpec.IntValue LUNAR_SILVER_SLOTS;
    public static final ForgeConfigSpec.IntValue LUNAR_SILVER_UPGRADES;
    public static final ForgeConfigSpec.IntValue SANGUINITE_SLOTS;
    public static final ForgeConfigSpec.IntValue SANGUINITE_UPGRADES;
    public static final ForgeConfigSpec.IntValue SELENITE_SLOTS;
    public static final ForgeConfigSpec.IntValue SELENITE_UPGRADES;
    public static final ForgeConfigSpec.IntValue HELIORITE_SLOTS;
    public static final ForgeConfigSpec.IntValue HELIORITE_UPGRADES;
    public static final ForgeConfigSpec.IntValue VESH_SLOTS;
    public static final ForgeConfigSpec.IntValue VESH_UPGRADES;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Enderite Backpack (the Netherite one has 120 slots / 7 upgrades by default)").push("enderiteBackpack");
        ENDERITE_SLOTS = b.defineInRange("inventorySlotCount", 140, 1, 512);
        ENDERITE_UPGRADES = b.defineInRange("upgradeSlotCount", 8, 0, 10);
        b.pop();
        b.comment("Behemoth Backpack").push("behemothBackpack");
        BEHEMOTH_SLOTS = b.defineInRange("inventorySlotCount", 160, 1, 512);
        BEHEMOTH_UPGRADES = b.defineInRange("upgradeSlotCount", 8, 0, 10);
        b.pop();
        b.comment("Lunar Silver Backpack").push("lunarSilverBackpack");
        LUNAR_SILVER_SLOTS = b.defineInRange("inventorySlotCount", 180, 1, 512);
        LUNAR_SILVER_UPGRADES = b.defineInRange("upgradeSlotCount", 9, 0, 10);
        b.pop();
        b.comment("Sanguinite Backpack").push("sanguiniteBackpack");
        SANGUINITE_SLOTS = b.defineInRange("inventorySlotCount", 200, 1, 512);
        SANGUINITE_UPGRADES = b.defineInRange("upgradeSlotCount", 9, 0, 10);
        b.pop();
        b.comment("Selenite Backpack").push("seleniteBackpack");
        SELENITE_SLOTS = b.defineInRange("inventorySlotCount", 220, 1, 512);
        SELENITE_UPGRADES = b.defineInRange("upgradeSlotCount", 10, 0, 10);
        b.pop();
        b.comment("Heliorite Backpack").push("helioriteBackpack");
        HELIORITE_SLOTS = b.defineInRange("inventorySlotCount", 240, 1, 512);
        HELIORITE_UPGRADES = b.defineInRange("upgradeSlotCount", 10, 0, 10);
        b.pop();
        b.comment("Backpack of Vesh (the greatest)").push("veshBackpack");
        VESH_SLOTS = b.defineInRange("inventorySlotCount", 280, 1, 512);
        VESH_UPGRADES = b.defineInRange("upgradeSlotCount", 10, 0, 10);
        b.pop();
        SPEC = b.build();
    }

    private BBConfig() {}
}
