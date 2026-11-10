package dev.linkedcrafting.network;

import dev.linkedcrafting.LinkedCrafting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {

    private static final String PROTOCOL = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            LinkedCrafting.id("main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private static boolean registered;

    private ModNetwork() {
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        int id = 0;
        CHANNEL.messageBuilder(SyncStoragePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncStoragePacket::encode)
                .decoder(SyncStoragePacket::decode)
                .consumerMainThread(SyncStoragePacket::handle)
                .add();
        CHANNEL.messageBuilder(StorageClickPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(StorageClickPacket::encode)
                .decoder(StorageClickPacket::decode)
                .consumerMainThread(StorageClickPacket::handle)
                .add();
        CHANNEL.messageBuilder(FillGridPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(FillGridPacket::encode)
                .decoder(FillGridPacket::decode)
                .consumerMainThread(FillGridPacket::handle)
                .add();
    }

    public static void sendToPlayer(ServerPlayer player, Object message) {
        if (player.connection == null) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    public static void sendToServer(Object message) {
        CHANNEL.sendToServer(message);
    }
}
