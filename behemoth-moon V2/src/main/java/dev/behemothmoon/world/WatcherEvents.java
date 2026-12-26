package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.network.BMNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Presences: purely visual events.
 * <ul>
 *     <li>Some days (1 in 10 by default) the Watcher of the Dawn, a colossal sage of jade and gold, rises beyond the
 *     horizon and watches the world until dusk (also during a Happy Day).</li>
 *     <li>Some nights (1 in 10 by default) the Watcher of the Dusk, a colossal crimson tyrant, does the same until dawn
 *     (also during any special moon, without touching its effects).</li>
 * </ul>
 * The server rolls the dice once per day and once per night, announces it in the chat and tells the clients which
 * one stands in the sky and where (the clients draw it, see SkyWatcherRenderer).
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class WatcherEvents {

    public static final int NONE = 0;
    public static final int DAWN = 1;
    public static final int DUSK = 2;
    private static final int DAWN_COLOR = 0x5FE8D6;
    private static final int DUSK_COLOR = 0xD8323C;

    private static int sentKind = -1;
    private static float sentAzimuth = Float.NaN;

    private WatcherEvents() {
    }

    private static boolean isDayTime(ServerLevel level) {
        long t = Math.floorMod(level.getDayTime(), 24000L);
        return t >= 23000L || t < 12500L;
    }

    /** Every second (Overworld): roll at the start of each day and each night, keep the clients in sync. */
    public static void tick(ServerLevel level) {
        BehemothSavedData data = BehemothSavedData.get(level);
        boolean enabled = BMConfig.getB(BMConfig.WATCHERS_ENABLED);
        if (isDayTime(level)) {
            long key = Math.floorDiv(level.getDayTime() + 1000L, 24000L);
            if (data.dawnKey != key) {
                data.dawnKey = key;
                data.dawnWatcher = enabled && level.random.nextDouble() < BMConfig.getD(BMConfig.WATCHER_DAWN_CHANCE);
                data.dawnAzimuth = level.random.nextFloat() * 360.0F;
                data.setDirty();
                if (data.dawnWatcher) {
                    announce(level, DAWN);
                }
            }
        } else {
            long key = Math.floorDiv(level.getDayTime(), 24000L);
            if (data.duskKey != key) {
                data.duskKey = key;
                // (not in a night of Vesh: he would stand in front of its moon)
                data.duskWatcher = enabled && !dev.behemothmoon.vesh.LuneVesh.ID.equals(MoonScheduler.plannedFor(level, key)) && level.random.nextDouble() < BMConfig.getD(BMConfig.WATCHER_DUSK_CHANCE);
                data.duskAzimuth = level.random.nextFloat() * 360.0F;
                data.setDirty();
                if (data.duskWatcher) {
                    announce(level, DUSK);
                }
            }
        }
        int kind = current(level);
        float azimuth = azimuth(level, kind);
        if (kind != sentKind || azimuth != sentAzimuth) {
            sentKind = kind;
            sentAzimuth = azimuth;
            for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
                send(player, level);
            }
        }
    }

    /** Which Presence watches right now. */
    public static int current(ServerLevel level) {
        if (!BMConfig.getB(BMConfig.WATCHERS_ENABLED)) {
            return NONE;
        }
        BehemothSavedData data = BehemothSavedData.get(level);
        if (isDayTime(level)) {
            return data.dawnWatcher ? DAWN : NONE;
        }
        return data.duskWatcher && !dev.behemothmoon.vesh.LuneVesh.levee(level) ? DUSK : NONE;
    }

    private static float azimuth(ServerLevel level, int kind) {
        BehemothSavedData data = BehemothSavedData.get(level);
        return kind == DUSK ? data.duskAzimuth : data.dawnAzimuth;
    }

    private static void send(ServerPlayer player, ServerLevel overworld) {
        int kind = player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD ? current(overworld) : NONE;
        BMNetwork.skyWatcher(player, kind, azimuth(overworld, kind));
    }

    private static void announce(ServerLevel level, int kind) {
        MutableComponent line = kind == DAWN
                ? Component.translatable("behemothmoon.presence.dawn").withStyle(s -> s.withColor(DAWN_COLOR).withItalic(true))
                : Component.translatable("behemothmoon.presence.dusk").withStyle(s -> s.withColor(DUSK_COLOR).withItalic(true));
        for (ServerPlayer player : level.players()) {
            player.sendSystemMessage(line);
            if (kind == DAWN) {
                player.playNotifySound(SoundEvents.BEACON_ACTIVATE, SoundSource.AMBIENT, 0.5F, 0.5F);
            } else {
                player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 1.0F, 0.5F);
            }
        }
    }

    /** /behemothmoon presence dawn|dusk|none: forces the Presence of the current day or night (tests). */
    public static void force(ServerLevel level, int kind) {
        BehemothSavedData data = BehemothSavedData.get(level);
        boolean day = isDayTime(level);
        if (day) {
            data.dawnKey = Math.floorDiv(level.getDayTime() + 1000L, 24000L);
            data.dawnWatcher = kind == DAWN;
            data.dawnAzimuth = level.random.nextFloat() * 360.0F;
        } else {
            data.duskKey = Math.floorDiv(level.getDayTime(), 24000L);
            data.duskWatcher = kind == DUSK;
            data.duskAzimuth = level.random.nextFloat() * 360.0F;
        }
        data.setDirty();
        if ((day && kind == DAWN) || (!day && kind == DUSK)) {
            announce(level, kind);
        }
        sentKind = -1;
        tick(level);
    }

    public static boolean isDayTimeNow(ServerLevel level) {
        return isDayTime(level);
    }

    // ------------------------------------------------------------------ keep every client up to date

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            send(player, player.server.overworld());
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            send(player, player.server.overworld());
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            send(player, player.server.overworld());
        }
    }

    public static void reset() {
        sentKind = -1;
        sentAzimuth = Float.NaN;
    }
}
