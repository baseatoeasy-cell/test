package dev.behemoon.ironworks.furnace;

import dev.behemoon.ironworks.Ironworks;
import ironfurnaces.container.furnaces.BlockIronFurnaceContainerBase;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;

public class FurnaceMenu extends BlockIronFurnaceContainerBase {

    public FurnaceMenu(int id, Inventory inventory, BlockPos pos) {
        super(Ironworks.FURNACE_MENU.get(), id, inventory.player.level(), pos, inventory, inventory.player);
    }
}
