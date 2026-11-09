package dev.behemothmoon.client;

import dev.behemothmoon.world.LunarReport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;

/** Opens the Lunar Almanac as a vanilla book, paginated with the player's own font. */
public final class ClientAlmanac {

    /** Same values as BookViewScreen: 114 px wide text, 14 lines per page. */
    private static final int PAGE_WIDTH = 114;
    private static final int PAGE_LINES = 14;

    private ClientAlmanac() {
    }

    public static void open(List<LunarReport.Block> blocks) {
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        List<Component> pages = new ArrayList<>();
        MutableComponent page = Component.empty();
        int lines = 0;

        for (LunarReport.Block block : blocks) {
            int blockLines = Math.max(1, font.split(block.text(), PAGE_WIDTH).size());
            boolean full = lines + blockLines > PAGE_LINES;
            if ((block.pageBreak() || full) && lines > 0) {
                pages.add(page);
                page = Component.empty();
                lines = 0;
            }
            if (lines > 0) {
                page.append("\n");
            }
            page.append(block.text());
            lines += blockLines;
        }
        if (lines > 0 || pages.isEmpty()) {
            pages.add(page);
        }

        minecraft.setScreen(new BookViewScreen(new BookViewScreen.BookAccess() {
            @Override
            public int getPageCount() {
                return pages.size();
            }

            @Override
            public FormattedText getPageRaw(int index) {
                return index >= 0 && index < pages.size() ? pages.get(index) : FormattedText.EMPTY;
            }
        }));
    }
}
