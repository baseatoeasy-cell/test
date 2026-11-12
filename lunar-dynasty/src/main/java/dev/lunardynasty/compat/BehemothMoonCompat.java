package dev.lunardynasty.compat;

import dev.lunardynasty.LunarDynasty;
import java.lang.reflect.Method;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Talks to Behemoth Moon without a compile-time dependency (nothing is added to Behemoth Moon):
 * the moon state comes from dev.behemothmoon.world.MoonTracker#isBehemothActive(ServerLevel), looked up once.
 */
public final class BehemothMoonCompat {
    private static final String MOD = "behemothmoon";
    /** Persistent-data tags Behemoth Moon puts on the heavy hitters it spawns during the moon. */
    private static final String[] MOON_TAGS = {"behemothmoon_moon", "behemothmoon_night"};

    private static Method isActive;
    private static boolean looked;

    private BehemothMoonCompat() {
    }

    public static boolean isBehemothMoon(ServerLevel level) {
        if (!looked) {
            looked = true;
            try {
                Class<?> tracker = Class.forName("dev.behemothmoon.world.MoonTracker");
                isActive = tracker.getMethod("isBehemothActive", ServerLevel.class);
            } catch (Throwable t) {
                LunarDynasty.LOGGER.warn("Lunar Dynasty: Behemoth Moon's MoonTracker not found, the moon set bonus is disabled ({})", t.toString());
            }
        }
        if (isActive == null) {
            return false;
        }
        try {
            return (boolean) isActive.invoke(null, level);
        } catch (Throwable t) {
            return false;
        }
    }

    /** A Behemoth Moon monster: one of its own hostile mobs, or a heavy hitter it spawned during the moon. */
    public static boolean isBehemothMob(Entity entity) {
        if (!(entity instanceof Enemy)) {
            return false;
        }
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        if (key != null && MOD.equals(key.getNamespace())) {
            return true;
        }
        for (String tag : MOON_TAGS) {
            if (entity.getPersistentData().contains(tag)) {
                return true;
            }
        }
        return false;
    }
}
