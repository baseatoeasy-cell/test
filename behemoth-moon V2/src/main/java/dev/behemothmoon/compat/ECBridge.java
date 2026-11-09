package dev.behemothmoon.compat;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Reads the Enhanced Celestials lunar forecast without a compile-time dependency.
 * <p>
 * Only EC's own public API is called (its class/method names are not obfuscated), checked against
 * Enhanced Celestials 5.0.3.x for 1.20.1:
 * {@code EnhancedCelestials.lunarForecastWorldData(Level)}, {@code data.save()} (forecast + pastEvents),
 * {@code data.getCurrentDay()}, {@code data.currentLunarEventHolder()}, {@code LunarEvent.getTextComponents().name()}.
 * Every call is guarded: if EC changes, the features degrade gracefully instead of crashing.
 */
public final class ECBridge {

    public static final ResourceLocation DEFAULT_EVENT = new ResourceLocation("enhancedcelestials", "default");
    private static final ResourceKey<Registry<Object>> LUNAR_EVENT_REGISTRY =
            ResourceKey.createRegistryKey(new ResourceLocation("enhancedcelestials", "lunar/event"));

    private static boolean initialised = false;
    private static boolean broken = false;
    private static Method dataGetter;

    private ECBridge() {
    }

    /** One scheduled (or past) lunar event. */
    public record LunarDay(ResourceLocation event, long day) {
    }

    /** A forecast entry as stored by Enhanced Celestials ("forced" = set by /ec setLunarEvent). */
    public record ForecastEntry(ResourceLocation event, long day, boolean forced) {
    }

    private static Method removeIf;
    private static Method addAt;
    private static Method scheduledDay;
    private static java.lang.reflect.Constructor<?> instanceConstructor;
    private static boolean writeBroken = false;

    private static synchronized boolean init() {
        if (initialised) {
            return !broken;
        }
        initialised = true;
        try {
            Class<?> ec = Class.forName("dev.corgitaco.enhancedcelestials.EnhancedCelestials");
            dataGetter = ec.getMethod("lunarForecastWorldData", Level.class);
        } catch (Throwable t) {
            fail("could not find Enhanced Celestials' forecast API", t);
        }
        return !broken;
    }

    private static void fail(String what, Throwable t) {
        if (!broken) {
            BehemothMoon.LOGGER.error("Behemoth Moon: {} - the Lunar Almanac/Hourglass will show less information.", what, t);
        }
        broken = true;
    }

    private static Optional<Object> data(Level level) {
        if (!init()) {
            return Optional.empty();
        }
        try {
            Object result = dataGetter.invoke(null, level);
            if (result instanceof Optional<?> optional) {
                return optional.map(o -> (Object) o);
            }
        } catch (Throwable t) {
            fail("reading the Enhanced Celestials forecast failed", t);
        }
        return Optional.empty();
    }

    public static boolean available(Level level) {
        return data(level).isPresent();
    }

    private static Object call(Object target, String method) throws ReflectiveOperationException {
        Method m = target.getClass().getMethod(method);
        return m.invoke(target);
    }

    /** EC's current day number (dayTime / day length). */
    public static long currentDay(Level level) {
        Optional<Object> data = data(level);
        if (data.isPresent()) {
            try {
                Object day = call(data.get(), "getCurrentDay");
                if (day instanceof Long l) {
                    return l;
                }
            } catch (Throwable t) {
                fail("reading the current lunar day failed", t);
            }
        }
        return Math.floorDiv(level.getDayTime(), 24000L);
    }

    /** The lunar event active right now (null = none / default moon / unknown). */
    @Nullable
    public static ResourceLocation currentEvent(Level level) {
        Optional<Object> data = data(level);
        if (data.isEmpty()) {
            return null;
        }
        try {
            Object holder = call(data.get(), "currentLunarEventHolder");
            if (holder instanceof Holder<?> h) {
                ResourceLocation id = h.unwrapKey().map(ResourceKey::location).orElse(null);
                return id == null || id.equals(DEFAULT_EVENT) ? null : id;
            }
        } catch (Throwable t) {
            fail("reading the current lunar event failed", t);
        }
        return null;
    }

    /** Raw upcoming entries with their "forced" flag, in Enhanced Celestials' order. */
    public static List<ForecastEntry> forecastEntries(Level level) {
        List<ForecastEntry> out = new ArrayList<>();
        Optional<Object> data = data(level);
        if (data.isEmpty()) {
            return out;
        }
        try {
            Object saved = call(data.get(), "save");
            if (saved instanceof CompoundTag tag && tag.contains("forecast", Tag.TAG_LIST)) {
                ListTag list = tag.getList("forecast", Tag.TAG_COMPOUND);
                for (int i = 0; i < list.size(); i++) {
                    CompoundTag entry = list.getCompound(i);
                    ResourceLocation id = ResourceLocation.tryParse(entry.getString("lunarEventKey"));
                    if (id != null) {
                        out.add(new ForecastEntry(id, entry.getLong("scheduledDay"), entry.getBoolean("forced")));
                    }
                }
            }
        } catch (Throwable t) {
            fail("reading the lunar forecast failed", t);
        }
        return out;
    }

    /** Length of Enhanced Celestials' planning window, in days (100 by default). */
    public static long yearLength(Level level) {
        Optional<Object> data = data(level);
        if (data.isPresent()) {
            try {
                Object settings = call(data.get(), "getDimensionSettings");
                Object length = call(settings, "yearLengthInDays");
                if (length instanceof Long l && l > 0) {
                    return l;
                }
            } catch (Throwable t) {
                BehemothMoon.LOGGER.debug("Behemoth Moon: could not read EC year length", t);
            }
        }
        return 100L;
    }

    /** Ids of every lunar event registered (datapacks included). */
    public static java.util.Set<ResourceLocation> registeredEvents(Level level) {
        return level.registryAccess().registry(LUNAR_EVENT_REGISTRY)
                .map(Registry::keySet)
                .map(keys -> (java.util.Set<ResourceLocation>) new java.util.HashSet<>(keys))
                .orElseGet(java.util.HashSet::new);
    }

    public static boolean canWrite() {
        return !writeBroken;
    }

    private static boolean initWrite(Object data) {
        if (writeBroken) {
            return false;
        }
        if (removeIf != null) {
            return true;
        }
        try {
            Class<?> instanceClass = Class.forName("dev.corgitaco.enhancedcelestials.lunarevent.LunarEventInstance");
            instanceConstructor = instanceClass.getConstructor(ResourceKey.class, long.class, boolean.class);
            scheduledDay = instanceClass.getMethod("scheduledDay");
            removeIf = data.getClass().getMethod("removeFromForecastIf", java.util.function.Predicate.class);
            addAt = data.getClass().getMethod("addEventToForecast", int.class, instanceClass);
            return true;
        } catch (Throwable t) {
            writeBroken = true;
            BehemothMoon.LOGGER.error("Behemoth Moon: cannot edit the Enhanced Celestials forecast - the moon cycle and the Lunar Seals are disabled.", t);
            return false;
        }
    }

    /**
     * Replaces every NON-forced forecast entry scheduled on or after {@code fromDay} by {@code entries}
     * (sorted by day). Entries before fromDay and forced ones are kept.
     */
    public static boolean rewriteForecast(Level level, long fromDay, List<LunarDay> entries) {
        Optional<Object> data = data(level);
        if (data.isEmpty() || !initWrite(data.get())) {
            return false;
        }
        try {
            java.util.Set<Long> keptDays = new java.util.TreeSet<>();
            for (ForecastEntry e : forecastEntries(level)) {
                if (e.day() < fromDay || e.forced()) {
                    keptDays.add(e.day());
                }
            }
            java.util.Set<Long> forcedDays = new java.util.HashSet<>();
            for (ForecastEntry e : forecastEntries(level)) {
                if (e.forced() && e.day() >= fromDay) {
                    forcedDays.add(e.day());
                }
            }
            java.util.function.Predicate<Object> remove = instance -> {
                try {
                    long day = (Long) scheduledDay.invoke(instance);
                    return day >= fromDay && !forcedDays.contains(day);
                } catch (ReflectiveOperationException e) {
                    return false;
                }
            };
            removeIf.invoke(data.get(), remove);

            List<Long> days = new ArrayList<>(keptDays); // sorted, mirrors the forecast order
            for (LunarDay entry : entries) {
                if (keptDays.contains(entry.day())) {
                    continue; // a forced or past entry already holds that night
                }
                int index = 0;
                while (index < days.size() && days.get(index) < entry.day()) {
                    index++;
                }
                Object key = ResourceKey.create(LUNAR_EVENT_REGISTRY, entry.event());
                Object instance = instanceConstructor.newInstance(key, entry.day(), false);
                addAt.invoke(data.get(), index, instance);
                days.add(index, entry.day());
            }
            return true;
        } catch (Throwable t) {
            writeBroken = true;
            BehemothMoon.LOGGER.error("Behemoth Moon: editing the Enhanced Celestials forecast failed - the moon cycle and the Lunar Seals are disabled.", t);
            return false;
        }
    }

    /** Upcoming events, soonest first. */
    public static List<LunarDay> forecast(Level level) {
        return readList(level, "forecast");
    }

    /** Past events of the last year, most recent first. */
    public static List<LunarDay> pastEvents(Level level) {
        return readList(level, "pastEvents");
    }

    private static List<LunarDay> readList(Level level, String key) {
        List<LunarDay> out = new ArrayList<>();
        Optional<Object> data = data(level);
        if (data.isEmpty()) {
            return out;
        }
        try {
            Object saved = call(data.get(), "save");
            if (!(saved instanceof CompoundTag tag) || !tag.contains(key, Tag.TAG_LIST)) {
                return out;
            }
            ListTag list = tag.getList(key, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag entry = list.getCompound(i);
                ResourceLocation id = ResourceLocation.tryParse(entry.getString("lunarEventKey"));
                if (id != null && !id.equals(DEFAULT_EVENT) && entry.contains("scheduledDay")) {
                    out.add(new LunarDay(id, entry.getLong("scheduledDay")));
                }
            }
        } catch (Throwable t) {
            fail("reading the lunar " + key + " failed", t);
        }
        return out;
    }

    /** The coloured display name of a lunar event, as Enhanced Celestials shows it. */
    public static Component eventName(Level level, ResourceLocation event) {
        try {
            Optional<Registry<Object>> registry = level.registryAccess().registry(LUNAR_EVENT_REGISTRY);
            if (registry.isPresent()) {
                Object lunarEvent = registry.get().get(event);
                if (lunarEvent != null) {
                    Object texts = call(lunarEvent, "getTextComponents");
                    Object name = call(texts, "name");
                    Object component = call(name, "getComponent");
                    if (component instanceof Component c) {
                        return c.copy();
                    }
                }
            }
        } catch (Throwable t) {
            BehemothMoon.LOGGER.debug("Behemoth Moon: no display name for lunar event {}", event, t);
        }
        return Component.literal(prettify(event.getPath()));
    }

    private static String prettify(String path) {
        return Arrays.stream(path.replace('/', '_').split("_"))
                .filter(s -> !s.isEmpty())
                .map(s -> s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1))
                .collect(Collectors.joining(" "));
    }
}
