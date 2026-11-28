package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.registry.MoonSets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/**
 * The pulse of the heliorite sword (v2.14.0, kit Héliorite): after a full-strength hit, a band of light runs along the
 * blade from the guard to the tip in 6 ticks. The item property behemothmoon:pulse (0.1 to 0.6, 0 at rest) picks one
 * of the six models made by tools/make_moon_items.py.
 */
public final class SwordPulse {

    private static final int FRAMES = 6;
    private static final Map<Integer, Long> STARTS = new HashMap<>();

    private SwordPulse() {
    }

    public static void start(int entity) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            STARTS.put(entity, mc.level.getGameTime());
        }
    }

    public static float value(LivingEntity entity) {
        if (entity == null || STARTS.isEmpty()) {
            return 0.0F;
        }
        Long start = STARTS.get(entity.getId());
        Minecraft mc = Minecraft.getInstance();
        if (start == null || mc.level == null) {
            return 0.0F;
        }
        float age = mc.level.getGameTime() - start + mc.getFrameTime();
        if (age < 0.0F || age >= FRAMES) {
            if (age >= FRAMES + 20) {
                STARTS.remove(entity.getId());
            }
            return 0.0F;
        }
        return ((int) age + 1) / 10.0F;
    }

    /** Called once the items exist (client setup). */
    public static void register() {
        ItemProperties.register(MoonSets.HELIORITE_SWORD.get(), BehemothMoon.id("pulse"), (stack, level, entity, seed) -> value(entity));
    }
}
