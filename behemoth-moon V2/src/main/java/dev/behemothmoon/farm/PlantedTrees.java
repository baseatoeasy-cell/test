package dev.behemothmoon.farm;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Set;

/** v2.20.0 - the trees grown from a sapling (their foot), per level: the Pollen de jade makes those flower. */
public final class PlantedTrees extends SavedData {

    private final Set<Long> feet = new HashSet<>();

    public static PlantedTrees get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(PlantedTrees::load, PlantedTrees::new, "behemothmoon_planted_trees");
    }

    static PlantedTrees load(CompoundTag tag) {
        PlantedTrees t = new PlantedTrees();
        for (long l : tag.getLongArray("Feet")) {
            t.feet.add(l);
        }
        return t;
    }

    public void add(BlockPos foot) {
        if (feet.add(foot.asLong())) {
            setDirty();
        }
    }

    public boolean has(BlockPos foot) {
        return feet.contains(foot.asLong());
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.put("Feet", new LongArrayTag(feet.stream().mapToLong(Long::longValue).toArray()));
        return tag;
    }
}
