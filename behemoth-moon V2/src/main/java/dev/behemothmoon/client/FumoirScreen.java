package dev.behemothmoon.client;

import dev.behemothmoon.farm.Fumoir;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.recipebook.SmokingRecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** v2.25.1 - the Fumoir de campagne's screen: the Overworld smoker's. */
public class FumoirScreen extends AbstractFurnaceScreen<Fumoir.FumoirMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("textures/gui/container/smoker.png");

    public FumoirScreen(Fumoir.FumoirMenu menu, Inventory inv, Component title) {
        super(menu, new SmokingRecipeBookComponent(), inv, title, TEXTURE);
    }
}
