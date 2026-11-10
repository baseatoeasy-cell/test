package dev.linkedcrafting.network;

import dev.linkedcrafting.menu.LinkedCraftingMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: a click on the storage panel. */
public record StorageClickPacket(int containerId, int entryId, int action) {

    public static void encode(StorageClickPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.containerId);
        buf.writeVarInt(msg.entryId);
        buf.writeByte(msg.action);
    }

    public static StorageClickPacket decode(FriendlyByteBuf buf) {
        return new StorageClickPacket(buf.readVarInt(), buf.readVarInt(), buf.readByte());
    }

    public static void handle(StorageClickPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player == null || player.isSpectator()) {
            return;
        }
        if (player.containerMenu instanceof LinkedCraftingMenu menu
                && menu.containerId == msg.containerId
                && menu.stillValid(player)) {
            menu.handleStorageClick(player, msg.entryId, msg.action);
        }
    }
}
