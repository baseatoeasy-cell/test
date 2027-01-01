package dev.behemoon.ironworks.chest;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What the chests that were picked up hold (data/behemoon_ironworks_chests.dat of the world). The item only carries a number:
 * 324 stacks written in an item would be sent over and over to the players, and could even throw them out of a server.
 */
public class ChestStore extends SavedData {

    private final Map<UUID, CompoundTag> chests = new HashMap<>();

    public static ChestStore of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(ChestStore::read, ChestStore::new, "behemoon_ironworks_chests");
    }

    private static ChestStore read(CompoundTag tag) {
        ChestStore store = new ChestStore();
        for (String key : tag.getAllKeys()) {
            try {
                store.chests.put(UUID.fromString(key), tag.getCompound(key));
            } catch (IllegalArgumentException ignored) {
                // not one of ours
            }
        }
        return store;
    }

    public UUID put(CompoundTag content) {
        UUID id = UUID.randomUUID();
        chests.put(id, content);
        setDirty();
        return id;
    }

    @Nullable
    public CompoundTag take(UUID id) {
        CompoundTag content = chests.remove(id);
        if (content != null) {
            setDirty();
        }
        return content;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        chests.forEach((id, content) -> tag.put(id.toString(), content));
        return tag;
    }
}
