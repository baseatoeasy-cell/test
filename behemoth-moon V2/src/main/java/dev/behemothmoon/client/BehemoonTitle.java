package dev.behemothmoon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.behemothmoon.BehemothMoon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The title of Behemoon (v2.10.0), shown when a traveller lands on the moon: the name in the mod's own lettering
 * (tools/make_behemoon_title.py), which slowly appears, stays a few seconds and fades, with the subtitle under it.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class BehemoonTitle {

    private static final ResourceLocation TITLE = BehemothMoon.id("textures/gui/behemoon_title.png");
    private static final float IN = 1.2F, HOLD = 4.0F, OUT = 1.8F;
    private static long start = -1L;

    private BehemoonTitle() {
    }

    /** The notes of the arrival (a slow rising chord on the chimes): when (seconds) and pitch. */
    private static final float[][] CHORD = {{0.0F, 0.75F}, {0.45F, 0.94F}, {0.9F, 1.12F}, {1.5F, 1.5F}, {2.3F, 1.26F}};
    private static int played;

    public static void show() {
        start = dev.behemothmoon.client.cinema.CinemaClient.millis();
        played = 0;
    }

    /** Fireflies rise around you as you set foot on the moon (v2.11.0). */
    public static void fireflies() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            net.minecraft.util.RandomSource random = mc.level.getRandom();
            for (int i = 0; i < 40; i++) {
                double a = random.nextDouble() * Math.PI * 2.0, r = 1.5 + random.nextDouble() * 3.0;
                mc.level.addParticle(dev.behemothmoon.registry.ModParticles.FIREFLY.get(), mc.player.getX() + Math.cos(a) * r,
                        mc.player.getY() + random.nextDouble() * 0.6, mc.player.getZ() + Math.sin(a) * r,
                        Math.cos(a) * 0.01, 0.02 + random.nextDouble() * 0.03, Math.sin(a) * 0.01);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        draw(event.getGuiGraphics());
    }

    public static boolean shown() {
        return start >= 0L && (dev.behemothmoon.client.cinema.CinemaClient.millis() - start) / 1000.0F < IN + HOLD + OUT;
    }

    /** (v2.38.0: also drawn by the film's own screen) */
    public static void draw(GuiGraphics g) {
        if (start < 0L) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float t = (dev.behemothmoon.client.cinema.CinemaClient.millis() - start) / 1000.0F;
        if (t > IN + HOLD + OUT || mc.player == null) {
            start = -1L;
            return;
        }
        while (played < CHORD.length && t >= CHORD[played][0]) {
            mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                    net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), CHORD[played][1], 0.55F));
            if (played == 0) {
                mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 0.9F));
            }
            played++;
        }
        float alpha = t < IN ? t / IN : t < IN + HOLD ? 1.0F : 1.0F - (t - IN - HOLD) / OUT;
        alpha = Mth.clamp(alpha, 0.0F, 1.0F);
        alpha = alpha * alpha * (3.0F - 2.0F * alpha);
        int sw = g.guiWidth();
        int sh = g.guiHeight();
        float grow = 0.94F + 0.06F * Mth.clamp(t / (IN + HOLD), 0.0F, 1.0F);
        int w = (int) (Math.min(sw * 0.66F, 560.0F) * grow);
        int h = w / 4;
        int x = (sw - w) / 2;
        int y = (int) (sh * 0.27F) - h / 2;
        mc.getTextureManager().getTexture(TITLE).setFilter(true, false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(1.0F, 1.0F, 1.0F, alpha);
        g.blit(TITLE, x, y, w, h, 0.0F, 0.0F, 1024, 256, 1024, 256);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        if (alpha > 0.05F) {
            Component sub = Component.translatable("behemothmoon.bifrost.arrived_subtitle");
            int a = (int) (alpha * 255.0F) << 24;
            g.drawCenteredString(mc.font, sub, sw / 2, y + h - 2, a | 0xC9F7EF);
        }
        RenderSystem.disableBlend();
    }
}
