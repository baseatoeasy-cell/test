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
    private static final String VERSION = "8";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(ThievesTides.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public static final int FIRE_GUN = 0;
    public static final int FIRE_CANNON = 1;
    public static final int LOAD_CANNON = 2;
    /** A player at one of the guns of a captured ship under sail: fire it / go to the next gun. */
    public static final int SHIP_FIRE = 3;
    public static final int SHIP_NEXT_GUN = 4;
    /** Her captain scuttles his ship (inventory button). */
    public static final int SHIP_SCUTTLE = 5;
    /** (05/12) The Lunge key: forward with an enchanted sword. */
    public static final int LUNGE = 6;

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
        CHANNEL.messageBuilder(WarTable.class, 4, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(WarTable::encode).decoder(WarTable::decode).consumerNetworkThread(WarTable::handle).add();
        CHANNEL.messageBuilder(TableAction.class, 5, NetworkDirection.PLAY_TO_SERVER)
                .encoder(TableAction::encode).decoder(TableAction::decode).consumerMainThread(TableAction::handle).add();
        CHANNEL.messageBuilder(CopixTalk.class, 6, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CopixTalk::encode).decoder(CopixTalk::decode).consumerNetworkThread(CopixTalk::handle).add();
        CHANNEL.messageBuilder(CopixAction.class, 7, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CopixAction::encode).decoder(CopixAction::decode).consumerMainThread(CopixAction::handle).add();
        CHANNEL.messageBuilder(PianoAction.class, 8, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PianoAction::encode).decoder(PianoAction::decode).consumerMainThread(PianoAction::handle).add();
        CHANNEL.messageBuilder(ArtistTalk.class, 9, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ArtistTalk::encode).decoder(ArtistTalk::decode).consumerNetworkThread(ArtistTalk::handle).add();
        CHANNEL.messageBuilder(ArtistAction.class, 10, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ArtistAction::encode).decoder(ArtistAction::decode).consumerMainThread(ArtistAction::handle).add();
        CHANNEL.messageBuilder(AdmiralTalk.class, 11, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AdmiralTalk::encode).decoder(AdmiralTalk::decode).consumerNetworkThread(AdmiralTalk::handle).add();
        CHANNEL.messageBuilder(AdmiralAction.class, 12, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AdmiralAction::encode).decoder(AdmiralAction::decode).consumerMainThread(AdmiralAction::handle).add();
    }

    /** Server: opens the logbook of this player on his screen, with what it shows. */
    public static void sendLogbook(ServerPlayer player) {
        CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), Logbook.of(player));
    }

    /** What the logbook shows (server -> client). */
    public record Logbook(int grudge, int grudgeLevel, int standing, int rank, int raidMinutes, int pirateRep, int pirateRank, int pirateKills) {
        public static Logbook of(ServerPlayer p) {
            return new Logbook(dev.thievestides.Grudge.points(p), dev.thievestides.Grudge.level(p), dev.thievestides.Standing.points(p),
                    dev.thievestides.Standing.rank(p).ordinal(), dev.thievestides.PirateRaids.minutesToRaid(p),
                    dev.thievestides.PirateStanding.points(p), dev.thievestides.PirateStanding.rank(p).ordinal(), dev.thievestides.PirateStanding.kills(p));
        }

        static void encode(Logbook m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.grudge);
            buf.writeVarInt(m.grudgeLevel);
            buf.writeInt(m.standing);
            buf.writeVarInt(m.rank);
            buf.writeInt(m.raidMinutes);
            buf.writeInt(m.pirateRep);
            buf.writeVarInt(m.pirateRank);
            buf.writeVarInt(m.pirateKills);
        }

        static Logbook decode(FriendlyByteBuf buf) {
            return new Logbook(buf.readVarInt(), buf.readVarInt(), buf.readInt(), buf.readVarInt(), buf.readInt(), buf.readInt(), buf.readVarInt(), buf.readVarInt());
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
                           int[] hire, int recruits, int maxRecruits, int bonusOpen, int bonusWon, int integrity) {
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
                    f.bonusOpen, f.bonusWon, f.builtLevel > 0 && f.job == null ? dev.thievestides.fort.FortBuilder.integrity(p.serverLevel(), f) : 100);
        }

        static void encode(FortDesk m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.officer);
            buf.writeUtf(m.warden);
            buf.writeBoolean(m.isWarden);
            buf.writeBoolean(m.fallen);
            buf.writeBoolean(m.raid);
            for (int v : new int[]{m.threat, m.repelled, m.seconds, m.level, m.builtLevel, m.building, m.nextCost, m.nextRank,
                    m.repairCost, m.doubloons, m.strength, m.raidPoints, m.raidSize, m.guns, m.guards, m.standing, m.rank, m.grudge, m.grudgeLevel,
                    m.hire[0], m.hire[1], m.hire[2], m.hire[3], m.recruits, m.maxRecruits, m.bonusOpen, m.bonusWon, m.integrity}) {
                buf.writeInt(v);
            }
        }

        static FortDesk decode(FriendlyByteBuf buf) {
            int officer = buf.readVarInt();
            String warden = buf.readUtf();
            boolean isWarden = buf.readBoolean(), fallen = buf.readBoolean(), raid = buf.readBoolean();
            int[] v = new int[28];
            for (int i = 0; i < v.length; i++) v[i] = buf.readInt();
            return new FortDesk(officer, warden, isWarden, fallen, raid, v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9],
                    v[10], v[11], v[12], v[13], v[14], v[15], v[16], v[17], v[18], new int[]{v[19], v[20], v[21], v[22]}, v[23], v[24], v[25], v[26], v[27]);
        }

        static void handle(FortDesk m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> dev.thievestides.client.FortScreen.open(m)));
            ctx.get().setPacketHandled(true);
        }
    }

    /**
     * What the war table shows (server -> client). v: 0 level, 1 threat, 2 repelled, 3 seconds to the next raid (-1 none,
     * -2 due), 4 integrity %, 5 guns standing, 6 guns of the plan, 7 sailors (regular), 8 garrison size, 9 recruits,
     * 10 most recruits, 11 endgame raids won, 12 endgame raids open, 13 rewards waiting for him, 14 doubloons,
     * 15 strength, 16 next raid points, 17 beds, 18 gunners at their guns; 19..23 ranks of the 5 improvements;
     * 24..28 price of their next rank (-1 at the top).
     */
    public record WarTable(net.minecraft.core.BlockPos pos, String warden, boolean isWarden, boolean fallen, boolean raid, int[] v) {
        public static WarTable of(ServerPlayer p, net.minecraft.server.level.ServerLevel level, dev.thievestides.fort.FortData.Fort f,
                                  net.minecraft.core.BlockPos pos) {
            long now = level.getGameTime();
            int[] v = new int[29];
            v[0] = f.builtLevel;
            v[1] = f.threat;
            v[2] = f.repelled;
            v[3] = f.warden == null ? -1 : f.nextRaid <= now ? -2 : (int) ((f.nextRaid - now) / 20);
            v[4] = f.job == null ? dev.thievestides.fort.FortBuilder.integrity(level, f) : 100;
            int[] guns = dev.thievestides.fort.FortGarrison.gunCount(level, f);
            v[5] = guns[0];
            v[6] = guns[1];
            v[18] = guns[2];
            v[7] = dev.thievestides.fort.FortGarrison.regulars(level, f);
            v[8] = dev.thievestides.fort.Forts.garrisonSize(f);
            v[9] = dev.thievestides.fort.FortGarrison.recruits(level, f);
            v[10] = dev.thievestides.fort.FortGarrison.maxRecruits(f);
            v[11] = f.bonusWon;
            v[12] = f.bonusOpen;
            java.util.List<String> owed = f.rewards.get(p.getUUID());
            v[13] = owed == null ? 0 : owed.size();
            v[14] = dev.thievestides.fort.Forts.doubloons(p);
            v[15] = dev.thievestides.fort.Forts.strength(f);
            v[16] = dev.thievestides.fort.Forts.raidPoints(f);
            v[17] = dev.thievestides.fort.FortGarrison.beds(f).size();
            for (int i = 0; i < dev.thievestides.fort.FortUpgrades.COUNT; i++) {
                int rank = f.upgrade(i);
                v[19 + i] = rank;
                v[24 + i] = rank >= dev.thievestides.fort.FortUpgrades.MAX_RANK ? -1 : dev.thievestides.fort.FortUpgrades.cost(p, i, rank);
            }
            return new WarTable(pos, f.wardenName == null ? "" : f.wardenName, p.getUUID().equals(f.warden), f.fallen, f.raid, v);
        }

        static void encode(WarTable m, FriendlyByteBuf buf) {
            buf.writeBlockPos(m.pos);
            buf.writeUtf(m.warden);
            buf.writeBoolean(m.isWarden);
            buf.writeBoolean(m.fallen);
            buf.writeBoolean(m.raid);
            buf.writeVarIntArray(m.v);
        }

        static WarTable decode(FriendlyByteBuf buf) {
            return new WarTable(buf.readBlockPos(), buf.readUtf(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readVarIntArray());
        }

        static void handle(WarTable m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> dev.thievestides.client.WarTableScreen.open(m)));
            ctx.get().setPacketHandled(true);
        }
    }

    public static void tableAction(net.minecraft.core.BlockPos pos, int action) {
        CHANNEL.sendToServer(new TableAction(pos, action));
    }

    /** A button of the war table (client -> server). */
    public record TableAction(net.minecraft.core.BlockPos pos, int action) {
        static void encode(TableAction m, FriendlyByteBuf buf) {
            buf.writeBlockPos(m.pos);
            buf.writeVarInt(m.action);
        }

        static TableAction decode(FriendlyByteBuf buf) {
            return new TableAction(buf.readBlockPos(), buf.readVarInt());
        }

        static void handle(TableAction m, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) dev.thievestides.fort.FortUpgrades.action(player, m.pos, m.action);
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
            } else if (msg.action == LUNGE) {
                dev.thievestides.TidesEnchantments.lunge(player);
            } else if (msg.action == SHIP_SCUTTLE) {
                dev.thievestides.ship.ShipEntity ship = dev.thievestides.ship.ShipEntity.captainsShip(player);
                if (ship != null) ship.scuttle(player);
            }
            ctx.get().setPacketHandled(true);
        }
    }

    // ------------------------------------------------------------------ talking with Copix

    public static final int COPIX_TRADE = 0, COPIX_TAKE = 1, COPIX_CLAIM = 2, COPIX_CHALLENGE = 3, COPIX_DROP = 4, COPIX_CLOSE = 5;

    /** Server: opens (or refreshes) Copix's screen. tab: the tab to show. */
    public static void sendCopix(ServerPlayer player, dev.thievestides.entity.CopixEntity copix, int tab) {
        CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), new CopixTalk(copix.getId(), tab,
                dev.thievestides.PirateStanding.rank(player).ordinal(), dev.thievestides.PirateStanding.points(player),
                dev.thievestides.PirateStanding.friend(player), dev.thievestides.CopixJobs.state(player)));
    }

    public static void copixAction(int copix, int action, int arg) {
        CHANNEL.sendToServer(new CopixAction(copix, action, arg));
    }

    /** What Copix's screen shows (server -> client): jobs: per contract -1 not taken, else its progress. */
    public record CopixTalk(int copix, int tab, int rank, int points, boolean friend, int[] jobs) {
        static void encode(CopixTalk m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.copix);
            buf.writeVarInt(m.tab);
            buf.writeVarInt(m.rank);
            buf.writeInt(m.points);
            buf.writeBoolean(m.friend);
            buf.writeVarIntArray(m.jobs);
        }

        static CopixTalk decode(FriendlyByteBuf buf) {
            return new CopixTalk(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readInt(), buf.readBoolean(), buf.readVarIntArray(16));
        }

        static void handle(CopixTalk m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> dev.thievestides.client.CopixScreen.open(m)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** A choice made on Copix's screen (client -> server). */
    public record CopixAction(int copix, int action, int arg) {
        static void encode(CopixAction m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.copix);
            buf.writeVarInt(m.action);
            buf.writeVarInt(m.arg);
        }

        static CopixAction decode(FriendlyByteBuf buf) {
            return new CopixAction(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }

        static void handle(CopixAction m, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && player.level().getEntity(m.copix) instanceof dev.thievestides.entity.CopixEntity copix
                    && copix.isAlive() && copix.distanceToSqr(player) < 10.0 * 10.0) {
                copix.answer(player, m.action, m.arg);
            }
            ctx.get().setPacketHandled(true);
        }
    }

    // ------------------------------------------------------------------ talking with the Admiral

    public static final int ADMIRAL_TAKE = 1, ADMIRAL_CLAIM = 2, ADMIRAL_DROP = 4, ADMIRAL_CLOSE = 5;

    /** Server: opens (or refreshes) the Admiral's screen. */
    public static void sendAdmiral(ServerPlayer player, dev.thievestides.entity.AdmiralEntity admiral, int tab) {
        CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), new AdmiralTalk(admiral.getId(), tab,
                dev.thievestides.Standing.rank(player).ordinal(), dev.thievestides.Standing.points(player),
                dev.thievestides.AdmiralJobs.trusted(player), dev.thievestides.AdmiralJobs.state(player)));
    }

    public static void admiralAction(int admiral, int action, int arg) {
        CHANNEL.sendToServer(new AdmiralAction(admiral, action, arg));
    }

    /** What the Admiral's screen shows: jobs: per order -1 not taken, else its progress; then times done. */
    public record AdmiralTalk(int admiral, int tab, int rank, int points, boolean trusted, int[] jobs) {
        static void encode(AdmiralTalk m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.admiral);
            buf.writeVarInt(m.tab);
            buf.writeVarInt(m.rank);
            buf.writeInt(m.points);
            buf.writeBoolean(m.trusted);
            buf.writeVarIntArray(m.jobs);
        }

        static AdmiralTalk decode(FriendlyByteBuf buf) {
            return new AdmiralTalk(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readInt(), buf.readBoolean(), buf.readVarIntArray(16));
        }

        static void handle(AdmiralTalk m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> dev.thievestides.client.AdmiralScreen.open(m)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** A choice made on the Admiral's screen (client -> server). */
    public record AdmiralAction(int admiral, int action, int arg) {
        static void encode(AdmiralAction m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.admiral);
            buf.writeVarInt(m.action);
            buf.writeVarInt(m.arg);
        }

        static AdmiralAction decode(FriendlyByteBuf buf) {
            return new AdmiralAction(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }

        static void handle(AdmiralAction m, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && player.level().getEntity(m.admiral) instanceof dev.thievestides.entity.AdmiralEntity adm
                    && adm.isAlive() && adm.distanceToSqr(player) < 12.0 * 12.0) {
                adm.answer(player, m.action, m.arg);
            }
            ctx.get().setPacketHandled(true);
        }
    }

    // ------------------------------------------------------------------ the cabaret: the piano's menu, the artists

    public static void pianoAction(net.minecraft.core.BlockPos pos, int song) {
        CHANNEL.sendToServer(new PianoAction(pos, song));
    }

    /** A tune chosen on the piano's menu (-1: silence). */
    public record PianoAction(net.minecraft.core.BlockPos pos, int song) {
        static void encode(PianoAction m, FriendlyByteBuf buf) {
            buf.writeBlockPos(m.pos);
            buf.writeVarInt(m.song + 1);
        }

        static PianoAction decode(FriendlyByteBuf buf) {
            return new PianoAction(buf.readBlockPos(), buf.readVarInt() - 1);
        }

        static void handle(PianoAction m, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(m.pos)) < 8 * 8
                    && player.level().getBlockEntity(m.pos) instanceof dev.thievestides.block.PianoBlockEntity piano) {
                piano.request(player, m.song);
            }
            ctx.get().setPacketHandled(true);
        }
    }

    public static final int ARTIST_PAY = 0, ARTIST_CLOSE = 1, ARTIST_STOP = 2;

    public static void sendArtist(ServerPlayer player, dev.thievestides.entity.CabaretArtistEntity artist, int page) {
        CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), new ArtistTalk(artist.getId(), page, artist.price(),
                dev.thievestides.CabaretArtists.doubloons(player), artist.busyFor(player)));
    }

    public static void artistAction(int artist, int action, int arg) {
        CHANNEL.sendToServer(new ArtistAction(artist, action, arg));
    }

    /** A singer's or a dancer's offer (server -> client). page 0 her offer, 1 the songs (paid). */
    public record ArtistTalk(int artist, int page, int price, int doubloons, boolean busy) {
        static void encode(ArtistTalk m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.artist);
            buf.writeVarInt(m.page);
            buf.writeVarInt(m.price);
            buf.writeVarInt(m.doubloons);
            buf.writeBoolean(m.busy);
        }

        static ArtistTalk decode(FriendlyByteBuf buf) {
            return new ArtistTalk(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean());
        }

        static void handle(ArtistTalk m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> dev.thievestides.client.ArtistScreen.open(m)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Paying an artist (with the song chosen for a singer), or leaving her screen (client -> server). */
    public record ArtistAction(int artist, int action, int arg) {
        static void encode(ArtistAction m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.artist);
            buf.writeVarInt(m.action);
            buf.writeVarInt(m.arg);
        }

        static ArtistAction decode(FriendlyByteBuf buf) {
            return new ArtistAction(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }

        static void handle(ArtistAction m, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && player.level().getEntity(m.artist) instanceof dev.thievestides.entity.CabaretArtistEntity artist
                    && artist.isAlive() && artist.distanceToSqr(player) < 10.0 * 10.0) {
                artist.answer(player, m.action, m.arg);
            }
            ctx.get().setPacketHandled(true);
        }
    }
}
