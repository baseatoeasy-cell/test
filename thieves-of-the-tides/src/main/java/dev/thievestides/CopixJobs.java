package dev.thievestides;

import dev.thievestides.entity.MerchantEntity;
import dev.thievestides.entity.NavyCommanderEntity;
import dev.thievestides.entity.NavyEntity;
import dev.thievestides.entity.NavyOfficerEntity;
import dev.thievestides.entity.NavySwordsmanEntity;
import dev.thievestides.ship.Faction;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Copix's contracts: so many of the Navy (or of the merchants) put down, so many doubloons, and a better name with the
 * Brethren. A player carries at most three at a time; the kills count only once a contract is taken.
 */
public final class CopixJobs {
    private static final String KEY = "TidesCopixJobs";
    public static final int SAILORS = 0, BLADES = 1, OFFICERS = 2, COMMANDER = 3, MERCHANTS = 4, WARSHIP = 5;
    public static final int COUNT = 6;
    public static final int MAX_ACTIVE = 3;
    /** How many, how many doubloons, how much standing with the pirates. */
    public static final int[] NEED = {12, 6, 3, 1, 6, 1};
    public static final int[] PAY = {24, 28, 36, 48, 18, 60};
    public static final int[] REP = {5, 6, 8, 10, 4, 12};
    public static final String[] IDS = {"sailors", "blades", "officers", "commander", "merchants", "warship"};

    private CopixJobs() {}

    private static CompoundTag data(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(KEY);
    }

    private static void save(Player player, CompoundTag jobs) {
        CompoundTag root = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        root.put(KEY, jobs);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, root);
    }

    public static boolean active(Player player, int job) {
        return data(player).getBoolean("A" + job);
    }

    public static int progress(Player player, int job) {
        return data(player).getInt("P" + job);
    }

    public static int activeCount(Player player) {
        int n = 0;
        for (int i = 0; i < COUNT; i++) if (active(player, i)) n++;
        return n;
    }

    /** For the screen: per job, -1 not taken, else the progress. */
    public static int[] state(Player player) {
        int[] s = new int[COUNT];
        for (int i = 0; i < COUNT; i++) s[i] = active(player, i) ? Math.min(NEED[i], progress(player, i)) : -1;
        return s;
    }

    public static boolean take(ServerPlayer player, int job) {
        if (job < 0 || job >= COUNT || active(player, job) || activeCount(player) >= MAX_ACTIVE) return false;
        CompoundTag d = data(player);
        d.putBoolean("A" + job, true);
        d.putInt("P" + job, 0);
        save(player, d);
        player.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.8F);
        return true;
    }

    public static boolean drop(ServerPlayer player, int job) {
        if (job < 0 || job >= COUNT || !active(player, job)) return false;
        CompoundTag d = data(player);
        d.remove("A" + job);
        d.remove("P" + job);
        save(player, d);
        return true;
    }

    public static boolean claim(ServerPlayer player, int job) {
        if (job < 0 || job >= COUNT || !active(player, job) || progress(player, job) < NEED[job]) return false;
        drop(player, job);
        ItemStack pay = new ItemStack(ThievesTides.DOUBLOON.get(), PAY[job]);
        if (!player.getInventory().add(pay)) player.drop(pay, false);
        PirateStanding.add(player, REP[job]);
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.2F);
        player.sendSystemMessage(Component.translatable("message.thieves_tides.copix.paid", PAY[job],
                Component.translatable("gui.thieves_tides.copix.job." + IDS[job])).withStyle(ChatFormatting.GOLD));
        return true;
    }

    private static void count(ServerPlayer player, int job) {
        if (!active(player, job)) return;
        CompoundTag d = data(player);
        int p = d.getInt("P" + job);
        if (p >= NEED[job]) return;
        d.putInt("P" + job, ++p);
        save(player, d);
        if (p == NEED[job]) {
            player.sendSystemMessage(Component.translatable("message.thieves_tides.copix.job_done",
                    Component.translatable("gui.thieves_tides.copix.job." + IDS[job])).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
            player.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8F, 0.7F);
        } else {
            player.displayClientMessage(Component.translatable("message.thieves_tides.copix.job_progress",
                    Component.translatable("gui.thieves_tides.copix.job." + IDS[job]), p, NEED[job]).withStyle(ChatFormatting.GOLD), true);
        }
    }

    /** A kill by a player (from PirateStanding.onDeath). */
    public static void onKill(ServerPlayer player, LivingEntity dead) {
        if (dead instanceof NavyCommanderEntity) count(player, COMMANDER);
        else if (dead instanceof NavyOfficerEntity) count(player, OFFICERS);
        else if (dead instanceof NavySwordsmanEntity) count(player, BLADES);
        else if (dead instanceof NavyEntity) count(player, SAILORS);
        else if (dead instanceof MerchantEntity) count(player, MERCHANTS);
    }

    /** A ship sunk by a player. */
    public static void onSunk(ServerPlayer player, Faction faction) {
        if (faction == Faction.NAVY) count(player, WARSHIP);
    }
}
