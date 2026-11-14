package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * Behemoon, the moon of the war (v2.8.0): the dimension and its biomes (data/behemothmoon/dimension, worldgen; generated
 * by tools/make_behemoon_dimension.py). It is reached only through the light of a Selenian altar (BifrostTravel).
 */
public final class Behemoon {

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, BehemothMoon.id("behemoon"));
    public static final ResourceKey<Biome> SELENIAN_VALE = ResourceKey.create(Registries.BIOME, BehemothMoon.id("selenian_vale"));
    public static final ResourceKey<Biome> REGOLITH_SEAS = ResourceKey.create(Registries.BIOME, BehemothMoon.id("regolith_seas"));
    public static final ResourceKey<Biome> SCARLET_WASTES = ResourceKey.create(Registries.BIOME, BehemothMoon.id("scarlet_wastes"));
    public static final ResourceKey<Biome> SCARLET_SEA = ResourceKey.create(Registries.BIOME, BehemothMoon.id("scarlet_sea"));

    private Behemoon() {
    }

    public static boolean is(Level level) {
        return level.dimension().equals(LEVEL);
    }
}
