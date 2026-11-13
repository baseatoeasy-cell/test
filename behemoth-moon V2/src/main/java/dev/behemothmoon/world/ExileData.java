package dev.behemothmoon.world;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The Crescent exiles: when each player will next meet them (Overworld game time), saved with the Overworld. */
public class ExileData extends SavedData {

    private static final String NAME = "behemothmoon_exiles";

    public final Map<UUID, Long> next = new HashMap<>();

    public static ExileData get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(ExileData::load, ExileData::new, NAME);
    }

    public static ExileData load(CompoundTag tag) {
        ExileData data = new ExileData();
        CompoundTag n = tag.getCompound("next");
        for (String key : n.getAllKeys()) {
            try {
                data.next.put(UUID.fromString(key), n.getLong(key));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag n = new CompoundTag();
        next.forEach((id, t) -> n.putLong(id.toString(), t));
        tag.put("next", n);
        return tag;
    }
}
