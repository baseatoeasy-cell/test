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
    private static final String VERSION = "4";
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
        CHANNEL.messageBuilder(FortDesk.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FortDesk::encode).decoder(FortDesk::decode).consumerNetworkThread(FortDesk::handle).add();
        CHANNEL.messageBuilder(FortAction.class, 3, NetworkDirection.PLAY_TO_SERVER)
                .encoder(FortAction::encode).decoder(FortAction::decode).consumerMainThread(FortAction::handle).add();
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

    // ------------------------------------------------------------------ the fort officer's desk

    public static void sendFortDesk(ServerPlayer player, dev.thievestides.entity.NavyOfficerEntity officer, dev.thievestides.fort.FortData.Fort f) {
        CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), FortDesk.of(player, officer, f));
    }

    public static void fortAction(int officer, int action) {
        CHANNEL.sendToServer(new FortAction(officer, action));
    }

    /** What the desk shows (server -> client). Seconds: -1 no raid planned, -2 due now. Cost -1 at the top level. */
    public record FortDesk(int officer, String warden, boolean isWarden, boolean fallen, boolean raid, int threat, int repelled, int seconds,
                           int level, int builtLevel, int building, int nextCost, int nextRank, int repairCost, int doubloons,
                           int strength, int raidPoints, int raidSize, int guns, int guards, int standing, int rank, int grudge, int grudgeLevel,
                           int[] hire, int recruits, int maxRecruits, int bonusOpen, int bonusWon) {
        static FortDesk of(ServerPlayer p, dev.thievestides.entity.NavyOfficerEntity officer, dev.thievestides.fort.FortData.Fort f) {
            long now = p.level().getGameTime();
            int seconds = f.warden == null ? -1 : f.nextRaid <= now ? -2 : (int) ((f.nextRaid - now) / 20);
            int building = f.job != null ? Math.max(1, Math.round(f.job.progress() * 100)) : f.builtLevel < f.level ? 1 : 0;
            int next = Math.min(dev.thievestides.fort.FortPlans.MAX, f.level + 1);
            return new FortDesk(officer.getId(), f.wardenName, p.getUUID().equals(f.warden), f.fallen, f.raid, f.threat, f.repelled, seconds,
                    f.level, f.builtLevel, building, dev.thievestides.fort.Forts.upgradeCost(p, f),
                    dev.thievestides.fort.Forts.rankFor(next).ordinal(),
                    dev.thievestides.fort.Forts.repairCost(p), dev.thievestides.fort.Forts.doubloons(p),
                    dev.thievestides.fort.Forts.strength(f), dev.thievestides.fort.Forts.raidPoints(f),
                    dev.thievestides.PirateRaids.partyFor(dev.thievestides.fort.Forts.raidPoints(f)).size(),
                    dev.thievestides.fort.FortPlans.get(dev.thievestides.fort.Forts.built(f)).cannons, dev.thievestides.fort.Forts.garrisonSize(f),
                    dev.thievestides.Standing.points(p), dev.thievestides.Standing.rank(p).ordinal(),
                    dev.thievestides.Grudge.points(p), dev.thievestides.Grudge.level(p),
                    new int[]{dev.thievestides.fort.FortGarrison.recruitCost(p, 0), dev.thievestides.fort.FortGarrison.recruitCost(p, 1),
                            dev.thievestides.fort.FortGarrison.recruitCost(p, 2), dev.thievestides.fort.FortGarrison.recruitCost(p, 3)},
                    dev.thievestides.fort.FortGarrison.recruits(p.serverLevel(), f), dev.thievestides.fort.FortGarrison.maxRecruits(f),
                    f.bonusOpen, f.bonusWon);
        }

        static void encode(FortDesk m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.officer);
            buf.writeUtf(m.warden);
            buf.writeBoolean(m.isWarden);
            buf.writeBoolean(m.fallen);
            buf.writeBoolean(m.raid);
            for (int v : new int[]{m.threat, m.repelled, m.seconds, m.level, m.builtLevel, m.building, m.nextCost, m.nextRank,
                    m.repairCost, m.doubloons, m.strength, m.raidPoints, m.raidSize, m.guns, m.guards, m.standing, m.rank, m.grudge, m.grudgeLevel,
                    m.hire[0], m.hire[1], m.hire[2], m.hire[3], m.recruits, m.maxRecruits, m.bonusOpen, m.bonusWon}) {
                buf.writeInt(v);
            }
        }

        static FortDesk decode(FriendlyByteBuf buf) {
            int officer = buf.readVarInt();
            String warden = buf.readUtf();
            boolean isWarden = buf.readBoolean(), fallen = buf.readBoolean(), raid = buf.readBoolean();
            int[] v = new int[27];
            for (int i = 0; i < v.length; i++) v[i] = buf.readInt();
            return new FortDesk(officer, warden, isWarden, fallen, raid, v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9],
                    v[10], v[11], v[12], v[13], v[14], v[15], v[16], v[17], v[18], new int[]{v[19], v[20], v[21], v[22]}, v[23], v[24], v[25], v[26]);
        }

        static void handle(FortDesk m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> dev.thievestides.client.FortScreen.open(m)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** A button of the desk (client -> server). */
    public record FortAction(int officer, int action) {
        static void encode(FortAction m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.officer);
            buf.writeVarInt(m.action);
        }

        static FortAction decode(FriendlyByteBuf buf) {
            return new FortAction(buf.readVarInt(), buf.readVarInt());
        }

        static void handle(FortAction m, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && player.level().getEntity(m.officer) instanceof dev.thievestides.entity.NavyOfficerEntity officer) {
                dev.thievestides.fort.Forts.action(player, officer, m.action);
            }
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
