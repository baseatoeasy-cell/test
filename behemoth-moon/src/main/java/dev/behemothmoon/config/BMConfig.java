package dev.behemothmoon.config;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Everything players / pack makers can tune. File: config/behemothmoon-common.toml
 * <p>
 * Settings that end up inside the Enhanced Celestials lunar event (chance, spawns, colours, messages...)
 * are applied when a world is loaded: change them, then restart the world (and run
 * "/ec lunarForecast recompute" so the already-planned nights take the new chance into account).
 * The other settings (Happy Day, XP, fog...) are read live.
 */
public final class BMConfig {

    private static final Pattern MOB_ENTRY = Pattern.compile("^\\s*[a-z0-9_.-]+:[a-z0-9_./-]+\\s*(,\\s*\\d+\\s*){0,3}$");
    private static final Pattern EFFECT_ENTRY = Pattern.compile("^\\s*[a-z0-9_.-]+:[a-z0-9_./-]+\\s*(,\\s*\\d+\\s*)?$");
    private static final Pattern HEX_COLOR = Pattern.compile("^#?[0-9a-fA-F]{6}$");

    public static final ForgeConfigSpec SPEC;

    // ---------------- Behemoth Moon ----------------
    public static final ForgeConfigSpec.DoubleValue CHANCE;
    public static final ForgeConfigSpec.IntValue MIN_NIGHTS_BETWEEN;
    public static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> MOON_PHASES;
    public static final ForgeConfigSpec.BooleanValue BLOCK_SLEEPING;

    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> SPAWNS;
    public static final ForgeConfigSpec.DoubleValue MONSTER_CAP_MULTIPLIER;
    public static final ForgeConfigSpec.BooleanValue FORCE_SURFACE_SPAWNING;
    public static final ForgeConfigSpec.DoubleValue BEHEMOTH_XP_MULTIPLIER;
    public static final ForgeConfigSpec.BooleanValue DESPAWN_AT_DAWN;

    public static final ForgeConfigSpec.ConfigValue<String> MOON_NAME;
    public static final ForgeConfigSpec.ConfigValue<String> RISE_MESSAGE;
    public static final ForgeConfigSpec.ConfigValue<String> SET_MESSAGE;
    public static final ForgeConfigSpec.ConfigValue<String> MESSAGE_COLOR;

    public static final ForgeConfigSpec.ConfigValue<String> MOON_COLOR;
    public static final ForgeConfigSpec.ConfigValue<String> SKY_LIGHT_COLOR;
    public static final ForgeConfigSpec.DoubleValue MOON_SIZE;
    public static final ForgeConfigSpec.BooleanValue CUSTOM_MOON_TEXTURE;

    public static final ForgeConfigSpec.BooleanValue RISE_SOUND;
    public static final ForgeConfigSpec.DoubleValue RISE_SOUND_VOLUME;
    public static final ForgeConfigSpec.BooleanValue AMBIENT_MUSIC;

    // ---------------- Happy Day ----------------
    public static final ForgeConfigSpec.BooleanValue HAPPY_ENABLED;
    public static final ForgeConfigSpec.DoubleValue HAPPY_CHANCE;
    public static final ForgeConfigSpec.ConfigValue<String> HAPPY_START_MESSAGE;
    public static final ForgeConfigSpec.ConfigValue<String> HAPPY_END_MESSAGE;
    public static final ForgeConfigSpec.ConfigValue<String> HAPPY_COLOR;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> HAPPY_EFFECTS;
    public static final ForgeConfigSpec.BooleanValue HAPPY_BLOCK_HOSTILES;
    public static final ForgeConfigSpec.DoubleValue HAPPY_XP_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue HAPPY_CROP_MULTIPLIER;
    public static final ForgeConfigSpec.BooleanValue HAPPY_HEAL;
    public static final ForgeConfigSpec.BooleanValue HAPPY_FIREWORKS;
    public static final ForgeConfigSpec.BooleanValue HAPPY_TRADER;
    public static final ForgeConfigSpec.BooleanValue HAPPY_SOUND;

    // ---------------- Client visuals ----------------
    public static final ForgeConfigSpec.BooleanValue FOG_ENABLED;
    public static final ForgeConfigSpec.DoubleValue FOG_DISTANCE_FACTOR;
    public static final ForgeConfigSpec.DoubleValue FOG_TINT_STRENGTH;
    public static final ForgeConfigSpec.ConfigValue<String> FOG_COLOR;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment(
                "==============================================================",
                " BEHEMOTH MOON - a violet-scarlet moon for Enhanced Celestials",
                "==============================================================",
                " Settings marked [WORLD RESTART] are baked into the Enhanced Celestials event when a world loads:",
                " after changing them, restart the world, then run  /ec lunarForecast recompute",
                " (EC plans the nights ~100 days ahead; recompute re-rolls them with your new values).",
                " Force the moon for testing:  /ec setLunarEvent behemothmoon:behemoth_moon"
        ).push("behemoth_moon");

        b.push("frequency");
        CHANCE = b.comment("[WORLD RESTART] Chance (0.0 - 1.0) that an eligible night becomes a Behemoth Moon.",
                        "For comparison, Enhanced Celestials' Blood/Blue/Harvest moons use 0.1. Set 0 to disable the moon.")
                .defineInRange("chance", 0.06, 0.0, 1.0);
        MIN_NIGHTS_BETWEEN = b.comment("[WORLD RESTART] Minimum number of nights between two Behemoth Moons.")
                .defineInRange("min_nights_between", 12, 0, 1000);
        MOON_PHASES = b.comment("[WORLD RESTART] Moon phases on which it can happen (0 = full moon ... 4 = new moon ... 7).")
                .defineListAllowEmpty("valid_moon_phases", List.of(0, 1, 2, 3, 4, 5, 6, 7),
                        o -> o instanceof Number n && n.intValue() >= 0 && n.intValue() <= 7);
        BLOCK_SLEEPING = b.comment("[WORLD RESTART] Players cannot sleep during the Behemoth Moon.")
                .define("block_sleeping", true);
        b.pop();

        b.push("spawns");
        SPAWNS = b.comment(
                        "[WORLD RESTART] The ONLY mobs that spawn naturally during the Behemoth Moon (normal mobs are replaced).",
                        "Format: \"modid:mob_id, weight, min_group, max_group\"   (weight = relative frequency, higher = more often)",
                        "Unknown ids (mod not installed, typo...) are skipped safely and reported in the log.",
                        "Use  /behemothmoon mobs <modid>  in game to list every mob id of a mod (click an id to copy it),",
                        "and  /behemothmoon check  to see which entries below were found.",
                        "Default list: Mutant Monsters, the strongest Born in Chaos and Mowzie's Mobs,",
                        "and the hostile flyers of Ice and Fire / Saint's Dragons (no big dragons).",
                        "NOTE: the saintsdragons:* ids are best guesses - check them with /behemothmoon mobs saintsdragons")
                .defineListAllowEmpty("mobs", List.of(
                        // Mutant Monsters
                        "mutantmonsters:mutant_zombie, 12, 1, 1",
                        "mutantmonsters:mutant_skeleton, 12, 1, 1",
                        "mutantmonsters:mutant_creeper, 10, 1, 1",
                        "mutantmonsters:mutant_enderman, 6, 1, 1",
                        // Born in Chaos (strongest)
                        "born_in_chaos_v1:nightmare_stalker, 8, 1, 1",
                        "born_in_chaos_v1:lifestealer, 8, 1, 1",
                        "born_in_chaos_v1:scarlet_persecutor, 8, 1, 1",
                        "born_in_chaos_v1:skeleton_thrasher, 10, 1, 2",
                        "born_in_chaos_v1:zombie_bruiser, 10, 1, 2",
                        // Mowzie's Mobs (strongest)
                        "mowziesmobs:naga, 8, 1, 1",
                        "mowziesmobs:ferrous_wroughtnaut, 2, 1, 1",
                        "mowziesmobs:frostmaw, 2, 1, 1",
                        // Flyers: Ice and Fire
                        "iceandfire:stymphalian_bird, 16, 2, 4",
                        // Flyers: Saint's Dragons (draconian swarm)
                        "saintsdragons:latcher, 14, 2, 4",
                        "saintsdragons:whettled, 12, 1, 3"
                ), o -> o instanceof String s && MOB_ENTRY.matcher(s).matches());
        MONSTER_CAP_MULTIPLIER = b.comment("[WORLD RESTART] Multiplier on the hostile mob cap during the moon (vanilla cap = 70).",
                        "0.35 = about 25 heavy mobs around you instead of 70: few, but tough. 1.0 = vanilla density.")
                .defineInRange("monster_cap_multiplier", 0.35, 0.0, 10.0);
        FORCE_SURFACE_SPAWNING = b.comment("[WORLD RESTART] Make the mobs spawn at the surface even if you hide underground.")
                .define("force_surface_spawning", true);
        BEHEMOTH_XP_MULTIPLIER = b.comment("XP multiplier for mobs that spawned during a Behemoth Moon (risk -> reward).")
                .defineInRange("xp_multiplier", 2.0, 0.0, 100.0);
        DESPAWN_AT_DAWN = b.comment("At dawn, the mobs summoned by the Behemoth Moon vanish in a puff of smoke.")
                .define("despawn_at_dawn", true);
        b.pop();

        b.push("messages");
        MOON_NAME = b.comment("[WORLD RESTART] Name shown in /ec lunarForecast.").define("name", "Behemoth Moon");
        RISE_MESSAGE = b.comment("[WORLD RESTART] Chat message when the moon rises.").define("rise_message", "The Heavy Hitters Are Out...");
        SET_MESSAGE = b.comment("[WORLD RESTART] Chat message when the moon sets. Leave empty for none.")
                .define("set_message", "The Behemoth Moon fades. The heavy hitters retreat into the dark.");
        MESSAGE_COLOR = b.comment("[WORLD RESTART] Colour of the messages (hex).")
                .define("color", "c2185b", o -> o instanceof String s && HEX_COLOR.matcher(s).matches());
        b.pop();

        b.push("visuals_and_sounds");
        MOON_COLOR = b.comment("[WORLD RESTART] Moon tint (hex).")
                .define("moon_color", "d81b72", o -> o instanceof String s && HEX_COLOR.matcher(s).matches());
        SKY_LIGHT_COLOR = b.comment("[WORLD RESTART] Tint of the night light on the world (hex).")
                .define("sky_light_color", "7a1060", o -> o instanceof String s && HEX_COLOR.matcher(s).matches());
        MOON_SIZE = b.comment("[WORLD RESTART] Moon size (vanilla/EC normal = 20, EC super moons = 40).")
                .defineInRange("moon_size", 34.0, 1.0, 200.0);
        CUSTOM_MOON_TEXTURE = b.comment("[WORLD RESTART] Use the cracked, glowing Behemoth moon texture (false = vanilla moon, tinted).")
                .define("custom_moon_texture", true);
        RISE_SOUND = b.comment("Play the boss roar to every player when the moon rises.").define("rise_sound", true);
        RISE_SOUND_VOLUME = b.comment("Volume of the boss roar (1.0 = normal).").defineInRange("rise_sound_volume", 1.0, 0.0, 4.0);
        AMBIENT_MUSIC = b.comment("[WORLD RESTART] Dark ambient drone looping during the whole night (like EC's moon music).")
                .define("ambient_music", true);
        b.pop();

        b.pop(); // behemoth_moon

        b.comment(
                "==============================================================",
                " HAPPY DAY - the morning after a Behemoth Moon",
                "==============================================================",
                " All Happy Day settings are read live (no restart needed)."
        ).push("happy_day");
        HAPPY_ENABLED = b.comment("Enable the Happy Day after each Behemoth Moon.").define("enabled", true);
        HAPPY_CHANCE = b.comment("Chance (0.0 - 1.0) that a Behemoth Moon is followed by a Happy Day.")
                .defineInRange("chance", 1.0, 0.0, 1.0);
        HAPPY_START_MESSAGE = b.define("start_message", "☀ A Happy Day dawns! The survivors of the Behemoth Moon are blessed.");
        HAPPY_END_MESSAGE = b.comment("Leave empty for none.").define("end_message", "The Happy Day comes to an end. Rest well.");
        HAPPY_COLOR = b.comment("Colour of the Happy Day messages (hex).")
                .define("color", "ffcc33", o -> o instanceof String s && HEX_COLOR.matcher(s).matches());
        HAPPY_EFFECTS = b.comment("Effects given to every player in the Overworld during the whole Happy Day.",
                        "Format: \"modid:effect, amplifier\"  (amplifier 0 = level I, 1 = level II...)")
                .defineListAllowEmpty("effects", List.of(
                        "minecraft:haste, 0",
                        "minecraft:speed, 0",
                        "minecraft:luck, 1",
                        "minecraft:hero_of_the_village, 0"
                ), o -> o instanceof String s && EFFECT_ENTRY.matcher(s).matches());
        HAPPY_BLOCK_HOSTILES = b.comment("No hostile mob spawns naturally during the Happy Day (caves included). Spawners still work.")
                .define("block_hostile_spawns", true);
        HAPPY_XP_MULTIPLIER = b.comment("XP multiplier for mobs killed by players during the Happy Day.")
                .defineInRange("xp_multiplier", 2.0, 0.0, 100.0);
        HAPPY_CROP_MULTIPLIER = b.comment("Drop multiplier for fully grown crops harvested during the Happy Day (1.0 = off).")
                .defineInRange("crop_multiplier", 2.0, 1.0, 16.0);
        HAPPY_HEAL = b.comment("Fully heal and feed every player when the Happy Day starts.").define("heal_at_dawn", true);
        HAPPY_FIREWORKS = b.comment("Launch harmless fireworks around players when the Happy Day starts.").define("fireworks", true);
        HAPPY_TRADER = b.comment("A Wandering Trader comes to visit near a player when the Happy Day starts.").define("wandering_trader", true);
        HAPPY_SOUND = b.comment("Play the Happy Day jingle at dawn.").define("jingle", true);
        b.pop();

        b.comment("Client-side visuals (each player can change these in their own config).").push("client");
        FOG_ENABLED = b.comment("Thick violet fog during the Behemoth Moon.").define("fog", true);
        FOG_DISTANCE_FACTOR = b.comment("How far you can see in the fog (1.0 = normal render distance, 0.3 = very foggy).")
                .defineInRange("fog_distance_factor", 0.4, 0.05, 1.0);
        FOG_TINT_STRENGTH = b.comment("How strongly the fog/sky is tinted (0 = no tint, 1 = full colour).")
                .defineInRange("fog_tint_strength", 0.55, 0.0, 1.0);
        FOG_COLOR = b.comment("Fog colour (hex).")
                .define("fog_color", "3a0a33", o -> o instanceof String s && HEX_COLOR.matcher(s).matches());
        b.pop();

        SPEC = b.build();
    }

    private BMConfig() {
    }

    /** Reads a value, falling back to its default if the config file is not loaded yet. */
    public static <T> T get(ForgeConfigSpec.ConfigValue<T> value) {
        try {
            return value.get();
        } catch (IllegalStateException notLoadedYet) {
            return value.getDefault();
        }
    }

    public static double getD(ForgeConfigSpec.DoubleValue value) {
        return get(value);
    }

    public static boolean getB(ForgeConfigSpec.BooleanValue value) {
        return get(value);
    }

    public static int rgb(String hex, int fallback) {
        try {
            return Integer.parseInt(hex.trim().replace("#", ""), 16) & 0xFFFFFF;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    // ------------------------------------------------------------------ parsed entries

    public record SpawnEntry(String raw, ResourceLocation id, int weight, int minCount, int maxCount) {
    }

    public record EffectEntry(String raw, ResourceLocation id, int amplifier) {
    }

    public static List<SpawnEntry> spawnEntries() {
        List<SpawnEntry> out = new ArrayList<>();
        for (String raw : get(SPAWNS)) {
            String[] parts = raw.split(",");
            ResourceLocation id = ResourceLocation.tryParse(parts[0].trim());
            if (id == null) {
                continue;
            }
            int weight = parts.length > 1 ? parseInt(parts[1], 10) : 10;
            int min = parts.length > 2 ? parseInt(parts[2], 1) : 1;
            int max = parts.length > 3 ? parseInt(parts[3], min) : min;
            weight = Math.max(1, weight);
            min = Math.max(1, min);
            max = Math.max(min, max);
            out.add(new SpawnEntry(raw.trim(), id, weight, min, max));
        }
        return out;
    }

    public static List<EffectEntry> happyEffects() {
        List<EffectEntry> out = new ArrayList<>();
        for (String raw : get(HAPPY_EFFECTS)) {
            String[] parts = raw.split(",");
            ResourceLocation id = ResourceLocation.tryParse(parts[0].trim());
            if (id == null) {
                continue;
            }
            int amplifier = parts.length > 1 ? parseInt(parts[1], 0) : 0;
            out.add(new EffectEntry(raw.trim(), id, Math.max(0, Math.min(255, amplifier))));
        }
        return out;
    }

    public static List<Integer> moonPhases() {
        List<Integer> out = new ArrayList<>();
        for (Object phase : get(MOON_PHASES)) { // TOML may hand back Long or Integer
            int p = ((Number) phase).intValue();
            if (p >= 0 && p <= 7 && !out.contains(p)) {
                out.add(p);
            }
        }
        return out;
    }

    private static int parseInt(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
