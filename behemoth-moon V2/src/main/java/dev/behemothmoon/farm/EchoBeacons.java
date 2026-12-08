package dev.behemothmoon.farm;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** v2.20.0 - where the Balises d'écho stand, per level (the bell asks for the nearest ones without scanning the world). */
public final class EchoBeacons extends SavedData {

    private final Set<Long> beacons = new HashSet<>();

    public static EchoBeacons get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(EchoBeacons::load, EchoBeacons::new, "behemothmoon_echo_beacons");
    }

    static EchoBeacons load(CompoundTag tag) {
        EchoBeacons b = new EchoBeacons();
        for (long l : tag.getLongArray("Beacons")) {
            b.beacons.add(l);
        }
        return b;
    }

    void add(BlockPos p) {
        if (beacons.add(p.asLong())) {
            setDirty();
        }
    }

    void remove(BlockPos p) {
        if (beacons.remove(p.asLong())) {
            setDirty();
        }
    }

    /** The beacons within r blocks, nearest first. */
    public List<BlockPos> near(BlockPos at, double r) {
        List<BlockPos> out = new ArrayList<>();
        for (long l : beacons) {
            BlockPos p = BlockPos.of(l);
            if (p.distSqr(at) <= r * r) {
                out.add(p);
            }
        }
        out.sort((a, b) -> Double.compare(a.distSqr(at), b.distSqr(at)));
        return out;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.put("Beacons", new LongArrayTag(beacons.stream().mapToLong(Long::longValue).toArray()));
        return tag;
    }
}
