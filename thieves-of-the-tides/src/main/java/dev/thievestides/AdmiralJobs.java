package dev.thievestides;

import dev.thievestides.entity.CopixEntity;
import dev.thievestides.entity.GrandCorsairEntity;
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
 * The Admiral's orders: finish what he started with Copix at the Burning Reef, send pirate ships to the bottom, bring
 * him pirates alive (in handcuffs, item/HandcuffsItem), put down a Grand Corsair. Paid in doubloons and in standing
 * with the Navy; all four may be carried at once. Only for those the Navy does not count among its enemies.
 */
public final class AdmiralJobs {
    private static final String KEY = "TidesAdmiralJobs";
    public static final int COPIX = 0, SHIPS = 1, CAPTURES = 2, CORSAIR = 3;
    public static final int COUNT = 4;
    public static final int[] NEED = {1, 3, 5, 1};
    public static final int[] PAY = {150, 60, 50, 90};
    public static final int[] REP = {25, 10, 12, 15};
    public static final String[] IDS = {"copix", "ships", "captures", "corsair"};

    private AdmiralJobs() {}

    private static CompoundTag data(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(KEY);
    }

    private static void save(Player player, CompoundTag jobs) {
        CompoundTag root = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        root.put(KEY, jobs);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, root);
    }

    /** May he take the Admiral's orders: not an outlaw nor a suspect in the Navy's eyes. */
    public static boolean trusted(Player player) {
        return Standing.rank(player).ordinal() >= Standing.Rank.STRANGER.ordinal();
    }

    public static boolean active(Player player, int job) {
        return data(player).getBoolean("A" + job);
    }

    public static int progress(Player player, int job) {
        return data(player).getInt("P" + job);
    }

    /** Per order: -1 not taken, else its progress; then how many times each was done (for the screen). */
    public static int[] state(Player player) {
        int[] s = new int[COUNT * 2];
        CompoundTag d = data(player);
        for (int i = 0; i < COUNT; i++) {
            s[i] = active(player, i) ? Math.min(NEED[i], progress(player, i)) : -1;
            s[COUNT + i] = d.getInt("D" + i);
        }
        return s;
    }

    public static boolean take(ServerPlayer player, int job) {
        if (job < 0 || job >= COUNT || active(player, job) || !trusted(player)) return false;
        CompoundTag d = data(player);
        d.putBoolean("A" + job, true);
        d.putInt("P" + job, 0);
        save(player, d);
        player.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.8F);
        if (job == CAPTURES) {
            // the cuffs for the job, the first time
            if (!d.getBoolean("Cuffs")) {
                d.putBoolean("Cuffs", true);
                save(player, d);
                ItemStack cuffs = new ItemStack(ThievesTides.HANDCUFFS.get(), NEED[CAPTURES]);
                if (!player.getInventory().add(cuffs)) player.drop(cuffs, false);
            }
        }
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
        CompoundTag d = data(player);
        d.putInt("D" + job, d.getInt("D" + job) + 1);
        save(player, d);
        ItemStack pay = new ItemStack(ThievesTides.DOUBLOON.get(), PAY[job]);
        if (!player.getInventory().add(pay)) player.drop(pay, false);
        Standing.add(player, REP[job]);
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.0F);
        player.sendSystemMessage(Component.translatable("message.thieves_tides.admiral.paid", PAY[job],
                Component.translatable("gui.thieves_tides.admiral.job." + IDS[job])).withStyle(ChatFormatting.AQUA));
        Grudge.award(player, "admiral_order");
        if (job == COPIX) Grudge.award(player, "admiral_copix");
        boolean all = true;
        for (int i = 0; i < COUNT; i++) if (d.getInt("D" + i) == 0) all = false;
        if (all) Grudge.award(player, "admiral_all_orders");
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
            player.sendSystemMessage(Component.translatable("message.thieves_tides.admiral.job_done",
                    Component.translatable("gui.thieves_tides.admiral.job." + IDS[job])).withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC));
            player.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8F, 0.9F);
        } else {
            player.displayClientMessage(Component.translatable("message.thieves_tides.admiral.job_progress",
                    Component.translatable("gui.thieves_tides.admiral.job." + IDS[job]), p, NEED[job]).withStyle(ChatFormatting.AQUA), true);
        }
    }

    /** A kill by a player (from PirateStanding.onDeath). */
    public static void onKill(ServerPlayer player, LivingEntity dead) {
        if (dead instanceof CopixEntity) count(player, COPIX);
        else if (dead instanceof GrandCorsairEntity) count(player, CORSAIR);
    }

    /** A ship sunk by a player. */
    public static void onSunk(ServerPlayer player, Faction faction) {
        if (faction == Faction.PIRATE) count(player, SHIPS);
    }

    /** A pirate he brought in handcuffs, handed over to the Navy. */
    public static void onDelivered(ServerPlayer player) {
        count(player, CAPTURES);
    }
}
