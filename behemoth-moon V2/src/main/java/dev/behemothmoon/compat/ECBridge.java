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
