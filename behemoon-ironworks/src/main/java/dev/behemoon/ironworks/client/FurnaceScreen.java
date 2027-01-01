package dev.behemoon.ironworks.client;

import dev.behemoon.ironworks.furnace.FurnaceMenu;
import ironfurnaces.gui.furnaces.BlockIronFurnaceScreenBase;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The screen of Iron Furnaces, as it is: the same buttons, the same augments. */
public class FurnaceScreen extends BlockIronFurnaceScreenBase<FurnaceMenu> {

    public FurnaceScreen(FurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.GUI = GUI_NETHERITE;
    }
}
