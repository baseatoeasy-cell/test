package dev.behemothmoon.cinema;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** v2.38.0 - who has seen the film of the arrival, and the places of this world it was found to be shot in (saved with the Overworld). */
public final class CinemaData extends SavedData {

    /** To be raised when the shots themselves change: the places are then looked for again. */
    static final int VERSION = 1;

    public final Set<UUID> seen = new HashSet<>();
    /** The film was cut short (they left the game): their advancements are still owed. */
    public final Set<UUID> owed = new HashSet<>();
    /** Place -> centre chunk ("cx", "cz"), "plans", or "none" when this world has nothing fitting. */
    public final Map<String, CompoundTag> places = new HashMap<>();

    public static CinemaData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(CinemaData::load, CinemaData::new, "behemothmoon_cinema");
    }

    private static CinemaData load(CompoundTag t) {
        CinemaData d = new CinemaData();
        t.getList("Seen", Tag.TAG_INT_ARRAY).forEach(x -> d.seen.add(NbtUtils.loadUUID(x)));
        t.getList("Owed", Tag.TAG_INT_ARRAY).forEach(x -> d.owed.add(NbtUtils.loadUUID(x)));
        if (t.getInt("Version") == VERSION) {
            CompoundTag p = t.getCompound("Places");
            p.getAllKeys().forEach(k -> d.places.put(k, p.getCompound(k)));
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        t.putInt("Version", VERSION);
        ListTag s = new ListTag(), o = new ListTag();
        seen.forEach(u -> s.add(NbtUtils.createUUID(u)));
        owed.forEach(u -> o.add(NbtUtils.createUUID(u)));
        t.put("Seen", s);
        t.put("Owed", o);
        CompoundTag p = new CompoundTag();
        places.forEach(p::put);
        t.put("Places", p);
        return t;
    }
}
