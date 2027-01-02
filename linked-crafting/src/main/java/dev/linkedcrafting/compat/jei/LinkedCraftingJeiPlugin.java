package dev.linkedcrafting.compat.jei;

import dev.linkedcrafting.LinkedCrafting;
import dev.linkedcrafting.ModRegistry;
import dev.linkedcrafting.client.LinkedCraftingScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * JEI integration:
 * <ul>
 *     <li>the '+' button of crafting recipes fills the grid from the connected storage;</li>
 *     <li>the table is shown as a crafting catalyst;</li>
 *     <li>R / U (recipes / uses) work on the items of the storage panel.</li>
 * </ul>
 */
@JeiPlugin
public class LinkedCraftingJeiPlugin implements IModPlugin {

    @Nullable
    private static IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        return LinkedCrafting.id("jei_plugin");
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new LinkedTransferHandler(registration.getTransferHelper()), RecipeTypes.CRAFTING);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModRegistry.LINKED_CRAFTING_TABLE_ITEM.get()), RecipeTypes.CRAFTING);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addItemStackInfo(new ItemStack(ModRegistry.LINKED_CRAFTING_TABLE_ITEM.get()), Component.translatable("jei.linkedcrafting.info"));
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(LinkedCraftingScreen.class, new IGuiContainerHandler<LinkedCraftingScreen>() {
            @Override
            public Optional<IClickableIngredient<?>> getClickableIngredientUnderMouse(LinkedCraftingScreen screen, double mouseX, double mouseY) {
                IJeiRuntime rt = runtime;
                ItemStack stack = screen.getPanelStackAt(mouseX, mouseY);
                int[] cell = screen.getPanelCellAt(mouseX, mouseY);
                if (rt == null || stack == null || cell == null) {
                    return Optional.empty();
                }
                Rect2i area = new Rect2i(cell[0], cell[1], 16, 16);
                Optional<ITypedIngredient<ItemStack>> typed = rt.getIngredientManager().createTypedIngredient(VanillaTypes.ITEM_STACK, stack);
                return typed.map(t -> (IClickableIngredient<?>) new PanelIngredient<>(t, area));
            }
        });
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }

    private record PanelIngredient<T>(ITypedIngredient<T> typed, Rect2i area) implements IClickableIngredient<T> {
        @Override
        public ITypedIngredient<T> getTypedIngredient() {
            return typed;
        }

        @Override
        public Rect2i getArea() {
            return area;
        }
    }
}
