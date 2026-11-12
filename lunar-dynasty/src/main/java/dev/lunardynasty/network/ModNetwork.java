package dev.lunardynasty.network;

import dev.lunardynasty.LunarDynasty;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            LunarDynasty.id("main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static boolean registered;

    private ModNetwork() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        CHANNEL.messageBuilder(MoonStatePacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(MoonStatePacket::encode)
                .decoder(MoonStatePacket::decode)
                .consumerMainThread(MoonStatePacket::handle)
                .add();
    }
}
