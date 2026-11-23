package dev.thievestides.net;

import dev.thievestides.ThievesTides;
import dev.thievestides.block.PirateCannonBlockEntity;
import dev.thievestides.item.FlintlockItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/** Client -> server actions: fire the aimed gun, fire the manned cannon. */
public final class TidesNetwork {
    private static final String VERSION = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(ThievesTides.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public static final int FIRE_GUN = 0;
    public static final int FIRE_CANNON = 1;
    public static final int LOAD_CANNON = 2;
    /** A player at one of the guns of a captured ship under sail: fire it / go to the next gun. */
    public static final int SHIP_FIRE = 3;
    public static final int SHIP_NEXT_GUN = 4;
    /** Her captain scuttles his ship (inventory button). */
    public static final int SHIP_SCUTTLE = 5;

    private TidesNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(Action.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Action::encode).decoder(Action::decode).consumerMainThread(Action::handle).add();
        CHANNEL.messageBuilder(Logbook.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Logbook::encode).decoder(Logbook::decode).consumerNetworkThread(Logbook::handle).add();
    }

    /** Server: opens the logbook of this player on his screen, with what it shows. */
    public static void sendLogbook(ServerPlayer player) {
        CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), Logbook.of(player));
    }

    /** What the logbook shows (server -> client). */
    public record Logbook(int grudge, int grudgeLevel, int standing, int rank, int raidMinutes) {
        public static Logbook of(ServerPlayer p) {
            return new Logbook(dev.thievestides.Grudge.points(p), dev.thievestides.Grudge.level(p), dev.thievestides.Standing.points(p),
                    dev.thievestides.Standing.rank(p).ordinal(), dev.thievestides.PirateRaids.minutesToRaid(p));
        }

        static void encode(Logbook m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.grudge);
            buf.writeVarInt(m.grudgeLevel);
            buf.writeInt(m.standing);
            buf.writeVarInt(m.rank);
            buf.writeInt(m.raidMinutes);
        }

        static Logbook decode(FriendlyByteBuf buf) {
            return new Logbook(buf.readVarInt(), buf.readVarInt(), buf.readInt(), buf.readVarInt(), buf.readInt());
        }

        static void handle(Logbook m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> dev.thievestides.client.LogbookScreen.open(m)));
            ctx.get().setPacketHandled(true);
        }
    }

    public static void send(int action) {
        CHANNEL.sendToServer(new Action(action));
    }

    public record Action(int action) {
        static void encode(Action msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.action);
        }

        static Action decode(FriendlyByteBuf buf) {
            return new Action(buf.readVarInt());
        }

        static void handle(Action msg, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            if (msg.action == FIRE_GUN) {
                if (player.isUsingItem() && player.getUseItem().getItem() instanceof FlintlockItem gun) gun.fire(player);
            } else if (msg.action == FIRE_CANNON) {
                PirateCannonBlockEntity.fireManned(player);
            } else if (msg.action == LOAD_CANNON) {
                PirateCannonBlockEntity.reloadManned(player);
            } else if (msg.action == SHIP_FIRE && player.getVehicle() instanceof dev.thievestides.ship.ShipEntity ship) {
                ship.gunnerFire(player);
            } else if (msg.action == SHIP_NEXT_GUN && player.getVehicle() instanceof dev.thievestides.ship.ShipEntity ship) {
                ship.nextGun(player);
            } else if (msg.action == SHIP_SCUTTLE) {
                dev.thievestides.ship.ShipEntity ship = dev.thievestides.ship.ShipEntity.captainsShip(player);
                if (ship != null) ship.scuttle(player);
            }
            ctx.get().setPacketHandled(true);
        }
    }
}
