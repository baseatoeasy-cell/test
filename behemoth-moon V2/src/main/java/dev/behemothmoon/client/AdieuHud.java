package dev.behemothmoon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.kharzuul.KharZuul;
import dev.behemothmoon.kharzuul.Paroles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Khar'Zuul's last words, over the screen of everyone who has fought him: no one is held, no one is asked anything. */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AdieuHud {

    private AdieuHud() {
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("khar_zuul_adieu", AdieuHud::draw);
    }

    private static String mots = "";
    private static long depuis;

    /** Something he says while he fights: over the screen too, long enough to be read. */
    static void entendre(String cle) {
        var mc = Minecraft.getInstance();
        mots = Component.translatable(Paroles.PREFIXE + cle).getString();
        depuis = mc.level == null ? 0 : mc.level.getGameTime();
    }

    private static void draw(ForgeGui gui, GuiGraphics g, float partial, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (!mots.isEmpty()) {
            // (the game's time: it does not run out while the game is paused)
            float t = (mc.level.getGameTime() - depuis + partial) / 20.0F, d = 2.4F + mots.length() / 19.0F;
            if (t < 0 || t > d + 0.5F) {
                mots = "";
            } else if (!mc.options.hideGui) {
                dire(mc.font, g, width, height, mots, t, Mth.clamp((d + 0.5F - t) / 0.4F, 0, 1));
            }
        }
        KharZuul k = null;
        for (var e : mc.level.entitiesForRendering()) {
            if (e instanceof KharZuul z && z.adieu() && z.distanceToSqr(mc.player) < 80 * 80) {
                k = z;
                break;
            }
        }
        if (k == null) {
            return;
        }
        double t = k.adieuDepuis(partial);
        for (int i = 0; i < KharZuul.MOTS.length; i++) {
            double u = t - KharZuul.MOTS[i][0], d = KharZuul.MOTS[i][1];
            if (u >= 0 && u < d + 0.5) {
                dire(mc.font, g, width, height, Component.translatable(Paroles.PREFIXE + (k.durete() == dev.behemothmoon.kharzuul.Durete.PREMIERE ? "adieu_" : "revanche_adieu_") + (i + 1)).getString(), (float) u, Mth.clamp((float) (d + 0.5 - u) / 0.4F, 0, 1));
            }
        }
    }

    private static void dire(Font font, GuiGraphics g, int width, int height, String texte, float t, float fond) {
        int n = 0;
        for (float d = 0; n < texte.length(); n++) {
            char c = n == 0 ? 'a' : texte.charAt(n - 1);
            d += 1 / 34.0F / (".!?…".indexOf(c) >= 0 ? 0.16F : ",;:".indexOf(c) >= 0 ? 0.35F : 1.0F);
            if (d > t) {
                break;
            }
        }
        int large = Math.min(width - 60, 380), lignes = font.split(Component.literal(texte), large).size();
        while (lignes > 1 && large > 90 && font.split(Component.literal(texte), large - 8).size() == lignes) {
            large -= 8;
        }
        int y = height - 78 - lignes * 11 - 16, cx = width / 2, al = Math.max(8, (int) (255 * fond)) << 24;
        RenderSystem.enableBlend();
        g.fillGradient(0, y - 26, width, y + 2, 0x00000000, (int) (0x70 * fond) << 24);
        g.fillGradient(0, y + 2, width, y + lignes * 11 + 40, (int) (0x70 * fond) << 24, 0x00000000);
        String nom = "KHAR'ZUUL";
        int ln = font.width(nom) / 2;
        g.drawString(font, nom, cx - ln, y, dev.behemothmoon.client.fx.KharZuulTeinte.argb(al | 0xE7A24A), true);
        g.fill(cx - ln - 46, y + 4, cx - ln - 8, y + 5, dev.behemothmoon.client.fx.KharZuulTeinte.argb(al | 0x8E1420));
        g.fill(cx + ln + 8, y + 4, cx + ln + 46, y + 5, dev.behemothmoon.client.fx.KharZuulTeinte.argb(al | 0x8E1420));
        y += 15;
        for (FormattedCharSequence l : font.split(Component.literal(texte), large)) {
            StringBuilder b = new StringBuilder();
            l.accept((p, s, cp) -> {
                b.appendCodePoint(cp);
                return true;
            });
            String s = b.toString();
            if (n <= 0) {
                break;
            }
            g.drawString(font, s.substring(0, Math.min(s.length(), n)), cx - font.width(s) / 2, y, al | 0xF3E6D6, true);
            n -= s.length() + 1;
            y += 11;
        }
        RenderSystem.disableBlend();
    }
}
