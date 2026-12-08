package dev.behemothmoon.recipe;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

/**
 * v2.20.0 - a shaped recipe that grafts onto an item and keeps what that item carries (name, enchantments, trim,
 * wear): the result takes the tag of the ingredient in the middle of the grid. Used for the Plastron d'Envol de jade
 * (four Draconic Scales around a selenite chestplate). Type behemothmoon:graft, same JSON as minecraft:crafting_shaped.
 */
public class GraftRecipe extends ShapedRecipe {

    public GraftRecipe(ShapedRecipe base) {
        super(base.getId(), base.getGroup(), base.category(), base.getWidth(), base.getHeight(), base.getIngredients(),
                base.getResultItem(RegistryAccess.EMPTY), base.showNotification());
    }

    @Override
    public ItemStack assemble(CraftingContainer grid, RegistryAccess access) {
        ItemStack out = super.assemble(grid, access);
        int w = grid.getWidth(), h = grid.getHeight();
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack in = grid.getItem(i);
            boolean middle = (i % w) == w / 2 && (i / w) == h / 2;
            if (middle && in.hasTag()) {
                out.setTag(in.getTag().copy());
            }
        }
        return out;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    public static final RecipeSerializer<GraftRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public GraftRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new GraftRecipe(RecipeSerializer.SHAPED_RECIPE.fromJson(id, json));
        }

        @Override
        public GraftRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new GraftRecipe(RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, GraftRecipe recipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe);
        }
    };
}
