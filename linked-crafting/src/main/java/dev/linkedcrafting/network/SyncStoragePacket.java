package dev.linkedcrafting.network;

import dev.linkedcrafting.storage.StorageEntry;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server -> client: what changed in the connected storage, for the side panel. {@code last}: nothing more to come, it can be shown. */
public record SyncStoragePacket(int containerId, int storageBlocks, boolean last, List<StorageEntry> entries) {

    /** As many packets as it takes: a single one may not grow beyond one megabyte (books, backpacks and the like can be heavy). */
    public static List<SyncStoragePacket> split(int containerId, int storageBlocks, List<StorageEntry> entries, int maxBytes) {
        List<SyncStoragePacket> packets = new ArrayList<>();
        List<StorageEntry> part = new ArrayList<>();
        FriendlyByteBuf measure = new FriendlyByteBuf(Unpooled.buffer());
        try {
            for (StorageEntry entry : entries) {
                int before = measure.writerIndex();
                entry.write(measure);
                if (!part.isEmpty() && measure.writerIndex() > maxBytes) {
                    packets.add(new SyncStoragePacket(containerId, storageBlocks, false, part));
                    part = new ArrayList<>();
                    int size = measure.writerIndex() - before;
                    measure.clear();
                    measure.writeZero(size);
                }
                part.add(entry);
            }
        } finally {
            measure.release();
        }
        packets.add(new SyncStoragePacket(containerId, storageBlocks, true, part));
        return packets;
    }

    public static void encode(SyncStoragePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.containerId);
        buf.writeVarInt(msg.storageBlocks);
        buf.writeBoolean(msg.last);
        buf.writeVarInt(msg.entries.size());
        for (StorageEntry e : msg.entries) {
            e.write(buf);
        }
    }

    public static SyncStoragePacket decode(FriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        int storageBlocks = buf.readVarInt();
        boolean last = buf.readBoolean();
        int size = buf.readVarInt();
        List<StorageEntry> entries = new ArrayList<>(Math.min(size, 8192));
        for (int i = 0; i < size; i++) {
            entries.add(StorageEntry.read(buf));
        }
        return new SyncStoragePacket(containerId, storageBlocks, last, entries);
    }

    public static void handle(SyncStoragePacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.linkedcrafting.client.ClientPacketHandler.handleSync(msg));
    }
}
