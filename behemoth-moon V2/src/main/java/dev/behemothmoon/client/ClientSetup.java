package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.registry.ModBlocks;
import dev.behemothmoon.registry.ModEffects;
import dev.behemothmoon.registry.ModEntities;
import dev.behemothmoon.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Item looks that react to the sky: the hourglass sand turns violet and flows during the Behemoth Moon,
 * golden during the Happy Day; the almanac's moon emblem glows during the Behemoth Moon.
 * The client knows the state from the marker effects the server puts on the player.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // The falling star: glowing star + halo. The Meteor Beacon: its violet beam.
        event.registerEntityRenderer(ModEntities.METEOR.get(), FallingStarRenderer::new);
        event.registerEntityRenderer(dev.behemothmoon.fusion.Fusions.FAILLE.get(), FailleRenderer::new); // v2.45.0 (here: two nested classes of one name and package hide each other from the event bus)
        event.registerEntityRenderer(ModEntities.SIEGE_VAL.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(dev.behemothmoon.vesh.VeshRegistre.ANCRE.get(), dev.behemothmoon.client.glb.VeshRendus.Ancre::new); // the moon of Vesh
        event.registerEntityRenderer(dev.behemothmoon.vesh.VeshRegistre.POING.get(), dev.behemothmoon.client.glb.VeshRendus.Poing::new);
        event.registerEntityRenderer(dev.behemothmoon.vesh.VeshRegistre.COEUR_TOMBE.get(), dev.behemothmoon.client.glb.VeshRendus.Coeur::new);
        dev.behemothmoon.registry.ModCreatures.TYPES.values().forEach(t ->
                event.registerEntityRenderer(t.get(), dev.behemothmoon.client.glb.GlbCreatureRenderer::new));
        event.registerBlockEntityRenderer(ModBlocks.METEOR_BEACON_ENTITY.get(), MeteorBeaconRenderer::new);
        event.registerBlockEntityRenderer(dev.behemothmoon.block.Vantaux.TYPE.get(), VantauxRenderer::new); // v2.36.0
        event.registerBlockEntityRenderer(dev.behemothmoon.croissant.EscalePostes.ETAT.get(), dev.behemothmoon.croissant.EscaleVue.Postes::new); // v2.36.0
        event.registerBlockEntityRenderer(dev.behemothmoon.val.Meubles.MEUBLE.get(), dev.behemothmoon.client.glb.MeubleRenderer::new); // v2.35.0
        event.registerEntityRenderer(ModEntities.BEHEMOTH_RAVAGER.get(), BehemothRavagerRenderer::new);
        event.registerEntityRenderer(ModEntities.BEHEMOTH_STALKER.get(), BehemothStalkerRenderer::new);
        event.registerEntityRenderer(ModEntities.BEHEMOTH_RAVAGER_MINION.get(), BehemothRavagerMinionRenderer::new);
        event.registerEntityRenderer(ModEntities.MOON_MERCHANT.get(), MoonMerchantRenderer::new);
        event.registerEntityRenderer(ModEntities.BEHEMOTH_BURROWER.get(), BehemothBurrowerRenderer::new);
        event.registerEntityRenderer(ModEntities.BEHEMOTH_DEEP_BURROWER.get(), BehemothDeepBurrowerRenderer::new);
        event.registerEntityRenderer(ModEntities.BEHEMOTH_BURROWER_FRAGMENT.get(), BehemothBurrowerFragmentRenderer::new);
        event.registerEntityRenderer(ModEntities.SELENIAN_EMISSARY.get(), SelenianEmissaryRenderer::new);
        event.registerEntityRenderer(ModEntities.CRESCENT_EXPLORER.get(), CrescentExplorerRenderer::new);
        event.registerEntityRenderer(ModEntities.SELENIAN_STARFALL.get(), SelenianStarfallRenderer::new);
        event.registerEntityRenderer(ModEntities.SELENIAN_BEAM.get(), SelenianBeamRenderer::new);
        event.registerEntityRenderer(ModEntities.CRESCENT_TRAVELLER.get(), CrescentTravellerRenderer::new);
        event.registerEntityRenderer(ModEntities.CRESCENT_MAGE.get(), CrescentMageRenderer::new);
        event.registerEntityRenderer(ModEntities.CRESCENT_CART.get(), CrescentCartRenderer::new);
        event.registerEntityRenderer(ModEntities.ASTRAL_BOLT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.CARREAU.get(), BalisteRenderer.Flight::new); // v2.36.0
        event.registerEntityRenderer(ModEntities.POSTE_BALISTE.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerBlockEntityRenderer(ModBlocks.BALISTE.get(), BalisteRenderer::new);
        event.registerEntityRenderer(ModEntities.VAL_BOLT.get(), dev.behemothmoon.client.fx.ValBoltRenderer::new);
        event.registerEntityRenderer(ModEntities.BLOOD_NEEDLE.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.TARANTULA_WEB.get(), TarantulaWebRenderer::new);
        event.registerEntityRenderer(ModEntities.DRAKE_FIREBALL.get(), ctx -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(ctx, 3.0F, true));
        event.registerEntityRenderer(dev.behemothmoon.registry.MoonSets.BOAT.get(), c -> new MoonBoatRenderer(c, false));
        event.registerEntityRenderer(dev.behemothmoon.registry.MoonSets.CHEST_BOAT.get(), c -> new MoonBoatRenderer(c, true));
        event.registerBlockEntityRenderer(dev.behemothmoon.registry.MoonSets.SIGN_ENTITY.get(), net.minecraft.client.renderer.blockentity.SignRenderer::new);
        event.registerBlockEntityRenderer(dev.behemothmoon.registry.MoonSets.HANGING_SIGN_ENTITY.get(), net.minecraft.client.renderer.blockentity.HangingSignRenderer::new);
        event.registerBlockEntityRenderer(dev.behemothmoon.registry.MoonSets.CHEST_ENTITY.get(), MoonChestRenderer::new);
        event.registerBlockEntityRenderer(ModBlocks.SELENIAN_ALTAR_ENTITY.get(), SelenianAltarRenderer::new);
        event.registerBlockEntityRenderer(dev.behemothmoon.registry.ScarletFarm.FUMOIR_BE.get(), FumoirRenderer::new); // v2.28.0
        event.registerBlockEntityRenderer(dev.behemothmoon.registry.CampFarm.FEU_BE.get(), CampRenderers.FireRenderer::new); // v2.29.0
        event.registerBlockEntityRenderer(dev.behemothmoon.registry.CampFarm.PRESSE_BE.get(), CampRenderers.PressRenderer::new);
        event.registerBlockEntityRenderer(dev.behemothmoon.registry.CampFarm.PHARE_BE.get(), CampRenderers.LighthouseRenderer::new);
        event.registerBlockEntityRenderer(dev.behemothmoon.registry.CampFarm.SECHOIR_BE.get(), CampRenderers.RackRenderer::new);
        event.registerBlockEntityRenderer(dev.behemothmoon.registry.CampFarm.SISMOGRAPHE_BE.get(), CampRenderers.SeismographRenderer::new);
        event.registerBlockEntityRenderer(dev.behemothmoon.registry.CampFarm.METIER_BE.get(), CampRenderers.LoomRenderer::new);
        event.registerBlockEntityRenderer(dev.behemothmoon.registry.CampFarm.ENCLUME_BE.get(), CampRenderers.AnvilRenderer::new);
        event.registerBlockEntityRenderer(dev.behemothmoon.registry.CampFarm.ABREUVOIR_BE.get(), CampRenderers.TroughRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterKeys(net.minecraftforge.client.event.RegisterKeyMappingsEvent event) {
        event.register(BlasonTouche.TOUCHE); // v2.46.0
    }

    @SubscribeEvent
    public static void onRegisterDimensionEffects(net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent event) {
        event.register(dev.behemothmoon.BehemothMoon.id("behemoon"), new BehemoonSky.Effects());
        event.register(dev.behemothmoon.kharzuul.Revanche.MONDE.location(), new dev.behemothmoon.client.fx.KharZuulScene.Memoire());
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(dev.behemothmoon.client.model.BehemothRavagerModel.LAYER,
                dev.behemothmoon.client.model.BehemothRavagerModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.BehemothStalkerModel.LAYER,
                dev.behemothmoon.client.model.BehemothStalkerModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.BehemothRavagerMinionModel.LAYER,
                dev.behemothmoon.client.model.BehemothRavagerMinionModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.MoonMerchantModel.LAYER,
                dev.behemothmoon.client.model.MoonMerchantModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.BehemothBurrowerModel.LAYER,
                dev.behemothmoon.client.model.BehemothBurrowerModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.BehemothDeepBurrowerModel.LAYER,
                dev.behemothmoon.client.model.BehemothDeepBurrowerModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.SkyWatcherDawnModel.LAYER,
                dev.behemothmoon.client.model.SkyWatcherDawnModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.SkyWatcherDuskModel.LAYER,
                dev.behemothmoon.client.model.SkyWatcherDuskModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.BehemothBurrowerFragmentModel.LAYER,
                dev.behemothmoon.client.model.BehemothBurrowerFragmentModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.SelenianEmissaryModel.LAYER,
                dev.behemothmoon.client.model.SelenianEmissaryModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.CrescentExplorerModel.LAYER,
                dev.behemothmoon.client.model.CrescentExplorerModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.SelenianStarfallModel.LAYER,
                dev.behemothmoon.client.model.SelenianStarfallModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.CrescentTravellerModel.LAYER,
                dev.behemothmoon.client.model.CrescentTravellerModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.CrescentMageModel.LAYER,
                dev.behemothmoon.client.model.CrescentMageModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.CrescentCartModel.LAYER,
                dev.behemothmoon.client.model.CrescentCartModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.BehemothArmorModel.OUTER,
                dev.behemothmoon.client.model.BehemothArmorModel::createOuterLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.BehemothArmorModel.INNER,
                dev.behemothmoon.client.model.BehemothArmorModel::createInnerLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.BehemothArmorModel.OUTER_TRIM,
                () -> dev.behemothmoon.client.model.BehemothArmorModel.createTrimLayer(false));
        event.registerLayerDefinition(dev.behemothmoon.client.model.BehemothArmorModel.INNER_TRIM,
                () -> dev.behemothmoon.client.model.BehemothArmorModel.createTrimLayer(true));
        // v2.12.0: the armours and boats of Behemoon
        event.registerLayerDefinition(dev.behemothmoon.client.model.MoonArmorModel.layer("selenite", false), () -> dev.behemothmoon.client.model.MoonArmorModel.create("selenite", false));
        event.registerLayerDefinition(dev.behemothmoon.client.model.MoonArmorModel.layer("selenite", true), () -> dev.behemothmoon.client.model.MoonArmorModel.create("selenite", true));
        event.registerLayerDefinition(dev.behemothmoon.client.model.MoonArmorModel.layer("lunar_silver", false), () -> dev.behemothmoon.client.model.MoonArmorModel.create("lunar_silver", false));
        event.registerLayerDefinition(dev.behemothmoon.client.model.MoonArmorModel.layer("lunar_silver", true), () -> dev.behemothmoon.client.model.MoonArmorModel.create("lunar_silver", true));
        event.registerLayerDefinition(dev.behemothmoon.client.model.MoonArmorModel.layer("sanguinite", false), () -> dev.behemothmoon.client.model.MoonArmorModel.create("sanguinite", false));
        event.registerLayerDefinition(dev.behemothmoon.client.model.MoonArmorModel.layer("sanguinite", true), () -> dev.behemothmoon.client.model.MoonArmorModel.create("sanguinite", true));
        event.registerLayerDefinition(dev.behemothmoon.client.model.MoonArmorModel.layer("heliorite", false), () -> dev.behemothmoon.client.model.MoonArmorModel.create("heliorite", false));
        event.registerLayerDefinition(dev.behemothmoon.client.model.MoonArmorModel.layer("heliorite", true), () -> dev.behemothmoon.client.model.MoonArmorModel.create("heliorite", true));
        event.registerLayerDefinition(dev.behemothmoon.client.model.MoonArmorModel.layer("vesh", false), () -> dev.behemothmoon.client.model.MoonArmorModel.create("vesh", false));
        event.registerLayerDefinition(dev.behemothmoon.client.model.MoonArmorModel.layer("vesh", true), () -> dev.behemothmoon.client.model.MoonArmorModel.create("vesh", true));
        event.registerLayerDefinition(MoonBoatRenderer.layer("jade", false), dev.behemothmoon.client.model.MoonBoatMeshes::createJadeBoat);
        event.registerLayerDefinition(MoonBoatRenderer.layer("jade", true), dev.behemothmoon.client.model.MoonBoatMeshes::createJadeChestBoat);
        event.registerLayerDefinition(MoonBoatRenderer.layer("crescent", false), dev.behemothmoon.client.model.MoonBoatMeshes::createCrescentBoat);
        event.registerLayerDefinition(MoonBoatRenderer.layer("crescent", true), dev.behemothmoon.client.model.MoonBoatMeshes::createCrescentChestBoat);
        event.registerLayerDefinition(MoonBoatRenderer.layer("charred", false), dev.behemothmoon.client.model.MoonBoatMeshes::createCharredBoat);
        event.registerLayerDefinition(MoonBoatRenderer.layer("charred", true), dev.behemothmoon.client.model.MoonBoatMeshes::createCharredChestBoat);
    }

    /** The glow of the 3D Behemoth armour, on every humanoid that can wear armour (players, armour stands, mobs). */
    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            net.minecraft.client.renderer.entity.LivingEntityRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new BehemothArmorGlowLayer(renderer));
                // v2.20.0: the Plastron d'Envol de jade and its wings
                if (renderer instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer player) {
                    player.addLayer(new PlastronLayer(player));
                }
            }
        }
        for (net.minecraft.world.entity.EntityType<?> type : net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValues()) {
            try {
                net.minecraft.client.renderer.entity.EntityRenderer<?> renderer = event.getRenderer((net.minecraft.world.entity.EntityType) type);
                if (renderer instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer living
                        && living.getModel() instanceof net.minecraft.client.model.HumanoidModel
                        && hasArmorLayer(living) && !hasGlowLayer(living)) {
                    living.addLayer(new BehemothArmorGlowLayer(living));
                }
            } catch (RuntimeException ignored) {
                // a renderer that does not like being asked: leave it alone
            }
        }
    }

    /** Renderers that draw armour (they have an armour layer: vanilla's, or a mod's that draws armour the same way). */
    private static boolean hasArmorLayer(net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?> renderer) {
        java.util.List<?> layers = layers(renderer);
        if (layers == null) {
            return true;
        }
        for (Object layer : layers) {
            if (layer instanceof net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer<?, ?, ?>
                    || layer.getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT).contains("armor")) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasGlowLayer(net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?> renderer) {
        java.util.List<?> layers = layers(renderer);
        return layers != null && layers.stream().anyMatch(l -> l instanceof BehemothArmorGlowLayer<?, ?>);
    }

    private static java.util.List<?> layers(net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?> renderer) {
        try {
            java.lang.reflect.Field field = net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(
                    net.minecraft.client.renderer.entity.LivingEntityRenderer.class, "f_115291_");
            return field.get(renderer) instanceof java.util.List<?> list ? list : null;
        } catch (RuntimeException | IllegalAccessException e) {
            return null;
        }
    }

    /** v2.28.0 - the Fumoir's door and hooks, drawn by its renderer: baked with the others. */
    @SubscribeEvent
    public static void onAdditionalModels(net.minecraftforge.client.event.ModelEvent.RegisterAdditional event) {
        event.register(FumoirRenderer.DOOR);
        event.register(FumoirRenderer.HOOK);
        CampRenderers.PIECES.forEach(event::register); // v2.30.0: the V3 workshops' moving pieces
    }

    /** v2.25.1 - the fumoir's recipes in the smoker's recipe book tab (no unknown category in the log). */
    @SubscribeEvent
    public static void onRecipeBook(net.minecraftforge.client.event.RegisterRecipeBookCategoriesEvent event) {
        event.registerRecipeCategoryFinder(dev.behemothmoon.registry.ScarletFarm.FUMAGE.get(), r -> net.minecraft.client.RecipeBookCategories.SMOKER_FOOD);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // v2.25.1 - the Fumoir de campagne's screen (the Overworld smoker's)
        event.enqueueWork(() -> net.minecraft.client.gui.screens.MenuScreens.register(dev.behemothmoon.registry.ScarletFarm.FUMOIR_MENU.get(), FumoirScreen::new));
        event.enqueueWork(() -> net.minecraft.client.gui.screens.MenuScreens.register(dev.behemothmoon.registry.CampFarm.ENCLUME_MENU.get(), AtelierScreen::new)); // v2.30.0
        event.enqueueWork(() -> net.minecraft.client.gui.screens.MenuScreens.register(dev.behemothmoon.registry.CampFarm.PRESSE_MENU.get(), CampRenderers.PressScreen::new));
        event.enqueueWork(() -> net.minecraft.client.gui.screens.MenuScreens.register(dev.behemothmoon.fusion.Fusions.FOYER_MENU.get(), FoyerEcran::new)); // v2.45.0
        event.enqueueWork(() -> {
            // v2.12.0: the signs of the three woods (textures/entity/signs/<wood>.png and signs/hanging/<wood>.png)
            for (net.minecraft.world.level.block.state.properties.WoodType wood : dev.behemothmoon.registry.MoonSets.WOOD_TYPES) {
                net.minecraft.client.renderer.Sheets.addWoodType(wood);
            }
            SwordPulse.register(); // v2.14.0: the heliorite sword's light after a full-strength hit
            ItemProperties.register(ModItems.LUNAR_HOURGLASS.get(), BehemothMoon.id("state"), (stack, level, entity, seed) -> {
                LivingEntity holder = entity != null ? entity : Minecraft.getInstance().player;
                if (holder == null) {
                    return 0.0F;
                }
                if (holder.hasEffect(ModEffects.BEHEMOTH_MOON.get())) {
                    return 1.0F;
                }
                return holder.hasEffect(ModEffects.HAPPY_DAY.get()) || holder.hasEffect(ModEffects.JOUR_DE_GLOIRE.get()) ? 0.5F : 0.0F;
            });
            ItemProperties.register(ModItems.LUNAR_ALMANAC.get(), BehemothMoon.id("awake"), (stack, level, entity, seed) -> {
                LivingEntity holder = entity != null ? entity : Minecraft.getInstance().player;
                return holder != null && holder.hasEffect(ModEffects.BEHEMOTH_MOON.get()) ? 1.0F : 0.0F;
            });
        });
    }
}
