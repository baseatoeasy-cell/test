package dev.behemothmoon.cinema;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.Supplier;

/** v2.38.0 - the film's messages: to the screen (start, a place and its shots, its land is there, stop) and back (a place asked for, the end). */
public final class CinemaNet {

    static final int START = 0, PLACE = 1, READY = 2, STOP = 3;
    private static SimpleChannel channel;

    private CinemaNet() {
    }

    public static void register(SimpleChannel c, int id) {
        channel = c;
        c.registerMessage(id, Show.class, Show::encode, Show::decode, Show::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        c.registerMessage(id + 1, Ask.class, (m, b) -> b.writeUtf(m.place(), 32), b -> new Ask(b.readUtf(32)), Ask::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    private static void send(ServerPlayer p, Show m) {
        channel.send(PacketDistributor.PLAYER.with(() -> p), m);
    }

    static void start(ServerPlayer p, CompoundTag plans, boolean again, BlockPos altar) {
        plans.putBoolean("again", again);
        plans.putLong("altar", altar.asLong());
        send(p, new Show(START, Cinema.VALE, plans));
    }

    static void place(ServerPlayer p, String place, CompoundTag plans) {
        send(p, new Show(PLACE, place, plans));
    }

    static void ready(ServerPlayer p, String place, boolean there) {
        CompoundTag t = new CompoundTag();
        t.putBoolean("there", there);
        send(p, new Show(READY, place, t));
    }

    static void stop(ServerPlayer p) {
        send(p, new Show(STOP, "", new CompoundTag()));
    }

    /** From the screen: the next place, or the end of the film (an empty name). */
    public static void ask(String place) {
        channel.sendToServer(new Ask(place));
    }

    public record Show(int what, String place, CompoundTag data) {

        static void encode(Show m, FriendlyByteBuf b) {
            b.writeByte(m.what);
            b.writeUtf(m.place, 32);
            b.writeNbt(m.data);
        }

        static Show decode(FriendlyByteBuf b) {
            int what = b.readByte();
            String place = b.readUtf(32);
            CompoundTag t = b.readNbt();
            return new Show(what, place, t == null ? new CompoundTag() : t);
        }

        static void handle(Show m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.behemothmoon.client.cinema.CinemaClient.receive(m.what, m.place, m.data)));
            ctx.get().setPacketHandled(true);
        }
    }

    public record Ask(String place) {

        static void handle(Ask m, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer p = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (p != null) {
                    if (m.place.isEmpty()) {
                        Cinema.finished(p);
                    } else {
                        Cinema.ask(p, m.place);
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }
}
