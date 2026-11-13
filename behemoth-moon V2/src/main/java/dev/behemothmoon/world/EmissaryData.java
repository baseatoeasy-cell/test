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
    /** Day time (Overworld clock) at which their visitors go back to Behemoon: the dusk of the day they came. */
    public final Map<UUID, Long> leaves = new HashMap<>();
    /** Players whose visitors went back to Behemoon. */
    public final Set<UUID> departed = new HashSet<>();
    /** Players who received the Emissary's gifts (from his hands, or left for them when he went away). */
    public final Set<UUID> gifted = new HashSet<>();
    /** Players to whom the Emissary left his gifts while they were away: given when they come back. */
    public final Set<UUID> owed = new HashSet<>();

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
        CompoundTag v = tag.getCompound("leaves");
        for (String key : v.getAllKeys()) {
            uuid(key).ifPresent(id -> data.leaves.put(id, v.getLong(key)));
        }
        readSet(tag, "awakened", data.awakened);
        readSet(tag, "departed", data.departed);
        readSet(tag, "gifted", data.gifted);
        readSet(tag, "owed", data.owed);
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
        CompoundTag v = new CompoundTag();
        leaves.forEach((id, t) -> v.putLong(id.toString(), t));
        tag.put("leaves", v);
        writeSet(tag, "awakened", awakened);
        writeSet(tag, "departed", departed);
        writeSet(tag, "gifted", gifted);
        writeSet(tag, "owed", owed);
        return tag;
    }

    private static void readSet(CompoundTag tag, String name, Set<UUID> into) {
        for (net.minecraft.nbt.Tag t : tag.getList(name, net.minecraft.nbt.Tag.TAG_INT_ARRAY)) {
            into.add(NbtUtils.loadUUID(t));
        }
    }

    private static void writeSet(CompoundTag tag, String name, Set<UUID> from) {
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        from.forEach(id -> list.add(NbtUtils.createUUID(id)));
        tag.put(name, list);
    }

    private static java.util.Optional<UUID> uuid(String key) {
        try {
            return java.util.Optional.of(UUID.fromString(key));
        } catch (IllegalArgumentException e) {
            return java.util.Optional.empty();
        }
    }
}
