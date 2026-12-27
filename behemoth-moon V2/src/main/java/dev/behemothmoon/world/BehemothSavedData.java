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
    /** This Happy Day is a Day of Glory (the moon of Vesh was broken in the night). */
    public boolean gloire = false;
    /** Day indices of past Behemoth Moons and Happy Days, most recent first. */
    public final List<Long> behemothHistory = new ArrayList<>();
    public final List<Long> happyHistory = new ArrayList<>();
    /** Moon cycle exceptions: night (day index) -> lunar event (summoned moons and the moons they pushed back). */
    public final java.util.TreeMap<Long, ResourceLocation> cycleOverrides = new java.util.TreeMap<>();
    /** Nights for which a Lunar Seal was used. */
    public final java.util.TreeSet<Long> summonedNights = new java.util.TreeSet<>();
    /** Moon serial of the Ravager + Stalkers wave, and the players who already got it this moon. */
    public long waveSerial = -1;
    /** Behemoth Moon monsters slain by each player during the moon with this serial. */
    public long killSerial = -1;
    public final java.util.Map<java.util.UUID, Integer> kills = new java.util.HashMap<>();
    /** Happy Day rewards, for the Happy Day that follows the moon with this serial. */
    public long rewardSerial = -1;
    public final java.util.Set<java.util.UUID> repaired = new java.util.HashSet<>();
    public final java.util.Set<java.util.UUID> moonVisited = new java.util.HashSet<>();
    public final java.util.Set<java.util.UUID> giftClaimed = new java.util.HashSet<>();
    public final java.util.Set<java.util.UUID> bookBought = new java.util.HashSet<>();
    /** The gift prepared for each player (generated the first time they talk to the Moon Merchant). */
    public final java.util.Map<java.util.UUID, List<net.minecraft.world.item.ItemStack>> gifts = new java.util.HashMap<>();
    /** Moon Merchant offers bought by each player: "uuid/index" -> uses. */
    public final java.util.Map<String, Integer> shopUses = new java.util.HashMap<>();
    /** Game time when the current Behemoth Moon rose (the waves count from it). */
    public long moonStartTick = 0;
    /** The Presences: the day / night they were last rolled for, whether they came, and where they stand. */
    public long dawnKey = Long.MIN_VALUE;
    public boolean dawnWatcher = false;
    public float dawnAzimuth = 0.0F;
    public long duskKey = Long.MIN_VALUE;
    public boolean duskWatcher = false;
    public float duskAzimuth = 0.0F;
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
        data.gloire = tag.getBoolean("gloire");
        data.waveSerial = tag.contains("waveSerial") ? tag.getLong("waveSerial") : -1;
        data.moonStartTick = tag.getLong("moonStartTick");
        if (tag.contains("dawnKey")) {
            data.dawnKey = tag.getLong("dawnKey");
            data.dawnWatcher = tag.getBoolean("dawnWatcher");
            data.dawnAzimuth = tag.getFloat("dawnAzimuth");
        }
        if (tag.contains("duskKey")) {
            data.duskKey = tag.getLong("duskKey");
            data.duskWatcher = tag.getBoolean("duskWatcher");
            data.duskAzimuth = tag.getFloat("duskAzimuth");
        }
        data.killSerial = tag.contains("killSerial") ? tag.getLong("killSerial") : -1;
        CompoundTag killsTag = tag.getCompound("kills");
        for (String key : killsTag.getAllKeys()) {
            try {
                data.kills.put(java.util.UUID.fromString(key), killsTag.getInt(key));
            } catch (IllegalArgumentException ignored) {
            }
        }
        data.rewardSerial = tag.contains("rewardSerial") ? tag.getLong("rewardSerial") : -1;
        readUuids(tag, "repaired", data.repaired);
        readUuids(tag, "moonVisited", data.moonVisited);
        readUuids(tag, "giftClaimed", data.giftClaimed);
        readUuids(tag, "bookBought", data.bookBought);
        CompoundTag giftsTag = tag.getCompound("gifts");
        for (String key : giftsTag.getAllKeys()) {
            try {
                List<net.minecraft.world.item.ItemStack> items = new ArrayList<>();
                for (Tag t : giftsTag.getList(key, Tag.TAG_COMPOUND)) {
                    net.minecraft.world.item.ItemStack stack = net.minecraft.world.item.ItemStack.of((CompoundTag) t);
                    if (!stack.isEmpty()) {
                        items.add(stack);
                    }
                }
                data.gifts.put(java.util.UUID.fromString(key), items);
            } catch (IllegalArgumentException ignored) {
            }
        }
        CompoundTag usesTag = tag.getCompound("shopUses");
        for (String key : usesTag.getAllKeys()) {
            data.shopUses.put(key, usesTag.getInt(key));
        }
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
        tag.putBoolean("gloire", gloire);
        tag.putLong("waveSerial", waveSerial);
        tag.putLong("moonStartTick", moonStartTick);
        tag.putLong("dawnKey", dawnKey);
        tag.putBoolean("dawnWatcher", dawnWatcher);
        tag.putFloat("dawnAzimuth", dawnAzimuth);
        tag.putLong("duskKey", duskKey);
        tag.putBoolean("duskWatcher", duskWatcher);
        tag.putFloat("duskAzimuth", duskAzimuth);
        tag.putLong("killSerial", killSerial);
        CompoundTag killsTag = new CompoundTag();
        kills.forEach((id, n) -> killsTag.putInt(id.toString(), n));
        tag.put("kills", killsTag);
        tag.putLong("rewardSerial", rewardSerial);
        writeUuids(tag, "repaired", repaired);
        writeUuids(tag, "moonVisited", moonVisited);
        writeUuids(tag, "giftClaimed", giftClaimed);
        writeUuids(tag, "bookBought", bookBought);
        CompoundTag giftsTag = new CompoundTag();
        gifts.forEach((id, items) -> {
            ListTag list = new ListTag();
            items.forEach(stack -> list.add(stack.save(new CompoundTag())));
            giftsTag.put(id.toString(), list);
        });
        tag.put("gifts", giftsTag);
        CompoundTag usesTag = new CompoundTag();
        shopUses.forEach(usesTag::putInt);
        tag.put("shopUses", usesTag);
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

    /** Starts a new set of Happy Day rewards (new Happy Day, or the test command). */
    public void resetRewards(long serial) {
        rewardSerial = serial;
        repaired.clear();
        moonVisited.clear();
        giftClaimed.clear();
        bookBought.clear();
        gifts.clear();
        shopUses.clear();
        setDirty();
    }

    public int killsOf(java.util.UUID player) {
        return killSerial == moonSerial ? kills.getOrDefault(player, 0) : 0;
    }

    private static void readUuids(CompoundTag tag, String key, java.util.Set<java.util.UUID> into) {
        for (Tag t : tag.getList(key, Tag.TAG_INT_ARRAY)) {
            into.add(net.minecraft.nbt.NbtUtils.loadUUID(t));
        }
    }

    private static void writeUuids(CompoundTag tag, String key, java.util.Set<java.util.UUID> from) {
        ListTag list = new ListTag();
        from.forEach(id -> list.add(net.minecraft.nbt.NbtUtils.createUUID(id)));
        tag.put(key, list);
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
