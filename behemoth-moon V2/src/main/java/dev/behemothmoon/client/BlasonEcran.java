package dev.behemothmoon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.behemothmoon.fusion.Blason;
import dev.behemothmoon.fusion.Greffes;
import dev.behemothmoon.fusion.Transcendance;
import dev.behemothmoon.heritage.Heritages;
import dev.behemothmoon.heritage.Heritages.Tenue;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/** v2.46.0 - the crest opens: five suits about a circle; one points at the one he wants, the middle says what it gives. */
public final class BlasonEcran extends Screen {

    private static final int OR = 0xE7A24A, CLAIR = 0xF3E6D6, SOMBRE = 0xBFB2A6;
    private static final int DEDANS = 58, DEHORS = 106, CHOISI = 112;

    private int vise = -1;
    private float age;
    private long avant = System.nanoTime();

    private BlasonEcran() {
        super(Component.translatable("item.behemothmoon.blason_des_cinq"));
    }

    /** By the crest in hand, or by its key. */
    public static void ouvrir() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) {
            return;
        }
        String non = Blason.refus(mc.player);
        if (non != null) {
            mc.player.displayClientMessage(Component.translatable(non).withStyle(ChatFormatting.RED), true);
            return;
        }
        mc.setScreen(new BlasonEcran());
    }

    /** For the pictures. */
    static void viser(int i) {
        if (Minecraft.getInstance().screen instanceof BlasonEcran e) {
            e.vise = i;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static double milieu(int i) {
        return -Math.PI / 2 + i * Math.PI * 2 / 5;
    }

    private int sous(double mx, double my) {
        double x = mx - width / 2.0, y = my - height / 2.0;
        if (x * x + y * y < 24 * 24) {
            return -1;
        }
        return Math.floorMod((int) Math.round((Math.atan2(y, x) + Math.PI / 2) / (Math.PI * 2 / 5)), 5);
    }

    private void choisir(int i) {
        if (i < 0 || i >= 5 || age < 0.1F || minecraft == null || minecraft.player == null) {
            return;
        }
        Tenue t = Tenue.values()[i];
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.8F));
        if (t != Blason.tenue(minecraft.player)) {
            Blason.envoyer(t);
        }
        onClose();
    }

    @Override
    public boolean mouseClicked(double x, double y, int b) {
        choisir(sous(x, y));
        return true;
    }

    @Override
    public void mouseMoved(double x, double y) {
        int i = sous(x, y);
        if (i >= 0) {
            vise = i;
        }
    }

    @Override
    public boolean keyPressed(int k, int s, int m) {
        if (k >= 49 && k < 54) {
            choisir(k - 49);
            return true;
        }
        if (k == 257 || k == 335 || k == 32) {
            choisir(vise);
            return true;
        }
        if (k == 262 || k == 264 || k == 263 || k == 265) {
            vise = Math.floorMod(vise + (k == 262 || k == 264 ? 1 : -1), 5);
            return true;
        }
        if (BlasonTouche.TOUCHE.matches(k, s)) {
            onClose();
            return true;
        }
        return super.keyPressed(k, s, m);
    }

    /** A slice of the ring, from one colour at its inner edge to another at its outer edge. */
    private static void part(GuiGraphics g, double cx, double cy, double r0, double r1, double a0, double a1, int c0, int c1) {
        Matrix4f m = g.pose().last().pose();
        var b = Tesselator.getInstance().getBuilder();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        b.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i <= 24; i++) {
            double a = a0 + (a1 - a0) * i / 24;
            float x = (float) Math.cos(a), y = (float) Math.sin(a);
            b.vertex(m, (float) (cx + x * r1), (float) (cy + y * r1), 0).color(c1 >> 16 & 255, c1 >> 8 & 255, c1 & 255, c1 >>> 24).endVertex();
            b.vertex(m, (float) (cx + x * r0), (float) (cy + y * r0), 0).color(c0 >> 16 & 255, c0 >> 8 & 255, c0 & 255, c0 >>> 24).endVertex();
        }
        BufferUploader.drawWithShader(b.end());
        RenderSystem.enableCull();
    }

    private static int teinte(Tenue t) {
        return switch (t) {
            case THALVEN -> 0xB98CFF;
            case KORVATH -> 0xE7A24A;
            case YSMERA -> 0xFF4A5E;
            case LEGION -> 0xD8261C;
            case KHAR_ZUUL -> 0xFF7A1E;
        };
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        long now = System.nanoTime();
        age += Math.min(0.1F, (now - avant) / 1.0E9F);
        avant = now;
        if (minecraft == null || minecraft.player == null || Blason.refus(minecraft.player) != null) {
            onClose();
            return;
        }
        float ouvre = 1 - (float) Math.pow(1 - Mth.clamp(age / 0.22F, 0, 1), 3);
        g.fill(0, 0, width, height, (int) (0x90 * ouvre) << 24);
        Tenue porte = Blason.tenue(minecraft.player);
        double cx = width / 2.0, cy = height / 2.0, demi = Math.PI / 5 - 0.018;
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().scale(0.8F + 0.2F * ouvre, 0.8F + 0.2F * ouvre, 1);
        g.pose().translate(-cx, -cy, 0);
        part(g, cx, cy, 0, DEDANS - 4, 0, Math.PI * 2, 0xF0140C0E, 0xE00C0709);
        part(g, cx, cy, DEDANS - 4, DEDANS - 3, 0, Math.PI * 2, 0xFF000000 | OR, 0xFF000000 | OR);
        for (int i = 0; i < 5; i++) {
            Tenue t = Tenue.values()[i];
            boolean la = i == vise, sien = t == porte;
            double a = milieu(i), r = la ? CHOISI : DEHORS;
            int c = teinte(t);
            part(g, cx, cy, DEDANS, r, a - demi, a + demi, la ? 0xE0000000 | assombrir(c, 0.45F) : 0xD81B1315, la ? 0xE0000000 | assombrir(c, 0.18F) : 0xD80C090A);
            part(g, cx, cy, r, r + (la ? 3 : 1.5), a - demi, a + demi, 0xFF000000 | (la || sien ? c : 0x3A2A28), 0xFF000000 | (la || sien ? c : 0x3A2A28));
            int x = (int) Math.round(cx + Math.cos(a) * (DEDANS + r) / 2), y = (int) Math.round(cy + Math.sin(a) * (DEDANS + r) / 2);
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(la ? 2.2F : 1.9F, la ? 2.2F : 1.9F, 1);
            g.renderItem(new ItemStack(Heritages.objet(t.id + "_chestplate")), -8, -8);
            g.pose().popPose();
            if (sien) { // (the one he wears)
                String s = Component.translatable("behemothmoon.fusion.blason.porte").getString();
                g.pose().pushPose();
                g.pose().translate(0, 0, 220);
                g.drawString(font, s, x - font.width(s) / 2, y + 13, 0xFF000000 | CLAIR, true);
                g.pose().popPose();
            }
        }
        g.pose().popPose();
        int i = vise >= 0 ? vise : porte == null ? 0 : porte.ordinal();
        Tenue t = Tenue.values()[i];
        String nom = Component.translatable("behemothmoon.fusion.blason." + t.id).getString();
        var haut = petit(Component.translatable("behemothmoon.heritage.tenue." + t.id + ".haut"), 88);
        var bas = petit(Component.translatable("behemothmoon.heritage.tenue." + t.id + ".b"), 88);
        int y = (int) cy - (12 + 8 * haut.size() + 3 + 8 * bas.size()) / 2;
        float taille = Math.min(1, 92F / font.width(nom));
        ligne(g, cx, y, taille, () -> g.drawString(font, nom, -font.width(nom) / 2, 0, 0xFF000000 | teinte(t), true));
        y += 12;
        for (FormattedCharSequence l : haut) {
            ligne(g, cx, y, 0.75F, () -> g.drawString(font, l, -font.width(l) / 2, 0, 0xFF000000 | CLAIR, false));
            y += 8;
        }
        y += 3;
        for (FormattedCharSequence l : bas) {
            ligne(g, cx, y, 0.75F, () -> g.drawString(font, l, -font.width(l) / 2, 0, 0xFF000000 | SOMBRE, false));
            y += 8;
        }
        String aide = Component.translatable("behemothmoon.fusion.blason.aide").getString();
        g.drawString(font, aide, (int) cx - font.width(aide) / 2, (int) Math.max(4, cy - CHOISI - 18), 0xFF000000 | CLAIR, true);
    }

    private static void ligne(GuiGraphics g, double cx, int y, float taille, Runnable quoi) {
        g.pose().pushPose();
        g.pose().translate(cx, y, 0);
        g.pose().scale(taille, taille, 1);
        quoi.run();
        g.pose().popPose();
    }

    private java.util.List<FormattedCharSequence> petit(Component c, int large) {
        return font.split(c, (int) (large / 0.75F));
    }

    private static int assombrir(int c, float k) {
        return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k);
    }
}
