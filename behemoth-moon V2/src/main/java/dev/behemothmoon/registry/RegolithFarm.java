package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.farm.BaliseDePlongeeBlock;
import dev.behemothmoon.farm.MangeoireBlock;
import dev.behemothmoon.farm.OrgeBlock;
import dev.behemothmoon.farm.PrunellierBlock;
import dev.behemothmoon.farm.RegolithItems;
import dev.behemothmoon.farm.VarechCultiveBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowlFoodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * v2.23.0 - the Mers de Regolithe's terraces, husbandry and fishing (delivery "Les terrasses du Croissant" V02,
 * Integration/Donnees-Regolithe-v02.json): Seigle des embruns, Prunellier du Croissant, cultivated Varech du Croissant,
 * the Mangeoire, the five fish of the Croissant raw and cooked, the Sautefaille's meat and hide, the wildlife's goods
 * and their uses (Voile de traversee, Sifflet de rappel, Harnais, Grappin de plongee, Palmes des criques, Balise de
 * plongee). Foods feed more than the Overworld's and give a short effect (Alexandre's rule for Behemoon's foods,
 * 09/12), so they are worth growing and catching.
 */
public final class RegolithFarm {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BehemothMoon.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);

    /** Coral blocks marking a reef for the fishing (regolith and opal coral). */
    /** v2.24.0 - a filled Mangeoire is a point of interest: the Picore-lunes find it from 24 blocks. */
    public static final DeferredRegister<net.minecraft.world.entity.ai.village.poi.PoiType> POIS =
            DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, BehemothMoon.MOD_ID);
    public static final TagKey<net.minecraft.world.level.block.Block> REEFS = TagKey.create(Registries.BLOCK, new ResourceLocation(BehemothMoon.MOD_ID, "recifs_regolithe"));
    /** The Croissant's raw fish (the Loup des iles takes them to be tamed, as the Overworld's raw fish). */
    public static final TagKey<Item> RAW_FISH = TagKey.create(Registries.ITEM, new ResourceLocation(BehemothMoon.MOD_ID, "poissons_crus_regolithe"));

    private RegolithFarm() {
    }

    private static BlockBehaviour.Properties crop() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().randomTicks().instabreak()
                .sound(SoundType.CROP).pushReaction(PushReaction.DESTROY);
    }

    private static FoodProperties food(int hunger, float saturation) {
        return new FoodProperties.Builder().nutrition(hunger).saturationMod(saturation).build();
    }

    private static FoodProperties fed(int hunger, float saturation, boolean meat, MobEffect effect, int ticks) {
        FoodProperties.Builder b = new FoodProperties.Builder().nutrition(hunger).saturationMod(saturation);
        if (meat) {
            b.meat();
        }
        b.effect(() -> new MobEffectInstance(effect, ticks, 0), 1.0F);
        return b.build();
    }

    private static RegistryObject<Item> item(String id) {
        return ITEMS.register(id, () -> new Item(new Item.Properties()));
    }

    // ---------------------------------------------------------------- Seigle des embruns (8 ages, farmland)
    public static final RegistryObject<Block> SEIGLE_CULTURE = BLOCKS.register("culture_seigle_embruns",
            () -> new OrgeBlock(crop(), () -> RegolithFarm.GRAINES_SEIGLE.get()));
    public static final RegistryObject<Item> GRAINES_SEIGLE = ITEMS.register("graines_seigle_embruns",
            () -> new ItemNameBlockItem(SEIGLE_CULTURE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SEIGLE = item("seigle_embruns");
    public static final RegistryObject<Item> PAIN = ITEMS.register("pain_des_embruns",
            () -> new Item(new Item.Properties().food(fed(7, 0.75F, false, MobEffects.WATER_BREATHING, 900))));
    public static final RegistryObject<Item> FOURRAGE = item("fourrage_des_iles");

    // ---------------------------------------------------------------- Prunellier du Croissant (5 ages, farmland)
    public static final RegistryObject<Block> PRUNELLIER = BLOCKS.register("prunellier_du_croissant",
            () -> new PrunellierBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().randomTicks()
                    .strength(0.2F).sound(SoundType.SWEET_BERRY_BUSH).pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Item> BOUTURE_PRUNELLIER = ITEMS.register("bouture_prunellier",
            () -> new ItemNameBlockItem(PRUNELLIER.get(), new Item.Properties()));
    public static final RegistryObject<Item> PRUNELLE = ITEMS.register("prunelle_du_croissant",
            () -> new Item(new Item.Properties().food(food(3, 0.4F))));
    public static final RegistryObject<Item> COMPOTE = ITEMS.register("compote_de_prunelles",
            () -> new BowlFoodItem(new Item.Properties().stacksTo(1).food(fed(7, 0.7F, false, MobEffects.REGENERATION, 160))));

    // ---------------------------------------------------------------- Varech du Croissant cultive (4 ages, under water)
    public static final RegistryObject<Block> VARECH_CULTIVE = BLOCKS.register("varech_du_croissant_cultive",
            () -> new VarechCultiveBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WATER).noCollission().randomTicks()
                    .instabreak().sound(SoundType.WET_GRASS).pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Item> BOUTURE_VARECH = ITEMS.register("bouture_varech_du_croissant",
            () -> new ItemNameBlockItem(VARECH_CULTIVE.get(), new Item.Properties()));
    public static final RegistryObject<Item> LAMELLE = ITEMS.register("lamelle_varech_du_croissant",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationMod(0.3F).fast().build())));
    public static final RegistryObject<Item> APPAT = item("appat_des_chenaux");

    // ---------------------------------------------------------------- the Mangeoire and the Balise de plongee
    public static final RegistryObject<Block> MANGEOIRE = BLOCKS.register("mangeoire_croissant",
            () -> new MangeoireBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<net.minecraft.world.entity.ai.village.poi.PoiType> MANGEOIRE_POI = POIS.register("mangeoire_garnie",
            () -> new net.minecraft.world.entity.ai.village.poi.PoiType(com.google.common.collect.ImmutableSet.copyOf(
                    MANGEOIRE.get().getStateDefinition().getPossibleStates().stream().filter(st -> st.getValue(MangeoireBlock.GARNIE)).toList()), 0, 1));
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.entity.ai.village.poi.PoiType> MANGEOIRE_POI_KEY =
            net.minecraft.resources.ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, BehemothMoon.id("mangeoire_garnie"));
    public static final RegistryObject<Item> MANGEOIRE_ITEM = ITEMS.register("mangeoire_croissant", () -> new BlockItem(MANGEOIRE.get(), new Item.Properties()));
    public static final RegistryObject<Block> BALISE = BLOCKS.register("balise_de_plongee",
            () -> new BaliseDePlongeeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.5F).sound(SoundType.COPPER)
                    .noOcclusion().lightLevel(s -> 7)));
    public static final RegistryObject<Item> BALISE_ITEM = ITEMS.register("balise_de_plongee", () -> new BlockItem(BALISE.get(), new Item.Properties()));

    // ---------------------------------------------------------------- the fishing of the Croissant (sheet 03)
    public static final RegistryObject<Item> GOBIE_CRU = ITEMS.register("gobie_des_greves_cru", () -> new Item(new Item.Properties().food(food(2, 0.2F))));
    public static final RegistryObject<Item> GOBIE_CUIT = ITEMS.register("gobie_des_greves_cuit",
            () -> new Item(new Item.Properties().food(fed(6, 0.7F, false, MobEffects.MOVEMENT_SPEED, 400))));
    public static final RegistryObject<Item> HARENG_CRU = ITEMS.register("hareng_de_brume_cru", () -> new Item(new Item.Properties().food(food(2, 0.25F))));
    public static final RegistryObject<Item> HARENG_CUIT = ITEMS.register("hareng_de_brume_cuit",
            () -> new Item(new Item.Properties().food(fed(7, 0.8F, false, MobEffects.DOLPHINS_GRACE, 400))));
    public static final RegistryObject<Item> CHABOT_CRU = ITEMS.register("chabot_du_corail_cru", () -> new Item(new Item.Properties().food(food(2, 0.2F))));
    public static final RegistryObject<Item> CHABOT_CUIT = ITEMS.register("chabot_du_corail_cuit",
            () -> new Item(new Item.Properties().food(fed(7, 0.8F, false, MobEffects.DAMAGE_RESISTANCE, 400))));
    public static final RegistryObject<Item> FUSANT_CRU = ITEMS.register("fusant_amethyste_cru", () -> new Item(new Item.Properties().food(food(3, 0.25F))));
    public static final RegistryObject<Item> FUSANT_CUIT = ITEMS.register("fusant_amethyste_cuit",
            () -> new Item(new Item.Properties().food(fed(8, 0.8F, false, MobEffects.NIGHT_VISION, 600))));
    public static final RegistryObject<Item> VOILIER_CRU = ITEMS.register("voilier_des_brisants_cru", () -> new Item(new Item.Properties().food(food(2, 0.2F))));
    public static final RegistryObject<Item> VOILIER_CUIT = ITEMS.register("voilier_des_brisants_cuit",
            () -> new Item(new Item.Properties().food(fed(8, 0.8F, false, MobEffects.SLOW_FALLING, 400))));

    // ---------------------------------------------------------------- the Sautefaille (sheet 02)
    public static final RegistryObject<Item> SAUTEFAILLE_CRU = ITEMS.register("sautefaille_cru",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationMod(0.3F).meat().build())));
    public static final RegistryObject<Item> SAUTEFAILLE_CUIT = ITEMS.register("sautefaille_cuit",
            () -> new Item(new Item.Properties().food(fed(9, 0.9F, true, MobEffects.JUMP, 600))));
    public static final RegistryObject<Item> PEAU = item("peau_de_sautefaille");

    // ---------------------------------------------------------------- the wildlife's goods (sheet 04)
    public static final RegistryObject<Item> PLUME = item("plume_lilas");
    public static final RegistryObject<Item> MEMBRANE_VOILE = item("membrane_de_voile");
    public static final RegistryObject<Item> ECLAT = item("eclat_de_mue");
    public static final RegistryObject<Item> VOILE_NACRE = item("voile_nacre");
    public static final RegistryObject<Item> DUVET = item("duvet_de_collerette");
    public static final RegistryObject<Item> TENDON = item("tendon_abyssal");
    public static final RegistryObject<Item> MEMBRANE_FENDECUME = item("membrane_de_fendecume");
    /** v2.24.0 - the sail set down like a banner: standing on a block, or hung on a wall. */
    public static final RegistryObject<Block> VOILE_POSEE = BLOCKS.register("voile_de_traversee_posee",
            () -> new dev.behemothmoon.farm.VoileDecoBlock(BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                    .noCollission().strength(0.8F).sound(SoundType.WOOL).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY), false));
    public static final RegistryObject<Block> VOILE_MURALE = BLOCKS.register("voile_de_traversee_murale",
            () -> new dev.behemothmoon.farm.VoileDecoBlock(BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                    .noCollission().strength(0.8F).sound(SoundType.WOOL).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
                    .lootFrom(VOILE_POSEE), true));
    public static final RegistryObject<Item> VOILE = ITEMS.register("voile_de_traversee",
            () -> new RegolithItems.Sail(VOILE_POSEE.get(), VOILE_MURALE.get(), new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SIFFLET = ITEMS.register("sifflet_de_rappel", () -> new RegolithItems.Whistle(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> HARNAIS = ITEMS.register("harnais_du_croissant", () -> new RegolithItems.Harness(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> GRAPPIN = ITEMS.register("grappin_de_plongee", () -> new RegolithItems.Grapple(new Item.Properties().durability(128)));
    public static final RegistryObject<Item> PALMES = ITEMS.register("palmes_des_criques", RegolithItems.Fins::create);
}
