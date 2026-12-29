package dev.behemothmoon.sorts;

import com.google.gson.JsonObject;
import dev.behemothmoon.heritage.Heritages.Tenue;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import java.util.Locale;

/**
 * v2.46.0 - "behemothmoon:parchemin": {"boss", "ingredients"}: an ordinary shapeless recipe whose result is the scroll of that boss's spell, made
 * by Iron's Spells itself (how it writes a spell on a scroll is its own business). Read only when that mod is there: its condition says so.
 */
public final class RecetteDeParchemin implements RecipeSerializer<ShapelessRecipe> {

    @Override
    public ShapelessRecipe fromJson(ResourceLocation id, JsonObject o) {
        NonNullList<Ingredient> l = NonNullList.create();
        GsonHelper.getAsJsonArray(o, "ingredients").forEach(x -> l.add(Ingredient.fromJson(x)));
        ItemStack s = Parchemins.de(Tenue.valueOf(GsonHelper.getAsString(o, "boss").toUpperCase(Locale.ROOT)), 1);
        return new ShapelessRecipe(id, "", CraftingBookCategory.MISC, s, l);
    }

    @Override
    public ShapelessRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf b) {
        return RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(id, b);
    }

    @Override
    public void toNetwork(FriendlyByteBuf b, ShapelessRecipe r) {
        RecipeSerializer.SHAPELESS_RECIPE.toNetwork(b, r);
    }
}
