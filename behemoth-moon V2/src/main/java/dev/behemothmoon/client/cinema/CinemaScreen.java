package dev.behemothmoon.client.cinema;

import dev.behemothmoon.client.BehemoonTitle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** v2.38.0 - what lies over the film: its bars, its black, the title at the end; it also keeps the keys and the mouse away from the game. */
public final class CinemaScreen extends Screen {

    private static boolean space;

    CinemaScreen() {
        super(Component.empty());
        space = false;
    }

    static boolean holding() {
        return space;
    }

    @Override
    protected void init() {
        GLFW.glfwSetInputMode(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
    }

    @Override
    public void removed() {
        space = false;
        GLFW.glfwSetInputMode(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ESCAPE) {
            space = true;
        }
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ESCAPE) {
            space = false;
        }
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        int w = g.guiWidth(), h = g.guiHeight();
        float black = CinemaClient.black();
        if (black > 0.003F) {
            g.fill(0, 0, w, h, (int) (black * 255) << 24);
        }
        int bar = Math.round(h * 0.085F * CinemaClient.bars());
        g.fill(0, 0, w, bar, 0xFF000000);
        g.fill(0, h - bar, w, h, 0xFF000000);
        BehemoonTitle.draw(g);
        float skip = CinemaClient.skipping();
        if (skip >= 0) {
            float a = Math.max(skip > 0 ? 1 : 0, Mth.clamp(6 - CinemaClient.beganAgo(), 0, 1));
            if (a > 0.05F) {
                Component c = Component.translatable("behemothmoon.cinema.skip");
                int x = w - font.width(c) - 10, y = h - Math.max(bar / 2 + 4, 14);
                g.drawString(font, c, x, y, (int) (a * 200) << 24 | 0xC9F7EF, false);
                g.fill(x, y + 10, x + Math.round(font.width(c) * Mth.clamp(skip, 0, 1)), y + 11, (int) (a * 255) << 24 | 0x5FE8D6);
            }
        }
    }
}
