package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;

/**
 * The landing on Behemoon, as a short film (v2.11.0). The light sets the traveller down from high above the Selenian
 * Vale; on screen:
 * <ol>
 * <li>the white of the light holds as long as the world is loading (nothing is missed behind the loading screen);</li>
 * <li>then it slowly opens on the Vale seen from the sky, a few last streaks of light slowing down, the music of the
 * Vale rising;</li>
 * <li>"Behemoon" appears in the mod's lettering with its chord while the traveller comes down;</li>
 * <li>bars at the top and bottom of the screen and no hotbar, hearts, crosshair or hand for the whole descent;</li>
 * <li>on the altar, fireflies rise around the traveller and the screen comes back.</li>
 * </ol>
 * Chat, subtitles and the debug screen stay. Coming home keeps the former light (BifrostOverlay).
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class BehemoonArrival {

    /** Seconds: the white holds, then fades; the music starts; the title appears. */
    private static final float HOLD = 0.4F, FADE = 3.2F, MUSIC_AT = 0.5F, TITLE_AT = 2.2F;
    /** Seconds for the bars to slide in or out. */
    private static final float BARS = 1.2F;
    /** If the landing never comes (a lost packet), the film ends by itself. */
    private static final float GIVE_UP = 45.0F;
    /** What stays on screen during the descent. */
    private static final Set<ResourceLocation> KEPT = Set.of(VanillaGuiOverlay.VIGNETTE.id(), VanillaGuiOverlay.CHAT_PANEL.id(),
            VanillaGuiOverlay.SUBTITLES.id(), VanillaGuiOverlay.DEBUG_TEXT.id(), VanillaGuiOverlay.FPS_GRAPH.id(),
            VanillaGuiOverlay.PLAYER_LIST.id(), VanillaGuiOverlay.TITLE_TEXT.id(), VanillaGuiOverlay.SLEEP_FADE.id());

    /** -1: nothing; 0: waiting for the world (white); 1: descending; 2: landed (the bars go away). */
    private static int stage = -1;
    /** Wall clock (the player entity is replaced when the world changes) of the start of the stage. */
    private static long since;
    private static boolean music, title;

    private BehemoonArrival() {
    }

    /** The light has set the traveller above the Vale (server: right after the change of world). */
    public static void begin() {
        begin(false);
    }

    /** v2.38.0 - the very first journey: the same descent, at dawn, without title nor music: they belong to the film that follows. */
    private static boolean first;

    public static void begin(boolean firstJourney) {
        first = firstJourney;
        stage = 0;
        since = dev.behemothmoon.client.cinema.CinemaClient.millis();
        music = first;
        title = first;
    }

    /** Coming down for the first time (the film of the arrival follows). */
    public static boolean first() {
        return first && stage >= 0;
    }

    /** The hour of that descent: the day breaks over the Vale. */
    public static long dawn() {
        return 22900L + (long) (stage == 1 ? Math.min(700.0F, seconds() * 55.0F) : 0.0F);
    }

    /** The film takes the screen over. */
    public static void handOver() {
        stage = -1;
        first = false;
    }

    /** The traveller stands on the altar. */
    public static void landed() {
        title = title && !first;
        first = false;
        if (stage < 0 || stage == 2) {
            BehemoonTitle.show(); // no film (a former client state): at least the title
            BehemoonTitle.fireflies();
            return;
        }
        if (!title) {
            BehemoonTitle.show();
        }
        BehemoonTitle.fireflies();
        stage = 2;
        since = dev.behemothmoon.client.cinema.CinemaClient.millis();
    }

    public static boolean active() {
        return stage >= 0 || dev.behemothmoon.client.cinema.CinemaClient.active() || BehemoonTitle.shown();
    }

    /** For the test captures (SkyShots): the stage of the film and the seconds since it began. */
    static int filmStage() {
        return stage;
    }

    static float filmSeconds() {
        return seconds();
    }

    private static float seconds() {
        return (dev.behemothmoon.client.cinema.CinemaClient.millis() - since) / 1000.0F;
    }

    /**
     * The world is not shown yet: no world, or a screen over it (the game's loading screen, or a mod's "loading chunks"
     * screen: v2.11.2, Alexandre heard the title and the advancement behind such a black screen), or the ground under
     * the traveller not yet received.
     */
    private static boolean loading(Minecraft mc) {
        if (mc.level == null || mc.player == null || mc.screen != null || !mc.level.dimension().equals(Behemoon.LEVEL)) {
            return true;
        }
        int cx = mc.player.getBlockX() >> 4, cz = mc.player.getBlockZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!mc.level.getChunkSource().hasChunk(cx + dx, cz + dz)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Wall clock since the world has been shown without a break (the film waits a little: some screens flicker). */
    private static long shownSince;

    /** 0..1: how white the screen is. */
    private static float white() {
        if (stage == 0) {
            return 1.0F;
        }
        if (stage == 1) {
            float f = Mth.clamp((seconds() - HOLD) / FADE, 0.0F, 1.0F);
            return 1.0F - f * f * (3.0F - 2.0F * f);
        }
        return 0.0F;
    }

    /** 0..1: how far the bars have slid in. */
    private static float bars() {
        if (stage == 0 || stage == 1) {
            return 1.0F;
        }
        if (stage == 2) {
            float f = 1.0F - Mth.clamp(seconds() / BARS, 0.0F, 1.0F);
            return f * f * (3.0F - 2.0F * f);
        }
        return 0.0F;
    }

    /** The film goes on even with the screen hidden (F1). */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (stage < 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (event.phase == TickEvent.Phase.START) {
            // the world still loading behind the white: the traveller waits up there (the game moves the player even
            // under the loading screen, and the descent would be over before the light opens)
            if (stage == 0 && mc.player != null) {
                mc.player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            }
            return;
        }
        float t = seconds();
        if (stage == 0) {
            if (loading(mc)) {
                shownSince = 0L;
            } else if (shownSince == 0L) {
                shownSince = dev.behemothmoon.client.cinema.CinemaClient.millis();
            }
            if (shownSince != 0L && dev.behemothmoon.client.cinema.CinemaClient.millis() - shownSince > 700L) {
                stage = 1; // the world is there, for good: the light opens on it
                since = dev.behemothmoon.client.cinema.CinemaClient.millis();
                shownSince = 0L;
            } else if (t > GIVE_UP) {
                stage = -1;
            }
            return;
        }
        if (stage == 1) {
            if (!music && t >= MUSIC_AT) {
                music = true;
                try {
                    mc.getMusicManager().stopPlaying();
                    mc.getMusicManager().startPlaying(new Music(SoundEvents.MUSIC_BIOME_CHERRY_GROVE, 12000, 24000, false));
                } catch (RuntimeException e) {
                    BehemothMoon.LOGGER.debug("[Behemoon] no arrival music: {}", e.toString());
                }
            }
            if (!title && t >= TITLE_AT) {
                title = true;
                BehemoonTitle.show();
            }
            if (t > GIVE_UP || mc.level == null || !mc.level.dimension().equals(Behemoon.LEVEL)) {
                stage = 2;
                since = dev.behemothmoon.client.cinema.CinemaClient.millis();
            }
        } else if (stage == 2 && t > BARS) {
            stage = -1;
        }
    }

    /** Below the title (EventPriority.HIGH: drawn first, the title goes over it). */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderGui(RenderGuiEvent.Post event) {
        if (stage < 0) {
            return;
        }
        float t = seconds();
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth();
        int h = g.guiHeight();
        // the bars of the film
        float b = bars();
        if (b > 0.0F) {
            int bar = Math.round(h * 0.085F * b);
            g.fill(0, 0, w, bar, 0xF0000000);
            g.fill(0, h - bar, w, h, 0xF0000000);
        }
        // the white of the light, opening on the Vale, and its last streaks slowing down
        float white = white();
        if (white > 0.001F) {
            g.fillGradient(0, 0, w, h, argb(white, 0xFFFFFF), argb(white, 0xE6FFFA));
            float alpha = Math.min(1.0F, white * 1.6F) * 0.8F;
            // how far the streaks have run: fast while waiting, then slowing down to a drift as the light opens
            float run = stage == 0 ? t * 6.0F : t < 3.5F ? 6.0F * t - 0.8F * t * t : 11.2F + 0.4F * (t - 3.5F);
            for (int i = 0; i < 40; i++) {
                int x = (int) (hash(i) * w);
                float length = 18.0F + hash(i + 3) * 18.0F;
                float cycle = h + length;
                float y = ((run * 20.0F * (0.6F + hash(i + 97) * 0.8F) + hash(i + 31) * cycle) % cycle) - length;
                int colour = hash(i + 13) > 0.5F ? 0xFFFFFF : 0x9FF5EA;
                g.fillGradient(x, (int) y, x + 1, (int) (y + length), argb(0.0F, colour), argb(alpha, colour));
            }
        }
    }

    /** No hotbar, hearts or crosshair during the descent: only the Vale. */
    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Pre event) {
        if ((stage == 0 || stage == 1) && !KEPT.contains(event.getOverlay().id())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (stage == 0 || stage == 1) {
            event.setCanceled(true);
        }
    }

    /** The view, widened by the light, narrows back slowly as it opens. */
    @SubscribeEvent
    public static void onFov(ComputeFovModifierEvent event) {
        if (stage == 0 || stage == 1) {
            event.setNewFovModifier(event.getNewFovModifier() * (1.0F + 0.25F * white()));
        }
    }

    private static float hash(int i) {
        int x = i * 374761393 + 668265263;
        x = (x ^ (x >>> 13)) * 1274126177;
        return ((x ^ (x >>> 16)) & 0xFFFF) / 65535.0F;
    }

    private static int argb(float alpha, int rgb) {
        return ((int) (Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24) | (rgb & 0xFFFFFF);
    }
}
