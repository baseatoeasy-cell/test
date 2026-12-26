package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.val.Causerie;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * v2.35.0 - the conversation with one of the Val's elders: a panel on the right, so that he stays in sight with his
 * gestures; his words, then the answers. The Keeper's page wears the illuminated leaf of its chapter; his table of
 * contents lists what this player may read. Escape closes it at any time.
 */
public final class CauserieScreen extends Screen {

    private final Causerie.Page page;
    private int left;
    private int top;
    private int w;
    private int h;
    private List<FormattedCharSequence> lines = List.of();
    private boolean answered;
    private int turning;

    private CauserieScreen(Causerie.Page page) {
        super(page.title());
        this.page = page;
    }

    public static void show(Causerie.Page page) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof CauserieScreen s) {
            s.answered = true; // the next page of the same conversation
            CauserieScreen next = new CauserieScreen(page);
            next.turning = s.turning;
            mc.setScreen(next);
            return;
        } else if (mc.screen != null) {
            return;
        }
        mc.setScreen(new CauserieScreen(page));
    }

    /** The page on screen (the CI reads it). */
    public Causerie.Page page() {
        return page;
    }

    /** v2.38.0 - the Lord of the Legions: his words are in the chat, only the answers are here. */
    private boolean chef() {
        return page.style() == Causerie.CHEF;
    }

    private boolean guardian() {
        return page.style() == Causerie.GARDIEN;
    }

    /** (For the tests: an answer clicked.) */
    public void repondre(String id) {
        choose(id);
    }

    private void choose(String id) {
        if (id.equals("adieu") || chef() && id.equals("combat")) {
            if (chef()) {
                answered = true;
                BMNetwork.CHANNEL.sendToServer(new Causerie.Answer(page.elder(), id));
            }
            onClose();
        } else {
            BMNetwork.CHANNEL.sendToServer(new Causerie.Answer(page.elder(), id));
        }
    }

    @Override
    protected void init() {
        boolean list = page.style() == Causerie.SOMMAIRE;
        w = Math.min(list ? 276 : chef() ? 206 : 240, width - 16);
        int inner = w - 24 - (page.style() == Causerie.MEMOIRES ? 62 : 0);
        List<FormattedCharSequence> all = new ArrayList<>();
        for (Component c : page.words()) {
            if (!all.isEmpty()) {
                all.add(FormattedCharSequence.EMPTY);
            }
            all.addAll(font.split(c, inner));
        }
        lines = all;
        int rows = list ? (page.choices().size() + 1) / 2 : page.choices().size();
        int text = Math.max(lines.size() * 10, page.style() == Causerie.MEMOIRES ? 84 : 0);
        h = 34 + text + (list || chef() ? 0 : 8) + rows * 22 + 8;
        left = Math.max(8, width - w - 10); // (against the edge: the one who speaks stays in sight, in the middle)
        top = Math.max(6, (height - h) / 2);
        int y = top + 34 + text + (list || chef() ? 0 : 8);
        for (int i = 0; i < page.choices().size(); i++) {
            var c = page.choices().get(i);
            int bw = list ? (w - 28) / 2 : w - 24;
            int x = list ? left + 12 + i % 2 * (bw + 4) : left + 12;
            addRenderableWidget(new Answer(x, y + (list ? i / 2 : i) * 22, bw, c.label(), b -> choose(c.id())));
        }
    }

    /** An answer: a quiet line of the page, lit under the hand. */
    private final class Answer extends Button {
        Answer(int x, int y, int w, Component label, OnPress press) {
            super(x, y, w, 20, label, press, DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            boolean on = isHoveredOrFocused();
            int edge = chef() ? 0xFFE0402A : guardian() ? 0xFF4FC9B4 : 0xFF8FA6E8;
            g.fill(getX(), getY(), getX() + width, getY() + height, on ? chef() ? 0xE0701410 : guardian() ? 0xE01E6A60 : 0xE0384A86 : chef() ? 0xA0180808 : 0xA0101820);
            g.fill(getX(), getY(), getX() + 2, getY() + height, on ? 0xFFF1D58A : edge);
            List<FormattedCharSequence> l = font.split(getMessage(), width - 14);
            int lh = Math.min(2, l.size());
            for (int i = 0; i < lh; i++) {
                g.drawString(font, l.get(i), getX() + 8, getY() + (lh == 1 ? 6 : 1 + i * 9), on ? 0xFFFFF3CC : 0xFFE4EEF0, false);
            }
        }
    }

    @Override
    public void tick() {
        Entity e = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(page.elder());
        var p = Minecraft.getInstance().player;
        if (e == null || p == null || e.distanceToSqr(p) > 64) {
            onClose();
        } else if (turning < 14 && !chef()) { // (the Lord is large enough to be seen beside the menu)
            // the look settles a little to his right as the talk begins: he stands clear of the panel
            turning++;
            double dx = e.getX() - p.getX(), dz = e.getZ() - p.getZ(), dy = e.getY() + e.getBbHeight() * 0.62 - p.getEyeY();
            float yaw = (float) (Math.atan2(dz, dx) * 180 / Math.PI) - 90 + 19;
            float pitch = (float) -(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180 / Math.PI);
            p.setYRot(p.getYRot() + net.minecraft.util.Mth.wrapDegrees(yaw - p.getYRot()) * 0.3F);
            p.setXRot(net.minecraft.util.Mth.clamp(p.getXRot() + (pitch - p.getXRot()) * 0.3F, -60, 60));
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        boolean gg = guardian();
        // (no veil over the world: he goes on moving beside his words)
        g.fill(left - 3, top - 3, left + w + 3, top + h + 3, 0x90000000);
        boolean cc = chef();
        g.fill(left - 2, top - 2, left + w + 2, top + h + 2, cc ? 0xFF2A0D0A : gg ? 0xFF8E7530 : 0xFF6E5A28);
        g.fill(left - 1, top - 1, left + w + 1, top + h + 1, cc ? 0xFFB02A1C : gg ? 0xFFE3C46C : 0xFFCDAE5C);
        g.fillGradient(left, top, left + w, top + h, cc ? 0xF42A1012 : gg ? 0xF4123E3A : 0xF4202B52, cc ? 0xF40C0608 : gg ? 0xF4082320 : 0xF410142C);
        for (int i = 0; i < 4; i++) { // small corners
            int x = i % 2 == 0 ? left + 3 : left + w - 9, y = i < 2 ? top + 3 : top + h - 5;
            g.fill(x, y, x + 6, y + 2, 0xFFE3C46C);
        }
        g.drawString(font, title.copy().withStyle(net.minecraft.ChatFormatting.BOLD), left + 12, top + 11, 0xFFF1D58A, false);
        g.fill(left + 12, top + 24, left + w - 12, top + 25, cc ? 0xFFE0402A : gg ? 0xFF4FC9B4 : 0xFF8FA6E8);
        int x = left + 12;
        if (page.style() == Causerie.MEMOIRES) {
            ResourceLocation leaf = BehemothMoon.id("textures/gui/memoires/feuillet_" + page.leaf() + ".png");
            g.fill(x - 1, top + 33, x + 55, top + 33 + 83, 0xFFCDAE5C);
            g.blit(leaf, x, top + 34, 54, 81, 0, 0, 64, 96, 64, 96);
            x += 62;
        }
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), x, top + 34 + i * 10, 0xFFEFF6F4, false);
        }
        super.render(g, mx, my, partial);
    }

    @Override
    public void removed() {
        if (!answered) {
            BMNetwork.CHANNEL.sendToServer(new Causerie.Answer(page.elder(), ""));
        }
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
