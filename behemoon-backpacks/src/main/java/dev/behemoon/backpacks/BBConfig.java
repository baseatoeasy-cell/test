package dev.behemoon.backpacks;

import net.minecraftforge.common.ForgeConfigSpec;

public final class BBConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue ENDERITE_SLOTS;
    public static final ForgeConfigSpec.IntValue ENDERITE_UPGRADES;
    public static final ForgeConfigSpec.IntValue BEHEMOTH_SLOTS;
    public static final ForgeConfigSpec.IntValue BEHEMOTH_UPGRADES;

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
        SPEC = b.build();
    }

    private BBConfig() {}
}
