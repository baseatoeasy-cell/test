package dev.thievestides;

import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/**
 * The pirates' grudge against a player. 0 = they don't know you (hostile only up close, never hunt you).
 * Hurting a pirate starts the grudge; every kill makes it grow and bigger ships are sent after you.
 */
public final class Grudge {
    private static final String KEY = "TidesGrudge";
    private static final String LEVEL_KEY = "TidesGrudgeLevel";
    /** Points (out of 100) needed for levels 1 (sloops), 2 (brigs), 3 and 4 (frigates, captains), 5 (Grand Corsairs and men-of-war). */
    public static final int MAX = 100;
    public static final int[] THRESHOLDS = {1, 20, 40, 60, 80};

    private Grudge() {}

    private static CompoundTag data(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static void save(Player player, CompoundTag data) {
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
    }

    public static int points(Player player) {
        return data(player).getInt(KEY);
    }

    public static boolean has(Player player) {
        return points(player) > 0;
    }

    public static int level(Player player) {
        return levelFor(points(player));
    }

    public static int levelFor(int points) {
        int level = 0;
        for (int i = 0; i < THRESHOLDS.length; i++) {
            if (points >= THRESHOLDS[i]) level = i + 1;
        }
        return level;
    }

    /** First blow against the pirates. */
    public static void offend(ServerPlayer player) {
        if (points(player) == 0) add(player, 1);
    }

    public static void add(ServerPlayer player, int amount) {
        set(player, points(player) + amount);
    }

    public static void set(ServerPlayer player, int value) {
        CompoundTag data = data(player);
        int before = data.getInt(LEVEL_KEY);
        int points = Math.max(0, Math.min(MAX, value));
        int level = levelFor(points);
        data.putInt(KEY, points);
        data.putInt(LEVEL_KEY, level);
        save(player, data);
        if (level > before) {
            player.sendSystemMessage(Component.translatable("message.thieves_tides.grudge." + level).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
            player.playNotifySound(ThievesTides.RAID_HORN.get(), SoundSource.HOSTILE, 0.8F, 0.8F);
            if (before == 0) award(player, "marked");
            if (level >= 5) award(player, "most_wanted");
        } else if (level == 0 && before > 0) {
            player.sendSystemMessage(Component.translatable("message.thieves_tides.grudge.forgotten").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }

    /** Grudges fade a little every day. */
    public static void dailyDecay(ServerPlayer player) {
        int points = points(player);
        if (points > 0) set(player, points - PiratesConfig.GRUDGE_DECAY.get());
    }

    public static void award(ServerPlayer player, String advancement) {
        if (player.getServer() == null) return;
        Advancement adv = player.getServer().getAdvancements().getAdvancement(ThievesTides.id(advancement));
        if (adv != null) {
            for (String criterion : adv.getCriteria().keySet()) player.getAdvancements().award(adv, criterion);
        }
    }
}
