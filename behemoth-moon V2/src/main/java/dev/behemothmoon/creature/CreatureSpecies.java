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
    /** v2.21.1 - armour toughness and knockback resistance (the Dragon). */
    public final double toughness, knockback;
    public final double attack;
    public final String category;
    /** v2.21.0 - experience given when a player kills it: [min, max]. */
    public final int[] xp;
    public final Map<String, Float> clips;
    public final String idle;
    /** v2.44.0 - at peace, its weapons put away: rest, walk, run, then drawing and putting away, still and on the move (null: always armed). */
    public final String[] peace;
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
    /** v2.18.0 - the behaviour block of the species file (movement kind, routine actions, reactions): see CreatureBrain. */
    public final JsonObject behavior;
    /** v2.18.0 - ground speed over the sheet's clip speed (Lynx: faster, its clips play faster to keep the feet planted). */
    public final float speedFactor;
    /** v2.18.0 - pose corrections added over some clips (bone, local axis, angle), e.g. the dragon's wings in flight. */
    public final java.util.List<Correction> corrections;
    /** v2.19.0 - effect points along some clips: [time, x, y, z, dx, dy, dz] in model space (+Z ahead), e.g. the mouth. */
    public final Map<String, float[][]> fx;
    private final JsonObject sounds;

    /** A local rotation of one bone, added over the listed clips; a ramp fades it in or out along a clip. */
    public static final class Correction {
        public final java.util.Set<String> clips;
        public final String bone;
        public final float ax, ay, az, angle;
        public final Map<String, String> ramp;

        Correction(JsonObject o) {
            java.util.Set<String> c = new java.util.HashSet<>();
            o.getAsJsonArray("clips").forEach(e -> c.add(e.getAsString()));
            clips = c;
            bone = o.get("bone").getAsString();
            var a = o.getAsJsonArray("axis");
            float x = a.get(0).getAsFloat(), y = a.get(1).getAsFloat(), z = a.get(2).getAsFloat();
            float l = (float) Math.sqrt(x * x + y * y + z * z);
            ax = x / l; ay = y / l; az = z / l;
            angle = (float) Math.toRadians(o.get("angle").getAsDouble());
            Map<String, String> r = new java.util.HashMap<>();
            if (o.has("ramp")) {
                o.getAsJsonObject("ramp").entrySet().forEach(e -> r.put(e.getKey(), e.getValue().getAsString()));
            }
            ramp = r;
        }

        /** Weight of the correction at this time of the clip (1, or a ramp in / out). */
        public float weight(String clip, float time, float duration) {
            String r = ramp.get(clip);
            float f = duration > 0.0F ? Math.min(1.0F, Math.max(0.0F, time / duration)) : 1.0F;
            return "in".equals(r) ? f : "out".equals(r) ? 1.0F - f : 1.0F;
        }
    }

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
        toughness = dbl(o, "toughness", 0.0);
        knockback = dbl(o, "knockback_resistance", 0.0);
        attack = dbl(o, "attack", 0.0);
        category = str(o, "category", "creature");
        if (o.has("xp") && o.get("xp").isJsonArray()) {
            xp = new int[]{o.getAsJsonArray("xp").get(0).getAsInt(), o.getAsJsonArray("xp").get(1).getAsInt()};
        } else {
            // as the Overworld: animals 1-3, hunters 3-5, the Dragon like a guardian of its land
            xp = switch (id) {
                case "dragon_de_jade" -> new int[]{40, 50};
                case "lynx_du_val" -> new int[]{3, 5};
                default -> "monster".equals(category) ? new int[]{5, 5} : new int[]{1, 3};
            };
        }
        Map<String, Float> c = new LinkedHashMap<>();
        if (o.has("clips")) {
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("clips").entrySet()) {
                c.put(e.getKey(), e.getValue().getAsFloat());
            }
        }
        // v2.36.0 - the same clip played at another pace (a long wind-up shortened, a recovery cut): [time, time in the source]
        Map<String, Warp> wp = new java.util.HashMap<>();
        if (o.has("warps")) {
            for (var e : o.getAsJsonObject("warps").entrySet()) {
                var a = e.getValue().getAsJsonArray();
                var keys = a.get(1).getAsJsonArray();
                float[] t = new float[keys.size()], src = new float[keys.size()];
                for (int i = 0; i < t.length; i++) {
                    t[i] = keys.get(i).getAsJsonArray().get(0).getAsFloat();
                    src[i] = keys.get(i).getAsJsonArray().get(1).getAsFloat();
                }
                wp.put(e.getKey(), new Warp(a.get(0).getAsString(), t, src));
                c.put(e.getKey(), t[t.length - 1]);
            }
        }
        warps = Collections.unmodifiableMap(wp);
        clips = Collections.unmodifiableMap(c);
        idle = str(o, "idle", "");
        if (o.has("behavior") && o.getAsJsonObject("behavior").has("peace")) {
            var q = o.getAsJsonObject("behavior").getAsJsonArray("peace");
            peace = new String[q.size()];
            for (int i = 0; i < peace.length; i++) {
                peace[i] = q.get(i).getAsString();
            }
        } else {
            peace = null;
        }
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
        behavior = o.has("behavior") ? o.getAsJsonObject("behavior") : new JsonObject();
        speedFactor = (float) dbl(o, "speed_factor", 1.0);
        java.util.List<Correction> cs = new java.util.ArrayList<>();
        if (o.has("corrections")) {
            for (JsonElement e : o.getAsJsonArray("corrections")) {
                cs.add(new Correction(e.getAsJsonObject()));
            }
        }
        corrections = Collections.unmodifiableList(cs);
        Map<String, float[][]> f = new java.util.HashMap<>();
        if (o.has("fx")) {
            for (var e : o.getAsJsonObject("fx").entrySet()) {
                var arr = e.getValue().getAsJsonArray();
                float[][] rows = new float[arr.size()][];
                for (int i = 0; i < rows.length; i++) {
                    var r = arr.get(i).getAsJsonArray();
                    rows[i] = new float[r.size()];
                    for (int k = 0; k < r.size(); k++) {
                        rows[i][k] = r.get(k).getAsFloat();
                    }
                }
                f.put(e.getKey(), rows);
            }
        }
        fx = f;
        sounds = o.has("sounds") ? o.getAsJsonObject("sounds") : new JsonObject();
        fireImmune = o.has("fire_immune") && o.get("fire_immune").getAsBoolean();
        Map<String, float[][]> rm = new java.util.HashMap<>();
        if (o.has("root_motion")) {
            for (var e : o.getAsJsonObject("root_motion").entrySet()) {
                var arr = e.getValue().getAsJsonArray();
                float[][] rows = new float[arr.size()][];
                for (int i = 0; i < rows.length; i++) {
                    var r = arr.get(i).getAsJsonArray();
                    rows[i] = new float[]{r.get(0).getAsFloat(), r.get(1).getAsFloat(), r.get(2).getAsFloat(), r.get(3).getAsFloat()};
                }
                rm.put(e.getKey(), rows);
            }
        }
        rootMotion = rm;
    }

    /** v2.25.0 - the Legion: immune to lava, fire and the Scarlet Magma (Alexandre). */
    public final boolean fireImmune;
    /** v2.25.0 - the root's travel some clips carried (taken out of the clip, applied by the server): [t, x, y, z]. */
    private final Map<String, float[][]> rootMotion;

    public float[][] root(String clip) {
        return rootMotion.get(clip);
    }

    /** The root's travel at time t of a clip, from its start, in model space (+Z ahead): {x, y, z}, or null. */
    public float[] rootAt(String clip, float t) {
        float[][] rows = rootMotion.get(clip);
        if (rows == null || rows.length == 0) {
            return null;
        }
        int k = 0;
        while (k < rows.length - 2 && rows[k + 1][0] < t) {
            k++;
        }
        float[] a = rows[k], b = rows[Math.min(k + 1, rows.length - 1)];
        float f = b[0] == a[0] ? 0.0F : Math.max(0.0F, Math.min(1.0F, (t - a[0]) / (b[0] - a[0])));
        return new float[]{(a[1] + (b[1] - a[1]) * f) * scale, (a[2] + (b[2] - a[2]) * f) * scale, (a[3] + (b[3] - a[3]) * f) * scale};
    }

    /** v2.36.0 - a clip made of another one at its own pace. */
    public static final class Warp {
        public final String source;
        private final float[] t, src;

        Warp(String source, float[] t, float[] src) {
            this.source = source;
            this.t = t;
            this.src = src;
        }

        public float at(float time) {
            int k = 0;
            while (k < t.length - 2 && t[k + 1] <= time) {
                k++;
            }
            float d = t[k + 1] - t[k];
            float f = d <= 0.0F ? 1.0F : Math.max(0.0F, Math.min(1.0F, (time - t[k]) / d));
            return src[k] + (src[k + 1] - src[k]) * f;
        }
    }

    public final Map<String, Warp> warps;

    /** The clip of the model a clip name stands for. */
    public String source(String clip) {
        Warp w = warps.get(clip);
        return w == null ? clip : w.source;
    }

    /** The time in the model's clip. */
    public float sourceTime(String clip, float time) {
        Warp w = warps.get(clip);
        return w == null ? time : w.at(time);
    }

    public float duration(String clip) {
        return clips.getOrDefault(clip, 0.0F);
    }

    /** The effect point of a clip at time t (interpolated), or null: {x, y, z, dx, dy, dz} in model space. */
    public float[] fxAt(String clip, float t) {
        float[][] rows = fx.get(clip);
        if (rows == null && clip.indexOf('@') > 0) {
            int at = clip.indexOf('@');
            Warp w = warps.get(clip.substring(0, at));
            if (w != null) {
                rows = fx.get(w.source + clip.substring(at));
                t = w.at(t);
            }
        }
        if (rows == null || rows.length == 0) {
            return null;
        }
        int k = 0;
        while (k < rows.length - 2 && rows[k + 1][0] < t) {
            k++;
        }
        float[] a = rows[k], b = rows[Math.min(k + 1, rows.length - 1)];
        float f = b[0] == a[0] ? 0.0F : Math.max(0.0F, Math.min(1.0F, (t - a[0]) / (b[0] - a[0])));
        float[] out = new float[6];
        for (int i = 0; i < 6; i++) {
            out[i] = (a[i + 1] + (b[i + 1] - a[i + 1]) * f) * (i < 3 ? scale : 1.0F);
        }
        return out;
    }

    /** v2.19.0 - the "sounds" block of the species file (events by kind, clip times, ambient interval). */
    public JsonObject behaviorSounds() {
        return sounds;
    }

    public boolean has(String clip) {
        return clip != null && !clip.isEmpty() && clips.containsKey(clip);
    }

    /** The behaviour's movement kind: ground (default), swim, hover, glide (perches and glides) or flyer (walks and flies). */
    public String move() {
        return behavior.has("move") ? behavior.get("move").getAsString() : aquatic ? "swim" : "ground";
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
