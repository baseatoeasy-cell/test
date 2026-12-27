package dev.behemothmoon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.behemothmoon.kharzuul.Durete;
import dev.behemothmoon.kharzuul.Revanche;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.List;

/** His statue asks: do you want to fight him again, and how hard. The same black bands, the same gold as when he speaks. */
public final class RevancheEcran extends Screen {

    private static final int OR = 0xE7A24A, CLAIR = 0xF3E6D6, SOMBRE = 0xBFB2A6, SANG = 0x8E1420;
    private static final int LARGE = 122, HAUT = 112, ENTRE = 10;

    private Revanche.Page page;
    /** 0: yes or no, 1: how hard, 2: the dark. */
    private int etape;
    private float age, bandes;
    private int vise = -1;
    private long avant = System.nanoTime();
    private float reste;

    private RevancheEcran(Revanche.Page p) {
        super(Component.translatable("behemothmoon.revanche.question"));
        montrer(p);
    }

    private void montrer(Revanche.Page p) {
        page = p;
        etape = p.genre() == Revanche.Page.DEPART ? 2 : 0;
        age = 0;
        vise = -1;
        reste = p.ticks() / 20.0F;
    }

    public static void recevoir(Revanche.Page p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.isAlive()) {
            return;
        }
        if (mc.screen instanceof RevancheEcran e) {
            e.montrer(p);
        } else {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            mc.setScreen(new RevancheEcran(p));
        }
    }

    /** For the pictures. */
    static void montrerNiveaux() {
        if (Minecraft.getInstance().screen instanceof RevancheEcran e && e.etape == 0) {
            e.repondre(0);
        }
    }

    static void choisirNiveau(int i) {
        if (Minecraft.getInstance().screen instanceof RevancheEcran e && e.etape == 1) {
            e.repondre(i);
        }
    }

    static void viser(int i) {
        if (Minecraft.getInstance().screen instanceof RevancheEcran e) {
            e.vise = i;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return etape != 2;
    }

    @Override
    public void onClose() {
        if (page.genre() == Revanche.Page.INVITE && etape == 0) {
            Revanche.envoyer(Revanche.Choix.NON, page.statue(), 0);
        }
        super.onClose();
    }

    private int nombre() {
        return etape == 1 ? 3 : etape == 0 ? 2 : 0;
    }

    private void repondre(int i) {
        if (i < 0 || i >= nombre() || age < 0.15F) {
            return;
        }
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.7F));
        if (etape == 1) {
            Revanche.envoyer(Revanche.Choix.PARTIR, page.statue(), i + 1);
            onClose();
            return;
        }
        if (i == 1) {
            onClose();
            return;
        }
        switch (page.genre()) {
            case Revanche.Page.DEMANDE -> {
                etape = 1;
                age = 0;
                vise = -1;
            }
            case Revanche.Page.INVITE -> {
                Revanche.envoyer(Revanche.Choix.OUI, page.statue(), 0);
                page = new Revanche.Page(Revanche.Page.DEPART, page.statue(), "", page.durete(), 0);
                super.onClose();
            }
            case Revanche.Page.RENTRER -> {
                Revanche.envoyer(Revanche.Choix.RENTRER, page.statue(), 0);
                super.onClose();
            }
            default -> {
            }
        }
    }

    @Override
    public boolean keyPressed(int k, int s, int m) {
        int n = nombre();
        if (k >= 49 && k < 49 + n) {
            repondre(k - 49);
            return true;
        }
        if (n > 0 && (k == 257 || k == 335 || k == 32)) {
            repondre(vise);
            return true;
        }
        if (n > 0 && (k == 265 || k == 263)) {
            vise = Math.floorMod((vise < 0 ? n : vise) - 1, n);
            return true;
        }
        if (n > 0 && (k == 264 || k == 262)) {
            vise = Math.floorMod(vise + 1, n);
            return true;
        }
        return super.keyPressed(k, s, m);
    }

    @Override
    public boolean mouseClicked(double x, double y, int b) {
        int i = sous((int) x, (int) y);
        if (i >= 0) {
            repondre(i);
            return true;
        }
        return super.mouseClicked(x, y, b);
    }

    private int sous(int mx, int my) {
        if (etape == 1) {
            int x0 = width / 2 - (3 * LARGE + 2 * ENTRE) / 2, y0 = hautDesCartes();
            for (int i = 0; i < 3; i++) {
                int x = x0 + i * (LARGE + ENTRE);
                if (mx >= x && mx < x + LARGE && my >= y0 && my < y0 + HAUT) {
                    return i;
                }
            }
        } else if (etape == 0) {
            for (int i = 0; i < 2; i++) {
                int y = hautDesChoix() + i * 17;
                if (Math.abs(mx - width / 2) < 100 && my >= y - 4 && my < y + 13) {
                    return i;
                }
            }
        }
        return -1;
    }

    private int hautDesCartes() {
        return Math.max(56, (int) (height * 0.60F) - HAUT / 2);
    }

    private int hautDesChoix() {
        return (int) (height * 0.74F);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        long now = System.nanoTime();
        float dt = Math.min(0.1F, (now - avant) / 1.0E9F);
        avant = now;
        age += dt;
        bandes += (1 - bandes) * (1 - (float) Math.exp(-dt * 5.0F));
        RenderSystem.enableBlend();
        if (etape == 2) {
            // the dark, and what is said in it
            int a = (int) (255 * Mth.clamp(age / 0.9F, 0, 1));
            g.fill(0, 0, width, height, a << 24);
            float t = Mth.clamp((age - 0.5F) / 0.6F, 0, 1);
            if (t > 0.05F) {
                String s = Component.translatable(page.durete() == 0 ? "behemothmoon.revanche.fin" : "behemothmoon.revanche.depart").getString();
                g.drawString(font, s, width / 2 - font.width(s) / 2, height / 2 - 4, (int) (255 * t) << 24 | OR, false);
            }
            if (age > 22) {
                super.onClose();
            }
            return;
        }
        int h = (int) (height * 0.105F * bandes);
        g.fill(0, 0, width, h, 0xFF000000);
        g.fillGradient(0, h, width, height - h, (int) (0x58 * bandes) << 24, (int) (0xD0 * bandes) << 24);
        g.fill(0, height - h, width, height, 0xFF000000);
        int i0 = sous(mx, my);
        if (i0 >= 0) {
            vise = i0;
        }
        int cx = width / 2, al = Math.max(8, (int) (255 * Mth.clamp(age * 3, 0, 1))) << 24;
        if (etape == 1) {
            niveaux(g, cx, al);
            return;
        }
        String nom = "KHAR'ZUUL";
        Component autre = null;
        if (!page.boss().isEmpty()) { // (v2.44.0: the one a shard remembers)
            var t = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(new net.minecraft.resources.ResourceLocation(page.boss()));
            autre = t == null ? Component.literal(page.boss()) : t.getDescription();
            nom = autre.getString().toUpperCase(java.util.Locale.ROOT);
        }
        int y = (int) (height * 0.53F), ln = font.width(nom);
        g.pose().pushPose();
        g.pose().translate(cx, y, 0);
        g.pose().scale(2, 2, 1);
        g.drawString(font, nom, -ln / 2, 0, al | OR, true);
        g.pose().popPose();
        g.fill(cx - ln - 62, y + 7, cx - ln - 12, y + 8, al | SANG);
        g.fill(cx + ln + 12, y + 7, cx + ln + 62, y + 8, al | SANG);
        y += 27;
        String q = switch (page.genre()) {
            case Revanche.Page.INVITE -> Component.translatable(autre == null ? "behemothmoon.revanche.invite" : "behemothmoon.fusion.eclat.invite", page.qui(), Component.translatable("behemothmoon.revanche.dur." + Durete.de(page.durete()).nom)).getString();
            case Revanche.Page.RENTRER -> Component.translatable("behemothmoon.revanche.rentrer").getString();
            default -> Component.translatable(autre == null ? "behemothmoon.revanche.question" : "behemothmoon.fusion.eclat.question").getString();
        };
        for (FormattedCharSequence l : font.split(Component.literal(q), Math.min(width - 60, 380))) {
            g.drawString(font, l, cx - font.width(l) / 2, y, al | CLAIR, true);
            y += 11;
        }
        for (int i = 0; i < 2; i++) {
            String s = Component.translatable(i == 0 ? "behemothmoon.revanche.oui" : "behemothmoon.revanche.non").getString();
            int w = font.width(s) / 2, yy = hautDesChoix() + i * 17;
            boolean la = vise == i;
            if (la) {
                g.fillGradient(cx - 74, yy - 4, cx + 74, yy + 12, 0x70A01822, 0x38400810);
                g.fill(cx - 74, yy - 4, cx - 73, yy + 12, 0xFF000000 | OR);
                g.fill(cx + 73, yy - 4, cx + 74, yy + 12, 0xFF000000 | OR);
            }
            g.drawString(font, s, cx - w, yy, al | (la ? 0xFFE3B0 : SOMBRE), true);
        }
        if (page.genre() == Revanche.Page.INVITE) {
            float u = Mth.clamp(1 - age / Math.max(1, reste), 0, 1);
            int w = (int) (90 * u), yy = hautDesChoix() + 40;
            g.fill(cx - 90, yy, cx + 90, yy + 1, 0x60000000 | SANG);
            g.fill(cx - w, yy, cx + w, yy + 1, 0xFF000000 | OR);
            if (u <= 0) {
                onClose();
            }
        }
    }

    /** Three stones, side by side. */
    private void niveaux(GuiGraphics g, int cx, int al) {
        String t = Component.translatable("behemothmoon.revanche.niveau").getString();
        int x0 = cx - (3 * LARGE + 2 * ENTRE) / 2, y0 = hautDesCartes();
        g.drawString(font, t, cx - font.width(t) / 2, y0 - 22, al | CLAIR, true);
        int[] teintes = {0xE7A24A, 0xFF3A2C, 0xB44CFF};
        int[][] fonds = {{0xFF3A1D0B, 0xFF120804}, {0xFF46080C, 0xFF160305}, {0xFF2A0A44, 0xFF0C0416}};
        for (int i = 0; i < 3; i++) {
            Durete d = Durete.de(i + 1);
            boolean la = vise == i;
            int x = x0 + i * (LARGE + ENTRE), y = y0 - (la ? 3 : 0);
            g.fill(x - 1, y - 1, x + LARGE + 1, y + HAUT + 1, la ? 0xFF000000 | teintes[i] : 0xFF3A2A28);
            g.fillGradient(x, y, x + LARGE, y + HAUT, la ? fonds[i][0] : 0xFF1B1315, la ? fonds[i][1] : 0xFF0C090A);
            g.fill(x + 1, y + 1, x + LARGE - 1, y + 3, 0xFF000000 | teintes[i]);
            String n = Component.translatable("behemothmoon.revanche.dur." + d.nom).getString();
            g.drawString(font, n, x + LARGE / 2 - font.width(n) / 2, y + 11, al | teintes[i], true);
            // one, two, three embers
            for (int k = 0; k <= i; k++) {
                int px = x + LARGE / 2 - 5 * i + 10 * k;
                g.fill(px - 2, y + 25, px + 2, y + 29, 0xFF000000 | teintes[i]);
                g.fill(px - 1, y + 24, px + 1, y + 30, 0xFF000000 | teintes[i]);
            }
            int yy = y + 37;
            for (FormattedCharSequence l : font.split(Component.translatable((page.boss().isEmpty() ? "behemothmoon.revanche.dur." : "behemothmoon.fusion.eclat.dur.") + d.nom + ".quoi"), LARGE - 14)) {
                g.drawString(font, l, x + LARGE / 2 - font.width(l) / 2, yy, al | SOMBRE, false);
                yy += 10;
            }
            List<FormattedCharSequence> xp = font.split(Component.translatable((page.boss().isEmpty() ? "behemothmoon.revanche.dur." : "behemothmoon.fusion.eclat.dur.") + d.nom + ".xp"), LARGE - 10);
            yy = y + HAUT - 5 - 10 * xp.size();
            for (FormattedCharSequence l : xp) {
                g.drawString(font, l, x + LARGE / 2 - font.width(l) / 2, yy, al | 0x9BEB52, true);
                yy += 10;
            }
        }
    }
}
