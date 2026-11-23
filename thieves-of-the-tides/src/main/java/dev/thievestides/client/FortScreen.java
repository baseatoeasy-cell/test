package dev.thievestides.client;

import dev.thievestides.Standing;
import dev.thievestides.fort.Forts;
import dev.thievestides.net.TidesNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** The officer's desk at a Navy fort: the fort's state, the next raid, the upgrades, the trade. */
public class FortScreen extends Screen {
    private static final int W = 336, H = 240;
    private static final int PAPER = 0xFFE9D9B0, INK = 0xFF3A2614, FADED = 0xFF6E5236, RED = 0xFF9A2018, GREEN = 0xFF2E6A24, BLUE = 0xFF1E3A78;
    private final TidesNetwork.FortDesk d;
    private final long openedAt = System.currentTimeMillis();

    public FortScreen(TidesNetwork.FortDesk data) {
        super(Component.translatable("gui.thieves_tides.fort"));
        this.d = data;
    }

    public static void open(TidesNetwork.FortDesk data) {
        Minecraft.getInstance().setScreen(new FortScreen(data));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int x0() {
        return (width - W) / 2;
    }

    private int y0() {
        return (height - H) / 2;
    }

    @Override
    protected void init() {
        int x0 = x0(), y0 = y0();
        int bx = x0 + W - 138;
        addRenderableWidget(Button.builder(Component.translatable("gui.thieves_tides.fort.trade"), b -> send(Forts.TRADE))
                .bounds(bx, y0 + 26, 128, 20).build());
        if (d.isWarden()) {
            Button release = Button.builder(Component.translatable("gui.thieves_tides.fort.release"), b -> send(Forts.RELEASE))
                    .bounds(bx, y0 + 50, 128, 20).tooltip(Tooltip.create(Component.translatable("gui.thieves_tides.fort.release.tip"))).build();
            release.active = !d.raid();
            addRenderableWidget(release);
        } else {
            Button take = Button.builder(Component.translatable("gui.thieves_tides.fort.take"), b -> send(Forts.TAKE))
                    .bounds(bx, y0 + 50, 128, 20).tooltip(Tooltip.create(Component.translatable(d.warden().isEmpty()
                            ? "gui.thieves_tides.fort.take.tip" : "gui.thieves_tides.fort.take.held", d.warden()))).build();
            take.active = d.warden().isEmpty() && d.rank() >= Standing.Rank.STRANGER.ordinal();
            addRenderableWidget(take);
        }
        int y = y0 + 150;
        upgrade(Forts.WALLS, "walls", d.walls(), d.wallCost(), y);
        upgrade(Forts.CANNONS, "cannons", d.cannons(), d.cannonCost(), y + 22);
        upgrade(Forts.GARRISON, "garrison", d.garrison(), d.garrisonCost(), y + 44);
        Button repair = Button.builder(Component.translatable("gui.thieves_tides.fort.repair", d.repairCost()), b -> send(Forts.REPAIR))
                .bounds(x0 + W - 158, y + 66, 148, 20).tooltip(Tooltip.create(Component.translatable("gui.thieves_tides.fort.repair.tip"))).build();
        repair.active = d.isWarden() && !d.raid() && d.doubloons() >= d.repairCost();
        addRenderableWidget(repair);
    }

    private void upgrade(int action, String id, int level, int cost, int y) {
        Component label = cost < 0 ? Component.translatable("gui.thieves_tides.fort.max")
                : Component.translatable("gui.thieves_tides.fort.upgrade", cost);
        MutableComponent tip = Component.translatable("gui.thieves_tides.fort." + id + ".tip." + Math.min(level + 1, Forts.MAX_LEVEL));
        if (!d.isWarden()) tip = Component.translatable("gui.thieves_tides.fort.only_warden");
        else if (d.raid()) tip = Component.translatable("gui.thieves_tides.fort.during_raid");
        else if (cost >= 0 && d.doubloons() < cost) tip.append("\n").append(Component.translatable("gui.thieves_tides.fort.poor", d.doubloons()).withStyle(ChatFormatting.RED));
        Button b = Button.builder(label, btn -> send(action)).bounds(x0() + W - 158, y, 148, 20).tooltip(Tooltip.create(tip)).build();
        b.active = d.isWarden() && !d.raid() && cost >= 0 && d.doubloons() >= cost;
        addRenderableWidget(b);
    }

    private void send(int action) {
        TidesNetwork.fortAction(d.officer(), action);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int x0 = x0(), y0 = y0();
        g.fill(x0 - 6, y0 - 6, x0 + W + 6, y0 + H + 6, 0xFF2A3550);
        g.fill(x0 - 4, y0 - 4, x0 + W + 4, y0 + H + 4, 0xFF46597E);
        g.fill(x0, y0, x0 + W, y0 + H, PAPER);
        g.fill(x0 + 8, y0 + 142, x0 + W - 8, y0 + 143, 0xFFC4AE80);

        Component title = this.title.copy().withStyle(ChatFormatting.BOLD);
        g.drawString(font, title, x0 + (W - font.width(title)) / 2, y0 + 9, BLUE, false);

        int x = x0 + 10, y = y0 + 26;
        Component status = d.raid() ? Component.translatable("gui.thieves_tides.fort.status.raid")
                : d.fallen() ? Component.translatable("gui.thieves_tides.fort.status.fallen")
                : Component.translatable("gui.thieves_tides.fort.status.navy");
        y = line(g, Component.translatable("gui.thieves_tides.fort.status", status), x, y, d.raid() || d.fallen() ? RED : INK);
        y = line(g, d.warden().isEmpty() ? Component.translatable("gui.thieves_tides.fort.warden.none")
                : Component.translatable("gui.thieves_tides.fort.warden", d.warden()), x, y, INK);
        y = line(g, Component.translatable("gui.thieves_tides.fort.threat", d.threat(), Forts.MAX_THREAT, d.raidSize()), x, y, INK);
        y = line(g, Component.translatable("gui.thieves_tides.fort.next", next()), x, y, d.seconds() == -2 || d.raid() ? RED : INK);
        y = line(g, Component.translatable("gui.thieves_tides.fort.repelled", d.repelled()), x, y, INK);
        boolean ready = d.strength() >= d.raidPoints();
        y = line(g, Component.translatable("gui.thieves_tides.fort.strength", d.strength(), d.raidPoints()), x, y, ready ? GREEN : RED);
        y = line(g, Component.translatable(ready ? "gui.thieves_tides.fort.ready" : "gui.thieves_tides.fort.weak").withStyle(ChatFormatting.ITALIC), x, y, FADED);
        y += 4;
        Standing.Rank rank = Standing.Rank.values()[Math.max(0, Math.min(Standing.Rank.values().length - 1, d.rank()))];
        y = line(g, Component.translatable("gui.thieves_tides.fort.standing", rank.title(), (d.standing() > 0 ? "+" : "") + d.standing()), x, y, BLUE);
        y = line(g, Component.translatable("gui.thieves_tides.fort.grudge", d.grudge(), Component.translatable("grudge.thieves_tides.level." + d.grudgeLevel())), x, y, RED);
        line(g, Component.translatable("gui.thieves_tides.fort.purse", d.doubloons()), x, y, INK);

        int uy = y0 + 150;
        upgradeLabel(g, "walls", d.walls(), 0, uy, x);
        upgradeLabel(g, "cannons", d.cannons(), d.guns(), uy + 22, x);
        upgradeLabel(g, "garrison", d.garrison(), d.guards(), uy + 44, x);
        g.drawString(font, Component.translatable("gui.thieves_tides.fort.repair.label"), x, uy + 66 + 6, INK, false);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void upgradeLabel(GuiGraphics g, String id, int level, int count, int y, int x) {
        g.drawString(font, Component.translatable("gui.thieves_tides.fort." + id, level, Forts.MAX_LEVEL, count), x, y + 6, INK, false);
    }

    private Component next() {
        if (d.raid()) return Component.translatable("gui.thieves_tides.fort.next.now");
        if (d.fallen() || d.seconds() == -1) return Component.literal("—");
        if (d.seconds() == -2) return Component.translatable("gui.thieves_tides.fort.next.due");
        int left = Math.max(0, d.seconds() - (int) ((System.currentTimeMillis() - openedAt) / 1000));
        return Component.literal(String.format("%d:%02d", left / 60, left % 60));
    }

    private int line(GuiGraphics g, Component c, int x, int y, int color) {
        for (var l : font.split(c, 180)) {
            g.drawString(font, l, x, y, color, false);
            y += 10;
        }
        return y;
    }
}
