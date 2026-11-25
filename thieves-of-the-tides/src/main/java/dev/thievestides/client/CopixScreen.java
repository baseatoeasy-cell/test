package dev.thievestides.client;

import dev.thievestides.CopixJobs;
import dev.thievestides.PirateStanding;
import dev.thievestides.entity.CopixEntity;
import dev.thievestides.net.TidesNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * Talking with Copix in his hall: a dark timber frame studded with gold, his portrait against the night sea (he
 * follows your eyes), two candles that flicker, his words written out as he speaks. Four tabs: his story, his
 * wares, his contracts, and the challenge.
 */
public class CopixScreen extends Screen {
    private static final int W = 352, H = 224, LEFT = 112;
    private static final int INK = 0xFF2E1C10, FADED = 0xFF6E5236, RED = 0xFF8E1E1A, GOLD = 0xFFD8A93C, GREEN = 0xFF2F6B2A;
    private static final int STORY = 7;
    private static final String[] TABS = {"talk", "trade", "jobs", "duel"};
    private TidesNetwork.CopixTalk data;
    private int tab;
    private int page;
    private int pageStart;
    private int ticks;
    private boolean confirm;
    private final List<Button> tabButtons = new ArrayList<>();

    public CopixScreen(TidesNetwork.CopixTalk data) {
        super(Component.translatable("entity.thieves_tides.copix"));
        this.data = data;
        this.tab = data.tab();
    }

    public static void open(TidesNetwork.CopixTalk data) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof CopixScreen s && s.data.copix() == data.copix()) {
            s.data = data;
            s.tab = data.tab();
            s.rebuildWidgets();
            return;
        }
        mc.setScreen(new CopixScreen(data));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        // he lets you go (opening his wares closes this screen too)
        TidesNetwork.copixAction(data.copix(), TidesNetwork.COPIX_CLOSE, 0);
        super.removed();
    }

    private int x0() {
        return (width - W) / 2;
    }

    private int y0() {
        return (height - H) / 2;
    }

    @Override
    protected void init() {
        tabButtons.clear();
        int x = x0() + LEFT + 8, y = y0() + 8;
        int tw = (W - LEFT - 16) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            final int k = i;
            Button b = Button.builder(Component.translatable("gui.thieves_tides.copix.tab." + TABS[i]), btn -> select(k))
                    .bounds(x + i * tw, y, tw - 2, 16).build();
            b.active = k != tab;
            tabButtons.add(addRenderableWidget(b));
        }
        int cx = x0() + LEFT + 8, cw = W - LEFT - 16, by = y0() + H - 26;
        switch (tab) {
            case 0 -> {
                addRenderableWidget(Button.builder(Component.literal("◀"), b -> turn(-1)).bounds(cx, by, 20, 16).build()).active = page > 0;
                addRenderableWidget(Button.builder(Component.literal("▶"), b -> turn(1)).bounds(cx + cw - 20, by, 20, 16).build()).active = page < STORY - 1;
            }
            case 1 -> addRenderableWidget(Button.builder(Component.translatable("gui.thieves_tides.copix.open_trade"), b -> {
                TidesNetwork.copixAction(data.copix(), TidesNetwork.COPIX_TRADE, 0);
                onClose();
            }).bounds(cx + cw / 2 - 70, by, 140, 18).build()).active = data.friend();
            case 2 -> {
                int active = 0;
                for (int j : data.jobs()) if (j >= 0) active++;
                for (int i = 0; i < CopixJobs.COUNT; i++) {
                    final int job = i;
                    int ry = y0() + 46 + i * 24;
                    int p = data.jobs()[i];
                    if (p < 0) {
                        Button b = addRenderableWidget(Button.builder(Component.translatable("gui.thieves_tides.copix.take"),
                                btn -> TidesNetwork.copixAction(data.copix(), TidesNetwork.COPIX_TAKE, job)).bounds(cx + cw - 62, ry + 1, 62, 18).build());
                        b.active = active < CopixJobs.MAX_ACTIVE;
                    } else if (p >= CopixJobs.NEED[i]) {
                        addRenderableWidget(Button.builder(Component.translatable("gui.thieves_tides.copix.claim").withStyle(ChatFormatting.GOLD),
                                btn -> TidesNetwork.copixAction(data.copix(), TidesNetwork.COPIX_CLAIM, job)).bounds(cx + cw - 62, ry + 1, 62, 18).build());
                    } else {
                        addRenderableWidget(Button.builder(Component.translatable("gui.thieves_tides.copix.drop"),
                                btn -> TidesNetwork.copixAction(data.copix(), TidesNetwork.COPIX_DROP, job)).bounds(cx + cw - 62, ry + 1, 62, 18).build());
                    }
                }
            }
            case 3 -> {
                if (!confirm) {
                    addRenderableWidget(Button.builder(Component.translatable("gui.thieves_tides.copix.challenge").withStyle(ChatFormatting.DARK_RED),
                            b -> {
                                confirm = true;
                                rebuildWidgets();
                            }).bounds(cx + cw / 2 - 70, by, 140, 18).build());
                } else {
                    addRenderableWidget(Button.builder(Component.translatable("gui.thieves_tides.copix.challenge_yes").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
                            b -> {
                                TidesNetwork.copixAction(data.copix(), TidesNetwork.COPIX_CHALLENGE, 0);
                                onClose();
                            }).bounds(cx, by, cw / 2 - 2, 18).build());
                    addRenderableWidget(Button.builder(Component.translatable("gui.thieves_tides.copix.challenge_no"), b -> {
                        confirm = false;
                        rebuildWidgets();
                    }).bounds(cx + cw / 2 + 2, by, cw / 2 - 2, 18).build());
                }
            }
            default -> {
            }
        }
    }

    private void select(int k) {
        tab = k;
        confirm = false;
        pageStart = ticks;
        rebuildWidgets();
        click(0.9F);
    }

    private void turn(int d) {
        page = Mth.clamp(page + d, 0, STORY - 1);
        pageStart = ticks;
        rebuildWidgets();
        click(1.0F);
    }

    private void click(float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, pitch));
    }

    @Override
    public void tick() {
        ticks++;
        // a quill's scratch while his words are being written
        if (tab == 0 && ticks % 3 == 0 && shown(storyText()) < storyText().getString().length()) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_WORK_CARTOGRAPHER, 1.6F + (ticks % 7) * 0.05F, 0.12F));
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        // a click on the page finishes the sentence
        if (tab == 0 && mx > x0() + LEFT && my > y0() + 28) {
            pageStart = ticks - 10000;
            return true;
        }
        return false;
    }

    private Component storyText() {
        if (page == 0) {
            PirateStanding.Rank r = PirateStanding.Rank.values()[Mth.clamp(data.rank(), 0, PirateStanding.Rank.values().length - 1)];
            return Component.translatable("talk.thieves_tides.copix." + r.id);
        }
        return Component.translatable("talk.thieves_tides.copix.story." + page);
    }

    private int shown(Component text) {
        return Math.min(text.getString().length(), (int) ((ticks - pageStart) * 1.8F));
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        int x0 = x0(), y0 = y0();
        float t = ticks + partial;
        // the frame: dark timber, a gilt bead, studs
        g.fill(x0 - 8, y0 - 8, x0 + W + 8, y0 + H + 8, 0xFF1E120A);
        g.fill(x0 - 6, y0 - 6, x0 + W + 6, y0 + H + 6, 0xFF4A2C16);
        for (int i = 0; i < W + 12; i += 6) g.fill(x0 - 6 + i, y0 - 6, x0 - 5 + i, y0 + H + 6, 0x22000000);
        g.fill(x0 - 2, y0 - 2, x0 + W + 2, y0 + H + 2, GOLD);
        g.fill(x0 - 1, y0 - 1, x0 + W + 1, y0 + H + 1, 0xFF7A5420);
        for (int[] c : new int[][]{{x0 - 5, y0 - 5}, {x0 + W + 2, y0 - 5}, {x0 - 5, y0 + H + 2}, {x0 + W + 2, y0 + H + 2},
                {x0 + W / 2, y0 - 5}, {x0 + W / 2, y0 + H + 2}}) {
            g.fill(c[0], c[1], c[0] + 3, c[1] + 3, GOLD);
            g.fill(c[0] + 1, c[1] + 1, c[0] + 2, c[1] + 2, 0xFFFFE08A);
        }
        // the portrait: night sky, moon, the sea moving, then Copix
        int px0 = x0, px1 = x0 + LEFT;
        for (int y = y0; y < y0 + H; y++) {
            float k = (y - y0) / (float) H;
            int r = (int) Mth.lerp(k, 12, 40), gg = (int) Mth.lerp(k, 14, 30), b = (int) Mth.lerp(k, 34, 58);
            g.fill(px0, y, px1, y + 1, 0xFF000000 | r << 16 | gg << 8 | b);
        }
        for (int i = 0; i < 14; i++) {
            int sx = px0 + 6 + (i * 37) % (LEFT - 12), sy = y0 + 6 + (i * 23) % 60;
            if (((ticks / 7) + i) % 9 != 0) g.fill(sx, sy, sx + 1, sy + 1, 0xFFE8E4C8);
        }
        g.fill(px1 - 30, y0 + 14, px1 - 16, y0 + 28, 0xFFEDE6C4);
        g.fill(px1 - 26, y0 + 16, px1 - 18, y0 + 24, 0xFFD8D0A8);
        int sea = y0 + H - 44;
        for (int x = px0; x < px1; x++) {
            int h1 = (int) (Math.sin(x * 0.16 + t * 0.12) * 2.2 + Math.sin(x * 0.05 - t * 0.05) * 2.0);
            g.fill(x, sea + h1, x + 1, y0 + H, 0xFF14304A);
            g.fill(x, sea + h1, x + 1, sea + h1 + 1, 0xFF5E86A6);
            int h2 = (int) (Math.sin(x * 0.22 - t * 0.17) * 1.5);
            g.fill(x, sea + 14 + h2, x + 1, sea + 15 + h2, 0xFF2E5878);
        }
        CopixEntity copix = Minecraft.getInstance().level == null ? null
                : Minecraft.getInstance().level.getEntity(data.copix()) instanceof CopixEntity c ? c : null;
        if (copix != null) {
            g.enableScissor(px0, y0, px1, y0 + H);
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, px0 + LEFT / 2, y0 + H - 22, 34, px0 + LEFT / 2 - mouseX, y0 + 60 - mouseY, copix);
            g.disableScissor();
        }
        candle(g, px0 + 10, y0 + H - 38, t, 0);
        candle(g, px1 - 14, y0 + H - 38, t, 3);
        // his name on a gilt plate
        Component name = title.copy().withStyle(ChatFormatting.BOLD);
        int nw = font.width(name) + 10;
        int nx = px0 + (LEFT - nw) / 2, ny = y0 + H - 16;
        g.fill(nx - 1, ny - 1, nx + nw + 1, ny + 13, 0xFF3A2410);
        g.fill(nx, ny, nx + nw, ny + 12, GOLD);
        g.drawString(font, name, nx + 5, ny + 2, 0xFF2A1808, false);
        g.fill(px1, y0, px1 + 2, y0 + H, 0xFF2A1808);

        // the parchment
        int qx = px1 + 2, qx1 = x0 + W;
        g.fill(qx, y0, qx1, y0 + H, 0xFFE6D3A6);
        for (int i = 0; i < 40; i++) {
            int sx = qx + (i * 53) % (qx1 - qx - 4), sy = y0 + 28 + (i * 29) % (H - 32);
            g.fill(sx, sy, sx + 2, sy + 1, 0x18603818);
        }
        g.fill(qx, y0 + H - 3, qx1, y0 + H, 0xFFC9AE78);
        int cx = qx + 6, cw = qx1 - qx - 12, cy = y0 + 32;
        switch (tab) {
            case 0 -> talk(g, cx, cy, cw);
            case 1 -> trade(g, cx, cy, cw);
            case 2 -> jobs(g, cx, cy, cw);
            case 3 -> duel(g, cx, cy, cw, t);
            default -> {
            }
        }
        super.render(g, mouseX, mouseY, partial);
    }

    private void candle(GuiGraphics g, int x, int y, float t, int seed) {
        g.fill(x, y, x + 4, y + 12, 0xFFEEE2C0);
        g.fill(x - 2, y + 12, x + 6, y + 14, 0xFF6A4A20);
        float f = (float) (Math.sin(t * 0.9 + seed) * 0.5 + Math.sin(t * 2.3 + seed * 2) * 0.5);
        int h = 4 + Math.round(f * 1.5F);
        int dx = Math.round((float) Math.sin(t * 0.7 + seed) * 0.8F);
        g.fill(x + 1 + dx, y - h - 1, x + 3 + dx, y, 0xFFFFB030);
        g.fill(x + 1 + dx, y - h + 1, x + 3 + dx, y - 1, 0xFFFFF0A0);
        g.fill(x - 3, y - h - 3, x + 7, y + 2, 0x18FFC060);
    }

    private void heading(GuiGraphics g, Component c, int x, int y, int w) {
        Component h = c.copy().withStyle(ChatFormatting.BOLD);
        g.drawString(font, h, x + (w - font.width(h)) / 2, y, RED, false);
        int lw = (w - font.width(h)) / 2 - 8;
        if (lw > 4) {
            g.fill(x, y + 4, x + lw, y + 5, 0x608E1E1A);
            g.fill(x + w - lw, y + 4, x + w, y + 5, 0x608E1E1A);
        }
    }

    private void talk(GuiGraphics g, int x, int y, int w) {
        heading(g, Component.translatable("gui.thieves_tides.copix.story_title." + Math.min(page, 6)), x, y, w);
        Component text = storyText();
        String full = text.getString();
        String part = full.substring(0, shown(text));
        int yy = y + 16;
        for (FormattedCharSequence line : font.split(Component.literal(part), w)) {
            g.drawString(font, line, x, yy, INK, false);
            yy += 10;
        }
        if (part.length() < full.length() && ticks / 6 % 2 == 0) g.drawString(font, "_", x + 2, yy, FADED, false);
        Component num = Component.literal((page + 1) + " / " + STORY);
        g.drawString(font, num, x + (w - font.width(num)) / 2, y0() + H - 21, FADED, false);
    }

    private void trade(GuiGraphics g, int x, int y, int w) {
        heading(g, Component.translatable("gui.thieves_tides.copix.tab.trade"), x, y, w);
        PirateStanding.Rank r = PirateStanding.Rank.values()[Mth.clamp(data.rank(), 0, PirateStanding.Rank.values().length - 1)];
        int yy = text(g, Component.translatable(data.friend() ? "gui.thieves_tides.copix.trade_text" : "gui.thieves_tides.copix.trade_refused"), x, y + 16, w,
                data.friend() ? INK : RED);
        yy += 6;
        yy = text(g, Component.translatable("gui.thieves_tides.copix.standing", data.points() > 0 ? "+" + data.points() : String.valueOf(data.points()), r.title()),
                x, yy, w, INK);
        float fill = (data.points() + 100) / 200.0F;
        g.fill(x, yy + 2, x + w, yy + 8, 0xFF4A3420);
        g.fill(x + 1, yy + 3, x + w - 1, yy + 7, 0xFFCDB98A);
        g.fill(x + 1, yy + 3, x + 1 + Math.round((w - 2) * Mth.clamp(fill, 0, 1)), yy + 7, 0xFF7A1A1A);
        g.fill(x + w / 2, yy + 1, x + w / 2 + 1, yy + 9, INK);
        if (r.prices > 0) {
            text(g, Component.translatable("gui.thieves_tides.copix.prices", Math.round(r.prices * 100)), x, yy + 14, w, FADED);
        }
    }

    private void jobs(GuiGraphics g, int x, int y, int w) {
        heading(g, Component.translatable("gui.thieves_tides.copix.tab.jobs"), x, y - 4, w);
        int active = 0;
        for (int j : data.jobs()) if (j >= 0) active++;
        Component cap = Component.translatable("gui.thieves_tides.copix.jobs_count", active, CopixJobs.MAX_ACTIVE);
        g.drawString(font, cap, x + w - font.width(cap), y0() + 36, FADED, false);
        for (int i = 0; i < CopixJobs.COUNT; i++) {
            int ry = y0() + 46 + i * 24;
            int p = data.jobs()[i];
            boolean done = p >= CopixJobs.NEED[i];
            g.fill(x - 2, ry - 1, x + w + 2, ry + 21, p < 0 ? 0x14000000 : done ? 0x302F6B2A : 0x268E1E1A);
            g.drawString(font, Component.translatable("gui.thieves_tides.copix.job." + CopixJobs.IDS[i]).withStyle(ChatFormatting.BOLD), x + 2, ry + 1, INK, false);
            Component pay = Component.translatable("gui.thieves_tides.copix.pay", CopixJobs.PAY[i], CopixJobs.REP[i]);
            g.drawString(font, pay, x + 2, ry + 11, FADED, false);
            if (p >= 0) {
                int bw = 46, bx = x + w - 66 - bw - 4;
                g.fill(bx, ry + 12, bx + bw, ry + 17, 0xFF4A3420);
                g.fill(bx + 1, ry + 13, bx + 1 + Math.round((bw - 2) * Math.min(1.0F, p / (float) CopixJobs.NEED[i])), ry + 16, done ? GREEN : 0xFFA8302A);
                Component n = Component.literal(Math.min(p, CopixJobs.NEED[i]) + "/" + CopixJobs.NEED[i]);
                g.drawString(font, n, bx + (bw - font.width(n)) / 2, ry + 2, done ? GREEN : INK, false);
            }
        }
    }

    private void duel(GuiGraphics g, int x, int y, int w, float t) {
        heading(g, Component.translatable("gui.thieves_tides.copix.tab.duel"), x, y, w);
        int yy = text(g, Component.translatable(confirm ? "gui.thieves_tides.copix.duel_sure" : "gui.thieves_tides.copix.duel_text"), x, y + 16, w,
                confirm ? RED : INK);
        // two crossed sabres, gleaming
        int cx = x + w / 2, cy = yy + 26;
        float gleam = (float) (Math.sin(t * 0.15) * 0.5 + 0.5);
        int steel = 0xFF000000 | (int) Mth.lerp(gleam, 150, 230) << 16 | (int) Mth.lerp(gleam, 150, 230) << 8 | (int) Mth.lerp(gleam, 160, 240);
        for (int i = -16; i <= 16; i++) {
            g.fill(cx + i, cy + i, cx + i + 2, cy + i + 2, steel);
            g.fill(cx - i, cy + i, cx - i + 2, cy + i + 2, steel);
        }
        g.fill(cx - 20, cy + 14, cx - 12, cy + 17, GOLD);
        g.fill(cx + 14, cy + 14, cx + 22, cy + 17, GOLD);
        g.fill(cx - 2, cy - 2, cx + 4, cy + 4, RED);
    }

    private int text(GuiGraphics g, Component c, int x, int y, int w, int color) {
        for (FormattedCharSequence line : font.split(c, w)) {
            g.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }
}
