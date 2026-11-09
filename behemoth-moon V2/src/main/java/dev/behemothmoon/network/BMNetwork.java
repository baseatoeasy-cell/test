package dev.behemothmoon.network;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.block.MeteorBeaconBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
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
    private static final String PROTOCOL = "4";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            BehemothMoon.id("main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private BMNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(0, OpenAlmanac.class, OpenAlmanac::encode, OpenAlmanac::decode, OpenAlmanac::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1, OpenBeacon.class, OpenBeacon::encode, OpenBeacon::decode, OpenBeacon::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(2, ToggleBeacon.class, ToggleBeacon::encode, ToggleBeacon::decode, ToggleBeacon::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void openBeacon(ServerPlayer player, BeaconInfo info) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenBeacon(info));
    }

    public static void toggleBeacon(BlockPos pos) {
        CHANNEL.sendToServer(new ToggleBeacon(pos, false));
    }

    public static void toggleBeaconSound(BlockPos pos) {
        CHANNEL.sendToServer(new ToggleBeacon(pos, true));
    }

    /** Server -> client: opens (or refreshes) the Meteor Beacon menu. */
    public record OpenBeacon(BeaconInfo info) {

        public static void encode(OpenBeacon msg, FriendlyByteBuf buf) {
            msg.info.encode(buf);
        }

        public static OpenBeacon decode(FriendlyByteBuf buf) {
            return new OpenBeacon(BeaconInfo.decode(buf));
        }

        public static void handle(OpenBeacon msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> dev.behemothmoon.client.MeteorBeaconScreen.open(msg.info)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Client -> server: the on/off button (sound = false) or the sound button (sound = true) of the Meteor Beacon menu. */
    public record ToggleBeacon(BlockPos pos, boolean sound) {

        public static void encode(ToggleBeacon msg, FriendlyByteBuf buf) {
            buf.writeBlockPos(msg.pos);
            buf.writeBoolean(msg.sound);
        }

        public static ToggleBeacon decode(FriendlyByteBuf buf) {
            return new ToggleBeacon(buf.readBlockPos(), buf.readBoolean());
        }

        public static void handle(ToggleBeacon msg, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (player == null || player.distanceToSqr(Vec3.atCenterOf(msg.pos)) > 8 * 8
                        || !player.level().isLoaded(msg.pos)
                        || !(player.level().getBlockEntity(msg.pos) instanceof MeteorBeaconBlockEntity beacon)) {
                    return;
                }
                if (msg.sound) {
                    beacon.toggleSound();
                } else {
                    beacon.toggle();
                }
                beacon.recompute();
                openBeacon(player, beacon.info());
            });
            ctx.get().setPacketHandled(true);
        }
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
