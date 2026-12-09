package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.farm.Age3CropBlock;
import dev.behemothmoon.farm.FeveBlock;
import dev.behemothmoon.farm.FeveSeedItem;
import dev.behemothmoon.farm.FeveTopBlock;
import dev.behemothmoon.farm.MelonAttachedStemBlock;
import dev.behemothmoon.farm.MelonStemBlock;
import dev.behemothmoon.farm.OrgeBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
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
 * v2.20.0 - living in the Vale (delivery v0.3, sheets 02, 03, 04 and 06): its crops (Orge d'Ilun, Navet nacré, Fève
 * de treille, Melon-lanterne; the Fronde lumineuse grows too), its foods, the Fourrage du Val and what the Valcorne
 * gives. Ids as delivered.
 */
public final class ValeFarm {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BehemothMoon.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);

    /** Supports a Fève de treille climbs (fences and walls by default). */
    public static final TagKey<Block> TRELLIS_SUPPORTS = TagKey.create(Registries.BLOCK, new ResourceLocation(BehemothMoon.MOD_ID, "trellis_supports"));

    private static BlockBehaviour.Properties crop() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().randomTicks().instabreak()
                .sound(SoundType.CROP).pushReaction(PushReaction.DESTROY);
    }

    private static FoodProperties food(int hunger, float saturation) {
        return new FoodProperties.Builder().nutrition(hunger).saturationMod(saturation).build();
    }

    private static FoodProperties meat(int hunger, float saturation) {
        return new FoodProperties.Builder().nutrition(hunger).saturationMod(saturation).meat().build();
    }

    /**
     * v2.21.1 (Alexandre: the Vale's food must be worth more than the Overworld's): more filling, and a short, useful
     * effect when eaten (shown in the tooltip and in JEI).
     */
    private static FoodProperties fed(int hunger, float saturation, boolean meat, Object... effects) {
        FoodProperties.Builder b = new FoodProperties.Builder().nutrition(hunger).saturationMod(saturation);
        if (meat) {
            b.meat();
        }
        for (int i = 0; i < effects.length; i += 2) {
            net.minecraft.world.effect.MobEffect e = (net.minecraft.world.effect.MobEffect) effects[i];
            int ticks = (Integer) effects[i + 1];
            b.effect(() -> new net.minecraft.world.effect.MobEffectInstance(e, ticks, 0), 1.0F);
        }
        return b.build();
    }

    // ---------------------------------------------------------------- crops
    public static final RegistryObject<Block> ORGE_CULTURE = BLOCKS.register("orge_ilun_culture",
            () -> new OrgeBlock(crop(), () -> ValeFarm.GRAINES_ORGE.get()));
    public static final RegistryObject<Item> GRAINES_ORGE = ITEMS.register("graines_orge_ilun",
            () -> new ItemNameBlockItem(ORGE_CULTURE.get(), new Item.Properties()));
    public static final RegistryObject<Item> ORGE = ITEMS.register("orge_ilun", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PAIN = ITEMS.register("pain_ilun", () -> new Item(new Item.Properties().food(fed(7, 0.75F, false, MobEffects.DIG_SPEED, 900))));
    public static final RegistryObject<Item> FOURRAGE = ITEMS.register("fourrage_val", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Block> NAVET_CULTURE = BLOCKS.register("navet_nacre_culture",
            () -> new Age3CropBlock(crop(), () -> ValeFarm.NAVET.get()));
    public static final RegistryObject<Item> NAVET = ITEMS.register("navet_nacre",
            () -> new ItemNameBlockItem(NAVET_CULTURE.get(), new Item.Properties().food(food(3, 0.4F))));
    public static final RegistryObject<Item> NAVET_ROTI = ITEMS.register("navet_nacre_roti",
            () -> new Item(new Item.Properties().food(fed(7, 0.7F, false, MobEffects.ABSORPTION, 1200))));

    public static final RegistryObject<Block> FEVE_HAUT = BLOCKS.register("feve_treille_haut",
            () -> new FeveTopBlock(crop().noLootTable()));
    public static final RegistryObject<Block> FEVE_CULTURE = BLOCKS.register("feve_treille_culture",
            () -> new FeveBlock(crop(), () -> ValeFarm.FEVE.get(), FEVE_HAUT, () -> ValeFarm.GOUSSE.get()));
    public static final RegistryObject<Item> FEVE = ITEMS.register("feve_treille",
            () -> new FeveSeedItem(FEVE_CULTURE.get(), new Item.Properties()));
    public static final RegistryObject<Item> GOUSSE = ITEMS.register("gousse_treille", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> RAGOUT = ITEMS.register("ragout_treille",
            () -> new BowlFoodItem(new Item.Properties().stacksTo(1).food(fed(11, 0.8F, false, MobEffects.REGENERATION, 200, MobEffects.DAMAGE_RESISTANCE, 600))));

    public static final RegistryObject<Block> MELON = BLOCKS.register("melon_lanterne",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN).strength(1.0F).sound(SoundType.WOOD)
                    .lightLevel(s -> 4).pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Block> MELON_TIGE_LIEE = BLOCKS.register("melon_lanterne_tige_liee",
            () -> new MelonAttachedStemBlock(crop().randomTicks(), MELON, () -> ValeFarm.MELON_TIGE.get(), () -> ValeFarm.GRAINES_MELON.get()));
    public static final RegistryObject<Block> MELON_TIGE = BLOCKS.register("melon_lanterne_tige",
            () -> new MelonStemBlock(crop(), MELON, MELON_TIGE_LIEE, () -> ValeFarm.GRAINES_MELON.get()));
    public static final RegistryObject<Item> GRAINES_MELON = ITEMS.register("graines_melon_lanterne",
            () -> new ItemNameBlockItem(MELON_TIGE.get(), new Item.Properties()));
    public static final RegistryObject<Item> MELON_ITEM = ITEMS.register("melon_lanterne", () -> new BlockItem(MELON.get(), new Item.Properties()));
    public static final RegistryObject<Item> TRANCHE_MELON = ITEMS.register("tranche_melon_lanterne",
            () -> new Item(new Item.Properties().food(fed(3, 0.4F, false, MobEffects.NIGHT_VISION, 400))));

    // ---------------------------------------------------------------- Valcorne
    public static final RegistryObject<Item> VIANDE_CRUE = ITEMS.register("viande_valcorne_crue", () -> new Item(new Item.Properties().food(meat(3, 0.3F))));
    public static final RegistryObject<Item> VIANDE_CUITE = ITEMS.register("viande_valcorne_cuite",
            () -> new Item(new Item.Properties().food(fed(9, 0.9F, true, MobEffects.DAMAGE_BOOST, 600))));
    public static final RegistryObject<Item> PEAU = ITEMS.register("peau_valcorne", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> RAMURE = ITEMS.register("ramure_valcorne", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CRINIERE = ITEMS.register("criniere_valcorne", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ETOFFE = ITEMS.register("etoffe_vert_mousse", () -> new Item(new Item.Properties()));

    // ---------------------------------------------------------------- fishing (sheet 04)
    public static final RegistryObject<Item> POISSON_JADE_CRU = ITEMS.register("poisson_jade_cru", () -> new Item(new Item.Properties().food(food(2, 0.2F))));
    public static final RegistryObject<Item> POISSON_JADE_CUIT = ITEMS.register("poisson_jade_cuit", () -> new Item(new Item.Properties().food(fed(6, 0.7F, false, MobEffects.DOLPHINS_GRACE, 400))));
    public static final RegistryObject<Item> DEUX_RAMES_CRU = ITEMS.register("deux_rames_cru", () -> new Item(new Item.Properties().food(food(2, 0.2F))));
    public static final RegistryObject<Item> DEUX_RAMES_CUIT = ITEMS.register("deux_rames_cuit", () -> new Item(new Item.Properties().food(fed(5, 0.65F, false, MobEffects.WATER_BREATHING, 600))));
    public static final RegistryObject<Item> GOUJON_CRU = ITEMS.register("goujon_fronde_cru", () -> new Item(new Item.Properties().food(food(1, 0.1F))));
    public static final RegistryObject<Item> GOUJON_CUIT = ITEMS.register("goujon_fronde_cuit", () -> new Item(new Item.Properties().food(fed(4, 0.6F, false, MobEffects.MOVEMENT_SPEED, 400))));
    public static final RegistryObject<Item> TRUITE_CRU = ITEMS.register("truite_ilun_cru", () -> new Item(new Item.Properties().food(food(3, 0.25F))));
    public static final RegistryObject<Item> TRUITE_CUIT = ITEMS.register("truite_ilun_cuit", () -> new Item(new Item.Properties().food(fed(7, 0.8F, false, MobEffects.JUMP, 600))));
    public static final RegistryObject<Item> ANGUILLE_CRU = ITEMS.register("anguille_racines_cru", () -> new Item(new Item.Properties().food(food(2, 0.25F))));
    public static final RegistryObject<Item> ANGUILLE_CUIT = ITEMS.register("anguille_racines_cuit", () -> new Item(new Item.Properties().food(fed(7, 0.8F, false, MobEffects.REGENERATION, 120))));

    // ---------------------------------------------------------------- the wildlife's goods (sheet 05)
    public static final RegistryObject<Item> POLLEN = ITEMS.register("pollen_jade", () -> new dev.behemothmoon.farm.FaunaItems.Pollen(new Item.Properties()));
    public static final RegistryObject<Item> MEMBRANE = ITEMS.register("membrane_mue_plieur",
            () -> new dev.behemothmoon.farm.FaunaItems.Membrane(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> PLAQUETTE = ITEMS.register("plaquette_resonance", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CLOCHETTE = ITEMS.register("clochette_jade",
            () -> new dev.behemothmoon.farm.FaunaItems.Bell(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> ECAILLE = ITEMS.register("ecaille_draconique", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Block> BALISE = BLOCKS.register("balise_echo", () -> new dev.behemothmoon.farm.BaliseEchoBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)
                    .lightLevel(s -> s.getValue(dev.behemothmoon.farm.BaliseEchoBlock.LIT) ? 7 : 0)));
    public static final RegistryObject<Item> BALISE_ITEM = ITEMS.register("balise_echo", () -> new BlockItem(BALISE.get(), new Item.Properties()));

    // ---------------------------------------------------------------- equipment (sheet 07)
    public static final RegistryObject<Item> PLASTRON_ENVOL = ITEMS.register("plastron_envol_jade",
            () -> new dev.behemothmoon.item.PlastronEnvolItem(new Item.Properties().durability(
                    dev.behemothmoon.item.MoonMaterials.MoonArmor.SELENITE.getDurabilityForType(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE))
                    .rarity(net.minecraft.world.item.Rarity.EPIC)));

    // ---------------------------------------------------------------- v2.21.0: the Selenian soil worked (as the Overworld's)
    public static final RegistryObject<Block> SELENIAN_FARMLAND = BLOCKS.register("selenian_farmland",
            () -> new dev.behemothmoon.farm.SelenianFarmlandBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_CYAN).randomTicks()
                    .strength(0.6F).sound(SoundType.GRAVEL).isViewBlocking((st, l, ps) -> true).isSuffocating((st, l, ps) -> true)));
    public static final RegistryObject<Item> SELENIAN_FARMLAND_ITEM = ITEMS.register("selenian_farmland",
            () -> new BlockItem(SELENIAN_FARMLAND.get(), new Item.Properties()));
    public static final RegistryObject<Block> SELENIAN_PATH = BLOCKS.register("selenian_path",
            () -> new dev.behemothmoon.farm.SelenianPathBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_CYAN)
                    .strength(0.65F).sound(SoundType.GRASS).isViewBlocking((st, l, ps) -> true).isSuffocating((st, l, ps) -> true)));
    public static final RegistryObject<Item> SELENIAN_PATH_ITEM = ITEMS.register("selenian_path",
            () -> new BlockItem(SELENIAN_PATH.get(), new Item.Properties()));

    // the Fronde lumineuse dried, as the kelp: a snack, and a block that burns long
    public static final RegistryObject<Item> FRONDE_SECHEE = ITEMS.register("fronde_sechee",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationMod(0.4F).fast()
                    .effect(() -> new net.minecraft.world.effect.MobEffectInstance(MobEffects.WATER_BREATHING, 200, 0), 1.0F).build())));
    public static final RegistryObject<Block> BLOC_FRONDES = BLOCKS.register("bloc_frondes_sechees",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(0.5F, 2.5F).sound(SoundType.GRASS)
                    .lightLevel(st -> 2)));
    public static final RegistryObject<Item> BLOC_FRONDES_ITEM = ITEMS.register("bloc_frondes_sechees",
            () -> new BlockItem(BLOC_FRONDES.get(), new Item.Properties()));

    // what the Valcorne gives, put to use
    public static final RegistryObject<Item> POUDRE_RAMURE = ITEMS.register("poudre_ramure",
            () -> new net.minecraft.world.item.BoneMealItem(new Item.Properties()));
    public static final RegistryObject<Item> COR_PATRE = ITEMS.register("cor_patre",
            () -> new dev.behemothmoon.farm.FaunaItems.HerderHorn(new Item.Properties().stacksTo(1)));

    // ---------------------------------------------------------------- v2.21.0: the caves (delivery "Faune des grottes")
    public static final RegistryObject<Item> PAILLETTE = ITEMS.register("paillette_voute",
            () -> new net.minecraft.world.item.GlowInkSacItem(new Item.Properties()));
    public static final RegistryObject<Item> MOUSSE_DOUCE = ITEMS.register("mousse_douce", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Block> BLOC_MOUSSE_DOUCE = BLOCKS.register("bloc_mousse_douce",
            () -> new dev.behemothmoon.farm.SoftMossBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(0.8F)
                    .sound(SoundType.MOSS).ignitedByLava()));
    public static final RegistryObject<Item> BLOC_MOUSSE_DOUCE_ITEM = ITEMS.register("bloc_mousse_douce",
            () -> new BlockItem(BLOC_MOUSSE_DOUCE.get(), new Item.Properties()));
    public static final RegistryObject<Block> TAPIS_MOUSSE_DOUCE = BLOCKS.register("tapis_mousse_douce",
            () -> new dev.behemothmoon.farm.SoftMossBlock.Carpet(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(0.1F)
                    .sound(SoundType.MOSS_CARPET).ignitedByLava()));
    public static final RegistryObject<Item> TAPIS_MOUSSE_DOUCE_ITEM = ITEMS.register("tapis_mousse_douce",
            () -> new BlockItem(TAPIS_MOUSSE_DOUCE.get(), new Item.Properties()));

    private ValeFarm() {
    }
}
