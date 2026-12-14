package dev.behemothmoon.client;

import dev.behemothmoon.farm.Fumoir;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * v2.28.0 - the Fumoir ecarlate's screen: five hooks over their five outputs, each with its arrow filling as its piece
 * smokes; the one fuel under its flame; the salt, which seasons what comes out (hovered: what it does).
 */
public class FumoirScreen extends AbstractContainerScreen<Fumoir.FumoirMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("behemothmoon", "textures/gui/fumoir.png");

    public FumoirScreen(Fumoir.FumoirMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
        int x = leftPos, y = topPos;
        if (menu.getCarried().isEmpty() && mx >= x + 142 && mx < x + 160 && my >= y + 52 && my < y + 70 && !menu.slots.get(Fumoir.SALT).hasItem()) {
            g.renderTooltip(font, Component.translatable("behemothmoon.fumoir.sel"), mx, my);
        }
        if (menu.getCarried().isEmpty() && mx >= x + 16 && mx < x + 34 && my >= y + 52 && my < y + 70 && !menu.slots.get(Fumoir.FUEL).hasItem()) {
            g.renderTooltip(font, Component.translatable("behemothmoon.fumoir.combustible"), mx, my);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight);
        float burn = menu.burn();
        if (burn > 0) {
            int h = Math.max(1, Math.round(14 * burn));
            g.blit(TEXTURE, x + 18, y + 36 + 14 - h, 176, 14 - h, 14, h);
        }
        for (int i = 0; i < Fumoir.LANES; i++) {
            int h = Math.round(10 * menu.progress(i));
            if (h > 0) {
                g.blit(TEXTURE, x + 43 + i * 18 + 5, y + 36, 176, 16, 8, h);
            }
        }
    }
}
