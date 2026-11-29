package mezz.jei.api.registration;

import mezz.jei.api.recipe.RecipeType;
import net.minecraft.world.item.ItemStack;

/** Compile-time stub (JEI 15.x); not packaged. */
public interface IRecipeCatalystRegistration {
    void addRecipeCatalyst(ItemStack ingredient, RecipeType<?>... recipeTypes);
}
