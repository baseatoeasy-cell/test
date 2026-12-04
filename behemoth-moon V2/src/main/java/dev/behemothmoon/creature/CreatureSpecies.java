package dev.behemothmoon.creature;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.behemothmoon.BehemothMoon;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * v2.17.0 - what the mod knows of one creature of the DA's bestiary, on both sides: its GLB, size, orientation and
 * clips (names and durations read from the GLB by tools/creatures/import_creatures.py), and which clips it uses to
 * stand, walk and run. Read from /behemothmoon_creatures/&lt;id&gt;.json in the jar. The statistics are test bases,
 * not decided values.
 */
public final class CreatureSpecies {

    private static final Map<String, CreatureSpecies> ALL = new LinkedHashMap<>();

    public final String id;
    /** assets/behemothmoon/creatures/&lt;model&gt;.glb */
    public final String model;
    public final float width;
    public final float height;
    /** Render scale over the GLB's own (1 = as delivered) and a yaw turn (degrees) so that the head faces the walk. */
    public final float scale;
    public final float yaw;
    public final double health;
    public final double speed;
    public final double armor;
    public final double attack;
    public final String category;
    public final Map<String, Float> clips;
    public final String idle;
    public final String walk;
    public final String run;
    /** Ground speed (blocks per second) the walk / run clips were made for, at playback speed 1. */
    public final float walkSpeed;
    public final float runSpeed;
    public final String death;
    public final String hurt;
    /** Variants drawn by one entity (Valcorne: male, female, young): ids of other species files; empty otherwise. */
    public final java.util.List<String> variants;
    /** Weight of each variant when the creature appears without a given variant. */
    public final java.util.List<Integer> variantWeights;
    /** In water: breathes there and is not slowed by it (the swimmers of the bestiary). */
    public final boolean aquatic;

    private CreatureSpecies(String id, JsonObject o) {
        this.id = id;
        model = str(o, "model", id);
        width = (float) dbl(o, "width", 0.8);
        height = (float) dbl(o, "height", 1.0);
        scale = (float) dbl(o, "scale", 1.0);
        yaw = (float) dbl(o, "yaw", 0.0);
        health = dbl(o, "health", 10.0);
        speed = dbl(o, "speed", 0.25);
        armor = dbl(o, "armor", 0.0);
        attack = dbl(o, "attack", 0.0);
        category = str(o, "category", "creature");
        Map<String, Float> c = new LinkedHashMap<>();
        if (o.has("clips")) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("clips").entrySet()) {
                c.put(e.getKey(), e.getValue().getAsFloat());
            }
        }
        clips = Collections.unmodifiableMap(c);
        idle = str(o, "idle", "");
        walk = str(o, "walk", "");
        run = str(o, "run", "");
        walkSpeed = (float) dbl(o, "walk_speed", 1.0);
        runSpeed = (float) dbl(o, "run_speed", 3.0);
        death = str(o, "death", "");
        hurt = str(o, "hurt", "");
        java.util.List<String> v = new java.util.ArrayList<>();
        java.util.List<Integer> w = new java.util.ArrayList<>();
        if (o.has("variants")) {
            for (JsonElement e : o.getAsJsonArray("variants")) {
                if (e.isJsonObject()) {
                    v.add(e.getAsJsonObject().get("id").getAsString());
                    w.add(e.getAsJsonObject().has("weight") ? e.getAsJsonObject().get("weight").getAsInt() : 1);
                } else {
                    v.add(e.getAsString());
                    w.add(1);
                }
            }
        }
        variants = Collections.unmodifiableList(v);
        variantWeights = Collections.unmodifiableList(w);
        aquatic = o.has("aquatic") && o.get("aquatic").getAsBoolean();
    }

    public float duration(String clip) {
        return clips.getOrDefault(clip, 0.0F);
    }

    public static CreatureSpecies get(String id) {
        synchronized (ALL) {
            return ALL.computeIfAbsent(id, CreatureSpecies::load);
        }
    }

    private static CreatureSpecies load(String id) {
        String path = "/behemothmoon_creatures/" + id + ".json";
        try (InputStream in = CreatureSpecies.class.getResourceAsStream(path)) {
            if (in == null) {
                BehemothMoon.LOGGER.error("Behemoth Moon: no creature file {}", path);
                return new CreatureSpecies(id, new JsonObject());
            }
            JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            return new CreatureSpecies(id, o);
        } catch (Exception e) {
            BehemothMoon.LOGGER.error("Behemoth Moon: could not read the creature file {}", path, e);
            return new CreatureSpecies(id, new JsonObject());
        }
    }

    private static String str(JsonObject o, String k, String d) {
        return o.has(k) ? o.get(k).getAsString() : d;
    }

    private static double dbl(JsonObject o, String k, double d) {
        return o.has(k) ? o.get(k).getAsDouble() : d;
    }
}
