package dev.thievestides;

import dev.thievestides.item.CaptainMedallionItem;
import dev.thievestides.item.WantedPosterItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** The Navy's quest desk (officers and Navy frigates) and the merchants' goods. */
public final class NavyDesk {
    private NavyDesk() {}

    public static InteractionResult interact(Player player, InteractionHand hand, Merchant merchant, Component title) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(ThievesTides.MEDALLION.get())) {
            if (player instanceof ServerPlayer sp) redeem(sp, held);
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (!player.level().isClientSide && merchant.getTradingPlayer() == null) {
            if (player instanceof ServerPlayer sp && !sp.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean("TidesNavyMet")) {
                var data = sp.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
                data.putBoolean("TidesNavyMet", true);
                sp.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
                sp.sendSystemMessage(Component.translatable("message.thieves_tides.navy_welcome").withStyle(ChatFormatting.AQUA));
            }
            merchant.setTradingPlayer(player);
            merchant.openTradingScreen(player, title, 1);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    /** Hand in a captain's medallion. Wanted captains pay a lot more. */
    private static void redeem(ServerPlayer player, ItemStack medallion) {
        String name = CaptainMedallionItem.captainName(medallion);
        boolean bounty = CaptainMedallionItem.isBounty(medallion);
        RandomSource random = player.getRandom();
        if (bounty) {
            give(player, new ItemStack(ThievesTides.DOUBLOON.get(), 24));
            give(player, new ItemStack(Items.DIAMOND, 2));
            give(player, EnchantmentHelper.enchantItem(random, new ItemStack(Items.BOOK), 30, true));
            if (random.nextFloat() < 0.3F) give(player, new ItemStack(ThievesTides.NAVY_CUTLASS.get()));
            player.giveExperiencePoints(80);
            WantedPosterItem.removeMatching(player, CaptainMedallionItem.bountyId(medallion));
            player.sendSystemMessage(Component.translatable("message.thieves_tides.bounty_paid", name).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            Grudge.award(player, "bounty_hunter");
        } else {
            give(player, new ItemStack(ThievesTides.DOUBLOON.get(), 6));
            give(player, new ItemStack(Items.EMERALD, 2));
            player.giveExperiencePoints(20);
            player.sendSystemMessage(Component.translatable("message.thieves_tides.medallion_paid", name).withStyle(ChatFormatting.GOLD));
        }
        medallion.shrink(1);
        player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, 1.0F, 1.0F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.2F);
    }

    private static void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    private static MerchantOffer offer(ItemStack cost, ItemStack result) {
        return new MerchantOffer(cost, result, 999, 0, 0.0F);
    }

    private static ItemStack doubloons(int n) {
        return new ItemStack(ThievesTides.DOUBLOON.get(), n);
    }

    public static MerchantOffers navyOffers(RandomSource random) {
        MerchantOffers offers = new MerchantOffers();
        offers.add(offer(new ItemStack(Items.EMERALD), new ItemStack(ThievesTides.WANTED_POSTER.get())));
        offers.add(offer(doubloons(4), new ItemStack(Items.GUNPOWDER, 8)));
        offers.add(offer(doubloons(6), new ItemStack(Items.EMERALD, 3)));
        offers.add(offer(doubloons(8), new ItemStack(Items.SPYGLASS)));
        offers.add(offer(doubloons(12), EnchantmentHelper.enchantItem(random, new ItemStack(Items.BOOK), 20 + random.nextInt(10), false)));
        offers.add(offer(doubloons(20), new ItemStack(ThievesTides.NAVY_CUTLASS.get())));
        offers.add(offer(doubloons(16), new ItemStack(ThievesTides.CANNON_ITEM.get())));
        offers.add(offer(doubloons(32), new ItemStack(Items.TOTEM_OF_UNDYING)));
        return offers;
    }

    public static MerchantOffers merchantOffers(RandomSource random) {
        MerchantOffers all = new MerchantOffers();
        all.add(offer(new ItemStack(Items.EMERALD, 2), doubloons(5)));
        all.add(offer(doubloons(2), new ItemStack(Items.COCOA_BEANS, 6)));
        all.add(offer(doubloons(3), new ItemStack(Items.NAUTILUS_SHELL)));
        all.add(offer(doubloons(2), new ItemStack(ThievesTides.RUM.get())));
        all.add(offer(doubloons(4), new ItemStack(Items.GUNPOWDER, 6)));
        all.add(offer(doubloons(5), new ItemStack(Items.SPONGE, 2)));
        all.add(offer(doubloons(6), new ItemStack(Items.GLOW_INK_SAC, 8)));
        all.add(offer(doubloons(10), EnchantmentHelper.enchantItem(random, new ItemStack(Items.BOOK), 15, false)));
        all.add(offer(new ItemStack(Items.COD, 12), doubloons(2)));
        all.add(offer(new ItemStack(Items.SUGAR_CANE, 20), doubloons(1)));
        all.add(offer(new ItemStack(Items.LEATHER, 8), doubloons(2)));
        all.add(offer(new ItemStack(Items.WHEAT, 20), doubloons(1)));
        MerchantOffers picked = new MerchantOffers();
        while (picked.size() < 6 && !all.isEmpty()) picked.add(all.remove(random.nextInt(all.size())));
        return picked;
    }
}
