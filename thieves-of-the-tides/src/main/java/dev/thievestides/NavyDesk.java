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

/** The Navy officer's desk: contracts, bounties on captains, and Navy gear for doubloons. */
public final class NavyDesk {
    private NavyDesk() {}

    public static InteractionResult interact(Player player, InteractionHand hand, Merchant merchant, Component title) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(ThievesTides.MEDALLION.get())) {
            if (player instanceof ServerPlayer sp) {
                boolean big = CaptainMedallionItem.isBounty(held) || held.getTag() != null && held.getTag().getBoolean("Grand");
                Standing.add(sp, big ? 4 : 1);
                redeemMedallion(sp, held);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (held.is(ThievesTides.CONTRACT.get())) {
            if (player instanceof ServerPlayer sp) Contracts.redeem(sp, held);
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (!player.level().isClientSide && merchant.getTradingPlayer() == null) {
            if (player instanceof ServerPlayer sp && !sp.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean("TidesNavyMet")) {
                var data = sp.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
                data.putBoolean("TidesNavyMet", true);
                sp.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
                sp.sendSystemMessage(Component.translatable("message.thieves_tides.navy_welcome").withStyle(ChatFormatting.AQUA));
            }
            // the officer of a fort: his desk (the fort, its defence, the trade)
            if (player instanceof ServerPlayer sp && merchant instanceof dev.thievestides.entity.NavyOfficerEntity officer) {
                dev.thievestides.fort.FortData.Fort fort = dev.thievestides.fort.Forts.fortOf(officer);
                if (fort != null) {
                    dev.thievestides.fort.Forts.openDesk(sp, officer, fort);
                    return InteractionResult.SUCCESS;
                }
            }
            openTrade(player, merchant, title);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    /** The officer's wares, priced for this player's standing (outlaws are turned away). */
    public static void openTrade(Player player, Merchant merchant, Component title) {
        if (merchant.getTradingPlayer() != null) return;
        {
            Standing.Rank rank = Standing.rank(player);
            if (rank == Standing.Rank.OUTLAW) {
                player.sendSystemMessage(Component.translatable("message.thieves_tides.navy_refuses").withStyle(ChatFormatting.RED));
                return;
            }
            // prices and contracts depend on what the Navy thinks of this player
            merchant.overrideOffers(navyOffers(player.getRandom(), rank));
            player.displayClientMessage(Component.translatable("message.thieves_tides.navy_prices", rank.title(), (rank.prices > 1.0F ? "+" : "") + Math.round((rank.prices - 1.0F) * 100)).withStyle(ChatFormatting.AQUA), true);
            merchant.setTradingPlayer(player);
            merchant.openTradingScreen(player, title, 1);
        }
    }

    /** Hand in a captain's medallion. Wanted captains and Grand Corsairs pay a lot more. */
    private static void redeemMedallion(ServerPlayer player, ItemStack medallion) {
        String name = CaptainMedallionItem.captainName(medallion);
        boolean bounty = CaptainMedallionItem.isBounty(medallion);
        boolean grand = medallion.getTag() != null && medallion.getTag().getBoolean("Grand");
        RandomSource random = player.getRandom();
        if (bounty || grand) {
            give(player, new ItemStack(ThievesTides.DOUBLOON.get(), grand ? 48 : 24));
            give(player, new ItemStack(Items.DIAMOND, grand ? 4 : 2));
            give(player, EnchantmentHelper.enchantItem(random, new ItemStack(Items.BOOK), 30, true));
            if (random.nextFloat() < 0.3F) give(player, new ItemStack(ThievesTides.NAVY_CUTLASS.get()));
            player.giveExperiencePoints(grand ? 200 : 80);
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
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.2F);
    }

    private static void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    private static MerchantOffer offer(ItemStack cost, ItemStack result) {
        return new MerchantOffer(cost, result, 9999, 0, 0.0F);
    }

    private static float factor = 1.0F;

    private static ItemStack doubloons(int n) {
        return new ItemStack(ThievesTides.DOUBLOON.get(), Math.max(1, Math.round(n * factor)));
    }

    private static ItemStack emeralds(int n) {
        return new ItemStack(Items.EMERALD, Math.max(1, Math.round(n * factor)));
    }

    public static MerchantOffers navyOffers(RandomSource random) {
        return navyOffers(random, Standing.Rank.STRANGER);
    }

    /** The officer's wares for a player of this standing: cheaper for friends of the Navy, special contracts for the trusted. */
    public static MerchantOffers navyOffers(RandomSource random, Standing.Rank rank) {
        factor = rank.prices <= 0 ? 1.0F : rank.prices;
        MerchantOffers offers = new MerchantOffers();
        for (Contracts.Type type : Contracts.Type.values()) {
            if (rank.ordinal() < type.rank.ordinal()) continue;
            int cost = switch (type) {
                case CORSAIR -> 4;
                case RAIDERS -> 3;
                case FLOTILLA -> 6;
                case WARSHIP -> 10;
                default -> 1;
            };
            offers.add(offer(emeralds(cost), Contracts.create(type)));
        }
        offers.add(offer(emeralds(1), new ItemStack(ThievesTides.WANTED_POSTER.get())));
        offers.add(offer(emeralds(2), new ItemStack(ThievesTides.LOGBOOK.get())));
        offers.add(offer(doubloons(4), new ItemStack(Items.GUNPOWDER, 8)));
        offers.add(offer(doubloons(5), new ItemStack(ThievesTides.CANNONBALL_ITEM.get(), 8)));
        offers.add(offer(new ItemStack(ThievesTides.DOUBLOON.get(), 6), new ItemStack(Items.EMERALD, 3)));   // exchange rate: never discounted
        offers.add(offer(doubloons(8), new ItemStack(Items.SPYGLASS)));
        offers.add(offer(doubloons(16), new ItemStack(ThievesTides.CANNON_ITEM.get())));
        offers.add(offer(doubloons(18), new ItemStack(ThievesTides.FLINTLOCK.get())));
        offers.add(offer(doubloons(20), new ItemStack(ThievesTides.NAVY_CUTLASS.get())));
        offers.add(offer(doubloons(28), new ItemStack(ThievesTides.MUSKET.get())));
        offers.add(offer(doubloons(48), new ItemStack(ThievesTides.GREAT_SABER.get())));
        offers.add(offer(doubloons(40), new ItemStack(Items.TOTEM_OF_UNDYING)));
        factor = 1.0F;
        return offers;
    }
}
