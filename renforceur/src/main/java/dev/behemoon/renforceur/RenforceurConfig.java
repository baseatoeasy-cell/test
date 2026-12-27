package dev.behemoon.renforceur;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.registries.ForgeRegistries;

public final class RenforceurConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue LEVELS;
    public static final ForgeConfigSpec.ConfigValue<String> FIRST_ITEM;
    public static final ForgeConfigSpec.IntValue FIRST_COUNT;
    public static final ForgeConfigSpec.ConfigValue<String> SECOND_ITEM;
    public static final ForgeConfigSpec.IntValue SECOND_COUNT;
    // 1.3.0: Behemoon's gear is accepted, for a smaller gain and a much higher price (Alexandre, 27/12)
    public static final ForgeConfigSpec.IntValue BEHEMOON_BONUS, BEHEMOON_LEVELS, BEHEMOON_FIRST_COUNT, BEHEMOON_SECOND_COUNT;
    public static final ForgeConfigSpec.ConfigValue<String> BEHEMOON_FIRST_ITEM, BEHEMOON_SECOND_ITEM;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Cost of ONE reinforcement (one item). Set a count to 0 to remove that ingredient.").push("cost");
        LEVELS = b.comment("Experience levels taken from the player").defineInRange("levels", 30, 0, 1000);
        FIRST_ITEM = b.comment("First ingredient (item id)").define("firstItem", "behemothmoon:behemoth_ingot");
        FIRST_COUNT = b.defineInRange("firstCount", 2, 0, 64);
        SECOND_ITEM = b.comment("Second ingredient (item id)").define("secondItem", "minecraft:nether_star");
        SECOND_COUNT = b.defineInRange("secondCount", 1, 0, 64);
        b.pop();
        b.comment("Gear from Behemoth Moon (and any item named after the Behemoth): what it gains, and its own cost.").push("behemoon");
        BEHEMOON_BONUS = b.comment("Percent added to every stat and to the durability (100 = doubled like the others, 0 = refused)").defineInRange("bonusPercent", 50, 0, 100);
        BEHEMOON_LEVELS = b.comment("Experience levels (1.3.1: new names, so that the new price replaces the old one in an existing file)").defineInRange("priceLevels", 300, 0, 10000);
        BEHEMOON_FIRST_ITEM = b.define("firstItem", "behemothmoon:heliorite");
        BEHEMOON_FIRST_COUNT = b.defineInRange("priceFirstCount", 32, 0, 64);
        BEHEMOON_SECOND_ITEM = b.define("secondItem", "behemothmoon:syrkha_crystal");
        BEHEMOON_SECOND_COUNT = b.defineInRange("priceSecondCount", 4, 0, 64);
        b.pop();
        SPEC = b.build();
    }

    private RenforceurConfig() {}

    static Item item(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return Items.AIR;
        Item item = ForgeRegistries.ITEMS.getValue(rl);
        return item == null ? Items.AIR : item;
    }

    public static Reinforcement.Cost cost(boolean behemoon) {
        Item a = item((behemoon ? BEHEMOON_FIRST_ITEM : FIRST_ITEM).get());
        Item b = item((behemoon ? BEHEMOON_SECOND_ITEM : SECOND_ITEM).get());
        return new Reinforcement.Cost((behemoon ? BEHEMOON_LEVELS : LEVELS).get(),
                a, a == Items.AIR ? 0 : (behemoon ? BEHEMOON_FIRST_COUNT : FIRST_COUNT).get(),
                b, b == Items.AIR ? 0 : (behemoon ? BEHEMOON_SECOND_COUNT : SECOND_COUNT).get());
    }
}
