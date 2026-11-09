package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.item.LunarAlmanacItem;
import dev.behemothmoon.item.LunarHourglassItem;
import dev.behemothmoon.item.LunarSealItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

public final class ModItems {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);

    /** Shows past and upcoming moons (Enhanced Celestials' and the Behemoth Moon) and Happy Days. */
    public static final RegistryObject<Item> LUNAR_ALMANAC = ITEMS.register("lunar_almanac",
            () -> new LunarAlmanacItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    /** Shows how long the current moon / Happy Day still lasts. */
    public static final RegistryObject<Item> LUNAR_HOURGLASS = ITEMS.register("lunar_hourglass",
            () -> new LunarHourglassItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    /** Crafting base of every Lunar Seal. */
    public static final RegistryObject<Item> BLANK_LUNAR_SEAL = ITEMS.register("blank_lunar_seal",
            () -> new Item(new Item.Properties().stacksTo(16)));

    /** One seal per moon, from the gentlest to the Behemoth (order = crafting difficulty). */
    public static final List<RegistryObject<Item>> SEALS = new ArrayList<>();
    public static final RegistryObject<Item> SEAL_SUPER_MOON = seal("super_moon", "enhancedcelestials", Rarity.COMMON, false);
    public static final RegistryObject<Item> SEAL_HARVEST_MOON = seal("harvest_moon", "enhancedcelestials", Rarity.COMMON, false);
    public static final RegistryObject<Item> SEAL_BLUE_MOON = seal("blue_moon", "enhancedcelestials", Rarity.UNCOMMON, false);
    public static final RegistryObject<Item> SEAL_BLOOD_MOON = seal("blood_moon", "enhancedcelestials", Rarity.UNCOMMON, false);
    public static final RegistryObject<Item> SEAL_SUPER_HARVEST_MOON = seal("super_harvest_moon", "enhancedcelestials", Rarity.RARE, true);
    public static final RegistryObject<Item> SEAL_SUPER_BLUE_MOON = seal("super_blue_moon", "enhancedcelestials", Rarity.RARE, true);
    public static final RegistryObject<Item> SEAL_SUPER_BLOOD_MOON = seal("super_blood_moon", "enhancedcelestials", Rarity.RARE, true);
    public static final RegistryObject<Item> SEAL_BEHEMOTH_MOON = seal("behemoth_moon", BehemothMoon.MOD_ID, Rarity.EPIC, true);

    private static RegistryObject<Item> seal(String moon, String namespace, Rarity rarity, boolean foil) {
        RegistryObject<Item> item = ITEMS.register("seal_" + moon, () -> new LunarSealItem(
                new Item.Properties().stacksTo(16).rarity(rarity), new ResourceLocation(namespace, moon), foil));
        SEALS.add(item);
        return item;
    }

    public static void onBuildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(LUNAR_ALMANAC);
            event.accept(LUNAR_HOURGLASS);
            event.accept(BLANK_LUNAR_SEAL);
            SEALS.forEach(event::accept);
        }
    }

    private ModItems() {
    }
}
