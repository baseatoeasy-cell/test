package dev.behemothmoon.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * What the Moon Merchant's screen shows to one player: his words, the player's night (kills, tier), their gift,
 * and his shop (offers with the uses left for this player, the lunar books to choose from).
 */
public record MoonMerchantView(int entityId, Component name, List<Component> speech, int kills, int tier,
                               List<ItemStack> gift, boolean giftClaimed,
                               List<Offer> offers, List<ItemStack> books, ItemStack bookPrice, boolean bookBought) {

    public record Offer(ItemStack result, ItemStack price, int left) {
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeComponent(name);
        buf.writeVarInt(speech.size());
        speech.forEach(buf::writeComponent);
        buf.writeVarInt(kills);
        buf.writeVarInt(tier);
        writeItems(buf, gift);
        buf.writeBoolean(giftClaimed);
        buf.writeVarInt(offers.size());
        for (Offer offer : offers) {
            buf.writeItem(offer.result);
            buf.writeItem(offer.price);
            buf.writeVarInt(offer.left);
        }
        writeItems(buf, books);
        buf.writeItem(bookPrice);
        buf.writeBoolean(bookBought);
    }

    public static MoonMerchantView decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        Component name = buf.readComponent();
        int n = buf.readVarInt();
        List<Component> speech = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            speech.add(buf.readComponent());
        }
        int kills = buf.readVarInt();
        int tier = buf.readVarInt();
        List<ItemStack> gift = readItems(buf);
        boolean claimed = buf.readBoolean();
        int count = buf.readVarInt();
        List<Offer> offers = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            offers.add(new Offer(buf.readItem(), buf.readItem(), buf.readVarInt()));
        }
        List<ItemStack> books = readItems(buf);
        ItemStack price = buf.readItem();
        boolean bought = buf.readBoolean();
        return new MoonMerchantView(entityId, name, speech, kills, tier, gift, claimed, offers, books, price, bought);
    }

    private static void writeItems(FriendlyByteBuf buf, List<ItemStack> items) {
        buf.writeVarInt(items.size());
        items.forEach(buf::writeItem);
    }

    private static List<ItemStack> readItems(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(buf.readItem());
        }
        return out;
    }
}
