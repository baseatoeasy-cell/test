package dev.behemoon.ironworks.chest;

import com.google.gson.JsonObject;
import dev.behemoon.ironworks.Ironworks;
import javax.annotation.Nullable;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.item.StackStorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.item.StorageBlockItem;

/** The recipe of a chest made from another one: a full chest gives a full chest. */
public class KeepRecipe extends ShapedRecipe {

    public KeepRecipe(ShapedRecipe like) {
        super(like.getId(), like.getGroup(), like.category(), like.getRecipeWidth(), like.getRecipeHeight(), like.getIngredients(), like.getResultItem(RegistryAccess.EMPTY), like.showNotification());
    }

    private static ItemStack chest(CraftingContainer grid) {
        for (int i = 0; i < grid.getContainerSize(); i++) {
            if (grid.getItem(i).getItem() instanceof StorageBlockItem) {
                return grid.getItem(i);
            }
        }
        return ItemStack.EMPTY;
    }

    /** Two chests in one item, or a chest linked to others: placed, then upgraded in place. */
    @Override
    public boolean matches(CraftingContainer grid, Level level) {
        return super.matches(grid, level) && !TierChestBlock.isDouble(chest(grid)) && !StorageBlockEntity.hasLinkedStorageEndpoint(chest(grid));
    }

    @Override
    public ItemStack assemble(CraftingContainer grid, RegistryAccess access) {
        ItemStack result = super.assemble(grid, access);
        CompoundTag tag = chest(grid).getTag();
        if (tag != null) {
            tag = tag.copy();
            for (String look : new String[]{"woodType", StorageBlockItem.MAIN_COLOR_TAG, StorageBlockItem.ACCENT_COLOR_TAG}) {
                tag.remove(look);
            }
            boolean full = tag.contains("uuid");
            if (!full) { // only its size was written in it: it has another one now
                tag.remove(StackStorageWrapper.NUMBER_OF_INVENTORY_SLOTS_TAG);
                tag.remove(StackStorageWrapper.NUMBER_OF_UPGRADE_SLOTS_TAG);
            }
            result.setTag(tag.isEmpty() ? null : tag);
            if (full) {
                StorageBlockItem.setNumberOfInventorySlots(result, StorageBlockItem.getDefaultNumberOfInventorySlots(result));
                StorageBlockItem.setNumberOfUpgradeSlots(result, StorageBlockItem.getDefaultNumberOfUpgradeSlots(result));
            }
        }
        return result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Ironworks.KEEP_RECIPE.get();
    }

    public static class Serializer implements RecipeSerializer<KeepRecipe> {

        @Override
        public KeepRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new KeepRecipe(RecipeSerializer.SHAPED_RECIPE.fromJson(id, json));
        }

        @Nullable
        @Override
        public KeepRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            ShapedRecipe like = RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buffer);
            return like == null ? null : new KeepRecipe(like);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, KeepRecipe recipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buffer, recipe);
        }
    }
}
