package fr.arthagame.rottweilercompanions.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.arthagame.rottweilercompanions.RottweilerCompanions;
import fr.arthagame.rottweilercompanions.config.ClientConfig;
import net.minecraft.network.chat.Component;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Textes du menu. Si l'option « forceFrenchMenu » est active, on lit directement fr_fr.json
 * dans le jar (le menu est en français même si le jeu est en anglais) ; sinon on laisse
 * Minecraft traduire selon la langue du jeu.
 */
public final class FrenchText {
    private static Map<String, String> french;

    private FrenchText() {}

    private static Map<String, String> load() {
        if (french != null) return french;
        Map<String, String> map = new HashMap<>();
        String path = "/assets/" + RottweilerCompanions.MOD_ID + "/lang/fr_fr.json";
        try (InputStream in = FrenchText.class.getResourceAsStream(path)) {
            if (in != null) {
                JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                for (Map.Entry<String, JsonElement> e : json.entrySet()) map.put(e.getKey(), e.getValue().getAsString());
            }
        } catch (Exception ignored) {
            // en cas de problème on retombe sur la traduction normale du jeu
        }
        french = map;
        return map;
    }

    private static boolean forced() {
        try {
            return ClientConfig.FORCE_FRENCH_MENU.get();
        } catch (Exception e) {
            return true;
        }
    }

    public static Component tr(String key, Object... args) {
        if (forced()) {
            String pattern = load().get(key);
            if (pattern != null) {
                Object[] plain = new Object[args.length];
                for (int i = 0; i < args.length; i++) {
                    plain[i] = args[i] instanceof Component c ? c.getString() : String.valueOf(args[i]);
                }
                try {
                    return Component.literal(String.format(pattern, plain));
                } catch (Exception ignored) {
                    return Component.literal(pattern);
                }
            }
        }
        return Component.translatable(key, args);
    }
}
