package dev.behemoon.ironworks;

import net.minecraft.ChatFormatting;
import net.minecraft.world.level.block.state.BlockState;

/** The five tiers, in order. Every tier keeps the powers of the ones before it. */
public enum Tier {
    //              ticks, items at once, RF a tick as a generator, slots of the chest, upgrades of the chest, light, colour
    ENDERITE("enderite", 4, 4, 1500, 144, 6, 0, 0x3CAA96, ChatFormatting.DARK_AQUA),
    LUNAR_SILVER("lunar_silver", 4, 8, 2200, 180, 7, 0, 0xC4BCD8, ChatFormatting.GRAY),
    SANGUINITE("sanguinite", 3, 12, 3200, 216, 8, 0, 0xC03A3A, ChatFormatting.RED),
    SELENITE("selenite", 2, 16, 4800, 264, 9, 7, 0x8FE0C4, ChatFormatting.AQUA),
    HELIORITE("heliorite", 2, 32, 8000, 324, 10, 12, 0xF0CF86, ChatFormatting.GOLD);

    public final String id;
    public final int ticks;
    public final int batch;
    public final int generation;
    public final int slots;
    public final int upgrades;
    public final int light;
    public final int color;
    public final ChatFormatting format;

    Tier(String id, int ticks, int batch, int generation, int slots, int upgrades, int light, int color, ChatFormatting format) {
        this.id = id;
        this.ticks = ticks;
        this.batch = batch;
        this.generation = generation;
        this.slots = slots;
        this.upgrades = upgrades;
        this.light = light;
        this.color = color;
        this.format = format;
    }

    public boolean has(Tier power) {
        return ordinal() >= power.ordinal();
    }

    public interface Holder {
        Tier tier();
    }

    public static Tier of(BlockState state) {
        return state.getBlock() instanceof Holder holder ? holder.tier() : ENDERITE;
    }
}
