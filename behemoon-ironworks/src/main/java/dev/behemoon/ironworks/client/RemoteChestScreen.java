package dev.behemoon.ironworks.client;

import dev.behemoon.ironworks.chest.RemoteChestMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedstorage.client.gui.StorageTranslationHelper;

/** The same screen as at the chest. */
public class RemoteChestScreen extends StorageScreenBase<RemoteChestMenu> {

    public RemoteChestScreen(RemoteChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected String getStorageSettingsTabTooltip() {
        return StorageTranslationHelper.INSTANCE.translGui("settings.tooltip");
    }
}
