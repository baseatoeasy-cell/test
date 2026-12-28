package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.fusion.Foyer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;
import java.util.Locale;

/** v2.45.0 - the hearth of Vesh: its fuel under its flame, what it gives, how long it still burns, and its reserve. */
public final class FoyerEcran extends AbstractContainerScreen<Foyer.Menu> {

    private static final ResourceLocation FOND = BehemothMoon.id("textures/gui/foyer_de_vesh.png");

    public FoyerEcran(Foyer.Menu m, Inventory i, Component t) {
        super(m, i, t);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = imageHeight - 94;
    }

    /** 1200 -> 1.2 k, 60000000 -> 60 M. */
    public static String court(long n) {
        double v = n;
        String u = "";
        for (String k : new String[]{"k", "M", "G"}) {
            if (v < 1000) {
                break;
            }
            v /= 1000;
            u = " " + k;
        }
        return (v == Math.rint(v) || v >= 100 ? String.valueOf(Math.round(v)) : String.format(Locale.ROOT, "%.1f", v)) + u;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
        if (menu.getCarried().isEmpty() && mx >= leftPos + 147 && mx < leftPos + 165 && my >= topPos + 16 && my < topPos + 70) {
            g.renderComponentTooltip(font, List.of(Component.literal(String.format(Locale.ROOT, "%,d FE", menu.reserve())), Component.literal(String.format(Locale.ROOT, "/ %,d FE", Foyer.PLEIN)).withStyle(net.minecraft.ChatFormatting.GRAY)), mx, my);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.blit(FOND, x, y, 0, 0, imageWidth, imageHeight);
        int h = (int) (52L * menu.reserve() / Foyer.PLEIN);
        if (menu.reserve() > 0) {
            h = Math.max(1, h);
        }
        g.blit(FOND, x + 148, y + 17 + 52 - h, 176, 52 - h, 16, h);
        if (menu.reste() > 0 && menu.total() > 0) {
            int f = Math.max(1, (int) Math.ceil(24.0 * menu.reste() / menu.total()));
            g.blit(FOND, x + 24, y + 19 + 24 - f, 192, 24 - f, 20, f);
        }
        int gris = 0xFF404040, rose = 0xFFB01060;
        if (menu.reste() > 0) {
            g.drawString(font, Component.translatable("behemothmoon.foyer.debit", court(menu.debit())), x + 54, y + 22, rose, false);
            int s = menu.reste() / 20;
            g.drawString(font, Component.translatable("behemothmoon.foyer.reste", s / 60, String.format("%02d", s % 60)), x + 54, y + 34, gris, false);
        } else {
            g.drawString(font, Component.translatable("behemothmoon.foyer.eteint"), x + 54, y + 28, gris, false);
        }
        g.drawString(font, Component.translatable("behemothmoon.foyer.reserve", court(menu.reserve())), x + 54, y + 46, gris, false);
        if (menu.vesh()) {
            g.drawString(font, Component.translatable("behemothmoon.foyer.lune"), x + 54, y + 58, rose, false);
        }
    }
}
