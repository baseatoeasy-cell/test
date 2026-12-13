package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * v2.25.0 - the Terres et Mer ecarlates' goods (Fiches 01-03 of the delivery). Lot 4a: the Tusker's meat (Korvath's
 * siege beast leaves 1 to 3 pieces). Behemoon's foods feed more than the Overworld's and give a short, useful effect
 * (Alexandre): raw 4 (pork 3), roasted 10 (pork 8) with Resistance I for 30 s - the meat of a siege beast.
 */
public final class ScarletFarm {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BehemothMoon.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);

    private ScarletFarm() {
    }

    /** v2.25.1 - the red vines hanging in the scarlet caves (the Gecko's ground); drawn by Claude after the jade vines. */
    public static final RegistryObject<net.minecraft.world.level.block.Block> LIANE = BLOCKS.register("liane_ecarlate",
            () -> new dev.behemothmoon.block.MoonVineBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .mapColor(net.minecraft.world.level.material.MapColor.COLOR_RED).noCollission().instabreak()
                    .sound(net.minecraft.world.level.block.SoundType.CAVE_VINES).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
                    .lightLevel(st -> st.getValue(dev.behemothmoon.block.MoonVineBlock.TIP) ? 10 : 2)));
    public static final RegistryObject<Item> LIANE_ITEM = ITEMS.register("liane_ecarlate",
            () -> new net.minecraft.world.item.BlockItem(LIANE.get(), new Item.Properties()));

    // ---- v2.25.1 - the workshops, the catches of the Scarlet Sea, the rations (Fiches 01-03)
    public static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BehemothMoon.MOD_ID);
    public static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, BehemothMoon.MOD_ID);
    public static final DeferredRegister<net.minecraft.world.item.crafting.RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(net.minecraft.core.registries.Registries.RECIPE_TYPE, BehemothMoon.MOD_ID);
    public static final DeferredRegister<net.minecraft.world.item.crafting.RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, BehemothMoon.MOD_ID);

    public static final RegistryObject<net.minecraft.world.item.crafting.RecipeType<dev.behemothmoon.farm.Fumoir.FumageRecipe>> FUMAGE =
            RECIPE_TYPES.register("fumage", () -> net.minecraft.world.item.crafting.RecipeType.simple(new net.minecraft.resources.ResourceLocation(BehemothMoon.MOD_ID, "fumage")));
    public static final RegistryObject<net.minecraft.world.item.crafting.RecipeSerializer<dev.behemothmoon.farm.Fumoir.FumageRecipe>> FUMAGE_SERIALIZER =
            SERIALIZERS.register("fumage", dev.behemothmoon.farm.Fumoir.FumageSerializer::new);

    private static net.minecraft.world.level.block.state.BlockBehaviour.Properties rock() {
        return net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK)
                .strength(2.0F, 6.0F).sound(net.minecraft.world.level.block.SoundType.BASALT).noOcclusion();
    }

    public static final RegistryObject<net.minecraft.world.level.block.Block> BAC = BLOCKS.register("bac_a_scories",
            () -> new dev.behemothmoon.farm.ScarletWorkshops.Bac(rock().lightLevel(st -> st.getValue(dev.behemothmoon.farm.ScarletWorkshops.CHARGE)
                    && st.getValue(dev.behemothmoon.farm.ScarletWorkshops.AGE) > 0 ? 7 : 0)));
    public static final RegistryObject<net.minecraft.world.level.block.Block> SALINE = BLOCKS.register("saline_de_basalte",
            () -> new dev.behemothmoon.farm.ScarletWorkshops.Saline(rock()));
    public static final RegistryObject<net.minecraft.world.level.block.Block> FUMOIR = BLOCKS.register("fumoir_de_campagne",
            () -> new dev.behemothmoon.farm.Fumoir.FumoirBlock(rock().lightLevel(st -> st.getValue(net.minecraft.world.level.block.AbstractFurnaceBlock.LIT) ? 11 : 0)));
    public static final RegistryObject<Item> BAC_ITEM = ITEMS.register("bac_a_scories", () -> new net.minecraft.world.item.BlockItem(BAC.get(), new Item.Properties()));
    public static final RegistryObject<Item> SALINE_ITEM = ITEMS.register("saline_de_basalte", () -> new net.minecraft.world.item.BlockItem(SALINE.get(), new Item.Properties()));
    public static final RegistryObject<Item> FUMOIR_ITEM = ITEMS.register("fumoir_de_campagne", () -> new net.minecraft.world.item.BlockItem(FUMOIR.get(), new Item.Properties()));
    public static final RegistryObject<net.minecraft.world.level.block.entity.BlockEntityType<dev.behemothmoon.farm.Fumoir.FumoirEntity>> FUMOIR_BE =
            BLOCK_ENTITIES.register("fumoir_de_campagne", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(dev.behemothmoon.farm.Fumoir.FumoirEntity::new, FUMOIR.get()).build(null));
    public static final RegistryObject<net.minecraft.world.inventory.MenuType<dev.behemothmoon.farm.Fumoir.FumoirMenu>> FUMOIR_MENU =
            MENUS.register("fumoir_de_campagne", () -> new net.minecraft.world.inventory.MenuType<>(dev.behemothmoon.farm.Fumoir.FumoirMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));

    public static final RegistryObject<Item> SCORIE = ITEMS.register("scorie_vitrifiee", () -> new dev.behemothmoon.farm.Fumoir.Scorie(new Item.Properties()));
    public static final RegistryObject<Item> SEL = ITEMS.register("sel_ecarlate", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> RATION = ITEMS.register("ration_de_siege", () -> new Item(new Item.Properties()));

    private static FoodProperties fed(int hunger, float sat, boolean meat, net.minecraft.world.effect.MobEffect effect, int ticks) {
        FoodProperties.Builder b = new FoodProperties.Builder().nutrition(hunger).saturationMod(sat);
        if (meat) {
            b.meat();
        }
        return b.effect(() -> new MobEffectInstance(effect, ticks, 0), 1.0F).build();
    }

    private static RegistryObject<Item> food(String id, FoodProperties f) {
        return ITEMS.register(id, () -> new Item(new Item.Properties().food(f)));
    }

    // the catches: more than the Overworld's cod, and the scarlet waters' gift - a short fire resistance (or resistance)
    public static final RegistryObject<Item> GOBIE_CRU = food("gobie_des_scories_cru", new FoodProperties.Builder().nutrition(3).saturationMod(0.2F).build());
    public static final RegistryObject<Item> GOBIE_CUIT = food("gobie_des_scories_cuit", fed(6, 0.7F, false, MobEffects.FIRE_RESISTANCE, 300));
    public static final RegistryObject<Item> HARENG_CRU = food("hareng_de_braise_cru", new FoodProperties.Builder().nutrition(3).saturationMod(0.25F).build());
    public static final RegistryObject<Item> HARENG_CUIT = food("hareng_de_braise_cuit", fed(7, 0.75F, false, MobEffects.FIRE_RESISTANCE, 600));
    public static final RegistryObject<Item> RAIE_CRU = food("raie_des_cendres_cru", new FoodProperties.Builder().nutrition(3).saturationMod(0.2F).build());
    public static final RegistryObject<Item> RAIE_CUIT = food("raie_des_cendres_cuit", fed(7, 0.75F, false, MobEffects.DAMAGE_RESISTANCE, 400));
    public static final RegistryObject<Item> ANGUILLE_CRU = food("anguille_des_events_cru", new FoodProperties.Builder().nutrition(4).saturationMod(0.25F).build());
    public static final RegistryObject<Item> ANGUILLE_CUIT = food("anguille_des_events_cuit", fed(9, 0.85F, false, MobEffects.FIRE_RESISTANCE, 1800));
    public static final RegistryObject<Item> FILET_SALE = food("filet_sale", fed(8, 0.9F, false, MobEffects.ABSORPTION, 600));

    // ---- v2.27.0 - the remains on the wastes (the Charognards' table) and the Scarlet Sea's glowing life
    private static net.minecraft.world.level.block.state.BlockBehaviour.Properties bones() {
        return net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.SAND)
                .strength(0.6F).sound(net.minecraft.world.level.block.SoundType.BONE_BLOCK).noOcclusion().noCollission()
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
    }

    public static final RegistryObject<Block> SQUELETTE = BLOCKS.register("squelette_humain", () -> new dev.behemothmoon.block.RemainsBlock(bones(), 4));
    public static final RegistryObject<Block> CARCASSE = BLOCKS.register("carcasse_de_bete", () -> new dev.behemothmoon.block.RemainsBlock(bones(), 9));
    public static final RegistryObject<Block> OSSEMENTS = BLOCKS.register("ossements", () -> new dev.behemothmoon.block.RemainsBlock(bones(), 3));
    public static final RegistryObject<Item> SQUELETTE_ITEM = ITEMS.register("squelette_humain", () -> new net.minecraft.world.item.BlockItem(SQUELETTE.get(), new Item.Properties()));
    public static final RegistryObject<Item> CARCASSE_ITEM = ITEMS.register("carcasse_de_bete", () -> new net.minecraft.world.item.BlockItem(CARCASSE.get(), new Item.Properties()));
    public static final RegistryObject<Item> OSSEMENTS_ITEM = ITEMS.register("ossements", () -> new net.minecraft.world.item.BlockItem(OSSEMENTS.get(), new Item.Properties()));

    private static net.minecraft.world.level.block.state.BlockBehaviour.Properties sea(int light) {
        return net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.COLOR_RED)
                .noCollission().instabreak().sound(net.minecraft.world.level.block.SoundType.WET_GRASS)
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).lightLevel(st -> light);
    }

    public static final RegistryObject<Block> CORAIL = BLOCKS.register("corail_de_braise", () -> new dev.behemothmoon.block.UnderwaterPlantBlock(sea(10)));
    public static final RegistryObject<Block> ANEMONE = BLOCKS.register("anemone_de_braise", () -> new dev.behemothmoon.block.UnderwaterPlantBlock(sea(12)));
    public static final RegistryObject<Block> ROCHE = BLOCKS.register("roche_de_braise", () -> new dev.behemothmoon.block.EmberRockBlock(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK)
                    .strength(1.8F, 6.0F).requiresCorrectToolForDrops().sound(net.minecraft.world.level.block.SoundType.BASALT).lightLevel(st -> 9)));
    public static final RegistryObject<Item> CORAIL_ITEM = ITEMS.register("corail_de_braise", () -> new net.minecraft.world.item.BlockItem(CORAIL.get(), new Item.Properties()));
    public static final RegistryObject<Item> ANEMONE_ITEM = ITEMS.register("anemone_de_braise", () -> new net.minecraft.world.item.BlockItem(ANEMONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> ROCHE_ITEM = ITEMS.register("roche_de_braise", () -> new net.minecraft.world.item.BlockItem(ROCHE.get(), new Item.Properties()));

    public static final DeferredRegister<net.minecraft.world.entity.ai.village.poi.PoiType> POIS =
            DeferredRegister.create(ForgeRegistries.POI_TYPES, BehemothMoon.MOD_ID);
    /** The remains the Charognards find. */
    public static final RegistryObject<net.minecraft.world.entity.ai.village.poi.PoiType> RESTES_POI = POIS.register("restes",
            () -> new net.minecraft.world.entity.ai.village.poi.PoiType(com.google.common.collect.ImmutableSet.<net.minecraft.world.level.block.state.BlockState>builder()
                    .addAll(SQUELETTE.get().getStateDefinition().getPossibleStates())
                    .addAll(CARCASSE.get().getStateDefinition().getPossibleStates()).build(), 0, 1));
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.entity.ai.village.poi.PoiType> RESTES_KEY =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.POINT_OF_INTEREST_TYPE, BehemothMoon.id("restes"));

    public static final RegistryObject<Item> TUSKER_CRU = ITEMS.register("viande_de_tusker",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationMod(0.3F).meat().build())));
    public static final RegistryObject<Item> TUSKER_ROTI = ITEMS.register("viande_de_tusker_rotie",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(10).saturationMod(0.8F).meat()
                    .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 0), 1.0F).build())));
    /** v2.25.1 - smoked in the Fumoir de campagne: the best food of the scarlet lands (pork cooked: 8). */
    public static final RegistryObject<Item> TUSKER_FUME = food("viande_de_tusker_fumee", fed(11, 1.0F, true, MobEffects.DAMAGE_RESISTANCE, 1200));
}
