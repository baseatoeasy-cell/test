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
    private static final String PROTOCOL = "24";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            BehemothMoon.id("main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private BMNetwork() {
    }

    public static void register() {
        // v2.50.0: the ores the robots know
        CHANNEL.registerMessage(47, dev.behemothmoon.robot.Minerais.Liste.class, dev.behemothmoon.robot.Minerais.Liste::encode, dev.behemothmoon.robot.Minerais.Liste::decode,
                dev.behemothmoon.robot.Minerais.Liste::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        // v2.46.0: the crest of the five
        CHANNEL.registerMessage(46, dev.behemothmoon.fusion.Blason.Choix.class, dev.behemothmoon.fusion.Blason.Choix::encode, dev.behemothmoon.fusion.Blason.Choix::decode,
                dev.behemothmoon.fusion.Blason.Choix::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(0, OpenAlmanac.class, OpenAlmanac::encode, OpenAlmanac::decode, OpenAlmanac::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1, OpenBeacon.class, OpenBeacon::encode, OpenBeacon::decode, OpenBeacon::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(2, ToggleBeacon.class, ToggleBeacon::encode, ToggleBeacon::decode, ToggleBeacon::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(3, OpenMoonMerchant.class, OpenMoonMerchant::encode, OpenMoonMerchant::decode, OpenMoonMerchant::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(5, SkyWatcherSync.class, SkyWatcherSync::encode, SkyWatcherSync::decode, SkyWatcherSync::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(4, MoonMerchantAction.class, MoonMerchantAction::encode, MoonMerchantAction::decode, MoonMerchantAction::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(6, OpenEmissary.class, OpenEmissary::encode, OpenEmissary::decode, OpenEmissary::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(7, EmissaryAction.class, EmissaryAction::encode, EmissaryAction::decode, EmissaryAction::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(8, BifrostFx.class, BifrostFx::encode, BifrostFx::decode, BifrostFx::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(9, SwordPulseFx.class, SwordPulseFx::encode, SwordPulseFx::decode, SwordPulseFx::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(10, ShakeFx.class, ShakeFx::encode, ShakeFx::decode, ShakeFx::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(11, AnvilAction.class, AnvilAction::encode, AnvilAction::decode, AnvilAction::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(12, VeshFlap.class, (m, b) -> { }, b -> new VeshFlap(), VeshFlap::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(13, VeshFlapFx.class, (m, b) -> b.writeVarInt(m.entityId()), b -> new VeshFlapFx(b.readVarInt()), VeshFlapFx::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        dev.behemothmoon.val.PhonoOrdre.enregistrer(CHANNEL, 15); // v2.33.0 - the phonograph's buttons
        dev.behemothmoon.legion.Baliste.register(CHANNEL, 19); // v2.36.0 - the ballista's gunner
        dev.behemothmoon.val.Eclaireuse.register(CHANNEL, 20); // v2.36.0 - the way to the scout's bridge
        dev.behemothmoon.croissant.EscaleServices.register(CHANNEL, 21); // v2.36.0 - the Crescent's counters (21, 22)
        dev.behemothmoon.kharzuul.Audience.register(CHANNEL, 40); // Khar'Zuul on his throne (40, 41)
        dev.behemothmoon.kharzuul.Sorts.register(CHANNEL, 42); // what his blows look like
        dev.behemothmoon.kharzuul.Revanche.register(CHANNEL, 43); // his statue asks (43, 44)
        dev.behemothmoon.vesh.EtatVesh.register(CHANNEL, 45); // the moon of Vesh, as each one sees it
        dev.behemothmoon.heritage.Pouvoirs.register(CHANNEL, 23); // v2.37.0 - the heritages' gestures
        dev.behemothmoon.ronde.RondeReseau.register(CHANNEL, 25); // v2.41.0 - the round stones' menu (25, 26)
        dev.behemothmoon.heritage.Poignet.register(CHANNEL, 24); // v2.38.0 - the bracelet at the wrist
        dev.behemothmoon.val.Causerie.register(CHANNEL, 17); // v2.35.0 - the elders' words (17, 18)
        CHANNEL.registerMessage(16, ValSpell.class, ValSpell::encode, ValSpell::decode, ValSpell::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(14, ValGestureFx.class, ValGestureFx::encode, ValGestureFx::decode, ValGestureFx::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    /** v2.31.0 - jump pressed while gliding with the Vesh elytra: a wing beat (the server checks everything). */
    public record VeshFlap() {
        public static void handle(VeshFlap msg, Supplier<NetworkEvent.Context> ctx) {
            var p = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (p != null) {
                    dev.behemothmoon.gear.VeshGear.flap(p);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** v2.32.0 - a wing beat, shown on every client around (the wings' animation). */
    public record VeshFlapFx(int entityId) {
        public static void handle(VeshFlapFx msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> dev.behemothmoon.client.VeshClient.flapped(msg.entityId())));
            ctx.get().setPacketHandled(true);
        }
    }

    /** v2.35.0 - a spell of the Val's soldiers begins (creature/ValArts): its caster, who it is for, where. */
    public record ValSpell(int caster, int kind, long start, java.util.List<Integer> whom, java.util.List<net.minecraft.world.phys.Vec3> where) {
        void encode(net.minecraft.network.FriendlyByteBuf b) {
            b.writeVarInt(caster);
            b.writeByte(kind);
            b.writeLong(start);
            b.writeVarInt(whom.size());
            whom.forEach(b::writeVarInt);
            b.writeVarInt(where.size());
            where.forEach(v -> b.writeDouble(v.x).writeDouble(v.y).writeDouble(v.z));
        }

        static ValSpell decode(net.minecraft.network.FriendlyByteBuf b) {
            int caster = b.readVarInt(), kind = b.readByte();
            long start = b.readLong();
            java.util.List<Integer> whom = new java.util.ArrayList<>();
            for (int n = Math.min(64, b.readVarInt()); n > 0; n--) {
                whom.add(b.readVarInt());
            }
            java.util.List<net.minecraft.world.phys.Vec3> where = new java.util.ArrayList<>();
            for (int n = Math.min(64, b.readVarInt()); n > 0; n--) {
                where.add(new net.minecraft.world.phys.Vec3(b.readDouble(), b.readDouble(), b.readDouble()));
            }
            return new ValSpell(caster, kind, start, whom, where);
        }

        public static void handle(ValSpell msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> dev.behemothmoon.client.fx.ValSpells.begin(msg)));
            ctx.get().setPacketHandled(true);
        }
    }

    public static void valSpell(net.minecraft.world.entity.Entity caster, int kind, java.util.List<Integer> whom, java.util.List<net.minecraft.world.phys.Vec3> where) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> caster), new ValSpell(caster.getId(), kind, caster.level().getGameTime(), whom, where));
    }

    /** v2.32.0 - a Sélénien's gesture at his post (kind 1 "travail"; ticks 0 stops it), for all who see him. */
    public record ValGestureFx(int entityId, int kind, long start, int ticks, float yaw) {
        void encode(net.minecraft.network.FriendlyByteBuf b) {
            b.writeVarInt(entityId);
            b.writeByte(kind);
            b.writeLong(start);
            b.writeVarInt(ticks);
            b.writeFloat(yaw);
        }

        static ValGestureFx decode(net.minecraft.network.FriendlyByteBuf b) {
            return new ValGestureFx(b.readVarInt(), b.readByte(), b.readLong(), b.readVarInt(), b.readFloat());
        }

        public static void handle(ValGestureFx msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> dev.behemothmoon.val.ValDisplay.gesture(msg.entityId(), msg.kind(), msg.start(), msg.ticks(), msg.yaw())));
            ctx.get().setPacketHandled(true);
        }
    }

    public static void valGesture(net.minecraft.world.entity.npc.Villager v, int kind, long start, int ticks, float yaw) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> v), new ValGestureFx(v.getId(), kind, start, ticks, yaw));
    }

    public static void veshFlapFx(net.minecraft.server.level.ServerPlayer p) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new VeshFlapFx(p.getId()));
    }

    public static void veshFlap() {
        CHANNEL.sendToServer(new VeshFlap());
    }

    /**
     * v2.27.0 - the ground shakes under the players within radius of a point (the Lava Golem's roar, its blows): their
     * view trembles, the stronger the nearer, for ticks.
     */
    public static void shake(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at, double radius, float strength, int ticks) {
        for (ServerPlayer p : level.players()) {
            double d = p.position().distanceTo(at);
            if (d < radius) {
                float k = (float) (1.0 - d / radius);
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new ShakeFx(strength * (0.35F + 0.65F * k), ticks));
            }
        }
    }

    /** Server -> client: the view trembles (client/ScreenShake). */
    /** v2.30.0 - a regional anvil's action: the container, its revision, the tab, the name typed, the confirmation. */
    public record AnvilAction(int containerId, int stateId, int tab, String name, boolean confirm) {

        public static void encode(AnvilAction msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.containerId);
            buf.writeVarInt(msg.stateId);
            buf.writeVarInt(msg.tab);
            buf.writeUtf(msg.name == null ? "" : msg.name, 50);
            buf.writeBoolean(msg.confirm);
        }

        public static AnvilAction decode(FriendlyByteBuf buf) {
            return new AnvilAction(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readUtf(50), buf.readBoolean());
        }

        public static void handle(AnvilAction msg, Supplier<NetworkEvent.Context> ctx) {
            var p = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (p != null) {
                    dev.behemothmoon.camp.AnvilWork.act(p, msg.containerId, msg.stateId, msg.tab, msg.name, msg.confirm);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static void anvilAction(int containerId, int stateId, int tab, String name, boolean confirm) {
        CHANNEL.sendToServer(new AnvilAction(containerId, stateId, tab, name, confirm));
    }

    public record ShakeFx(float strength, int ticks) {

        public static void encode(ShakeFx msg, FriendlyByteBuf buf) {
            buf.writeFloat(msg.strength);
            buf.writeVarInt(msg.ticks);
        }

        public static ShakeFx decode(FriendlyByteBuf buf) {
            return new ShakeFx(buf.readFloat(), buf.readVarInt());
        }

        public static void handle(ShakeFx msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> dev.behemothmoon.client.ScreenShake.start(msg.strength, msg.ticks)));
            ctx.get().setPacketHandled(true);
        }
    }

    /**
     * The light's journey on this player's screen: 0 = the ascent begins, 1 = arrived (the light fades), 2 = landed on
     * Behemoon (title, fireflies), 3 = set down above Behemoon (the film of the arrival).
     */
    public static void bifrost(ServerPlayer player, int mode) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new BifrostFx(mode));
    }

    /** v2.14.0: a full-strength hit of the heliorite sword - its light runs along the blade, for everyone who sees it. */
    public static void swordPulse(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new SwordPulseFx(player.getId()));
    }

    /** Server -> client: the pulse of the heliorite sword (client/SwordPulse). */
    public record SwordPulseFx(int entity) {

        public static void encode(SwordPulseFx msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.entity);
        }

        public static SwordPulseFx decode(FriendlyByteBuf buf) {
            return new SwordPulseFx(buf.readVarInt());
        }

        public static void handle(SwordPulseFx msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> dev.behemothmoon.client.SwordPulse.start(msg.entity)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Server -> client: the journey through the light (BifrostOverlay). */
    public record BifrostFx(int mode) {

        public static void encode(BifrostFx msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.mode);
        }

        public static BifrostFx decode(FriendlyByteBuf buf) {
            return new BifrostFx(buf.readVarInt());
        }

        public static void handle(BifrostFx msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> dev.behemothmoon.client.BifrostOverlay.start(msg.mode)));
            ctx.get().setPacketHandled(true);
        }
    }

    public static void openEmissary(ServerPlayer player, int entityId, int kind, int variant, boolean hasBook, boolean hasHeart) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenEmissary(entityId, kind, variant, hasBook, hasHeart));
    }

    public static void emissaryAction(int entityId, int action) {
        CHANNEL.sendToServer(new EmissaryAction(entityId, action));
    }

    /** Server -> client: the dialogue of the Selenian Emissary (kind 0) or of a Crescent explorer (kind 1, variant 0/1). */
    public record OpenEmissary(int entityId, int kind, int variant, boolean hasBook, boolean hasHeart) {

        public static void encode(OpenEmissary msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.entityId);
            buf.writeVarInt(msg.kind);
            buf.writeVarInt(msg.variant);
            buf.writeBoolean(msg.hasBook);
            buf.writeBoolean(msg.hasHeart);
        }

        public static OpenEmissary decode(FriendlyByteBuf buf) {
            return new OpenEmissary(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean());
        }

        public static void handle(OpenEmissary msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> dev.behemothmoon.client.EmissaryScreen.open(msg.entityId, msg.kind, msg.variant, msg.hasBook, msg.hasHeart)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Client -> server: a button of the Emissary's dialogue (0 = receive the Chronicles and the Heart). */
    public record EmissaryAction(int entityId, int action) {

        public static void encode(EmissaryAction msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.entityId);
            buf.writeVarInt(msg.action);
        }

        public static EmissaryAction decode(FriendlyByteBuf buf) {
            return new EmissaryAction(buf.readVarInt(), buf.readVarInt());
        }

        public static void handle(EmissaryAction msg, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (player != null) {
                    dev.behemothmoon.world.EmissaryEvents.action(player, msg.entityId, msg.action);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static void skyWatcher(ServerPlayer player, int kind, float azimuth) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SkyWatcherSync(kind, azimuth));
    }

    /** Server -> client: which Presence watches the sky right now (0 none, 1 dawn, 2 dusk) and where. */
    public record SkyWatcherSync(int kind, float azimuth) {

        public static void encode(SkyWatcherSync msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.kind);
            buf.writeFloat(msg.azimuth);
        }

        public static SkyWatcherSync decode(FriendlyByteBuf buf) {
            return new SkyWatcherSync(buf.readVarInt(), buf.readFloat());
        }

        public static void handle(SkyWatcherSync msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> dev.behemothmoon.client.SkyWatcherRenderer.sync(msg.kind, msg.azimuth)));
            ctx.get().setPacketHandled(true);
        }
    }

    public static void openMoonMerchant(ServerPlayer player, MoonMerchantView view) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenMoonMerchant(view));
    }

    /** action: 0 = take the gift, 1 = buy offer #index, 2 = buy lunar book #index. */
    public static void moonMerchantAction(int entityId, int action, int index) {
        CHANNEL.sendToServer(new MoonMerchantAction(entityId, action, index));
    }

    /** Server -> client: opens (or refreshes) the Moon Merchant's screen. */
    public record OpenMoonMerchant(MoonMerchantView view) {

        public static void encode(OpenMoonMerchant msg, FriendlyByteBuf buf) {
            msg.view.encode(buf);
        }

        public static OpenMoonMerchant decode(FriendlyByteBuf buf) {
            return new OpenMoonMerchant(MoonMerchantView.decode(buf));
        }

        public static void handle(OpenMoonMerchant msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> dev.behemothmoon.client.MoonMerchantScreen.open(msg.view)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Client -> server: a button of the Moon Merchant's screen. */
    public record MoonMerchantAction(int entityId, int action, int index) {

        public static void encode(MoonMerchantAction msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.entityId);
            buf.writeVarInt(msg.action);
            buf.writeVarInt(msg.index);
        }

        public static MoonMerchantAction decode(FriendlyByteBuf buf) {
            return new MoonMerchantAction(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }

        public static void handle(MoonMerchantAction msg, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (player != null) {
                    dev.behemothmoon.world.HappyDayRewards.action(player, msg.entityId, msg.action, msg.index);
                }
            });
            ctx.get().setPacketHandled(true);
        }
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
