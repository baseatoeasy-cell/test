package dev.thievestides.client;

import dev.thievestides.AdmiralJobs;
import dev.thievestides.Standing;
import dev.thievestides.entity.AdmiralEntity;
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

/**
 * An audience with the Admiral: a navy-blue frame edged with gold, his portrait before the sea at sunset (the horizon
 * burning, as it does where he has passed; he follows your eyes), his words on the Navy's white paper in blue ink.
 * Two tabs: what he has to say, and his orders.
 */
public class AdmiralScreen extends Screen {
    private static final int W = 352, H = 224, LEFT = 112;
    private static final int INK = 0xFF16244A, FADED = 0xFF5A6684, RED = 0xFF9A2A1A, GOLD = 0xFFD8A93C, GREEN = 0xFF2F6B2A;
    public static final int STORY = 7;
    private static final String[] TABS = {"talk", "orders"};
    private TidesNetwork.AdmiralTalk data;
    private int tab;
    private int page;
    private int pageStart;
    private int ticks;

    public AdmiralScreen(TidesNetwork.AdmiralTalk data) {
        super(Component.translatable("entity.thieves_tides.admiral"));
        this.data = data;
        this.tab = data.tab();
    }

    public static void open(TidesNetwork.AdmiralTalk data) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof AdmiralScreen s && s.data.admiral() == data.admiral()) {
            s.data = data;
            s.tab = data.tab();
            s.rebuildWidgets();
            return;
        }
        mc.setScreen(new AdmiralScreen(data));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        TidesNetwork.admiralAction(data.admiral(), TidesNetwork.ADMIRAL_CLOSE, 0);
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
        int x = x0() + LEFT + 8, y = y0() + 8;
        int tw = (W - LEFT - 16) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            final int k = i;
            Button b = addRenderableWidget(Button.builder(Component.translatable("gui.thieves_tides.admiral.tab." + TABS[i]), btn -> select(k))
                    .bounds(x + i * tw, y, tw - 2, 16).build());
            b.active = k != tab;
        }
        int cx = x0() + LEFT + 8, cw = W - LEFT - 16, by = y0() + H - 26;
        if (tab == 0) {
            addRenderableWidget(Button.builder(Component.literal("◀"), b -> turn(-1)).bounds(cx, by, 20, 16).build()).active = page > 0;
            addRenderableWidget(Button.builder(Component.literal("▶"), b -> turn(1)).bounds(cx + cw - 20, by, 20, 16).build()).active = page < STORY - 1;
        } else {
            for (int i = 0; i < AdmiralJobs.COUNT; i++) {
                final int job = i;
                int ry = y0() + 50 + i * 36;
                int p = data.jobs()[i];
                Button b;
                if (p < 0) {
                    b = Button.builder(Component.translatable("gui.thieves_tides.admiral.take"),
                            btn -> TidesNetwork.admiralAction(data.admiral(), TidesNetwork.ADMIRAL_TAKE, job)).bounds(cx + cw - 62, ry + 1, 62, 18).build();
                    b.active = data.trusted();
                } else if (p >= AdmiralJobs.NEED[i]) {
                    b = Button.builder(Component.translatable("gui.thieves_tides.admiral.claim").withStyle(ChatFormatting.GOLD),
                            btn -> TidesNetwork.admiralAction(data.admiral(), TidesNetwork.ADMIRAL_CLAIM, job)).bounds(cx + cw - 62, ry + 1, 62, 18).build();
                } else {
                    b = Button.builder(Component.translatable("gui.thieves_tides.admiral.drop"),
                            btn -> TidesNetwork.admiralAction(data.admiral(), TidesNetwork.ADMIRAL_DROP, job)).bounds(cx + cw - 62, ry + 1, 62, 18).build();
                }
                addRenderableWidget(b);
            }
        }
    }

    private void select(int k) {
        tab = k;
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
        if (tab == 0 && ticks % 3 == 0 && shown(storyText()) < storyText().getString().length()) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_WORK_CARTOGRAPHER, 1.5F + (ticks % 7) * 0.05F, 0.12F));
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (tab == 0 && mx > x0() + LEFT && my > y0() + 28) {
            pageStart = ticks - 10000;
            return true;
        }
        return false;
    }

    private Component storyText() {
        if (page == 0) {
            Standing.Rank r = Standing.Rank.values()[Mth.clamp(data.rank(), 0, Standing.Rank.values().length - 1)];
            return Component.translatable("talk.thieves_tides.admiral." + r.id);
        }
        return Component.translatable("talk.thieves_tides.admiral.story." + page);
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
        // the frame: navy lacquer, a gilt bead, gilt stars at the corners
        g.fill(x0 - 8, y0 - 8, x0 + W + 8, y0 + H + 8, 0xFF0A1226);
        g.fill(x0 - 6, y0 - 6, x0 + W + 6, y0 + H + 6, 0xFF1C2E5C);
        for (int i = 0; i < W + 12; i += 8) g.fill(x0 - 6 + i, y0 - 6, x0 - 5 + i, y0 + H + 6, 0x14FFFFFF);
        g.fill(x0 - 2, y0 - 2, x0 + W + 2, y0 + H + 2, GOLD);
        g.fill(x0 - 1, y0 - 1, x0 + W + 1, y0 + H + 1, 0xFF7A5420);
        for (int[] c : new int[][]{{x0 - 6, y0 - 6}, {x0 + W + 1, y0 - 6}, {x0 - 6, y0 + H + 1}, {x0 + W + 1, y0 + H + 1}}) {
            g.fill(c[0] + 2, c[1], c[0] + 3, c[1] + 5, GOLD);
            g.fill(c[0], c[1] + 2, c[0] + 5, c[1] + 3, GOLD);
            g.fill(c[0] + 2, c[1] + 2, c[0] + 3, c[1] + 3, 0xFFFFE08A);
        }
        // the portrait: a sky going from night to embers, the horizon burning, the sea
        int px0 = x0, px1 = x0 + LEFT;
        for (int y = y0; y < y0 + H; y++) {
            float k = (y - y0) / (float) H;
            int r = (int) Mth.lerp(k * k, 14, 170), gg = (int) Mth.lerp(k * k, 18, 70), b = (int) Mth.lerp(k, 46, 40);
            g.fill(px0, y, px1, y + 1, 0xFF000000 | r << 16 | gg << 8 | b);
        }
        int sea = y0 + H - 44;
        float glow = (float) (Math.sin(t * 0.07) * 0.5 + 0.5);
        g.fill(px0, sea - 3, px1, sea, 0xFF000000 | (int) Mth.lerp(glow, 220, 255) << 16 | (int) Mth.lerp(glow, 96, 140) << 8 | 40);
        for (int x = px0; x < px1; x++) {
            int h1 = (int) (Math.sin(x * 0.16 + t * 0.12) * 2.0 + Math.sin(x * 0.05 - t * 0.05) * 1.8);
            g.fill(x, sea + h1, x + 1, y0 + H, 0xFF162238);
            g.fill(x, sea + h1, x + 1, sea + h1 + 1, 0xFFC0703A);
            int h2 = (int) (Math.sin(x * 0.22 - t * 0.17) * 1.5);
            g.fill(x, sea + 14 + h2, x + 1, sea + 15 + h2, 0xFF2C3E5E);
        }
        // embers rising
        for (int i = 0; i < 10; i++) {
            float life = ((t * 0.6F + i * 23) % 90) / 90.0F;
            int ex = px0 + 8 + (i * 41) % (LEFT - 16) + (int) (Math.sin(t * 0.1 + i) * 3);
            int ey = sea - (int) (life * 120);
            if (life < 0.9F) g.fill(ex, ey, ex + 1, ey + 1, life < 0.5F ? 0xFFFFC060 : 0xFFE06030);
        }
        AdmiralEntity adm = Minecraft.getInstance().level == null ? null
                : Minecraft.getInstance().level.getEntity(data.admiral()) instanceof AdmiralEntity a ? a : null;
        if (adm != null) {
            g.enableScissor(px0, y0, px1, y0 + H);
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, px0 + LEFT / 2, y0 + H - 22, 24, px0 + LEFT / 2 - mouseX, y0 + 50 - mouseY, adm);
            g.disableScissor();
        }
        Component name = title.copy().withStyle(ChatFormatting.BOLD);
        int nw = font.width(name) + 10;
        int nx = px0 + (LEFT - nw) / 2, ny = y0 + H - 16;
        g.fill(nx - 1, ny - 1, nx + nw + 1, ny + 13, 0xFF0A1226);
        g.fill(nx, ny, nx + nw, ny + 12, GOLD);
        g.drawString(font, name, nx + 5, ny + 2, 0xFF0A1226, false);
        g.fill(px1, y0, px1 + 2, y0 + H, 0xFF0A1226);

        // the Navy's paper
        int qx = px1 + 2, qx1 = x0 + W;
        g.fill(qx, y0, qx1, y0 + H, 0xFFEEEBE0);
        for (int yy = y0 + 46; yy < y0 + H - 30; yy += 10) g.fill(qx + 4, yy, qx1 - 4, yy + 1, 0x101A3060);
        g.fill(qx, y0 + H - 3, qx1, y0 + H, 0xFFC8C2B0);
        int cx = qx + 6, cw = qx1 - qx - 12, cy = y0 + 32;
        if (tab == 0) talk(g, cx, cy, cw);
        else orders(g, cx, cy, cw);
        super.render(g, mouseX, mouseY, partial);
    }

    private void heading(GuiGraphics g, Component c, int x, int y, int w) {
        Component h = c.copy().withStyle(ChatFormatting.BOLD);
        g.drawString(font, h, x + (w - font.width(h)) / 2, y, INK, false);
        int lw = (w - font.width(h)) / 2 - 8;
        if (lw > 4) {
            g.fill(x, y + 4, x + lw, y + 5, 0x6016244A);
            g.fill(x + w - lw, y + 4, x + w, y + 5, 0x6016244A);
        }
    }

    private void talk(GuiGraphics g, int x, int y, int w) {
        heading(g, Component.translatable("gui.thieves_tides.admiral.story_title." + page), x, y, w);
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

    private void orders(GuiGraphics g, int x, int y, int w) {
        heading(g, Component.translatable("gui.thieves_tides.admiral.tab.orders"), x, y - 4, w);
        for (int i = 0; i < AdmiralJobs.COUNT; i++) {
            int ry = y0() + 50 + i * 36;
            int p = data.jobs()[i];
            boolean done = p >= AdmiralJobs.NEED[i];
            g.fill(x - 2, ry - 1, x + w + 2, ry + 33, p < 0 ? 0x10000000 : done ? 0x302F6B2A : 0x2216244A);
            g.drawString(font, Component.translatable("gui.thieves_tides.admiral.job." + AdmiralJobs.IDS[i]).withStyle(ChatFormatting.BOLD), x + 2, ry + 1, INK, false);
            g.drawString(font, Component.translatable("gui.thieves_tides.admiral.pay", AdmiralJobs.PAY[i], AdmiralJobs.REP[i]), x + 2, ry + 11, FADED, false);
            int times = data.jobs().length > AdmiralJobs.COUNT + i ? data.jobs()[AdmiralJobs.COUNT + i] : 0;
            Component sub = Component.translatable("gui.thieves_tides.admiral.hint." + AdmiralJobs.IDS[i]);
            if (times > 0) sub = Component.translatable("gui.thieves_tides.admiral.done_times", times);
            g.drawString(font, sub, x + 2, ry + 21, times > 0 ? GREEN : FADED, false);
            if (p >= 0) {
                int bw = 46, bx = x + w - 66 - bw - 4;
                g.fill(bx, ry + 12, bx + bw, ry + 17, 0xFF16244A);
                g.fill(bx + 1, ry + 13, bx + 1 + Math.round((bw - 2) * Math.min(1.0F, p / (float) AdmiralJobs.NEED[i])), ry + 16, done ? GREEN : 0xFF3A6AC0);
                Component n = Component.literal(Math.min(p, AdmiralJobs.NEED[i]) + "/" + AdmiralJobs.NEED[i]);
                g.drawString(font, n, bx + (bw - font.width(n)) / 2, ry + 2, done ? GREEN : INK, false);
            }
        }
    }
}
