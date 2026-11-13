package dev.thievestides.ship;

import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/** A slowly turning wind, the same for the whole world. Sailing downwind is faster. */
public final class Wind {
    private Wind() {}

    /** Direction the wind blows towards, in degrees (Minecraft yaw convention). */
    public static float direction(Level level) {
        double t = level.getGameTime() / 6000.0;
        return (float) Mth.wrapDegrees(Math.toDegrees(t * 0.9 + Math.sin(t * 0.37) * 1.3));
    }

    /** 0.6 against the wind, 1.0 with the wind behind. */
    public static double factor(Level level, float heading) {
        double diff = Math.toRadians(Mth.wrapDegrees(heading - direction(level)));
        return 0.8 + 0.2 * Math.cos(diff);
    }
}
