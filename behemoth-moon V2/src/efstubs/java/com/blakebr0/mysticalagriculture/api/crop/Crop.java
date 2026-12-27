// Compile-time stub (signature only, from Mystical Agriculture 7.0.24): the real class comes with that mod; never packaged.
package com.blakebr0.mysticalagriculture.api.crop;

import com.blakebr0.mysticalagriculture.api.lib.LazyIngredient;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.function.Supplier;

public class Crop {
    public Crop(ResourceLocation id, CropTier tier, CropType type, CropTextures textures, LazyIngredient craftingMaterial) { }

    public CropRecipes getRecipeConfig() { throw new AssertionError(); }

    public Crop setCruxBlock(Supplier<? extends Block> crux) { throw new AssertionError(); }
}
