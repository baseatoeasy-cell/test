package dev.thievestides.client;

import dev.thievestides.Standing;
import dev.thievestides.fort.FortPlans;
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

/** The officer's desk at a Navy fort: the fort's state, the next raid, its level and the next one, the trade. */
public class FortScreen extends Screen {
    private static final int W = 340, H = 254;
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

    private Standing.Rank rank(int ordinal) {
        return Standing.Rank.values()[Math.max(0, Math.min(Standing.Rank.values().length - 1, ordinal))];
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
        // hiring sailors for the garrison
        String[] kinds = {"swordsman", "rifleman", "officer", "commander"};
        for (int i = 0; i < kinds.length; i++) {
            int k = i;
            Button hire = Button.builder(Component.translatable("gui.thieves_tides.fort.hire." + kinds[i], d.hire()[i]), b -> send(Forts.HIRE + k))
                    .bounds(bx, y0 + 88 + i * 19, 128, 18)
                    .tooltip(Tooltip.create(Component.translatable("gui.thieves_tides.fort.hire." + kinds[i] + ".tip", d.hire()[i]))).build();
            hire.active = d.isWarden() && !d.fallen() && d.builtLevel() > 0 && d.recruits() < d.maxRecruits() && d.doubloons() >= d.hire()[i];
            addRenderableWidget(hire);
        }
        // the endgame raids
        int n = Math.max(1, Math.min(3, d.bonusOpen()));
        Component bl = d.bonusOpen() > 0 ? Component.translatable("gui.thieves_tides.fort.bonus", n)
                : Component.translatable("gui.thieves_tides.fort.bonus.locked");
        Component bt = d.bonusOpen() > 0 ? Component.translatable("fort.thieves_tides.bonus." + n).withStyle(ChatFormatting.BOLD)
                .append(Component.literal("\n")).append(Component.translatable("fort.thieves_tides.bonus." + n + ".desc").withStyle(ChatFormatting.RESET))
                : Component.translatable("gui.thieves_tides.fort.bonus.locked.tip");
        Button bonus = Button.builder(bl, b -> send(Forts.BONUS + n)).bounds(bx, y0 + 168, 128, 20).tooltip(Tooltip.create(bt)).build();
        bonus.active = d.isWarden() && d.bonusOpen() > 0 && !d.raid() && !d.fallen() && d.building() == 0;
        addRenderableWidget(bonus);
        // the next level
        int y = y0 + H - 50;
        boolean top = d.nextCost() < 0;
        Component label = top ? Component.translatable("gui.thieves_tides.fort.max")
                : Component.translatable("gui.thieves_tides.fort.upgrade", d.nextCost());
        MutableComponent tip;
        boolean ok = false;
        if (top) {
            tip = Component.translatable("gui.thieves_tides.fort.max.tip");
        } else if (!d.isWarden()) {
            tip = Component.translatable("gui.thieves_tides.fort.only_warden");
        } else if (d.raid() || d.fallen()) {
            tip = Component.translatable("gui.thieves_tides.fort.during_raid");
        } else if (d.building() > 0) {
            tip = Component.translatable("gui.thieves_tides.fort.in_works");
        } else if (d.rank() < d.nextRank()) {
            tip = Component.translatable("gui.thieves_tides.fort.need_rank", rank(d.nextRank()).title());
        } else if (d.doubloons() < d.nextCost()) {
            tip = Component.translatable("gui.thieves_tides.fort.poor", d.doubloons());
        } else {
            tip = Component.translatable("fort.thieves_tides.level." + (d.level() + 1) + ".desc");
            ok = true;
        }
        Button up = Button.builder(label, b -> send(Forts.UPGRADE)).bounds(x0 + W - 168, y, 158, 20).tooltip(Tooltip.create(tip)).build();
        up.active = ok;
        addRenderableWidget(up);
        Button repair = Button.builder(Component.translatable("gui.thieves_tides.fort.repair", d.repairCost()), b -> send(Forts.REPAIR))
                .bounds(x0 + W - 168, y + 24, 158, 20).tooltip(Tooltip.create(Component.translatable("gui.thieves_tides.fort.repair.tip")
                        .append(Component.literal("\n")).append(Component.translatable("gui.thieves_tides.fort.integrity", d.integrity())))).build();
        repair.active = d.isWarden() && !d.raid() && !d.fallen() && d.building() == 0 && d.builtLevel() > 0 && d.doubloons() >= d.repairCost()
                && d.integrity() < 100;
        addRenderableWidget(repair);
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
        g.fill(x0 + 8, y0 + H - 92, x0 + W - 8, y0 + H - 91, 0xFFC4AE80);

        g.drawString(font, Component.translatable("gui.thieves_tides.fort.hire", d.recruits(), d.maxRecruits()).withStyle(ChatFormatting.BOLD),
                x0 + W - 138, y0 + 77, BLUE, false);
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
        y += 3;
        Standing.Rank rank = rank(d.rank());
        y = line(g, Component.translatable("gui.thieves_tides.fort.standing", rank.title(), (d.standing() > 0 ? "+" : "") + d.standing()), x, y, BLUE);
        line(g, Component.translatable("gui.thieves_tides.fort.purse", d.doubloons()), x, y, INK);

        // the fort's level and the next one
        int ly = y0 + H - 86;
        int lw = W - 190;
        g.drawString(font, Component.translatable("gui.thieves_tides.fort.level", Math.max(1, d.builtLevel()), FortPlans.MAX,
                Component.translatable("fort.thieves_tides.level." + Math.max(1, d.builtLevel()))).withStyle(ChatFormatting.BOLD), x, ly, BLUE, false);
        ly += 12;
        ly = line(g, Component.translatable("gui.thieves_tides.fort.defence", d.guns(), d.guards()), x, ly, FADED);
        if (d.builtLevel() > 0 && d.building() == 0) {
            line(g, Component.translatable("gui.thieves_tides.fort.integrity", d.integrity()), x, ly, d.integrity() >= 100 ? GREEN : RED);
        }
        int ny = y0 + H - 50;
        if (d.building() > 0) {
            Component works = d.builtLevel() < d.level() && d.building() == 1
                    ? Component.translatable("gui.thieves_tides.fort.works_soon", d.level())
                    : Component.translatable("gui.thieves_tides.fort.works_now", d.building());
            lineW(g, works, x, ny, lw, RED);
        } else if (d.level() < FortPlans.MAX) {
            int n = d.level() + 1;
            ny = lineW(g, Component.translatable("gui.thieves_tides.fort.next_level", n,
                    Component.translatable("fort.thieves_tides.level." + n)).withStyle(ChatFormatting.BOLD), x, ny, lw, INK);
            lineW(g, Component.translatable("fort.thieves_tides.level." + n + ".short"), x, ny, lw, FADED);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private Component next() {
        if (d.raid()) return Component.translatable("gui.thieves_tides.fort.next.now");
        if (d.fallen() || d.seconds() == -1) return Component.literal("—");
        if (d.seconds() == -2) return Component.translatable("gui.thieves_tides.fort.next.due");
        int left = Math.max(0, d.seconds() - (int) ((System.currentTimeMillis() - openedAt) / 1000));
        return Component.literal(String.format("%d:%02d", left / 60, left % 60));
    }

    private int line(GuiGraphics g, Component c, int x, int y, int color) {
        return lineW(g, c, x, y, 186, color);
    }

    private int lineW(GuiGraphics g, Component c, int x, int y, int w, int color) {
        for (var l : font.split(c, w)) {
            g.drawString(font, l, x, y, color, false);
            y += 10;
        }
        return y;
    }
}
