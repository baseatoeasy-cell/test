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

    private ModFeatures() {
    }
}
