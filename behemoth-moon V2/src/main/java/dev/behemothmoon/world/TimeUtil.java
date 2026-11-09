package dev.behemothmoon.world;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * Predicts when day and night switch, using the exact rule of Level#isDay (sky darkness below 4),
 * so the times shown by the Almanac and the Hourglass match what the game does.
 */
public final class TimeUtil {

    public static final long DAY_LENGTH = 24000L;
    private static final int STEP = 10;

    private TimeUtil() {
    }

    private static boolean predictedDay(Level level, long dayTime, float rain, float thunder) {
        double rainFactor = 1.0D - rain * 5.0F / 16.0D;
        double thunderFactor = 1.0D - thunder * 5.0F / 16.0D;
        float timeOfDay = level.dimensionType().timeOfDay(dayTime);
        double light = 0.5D + 2.0D * Mth.clamp(Mth.cos(timeOfDay * ((float) Math.PI * 2F)), -0.25D, 0.25D);
        int skyDarken = (int) ((1.0D - light * rainFactor * thunderFactor) * 11.0D);
        return skyDarken < 4;
    }

    /** Ticks until the sun is up (Level#isDay becomes true), with the current weather. 0 if already day. */
    public static long ticksUntilDay(Level level) {
        return ticksUntil(level, true);
    }

    /** Ticks until night falls (Level#isDay becomes false), with the current weather. 0 if already night. */
    public static long ticksUntilNight(Level level) {
        return ticksUntil(level, false);
    }

    private static long ticksUntil(Level level, boolean wantDay) {
        if (level.dimensionType().hasFixedTime()) {
            return 0;
        }
        float rain = level.getRainLevel(1.0F);
        float thunder = level.getThunderLevel(1.0F);
        long now = level.getDayTime();
        for (long t = 0; t <= DAY_LENGTH; t += STEP) {
            if (predictedDay(level, now + t, rain, thunder) == wantDay) {
                return t;
            }
        }
        return 0;
    }

    /** Ticks until the night of the given day starts (clear weather), counted from now. */
    public static long ticksUntilNightOfDay(Level level, long day) {
        long dayStart = day * DAY_LENGTH;
        for (long t = 0; t < DAY_LENGTH; t += STEP) {
            if (!predictedDay(level, dayStart + t, 0.0F, 0.0F) && t > DAY_LENGTH / 4) {
                return Math.max(0, dayStart + t - level.getDayTime());
            }
        }
        return Math.max(0, dayStart + 12541 - level.getDayTime());
    }

    /** "12 min 30 s" style duration, real time (20 ticks = 1 second). */
    public static Component duration(long ticks) {
        long seconds = Math.max(0, ticks / 20);
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        if (hours > 0) {
            return Component.translatable("behemothmoon.time.hours", hours, minutes);
        }
        if (minutes > 0) {
            return Component.translatable("behemothmoon.time.minutes", minutes, secs);
        }
        return Component.translatable("behemothmoon.time.seconds", secs);
    }
}
