package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.compat.ECBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Builds the texts of the Lunar Almanac and the Lunar Hourglass (server side). */
public final class LunarReport {

    private static final int MAX_UPCOMING = 40;
    private static final int MAX_PAST = 20;
    private static final int HAPPY_COLOR = 0xD4A017;

    private LunarReport() {
    }

    /** One block of almanac text; pageBreak = start a new page before it. */
    public record Block(Component text, boolean pageBreak) {
    }

    // ------------------------------------------------------------------ shared status

    private static Component behemothName(ServerLevel level) {
        return ECBridge.eventName(level, BehemothMoon.LUNAR_EVENT_ID);
    }

    @Nullable
    private static ECBridge.LunarDay tonight(ServerLevel level, long currentDay) {
        for (ECBridge.LunarDay entry : ECBridge.forecast(level)) {
            if (entry.day() == currentDay) {
                return entry;
            }
        }
        return null;
    }

    @Nullable
    private static ECBridge.LunarDay nextSpecial(ServerLevel level, long currentDay, boolean skipTonight) {
        for (ECBridge.LunarDay entry : ECBridge.forecast(level)) {
            if (entry.day() > currentDay || (!skipTonight && entry.day() == currentDay)) {
                return entry;
            }
        }
        return null;
    }

    /** The one-line status: what is happening and how long it lasts. */
    public static Component status(ServerLevel level) {
        if (!MoonTracker.isOverworld(level)) {
            return Component.translatable("behemothmoon.hourglass.not_overworld").withStyle(ChatFormatting.GRAY);
        }
        if (MoonTracker.isBehemothActive(level)) {
            return Component.translatable("behemothmoon.status.moon_up", behemothName(level), TimeUtil.duration(TimeUtil.ticksUntilDay(level)));
        }
        ResourceLocation event = ECBridge.currentEvent(level);
        if (event != null) {
            return Component.translatable("behemothmoon.status.moon_up", ECBridge.eventName(level, event), TimeUtil.duration(TimeUtil.ticksUntilDay(level)));
        }
        if (MoonTracker.isHappyDay(level)) {
            return Component.translatable("behemothmoon.status.happy", TimeUtil.duration(TimeUtil.ticksUntilNight(level)))
                    .withStyle(s -> s.withColor(HAPPY_COLOR));
        }
        if (level.isDay()) {
            ECBridge.LunarDay tonight = tonight(level, ECBridge.currentDay(level));
            MutableComponent text = Component.translatable("behemothmoon.status.night_in", TimeUtil.duration(TimeUtil.ticksUntilNight(level)))
                    .withStyle(ChatFormatting.GRAY);
            if (tonight != null) {
                text.append(Component.literal(" — ").withStyle(ChatFormatting.GRAY))
                        .append(Component.translatable("behemothmoon.status.tonight", ECBridge.eventName(level, tonight.event())));
            }
            return text;
        }
        return Component.translatable("behemothmoon.status.dawn_in", TimeUtil.duration(TimeUtil.ticksUntilDay(level)))
                .withStyle(ChatFormatting.GRAY);
    }

    /** "Next special moon: Blood Moon, in 3 days (~45 min)". */
    public static Component nextLine(ServerLevel level) {
        long currentDay = ECBridge.currentDay(level);
        boolean tonightRunning = ECBridge.currentEvent(level) != null || MoonTracker.isBehemothActive(level);
        ECBridge.LunarDay next = nextSpecial(level, currentDay, tonightRunning);
        if (next == null) {
            return Component.translatable("behemothmoon.almanac.next", Component.translatable("behemothmoon.almanac.not_scheduled"))
                    .withStyle(ChatFormatting.GRAY);
        }
        return Component.translatable("behemothmoon.almanac.next", describeFuture(level, next, currentDay)).withStyle(ChatFormatting.GRAY);
    }

    private static Component describeFuture(ServerLevel level, ECBridge.LunarDay entry, long currentDay) {
        long days = entry.day() - currentDay;
        Component when = days <= 0
                ? Component.translatable("behemothmoon.almanac.tonight_in", TimeUtil.duration(TimeUtil.ticksUntilNightOfDay(level, entry.day())))
                : Component.translatable("behemothmoon.almanac.in_days", days, TimeUtil.duration(TimeUtil.ticksUntilNightOfDay(level, entry.day())));
        return Component.empty().append(ECBridge.eventName(level, entry.event())).append(Component.literal(", ")).append(when);
    }

    // ------------------------------------------------------------------ almanac

    public static List<Block> almanac(ServerLevel overworld) {
        List<Block> blocks = new ArrayList<>();
        long currentDay = ECBridge.currentDay(overworld);
        BehemothSavedData data = BehemothSavedData.get(overworld);

        // Page 1: now
        blocks.add(new Block(Component.translatable("behemothmoon.almanac.title").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), false));
        blocks.add(new Block(Component.translatable("behemothmoon.almanac.day", currentDay).withStyle(ChatFormatting.DARK_GRAY), false));
        blocks.add(new Block(Component.empty(), false));
        if (!ECBridge.available(overworld)) {
            blocks.add(new Block(Component.translatable("behemothmoon.almanac.unavailable").withStyle(ChatFormatting.DARK_RED), false));
            return blocks;
        }
        blocks.add(new Block(Component.translatable("behemothmoon.almanac.now").withStyle(ChatFormatting.BLACK, ChatFormatting.UNDERLINE), false));
        blocks.add(new Block(status(overworld), false));
        blocks.add(new Block(Component.empty(), false));
        blocks.add(new Block(nextLine(overworld), false));

        ECBridge.LunarDay nextBehemoth = null;
        boolean behemothTonight = MoonTracker.isBehemothActive(overworld);
        for (ECBridge.LunarDay entry : ECBridge.forecast(overworld)) {
            if (entry.event().equals(BehemothMoon.LUNAR_EVENT_ID) && (entry.day() > currentDay || (!behemothTonight && entry.day() == currentDay))) {
                nextBehemoth = entry;
                break;
            }
        }
        blocks.add(new Block(Component.empty(), false));
        blocks.add(new Block(Component.translatable("behemothmoon.almanac.next_behemoth",
                nextBehemoth == null ? Component.translatable("behemothmoon.almanac.not_scheduled")
                        : describeFuture(overworld, nextBehemoth, currentDay)).withStyle(ChatFormatting.DARK_GRAY), false));

        // Upcoming
        blocks.add(new Block(Component.translatable("behemothmoon.almanac.upcoming").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), true));
        int shown = 0;
        for (ECBridge.LunarDay entry : ECBridge.forecast(overworld)) {
            if (entry.day() < currentDay || shown >= MAX_UPCOMING) {
                continue;
            }
            long days = entry.day() - currentDay;
            Component when = days == 0
                    ? Component.translatable("behemothmoon.almanac.entry_tonight", entry.day())
                    : Component.translatable("behemothmoon.almanac.entry_future", entry.day(), days);
            blocks.add(new Block(Component.literal("● ").append(ECBridge.eventName(overworld, entry.event()))
                    .append(Component.literal("\n   ")).append(Component.empty().append(when).withStyle(ChatFormatting.DARK_GRAY)), false));
            shown++;
        }
        if (shown == 0) {
            blocks.add(new Block(Component.translatable("behemothmoon.almanac.none").withStyle(ChatFormatting.GRAY), false));
        }

        // Past
        blocks.add(new Block(Component.translatable("behemothmoon.almanac.past").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), true));
        shown = 0;
        for (ECBridge.LunarDay entry : ECBridge.pastEvents(overworld)) {
            if (shown >= MAX_PAST) {
                break;
            }
            blocks.add(new Block(Component.literal("○ ").append(ECBridge.eventName(overworld, entry.event()))
                    .append(Component.literal("\n   ")).append(Component.translatable("behemothmoon.almanac.entry_past", entry.day(), currentDay - entry.day())
                            .withStyle(ChatFormatting.DARK_GRAY)), false));
            shown++;
        }
        if (shown == 0) {
            blocks.add(new Block(Component.translatable("behemothmoon.almanac.none").withStyle(ChatFormatting.GRAY), false));
        }

        // Happy Days
        blocks.add(new Block(Component.translatable("behemothmoon.almanac.happy_days").withStyle(s -> s.withColor(HAPPY_COLOR).withBold(true)), true));
        if (data.happyHistory.isEmpty()) {
            blocks.add(new Block(Component.translatable("behemothmoon.almanac.none").withStyle(ChatFormatting.GRAY), false));
        }
        for (Long day : data.happyHistory) {
            long ago = MoonTracker.dayIndex(overworld) - day;
            Component when = ago <= 0 ? Component.translatable("behemothmoon.almanac.today")
                    : Component.translatable("behemothmoon.almanac.entry_past", day, ago);
            blocks.add(new Block(Component.literal("☀ ").withStyle(s -> s.withColor(HAPPY_COLOR))
                    .append(Component.empty().append(when).withStyle(ChatFormatting.DARK_GRAY)), false));
        }
        return blocks;
    }
}
