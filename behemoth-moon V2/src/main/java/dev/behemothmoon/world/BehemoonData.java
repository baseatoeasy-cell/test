package dev.behemothmoon.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Behemoon's travels (v2.8.0), saved with the Overworld: where the arrival altar stands on the moon, and, for each
 * player, the altar they came from (dimension and position), to bring them back there.
 */
public class BehemoonData extends SavedData {

    private static final String NAME = "behemothmoon_behemoon";

    @Nullable
    public BlockPos arrival;
    /** 2: the arrival altar was checked to stand in the heart of the Vale (v2.11.0). */
    public int arrivalVersion;
    /** Which way the traveller faces when the light sets them down: the most open view over the Vale (NaN: not yet known). */
    public float arrivalYaw = Float.NaN;
    public final Map<UUID, Origin> origins = new HashMap<>();

    /** The altar a player left from. */
    public record Origin(String dimension, BlockPos altar) {
    }

    public static BehemoonData get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(BehemoonData::load, BehemoonData::new, NAME);
    }

    public static BehemoonData load(CompoundTag tag) {
        BehemoonData data = new BehemoonData();
        if (tag.contains("Arrival")) {
            data.arrival = NbtUtils.readBlockPos(tag.getCompound("Arrival"));
        }
        data.arrivalVersion = tag.getInt("ArrivalVersion");
        data.arrivalYaw = tag.contains("ArrivalYaw") ? tag.getFloat("ArrivalYaw") : Float.NaN;
        CompoundTag origins = tag.getCompound("Origins");
        for (String key : origins.getAllKeys()) {
            try {
                CompoundTag o = origins.getCompound(key);
                data.origins.put(UUID.fromString(key), new Origin(o.getString("Dimension"), NbtUtils.readBlockPos(o.getCompound("Altar"))));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (arrival != null) {
            tag.put("Arrival", NbtUtils.writeBlockPos(arrival));
        }
        tag.putInt("ArrivalVersion", arrivalVersion);
        if (!Float.isNaN(arrivalYaw)) {
            tag.putFloat("ArrivalYaw", arrivalYaw);
        }
        CompoundTag origins = new CompoundTag();
        this.origins.forEach((id, o) -> {
            CompoundTag t = new CompoundTag();
            t.putString("Dimension", o.dimension());
            t.put("Altar", NbtUtils.writeBlockPos(o.altar()));
            origins.put(id.toString(), t);
        });
        tag.put("Origins", origins);
        return tag;
    }
}
