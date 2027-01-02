package dev.linkedcrafting.storage;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;

/**
 * One line of the storage panel: a kind of item (stack of 1, NBT included) and how many of it are stored.
 * <p>
 * {@code id} is stable for the whole time the menu is open: the client sends it back when clicking an entry,
 * so the server never has to trust (or re-match) an item stack built by the client. Sent to the client, an empty stack means
 * "the one that you already know under that id", and a count of 0 that there is none left.
 */
public record StorageEntry(int id, ItemStack stack, long count) {

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(id);
        buf.writeItem(stack);
        buf.writeVarLong(count);
    }

    public static StorageEntry read(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        ItemStack stack = buf.readItem();
        long count = buf.readVarLong();
        return new StorageEntry(id, stack, count);
    }
}
