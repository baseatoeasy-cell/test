package dev.behemothmoon.world;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;

/**
 * Per-world state (stored with the Overworld). It records transitions ("the moon just ended") instead of
 * day numbers, so /time set, sleeping or skipped nights cannot desynchronise the Happy Day.
 */
public class BehemothSavedData extends SavedData {

    private static final String NAME = "behemothmoon_state";
    private static final int HISTORY_SIZE = 20;

    /** Is a Behemoth Moon up right now? */
    public boolean behemothActive = false;
    /** Increments with every new Behemoth Moon; mobs are tagged with it. */
    public long moonSerial = 0;
    /** Day index of the last Behemoth night (to merge a moon interrupted by rain into one). */
    public long lastBehemothDay = Long.MIN_VALUE;
    /** A Happy Day is owed and will start as soon as it is day. */
    public boolean happyPending = false;
    /** A Happy Day is running right now. */
    public boolean happyActive = false;
    /** Day indices of past Behemoth Moons and Happy Days, most recent first. */
    public final List<Long> behemothHistory = new ArrayList<>();
    public final List<Long> happyHistory = new ArrayList<>();
    /** Moon cycle exceptions: night (day index) -> lunar event (summoned moons and the moons they pushed back). */
    public final java.util.TreeMap<Long, ResourceLocation> cycleOverrides = new java.util.TreeMap<>();
    /** Nights for which a Lunar Seal was used. */
    public final java.util.TreeSet<Long> summonedNights = new java.util.TreeSet<>();
    /** Moon serial of the Ravager + Stalkers wave, and the players who already got it this moon. */
    public long waveSerial = -1;
    /** Game time when the current Behemoth Moon rose (the waves count from it). */
    public long moonStartTick = 0;
    public final java.util.Set<java.util.UUID> waveDone = new java.util.HashSet<>();

    public static BehemothSavedData get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(BehemothSavedData::load, BehemothSavedData::new, NAME);
    }

    public static BehemothSavedData load(CompoundTag tag) {
        BehemothSavedData data = new BehemothSavedData();
        data.behemothActive = tag.getBoolean("behemothActive");
        data.moonSerial = tag.getLong("moonSerial");
        data.lastBehemothDay = tag.contains("lastBehemothDay") ? tag.getLong("lastBehemothDay") : Long.MIN_VALUE;
        data.happyPending = tag.getBoolean("happyPending");
        data.happyActive = tag.getBoolean("happyActive");
        data.waveSerial = tag.contains("waveSerial") ? tag.getLong("waveSerial") : -1;
        data.moonStartTick = tag.getLong("moonStartTick");
        for (net.minecraft.nbt.Tag t : tag.getList("waveDone", net.minecraft.nbt.Tag.TAG_INT_ARRAY)) {
            data.waveDone.add(net.minecraft.nbt.NbtUtils.loadUUID(t));
        }
        readHistory(tag, "behemothHistory", data.behemothHistory);
        readHistory(tag, "happyHistory", data.happyHistory);
        CompoundTag overrides = tag.getCompound("cycleOverrides");
        for (String key : overrides.getAllKeys()) {
            try {
                ResourceLocation id = ResourceLocation.tryParse(overrides.getString(key));
                if (id != null) {
                    data.cycleOverrides.put(Long.parseLong(key), id);
                }
            } catch (NumberFormatException ignored) {
            }
        }
        List<Long> summoned = new ArrayList<>();
        readHistory(tag, "summonedNights", summoned);
        data.summonedNights.addAll(summoned);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("behemothActive", behemothActive);
        tag.putLong("moonSerial", moonSerial);
        tag.putLong("lastBehemothDay", lastBehemothDay);
        tag.putBoolean("happyPending", happyPending);
        tag.putBoolean("happyActive", happyActive);
        tag.putLong("waveSerial", waveSerial);
        tag.putLong("moonStartTick", moonStartTick);
        net.minecraft.nbt.ListTag done = new net.minecraft.nbt.ListTag();
        waveDone.forEach(id -> done.add(net.minecraft.nbt.NbtUtils.createUUID(id)));
        tag.put("waveDone", done);
        writeHistory(tag, "behemothHistory", behemothHistory);
        writeHistory(tag, "happyHistory", happyHistory);
        CompoundTag overrides = new CompoundTag();
        cycleOverrides.forEach((day, id) -> overrides.putString(Long.toString(day), id.toString()));
        tag.put("cycleOverrides", overrides);
        writeHistory(tag, "summonedNights", new ArrayList<>(summonedNights));
        return tag;
    }

    public void remember(List<Long> history, long day) {
        if (history.isEmpty() || history.get(0) != day) {
            history.add(0, day);
            while (history.size() > HISTORY_SIZE) {
                history.remove(history.size() - 1);
            }
        }
        setDirty();
    }

    private static void readHistory(CompoundTag tag, String key, List<Long> into) {
        ListTag list = tag.getList(key, Tag.TAG_LONG);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i) instanceof LongTag longTag) {
                into.add(longTag.getAsLong());
            }
        }
    }

    private static void writeHistory(CompoundTag tag, String key, List<Long> from) {
        ListTag list = new ListTag();
        for (Long day : from) {
            list.add(LongTag.valueOf(day));
        }
        tag.put(key, list);
    }
}
