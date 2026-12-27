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

    /** The last one: Khar'Zuul's own (only those who have beaten him can break it). */
    public static final RegistryObject<Item> SEAL_VESH_MOON = seal("vesh_moon", BehemothMoon.MOD_ID, Rarity.EPIC, true);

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
    /** v2.36.0 - the scout's lantern, put out, a shard of a scarlet blade in its glass (val/Eclaireuse). */
    public static final RegistryObject<Item> LANTERNE_ETEINTE = ITEMS.register("lanterne_eteinte", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant()) {
        @Override
        public void appendHoverText(net.minecraft.world.item.ItemStack s, net.minecraft.world.level.Level l, java.util.List<net.minecraft.network.chat.Component> t, net.minecraft.world.item.TooltipFlag f) {
            t.add(net.minecraft.network.chat.Component.translatable("item.behemothmoon.lanterne_eteinte.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY, net.minecraft.ChatFormatting.ITALIC));
        }
    });
    /** v2.36.0 - the vigil stones (block/VeilleBlock). */
    static {
        for (var v : new Object[][]{{"veille_de_korvath", 0}, {"veille_d_ysmera", 1}, {"veille_du_chef", 2}, {"veille_de_thalven", 3}, {"veille_de_khar_zuul", 4}}) {
            ITEMS.register((String) v[0], () -> new BlockItem(switch ((int) v[1]) {
                case 0 -> ModBlocks.VEILLE_KORVATH.get();
                case 1 -> ModBlocks.VEILLE_YSMERA.get();
                case 2 -> ModBlocks.VEILLE_CHEF.get();
                case 4 -> ModBlocks.VEILLE_KHAR_ZUUL.get();
                default -> ModBlocks.VEILLE_THALVEN.get();
            }, new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
        }
    }
    /** v2.41.0 - the round stones (ronde/PierreDeRonde). */
    public static final RegistryObject<Item> RONDE_LEGION = ITEMS.register("pierre_de_ronde_legion",
            () -> new dev.behemothmoon.ronde.PierreDeRonde.Objet(ModBlocks.RONDE_LEGION.get(), new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> RONDE_VAL = ITEMS.register("pierre_de_ronde_val",
            () -> new dev.behemothmoon.ronde.PierreDeRonde.Objet(ModBlocks.RONDE_VAL.get(), new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
    /** Khar'Zuul in stone: he leaves it when his door closes. */
    public static final RegistryObject<Item> STATUE_KHAR_ZUUL = ITEMS.register("statue_de_khar_zuul",
            () -> new dev.behemothmoon.block.StatueBlock.Objet(ModBlocks.STATUE_KHAR_ZUUL.get(), new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> STATUE_FENWILLOW = ITEMS.register("statue_de_fenwillow",
            () -> new dev.behemothmoon.block.FenwillowBlock.Objet(ModBlocks.STATUE_FENWILLOW.get(), new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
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

    // ------------------------------------------------------------------ Selenian (v2.5: the Emissary)

    public static final RegistryObject<Item> SELENITE = ITEMS.register("selenite",
            () -> new net.minecraft.world.item.BlockItem(ModBlocks.SELENITE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SELENIAN_METEORITE = ITEMS.register("selenian_meteorite",
            () -> new net.minecraft.world.item.BlockItem(ModBlocks.SELENIAN_METEORITE.get(), new Item.Properties()));
    public static final RegistryObject<Item> POLISHED_SELENITE = ITEMS.register("polished_selenite",
            () -> new net.minecraft.world.item.BlockItem(ModBlocks.POLISHED_SELENITE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SELENITE_PILLAR = ITEMS.register("selenite_pillar",
            () -> new net.minecraft.world.item.BlockItem(ModBlocks.SELENITE_PILLAR.get(), new Item.Properties()));
    public static final RegistryObject<Item> SELENIAN_ALTAR = ITEMS.register("selenian_altar",
            () -> new net.minecraft.world.item.BlockItem(ModBlocks.SELENIAN_ALTAR.get(), new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> LUNAR_STONE = ITEMS.register("lunar_stone",
            () -> new net.minecraft.world.item.BlockItem(ModBlocks.LUNAR_STONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> REGOLITH = ITEMS.register("regolith",
            () -> new net.minecraft.world.item.BlockItem(ModBlocks.REGOLITH.get(), new Item.Properties()));
    public static final RegistryObject<Item> SCARLET_ASH = ITEMS.register("scarlet_ash",
            () -> new net.minecraft.world.item.BlockItem(ModBlocks.SCARLET_ASH.get(), new Item.Properties()));
    /** The story of Behemoon, given by the Selenian Emissary. */
    public static final RegistryObject<Item> CHRONICLES_OF_BEHEMOON = ITEMS.register("chronicles_of_behemoon",
            () -> new dev.behemothmoon.item.ChroniclesItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    /** Given by the Selenian Emissary: the heart of the altar that leads to Behemoon. */
    public static final RegistryObject<Item> SELENIAN_HEART = ITEMS.register("selenian_heart",
            () -> new dev.behemothmoon.item.SelenianHeartItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> SELENIAN_EMISSARY_SPAWN_EGG = ITEMS.register("selenian_emissary_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.SELENIAN_EMISSARY, 0x57C9B8, 0xD9AD45, new Item.Properties()));
    public static final RegistryObject<Item> CRESCENT_EXPLORER_SPAWN_EGG = ITEMS.register("crescent_explorer_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.CRESCENT_EXPLORER, 0x40206E, 0xE9DCFF, new Item.Properties()));

    public static final RegistryObject<Item> CRESCENT_TRAVELLER_SPAWN_EGG = ITEMS.register("crescent_traveller_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.CRESCENT_TRAVELLER, 0x4A3A5E, 0xC58CFF, new Item.Properties()));
    public static final RegistryObject<Item> CRESCENT_MAGE_SPAWN_EGG = ITEMS.register("crescent_mage_spawn_egg",
            () -> new net.minecraftforge.common.ForgeSpawnEggItem(ModEntities.CRESCENT_MAGE, 0x23184A, 0xCDB8FF, new Item.Properties()));

    public static void onBuildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(LUNAR_ALMANAC);
            event.accept(LUNAR_HOURGLASS);
            event.accept(BLANK_LUNAR_SEAL);
            SEALS.forEach(event::accept);
            event.accept(METEOR_BEACON);
            event.accept(CHRONICLES_OF_BEHEMOON);
            event.accept(SELENIAN_HEART);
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
            event.accept(SELENIAN_EMISSARY_SPAWN_EGG);
            event.accept(CRESCENT_EXPLORER_SPAWN_EGG);
            event.accept(CRESCENT_TRAVELLER_SPAWN_EGG);
            event.accept(CRESCENT_MAGE_SPAWN_EGG);
            dev.behemothmoon.registry.ModCreatures.SPAWN_EGGS.values().forEach(event::accept);
        }
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(SELENITE);
            event.accept(SELENIAN_METEORITE);
            event.accept(POLISHED_SELENITE);
            event.accept(SELENITE_PILLAR);
        }
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(SELENIAN_ALTAR);
            event.accept(LUNAR_STONE);
            event.accept(REGOLITH);
            event.accept(SCARLET_ASH);
        }
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            BehemoonBlocks.NATURAL.forEach(event::accept);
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
