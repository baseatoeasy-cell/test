package dev.behemothmoon.world;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Per-world memory (stored with the Overworld): last Behemoth night, Happy Day bookkeeping. */
public class BehemothSavedData extends SavedData {

    private static final String NAME = "behemothmoon_state";

    /** Day index (dayTime / 24000) of the last night a Behemoth Moon was seen. */
    public long lastBehemothDay = Long.MIN_VALUE;
    /** Day index for which the Happy Day roll was already made (to roll only once). */
    public long happyRolledDay = Long.MIN_VALUE;
    /** Day index of the current/last Happy Day. */
    public long happyDay = Long.MIN_VALUE;
    /** Day index whose Happy Day end was already announced. */
    public long happyEndAnnouncedDay = Long.MIN_VALUE;
    /** Day index of the last dawn sweep that removed the Behemoth mobs. */
    public long lastSweepDay = Long.MIN_VALUE;

    public static BehemothSavedData get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(BehemothSavedData::load, BehemothSavedData::new, NAME);
    }

    public static BehemothSavedData load(CompoundTag tag) {
        BehemothSavedData data = new BehemothSavedData();
        data.lastBehemothDay = readLong(tag, "lastBehemothDay");
        data.happyRolledDay = readLong(tag, "happyRolledDay");
        data.happyDay = readLong(tag, "happyDay");
        data.happyEndAnnouncedDay = readLong(tag, "happyEndAnnouncedDay");
        data.lastSweepDay = readLong(tag, "lastSweepDay");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLong("lastBehemothDay", lastBehemothDay);
        tag.putLong("happyRolledDay", happyRolledDay);
        tag.putLong("happyDay", happyDay);
        tag.putLong("happyEndAnnouncedDay", happyEndAnnouncedDay);
        tag.putLong("lastSweepDay", lastSweepDay);
        return tag;
    }

    private static long readLong(CompoundTag tag, String key) {
        return tag.contains(key) ? tag.getLong(key) : Long.MIN_VALUE;
    }
}
