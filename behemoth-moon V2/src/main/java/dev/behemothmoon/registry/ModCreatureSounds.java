package dev.behemothmoon.registry;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import dev.behemothmoon.BehemothMoon;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * v2.19.0 - the creatures' and the Vale's own sound events (Alexandre: every animal has its own sounds), listed in
 * /behemothmoon_creatures/sound_events.json by tools/sounds/creature_sounds.py and registered on ModSounds' register
 * before it is attached to the mod bus. Files and subtitles live in assets/behemothmoon/sounds.json.
 */
public final class ModCreatureSounds {

    private static final Map<String, RegistryObject<SoundEvent>> EVENTS = new HashMap<>();

    private ModCreatureSounds() {
    }

    /** Called from ModSounds' static block. */
    static void init() {
        try (var in = ModCreatureSounds.class.getResourceAsStream("/behemothmoon_creatures/sound_events.json")) {
            if (in == null) {
                return;
            }
            JsonArray arr = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray();
            for (var e : arr) {
                String name = e.getAsString();
                EVENTS.put(name, ModSounds.SOUNDS.register(name,
                        () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(BehemothMoon.MOD_ID, name))));
            }
        } catch (Exception ex) {
            BehemothMoon.LOGGER.error("Behemoth Moon: creature sound list unreadable", ex);
        }
    }

    /** A creature's sound of this kind, or null. */
    public static SoundEvent get(String species, String kind) {
        return byName("creature." + species + "." + kind);
    }

    /** A sound event of the mod by its full id or name, or null. */
    public static SoundEvent byName(String name) {
        String key = name.startsWith(BehemothMoon.MOD_ID + ":") ? name.substring(BehemothMoon.MOD_ID.length() + 1) : name;
        RegistryObject<SoundEvent> r = EVENTS.get(key);
        if (r != null && r.isPresent()) {
            return r.get();
        }
        return ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(BehemothMoon.MOD_ID, key));
    }
}
