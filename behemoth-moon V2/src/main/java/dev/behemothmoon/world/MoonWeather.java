package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Only day and night on Behemoon (v2.15.0, asked by Alexandre): the moon shares the Overworld's weather (as every
 * dimension does), so when it rains down there its sky would darken and its light fall. Its rain and thunder are
 * held at zero, on the server and on each client; its biomes have no precipitation either.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class MoonWeather {

    private MoonWeather() {
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            clear(event.level);
        }
    }

    public static void clear(Level level) {
        if (level != null && level.dimension().equals(Behemoon.LEVEL) && (level.getRainLevel(1.0F) > 0.0F || level.getThunderLevel(1.0F) > 0.0F)) {
            level.setRainLevel(0.0F);
            level.setThunderLevel(0.0F);
        }
    }
}
