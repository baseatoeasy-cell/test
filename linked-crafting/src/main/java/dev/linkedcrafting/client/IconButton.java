package dev.linkedcrafting.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.function.IntSupplier;

/**
 * Small square button drawn from the GUI sheet: a background (normal / hovered) and an icon on top.
 */
public class IconButton extends AbstractButton {

    private final ResourceLocation texture;
    private final int bgU;
    private final int bgV;
    private final IntSupplier iconU;
    private final int iconV;
    private final int iconSize;
    private final Runnable action;

    public IconButton(int x, int y, int size, ResourceLocation texture, int bgU, int bgV,
                      IntSupplier iconU, int iconV, int iconSize, Component message, Runnable action) {
        super(x, y, size, size, message);
        this.texture = texture;
        this.bgU = bgU;
        this.bgV = bgV;
        this.iconU = iconU;
        this.iconV = iconV;
        this.iconSize = iconSize;
        this.action = action;
        this.setTooltip(Tooltip.create(message));
    }

    public void setTooltipText(Component text) {
        this.setMessage(text);
        this.setTooltip(Tooltip.create(text));
    }

    @Override
    public void onPress() {
        action.run();
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int u = bgU + (this.isHovered() ? width : 0);
        g.blit(texture, getX(), getY(), u, bgV, width, height, LinkedCraftingScreen.TEX_W, LinkedCraftingScreen.TEX_H);
        int offset = (width - iconSize) / 2;
        g.blit(texture, getX() + offset, getY() + offset, iconU.getAsInt(), iconV, iconSize, iconSize,
                LinkedCraftingScreen.TEX_W, LinkedCraftingScreen.TEX_H);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
