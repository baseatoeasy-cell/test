package dev.behemothmoon.advancement;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class ModTriggers {

    private static LunarEventTrigger event;

    private ModTriggers() {
    }

    /** Called once from common setup (main thread). */
    public static void register() {
        if (event == null) {
            event = CriteriaTriggers.register(new LunarEventTrigger());
        }
    }

    /** Fires the "behemothmoon:event" criterion with this name for the player. */
    public static void award(ServerPlayer player, String name) {
        if (event != null) {
            event.trigger(player, name);
        }
    }

    /** Same, for every player in the level. */
    public static void awardAll(ServerLevel level, String name) {
        for (ServerPlayer player : level.players()) {
            award(player, name);
        }
    }
}
