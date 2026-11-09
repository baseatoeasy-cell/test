package dev.behemothmoon.network;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.Supplier;

public final class BMNetwork {

    /** Bumped whenever a packet changes: client and server must run the same version of the mod. */
    private static final String PROTOCOL = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            BehemothMoon.id("main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private BMNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(0, OpenAlmanac.class, OpenAlmanac::encode, OpenAlmanac::decode, OpenAlmanac::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void openAlmanac(ServerPlayer player, AlmanacData data) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenAlmanac(data));
    }

    /** Server -> client: opens the Lunar Almanac screen with the server's data. */
    public record OpenAlmanac(AlmanacData data) {

        public static void encode(OpenAlmanac msg, FriendlyByteBuf buf) {
            msg.data.encode(buf);
        }

        public static OpenAlmanac decode(FriendlyByteBuf buf) {
            return new OpenAlmanac(AlmanacData.decode(buf));
        }

        public static void handle(OpenAlmanac msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> dev.behemothmoon.client.AlmanacScreen.open(msg.data)));
            ctx.get().setPacketHandled(true);
        }
    }
}
