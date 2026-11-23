package dev.thievestides.fort;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The Navy forts a player has dealt with: who defends them, their upgrades, the next raid, whether they fell. */
public class FortData extends SavedData {
    private static final String NAME = "thieves_tides_forts";
    private final Map<Long, Fort> forts = new HashMap<>();

    public static final class Fort {
        public final BlockPos base;
        @Nullable public UUID warden;
        public String wardenName = "";
        public int threat = 1;
        public long nextRaid;
        public boolean warned;
        public int walls, cannons, garrison;
        public boolean fallen;
        public int repelled;
        public boolean raid;
        public long raidStart;
        @Nullable public UUID officer;
        public long officerLostAt;

        Fort(BlockPos base) {
            this.base = base.immutable();
        }

        public BlockPos center() {
            return base.above();
        }

        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.put("Base", NbtUtils.writeBlockPos(base));
            if (warden != null) t.putUUID("Warden", warden);
            t.putString("WardenName", wardenName);
            t.putInt("Threat", threat);
            t.putLong("NextRaid", nextRaid);
            t.putBoolean("Warned", warned);
            t.putInt("Walls", walls);
            t.putInt("Cannons", cannons);
            t.putInt("Garrison", garrison);
            t.putBoolean("Fallen", fallen);
            t.putInt("Repelled", repelled);
            t.putBoolean("Raid", raid);
            t.putLong("RaidStart", raidStart);
            if (officer != null) t.putUUID("Officer", officer);
            t.putLong("OfficerLostAt", officerLostAt);
            return t;
        }

        static Fort load(CompoundTag t) {
            Fort f = new Fort(NbtUtils.readBlockPos(t.getCompound("Base")));
            f.warden = t.hasUUID("Warden") ? t.getUUID("Warden") : null;
            f.wardenName = t.getString("WardenName");
            f.threat = Math.max(1, t.getInt("Threat"));
            f.nextRaid = t.getLong("NextRaid");
            f.warned = t.getBoolean("Warned");
            f.walls = t.getInt("Walls");
            f.cannons = t.getInt("Cannons");
            f.garrison = t.getInt("Garrison");
            f.fallen = t.getBoolean("Fallen");
            f.repelled = t.getInt("Repelled");
            f.raid = t.getBoolean("Raid");
            f.raidStart = t.getLong("RaidStart");
            f.officer = t.hasUUID("Officer") ? t.getUUID("Officer") : null;
            f.officerLostAt = t.getLong("OfficerLostAt");
            return f;
        }
    }

    public static FortData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FortData::load, FortData::new, NAME);
    }

    public static FortData load(CompoundTag tag) {
        FortData data = new FortData();
        for (Tag t : tag.getList("Forts", Tag.TAG_COMPOUND)) {
            Fort f = Fort.load((CompoundTag) t);
            data.forts.put(f.base.asLong(), f);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Fort f : forts.values()) list.add(f.save());
        tag.put("Forts", list);
        return tag;
    }

    @Nullable
    public Fort get(BlockPos base) {
        return forts.get(base.asLong());
    }

    public Fort getOrCreate(BlockPos base) {
        return forts.computeIfAbsent(base.asLong(), k -> {
            setDirty();
            return new Fort(base);
        });
    }

    @Nullable
    public Fort byWarden(UUID player) {
        for (Fort f : forts.values()) if (player.equals(f.warden)) return f;
        return null;
    }

    public Collection<Fort> all() {
        return forts.values();
    }
}
