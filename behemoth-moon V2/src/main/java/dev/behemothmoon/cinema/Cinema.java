package dev.behemothmoon.cinema;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.world.Behemoon;
import dev.behemothmoon.world.BifrostTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * v2.38.0 - "Bienvenue sur Behemoon", the film of a traveller's very first arrival (script by Alexandre), the server's
 * side. The traveller never leaves the altar: what travels is what their game is shown. For each place of the film,
 * the server sends that player - and them alone - the chunks around the camera, then those of the altar again. So no
 * creature wakes up there, no land is "visited", the others see them standing on the altar, and if the game is cut
 * short they are simply where they were. Meanwhile nothing can hurt them. The advancements of the arrival come after.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Cinema {

    /** The places in the order of the script; the Vale (the altar's surroundings) opens and closes the film. */
    public static final String VALE = "val";
    /** Chunks sent to one player in a tick. */
    private static final int A_TICK = 40;
    /** How long a place may still be loading before the film goes on without it (ticks). */
    private static final int PATIENCE = 160;
    /** The film cannot last longer than this, whatever happens (ticks). */
    private static final int GIVE_UP = Plan.STUDIO ? Integer.MAX_VALUE : 20 * 200;

    /** Client: how bright the altar's beam is on this screen (CinemaClient). */
    public static float beamOnScreen = 1.0F;

    private static final Map<UUID, Seance> SEANCES = new HashMap<>();

    private static final class Seance {
        final BlockPos altar;
        /** Seen again by command: nothing to award, and where to go back afterwards. */
        final boolean again;
        final Vec3 back;
        final float backYaw, backPitch;
        final long started;
        /** Chunks kept loaded for this player's film. */
        final List<ChunkPos> held = new ArrayList<>();
        /** The place on their screen, the one they asked for, what is left to send. */
        String place = VALE, asked;
        long askedAt;
        List<ChunkPos> shown = new ArrayList<>();
        List<ChunkPos> queue;
        int sent;

        Seance(BlockPos altar, boolean again, ServerPlayer p, Vec3 back) {
            this.altar = altar;
            this.again = again;
            this.back = back;
            this.backYaw = p.getYRot();
            this.backPitch = p.getXRot();
            this.started = p.server.getTickCount();
        }
    }

    private Cinema() {
    }

    // ------------------------------------------------------------------ who, when

    /** Their first journey (or their first since the film exists). */
    public static boolean due(ServerPlayer player) {
        return !CinemaData.get(player.server).seen.contains(player.getUUID());
    }

    /** An altar stands somewhere, or someone is on their way: have the places ready. */
    public static void prepare(MinecraftServer server) {
        Reperage.want(server);
    }

    public static boolean watching(Entity e) {
        return !SEANCES.isEmpty() && SEANCES.containsKey(e.getUUID()) || !LATER.isEmpty() && LATER.containsKey(e.getUUID());
    }

    /** Their feet touch the altar: the film begins. */
    public static void begin(ServerPlayer player, BlockPos altar) {
        begin(player, altar, false, null);
    }

    private static void begin(ServerPlayer player, BlockPos altar, boolean again, Vec3 back) {
        ServerLevel moon = player.serverLevel();
        prepare(player.server);
        Seance s = new Seance(altar, again, player, back);
        long t0 = System.nanoTime();
        List<Plan> plans;
        try {
            plans = new Tournage(moon).vale(altar, player.getYRot());
        } catch (RuntimeException e) {
            BehemothMoon.LOGGER.error("[Cinema] the shots of the altar could not be set", e);
            if (!again) {
                dev.behemothmoon.network.BMNetwork.bifrost(player, 2);
                BifrostTravel.welcome(player, altar);
            }
            return;
        }
        SEANCES.put(player.getUUID(), s);
        CinemaData data = CinemaData.get(player.server);
        for (String place : new String[]{Reperage.MER, Reperage.ECARLATE}) {
            CompoundTag t = data.places.get(place);
            if (t != null && !t.getBoolean("none")) {
                hold(moon, s, t);
            }
        }
        player.setDeltaMovement(Vec3.ZERO);
        CinemaNet.start(player, Plan.save(plans), again, altar);
        BehemothMoon.LOGGER.info("[Cinema] {} watches the arrival{} ({} shots set in {} ms; ready: {})", player.getGameProfile().getName(), again ? " again" : "",
                plans.size(), (System.nanoTime() - t0) / 1_000_000L, data.places.keySet());
    }

    /** By command: the film again, for whoever has already seen it. */
    public static String replay(ServerPlayer player) {
        BlockPos altar = BifrostTravel.arrival(player.server);
        if (altar == null || !Behemoon.is(player.level())) {
            return "behemothmoon.cinema.need_moon";
        }
        if (watching(player)) {
            return null;
        }
        Vec3 back = player.position();
        player.stopRiding();
        player.teleportTo(altar.getX() + 0.5, altar.getY() + 1.0, altar.getZ() + 0.5);
        LATER.put(player.getUUID(), new Later(altar, back, player.server.getTickCount() + 60));
        return null;
    }

    private record Later(BlockPos altar, Vec3 back, long at) {
    }

    /** Replays waiting for the land around the altar to be there. */
    private static final Map<UUID, Later> LATER = new HashMap<>();

    private static void hold(ServerLevel moon, Seance s, CompoundTag place) {
        for (ChunkPos p : Reperage.around(new ChunkPos(place.getInt("cx"), place.getInt("cz")), Reperage.radius(moon.getServer()))) {
            Reperage.hold(moon, p, true);
            s.held.add(p);
        }
    }

    // ------------------------------------------------------------------ changing places

    /** Their screen is black: they are ready for that place. */
    static void ask(ServerPlayer player, String place) {
        Seance s = SEANCES.get(player.getUUID());
        if (s == null || s.asked != null || s.queue != null || !(place.equals(VALE) || place.equals(Reperage.MER) || place.equals(Reperage.GROTTE) || place.equals(Reperage.ECARLATE))) {
            return;
        }
        s.asked = place;
        s.askedAt = player.server.getTickCount();
    }

    private static List<ChunkPos> loaded(ServerLevel moon, ChunkPos c, int r) {
        List<ChunkPos> out = Reperage.around(c, r);
        out.removeIf(p -> moon.getChunkSource().getChunkNow(p.x, p.z) == null);
        return out;
    }

    private static void serve(ServerPlayer player, Seance s, long now) {
        ServerLevel moon = player.serverLevel();
        if (s.asked != null) {
            ChunkPos centre;
            List<ChunkPos> list;
            CompoundTag plans = null;
            if (s.asked.equals(VALE)) {
                centre = player.chunkPosition();
                list = loaded(moon, centre, player.server.getPlayerList().getViewDistance());
            } else {
                CompoundTag t = CinemaData.get(player.server).places.get(s.asked);
                boolean late = now - s.askedAt > PATIENCE;
                if (t == null || t.getBoolean("none")) {
                    if (t != null || late) {
                        BehemothMoon.LOGGER.info("[Cinema] {}: {} is not there, the film goes on without it", player.getGameProfile().getName(), s.asked);
                        CinemaNet.ready(player, s.asked, false);
                        s.asked = null;
                    }
                    return;
                }
                centre = new ChunkPos(t.getInt("cx"), t.getInt("cz"));
                boolean cave = s.asked.equals(Reperage.GROTTE);
                int r = cave ? 4 : Reperage.radius(player.server);
                if (!cave && !s.held.contains(centre)) {
                    hold(moon, s, t);
                }
                list = loaded(moon, centre, r);
                if (list.size() < Reperage.around(centre, r).size() && !late) {
                    return;
                }
                if (list.size() < 12) {
                    CinemaNet.ready(player, s.asked, false);
                    s.asked = null;
                    return;
                }
                plans = t;
            }
            // what they had goes, the new centre, then the new land, nearest first
            if (s.shown.isEmpty()) {
                s.shown = loaded(moon, player.chunkPosition(), player.server.getPlayerList().getViewDistance() + 1);
            }
            for (ChunkPos p : s.shown) {
                player.connection.send(new ClientboundForgetLevelChunkPacket(p.x, p.z));
            }
            CinemaNet.place(player, s.asked, plans == null ? new CompoundTag() : plans);
            player.connection.send(new ClientboundSetChunkCacheCenterPacket(centre.x, centre.z));
            s.place = s.asked;
            s.asked = null;
            s.queue = list;
            s.shown = new ArrayList<>(list);
            s.sent = 0;
        }
        if (s.queue != null) {
            for (int i = 0; i < A_TICK && s.sent < s.queue.size(); i++) {
                ChunkPos p = s.queue.get(s.sent++);
                LevelChunk c = moon.getChunkSource().getChunkNow(p.x, p.z);
                if (c != null) {
                    player.connection.send(new ClientboundLevelChunkWithLightPacket(c, moon.getLightEngine(), null, null));
                }
            }
            if (s.sent >= s.queue.size()) {
                CinemaNet.ready(player, s.place, true);
                s.queue = null;
            }
        }
    }

    // ------------------------------------------------------------------ the end

    static void finished(ServerPlayer player) {
        Seance s = SEANCES.remove(player.getUUID());
        if (s == null) {
            return;
        }
        ServerLevel moon = player.server.getLevel(Behemoon.LEVEL);
        if (moon != null) {
            s.held.forEach(p -> Reperage.hold(moon, p, false));
        }
        if (!s.place.equals(VALE) && moon != null && player.level() == moon) { // cut short while elsewhere: their own land back
            s.shown.forEach(p -> player.connection.send(new ClientboundForgetLevelChunkPacket(p.x, p.z)));
            ChunkPos c = player.chunkPosition();
            player.connection.send(new ClientboundSetChunkCacheCenterPacket(c.x, c.z));
            for (ChunkPos p : loaded(moon, c, player.server.getPlayerList().getViewDistance())) {
                player.connection.send(new ClientboundLevelChunkWithLightPacket(moon.getChunkSource().getChunkNow(p.x, p.z), moon.getLightEngine(), null, null));
            }
        }
        player.fallDistance = 0.0F;
        CinemaData data = CinemaData.get(player.server);
        BehemothMoon.LOGGER.info("[Cinema] {}: the end, after {} s", player.getGameProfile().getName(), (player.server.getTickCount() - s.started) / 20);
        if (s.again) {
            if (s.back != null) {
                player.teleportTo(moon == null ? player.serverLevel() : moon, s.back.x, s.back.y, s.back.z, s.backYaw, s.backPitch);
            }
            return;
        }
        data.seen.add(player.getUUID());
        data.owed.remove(player.getUUID());
        data.setDirty();
        BifrostTravel.welcome(player, s.altar);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        Reperage.tick(server);
        if (!LATER.isEmpty()) {
            LATER.entrySet().removeIf(e -> {
                ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
                if (p == null) {
                    return true;
                }
                if (server.getTickCount() < e.getValue().at()) {
                    return false;
                }
                if (Behemoon.is(p.level())) {
                    begin(p, e.getValue().altar(), true, e.getValue().back());
                }
                return true;
            });
        }
        if (SEANCES.isEmpty()) {
            return;
        }
        for (UUID id : new ArrayList<>(SEANCES.keySet())) {
            Seance s = SEANCES.get(id);
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null) {
                leave(server, id);
            } else if (!p.isAlive() || !Behemoon.is(p.level()) || server.getTickCount() - s.started > GIVE_UP) {
                CinemaNet.stop(p);
                finished(p);
            } else {
                serve(p, s, server.getTickCount());
                p.fallDistance = 0.0F;
                p.setAirSupply(p.getMaxAirSupply());
            }
        }
    }

    /** They left in the middle: the film will play on their next journey; the advancements are owed to them. */
    private static void leave(MinecraftServer server, UUID id) {
        Seance s = SEANCES.remove(id);
        LATER.remove(id);
        if (s == null) {
            return;
        }
        ServerLevel moon = server.getLevel(Behemoon.LEVEL);
        if (moon != null) {
            s.held.forEach(p -> Reperage.hold(moon, p, false));
        }
        if (!s.again) {
            CinemaData data = CinemaData.get(server);
            data.owed.add(id);
            data.setDirty();
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            leave(p.server, p.getUUID());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            CinemaData data = CinemaData.get(p.server);
            if (data.owed.remove(p.getUUID())) {
                data.setDirty();
                BlockPos altar = BifrostTravel.arrival(p.server);
                if (altar != null && Behemoon.is(p.level())) {
                    BifrostTravel.welcome(p, altar);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        SEANCES.clear();
        LATER.clear();
        Reperage.forget();
    }

    // ------------------------------------------------------------------ nothing can happen to them meanwhile

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent event) {
        if (watching(event.getEntity()) && !event.getSource().is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() != null && watching(event.getNewTarget())) {
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ for the commands

    /** Forgets that this player has seen it. */
    public static void reset(ServerPlayer player) {
        CinemaData data = CinemaData.get(player.server);
        data.seen.remove(player.getUUID());
        data.setDirty();
    }

    /** Forgets the places: they are looked for again. */
    public static void scoutAgain(MinecraftServer server) {
        CinemaData data = CinemaData.get(server);
        data.places.clear();
        data.setDirty();
        prepare(server);
    }

    public static String status(MinecraftServer server) {
        CinemaData data = CinemaData.get(server);
        StringBuilder b = new StringBuilder();
        for (String p : new String[]{Reperage.MER, Reperage.GROTTE, Reperage.ECARLATE}) {
            CompoundTag t = data.places.get(p);
            b.append(b.length() == 0 ? "" : ", ").append(p).append(": ").append(t == null ? Reperage.busy() ? "..." : "-" : t.getBoolean("none") ? "none"
                    : (t.getInt("cx") * 16 + 8) + " " + (t.getInt("cz") * 16 + 8));
        }
        return b.toString();
    }

    public static boolean ready(MinecraftServer server) {
        return CinemaData.get(server).places.size() >= 2 && !Reperage.busy();
    }
}
