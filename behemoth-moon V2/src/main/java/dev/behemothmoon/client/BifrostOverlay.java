package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.world.BifrostTravel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The journey through the light, on screen (v2.8.0), like a Bifrost: during the ascent the view widens, streaks of
 * light rush down past you faster and faster and the screen fills with turquoise, then white; on arrival the white
 * fades away while a few last streaks slow down.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class BifrostOverlay {

    private static final int ARRIVAL_TICKS = 50;
    /** -1: nothing; 0: ascending; 1: arriving. */
    private static int mode = -1;
    /** When the phase began (wall clock: the player entity is replaced when the world changes). */
    private static long startMillis;

    private BifrostOverlay() {
    }

    public static void start(int newMode) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        if (newMode == 2) {
            BehemoonArrival.landed(); // landed on Behemoon (v2.10.0): the title, the fireflies
            return;
        }
        if (newMode == 3 || newMode == 4) {
            mode = -1; // set down above the Vale: the film of the arrival takes over the light (v2.11.0)
            BehemoonArrival.begin(newMode == 4); // 4: the very first time (v2.38.0)
            return;
        }
        mode = newMode;
        startMillis = System.currentTimeMillis();
    }

    /** Ticks since the current phase began (with the partial tick). */
    private static float age(float partial) {
        return (System.currentTimeMillis() - startMillis) / 50.0F;
    }

    /** How strong the light is on screen, 0..1. */
    private static float strength(float partial) {
        float t = age(partial);
        if (mode == 0) {
            float f = Mth.clamp(t / BifrostTravel.ASCENT_TICKS, 0.0F, 1.0F);
            return (float) Math.pow(f, 1.6);
        }
        if (mode == 1) {
            return 1.0F - Mth.clamp(t / ARRIVAL_TICKS, 0.0F, 1.0F);
        }
        return 0.0F;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        if (mode < 0 || Minecraft.getInstance().player == null) {
            return;
        }
        float partial = event.getPartialTick();
        float t = age(partial);
        // dying, changing world before the end, or a lost packet: give the screen back
        if (t > (mode == 0 ? BifrostTravel.ASCENT_TICKS + 100 : ARRIVAL_TICKS) || t < 0) {
            mode = -1;
            return;
        }
        float s = strength(partial);
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth();
        int h = g.guiHeight();
        // the glow: turquoise rising from below, turning white at the top of the light
        float white = mode == 0 ? Mth.clamp((t - BifrostTravel.ASCENT_TICKS * 0.6F) / (BifrostTravel.ASCENT_TICKS * 0.4F), 0.0F, 1.0F) : s;
        int top = argb(s * (0.55F + 0.45F * white), lerp(white, 0x5FE8D6, 0xFFFFFF));
        int bottom = argb(Math.min(1.0F, s * (0.85F + 0.15F * white)), lerp(white, 0x2FC8B8, 0xFFFFFF));
        g.fillGradient(0, 0, w, h, top, bottom);
        // streaks of light rushing down past the traveller (we rise), faster as the light speeds up
        int streaks = 46;
        float speed = mode == 0 ? 2.0F + t * 0.35F : Math.max(0.5F, 6.0F - t * 0.12F);
        float length = mode == 0 ? 18.0F + t * 1.6F : 24.0F;
        float alpha = mode == 0 ? Math.min(1.0F, 0.2F + t / BifrostTravel.ASCENT_TICKS) * (1.0F - white * 0.8F) : s * 0.8F;
        for (int i = 0; i < streaks; i++) {
            float seed = hash(i);
            int x = (int) (seed * w);
            float cycle = h + length;
            float y = ((t * speed * (0.6F + hash(i + 97) * 0.8F) + hash(i + 31) * cycle) % cycle) - length;
            int thickness = hash(i + 7) > 0.7F ? 2 : 1;
            int colour = hash(i + 13) > 0.5F ? 0xFFFFFF : 0xB8FFF4;
            g.fillGradient(x, (int) y, x + thickness, (int) (y + length), argb(0.0F, colour), argb(alpha, colour));
        }
    }

    /** The view widens as the light speeds up. */
    @SubscribeEvent
    public static void onFov(ComputeFovModifierEvent event) {
        if (mode < 0) {
            return;
        }
        float s = strength(Minecraft.getInstance().getFrameTime());
        event.setNewFovModifier(event.getNewFovModifier() * (1.0F + 0.35F * s));
    }

    private static float hash(int i) {
        int x = i * 374761393 + 668265263;
        x = (x ^ (x >>> 13)) * 1274126177;
        return ((x ^ (x >>> 16)) & 0xFFFF) / 65535.0F;
    }

    private static int lerp(float f, int a, int b) {
        int r = (int) Mth.lerp(f, (a >> 16) & 255, (b >> 16) & 255);
        int gr = (int) Mth.lerp(f, (a >> 8) & 255, (b >> 8) & 255);
        int bl = (int) Mth.lerp(f, a & 255, b & 255);
        return (r << 16) | (gr << 8) | bl;
    }

    private static int argb(float alpha, int rgb) {
        return ((int) (Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24) | (rgb & 0xFFFFFF);
    }
}
