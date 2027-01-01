package dev.behemoon.ironworks;

import net.minecraftforge.common.ForgeConfigSpec;

/** config/behemoon_ironworks-common.toml */
public final class IWConfig {

    public static final ForgeConfigSpec SPEC;
    /** Ticks a furnace needs for one operation (an item that takes 200 ticks in a normal furnace). */
    public static final ForgeConfigSpec.IntValue[] TICKS = new ForgeConfigSpec.IntValue[Tier.values().length];
    /** Items cooked by one operation. */
    public static final ForgeConfigSpec.IntValue[] BATCH = new ForgeConfigSpec.IntValue[Tier.values().length];
    public static final ForgeConfigSpec.IntValue[] GENERATION = new ForgeConfigSpec.IntValue[Tier.values().length];

    public static final ForgeConfigSpec.DoubleValue SANGUINITE_ORE_BONUS;
    public static final ForgeConfigSpec.DoubleValue HELIORITE_ORE_BONUS;
    public static final ForgeConfigSpec.IntValue SELENITE_RADIUS;
    public static final ForgeConfigSpec.IntValue SELENITE_XP;
    public static final ForgeConfigSpec.IntValue MAGNET_RADIUS;
    public static final ForgeConfigSpec.IntValue REFILL_RADIUS;
    public static final ForgeConfigSpec.DoubleValue REPAIR;
    public static final ForgeConfigSpec.BooleanValue HELIORITE_KEEPS_LOADED;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("furnaces");
        for (Tier tier : Tier.values()) {
            b.push(tier.id);
            TICKS[tier.ordinal()] = b.comment("Ticks for one operation (Netherite Furnace of Iron Furnaces: 5)").defineInRange("ticks", tier.ticks, 1, 200);
            BATCH[tier.ordinal()] = b.comment("Items cooked by one operation").defineInRange("items", tier.batch, 1, 64);
            GENERATION[tier.ordinal()] = b.comment("RF a tick with the Generator Augment (Netherite Furnace: 1000)").defineInRange("generation", tier.generation, 1, 100000);
            b.pop();
        }
        SANGUINITE_ORE_BONUS = b.comment("Sanguinite and Selenite: what is added to ores and raw ores (0.5 = 50% more)").defineInRange("sanguiniteOreBonus", 0.5D, 0.0D, 4.0D);
        HELIORITE_ORE_BONUS = b.comment("Heliorite: what is added to ores and raw ores (1.0 = twice as many)").defineInRange("helioriteOreBonus", 1.0D, 0.0D, 4.0D);
        SELENITE_RADIUS = b.comment("Selenite and Heliorite: the furnaces within this many blocks cook twice as fast (0 = off)").defineInRange("seleniteRadius", 8, 0, 16);
        SELENITE_XP = b.comment("Selenite and Heliorite: how many times the experience").defineInRange("seleniteXp", 3, 1, 10);
        b.pop();
        b.push("chests");
        MAGNET_RADIUS = b.comment("Lunar Silver and above: dropped items come from this many blocks around (0 = off)").defineInRange("magnetRadius", 8, 0, 32);
        REFILL_RADIUS = b.comment("Sanguinite and above: the owner's hotbar is refilled within this many blocks (0 = off)").defineInRange("refillRadius", 16, 0, 64);
        REPAIR = b.comment("Selenite and above: part of their durability that the stored tools, weapons and armors get back every second").defineInRange("repair", 0.02D, 0.0D, 1.0D);
        HELIORITE_KEEPS_LOADED = b.comment("Heliorite: the chest keeps its own chunk loaded, so that it can always be opened from afar").define("helioriteKeepsItsChunkLoaded", true);
        b.pop();
        SPEC = b.build();
    }

    private IWConfig() {
    }
}
