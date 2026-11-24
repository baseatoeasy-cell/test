package dev.thievestides.fort;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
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
        /** Level bought (1..10), level standing in the world (0 = still the fort of the earlier versions). */
        public int level = 1, builtLevel = 1;
        /** Turn of the plan (0..3, -1 = not chosen yet: an old fort, faced to the sea when it is rebuilt). */
        public int rot = -1;
        /** Plans the standing fort was built with (FortPlans.VERSION; 1 = the first plans of 3.1.0, rebuilt). */
        public int plans = FortPlans.VERSION;
        /** An old fort somebody visited: rebuilt to the new plan even without a commander. */
        public boolean renovate;
        /** Work under way (not saved: started again from the plans after a restart). */
        @Nullable public transient FortBuilder.Job job;
        public boolean fallen;
        public int repelled;
        public boolean raid;
        public long raidStart;
        @Nullable public UUID officer;
        /** The pirate chief holding a fallen fort (kill him to take it back). */
        @Nullable public UUID chief;
        public long officerLostAt;
        /** Rewards of raids repelled, waiting at the officer for each defender: reward tiers ("medium", "bonus2"...). */
        public final java.util.Map<UUID, List<String>> rewards = new java.util.HashMap<>();
        /** Endgame raids: how many are open to the commander (after the threat 10 raid), how many he won, the one under way. */
        public int bonusOpen, bonusWon, bonusActive;
        /** The ships of the raid under way, and the raiders still to come ashore (waves). Not saved. */
        public transient List<UUID> raidShips = new ArrayList<>();
        public transient int reserve;
        public transient long refillAt;
        public transient int officerAway;
        /** Upgrades bought at the war table (FortUpgrades), rank 0..2 each. */
        public int[] upgrades = new int[FortUpgrades.COUNT];

        public int upgrade(int kind) {
            return kind < upgrades.length ? upgrades[kind] : 0;
        }

        Fort(BlockPos base) {
            this.base = base.immutable();
        }

        public BlockPos center() {
            return base.above();
        }

        public net.minecraft.world.level.block.Rotation rotation() {
            return net.minecraft.world.level.block.Rotation.values()[Math.max(0, rot) & 3];
        }

        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.put("Base", NbtUtils.writeBlockPos(base));
            if (warden != null) t.putUUID("Warden", warden);
            t.putString("WardenName", wardenName);
            t.putInt("Threat", threat);
            t.putLong("NextRaid", nextRaid);
            t.putBoolean("Warned", warned);
            t.putInt("Level", level);
            t.putInt("Built", builtLevel);
            t.putInt("Rot", rot);
            t.putInt("Plans", plans);
            t.putBoolean("Renovate", renovate);
            t.putBoolean("Fallen", fallen);
            t.putInt("Repelled", repelled);
            t.putBoolean("Raid", raid);
            t.putLong("RaidStart", raidStart);
            if (officer != null) t.putUUID("Officer", officer);
            if (chief != null) t.putUUID("Chief", chief);
            t.putLong("OfficerLostAt", officerLostAt);
            t.putInt("BonusOpen", bonusOpen);
            t.putIntArray("Upgrades", upgrades);
            t.putInt("BonusWon", bonusWon);
            t.putInt("BonusActive", bonusActive);
            CompoundTag r = new CompoundTag();
            for (var e : rewards.entrySet()) {
                net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag();
                for (String s : e.getValue()) l.add(net.minecraft.nbt.StringTag.valueOf(s));
                r.put(e.getKey().toString(), l);
            }
            t.put("Rewards", r);
            return t;
        }

        static Fort load(CompoundTag t) {
            Fort f = new Fort(NbtUtils.readBlockPos(t.getCompound("Base")));
            f.warden = t.hasUUID("Warden") ? t.getUUID("Warden") : null;
            f.wardenName = t.getString("WardenName");
            f.threat = Math.max(1, t.getInt("Threat"));
            f.nextRaid = t.getLong("NextRaid");
            f.warned = t.getBoolean("Warned");
            if (t.contains("Level")) {
                f.level = Math.max(1, t.getInt("Level"));
                f.builtLevel = t.getInt("Built");
                f.rot = t.getInt("Rot");
                f.renovate = t.getBoolean("Renovate");
                f.plans = t.contains("Plans") ? t.getInt("Plans") : 1;
            } else {
                // a fort upgraded with the first system (battlements, guns, garrison): what was spent buys levels
                int[] w = {24, 48, 96}, c = {20, 40, 80}, g = {16, 32, 64};
                int spent = 0;
                for (int i = 0; i < Math.min(3, t.getInt("Walls")); i++) spent += w[i];
                for (int i = 0; i < Math.min(3, t.getInt("Cannons")); i++) spent += c[i];
                for (int i = 0; i < Math.min(3, t.getInt("Garrison")); i++) spent += g[i];
                f.level = 1;
                while (f.level < FortPlans.MAX && spent >= FortPlans.COST[f.level + 1]) spent -= FortPlans.COST[++f.level];
                f.builtLevel = 0;
                f.rot = -1;
            }
            f.fallen = t.getBoolean("Fallen");
            f.repelled = t.getInt("Repelled");
            f.raid = t.getBoolean("Raid");
            f.raidStart = t.getLong("RaidStart");
            f.officer = t.hasUUID("Officer") ? t.getUUID("Officer") : null;
            f.chief = t.hasUUID("Chief") ? t.getUUID("Chief") : null;
            f.officerLostAt = t.getLong("OfficerLostAt");
            f.bonusOpen = t.getInt("BonusOpen");
            int[] up = t.getIntArray("Upgrades");
            System.arraycopy(up, 0, f.upgrades, 0, Math.min(up.length, f.upgrades.length));
            f.bonusWon = t.getInt("BonusWon");
            f.bonusActive = t.getInt("BonusActive");
            CompoundTag r = t.getCompound("Rewards");
            for (String k : r.getAllKeys()) {
                List<String> l = new ArrayList<>();
                for (net.minecraft.nbt.Tag s : r.getList(k, net.minecraft.nbt.Tag.TAG_STRING)) l.add(s.getAsString());
                try {
                    f.rewards.put(UUID.fromString(k), l);
                } catch (IllegalArgumentException ignored) {
                }
            }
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
