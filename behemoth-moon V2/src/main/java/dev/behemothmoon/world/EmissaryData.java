package dev.behemothmoon.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Selenian Emissary, per player (saved with the Overworld): how many Behemoth Moons they fought (since the Paliers
 * Master tier), whether his meteorite is on its way or has fallen, and where his camp is.
 */
public class EmissaryData extends SavedData {

    private static final String NAME = "behemothmoon_emissary";

    public final Map<UUID, Integer> fought = new HashMap<>();
    /** Game time the meteorite was launched (cleared if it never lands, so it can be sent again). */
    public final Map<UUID, Long> launched = new HashMap<>();
    public final Set<UUID> arrived = new HashSet<>();
    public final Map<UUID, BlockPos> camps = new HashMap<>();
    /** Players who awakened a Selenian altar. */
    public final Set<UUID> awakened = new HashSet<>();

    public static EmissaryData get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(EmissaryData::load, EmissaryData::new, NAME);
    }

    public int foughtBy(UUID player) {
        return fought.getOrDefault(player, 0);
    }

    public static EmissaryData load(CompoundTag tag) {
        EmissaryData data = new EmissaryData();
        CompoundTag f = tag.getCompound("fought");
        for (String key : f.getAllKeys()) {
            uuid(key).ifPresent(id -> data.fought.put(id, f.getInt(key)));
        }
        CompoundTag l = tag.getCompound("launched");
        for (String key : l.getAllKeys()) {
            uuid(key).ifPresent(id -> data.launched.put(id, l.getLong(key)));
        }
        CompoundTag c = tag.getCompound("camps");
        for (String key : c.getAllKeys()) {
            uuid(key).ifPresent(id -> data.camps.put(id, NbtUtils.readBlockPos(c.getCompound(key))));
        }
        for (net.minecraft.nbt.Tag t : tag.getList("arrived", net.minecraft.nbt.Tag.TAG_INT_ARRAY)) {
            data.arrived.add(NbtUtils.loadUUID(t));
        }
        for (net.minecraft.nbt.Tag t : tag.getList("awakened", net.minecraft.nbt.Tag.TAG_INT_ARRAY)) {
            data.awakened.add(NbtUtils.loadUUID(t));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag f = new CompoundTag();
        fought.forEach((id, n) -> f.putInt(id.toString(), n));
        tag.put("fought", f);
        CompoundTag l = new CompoundTag();
        launched.forEach((id, t) -> l.putLong(id.toString(), t));
        tag.put("launched", l);
        CompoundTag c = new CompoundTag();
        camps.forEach((id, pos) -> c.put(id.toString(), NbtUtils.writeBlockPos(pos)));
        tag.put("camps", c);
        net.minecraft.nbt.ListTag a = new net.minecraft.nbt.ListTag();
        arrived.forEach(id -> a.add(NbtUtils.createUUID(id)));
        tag.put("arrived", a);
        net.minecraft.nbt.ListTag w = new net.minecraft.nbt.ListTag();
        awakened.forEach(id -> w.add(NbtUtils.createUUID(id)));
        tag.put("awakened", w);
        return tag;
    }

    private static java.util.Optional<UUID> uuid(String key) {
        try {
            return java.util.Optional.of(UUID.fromString(key));
        } catch (IllegalArgumentException e) {
            return java.util.Optional.empty();
        }
    }
}
