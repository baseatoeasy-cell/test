package dev.behemothmoon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.behemothmoon.BehemothMoon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * v2.42.0 - the Moon of Vesh's own bar (Alexandre, 27/12: "une barre de vie plus stylee"). She hangs in the middle, her heart beating faster as she
 * weakens; her life ebbs towards her from both ends: a quarter for each anchor, the last for the right arm. The ring round her is the night: it
 * closes as dawn draws near. Three anchors hang below; broken, they go dark. (Art: tools/v242/vesh_barre.py.)
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class VeshBarre {

    private static final ResourceLocation ART = new ResourceLocation(BehemothMoon.MOD_ID, "textures/gui/vesh_barre.png");
    private static final int L = 252, H = 50, CX = 126, CY = 20, AILE = 98;

    private static UUID qui;
    private static float vie, pale, calme, secousse, entree, coeur;
    private static int brisees;
    private static final float[] eclat = new float[3];
    private static long avant;

    private VeshBarre() {
    }

    private static int nombre(Object[] a, int i, int sinon) {
        try {
            Object o = i < a.length ? a[i] : null;
            return o == null ? sinon : (int) Math.round(Double.parseDouble(o instanceof Component c ? c.getString() : o.toString()));
        } catch (NumberFormatException e) {
            return sinon;
        }
    }

    private static Component mot(Object[] a, int i) {
        Object o = i < a.length ? a[i] : "";
        return o instanceof Component c ? c : Component.literal(String.valueOf(o));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void dessiner(CustomizeGuiOverlayEvent.BossEventProgress e) {
        LerpingBossEvent b = e.getBossEvent();
        if (!(b.getName().getContents() instanceof TranslatableContents c) || !c.getKey().startsWith("behemothmoon.vesh.barre.")) {
            return;
        }
        e.setCanceled(true);
        boolean bras = c.getKey().endsWith("bras");
        Object[] a = c.getArgs();
        int casse = bras ? 3 : Mth.clamp(nombre(a, 0, 0), 0, 3);
        Component heure = mot(a, 1);
        float nuit = Mth.clamp(nombre(a, 2, 100) / 100.0F, 0, 1), veut = Mth.clamp(b.getProgress(), 0, 1);
        long now = System.nanoTime();
        float dt = Math.min(0.1F, (now - avant) / 1.0E9F);
        avant = now;
        if (!b.getId().equals(qui)) {
            qui = b.getId();
            vie = pale = veut;
            entree = secousse = 0;
            brisees = casse;
            calme = 9;
        }
        entree = Math.min(1, entree + dt * 0.8F);
        if (casse > brisees) {
            for (int i = brisees; i < casse; i++) {
                eclat[i] = 1;
            }
            secousse = 1.6F;
        }
        brisees = casse;
        if (veut < vie - 0.0008F) {
            secousse = Math.min(1.6F, secousse + (vie - veut) * 10);
            calme = 0;
            vie = veut + (vie - veut) * (float) Math.exp(-dt * 14);
        } else {
            vie += (veut - vie) * (1 - (float) Math.exp(-dt * 2.6F));
        }
        calme += dt;
        pale = pale < vie ? vie : calme > 0.6F ? Math.max(vie, pale - dt * Math.max(0.08F, (pale - vie) * 2.2F)) : pale;
        secousse *= (float) Math.exp(-dt * 6);
        coeur += dt * (1.0F + 1.5F * (1 - vie));
        // two beats, then a rest
        float k = coeur % 1.0F, bat = Math.max(coup(k, 0.04F), 0.7F * coup(k, 0.26F));

        GuiGraphics g = e.getGuiGraphics();
        Minecraft mc = Minecraft.getInstance();
        float t = (now / 1_000_000L % 1_000_000L) / 1000.0F, u = entree * entree * (3 - 2 * entree);
        int x = (mc.getWindow().getGuiScaledWidth() - L) / 2, y = Math.max(3, e.getY() - 8);
        var pose = g.pose();
        pose.pushPose();
        pose.translate(Math.sin(t * 67) * 1.5 * secousse, Math.sin(t * 53 + 1) * 1.1 * secousse - (1 - u) * (H + 12), 0);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        int fy = y + 16, gauche = x + 14 + AILE, droite = x + L - 14 - AILE;
        g.fill(x + 13, fy - 1, x + L - 13, fy + 9, 0xFF0C050E);
        int plein = Math.round(AILE * vie), reste = Math.round(AILE * pale);
        if (reste > plein) {
            g.fill(gauche - reste, fy, gauche - plein, fy + 8, 0xFFF6C6DC);
            g.fill(droite + plein, fy, droite + reste, fy + 8, 0xFFF6C6DC);
        }
        maree(g, gauche, droite, fy, plein, 96, t * 11, 1);
        maree(g, gauche, droite, fy, plein, 112, t * 19, 0.55F + 0.45F * bat);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        if (plein > 1) { // what is left of her glows at its edge
            g.fill(gauche - plein, fy, gauche - plein + 1, fy + 8, 0xFFFFE3EF);
            g.fill(droite + plein - 1, fy, droite + plein, fy + 8, 0xFFFFE3EF);
        }
        for (int i = 0; i < 8 && plein > 2; i++) { // sparks drawn towards her
            float per = 1.1F + 0.6F * alea(i, 1), v = t / per + alea(i, 2), q = v % 1.0F;
            int loin = (int) (plein * (1 - q) * (0.5F + 0.5F * alea(i + 31 * (int) v, 3))), ey = fy - 1 - (int) (5 * Math.sin(q * Math.PI)), al = (int) (220 * Math.sin(q * Math.PI)) << 24;
            int ex = i % 2 == 0 ? gauche - loin : droite + loin;
            g.fill(ex, ey, ex + 1, ey + 1, al | (i % 3 == 0 ? 0xFFE9F2 : 0xFF5C9A));
        }
        g.blit(ART, x, y, 0, 0, L, H, 256, 192);
        // the night that is left, round the ring
        int n = 60;
        for (int i = 0; i < n; i++) {
            double an = -Math.PI / 2 + Math.PI * 2 * i / n;
            boolean la = i < Math.round(n * nuit);
            int px = (int) Math.floor(x + CX + Math.cos(an) * 19.6), py = (int) Math.floor(y + CY + 0.5 + Math.sin(an) * 19.6);
            if (la) {
                g.fill(px, py, px + 1, py + 1, nuit < 0.2F ? 0xFFFFD27A : 0xD0FF6FA6);
            }
        }
        // herself
        float s = 1 + 0.045F * bat;
        pose.pushPose();
        pose.translate(x + CX, y + CY + 1, 0);
        pose.scale(s, s, 1);
        g.blit(ART, -17, -17, 0, 52, 34, 34, 256, 192);
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1, 1, 1, 0.55F + 0.45F * bat);
        g.blit(ART, -17, -17, 36, 52, 34, 34, 256, 192);
        g.blit(ART, -17, -17, 72, 52, 34, 34, 256, 192);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        pose.popPose();
        // her anchors
        for (int i = 0; i < 3; i++) {
            if (bras && eclat[i] <= 0) {
                continue; // (all three are gone when one of his arms comes down)
            }
            int ax = x + CX + (i - 1) * 26 - 4, ay = y + (i == 1 ? 43 : 33);
            boolean mort = i < brisees;
            g.blit(ART, ax, ay, mort ? 122 : 110, 52, 10, 13, 256, 192);
            if (eclat[i] > 0) {
                eclat[i] = Math.max(0, eclat[i] - dt * 0.9F);
                float q = 1 - eclat[i];
                for (int j = 0; j < 10; j++) {
                    double an = alea(j + i * 13, 5) * Math.PI * 2, d = q * (6 + 10 * alea(j, 6));
                    int px = (int) (ax + 4 + Math.cos(an) * d), py = (int) (ay + 6 + Math.sin(an) * d + 8 * q * q);
                    g.fill(px, py, px + 1, py + 1, (int) (255 * eclat[i]) << 24 | 0xFFB7D2);
                }
            }
        }
        if (bras) {
            g.blit(ART, x + CX - 6, y + 13 - (int) (1.4F * Mth.sin(t * 2)), 134, 52, 13, 12, 256, 192); // (his crown before her heart)
        }
        // her name on the left, the hour on the right
        String nom = Component.translatable("behemothmoon.vesh.barre.nom").getString();
        int ty = y + 31, tx = x + 7;
        for (char l : nom.toCharArray()) {
            g.drawString(mc.font, String.valueOf(l), tx, ty, 0xFFFF7FB0, true);
            tx += mc.font.width(String.valueOf(l)) + 1;
        }
        Component quoi = bras ? mot(a, 0) : Component.translatable("behemothmoon.vesh.barre.compte", casse), aube = Component.translatable("behemothmoon.vesh.barre.aube", heure);
        petit(g, mc, quoi, x + 7, ty + 11, 0xFFD9B4C6, false);
        petit(g, mc, aube, x + L - 20, ty + 1, nuit < 0.2F ? 0xFFFFD27A : 0xFFD9B4C6, true);
        pose.popPose();
        e.setIncrement(Math.max(12, (int) ((H + 12) * u)));
    }

    private static void petit(GuiGraphics g, Minecraft mc, Component c, int x, int y, int teinte, boolean finit) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.8F, 0.8F, 1);
        g.drawString(mc.font, c, finit ? -mc.font.width(c) : 0, 0, teinte, true);
        g.pose().popPose();
    }

    private static float coup(float k, float at) {
        float d = k - at;
        return d < 0 ? 0 : (float) (Math.exp(-d * 11) * Math.min(1, d * 40));
    }

    /** The tide flows to her from both sides: the right wing is the left one's reflection. */
    private static void maree(GuiGraphics g, int gauche, int droite, int y, int l, int v, float glisse, float a) {
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1, 1, 1, a);
        int s = Math.floorMod((int) glisse, 128);
        for (int i = 0; i < l; i++) {
            int u = Math.floorMod(i + s, 128);
            g.blit(ART, gauche - 1 - i, y, u, v, 1, 8, 256, 192);
            g.blit(ART, droite + i, y, u, v, 1, 8, 256, 192);
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    private static float alea(int i, int graine) {
        int h = i * 374761393 + graine * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65536.0F;
    }
}
