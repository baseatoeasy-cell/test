package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.item.LunarAlmanacItem;
import dev.behemothmoon.item.LunarHourglassItem;
import dev.behemothmoon.item.LunarSealItem;
import dev.behemothmoon.item.BehemothMaterials;
import dev.behemothmoon.item.BehemothWarhammerItem;
import dev.behemothmoon.item.TooltipItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.SwordItem;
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

    // ------------------------------------------------------------------ Behemoth arsenal

    /** Dropped by the Behemoth Moon's mobs. */
    public static final RegistryObject<Item> BEHEMOTH_SHARD = ITEMS.register("behemoth_shard",
            () -> new TooltipItem(new Item.Properties().rarity(Rarity.UNCOMMON).fireResistant(), "item.behemothmoon.behemoth_shard.desc", false));
    /** 4 shards + 1 netherite ingot. */
    public static final RegistryObject<Item> BEHEMOTH_INGOT = ITEMS.register("behemoth_ingot",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE).fireResistant()));

    /** 1 + 5 (tier) + 10 = 16 attack damage. */
    public static final RegistryObject<Item> BEHEMOTH_SWORD = ITEMS.register("behemoth_sword",
            () -> new SwordItem(BehemothMaterials.BehemothTier.INSTANCE, 10, -2.4F, new Item.Properties().rarity(Rarity.RARE).fireResistant()));
    /** 1 + 5 (tier) + 19 = 25 attack damage. */
    public static final RegistryObject<Item> BEHEMOTH_WARHAMMER = ITEMS.register("behemoth_warhammer",
            () -> new BehemothWarhammerItem(BehemothMaterials.BehemothTier.INSTANCE, 19, -3.3F, new Item.Properties().rarity(Rarity.RARE).fireResistant()));
    public static final RegistryObject<Item> BEHEMOTH_HELMET = armor("behemoth_helmet", ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> BEHEMOTH_CHESTPLATE = armor("behemoth_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> BEHEMOTH_LEGGINGS = armor("behemoth_leggings", ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> BEHEMOTH_BOOTS = armor("behemoth_boots", ArmorItem.Type.BOOTS);

    public static final RegistryObject<Item> BEHEMOTH_BLOCK = ITEMS.register("behemoth_block",
            () -> new BlockItem(ModBlocks.BEHEMOTH_BLOCK.get(), new Item.Properties().rarity(Rarity.RARE).fireResistant()));
    public static final RegistryObject<Item> METEOR_BEACON = ITEMS.register("meteor_beacon",
            () -> new BlockItem(ModBlocks.METEOR_BEACON.get(), new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    // ------------------------------------------------------------------ Behemoth mobs (only from eggs for now)

    public static final RegistryObject<Item> BEHEMOTH_RAVAGER_SPAWN_EGG = ITEMS.register("behemoth_ravager_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.BEHEMOTH_RAVAGER, 0x2B2733, 0xB54DFF, new Item.Properties()));
    public static final RegistryObject<Item> BEHEMOTH_RAVAGER_MINION_SPAWN_EGG = ITEMS.register("behemoth_ravager_minion_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.BEHEMOTH_RAVAGER_MINION, 0x57505F, 0xFF8FE8, new Item.Properties()));
    public static final RegistryObject<Item> BEHEMOTH_BURROWER_SPAWN_EGG = ITEMS.register("behemoth_burrower_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.BEHEMOTH_BURROWER, 0x3A2A44, 0xA34CF0, new Item.Properties()));
    public static final RegistryObject<Item> BEHEMOTH_DEEP_BURROWER_SPAWN_EGG = ITEMS.register("behemoth_deep_burrower_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.BEHEMOTH_DEEP_BURROWER, 0x1F1826, 0xC46BFF, new Item.Properties()));
    public static final RegistryObject<Item> BEHEMOTH_BURROWER_FRAGMENT_SPAWN_EGG = ITEMS.register("behemoth_burrower_fragment_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.BEHEMOTH_BURROWER_FRAGMENT, 0x5D4A6A, 0xF4DCFF, new Item.Properties()));
    public static final RegistryObject<Item> BEHEMOTH_STALKER_SPAWN_EGG = ITEMS.register("behemoth_stalker_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.BEHEMOTH_STALKER, 0x6E3592, 0xFF5AB0, new Item.Properties()));

    private static RegistryObject<Item> armor(String name, ArmorItem.Type type) {
        return ITEMS.register(name, () -> new dev.behemothmoon.item.BehemothArmorItem(BehemothMaterials.BehemothArmor.INSTANCE, type,
                new Item.Properties().rarity(Rarity.RARE).fireResistant()));
    }

    public static void onBuildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(LUNAR_ALMANAC);
            event.accept(LUNAR_HOURGLASS);
            event.accept(BLANK_LUNAR_SEAL);
            SEALS.forEach(event::accept);
            event.accept(METEOR_BEACON);
        }
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(BEHEMOTH_SWORD);
            event.accept(BEHEMOTH_WARHAMMER);
            event.accept(BEHEMOTH_HELMET);
            event.accept(BEHEMOTH_CHESTPLATE);
            event.accept(BEHEMOTH_LEGGINGS);
            event.accept(BEHEMOTH_BOOTS);
        }
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(BEHEMOTH_RAVAGER_SPAWN_EGG);
            event.accept(BEHEMOTH_RAVAGER_MINION_SPAWN_EGG);
            event.accept(BEHEMOTH_STALKER_SPAWN_EGG);
            event.accept(BEHEMOTH_BURROWER_SPAWN_EGG);
            event.accept(BEHEMOTH_DEEP_BURROWER_SPAWN_EGG);
            event.accept(BEHEMOTH_BURROWER_FRAGMENT_SPAWN_EGG);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(BEHEMOTH_SHARD);
            event.accept(BEHEMOTH_INGOT);
            event.accept(BEHEMOTH_BLOCK);
        }
    }

    private ModItems() {
    }
}
