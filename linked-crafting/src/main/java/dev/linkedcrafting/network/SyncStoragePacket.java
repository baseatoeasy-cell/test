package dev.linkedcrafting.network;

import dev.linkedcrafting.storage.StorageEntry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server -> client: full content of the connected storage, for the side panel. */
public record SyncStoragePacket(int containerId, int storageBlocks, List<StorageEntry> entries) {

    public static void encode(SyncStoragePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.containerId);
        buf.writeVarInt(msg.storageBlocks);
        buf.writeVarInt(msg.entries.size());
        for (StorageEntry e : msg.entries) {
            e.write(buf);
        }
    }

    public static SyncStoragePacket decode(FriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        int storageBlocks = buf.readVarInt();
        int size = buf.readVarInt();
        List<StorageEntry> entries = new ArrayList<>(Math.min(size, 8192));
        for (int i = 0; i < size; i++) {
            entries.add(StorageEntry.read(buf));
        }
        return new SyncStoragePacket(containerId, storageBlocks, entries);
    }

    public static void handle(SyncStoragePacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.linkedcrafting.client.ClientPacketHandler.handleSync(msg));
    }
}
