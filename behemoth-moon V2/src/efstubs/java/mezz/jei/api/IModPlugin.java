package mezz.jei.api;

import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.ResourceLocation;

/** Compile-time stub (JEI 15.x); not packaged. */
public interface IModPlugin {
    ResourceLocation getPluginUid();

    default void registerRecipes(IRecipeRegistration registration) {
    }

    default void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
    }

    default void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime jeiRuntime) {
    }
}
