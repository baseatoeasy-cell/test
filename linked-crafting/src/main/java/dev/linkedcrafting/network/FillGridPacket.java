package dev.linkedcrafting.network;

import dev.linkedcrafting.menu.LinkedCraftingMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client -> server: "fill the grid for this recipe" (JEI '+' button).
 * For each of the 9 grid slots, the list of item stacks the recipe accepts there.
 */
public record FillGridPacket(int containerId, List<List<ItemStack>> slots, boolean maxTransfer) {

    public static final int MAX_SLOTS = 9;
    public static final int MAX_OPTIONS = 96;

    public static void encode(FillGridPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.containerId);
        buf.writeBoolean(msg.maxTransfer);
        int size = Math.min(msg.slots.size(), MAX_SLOTS);
        buf.writeVarInt(size);
        for (int i = 0; i < size; i++) {
            List<ItemStack> options = msg.slots.get(i);
            int n = Math.min(options.size(), MAX_OPTIONS);
            buf.writeVarInt(n);
            for (int j = 0; j < n; j++) {
                buf.writeItem(options.get(j));
            }
        }
    }

    public static FillGridPacket decode(FriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        boolean max = buf.readBoolean();
        int size = Math.min(buf.readVarInt(), MAX_SLOTS);
        List<List<ItemStack>> slots = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            int n = buf.readVarInt();
            if (n > MAX_OPTIONS) {
                throw new IllegalArgumentException("Too many ingredient options: " + n);
            }
            List<ItemStack> options = new ArrayList<>(n);
            for (int j = 0; j < n; j++) {
                options.add(buf.readItem());
            }
            slots.add(options);
        }
        return new FillGridPacket(containerId, slots, max);
    }

    public static void handle(FillGridPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player == null || player.isSpectator()) {
            return;
        }
        if (player.containerMenu instanceof LinkedCraftingMenu menu
                && menu.containerId == msg.containerId
                && menu.stillValid(player)) {
            menu.fillGrid(player, msg.slots, msg.maxTransfer);
        }
    }
}
