package dev.behemothmoon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.fx.KharZuulTeinte;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * Khar'Zuul's life, in a frame of its own for each of his two lives: the King's, dark stone and gold; the Primordial's, horns and basalt
 * that burns under the hole. What is left of him is fire; what a blow has just taken stays pale for a moment. Nothing on it says where a
 * phase begins.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class KharZuulBarres {

    private static final ResourceLocation CADRE = new ResourceLocation(BehemothMoon.MOD_ID, "textures/gui/khar_zuul_barres.png"), FEU = new ResourceLocation(BehemothMoon.MOD_ID, "textures/gui/khar_zuul_feu.png");
    private static final int L = 188;

    private static UUID qui;
    private static boolean second;
    /** What is shown, what is still pale, how long since the last blow, how it shakes, how far it has come in. */
    private static float vie, pale, calme, secousse, entree, or, scelle;
    private static long avant;

    private KharZuulBarres() {
    }

    private static String cle(Component c) {
        return c.getContents() instanceof TranslatableContents t ? t.getKey() : "";
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void dessiner(CustomizeGuiOverlayEvent.BossEventProgress e) {
        LerpingBossEvent b = e.getBossEvent();
        String n = cle(b.getName());
        boolean roi = n.equals("entity.behemothmoon.khar_zuul"), prim = n.equals("behemothmoon.barre.primordial");
        if (!roi && !prim) {
            return;
        }
        e.setCanceled(true);
        long now = System.nanoTime();
        float dt = Math.min(0.1F, (now - avant) / 1.0E9F), veut = Mth.clamp(b.getProgress(), 0, 1);
        avant = now;
        if (!b.getId().equals(qui) || prim != second) {
            boolean autre = !b.getId().equals(qui);
            qui = b.getId();
            second = prim;
            vie = autre && !prim ? 0 : veut;
            pale = vie;
            entree = 0;
            calme = 9;
            secousse = 0;
        }
        entree = Math.min(1, entree + dt * 0.9F);
        if (veut < vie - 0.0008F) {
            secousse = Math.min(1, secousse + (vie - veut) * 14);
            calme = 0;
            vie = veut + (vie - veut) * (float) Math.exp(-dt * 16);
        } else {
            vie += (veut - vie) * (1 - (float) Math.exp(-dt * 2.6F));
        }
        calme += dt;
        pale = pale < vie ? vie : calme > 0.55F ? Math.max(vie, pale - dt * Math.max(0.10F, (pale - vie) * 2.4F)) : pale;
        secousse *= (float) Math.exp(-dt * 7);
        or += ((b.getColor() == BossEvent.BossBarColor.YELLOW ? 1 : 0) - or) * (1 - (float) Math.exp(-dt * 6));
        scelle += ((b.getColor() == BossEvent.BossBarColor.BLUE ? 1 : 0) - scelle) * (1 - (float) Math.exp(-dt * 4));

        GuiGraphics g = e.getGuiGraphics();
        Minecraft mc = Minecraft.getInstance();
        float t = (now / 1_000_000L % 1_000_000L) / 1000.0F, u = entree * entree * (3 - 2 * entree);
        int large = prim ? 252 : 236, haut = prim ? 46 : 36, cx = prim ? 32 : 24, cy = prim ? 25 : 16, h = prim ? 9 : 8;
        int x = (mc.getWindow().getGuiScaledWidth() - large) / 2, y = Math.max(2, e.getY() - 9);
        var pose = g.pose();
        pose.pushPose();
        pose.translate((Math.sin(t * 71) * 1.6) * secousse, (Math.sin(t * 57 + 1) * 1.2) * secousse - (1 - u) * (haut + 8), 0);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        int fx = x + cx, fy = y + cy;
        g.fill(fx, fy, fx + L, fy + h, 0xFF0B070B);
        int plein = Math.round(L * vie), reste = Math.round(L * pale);
        if (reste > plein) {
            g.fill(fx + plein, fy, fx + reste, fy + h, KharZuulTeinte.argb(0xFFE9C49A));
            g.fill(fx + plein, fy + h - 2, fx + reste, fy + h, KharZuulTeinte.argb(0xFFB98A62));
        }
        if (plein > 0) {
            // two layers of the same fire, at two speeds: it never repeats
            feu(g, fx, fy, plein, h, prim ? 1 : 0, t * (prim ? 9 : 6), 1);
            feu(g, fx, fy, plein, h, prim ? 1 : 0, 61 - t * 4.3F, 0.42F);
            if (or > 0.02F) {
                feu(g, fx, fy, plein, h, 2, t * 14, or * (0.80F + 0.20F * Mth.sin(t * 9)));
            }
            if (scelle > 0.02F) {
                feu(g, fx, fy, plein, h, 3, t * 1.5F, scelle * 0.92F);
            }
            RenderSystem.setShaderColor(1, 1, 1, 1);
            g.fill(fx, fy, fx + plein, fy + 1, 0x38FFFFFF);
            // the edge of what is left burns
            int vif = KharZuulTeinte.argb(scelle > 0.5F ? 0xFF8A3A2A : 0xFFFFF0C8);
            g.fill(fx + plein - 1, fy, fx + plein, fy + h, vif);
            g.fill(Math.max(fx, fx + plein - 3), fy + 1, fx + plein - 1, fy + h - 1, (vif & 0xFFFFFF) | 0x70000000);
        }
        for (int i = 0; i < 9 && scelle < 0.5F; i++) {
            float per = 0.7F + 0.5F * alea(i, 1), v = t / per + alea(i, 2), k = v % 1.0F;
            int tour = i + 31 * (int) v, ex = fx + (i < 4 ? plein - 1 - (int) (3 * alea(tour, 3)) : (int) (plein * alea(tour, 4))), ey = fy + 1 - (int) (k * (i < 4 ? 13 : 8));
            int a = (int) (230 * (1 - k)) << 24;
            g.fill(ex + (int) (3 * Math.sin(k * 5 + i)), ey, ex + (int) (3 * Math.sin(k * 5 + i)) + 1, ey + 1, a | KharZuulTeinte.argb(k < 0.4F ? 0xFFD27A : 0xFF5A1E));
        }
        g.blit(KharZuulTeinte.de(CADRE, KharZuulTeinte.Matiere.CORPS, KharZuulTeinte.niveau()), x, y, 0, prim ? 44 : 0, large, haut, 256, 128);
        if (or > 0.05F) {
            // the frame answers: his heart is open
            int a = (int) (150 * or * (0.6F + 0.4F * Mth.sin(t * 9))) << 24;
            g.fill(fx - 2, fy - 1, fx + L + 2, fy, a | KharZuulTeinte.argb(0xFFD890));
            g.fill(fx - 2, fy + h, fx + L + 2, fy + h + 1, a | KharZuulTeinte.argb(0xFFD890));
        }
        // his name, letter by letter apart, and what he is now
        String nom = "KHAR'ZUUL", titre = Component.translatable(prim ? "behemothmoon.barre.primordial.titre" : "behemothmoon.barre.roi.titre").getString();
        int dur = dev.behemothmoon.client.fx.KharZuulScene.durete();
        if (dur >= 2) {
            titre += " · " + Component.translatable("behemothmoon.revanche.dur." + dev.behemothmoon.kharzuul.Durete.de(dur).nom).getString();
        }
        int ln = 0;
        for (char c : nom.toCharArray()) {
            ln += mc.font.width(String.valueOf(c)) + 1;
        }
        int lt = mc.font.width(titre), total = ln + 6 + lt, tx = x + (large - total) / 2, ty = y + haut - (prim ? 2 : 0);
        for (char c : nom.toCharArray()) {
            g.drawString(mc.font, String.valueOf(c), tx, ty, KharZuulTeinte.argb(prim ? 0xFFFF8A3C : 0xFFF2C062), true);
            tx += mc.font.width(String.valueOf(c)) + 1;
        }
        g.drawString(mc.font, titre, tx + 6, ty, 0xFFCDBBAE, true);
        pose.popPose();
        e.setIncrement(Math.max(12, (int) ((haut + 14) * u)));
    }

    private static void feu(GuiGraphics g, int x, int y, int l, int h, int rang, float glisse, float a) {
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1, 1, 1, a);
        int s = Math.floorMod((int) glisse, 128);
        for (int i = 0; i < l; ) {
            int n = Math.min(128 - s, l - i);
            g.blit(KharZuulTeinte.de(FEU, KharZuulTeinte.Matiere.LUEUR, KharZuulTeinte.niveau()), x + i, y, s, rang * 16, n, h, 128, 64);
            i += n;
            s = 0;
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    private static float alea(int i, int graine) {
        int h = i * 374761393 + graine * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65536.0F;
    }
}
