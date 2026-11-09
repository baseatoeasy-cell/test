package dev.behemothmoon.network;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.world.LunarReport;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public final class BMNetwork {

    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            BehemothMoon.id("main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private BMNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(0, OpenAlmanac.class, OpenAlmanac::encode, OpenAlmanac::decode, OpenAlmanac::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void openAlmanac(ServerPlayer player, List<LunarReport.Block> blocks) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenAlmanac(blocks));
    }

    /** Server -> client: the almanac's text; the client paginates it with its own font and opens a book. */
    public record OpenAlmanac(List<LunarReport.Block> blocks) {

        public static void encode(OpenAlmanac msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.blocks.size());
            for (LunarReport.Block block : msg.blocks) {
                buf.writeBoolean(block.pageBreak());
                buf.writeComponent(block.text());
            }
        }

        public static OpenAlmanac decode(FriendlyByteBuf buf) {
            int size = Math.min(buf.readVarInt(), 512);
            List<LunarReport.Block> blocks = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                boolean pageBreak = buf.readBoolean();
                Component text = buf.readComponent();
                blocks.add(new LunarReport.Block(text, pageBreak));
            }
            return new OpenAlmanac(blocks);
        }

        public static void handle(OpenAlmanac msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> dev.behemothmoon.client.ClientAlmanac.open(msg.blocks)));
            ctx.get().setPacketHandled(true);
        }
    }
}
