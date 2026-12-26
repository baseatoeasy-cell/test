package dev.behemothmoon.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.config.BMConfig;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Builds the Enhanced Celestials lunar event JSON from the config.
 * Format checked against Enhanced Celestials 1.20.1 (LunarEvent codec + its generated blood_moon.json).
 */
public final class LunarEventJson {

    /** All mob categories, so EC's spawn settings never fall back to anything else. */
    private static final String[] CATEGORIES = {
            "monster", "creature", "ambient", "axolotls", "underground_water_creature",
            "water_creature", "water_ambient", "misc"
    };

    public record Report(List<BMConfig.SpawnEntry> found, List<BMConfig.SpawnEntry> missing, List<BMConfig.SpawnEntry> unusable) {
    }

    private LunarEventJson() {
    }

    /** Sorts the configured mobs (ground + flying) into: present, missing (mod absent / typo), unusable. */
    public static Report checkSpawns() {
        List<BMConfig.SpawnEntry> found = new ArrayList<>();
        List<BMConfig.SpawnEntry> missing = new ArrayList<>();
        List<BMConfig.SpawnEntry> unusable = new ArrayList<>();
        for (BMConfig.SpawnEntry entry : BMConfig.allMobs()) {
            if (!ForgeRegistries.ENTITY_TYPES.containsKey(entry.id())) {
                missing.add(entry);
                continue;
            }
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(entry.id());
            if (type == null) {
                unusable.add(entry);
            } else {
                found.add(entry); // our own spawner handles any category
            }
        }
        return new Report(found, missing, unusable);
    }

    public static JsonObject build() {
        JsonObject root = new JsonObject();

        // --- when it happens ---
        JsonObject requirements = new JsonObject();
        requirements.addProperty("chance", BMConfig.getD(BMConfig.CHANCE));
        requirements.addProperty("min_number_of_nights_between", BMConfig.get(BMConfig.MIN_NIGHTS_BETWEEN));
        JsonArray phases = new JsonArray();
        List<Integer> configuredPhases = BMConfig.moonPhases();
        if (configuredPhases.isEmpty()) {
            configuredPhases = List.of(0, 1, 2, 3, 4, 5, 6, 7);
        }
        configuredPhases.forEach(phases::add);
        requirements.add("valid_moon_phases", phases);
        JsonObject dimensionChances = new JsonObject();
        dimensionChances.add("minecraft:overworld", requirements);
        root.add("dimension_chances", dimensionChances);

        // --- look & sound ---
        JsonObject client = new JsonObject();
        JsonObject colors = new JsonObject();
        colors.addProperty("moon_texture_color", hex(BMConfig.get(BMConfig.MOON_COLOR)));
        colors.addProperty("sky_light_color", hex(BMConfig.get(BMConfig.SKY_LIGHT_COLOR)));
        client.add("color_settings", colors);
        client.addProperty("moon_size", BMConfig.getD(BMConfig.MOON_SIZE));
        client.addProperty("moon_texture_location", BMConfig.getB(BMConfig.CUSTOM_MOON_TEXTURE)
                ? BehemothMoon.MOD_ID + ":textures/environment/behemoth_moon_phases.png"
                : "minecraft:textures/environment/moon_phases.png");
        if (BMConfig.getB(BMConfig.AMBIENT_MUSIC)) {
            JsonObject soundTrack = new JsonObject();
            soundTrack.addProperty("sound_id", BehemothMoon.MOD_ID + ":behemoth_ambience");
            client.add("sound_track", soundTrack);
        }
        root.add("client_settings", client);

        // --- texts (EC shows the "key" as-is when no translation exists, so plain text works).
        // Default texts become lang keys (translated per player); the rise message stays English on purpose. ---
        String color = hex(BMConfig.get(BMConfig.MESSAGE_COLOR));
        JsonObject texts = new JsonObject();
        texts.add("name", text(BMConfig.textKey(BMConfig.MOON_NAME, "behemothmoon.moon.name"), color, false));
        texts.add("start_notification", notification(BMConfig.get(BMConfig.RISE_MESSAGE), color, true));
        String setMessage = BMConfig.textKey(BMConfig.SET_MESSAGE, "behemothmoon.moon.set_message");
        if (setMessage != null && !setMessage.isBlank()) {
            texts.add("end_notification", notification(setMessage, color, false));
        }
        root.add("text_components", texts);

        // --- mobs ---
        // Natural spawning is emptied during the moon: Behemoth Moon's own spawner (BehemothSpawner)
        // places the configured mobs itself, so the mobs' own spawn rules cannot starve the walkers.
        JsonObject mobSettings = new JsonObject();
        mobSettings.add("spawn_category_multiplier", new JsonObject());

        JsonObject spawners = new JsonObject();
        for (String category : CATEGORIES) {
            spawners.add(category, new JsonArray());
        }
        JsonObject mobSpawnSettings = new JsonObject();
        mobSpawnSettings.add("spawners", spawners);
        mobSpawnSettings.add("spawn_costs", new JsonObject());

        JsonObject lunarSpawnSettings = new JsonObject();
        // false = the biome's normal mobs are REPLACED by the (empty) list above.
        lunarSpawnSettings.addProperty("use_biome_spawn_settings", false);
        lunarSpawnSettings.addProperty("force_surface_spawning", false);
        lunarSpawnSettings.addProperty("slimes_spawn_everywhere", false);
        lunarSpawnSettings.add("mob_spawn_settings", mobSpawnSettings);
        mobSettings.add("lunar_spawn_settings", lunarSpawnSettings);

        // Marker effect on players: shows the status and tells this mod the moon is up.
        JsonArray effects = new JsonArray();
        JsonObject markerFilter = new JsonObject();
        markerFilter.addProperty("type", "corgilib:is_type");
        markerFilter.addProperty("id", "minecraft:player");
        JsonObject marker = new JsonObject();
        marker.addProperty("effect", BehemothMoon.MOD_ID + ":behemoth_moon");
        // EC re-applies it every tick; > 200 ticks so the HUD icon does not blink. Lingers ~11 s after the moon sets.
        marker.addProperty("duration_in_ticks", 220);
        marker.addProperty("amplifier", 0);
        marker.addProperty("ambient", true);
        marker.addProperty("visible", false);
        marker.addProperty("show_icon", true);
        JsonObject effectEntry = new JsonObject();
        effectEntry.add("filter", markerFilter);
        effectEntry.add("mob_effect", marker);
        effects.add(effectEntry);
        mobSettings.add("mob_effects", effects);

        JsonObject any = new JsonObject();
        any.addProperty("type", "corgilib:any");
        if (BMConfig.getB(BMConfig.BLOCK_SLEEPING)) {
            mobSettings.add("blocks_sleeping", any);
        } else {
            JsonObject never = new JsonObject();
            never.addProperty("type", "corgilib:flipped");
            never.add("condition_to_flip", any);
            mobSettings.add("blocks_sleeping", never);
        }
        root.add("mob_settings", mobSettings);

        // --- drops (none; rewards are handled in code) ---
        JsonObject drops = new JsonObject();
        drops.add("drop_enhancer", new JsonObject());
        root.add("drops", drops);

        return root;
    }

    /** The moon of Vesh: its sky, its sounds and what it brings are this mod's own (vesh/, client/fx/VeshCiel); here only what makes it a moon. */
    public static JsonObject vesh() {
        JsonObject root = build();
        JsonObject client = root.getAsJsonObject("client_settings");
        client.remove("sound_track");
        JsonObject colors = new JsonObject();
        colors.addProperty("moon_texture_color", "d01648");
        colors.addProperty("sky_light_color", "c0245c");
        client.add("color_settings", colors);
        client.addProperty("moon_size", 0.0); // (its own is drawn by VeshCiel)
        client.addProperty("moon_texture_location", "minecraft:textures/environment/moon_phases.png");
        JsonObject texts = new JsonObject();
        texts.add("name", text("behemothmoon.moon.behemothmoon.vesh_moon", "e0355f", false));
        texts.add("start_notification", notification("behemothmoon.vesh.lever", "e0355f", true));
        texts.add("end_notification", notification("behemothmoon.vesh.coucher", "a06a86", false));
        root.add("text_components", texts);
        JsonObject mobs = root.getAsJsonObject("mob_settings");
        mobs.add("mob_effects", new JsonArray());
        JsonObject any = new JsonObject();
        any.addProperty("type", "corgilib:any");
        mobs.add("blocks_sleeping", any);
        // (never by Enhanced Celestials' own draw: LuneVesh decides)
        JsonObject when = root.getAsJsonObject("dimension_chances").getAsJsonObject("minecraft:overworld");
        when.addProperty("chance", 0.0);
        return root;
    }

    private static JsonObject notification(String message, String color, boolean bold) {
        JsonObject notification = new JsonObject();
        notification.addProperty("type", "CHAT");
        notification.add("component", text(message, color, bold));
        return notification;
    }

    private static JsonObject text(String message, String color, boolean bold) {
        JsonObject component = new JsonObject();
        component.addProperty("key", message == null ? "" : message);
        JsonObject style = new JsonObject();
        style.addProperty("color", color);
        if (bold) {
            style.addProperty("bold", true);
        }
        component.add("style", style);
        return component;
    }

    private static String hex(String color) {
        return color == null ? "ffffff" : color.trim().replace("#", "").toLowerCase(Locale.ROOT);
    }
}
