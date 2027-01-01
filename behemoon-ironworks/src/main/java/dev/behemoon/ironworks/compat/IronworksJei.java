package dev.behemoon.ironworks.compat;

import dev.behemoon.ironworks.Ironworks;
import dev.behemoon.ironworks.Tier;
import dev.behemoon.ironworks.client.ChestScreen;
import dev.behemoon.ironworks.client.FurnaceScreen;
import ironfurnaces.init.Registration;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** JEI: the furnaces cook, blast and smoke; a page for each thing; the buttons of the chests keep their place. */
@JeiPlugin
public class IronworksJei implements IModPlugin {

    @Override
    public ResourceLocation getPluginUid() {
        return Ironworks.id("jei");
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (Tier tier : Tier.values()) {
            ItemStack furnace = new ItemStack(Ironworks.FURNACES.get(tier).get());
            registration.addRecipeCatalyst(furnace, RecipeTypes.SMELTING);
            registration.addRecipeCatalyst(furnace, RecipeTypes.BLASTING);
            registration.addRecipeCatalyst(furnace, RecipeTypes.SMOKING);
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (Tier tier : Tier.values()) {
            ItemStack furnace = new ItemStack(Ironworks.FURNACES.get(tier).get());
            ItemStack chest = new ItemStack(Ironworks.CHESTS.get(tier).get());
            registration.addItemStackInfo(List.of(furnace, new ItemStack(Ironworks.FURNACE_UPGRADES.get(tier).get())),
                    Component.translatable("jei.behemoon_ironworks.furnace." + tier.id), Component.translatable("jei.behemoon_ironworks.furnace.all"));
            registration.addItemStackInfo(List.of(chest, new ItemStack(Ironworks.CHEST_UPGRADES.get(tier).get())),
                    Component.translatable("jei.behemoon_ironworks.chest." + tier.id), Component.translatable("jei.behemoon_ironworks.chest.all"));
        }
        List<ItemStack> link = new ArrayList<>();
        link.add(new ItemStack(Ironworks.ENDER_LINK.get()));
        registration.addItemStackInfo(link, Component.translatable("jei.behemoon_ironworks.link"));
        registration.addItemStackInfo(List.of(new ItemStack(Registration.NETHERITE_FURNACE.get())), Component.translatable("jei.behemoon_ironworks.netherite"));
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(FurnaceScreen.class, 79, 35, 24, 17, RecipeTypes.SMELTING, RecipeTypes.BLASTING, RecipeTypes.SMOKING);
        registration.addGuiContainerHandler(ChestScreen.class, new IGuiContainerHandler<>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(ChestScreen screen) {
                return screen.sides();
            }
        });
    }
}
