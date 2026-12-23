package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * v2.27.0 - the ground shaking under the player (the Lava Golem's roar and blows): the view trembles, strong at first,
 * dying away. Only the camera moves; the player's aim does not.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class ScreenShake {

    private static float strength;
    private static int total;
    private static int left;

    private ScreenShake() {
    }

    public static void start(float s, int ticks) {
        if (s >= strength * left / Math.max(1, total)) {
            strength = s;
            total = Math.max(1, ticks);
            left = total;
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && left > 0 && !Minecraft.getInstance().isPaused()) {
            left--;
        }
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST) // (after what places the camera)
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        if (left <= 0) {
            return;
        }
        float t = (float) ((Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0) + event.getPartialTick());
        float k = strength * ((left - (float) event.getPartialTick()) / total);
        k = Math.max(0.0F, k);
        event.setPitch(event.getPitch() + (float) (Math.sin(t * 2.9) + Math.sin(t * 5.3) * 0.5) * k);
        event.setYaw(event.getYaw() + (float) (Math.sin(t * 3.7 + 1.3) + Math.sin(t * 6.1) * 0.4) * k * 0.7F);
        event.setRoll(event.getRoll() + (float) Math.sin(t * 4.3 + 0.7) * k * 0.9F);
    }
}
