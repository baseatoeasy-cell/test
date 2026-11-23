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
    private static final String VERSION = "1";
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
