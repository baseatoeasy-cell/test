package dev.thievestides.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** The look shared by Tortuga's screens: a dark timber frame studded with gold, parchment, candles that flicker. */
public final class PirateFrame {
    public static final int INK = 0xFF2E1C10, FADED = 0xFF6E5236, RED = 0xFF8E1E1A, GOLD = 0xFFD8A93C, GREEN = 0xFF2F6B2A;

    private PirateFrame() {}

    public static void frame(GuiGraphics g, int x0, int y0, int w, int h) {
        g.fill(x0 - 8, y0 - 8, x0 + w + 8, y0 + h + 8, 0xFF1E120A);
        g.fill(x0 - 6, y0 - 6, x0 + w + 6, y0 + h + 6, 0xFF4A2C16);
        for (int i = 0; i < w + 12; i += 6) g.fill(x0 - 6 + i, y0 - 6, x0 - 5 + i, y0 + h + 6, 0x22000000);
        g.fill(x0 - 2, y0 - 2, x0 + w + 2, y0 + h + 2, GOLD);
        g.fill(x0 - 1, y0 - 1, x0 + w + 1, y0 + h + 1, 0xFF7A5420);
        for (int[] c : new int[][]{{x0 - 5, y0 - 5}, {x0 + w + 2, y0 - 5}, {x0 - 5, y0 + h + 2}, {x0 + w + 2, y0 + h + 2},
                {x0 + w / 2, y0 - 5}, {x0 + w / 2, y0 + h + 2}}) {
            g.fill(c[0], c[1], c[0] + 3, c[1] + 3, GOLD);
            g.fill(c[0] + 1, c[1] + 1, c[0] + 2, c[1] + 2, 0xFFFFE08A);
        }
    }

    public static void parchment(GuiGraphics g, int x0, int y0, int x1, int y1) {
        g.fill(x0, y0, x1, y1, 0xFFE6D3A6);
        for (int i = 0; i < 40; i++) {
            int sx = x0 + (i * 53) % Math.max(1, x1 - x0 - 4), sy = y0 + 4 + (i * 29) % Math.max(1, y1 - y0 - 8);
            g.fill(sx, sy, sx + 2, sy + 1, 0x18603818);
        }
        g.fill(x0, y1 - 3, x1, y1, 0xFFC9AE78);
    }

    /** A night sky over the sea moving (the portrait's background). */
    public static void night(GuiGraphics g, int x0, int y0, int x1, int y1, float t, int ticks) {
        int h = y1 - y0;
        for (int y = y0; y < y1; y++) {
            float k = (y - y0) / (float) h;
            int r = (int) (12 + k * 46), gg = (int) (14 + k * 16), b = (int) (34 + k * 30);
            g.fill(x0, y, x1, y + 1, 0xFF000000 | r << 16 | gg << 8 | b);
        }
        for (int i = 0; i < 14; i++) {
            int sx = x0 + 6 + (i * 37) % Math.max(1, x1 - x0 - 12), sy = y0 + 6 + (i * 23) % 60;
            if (((ticks / 7) + i) % 9 != 0) g.fill(sx, sy, sx + 1, sy + 1, 0xFFE8E4C8);
        }
        int sea = y1 - 44;
        for (int x = x0; x < x1; x++) {
            int h1 = (int) (Math.sin(x * 0.16 + t * 0.12) * 2.2 + Math.sin(x * 0.05 - t * 0.05) * 2.0);
            g.fill(x, sea + h1, x + 1, y1, 0xFF14304A);
            g.fill(x, sea + h1, x + 1, sea + h1 + 1, 0xFF5E86A6);
        }
    }

    public static void candle(GuiGraphics g, int x, int y, float t, int seed) {
        g.fill(x, y, x + 4, y + 12, 0xFFEEE2C0);
        g.fill(x - 2, y + 12, x + 6, y + 14, 0xFF6A4A20);
        float f = (float) (Math.sin(t * 0.9 + seed) * 0.5 + Math.sin(t * 2.3 + seed * 2) * 0.5);
        int h = 4 + Math.round(f * 1.5F);
        int dx = Math.round((float) Math.sin(t * 0.7 + seed) * 0.8F);
        g.fill(x + 1 + dx, y - h - 1, x + 3 + dx, y, 0xFFFFB030);
        g.fill(x + 1 + dx, y - h + 1, x + 3 + dx, y - 1, 0xFFFFF0A0);
        g.fill(x - 3, y - h - 3, x + 7, y + 2, 0x18FFC060);
    }

    public static void nameplate(GuiGraphics g, Font font, Component name, int cx, int y) {
        Component n = name.copy().withStyle(ChatFormatting.BOLD);
        int nw = font.width(n) + 10;
        int nx = cx - nw / 2;
        g.fill(nx - 1, y - 1, nx + nw + 1, y + 13, 0xFF3A2410);
        g.fill(nx, y, nx + nw, y + 12, GOLD);
        g.drawString(font, n, nx + 5, y + 2, 0xFF2A1808, false);
    }

    public static void heading(GuiGraphics g, Font font, Component c, int x, int y, int w) {
        Component h = c.copy().withStyle(ChatFormatting.BOLD);
        g.drawString(font, h, x + (w - font.width(h)) / 2, y, RED, false);
        int lw = (w - font.width(h)) / 2 - 8;
        if (lw > 4) {
            g.fill(x, y + 4, x + lw, y + 5, 0x608E1E1A);
            g.fill(x + w - lw, y + 4, x + w, y + 5, 0x608E1E1A);
        }
    }

    public static int text(GuiGraphics g, Font font, Component c, int x, int y, int w, int color) {
        for (FormattedCharSequence line : font.split(c, w)) {
            g.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }
}
