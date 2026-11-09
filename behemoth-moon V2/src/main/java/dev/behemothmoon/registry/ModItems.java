package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.item.LunarAlmanacItem;
import dev.behemothmoon.item.LunarHourglassItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);

    /** Shows past and upcoming moons (Enhanced Celestials' and the Behemoth Moon) and Happy Days. */
    public static final RegistryObject<Item> LUNAR_ALMANAC = ITEMS.register("lunar_almanac",
            () -> new LunarAlmanacItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    /** Shows how long the current moon / Happy Day still lasts. */
    public static final RegistryObject<Item> LUNAR_HOURGLASS = ITEMS.register("lunar_hourglass",
            () -> new LunarHourglassItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static void onBuildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(LUNAR_ALMANAC);
            event.accept(LUNAR_HOURGLASS);
        }
    }

    private ModItems() {
    }
}
