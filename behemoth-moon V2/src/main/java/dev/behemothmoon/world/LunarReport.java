package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.compat.ECBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.network.AlmanacData;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;

/** Builds the texts of the Lunar Almanac and the Lunar Hourglass (server side). */
public final class LunarReport {

    private static final int MAX_UPCOMING = 40;
    private static final int MAX_PAST = 30;
    private static final int HAPPY_COLOR = 0xD4A017;

    private LunarReport() {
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
        if (dev.behemothmoon.vesh.LuneVesh.levee(level)) {
            return Component.translatable("behemothmoon.status.moon_up", ECBridge.eventName(level, dev.behemothmoon.vesh.LuneVesh.ID), TimeUtil.duration(dev.behemothmoon.vesh.LuneVesh.reste(level)));
        }
        ResourceLocation event = ECBridge.currentEvent(level);
        if (event != null) {
            return Component.translatable("behemothmoon.status.moon_up", ECBridge.eventName(level, event), TimeUtil.duration(TimeUtil.ticksUntilDay(level)));
        }
        if (MoonTracker.isHappyDay(level)) {
            return Component.translatable(MoonTracker.isGloryDay(level) ? "behemothmoon.status.gloire" : "behemothmoon.status.happy", TimeUtil.duration(TimeUtil.ticksUntilNight(level)))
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

    /** Display order of the moons in the almanac's codex. */
    private static final List<ResourceLocation> CODEX_ORDER = List.of(
            dev.behemothmoon.vesh.LuneVesh.ID,
            BehemothMoon.LUNAR_EVENT_ID,
            new ResourceLocation("enhancedcelestials", "blood_moon"),
            new ResourceLocation("enhancedcelestials", "super_blood_moon"),
            new ResourceLocation("enhancedcelestials", "blue_moon"),
            new ResourceLocation("enhancedcelestials", "super_blue_moon"),
            new ResourceLocation("enhancedcelestials", "harvest_moon"),
            new ResourceLocation("enhancedcelestials", "super_harvest_moon"),
            new ResourceLocation("enhancedcelestials", "super_moon"));

    /** The almanac for one player: the shared data plus their own hunt (during the moon and the Happy Day). */
    public static AlmanacData almanacData(ServerLevel overworld, net.minecraft.server.level.ServerPlayer player) {
        AlmanacData base = almanacData(overworld);
        BehemothSavedData data = BehemothSavedData.get(overworld);
        base = base.withEmissaryLines(EmissaryEvents.almanacLines(overworld, player));
        if (!MoonTracker.isBehemothActive(overworld) && !MoonTracker.isHappyDay(overworld)) {
            return base;
        }
        int kills = data.killsOf(player.getUUID());
        int tier = HappyDayRewards.tier(kills);
        List<Component> now = new ArrayList<>(base.nowLines());
        if (MoonTracker.isGloryDay(overworld)) {
            return base;
        }
        now.add(Math.min(1, now.size()), Component.translatable("behemothmoon.almanac.your_kills", kills, tier, HappyDayRewards.tierName(tier))
                .withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
        return base.withNowLines(now);
    }

    public static AlmanacData almanacData(ServerLevel overworld) {
        long currentDay = ECBridge.currentDay(overworld);
        BehemothSavedData data = BehemothSavedData.get(overworld);
        boolean available = ECBridge.available(overworld);

        // --- right now
        List<Component> now = new ArrayList<>();
        if (!available) {
            now.add(Component.translatable("behemothmoon.almanac.unavailable").withStyle(ChatFormatting.DARK_RED));
        } else {
            now.add(status(overworld));
            int presence = WatcherEvents.current(overworld);
            if (presence != WatcherEvents.NONE) {
                now.add(Component.translatable(presence == WatcherEvents.DAWN ? "behemothmoon.almanac.presence_now.dawn" : "behemothmoon.almanac.presence_now.dusk")
                        .withStyle(st -> st.withColor(presence == WatcherEvents.DAWN ? 0x2E9E90 : 0xB01E2C).withItalic(true)));
            }
            Component wave = MoonWaves.statusLine(overworld);
            if (wave != null) {
                now.add(wave);
            }
            now.add(nextLine(overworld));
            ECBridge.LunarDay nextBehemoth = null;
            boolean behemothTonight = MoonTracker.isBehemothActive(overworld);
            for (ECBridge.LunarDay entry : ECBridge.forecast(overworld)) {
                if (entry.event().equals(BehemothMoon.LUNAR_EVENT_ID) && (entry.day() > currentDay || (!behemothTonight && entry.day() == currentDay))) {
                    nextBehemoth = entry;
                    break;
                }
            }
            now.add(Component.translatable("behemothmoon.almanac.next_behemoth",
                    nextBehemoth == null ? Component.translatable("behemothmoon.almanac.not_scheduled")
                            : describeFuture(overworld, nextBehemoth, currentDay)).withStyle(ChatFormatting.GRAY));
            long target = MoonScheduler.targetNight(overworld);
            if (data.summonedNights.contains(target) || (data.summonedNights.contains(currentDay) && !overworld.isDay())) {
                now.add(Component.translatable("behemothmoon.almanac.summoned_tonight").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }

        // --- calendar
        List<AlmanacData.Night> upcoming = new ArrayList<>();
        for (ECBridge.LunarDay entry : ECBridge.forecast(overworld)) {
            if (entry.day() >= currentDay && upcoming.size() < MAX_UPCOMING) {
                upcoming.add(new AlmanacData.Night(entry.event(), ECBridge.eventName(overworld, entry.event()), entry.day(),
                        data.summonedNights.contains(entry.day())));
            }
        }
        List<AlmanacData.Night> past = new ArrayList<>();
        for (ECBridge.LunarDay entry : ECBridge.pastEvents(overworld)) {
            if (past.size() < MAX_PAST) {
                past.add(new AlmanacData.Night(entry.event(), ECBridge.eventName(overworld, entry.event()), entry.day(),
                        data.summonedNights.contains(entry.day())));
            }
        }

        // --- moons: chance per night and next occurrence
        Map<ResourceLocation, Double> chances = MoonScheduler.chancesPerNight(overworld);
        List<ResourceLocation> ids = new ArrayList<>();
        for (ResourceLocation id : CODEX_ORDER) {
            if (ECBridge.registeredEvents(overworld).contains(id)) {
                ids.add(id);
            }
        }
        for (ResourceLocation id : new java.util.TreeSet<>(ECBridge.registeredEvents(overworld))) {
            if (!ids.contains(id) && !id.equals(ECBridge.DEFAULT_EVENT)) {
                ids.add(id);
            }
        }
        boolean cycle = MoonScheduler.cycleActive(overworld);
        List<AlmanacData.Moon> moons = new ArrayList<>();
        for (ResourceLocation id : ids) {
            long next = -1;
            for (ECBridge.LunarDay entry : ECBridge.forecast(overworld)) {
                if (entry.event().equals(id) && entry.day() >= currentDay) {
                    next = entry.day();
                    break;
                }
            }
            double chance = cycle ? chances.getOrDefault(id, 0.0) : -1.0;
            moons.add(new AlmanacData.Moon(id, ECBridge.eventName(overworld, id), chance, next));
        }

        // --- Happy Day blessings (from the config)
        List<Component> happy = new ArrayList<>();
        for (BMConfig.EffectEntry entry : BMConfig.happyEffects()) {
            MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(entry.id());
            if (effect != null) {
                MutableComponent line = Component.literal("\u2726 ").append(Component.translatable(effect.getDescriptionId()));
                if (entry.amplifier() > 0) {
                    line.append(" ").append(Component.translatable("enchantment.level." + (entry.amplifier() + 1)));
                }
                happy.add(line);
            }
        }
        happy.add(Component.translatable("behemothmoon.almanac.happy.xp", fmt(BMConfig.getD(BMConfig.HAPPY_XP_MULTIPLIER))));
        if (BMConfig.getD(BMConfig.HAPPY_CROP_MULTIPLIER) > 1.0) {
            happy.add(Component.translatable("behemothmoon.almanac.happy.crops", fmt(BMConfig.getD(BMConfig.HAPPY_CROP_MULTIPLIER))));
        }
        if (BMConfig.getB(BMConfig.HAPPY_BLOCK_HOSTILES)) {
            happy.add(Component.translatable("behemothmoon.almanac.happy.peace"));
        }
        if (BMConfig.getB(BMConfig.HAPPY_HEAL)) {
            happy.add(Component.translatable("behemothmoon.almanac.happy.heal"));
        }
        if (BMConfig.getB(BMConfig.HAPPY_FORTUNE)) {
            happy.add(Component.translatable("behemothmoon.almanac.happy.fortune"));
        }
        if (BMConfig.getB(BMConfig.HAPPY_REPAIR)) {
            StringBuilder percents = new StringBuilder();
            StringBuilder ranges = new StringBuilder();
            int previous = 0;
            for (int tier = 1; tier <= 4; tier++) {
                percents.append(tier > 1 ? " / " : "").append("+").append(BMConfig.tierValue(BMConfig.REPAIR_PERCENTS, tier, 25 * tier)).append("%");
                int next = tier < 4 ? BMConfig.tierValue(BMConfig.KILL_TIERS, tier, new int[]{20, 45, 80}[tier - 1]) : -1;
                ranges.append(tier > 1 ? " / " : "").append(next < 0 ? previous + "+" : previous + "-" + Math.max(previous, next - 1));
                previous = Math.max(previous, next);
            }
            happy.add(Component.translatable("behemothmoon.almanac.happy.repair", percents.toString(), ranges.toString()));
        }
        if (BMConfig.getB(BMConfig.MOON_MERCHANT_ENABLED)) {
            happy.add(Component.translatable("behemothmoon.almanac.happy.moon_merchant",
                    BMConfig.text(BMConfig.MOON_MERCHANT_NAME, "behemothmoon.moon_merchant.name")));
        }
        if (BMConfig.getB(BMConfig.MERCHANT_ENABLED)) {
            happy.add(Component.translatable("behemothmoon.almanac.happy.merchant", BMConfig.text(BMConfig.MERCHANT_NAME, "behemothmoon.merchant.name")));
        }
        if (BMConfig.getB(BMConfig.MERCHANT_ENABLED) || BMConfig.getB(BMConfig.MOON_MERCHANT_ENABLED)) {
            happy.add(Component.translatable("behemothmoon.almanac.happy.leave"));
        }

        List<Long> happyDays = new ArrayList<>(data.happyHistory);
        return new AlmanacData(currentDay, MoonScheduler.interval(), cycle, MoonTracker.isBehemothActive(overworld),
                MoonTracker.isHappyDay(overworld), now, upcoming, past, happyDays, moons, happy, List.of());
    }

    private static String fmt(double value) {
        return value == Math.floor(value) ? Long.toString((long) value) : String.format(java.util.Locale.ROOT, "%.1f", value);
    }
}
