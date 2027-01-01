package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.worldgen.GiantJadeTreeFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The mod's own world generation features (v2.10.0). */
public final class ModFeatures {

    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, BehemothMoon.MOD_ID);

    /** behemothmoon:giant_jade_tree - the great trees of the Selenian vale. */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> GIANT_JADE_TREE = FEATURES.register("giant_jade_tree", GiantJadeTreeFeature::new);

    /** v2.18.1: one great jade with a Jade Dragon's den per territory of the Vale. */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> JADE_DRAGON_DEN = FEATURES.register("jade_dragon_den",
            dev.behemothmoon.worldgen.JadeDenFeature::new);

    /** v2.13.0: clusters of crystal stalagmites and stalactites (config: the spike block). */
    public static final RegistryObject<Feature<net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration>> CAVE_SPIKES =
            FEATURES.register("cave_spikes", () -> new dev.behemothmoon.worldgen.CaveSpikeFeature(
                    net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration.CODEC));
    /** v2.13.0: no lava under the Vale. */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> LAVA_TO_WATER = FEATURES.register("lava_to_water",
            () -> new dev.behemothmoon.worldgen.LavaToWaterFeature(NoneFeatureConfiguration.CODEC));

    /** v2.27.0: the places of death of the scarlet wastes (the Charognards' feeding grounds). */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> REMAINS_SITE = FEATURES.register("remains_site",
            dev.behemothmoon.worldgen.RemainsSiteFeature::new);
    /** v2.27.0: one Drake de Vesh's nest per territory of the scarlet wastes, on its summit. */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> DRAKE_NEST = FEATURES.register("drake_nest",
            dev.behemothmoon.worldgen.DrakeNestFeature::new);

    /** v2.36.0: a stone bridge of the Vale over a river, here and there. */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> PONT_DU_VAL = FEATURES.register("pont_du_val",
            dev.behemothmoon.worldgen.PontDuVal.Trait::new);

    /** v2.36.0: Thalven's sanctuary, under an isle of the Crescent. */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SANCTUAIRE = FEATURES.register("sanctuaire_de_thalven",
            dev.behemothmoon.worldgen.SanctuaireTrait::new);

    /** v2.50.0: the villages of the Vale, the strongholds of the Legion, the camps of the Crescent. */
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> LIEUX = FEATURES.register("lieux", dev.behemothmoon.lieux.Pose::new);

    private ModFeatures() {
    }
}
