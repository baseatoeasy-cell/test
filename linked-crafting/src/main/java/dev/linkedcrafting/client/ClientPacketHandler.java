package dev.linkedcrafting.client;

import dev.linkedcrafting.menu.LinkedCraftingMenu;
import dev.linkedcrafting.network.SyncStoragePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class ClientPacketHandler {

    private ClientPacketHandler() {
    }

    public static void handleSync(SyncStoragePacket msg) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.containerMenu instanceof LinkedCraftingMenu menu && menu.containerId == msg.containerId()) {
            menu.addClientStorage(msg.storageBlocks(), msg.entries(), msg.last());
        }
    }
}
