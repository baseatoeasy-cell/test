// Compile-time stub (signature only, from Mystical Agriculture 7.0.24): the real class comes with that mod; never packaged.
package com.blakebr0.mysticalagriculture.api.registry;

import com.blakebr0.mysticalagriculture.api.crop.Crop;
import com.blakebr0.mysticalagriculture.api.crop.CropTier;
import net.minecraft.resources.ResourceLocation;

public interface ICropRegistry {
    void register(Crop crop);

    CropTier getTierById(ResourceLocation id);
}
