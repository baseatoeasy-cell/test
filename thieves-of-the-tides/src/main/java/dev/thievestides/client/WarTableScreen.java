package dev.thievestides.client;

import dev.thievestides.fort.FortUpgrades;
import dev.thievestides.net.TidesNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The war table of a legendary fortress: everything about the fort on the left, its improvements on the right. */
public class WarTableScreen extends Screen {
    private static final int W = 400, H = 246;
    private static final int PAPER = 0xFFE9D9B0, INK = 0xFF3A2614, FADED = 0xFF6E5236, RED = 0xFF9A2018, GREEN = 0xFF2E6A24, BLUE = 0xFF1E3A78,
            GOLD = 0xFF8A6A10;
    private final TidesNetwork.WarTable d;
    private final long openedAt = System.currentTimeMillis();

    public WarTableScreen(TidesNetwork.WarTable data) {
        super(Component.translatable("gui.thieves_tides.table"));
        this.d = data;
    }

    public static void open(TidesNetwork.WarTable data) {
        Minecraft.getInstance().setScreen(new WarTableScreen(data));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int v(int i) {
        return i < d.v().length ? d.v()[i] : 0;
    }

    @Override
    protected void init() {
        int x0 = (width - W) / 2, y0 = (height - H) / 2;
        for (int i = 0; i < FortUpgrades.COUNT; i++) {
            int kind = i, rank = v(19 + i), cost = v(24 + i);
            Component label = cost < 0 ? Component.translatable("gui.thieves_tides.table.maxed")
                    : Component.translatable("gui.thieves_tides.table.buy", cost);
            Component tip = Component.translatable("gui.thieves_tides.table." + FortUpgrades.NAMES[i] + ".tip." + Math.min(2, rank + 1));
            Button b = Button.builder(label, btn -> TidesNetwork.tableAction(d.pos(), FortUpgrades.BUY + kind))
                    .bounds(x0 + W - 96, y0 + 34 + i * 40, 86, 18).tooltip(Tooltip.create(tip)).build();
            b.active = cost >= 0 && d.isWarden() && !d.fallen() && !d.raid() && v(14) >= cost;
            addRenderableWidget(b);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int x0 = (width - W) / 2, y0 = (height - H) / 2;
        g.fill(x0 - 6, y0 - 6, x0 + W + 6, y0 + H + 6, 0xFF3B2A1A);
        g.fill(x0 - 4, y0 - 4, x0 + W + 4, y0 + H + 4, 0xFF6B4A2A);
        g.fill(x0, y0, x0 + W, y0 + H, PAPER);
        g.fill(x0 + 186, y0 + 24, x0 + 187, y0 + H - 10, 0xFFC4AE80);
        Component title = this.title.copy().withStyle(ChatFormatting.BOLD);
        g.drawString(font, title, x0 + (W - font.width(title)) / 2, y0 + 9, BLUE, false);

        // the fort
        int x = x0 + 10, y = y0 + 26;
        y = line(g, Component.translatable("gui.thieves_tides.table.fort", v(0)).withStyle(ChatFormatting.BOLD), x, y, BLUE);
        y = line(g, d.warden().isEmpty() ? Component.translatable("gui.thieves_tides.fort.warden.none")
                : Component.translatable("gui.thieves_tides.fort.warden", d.warden()), x, y, INK);
        y = line(g, Component.translatable("gui.thieves_tides.fort.integrity", v(4)), x, y, v(4) >= 100 ? GREEN : RED);
        y += 3;
        y = line(g, Component.translatable("gui.thieves_tides.table.gun_count", v(5), v(6), v(18)), x, y, v(5) < v(6) ? RED : INK);
        Component fire = v(20) == 0 ? Component.translatable("gui.thieves_tides.table.fire.manned")
                : Component.translatable("gui.thieves_tides.table.fire.auto." + v(20));
        y = line(g, fire, x, y, FADED);
        y = line(g, Component.translatable("gui.thieves_tides.table.garrison", v(7), v(8), v(9), v(10)), x, y, v(7) < v(8) ? RED : INK);
        y = line(g, Component.translatable("gui.thieves_tides.table.beds", v(17)), x, y, FADED);
        y += 3;
        y = line(g, Component.translatable("gui.thieves_tides.fort.threat", v(1), dev.thievestides.fort.Forts.MAX_THREAT, "?"), x, y, INK);
        y = line(g, Component.translatable("gui.thieves_tides.fort.next", next()), x, y, v(3) == -2 || d.raid() ? RED : INK);
        y = line(g, Component.translatable("gui.thieves_tides.fort.repelled", v(2)), x, y, INK);
        boolean ready = v(15) >= v(16);
        y = line(g, Component.translatable("gui.thieves_tides.fort.strength", v(15), v(16)), x, y, ready ? GREEN : RED);
        y = line(g, Component.translatable("gui.thieves_tides.table.bonus", v(11), 3), x, y, GOLD);
        if (v(13) > 0) y = line(g, Component.translatable("gui.thieves_tides.table.rewards", v(13)), x, y, GOLD);
        line(g, Component.translatable("gui.thieves_tides.fort.purse", v(14)), x, y, INK);

        // the improvements
        int rx = x0 + 196;
        g.drawString(font, Component.translatable("gui.thieves_tides.table.upgrades").withStyle(ChatFormatting.BOLD), rx, y0 + 26 - 2, BLUE, false);
        for (int i = 0; i < FortUpgrades.COUNT; i++) {
            int ry = y0 + 38 + i * 40;
            int rank = v(19 + i);
            String stars = rank == 0 ? "—" : rank == 1 ? "I" : "II";
            g.drawString(font, Component.translatable("gui.thieves_tides.table." + FortUpgrades.NAMES[i]).withStyle(ChatFormatting.BOLD), rx, ry - 4, INK, false);
            g.drawString(font, Component.literal(stars), rx + 104, ry - 4, rank > 0 ? GREEN : FADED, false);
            lineW(g, Component.translatable("gui.thieves_tides.table." + FortUpgrades.NAMES[i] + ".now." + rank), rx, ry + 7, W - 196 - 100, FADED);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private Component next() {
        if (d.raid()) return Component.translatable("gui.thieves_tides.fort.next.now");
        if (d.fallen() || v(3) == -1) return Component.literal("—");
        if (v(3) == -2) return Component.translatable("gui.thieves_tides.fort.next.due");
        int left = Math.max(0, v(3) - (int) ((System.currentTimeMillis() - openedAt) / 1000));
        return Component.literal(String.format("%d:%02d", left / 60, left % 60));
    }

    private int line(GuiGraphics g, Component c, int x, int y, int color) {
        return lineW(g, c, x, y, 172, color);
    }

    private int lineW(GuiGraphics g, Component c, int x, int y, int w, int color) {
        for (var l : font.split(c, w)) {
            g.drawString(font, l, x, y, color, false);
            y += 10;
        }
        return y;
    }
}
