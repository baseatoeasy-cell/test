package dev.behemothmoon.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** Everything the Lunar Almanac shows that only the server knows (forecast, history, chances, state). */
public record AlmanacData(
        long currentDay,
        int interval,
        boolean cycleActive,
        boolean behemothActive,
        boolean happyActive,
        List<Component> nowLines,
        List<Night> upcoming,
        List<Night> past,
        List<Long> happyDays,
        List<Moon> moons,
        List<Component> happyLines,
        List<Component> emissaryLines) {

    /** A night with a special moon. */
    public record Night(ResourceLocation moon, Component name, long day, boolean summoned) {
    }

    /** A moon known to the world: its chance per night (-1 = unknown) and next occurrence (-1 = none planned). */
    public record Moon(ResourceLocation id, Component name, double chance, long nextDay) {
    }

    private static final int MAX = 256;

    public AlmanacData withNowLines(List<Component> lines) {
        return new AlmanacData(currentDay, interval, cycleActive, behemothActive, happyActive, lines, upcoming, past, happyDays, moons, happyLines, emissaryLines);
    }

    /** The lines about the Selenian Emissary (shown on the first page and in "Tonight"). */
    public AlmanacData withEmissaryLines(List<Component> lines) {
        return new AlmanacData(currentDay, interval, cycleActive, behemothActive, happyActive, nowLines, upcoming, past, happyDays, moons, happyLines, lines);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeLong(currentDay);
        buf.writeVarInt(interval);
        buf.writeBoolean(cycleActive);
        buf.writeBoolean(behemothActive);
        buf.writeBoolean(happyActive);
        writeComponents(buf, nowLines);
        writeNights(buf, upcoming);
        writeNights(buf, past);
        buf.writeVarInt(happyDays.size());
        happyDays.forEach(buf::writeLong);
        buf.writeVarInt(moons.size());
        for (Moon moon : moons) {
            buf.writeResourceLocation(moon.id());
            buf.writeComponent(moon.name());
            buf.writeDouble(moon.chance());
            buf.writeLong(moon.nextDay());
        }
        writeComponents(buf, happyLines);
        writeComponents(buf, emissaryLines);
    }

    public static AlmanacData decode(FriendlyByteBuf buf) {
        long currentDay = buf.readLong();
        int interval = buf.readVarInt();
        boolean cycleActive = buf.readBoolean();
        boolean behemothActive = buf.readBoolean();
        boolean happyActive = buf.readBoolean();
        List<Component> nowLines = readComponents(buf);
        List<Night> upcoming = readNights(buf);
        List<Night> past = readNights(buf);
        int happyCount = Math.min(buf.readVarInt(), MAX);
        List<Long> happyDays = new ArrayList<>();
        for (int i = 0; i < happyCount; i++) {
            happyDays.add(buf.readLong());
        }
        int moonCount = Math.min(buf.readVarInt(), MAX);
        List<Moon> moons = new ArrayList<>();
        for (int i = 0; i < moonCount; i++) {
            moons.add(new Moon(buf.readResourceLocation(), buf.readComponent(), buf.readDouble(), buf.readLong()));
        }
        List<Component> happyLines = readComponents(buf);
        List<Component> emissaryLines = readComponents(buf);
        return new AlmanacData(currentDay, interval, cycleActive, behemothActive, happyActive, nowLines, upcoming, past, happyDays, moons, happyLines, emissaryLines);
    }

    private static void writeComponents(FriendlyByteBuf buf, List<Component> list) {
        buf.writeVarInt(list.size());
        list.forEach(buf::writeComponent);
    }

    private static List<Component> readComponents(FriendlyByteBuf buf) {
        int count = Math.min(buf.readVarInt(), MAX);
        List<Component> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            out.add(buf.readComponent());
        }
        return out;
    }

    private static void writeNights(FriendlyByteBuf buf, List<Night> list) {
        buf.writeVarInt(list.size());
        for (Night night : list) {
            buf.writeResourceLocation(night.moon());
            buf.writeComponent(night.name());
            buf.writeLong(night.day());
            buf.writeBoolean(night.summoned());
        }
    }

    private static List<Night> readNights(FriendlyByteBuf buf) {
        int count = Math.min(buf.readVarInt(), MAX);
        List<Night> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            out.add(new Night(buf.readResourceLocation(), buf.readComponent(), buf.readLong(), buf.readBoolean()));
        }
        return out;
    }
}
