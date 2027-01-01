package dev.behemothmoon;

import dev.behemothmoon.advancement.ModTriggers;

import com.mojang.logging.LogUtils;
import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.datagen.GeneratedPack;
import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.registry.ModBlocks;
import dev.behemothmoon.registry.ModEffects;
import dev.behemothmoon.registry.ModEnchantments;
import dev.behemothmoon.registry.ModCreativeTabs;
import dev.behemothmoon.registry.ModEntities;
import dev.behemothmoon.registry.ModItems;
import dev.behemothmoon.registry.ModLootModifiers;
import dev.behemothmoon.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Behemoth Moon: an add-on for Enhanced Celestials.
 * <p>
 * Adds one extra lunar event (the violet-scarlet "Behemoth Moon") next to EC's own moons, and a
 * "Happy Day" reward the morning after. Everything is driven by config/behemothmoon-common.toml.
 */
@Mod(BehemothMoon.MOD_ID)
public final class BehemothMoon {

    public static final String MOD_ID = "behemothmoon";
    public static final Logger LOGGER = LogUtils.getLogger();

    /** Id of our lunar event inside Enhanced Celestials (usable with /ec setLunarEvent). */
    public static final ResourceLocation LUNAR_EVENT_ID = id("behemoth_moon");

    public BehemothMoon() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, BMConfig.SPEC, MOD_ID + "-common.toml");
        net.minecraftforge.common.crafting.CraftingHelper.register(dev.behemothmoon.recipe.StarRecipeCondition.SERIALIZER);
        dev.behemothmoon.recipe.StarOfPassageRecipe.register(modBus);

        ModSounds.SOUNDS.register(modBus);
        dev.behemothmoon.ysmera.SpectreRegistry.install(modBus); // v2.35.0: her wraiths
        ModEffects.EFFECTS.register(modBus);
        ModLootModifiers.SERIALIZERS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        dev.behemothmoon.block.Vantaux.register(ModBlocks.BLOCK_ENTITIES);
        ModBlocks.BLOCK_ENTITIES.register(modBus);
        dev.behemothmoon.registry.ModCreatures.init(); // v2.17.0: the bestiary's entities and their eggs
        ModItems.ITEMS.register(modBus);
        dev.behemothmoon.registry.BehemoonBlocks.BLOCKS.register(modBus);
        dev.behemothmoon.registry.BehemoonBlocks.ITEMS.register(modBus);
        dev.behemothmoon.registry.ValeFarm.BLOCKS.register(modBus); // v2.20.0: crops, foods, the Valcorne's goods
        dev.behemothmoon.registry.ValeFarm.ITEMS.register(modBus);
        dev.behemothmoon.registry.RegolithFarm.BLOCKS.register(modBus); // v2.23.0: the Croissant's terraces
        dev.behemothmoon.registry.RegolithFarm.ITEMS.register(modBus);
        dev.behemothmoon.registry.ScarletFarm.BLOCKS.register(modBus); // v2.25.0: the Terres et Mer ecarlates
        dev.behemothmoon.registry.ScarletFarm.ITEMS.register(modBus);
        dev.behemothmoon.registry.ScarletFarm.BLOCK_ENTITIES.register(modBus);
        dev.behemothmoon.registry.ScarletFarm.MENUS.register(modBus);
        fr.behemoon.syrkha.SyrkhaModule.register(modBus); // v2.30.0: Syrkha, the Drake de Vesh (GeckoLib)
        fr.behemoon.varkhun.VarkhunModule.register(modBus); // v2.31.0: Varkhûn (GeckoLib), egg only for now
        dev.behemothmoon.registry.CampFarm.BLOCKS.register(modBus); // v2.29.0: the end-game workshops
        dev.behemothmoon.registry.CampFarm.ITEMS.register(modBus);
        dev.behemothmoon.registry.CampFarm.BLOCK_ENTITIES.register(modBus);
        dev.behemothmoon.registry.CampFarm.MENUS.register(modBus);
        dev.behemothmoon.registry.ScarletFarm.RECIPE_TYPES.register(modBus);
        dev.behemothmoon.registry.ScarletFarm.SERIALIZERS.register(modBus);
        dev.behemothmoon.registry.ScarletFarm.POIS.register(modBus); // v2.27.0: the remains
        dev.behemothmoon.registry.RegolithFarm.POIS.register(modBus); // v2.24.0: the filled feeders
        dev.behemothmoon.registry.MoonSets.register(modBus);
        dev.behemothmoon.registry.ModFeatures.FEATURES.register(modBus);
        dev.behemothmoon.lieux.HorsDesLieux.TYPES.register(modBus);
        dev.behemothmoon.registry.ModParticles.PARTICLES.register(modBus);
        dev.behemothmoon.gear.VeshGear.ITEMS.register(modBus); // v2.31.0: the Drake de Vesh's gear
        dev.behemothmoon.heritage.Heritages.register(modBus); // v2.37.0: the bosses' heritages
        dev.behemothmoon.vesh.VeshRegistre.register(modBus); // the moon of Vesh
        dev.behemothmoon.farm.BiomeRod.ITEMS.register(modBus); // v2.31.0: the three biome rods
        dev.behemothmoon.val.ValPostBlocks.register(modBus); // v2.32.0: the Val's people (ChatGPT's V4/V5)
        dev.behemothmoon.val.ValInnBlocks.register(modBus); // v2.33.0: the inn, the stool, the phonograph
        dev.behemothmoon.val.ValInn.register(modBus);
        dev.behemothmoon.val.ValSounds.register(modBus);
        dev.behemothmoon.val.ValCitizens.register(modBus);
        dev.behemothmoon.val.ArchitectureVal.register(modBus); // v2.35.0: 184 building blocks (ChatGPT), creative tab of their own
        dev.behemothmoon.legion.ArchitectureLegion.register(modBus);
        dev.behemothmoon.batir.BatirRegistre.register(modBus);
        dev.behemothmoon.croissant.ArchitectureCroissant.register(modBus);
        dev.behemothmoon.thalven.Astrolabe.register(modBus);
        dev.behemothmoon.boussole.Boussole.register(modBus); // the son's compass: the way to Khar'Zuul
        dev.behemothmoon.croissant.Escales.register(modBus); // v2.36.0 - its people, their posts and goods
        dev.behemothmoon.val.Meubles.register(modBus); // the elders' furniture, the two trophies
        dev.behemothmoon.aelthir.MiroirAelthir.register(modBus);
        dev.behemothmoon.fusion.Fusions.register(modBus); // v2.44.0: what melts the pack's mods together
        dev.behemothmoon.arsenal.Arsenal.register(modBus); // v2.48.0: weapons, relics and companions
        dev.behemothmoon.alliances.Alliances.register(modBus); // v2.49.0: the last twelve bonds between mods
        if (net.minecraftforge.fml.ModList.get().isLoaded("irons_spellbooks")) {
            dev.behemothmoon.sorts.Parchemins.register(modBus); // v2.46.0: the bosses' spells
        }
        dev.behemothmoon.liens.Liens.register(modBus); // v2.43.0: the links with the pack's other mods
        ModEntities.ENTITIES.register(modBus);
        ModEnchantments.ENCHANTMENTS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        modBus.addListener(ModEntities::onAttributes);
        modBus.addListener(ModEntities::onSpawnPlacements);
        modBus.addListener(ModItems::onBuildCreativeTabs);
        modBus.addListener(BehemothMoon::commonSetup);

        // Injects the generated Enhanced Celestials lunar event (built from the config) as a built-in data pack.
        modBus.addListener(GeneratedPack::onAddPackFinders);

        if (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT
                && net.minecraftforge.fml.ModList.get().isLoaded("epicfight")) {
            // Glow of the 3D Behemoth armour on players and mobs animated by Epic Fight
            // (the class is only loaded when Epic Fight is there).
            dev.behemothmoon.client.compat.EpicFightGlow.register(modBus);
        }

        // Forge-bus handlers (ticks, spawns, commands...) are registered through @Mod.EventBusSubscriber.
        MinecraftForge.EVENT_BUS.addListener(dev.behemothmoon.command.BMCommand::onRegisterCommands);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            BMNetwork.register();
            ModTriggers.register();
            dev.behemothmoon.farm.ValeFarmEvents.compost();
            raiseCaps();
        });
    }

    /**
     * v2.37.0 (Alexandre: 5,048 HP for the Lord of the Legions, 3,000 for Korvath) - the game holds every creature under
     * 1,024 HP; the limit is raised, for them and for what Paliers adds to them. Nobody else's health changes.
     * v2.38.0 (Alexandre: "take the limit away, I want them to really serve") - so are those of the armour (30) and of its
     * toughness (20): the great suits, of this mod and of the others, now protect for all they are worth.
     */
    private static void raiseCaps() {
        raise(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, 1_000_000.0, "health");
        raise(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR, 1_000.0, "armour");
        raise(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS, 1_000.0, "toughness");
    }

    private static void raise(net.minecraft.world.entity.ai.attributes.Attribute a, double wanted, String what) {
        if (!(a instanceof net.minecraft.world.entity.ai.attributes.RangedAttribute r) || r.getMaxValue() >= wanted) {
            return;
        }
        try {
            for (var f : net.minecraft.world.entity.ai.attributes.RangedAttribute.class.getDeclaredFields()) {
                if (f.getType() == double.class && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                    f.setAccessible(true);
                    if (f.getDouble(r) == r.getMaxValue()) { // (its minimum is another number: only the maximum matches)
                        f.setDouble(r, wanted);
                        LOGGER.info("[Behemoon] {} limit raised to {}", what, r.getMaxValue());
                        return;
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("[Behemoon] the {} limit could not be raised, it stays at {}: {}", what, r.getMaxValue(), e.toString());
        }
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
