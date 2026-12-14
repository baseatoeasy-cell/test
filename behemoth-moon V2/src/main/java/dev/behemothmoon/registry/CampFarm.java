package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.camp.RegionAnvil;
import dev.behemothmoon.camp.RegionFire;
import dev.behemothmoon.camp.TemperPress;
import dev.behemothmoon.camp.Tempering;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * v2.29.0 - the end-game workshops (Alexandre's zip "Behemoon-Ateliers-Claude", boards 01 and 02), lot 1: the three
 * regional camp fires, the four regional anvils (the Eclipsy anvil became the Heliorite anvil, Alexandre 14/12) and the
 * tempering press with its four plates; the new spoils they need (Vesh scales from the Drake, the Lava Golem's heart
 * and basalt fragments).
 */
public final class CampFarm {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BehemothMoon.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BehemothMoon.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, BehemothMoon.MOD_ID);

    private CampFarm() {
    }

    // ---------------------------------------------------------------- spoils
    public static final RegistryObject<Item> ECAILLE_VESH = ITEMS.register("ecaille_de_vesh", () -> new Item(new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> COEUR_GOLEM = ITEMS.register("coeur_de_lava_golem", () -> new Item(new Item.Properties().fireResistant().stacksTo(16)));
    public static final RegistryObject<Item> FRAGMENT_BASALTE = ITEMS.register("fragment_de_basalte", () -> new Item(new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> PLAQUE_1 = ITEMS.register("plaque_trempe_1", () -> new Tempering.Plate(1, new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> PLAQUE_2 = ITEMS.register("plaque_trempe_2", () -> new Tempering.Plate(2, new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> PLAQUE_3 = ITEMS.register("plaque_trempe_3", () -> new Tempering.Plate(3, new Item.Properties().stacksTo(16).fireResistant()));
    public static final RegistryObject<Item> PLAQUE_4 = ITEMS.register("plaque_trempe_4", () -> new Tempering.Plate(4, new Item.Properties().stacksTo(16).fireResistant()));

    // ---------------------------------------------------------------- fires
    private static BlockBehaviour.Properties fire(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).strength(2.0F).sound(SoundType.WOOD).noOcclusion()
                .lightLevel(s -> s.getValue(RegionFire.FireBlock.LIT) ? 15 : 0);
    }

    public static final RegistryObject<Block> FEU_VAL = BLOCKS.register("feu_val", () -> new RegionFire.FireBlock(RegionFire.Region.VAL, fire(MapColor.COLOR_LIGHT_GREEN)));
    public static final RegistryObject<Block> FEU_CROISSANTS = BLOCKS.register("feu_croissants", () -> new RegionFire.FireBlock(RegionFire.Region.CROISSANTS, fire(MapColor.COLOR_PURPLE)));
    public static final RegistryObject<Block> FEU_LEGION = BLOCKS.register("feu_legion", () -> new RegionFire.FireBlock(RegionFire.Region.LEGION, fire(MapColor.COLOR_RED)));
    public static final RegistryObject<Item> FEU_VAL_ITEM = ITEMS.register("feu_val", () -> new BlockItem(FEU_VAL.get(), new Item.Properties()));
    public static final RegistryObject<Item> FEU_CROISSANTS_ITEM = ITEMS.register("feu_croissants", () -> new BlockItem(FEU_CROISSANTS.get(), new Item.Properties()));
    public static final RegistryObject<Item> FEU_LEGION_ITEM = ITEMS.register("feu_legion", () -> new BlockItem(FEU_LEGION.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<RegionFire.FireEntity>> FEU_BE = BLOCK_ENTITIES.register("feu_regional",
            () -> BlockEntityType.Builder.of(RegionFire.FireEntity::new, FEU_VAL.get(), FEU_CROISSANTS.get(), FEU_LEGION.get()).build(null));

    // ---------------------------------------------------------------- anvils
    private static BlockBehaviour.Properties anvil(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).requiresCorrectToolForDrops().strength(5.0F, 1200.0F).sound(SoundType.ANVIL).noOcclusion();
    }

    public static final RegistryObject<Block> ENCLUME_SELENITE = BLOCKS.register("enclume_selenite", () -> new RegionAnvil.AnvilBlock(RegionAnvil.Kind.SELENITE, anvil(MapColor.COLOR_LIGHT_GREEN)));
    public static final RegistryObject<Block> ENCLUME_ARGENT = BLOCKS.register("enclume_argent_lunaire", () -> new RegionAnvil.AnvilBlock(RegionAnvil.Kind.ARGENT, anvil(MapColor.COLOR_PURPLE)));
    public static final RegistryObject<Block> ENCLUME_SANGUINITE = BLOCKS.register("enclume_sanguinite", () -> new RegionAnvil.AnvilBlock(RegionAnvil.Kind.SANGUINITE, anvil(MapColor.COLOR_BLACK)));
    public static final RegistryObject<Block> ENCLUME_HELIORITE = BLOCKS.register("enclume_heliorite", () -> new RegionAnvil.AnvilBlock(RegionAnvil.Kind.HELIORITE, anvil(MapColor.GOLD)));
    public static final RegistryObject<Item> ENCLUME_SELENITE_ITEM = ITEMS.register("enclume_selenite", () -> new RegionAnvil.AnvilItem(ENCLUME_SELENITE.get(), new Item.Properties()));
    public static final RegistryObject<Item> ENCLUME_ARGENT_ITEM = ITEMS.register("enclume_argent_lunaire", () -> new RegionAnvil.AnvilItem(ENCLUME_ARGENT.get(), new Item.Properties()));
    public static final RegistryObject<Item> ENCLUME_SANGUINITE_ITEM = ITEMS.register("enclume_sanguinite", () -> new RegionAnvil.AnvilItem(ENCLUME_SANGUINITE.get(), new Item.Properties()));
    public static final RegistryObject<Item> ENCLUME_HELIORITE_ITEM = ITEMS.register("enclume_heliorite", () -> new RegionAnvil.AnvilItem(ENCLUME_HELIORITE.get(), new Item.Properties().fireResistant()));
    public static final RegistryObject<MenuType<RegionAnvil.Menu>> ENCLUME_MENU = MENUS.register("enclume_regionale",
            () -> IForgeMenuType.create((id, inv, buf) -> new RegionAnvil.Menu(id, inv, net.minecraft.world.inventory.ContainerLevelAccess.NULL, RegionAnvil.Kind.values()[buf.readByte()])));

    // ---------------------------------------------------------------- the tempering press
    public static final RegistryObject<Block> PRESSE = BLOCKS.register("presse_trempe", () -> new TemperPress.PressBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops().strength(4.0F, 12.0F).sound(SoundType.METAL).noOcclusion()));
    public static final RegistryObject<Item> PRESSE_ITEM = ITEMS.register("presse_trempe", () -> new BlockItem(PRESSE.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<TemperPress.PressEntity>> PRESSE_BE = BLOCK_ENTITIES.register("presse_trempe",
            () -> BlockEntityType.Builder.of(TemperPress.PressEntity::new, PRESSE.get()).build(null));
    public static final RegistryObject<MenuType<TemperPress.PressMenu>> PRESSE_MENU = MENUS.register("presse_trempe",
            () -> new MenuType<>(TemperPress.PressMenu::new, FeatureFlags.VANILLA_SET));
}
