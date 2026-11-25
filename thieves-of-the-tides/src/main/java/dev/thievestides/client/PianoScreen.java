package dev.thievestides.client;

import dev.thievestides.Songs;
import dev.thievestides.net.TidesNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** The piano's menu: five tunes to ask for, or silence. A keyboard whose keys move on their own. */
public class PianoScreen extends Screen {
    private static final int W = 220, H = 196;
    private final BlockPos pos;
    private int ticks;

    public PianoScreen(BlockPos pos) {
        super(Component.translatable("gui.thieves_tides.piano"));
        this.pos = pos;
    }

    public static void open(BlockPos pos) {
        Minecraft.getInstance().setScreen(new PianoScreen(pos));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        int x0 = (width - W) / 2, y0 = (height - H) / 2;
        for (int i = 0; i < Songs.PIANO.length; i++) {
            final int k = i;
            int len = Songs.PIANO[i] / 20;
            Component label = Component.translatable("song.thieves_tides.piano." + i)
                    .append(Component.literal(String.format("  %d:%02d", len / 60, len % 60)));
            addRenderableWidget(Button.builder(label, b -> choose(k)).bounds(x0 + 16, y0 + 58 + i * 22, W - 32, 18).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.thieves_tides.piano.stop"), b -> choose(-1))
                .bounds(x0 + W / 2 - 50, y0 + H - 24, 100, 16).build());
    }

    private void choose(int song) {
        TidesNetwork.pianoAction(pos, song);
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HARP.value(), 1.0F + song * 0.1F));
        onClose();
    }

    @Override
    public void tick() {
        ticks++;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        int x0 = (width - W) / 2, y0 = (height - H) / 2;
        float t = ticks + partial;
        PirateFrame.frame(g, x0, y0, W, H);
        PirateFrame.parchment(g, x0, y0, x0 + W, y0 + H);
        PirateFrame.heading(g, font, title, x0 + 8, y0 + 8, W - 16);
        // a keyboard: white keys, black keys, a few pressed in turn
        int kx = x0 + 14, ky = y0 + 22, kw = W - 28;
        g.fill(kx - 2, ky - 2, kx + kw + 2, ky + 26, 0xFF141016);
        int keys = 26;
        int key = kw / keys;
        for (int i = 0; i < keys; i++) {
            boolean down = (int) (t / 3 + i * 7) % 11 == 0;
            g.fill(kx + i * key, ky + (down ? 1 : 0), kx + (i + 1) * key - 1, ky + 24, down ? 0xFFD8CFB8 : 0xFFF2EEE2);
        }
        for (int i = 0; i < keys - 1; i++) {
            int n = i % 7;
            if (n == 2 || n == 6) continue;
            g.fill(kx + i * key + key * 2 / 3, ky, kx + (i + 1) * key + key / 3, ky + 14, 0xFF18141A);
        }
        g.fill(kx - 2, ky + 24, kx + kw + 2, ky + 26, PirateFrame.GOLD);
        PirateFrame.candle(g, x0 + 6, y0 + H - 22, t, 0);
        PirateFrame.candle(g, x0 + W - 10, y0 + H - 22, t, 3);
        super.render(g, mouseX, mouseY, partial);
    }
}
