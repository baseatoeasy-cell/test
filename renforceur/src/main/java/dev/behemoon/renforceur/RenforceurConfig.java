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

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Cost of ONE reinforcement (one item). Set a count to 0 to remove that ingredient.").push("cost");
        LEVELS = b.comment("Experience levels taken from the player").defineInRange("levels", 30, 0, 1000);
        FIRST_ITEM = b.comment("First ingredient (item id)").define("firstItem", "behemothmoon:behemoth_ingot");
        FIRST_COUNT = b.defineInRange("firstCount", 2, 0, 64);
        SECOND_ITEM = b.comment("Second ingredient (item id)").define("secondItem", "minecraft:nether_star");
        SECOND_COUNT = b.defineInRange("secondCount", 1, 0, 64);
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

    public static Reinforcement.Cost cost() {
        Item a = item(FIRST_ITEM.get());
        Item b = item(SECOND_ITEM.get());
        return new Reinforcement.Cost(LEVELS.get(),
                a, a == Items.AIR ? 0 : FIRST_COUNT.get(),
                b, b == Items.AIR ? 0 : SECOND_COUNT.get());
    }
}
