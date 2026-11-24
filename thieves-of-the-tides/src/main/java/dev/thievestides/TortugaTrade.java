package dev.thievestides;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/**
 * The trades of Tortuga, paid in doubloons, for the friends of the Brethren only. Better standing with the pirates,
 * lower prices; the legends of Tortuga get Copix's own wares.
 */
public final class TortugaTrade {
    public static final String[] KINDS = {"gunsmith", "tavern", "fence", "cartographer", "copix"};

    private TortugaTrade() {}

    public static int kindIndex(String kind) {
        for (int i = 0; i < KINDS.length; i++) if (KINDS[i].equals(kind)) return i;
        return 0;
    }

    /** Opens the trade, or turns the player away (with the reason). Returns whether the screen opened. */
    public static boolean open(ServerPlayer player, Merchant merchant, String kind, Component title, Component speaker) {
        if (merchant.getTradingPlayer() != null) return false;
        PirateStanding.Rank rank = PirateStanding.rank(player);
        if (!PirateStanding.friend(player)) {
            player.sendSystemMessage(Component.translatable("talk.thieves_tides.say", speaker,
                    Component.translatable("talk.thieves_tides.tortuga.refuse." + rank.id)).withStyle(ChatFormatting.RED));
            return false;
        }
        merchant.overrideOffers(offers(player, kind, rank));
        player.displayClientMessage(Component.translatable("message.thieves_tides.tortuga.prices", rank.title(),
                (rank.prices > 1.0F ? "+" : "") + Math.round((rank.prices - 1.0F) * 100)).withStyle(ChatFormatting.GOLD), true);
        merchant.setTradingPlayer(player);
        merchant.openTradingScreen(player, title, 1);
        return true;
    }

    private static MerchantOffers offers(ServerPlayer player, String kind, PirateStanding.Rank rank) {
        MerchantOffers o = new MerchantOffers();
        float k = rank.prices;
        ServerLevel level = player.serverLevel();
        switch (kind) {
            case "gunsmith" -> {
                sell(o, k, 8, ThievesTides.PIRATE_SABER.get(), 1);
                sell(o, k, 14, ThievesTides.FLINTLOCK.get(), 1);
                sell(o, k, 22, ThievesTides.MUSKET.get(), 1);
                sell(o, k, 4, ThievesTides.CANNONBALL_ITEM.get(), 8);
                sell(o, k, 3, Items.GUNPOWDER, 8);
                sell(o, k, 40, ThievesTides.CANNON_ITEM.get(), 1);
                if (rank.ordinal() >= PirateStanding.Rank.BROTHER.ordinal()) sell(o, k, 28, ThievesTides.CAPTAIN_SABER.get(), 1);
            }
            case "tavern" -> {
                sell(o, k, 2, ThievesTides.RUM.get(), 2);
                sell(o, k, 1, Items.COOKED_COD, 6);
                sell(o, k, 2, Items.COOKED_PORKCHOP, 6);
                sell(o, k, 3, Items.CAKE, 1);
                sell(o, k, 10, Items.GOLDEN_APPLE, 1);
                buy(o, Items.SUGAR_CANE, 24, 1);
            }
            case "fence" -> {
                buy(o, Items.GOLD_INGOT, 4, 3);
                buy(o, Items.DIAMOND, 1, 4);
                buy(o, Items.EMERALD, 2, 1);
                buy(o, Items.NAUTILUS_SHELL, 1, 2);
                sell(o, k, 16, enchantedBook(level), 1);
                sell(o, k, 6, Items.SPYGLASS, 1);
                sell(o, k, 30, Items.HEART_OF_THE_SEA, 1);
            }
            case "cartographer" -> {
                ItemStack treasure = treasureMap(level, player);
                if (!treasure.isEmpty()) o.add(new MerchantOffer(new ItemStack(ThievesTides.DOUBLOON.get(), price(k, 14)), new ItemStack(Items.COMPASS), treasure, 1, 0, 0.0F));
                sell(o, k, 3, Items.MAP, 1);
                sell(o, k, 4, Items.COMPASS, 1);
                sell(o, k, 6, Items.SPYGLASS, 1);
                sell(o, k, 2, Items.LEAD, 2);
            }
            default -> {                                     // Copix's own wares
                sell(o, k, 6, ThievesTides.RUM.get(), 8);
                sell(o, k, 45, copixSaber(), 1);
                sell(o, k, 6, ThievesTides.SHIP_WHEEL_ITEM.get(), 1);
                sell(o, k, 18, Items.TOTEM_OF_UNDYING, 1);
                if (rank == PirateStanding.Rank.LEGEND) {
                    sell(o, k, 64, Items.ENCHANTED_GOLDEN_APPLE, 1);
                    sell(o, k, 32, Items.NETHERITE_SCRAP, 2);
                }
                buy(o, ThievesTides.MEDALLION.get(), 1, 5);
            }
        }
        return o;
    }

    private static int price(float k, int base) {
        return Math.max(1, Math.min(64, Math.round(base * k)));
    }

    private static void sell(MerchantOffers o, float k, int doubloons, ItemLike item, int count) {
        sell(o, k, doubloons, new ItemStack(item, count), count);
    }

    private static void sell(MerchantOffers o, float k, int doubloons, ItemStack stack, int count) {
        stack.setCount(Math.max(1, count));
        o.add(new MerchantOffer(new ItemStack(ThievesTides.DOUBLOON.get(), price(k, doubloons)), stack, 12, 0, 0.0F));
    }

    private static void buy(MerchantOffers o, ItemLike item, int count, int doubloons) {
        o.add(new MerchantOffer(new ItemStack(item, count), new ItemStack(ThievesTides.DOUBLOON.get(), doubloons), 16, 0, 0.0F));
    }

    private static ItemStack enchantedBook(ServerLevel level) {
        return EnchantmentHelper.enchantItem(level.random, new ItemStack(Items.BOOK), 25, true);
    }

    /** The blade of the house: sold by Copix, the same one he fights with. */
    public static ItemStack copixSaber() {
        ItemStack s = new ItemStack(ThievesTides.GREAT_SABER.get());
        s.enchant(Enchantments.SHARPNESS, 4);
        s.enchant(Enchantments.UNBREAKING, 3);
        s.setHoverName(Component.translatable("item.thieves_tides.copix_saber").withStyle(ChatFormatting.DARK_RED));
        return s;
    }

    private static ItemStack treasureMap(ServerLevel level, ServerPlayer player) {
        var at = level.findNearestMapStructure(StructureTags.ON_TREASURE_MAPS, player.blockPosition(), 50, true);
        if (at == null) return ItemStack.EMPTY;
        ItemStack map = MapItem.create(level, at.getX(), at.getZ(), (byte) 1, true, true);
        MapItem.renderBiomePreviewMap(level, map);
        MapItemSavedData.addTargetDecoration(map, at, "+", MapDecoration.Type.RED_X);
        map.setHoverName(Component.translatable("filled_map.buried_treasure"));
        return map;
    }
}
