package dev.behemothmoon.client;

import dev.behemothmoon.camp.AnvilWork;
import dev.behemothmoon.camp.RegionAnvil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * v2.31.0 - the regional anvils' own screen, drawn for the JEI guides (Alexandre: "des exemples d'usage avec le même
 * menu"): the tab's background from the tabs' row to the button, its tabs with the shown one active, the labels, the
 * action button and the price of the example.
 */
public final class AtelierGuide {

    /** The part of the 256 x 228 screen shown: x from 7, y from 27, 242 x 93. */
    public static final int X0 = 7, Y0 = 27, W = 242, H = 93;

    private AtelierGuide() {
    }

    /** Where a slot of the screen lands in the guide: {equipment x, y, ingredient x, y, preview x, y}. */
    public static int[] slots(RegionAnvil.Kind kind, int tab) {
        AnvilLayouts.Tab t = AnvilLayouts.of(kind).tabs()[tab];
        return new int[]{t.equipment()[0] - X0, t.equipment()[1] - Y0, t.ingredient()[0] - X0, t.ingredient()[1] - Y0, t.preview()[0] - X0, t.preview()[1] - Y0};
    }

    public static void draw(GuiGraphics g, RegionAnvil.Kind kind, int tab, Component price, Component note) {
        AnvilLayouts.Layout layout = AnvilLayouts.of(kind);
        AnvilLayouts.Tab t = layout.tabs()[tab];
        String theme = layout.theme();
        var font = Minecraft.getInstance().font;
        g.pose().pushPose();
        g.pose().translate(-X0, -Y0, 0);
        g.blit(new ResourceLocation("behemothmoon", t.background()), X0, Y0, X0, Y0, W, H, 256, 228);
        int tw = theme.equals("eclipsite") ? 54 : 70;
        for (int i = 0; i < t.tabs().length; i++) {
            int[] r = t.tabs()[i];
            ResourceLocation s = new ResourceLocation("behemothmoon", "textures/gui/enclumes/" + theme + "_onglet_" + (i == tab ? "active" : "normal") + ".png");
            if (r[2] == tw) {
                g.blit(s, r[0], r[1], 0, 0, tw, 15, tw, 15);
            } else {
                g.blit(s, r[0], r[1], 0, 0, 3, 15, tw, 15);
                g.blit(s, r[0] + 3, r[1], r[2] - 6, 15, 3, 0, tw - 6, 15, tw, 15);
                g.blit(s, r[0] + r[2] - 3, r[1], tw - 3, 0, 3, 15, tw, 15);
            }
        }
        int[] b = t.button();
        g.blit(new ResourceLocation("behemothmoon", "textures/gui/enclumes/" + theme + "_action_active.png"), b[0], b[1], 0, 0, 95, 16, 95, 16);
        AnvilWork.Mode mode = layout.modes()[tab];
        for (AnvilLayouts.Text x : t.texts()) {
            Component c = null;
            if (x.id().startsWith("tab")) {
                int i = x.id().charAt(3) - '0';
                c = i < layout.modes().length ? Component.translatable("behemothmoon.atelier.tab." + layout.modes()[i].name().toLowerCase(java.util.Locale.ROOT)) : null;
            } else if (x.id().equals("button")) {
                c = Component.translatable("behemothmoon.atelier.btn." + mode.name().toLowerCase(java.util.Locale.ROOT));
            } else if (x.id().equals("price")) {
                c = price;
            }
            if (c == null || x.y() < Y0 || x.y() > Y0 + H - 8) {
                continue;
            }
            String s = c.getString();
            if (font.width(s) > x.maxWidth()) {
                s = font.plainSubstrByWidth(s, x.maxWidth() - font.width("…")) + "…";
            }
            int w = font.width(s);
            int px = x.align() == 'c' ? x.x() - w / 2 : x.align() == 'r' ? x.x() - w : x.x();
            g.drawString(font, s, px, x.y(), x.color(), false);
        }
        g.pose().popPose();
        if (note != null) {
            int y = H + 2;
            for (var line : font.split(note, W - 4)) {
                g.drawString(font, line, 2, y, 0xFF404040, false);
                y += 10;
            }
        }
    }
}
