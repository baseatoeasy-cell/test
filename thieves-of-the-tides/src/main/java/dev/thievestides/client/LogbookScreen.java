package dev.thievestides.client;

import dev.thievestides.Standing;
import dev.thievestides.net.TidesNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** The captain's logbook: the pirates' grudge, the next raid, and the Navy's opinion, on a page of parchment. */
public class LogbookScreen extends Screen {
    private static final int W = 256, H = 196;
    private static final int INK = 0xFF3A2614, FADED = 0xFF6E5236, RED = 0xFF8E1E1A, BLUE = 0xFF1E3A78;
    private final TidesNetwork.Logbook data;

    public LogbookScreen(TidesNetwork.Logbook data) {
        super(Component.translatable("gui.thieves_tides.logbook"));
        this.data = data;
    }

    public static void open(TidesNetwork.Logbook data) {
        Minecraft.getInstance().setScreen(new LogbookScreen(data));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int x0 = (width - W) / 2, y0 = (height - H) / 2;
        // leather cover, then the page
        g.fill(x0 - 6, y0 - 6, x0 + W + 6, y0 + H + 6, 0xFF5A3620);
        g.fill(x0 - 4, y0 - 4, x0 + W + 4, y0 + H + 4, 0xFF7A4A2A);
        g.fill(x0, y0, x0 + W, y0 + H, 0xFFE9D9B0);
        g.fill(x0, y0, x0 + W, y0 + 1, 0xFFD2BE8E);
        g.fill(x0 + W / 2, y0 + 4, x0 + W / 2 + 1, y0 + 6, 0xFFD2BE8E);

        int x = x0 + 12, w = W - 24, y = y0 + 9;
        Component title = this.title.copy().withStyle(ChatFormatting.BOLD);
        g.drawString(font, title, x0 + (W - font.width(title)) / 2, y, INK, false);
        y += 16;

        // --- the pirates
        g.drawString(font, Component.translatable("gui.thieves_tides.logbook.pirates").withStyle(ChatFormatting.BOLD), x, y, RED, false);
        y += 11;
        y = text(g, Component.translatable("gui.thieves_tides.logbook.grudge", data.grudge(),
                Component.translatable("grudge.thieves_tides.level." + data.grudgeLevel()), data.grudgeLevel()), x, y, w, INK);
        bar(g, x, y, w, data.grudge() / 100.0F, 0xFFA8302A, -1);
        y += 8;
        int m = data.raidMinutes();
        Component raid = m == -1 ? Component.translatable("gui.thieves_tides.logbook.raid.none")
                : m == -2 ? Component.translatable("gui.thieves_tides.logbook.raid.active")
                : m == 0 ? Component.translatable("gui.thieves_tides.logbook.raid.any")
                : Component.translatable("gui.thieves_tides.logbook.raid.minutes", m);
        y = text(g, raid, x, y, w, m == -2 || m == 0 ? RED : FADED);
        y += 7;

        // --- the Navy
        Standing.Rank rank = Standing.Rank.values()[Math.max(0, Math.min(Standing.Rank.values().length - 1, data.rank()))];
        g.drawString(font, Component.translatable("gui.thieves_tides.logbook.navy").withStyle(ChatFormatting.BOLD), x, y, BLUE, false);
        y += 11;
        y = text(g, Component.translatable("gui.thieves_tides.logbook.standing", signed(data.standing()), rank.title()), x, y, w, INK);
        bar(g, x, y, w, (data.standing() + 100) / 200.0F, 0xFF2E5AA8, x + w / 2);
        y += 8;
        Component prices = rank == Standing.Rank.OUTLAW ? Component.translatable("gui.thieves_tides.logbook.prices.refused")
                : Component.translatable("gui.thieves_tides.logbook.prices", signed(Math.round((rank.prices - 1.0F) * 100)));
        y = text(g, prices, x, y, w, rank == Standing.Rank.OUTLAW ? RED : INK);
        int specials = Math.max(0, Math.min(3, rank.ordinal() - Standing.Rank.STRANGER.ordinal()));
        y = text(g, Component.translatable("gui.thieves_tides.logbook.specials", specials), x, y, w, INK);
        if (rank.ordinal() + 1 < Standing.Rank.values().length) {
            Standing.Rank next = Standing.Rank.values()[rank.ordinal() + 1];
            y = text(g, Component.translatable("gui.thieves_tides.logbook.next", next.title(), signed(next.from)), x, y, w, FADED);
        }
        y += 5;
        text(g, Component.translatable("gui.thieves_tides.logbook.hint").withStyle(ChatFormatting.ITALIC), x, Math.max(y, y0 + H - 30), w, FADED);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private static String signed(int n) {
        return n > 0 ? "+" + n : String.valueOf(n);
    }

    /** Wrapped text; returns the y below it. */
    private int text(GuiGraphics g, Component c, int x, int y, int w, int color) {
        List<FormattedCharSequence> lines = font.split(c, w);
        for (FormattedCharSequence line : lines) {
            g.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }

    private static void bar(GuiGraphics g, int x, int y, int w, float fill, int color, int mark) {
        fill = Math.max(0.0F, Math.min(1.0F, fill));
        g.fill(x, y, x + w, y + 5, 0xFF4A3420);
        g.fill(x + 1, y + 1, x + w - 1, y + 4, 0xFFCDB98A);
        g.fill(x + 1, y + 1, x + 1 + Math.round((w - 2) * fill), y + 4, color);
        if (mark >= 0) g.fill(mark, y - 1, mark + 1, y + 6, 0xFF3A2614);
    }
}
