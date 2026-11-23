package dev.thievestides;

import dev.thievestides.entity.GrandCorsairEntity;
import dev.thievestides.entity.PirateCaptainEntity;
import dev.thievestides.entity.PirateEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jetbrains.annotations.Nullable;

/**
 * The Navy's contracts, handed out by officers: carry the contract, do the job (the paper keeps count),
 * then bring it back to any officer for the reward.
 */
public final class Contracts {
    public enum Type {
        PIRATES("pirates", 10, 16, 60, Standing.Rank.SUSPECT),
        FLEET("fleet", 25, 40, 150, Standing.Rank.SUSPECT),
        CAPTAIN("captain", 1, 24, 100, Standing.Rank.SUSPECT),
        SHIP("ship", 1, 30, 120, Standing.Rank.SUSPECT),
        CORSAIR("corsair", 1, 64, 400, Standing.Rank.SUSPECT),
        // special contracts: only for those the Navy trusts
        RAIDERS("raiders", 15, 48, 250, Standing.Rank.ALLY),
        FLOTILLA("flotilla", 3, 80, 400, Standing.Rank.PRIVATEER),
        WARSHIP("warship", 1, 128, 700, Standing.Rank.HERO);

        public final String id;
        public final int goal, doubloons, xp;
        /** The Navy standing needed for an officer to hand it out. */
        public final Standing.Rank rank;

        Type(String id, int goal, int doubloons, int xp, Standing.Rank rank) {
            this.id = id;
            this.goal = goal;
            this.doubloons = doubloons;
            this.xp = xp;
            this.rank = rank;
        }

        public boolean special() {
            return rank.ordinal() > Standing.Rank.STRANGER.ordinal();
        }

        @Nullable
        public static Type byId(String id) {
            for (Type t : values()) if (t.id.equals(id)) return t;
            return null;
        }
    }

    private Contracts() {}

    public static ItemStack create(Type type) {
        ItemStack stack = new ItemStack(ThievesTides.CONTRACT.get());
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString("Contract", type.id);
        tag.putInt("Progress", 0);
        return stack;
    }

    @Nullable
    public static Type type(ItemStack stack) {
        return stack.getTag() == null ? null : Type.byId(stack.getTag().getString("Contract"));
    }

    public static int progress(ItemStack stack) {
        return stack.getTag() == null ? 0 : stack.getTag().getInt("Progress");
    }

    public static boolean isComplete(ItemStack stack) {
        Type type = type(stack);
        return type != null && progress(stack) >= type.goal;
    }

    public static void onKill(ServerPlayer player, PirateEntity pirate) {
        advance(player, Type.PIRATES);
        advance(player, Type.FLEET);
        if (pirate.isRaider()) advance(player, Type.RAIDERS);
        if (pirate instanceof GrandCorsairEntity) advance(player, Type.CORSAIR);
        else if (pirate instanceof PirateCaptainEntity) advance(player, Type.CAPTAIN);
    }

    /** A pirate ship sunk or captured. */
    public static void onShip(ServerPlayer player, dev.thievestides.ship.ShipClass cls) {
        advance(player, Type.SHIP);
        advance(player, Type.FLOTILLA);
        if (cls == dev.thievestides.ship.ShipClass.PIRATE_MAN_OF_WAR) advance(player, Type.WARSHIP);
    }

    private static void advance(ServerPlayer player, Type type) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.is(ThievesTides.CONTRACT.get()) || type(stack) != type || isComplete(stack)) continue;
            int now = progress(stack) + 1;
            stack.getOrCreateTag().putInt("Progress", now);
            Component name = Component.translatable("contract.thieves_tides." + type.id);
            if (now >= type.goal) {
                player.sendSystemMessage(Component.translatable("message.thieves_tides.contract.done", name).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.2F);
            } else {
                player.displayClientMessage(Component.translatable("message.thieves_tides.contract.progress", name, now, type.goal).withStyle(ChatFormatting.YELLOW), true);
            }
            return;
        }
    }

    /** Hands the reward out. @return false if the job is not finished. */
    public static boolean redeem(ServerPlayer player, ItemStack stack) {
        Type type = type(stack);
        if (type == null) return false;
        Component name = Component.translatable("contract.thieves_tides." + type.id);
        if (!isComplete(stack)) {
            player.sendSystemMessage(Component.translatable("message.thieves_tides.contract.progress", name, progress(stack), type.goal).withStyle(ChatFormatting.YELLOW));
            return false;
        }
        give(player, new ItemStack(ThievesTides.DOUBLOON.get(), type.doubloons));
        switch (type) {
            case PIRATES -> give(player, new ItemStack(Items.EMERALD, 3));
            case FLEET -> give(player, EnchantmentHelper.enchantItem(player.getRandom(), new ItemStack(Items.BOOK), 25, false));
            case CAPTAIN -> give(player, new ItemStack(Items.DIAMOND, 2));
            case SHIP -> {
                give(player, new ItemStack(Items.DIAMOND, 1));
                give(player, new ItemStack(ThievesTides.CANNONBALL_ITEM.get(), 8));
            }
            case CORSAIR -> {
                give(player, new ItemStack(Items.DIAMOND, 4));
                give(player, new ItemStack(ThievesTides.GREAT_SABER.get()));
            }
            case RAIDERS -> {
                give(player, new ItemStack(Items.DIAMOND, 3));
                give(player, new ItemStack(ThievesTides.CANNONBALL_ITEM.get(), 16));
            }
            case FLOTILLA -> {
                give(player, new ItemStack(Items.NETHERITE_SCRAP, 2));
                give(player, EnchantmentHelper.enchantItem(player.getRandom(), new ItemStack(Items.BOOK), 30, true));
            }
            case WARSHIP -> {
                give(player, new ItemStack(Items.NETHERITE_INGOT));
                give(player, new ItemStack(Items.TOTEM_OF_UNDYING));
                give(player, new ItemStack(Items.DIAMOND, 6));
            }
        }
        Standing.add(player, type.special() ? 10 : 5);
        player.giveExperiencePoints(type.xp);
        stack.shrink(1);
        player.sendSystemMessage(Component.translatable("message.thieves_tides.contract.paid", name).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.0F);
        Grudge.award(player, "contract");
        return true;
    }

    private static void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }
}
