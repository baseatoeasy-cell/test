package dev.behemothmoon.world;

import dev.behemothmoon.compat.ECBridge;
import dev.behemothmoon.config.BMConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * The moon cycle: keeps the Enhanced Celestials forecast in line with Behemoth Moon's rules.
 * <ul>
 *     <li>Regular cycle: one special moon every N nights, its kind drawn with the configured weights
 *     (deterministic per world seed and night, so the forecast is stable).</li>
 *     <li>Overrides: nights changed by a Lunar Seal (the summoned moon, and the moons pushed back one night).</li>
 * </ul>
 * Entries forced with /ec setLunarEvent are never touched.
 */
public final class MoonScheduler {

    private MoonScheduler() {
    }

    public enum SummonResult {
        OK, NIGHT, ALREADY_SUMMONED, SAME_MOON, UNAVAILABLE
    }

    // ------------------------------------------------------------------ the regular cycle

    /** Pseudo-event of the weights list: the roll gives no special moon. */
    public static final ResourceLocation ORDINARY = new ResourceLocation("behemothmoon", "ordinary_night");

    /** Configured weights restricted to lunar events that really exist (plus the ordinary night). */
    public static List<BMConfig.WeightEntry> validWeights(ServerLevel level) {
        Set<ResourceLocation> registered = ECBridge.registeredEvents(level);
        List<BMConfig.WeightEntry> out = new ArrayList<>();
        boolean anyMoon = false;
        for (BMConfig.WeightEntry entry : BMConfig.cycleWeights()) {
            if (entry.id().equals(ORDINARY)) {
                out.add(entry);
            } else if (registered.contains(entry.id()) && !entry.id().equals(ECBridge.DEFAULT_EVENT)) {
                out.add(entry);
                anyMoon = true;
            }
        }
        return anyMoon ? out : new ArrayList<>();
    }

    public static boolean cycleActive(ServerLevel level) {
        return BMConfig.getB(BMConfig.CYCLE_ENABLED) && !validWeights(level).isEmpty();
    }

    public static int interval() {
        return Math.max(1, BMConfig.getI(BMConfig.CYCLE_INTERVAL));
    }

    /** Chance per night (0-1) of each moon in the regular cycle. Empty if the cycle is off. */
    public static Map<ResourceLocation, Double> chancesPerNight(ServerLevel level) {
        Map<ResourceLocation, Double> out = new HashMap<>();
        if (!cycleActive(level)) {
            return out;
        }
        List<BMConfig.WeightEntry> weights = validWeights(level);
        double total = weights.stream().mapToInt(BMConfig.WeightEntry::weight).sum();
        for (BMConfig.WeightEntry entry : weights) {
            if (!entry.id().equals(ORDINARY)) {
                out.merge(entry.id(), entry.weight() / total / interval(), Double::sum);
            }
        }
        double vesh = dev.behemothmoon.vesh.LuneVesh.chance(level);
        out.replaceAll((id, c) -> c * (1 - vesh));
        out.put(dev.behemothmoon.vesh.LuneVesh.ID, vesh);
        return out;
    }

    @Nullable
    private static ResourceLocation regular(ServerLevel level, long day, List<BMConfig.WeightEntry> weights, int interval) {
        if (weights.isEmpty()) {
            return null;
        }
        long seed = level.getSeed();
        if (Math.floorMod(day + Math.floorMod(seed, interval), interval) != 0) {
            return null;
        }
        Random random = new Random(seed * 31L + day * 0x9E3779B97F4A7C15L);
        int total = 0;
        for (BMConfig.WeightEntry entry : weights) {
            total += entry.weight();
        }
        int roll = random.nextInt(total);
        for (BMConfig.WeightEntry entry : weights) {
            roll -= entry.weight();
            if (roll < 0) {
                return entry.id().equals(ORDINARY) ? null : entry.id();
            }
        }
        return null;
    }

    /** Snapshot of everything needed to know what is planned for a night. */
    private record Plan(BehemothSavedData data, boolean cycle, List<BMConfig.WeightEntry> weights, int interval,
                        Map<Long, ResourceLocation> ecEntries, Set<Long> forcedDays, Map<Long, ResourceLocation> forcedEntries) {

        @Nullable
        ResourceLocation at(ServerLevel level, long day) {
            if (forcedEntries.containsKey(day)) {
                return forcedEntries.get(day);
            }
            if (data.cycleOverrides.containsKey(day)) {
                return data.cycleOverrides.get(day);
            }
            if (cycle && dev.behemothmoon.vesh.LuneVesh.tiree(level, day)) {
                return dev.behemothmoon.vesh.LuneVesh.ID; // (its own draw, before the others': the rarest)
            }
            return cycle ? regular(level, day, weights, interval) : ecEntries.get(day);
        }
    }

    private static Plan plan(ServerLevel level) {
        BehemothSavedData data = BehemothSavedData.get(level);
        List<BMConfig.WeightEntry> weights = validWeights(level);
        boolean cycle = BMConfig.getB(BMConfig.CYCLE_ENABLED) && !weights.isEmpty();
        Map<Long, ResourceLocation> ecEntries = new HashMap<>();
        Map<Long, ResourceLocation> forced = new HashMap<>();
        for (ECBridge.ForecastEntry entry : ECBridge.forecastEntries(level)) {
            if (entry.forced()) {
                forced.put(entry.day(), entry.event());
            } else {
                ecEntries.put(entry.day(), entry.event());
            }
        }
        return new Plan(data, cycle, weights, interval(), ecEntries, new HashSet<>(forced.keySet()), forced);
    }

    /** What the next nights hold, as Behemoth Moon plans them (used by the almanac). */
    @Nullable
    public static ResourceLocation plannedFor(ServerLevel level, long day) {
        return plan(level).at(level, day);
    }

    public static boolean isSummoned(ServerLevel level, long day) {
        return BehemothSavedData.get(level).summonedNights.contains(day);
    }

    /** Tonight's moon can still be changed: it is day and the evening has not come yet. */
    private static boolean tonightEditable(ServerLevel level) {
        return level.isDay() && Math.floorMod(level.getDayTime(), TimeUtil.DAY_LENGTH) < 12000L;
    }

    // ------------------------------------------------------------------ keeping EC's forecast in line

    public static void tick(ServerLevel overworld) {
        if (!ECBridge.available(overworld) || !ECBridge.canWrite()) {
            return;
        }
        long currentDay = ECBridge.currentDay(overworld);
        BehemothSavedData data = BehemothSavedData.get(overworld);
        if (data.cycleOverrides.headMap(currentDay - 1).size() > 0 || data.summonedNights.headSet(currentDay - 40).size() > 0) {
            data.cycleOverrides.headMap(currentDay - 1).clear();
            data.summonedNights.headSet(currentDay - 40).clear();
            data.setDirty();
        }
        Plan plan = plan(overworld);
        if (!plan.cycle && data.cycleOverrides.tailMap(currentDay).isEmpty()) {
            return; // Enhanced Celestials plans on its own, nothing to impose
        }
        apply(overworld, plan, tonightEditable(overworld) ? currentDay : currentDay + 1, currentDay + ECBridge.yearLength(overworld));
    }

    private static void apply(ServerLevel level, Plan plan, long from, long to) {
        List<ECBridge.LunarDay> desired = new ArrayList<>();
        for (long day = from; day <= to; day++) {
            if (plan.forcedDays.contains(day)) {
                continue;
            }
            ResourceLocation id = plan.at(level, day);
            if (id != null) {
                desired.add(new ECBridge.LunarDay(id, day));
            }
        }
        List<ECBridge.LunarDay> existing = new ArrayList<>();
        for (ECBridge.ForecastEntry entry : ECBridge.forecastEntries(level)) {
            if (!entry.forced() && entry.day() >= from) {
                existing.add(new ECBridge.LunarDay(entry.event(), entry.day()));
            }
        }
        if (!existing.equals(desired)) {
            ECBridge.rewriteForecast(level, from, desired);
        }
    }

    // ------------------------------------------------------------------ Lunar Seals

    /** Night (day index) a seal used now would affect. */
    public static long targetNight(ServerLevel overworld) {
        long currentDay = ECBridge.currentDay(overworld);
        return Math.floorMod(overworld.getDayTime(), TimeUtil.DAY_LENGTH) < 12000L ? currentDay : currentDay + 1;
    }

    public static SummonResult summon(ServerLevel overworld, ResourceLocation event) {
        if (!ECBridge.available(overworld) || !ECBridge.canWrite() || !ECBridge.registeredEvents(overworld).contains(event)) {
            return SummonResult.UNAVAILABLE;
        }
        if (!overworld.isDay()) {
            return SummonResult.NIGHT;
        }
        long night = targetNight(overworld);
        if (BehemothSavedData.get(overworld).summonedNights.contains(night)) {
            return SummonResult.ALREADY_SUMMONED;
        }
        return placer(overworld, event, night);
    }

    /** The next night that no seal has taken is this moon's, by day or by night (the first moon of Vesh). */
    public static boolean imposer(ServerLevel overworld, ResourceLocation event) {
        if (!ECBridge.available(overworld) || !ECBridge.canWrite() || !ECBridge.registeredEvents(overworld).contains(event)) {
            return false;
        }
        long night = targetNight(overworld);
        while (BehemothSavedData.get(overworld).summonedNights.contains(night)) {
            night++;
        }
        SummonResult r = placer(overworld, event, night);
        return r == SummonResult.OK || r == SummonResult.SAME_MOON;
    }

    private static SummonResult placer(ServerLevel overworld, ResourceLocation event, long night) {
        BehemothSavedData data = BehemothSavedData.get(overworld);
        Plan plan = plan(overworld);
        ResourceLocation planned = plan.at(overworld, night);
        if (event.equals(planned)) {
            return SummonResult.SAME_MOON;
        }

        // The summoned moon takes the night; what was planned moves back one night (and so on).
        Map<Long, ResourceLocation> before = new HashMap<>();
        for (long day = night + 1; day <= night + 31; day++) {
            before.put(day, plan.at(overworld, day));
        }
        data.cycleOverrides.put(night, event);
        data.summonedNights.add(night);
        ResourceLocation carry = planned;
        long day = night + 1;
        while (carry != null && day <= night + 30) {
            ResourceLocation next = before.get(day);
            data.cycleOverrides.put(day, carry);
            carry = next;
            day++;
        }
        data.setDirty();

        long currentDay = ECBridge.currentDay(overworld);
        apply(overworld, plan(overworld), night, currentDay + ECBridge.yearLength(overworld));
        return SummonResult.OK;
    }
}
