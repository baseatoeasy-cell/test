package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;

/**
 * Nothing opens over the landing on Behemoon (v2.11.0): the Paliers mod opens its tier menu on its own when a player
 * arrives in a new dimension ("new dimension" banner) or changes dimension with a tier ready ("ready" banner). On
 * Behemoon those two are not opened, so the descent from the light ends on the Selenian Vale and not on a menu. The
 * menu still opens with its key or command, and the moon still counts as a visited dimension for Paliers (nothing is
 * changed in Paliers itself: this only declines to open that screen here).
 * <p>The same in the Memory of the Stone, where the player walks towards Khar'Zuul (Alexandre, 26/12).
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class QuietArrival {

    private static final String PALIERS_SCREEN = "dev.behemoon.paliers.client.PaliersScreen";
    /** Paliers' MenuPacket modes: 1 = a tier is ready (opened on a dimension change), 2 = a new dimension. */
    private static final int MODE_READY = 1, MODE_NEW_DIMENSION = 2;
    private static Field dataField, modeField;
    private static boolean broken;
    /** How many times it was not opened (read by the tests). */
    static int refuses;

    private QuietArrival() {
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        Screen screen = event.getNewScreen();
        if (screen == null || broken || !PALIERS_SCREEN.equals(screen.getClass().getName())) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !mc.level.dimension().equals(Behemoon.LEVEL) && !mc.level.dimension().equals(dev.behemothmoon.kharzuul.Revanche.MONDE)) {
            return;
        }
        int mode = mode(screen);
        if (mode == MODE_READY || mode == MODE_NEW_DIMENSION) {
            event.setCanceled(true);
            refuses++;
            BehemothMoon.LOGGER.info("[Behemoon] the Paliers menu (mode {}) was not opened over the arrival in {}", mode, mc.level.dimension().location());
        }
    }

    /** The mode the Paliers menu was opened with, or -1 if it cannot be read (then the menu opens as usual). */
    private static int mode(Screen screen) {
        try {
            if (dataField == null) {
                dataField = screen.getClass().getDeclaredField("data");
                dataField.setAccessible(true);
            }
            Object data = dataField.get(screen);
            if (data == null) {
                return -1;
            }
            if (modeField == null) {
                modeField = data.getClass().getField("mode");
            }
            return modeField.getInt(data);
        } catch (ReflectiveOperationException | RuntimeException e) {
            broken = true;
            BehemothMoon.LOGGER.warn("[Behemoon] could not read the Paliers menu mode, it will open as usual: {}", e.toString());
            return -1;
        }
    }
}
