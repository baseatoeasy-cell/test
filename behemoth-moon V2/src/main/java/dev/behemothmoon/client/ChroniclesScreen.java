package dev.behemothmoon.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The Chronicles of Behemoon: the story of the moon, of its three peoples and of their war, and the plans of the
 * Selenian altar. A Selenian tome (ivory and jade, gold, turquoise ink) laid out like the Lunar Almanac: chapters on
 * bookmark tabs, text flowed into page columns, arrows turning two pages at a time.
 */
public class ChroniclesScreen extends Screen {

    private static final ResourceLocation TEXTURE = BehemothMoon.id("textures/gui/chronicles.png");
    private static final int BOOK_W = 300;
    private static final int BOOK_H = 196;
    private static final int TEX_W = 512;
    private static final int TEX_H = 256;
    private static final int[] COLUMN_X = {22, 164};
    private static final int COLUMN_W = 114;
    private static final int COLUMN_TOP = 18;
    private static final int COLUMN_H = 146;

    private static final int INK = 0x2B3A36;
    private static final int MUTED = 0x6F7F78;
    private static final int TITLE = 0x0F5F5A;
    private static final int ACCENT = 0x1FA89C;
    private static final int GOLD = 0xB8902F;
    private static final int LINK = 0x14655F;

    private enum Chapter {
        HOME("home", 0x1E8C84, () -> new ItemStack(ModItems.CHRONICLES_OF_BEHEMOON.get())),
        BEHEMOON("behemoon", 0x4B2C83, () -> new ItemStack(ModItems.SEAL_BEHEMOTH_MOON.get())),
        SELENIENS("seleniens", 0x2FB3A6, () -> new ItemStack(ModItems.SELENITE.get())),
        CRESCENT("crescent", 0x6A3FB0, () -> new ItemStack(Items.SPYGLASS)),
        LEGION("legion", 0xA3162B, () -> new ItemStack(Items.NETHERITE_SWORD)),
        WAR("war", 0x7A1F6F, () -> new ItemStack(ModItems.BEHEMOTH_SHARD.get())),
        WATCHERS("watchers", 0x3A5C7A, () -> new ItemStack(Items.ENDER_EYE)),
        PATH("path", 0xC9921A, () -> new ItemStack(ModItems.SELENIAN_ALTAR.get()));

        final String key;
        final int color;
        final Supplier<ItemStack> icon;

        Chapter(String key, int color, Supplier<ItemStack> icon) {
            this.key = key;
            this.color = color;
            this.icon = icon;
        }

        Component title() {
            return Component.translatable("behemothmoon.chronicles." + key + ".title");
        }
    }

    private static Chapter lastChapter = Chapter.HOME;

    private Chapter chapter;
    private int spread = 0;
    private List<List<Placed>> columns = new ArrayList<>();
    private int left;
    private int top;
    private PageButton previous;
    private PageButton next;
    private final List<Hotspot> hotspots = new ArrayList<>();

    public ChroniclesScreen() {
        super(Component.translatable("behemothmoon.chronicles.home.title"));
        this.chapter = lastChapter;
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new ChroniclesScreen());
    }

    /** v2.16.0, for the CI captures: the book open on a chapter (by its key, e.g. "path"), at a spread. */
    public static void openAt(String key, int spreadIndex) {
        ChroniclesScreen screen = new ChroniclesScreen();
        Minecraft.getInstance().setScreen(screen);
        for (Chapter c : Chapter.values()) {
            if (c.key.equals(key)) {
                screen.openChapter(c);
            }
        }
        screen.turn(spreadIndex);
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    protected void init() {
        left = (width - BOOK_W) / 2 - 10;
        top = Math.max(2, (height - BOOK_H) / 2);
        previous = addRenderableWidget(new PageButton(left + 20, top + BOOK_H - 27, false, b -> turn(-1), true));
        next = addRenderableWidget(new PageButton(left + BOOK_W - 43, top + BOOK_H - 27, true, b -> turn(1), true));
        relayout();
    }

    private void relayout() {
        columns = layout(build(chapter));
        spread = Mth.clamp(spread, 0, Math.max(0, (columns.size() - 1) / 2));
        updateButtons();
    }

    private void updateButtons() {
        if (previous != null) {
            previous.visible = spread > 0;
            next.visible = (spread + 1) * 2 < columns.size();
        }
    }

    private void turn(int direction) {
        int max = Math.max(0, (columns.size() - 1) / 2);
        spread = Mth.clamp(spread + direction, 0, max);
        updateButtons();
    }

    private void openChapter(Chapter target) {
        if (target != chapter) {
            chapter = target;
            lastChapter = target;
            spread = 0;
            relayout();
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        }
    }

    // ------------------------------------------------------------------ rendering

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        hotspots.clear();
        renderTabs(g);
        g.blit(TEXTURE, left, top, 0, 0, BOOK_W, BOOK_H, TEX_W, TEX_H);
        for (int side = 0; side < 2; side++) {
            int index = spread * 2 + side;
            if (index >= columns.size()) {
                continue;
            }
            int x = left + COLUMN_X[side];
            for (Placed placed : columns.get(index)) {
                placed.element.render(this, g, x, top + COLUMN_TOP + placed.y, mouseX, mouseY);
            }
            String number = (index + 1) + " / " + columns.size();
            g.drawString(font, number, x + (COLUMN_W - font.width(number)) / 2, top + BOOK_H - 24, MUTED, false);
        }
        super.render(g, mouseX, mouseY, partialTick);
        for (Hotspot spot : hotspots) {
            if (spot.contains(mouseX, mouseY)) {
                if (spot.stack != null && !spot.stack.isEmpty()) {
                    g.renderTooltip(font, spot.stack, mouseX, mouseY);
                } else if (spot.tooltip != null) {
                    g.renderTooltip(font, spot.tooltip, mouseX, mouseY);
                }
                break;
            }
        }
    }

    private void renderTabs(GuiGraphics g) {
        Chapter[] chapters = Chapter.values();
        for (int i = 0; i < chapters.length; i++) {
            Chapter c = chapters[i];
            boolean active = c == chapter;
            int x0 = left + BOOK_W - 6;
            int x1 = x0 + (active ? 32 : 26);
            int y0 = top + 6 + i * 20;
            int y1 = y0 + 19;
            g.fill(x0, y0, x1, y1, 0xFF000000 | darken(c.color, 0.55F));
            g.fill(x0, y0 + 1, x1 - 1, y1 - 1, 0xFF000000 | c.color);
            g.fill(x0, y0 + 1, x1 - 1, y0 + 3, 0x30FFFFFF);
            g.renderItem(c.icon.get(), x1 - 19, y0 + 2);
            hotspots.add(new Hotspot(x0, y0, x1 - x0, 19, null, c.title(), c));
        }
    }

    private static int darken(int rgb, float factor) {
        return ((int) (((rgb >> 16) & 0xFF) * factor) << 16) | ((int) (((rgb >> 8) & 0xFF) * factor) << 8) | (int) ((rgb & 0xFF) * factor);
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (Hotspot spot : new ArrayList<>(hotspots)) {
                if (spot.link != null && spot.contains(mouseX, mouseY)) {
                    openChapter(spot.link);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        turn(delta < 0 ? 1 : -1);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_RIGHT || keyCode == InputConstants.KEY_PAGEDOWN) {
            turn(1);
            return true;
        }
        if (keyCode == InputConstants.KEY_LEFT || keyCode == InputConstants.KEY_PAGEUP) {
            turn(-1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ contents

    private static Component t(String key) {
        return Component.translatable("behemothmoon.chronicles." + key);
    }

    private List<Element> build(Chapter c) {
        List<Element> out = new ArrayList<>();
        out.add(new Title(c.title(), font));
        switch (c) {
            case HOME -> {
                out.add(new Para(t("home.intro"), INK, false));
                out.add(new Divider());
                out.add(new Para(t("home.contents").copy().withStyle(ChatFormatting.BOLD), TITLE, true));
                out.add(new Spacer(3));
                for (Chapter chapter : Chapter.values()) {
                    if (chapter != Chapter.HOME) {
                        out.add(new Link(chapter, font));
                    }
                }
            }
            case PATH -> {
                out.add(new Para(t("path.p1"), INK, false));
                out.add(new Divider());
                // v2.16.0: the Star of Passage (behemothmoon:selenian_heart) - its grid is read from the active recipe,
                // so the book always shows what the crafting table and JEI expect
                keepTogether(out, new Para(t("path.astre").copy().withStyle(ChatFormatting.BOLD), TITLE, true), new Spacer(2),
                        new Para(t("path.astre_p"), INK, false), new Spacer(2),
                        new ItemRow(new ItemStack(ModItems.SELENIAN_HEART.get()), ModItems.SELENIAN_HEART.get().getDescription()),
                        new RecipeGrid(BehemothMoon.id("selenian_heart")));
                out.add(new Para(t("path.astre_sources"), MUTED, false));
                out.add(new PageBreak());
                for (int i = 2; i <= 7; i++) {
                    keepTogether(out, new Para(t("path.p" + i), INK, false), new Spacer(3)); // a step never splits
                }
                // each drawing stays on one page with its legend
                out.add(new PageBreak());
                keepTogether(out, new Para(t("path.diagram").copy().withStyle(ChatFormatting.BOLD), TITLE, true), new Spacer(2),
                        new AltarDiagram(false), new Spacer(3), new Para(t("path.legend"), MUTED, false));
                out.add(new PageBreak());
                keepTogether(out, new Para(t("path.side").copy().withStyle(ChatFormatting.BOLD), TITLE, true), new Spacer(2),
                        new AltarDiagram(true), new Spacer(3), new Para(t("path.side_legend"), MUTED, false));
                out.add(new PageBreak());
                out.add(new ItemRow(new ItemStack(ModItems.POLISHED_SELENITE.get()), ModItems.POLISHED_SELENITE.get().getDescription()));
                out.add(new RecipeGrid(BehemothMoon.id("polished_selenite")));
                out.add(new ItemRow(new ItemStack(ModItems.SELENITE_PILLAR.get()), ModItems.SELENITE_PILLAR.get().getDescription()));
                out.add(new RecipeGrid(BehemothMoon.id("selenite_pillar")));
                out.add(new ItemRow(new ItemStack(ModItems.SELENIAN_ALTAR.get()), ModItems.SELENIAN_ALTAR.get().getDescription()));
                out.add(new RecipeGrid(BehemothMoon.id("selenian_altar")));
            }
            default -> {
                int paragraphs = switch (c) {
                    case WATCHERS -> 2;
                    case CRESCENT -> 7; // v2.51.0: on the road, and its mages; v2.36.0: the stopovers and Thalven; v2.24.0: the caves since he fell
                    case LEGION -> 7; // v2.51.0: it digs, its harbours and prisons; v2.36.0: the vigil; v2.25.0: its army on its lands
                    case BEHEMOON -> 5; // v2.12.0: under the lands (stones, ores, caves, woods, boats)
                    case SELENIENS -> 9; // v2.51.0: its villages; v2.36.0: its bridges; v2.35.0: its guard; v2.18.0: the Vale's wildlife; v2.20.0: living in the Vale; v2.33.0: its people
                    default -> 3;
                };
                for (int i = 1; i <= paragraphs; i++) {
                    if (i > 1) {
                        out.add(new Divider());
                    }
                    out.add(new Para(t(c.key + ".p" + i), INK, false));
                }
            }
        }
        return out;
    }

    /** Adds these elements so that they start on a new page if they do not all fit on the current one. */
    private void keepTogether(List<Element> out, Element... group) {
        int size = 0;
        for (Element e : group) {
            size += e instanceof Para para ? para.lines(font).size() * 10 : e.height();
        }
        out.add(new Need(size));
        out.addAll(List.of(group));
    }

    // ------------------------------------------------------------------ layout

    private record Placed(Element element, int y) {
    }

    private List<List<Placed>> layout(List<Element> elements) {
        List<List<Placed>> cols = new ArrayList<>();
        List<Placed> column = new ArrayList<>();
        int y = 0;
        List<Element> flat = new ArrayList<>();
        for (Element e : elements) {
            if (e instanceof Para para) {
                flat.addAll(para.lines(font));
            } else {
                flat.add(e);
            }
        }
        for (Element e : flat) {
            if (e instanceof Need need) {
                if (y + need.size > COLUMN_H && !column.isEmpty()) {
                    cols.add(column);
                    column = new ArrayList<>();
                    y = 0;
                }
                continue;
            }
            if (e instanceof PageBreak) {
                if (!column.isEmpty()) {
                    cols.add(column);
                    column = new ArrayList<>();
                    y = 0;
                }
                continue;
            }
            int needed = e.height();
            if (e instanceof Title || e instanceof ItemRow) {
                needed += 22;
            }
            if (y + needed > COLUMN_H && !column.isEmpty()) {
                cols.add(column);
                column = new ArrayList<>();
                y = 0;
            }
            if (e instanceof Spacer && column.isEmpty()) {
                continue;
            }
            column.add(new Placed(e, y));
            y += e.height();
        }
        if (!column.isEmpty() || cols.isEmpty()) {
            cols.add(column);
        }
        return cols;
    }

    // ------------------------------------------------------------------ elements

    private record Hotspot(int x, int y, int w, int h, @Nullable ItemStack stack, @Nullable Component tooltip, @Nullable Chapter link) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private abstract static class Element {
        abstract int height();

        abstract void render(ChroniclesScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY);
    }

    private static final class PageBreak extends Element {
        @Override
        int height() {
            return 0;
        }

        @Override
        void render(ChroniclesScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        }
    }

    /** Asks for this much room on the page for what follows (a new page otherwise). */
    private static final class Need extends Element {
        private final int size;

        Need(int size) {
            this.size = size;
        }

        @Override
        int height() {
            return 0;
        }

        @Override
        void render(ChroniclesScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        }
    }

    private static final class Spacer extends Element {
        private final int size;

        Spacer(int size) {
            this.size = size;
        }

        @Override
        int height() {
            return size;
        }

        @Override
        void render(ChroniclesScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        }
    }

    /** A chapter title, on as many lines as it needs, underlined with gold. */
    private static final class Title extends Element {
        private final List<FormattedCharSequence> lines;

        Title(Component text, Font font) {
            this.lines = font.split(text.copy().withStyle(ChatFormatting.BOLD), COLUMN_W);
        }

        @Override
        int height() {
            return 7 + 10 * Math.max(1, lines.size());
        }

        @Override
        void render(ChroniclesScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
            Font font = screen.font;
            for (int i = 0; i < lines.size(); i++) {
                FormattedCharSequence line = lines.get(i);
                g.drawString(font, line, x + (COLUMN_W - font.width(line)) / 2, y + 1 + i * 10, TITLE, false);
            }
            int under = y + 2 + 10 * Math.max(1, lines.size());
            int mid = x + COLUMN_W / 2;
            g.fill(x + 10, under, mid - 4, under + 1, 0xFF000000 | GOLD);
            g.fill(mid + 4, under, x + COLUMN_W - 10, under + 1, 0xFF000000 | GOLD);
            g.fill(mid - 2, under - 1, mid + 2, under + 2, 0xFF000000 | ACCENT);
        }
    }

    private static final class Divider extends Element {
        @Override
        int height() {
            return 9;
        }

        @Override
        void render(ChroniclesScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
            int mid = x + COLUMN_W / 2;
            for (int dx = -12; dx <= 12; dx += 12) {
                g.fill(mid + dx - 1, y + 3, mid + dx + 1, y + 5, 0xFF000000 | (dx == 0 ? ACCENT : GOLD));
            }
        }
    }

    private static final class Para extends Element {
        private final Component text;
        private final int color;
        private final boolean centered;

        Para(Component text, int color, boolean centered) {
            this.text = text;
            this.color = color;
            this.centered = centered;
        }

        List<Element> lines(Font font) {
            List<Element> out = new ArrayList<>();
            for (FormattedCharSequence line : font.split(text, COLUMN_W)) {
                out.add(new Line(line, color, centered));
            }
            if (out.isEmpty()) {
                out.add(new Spacer(10));
            }
            return out;
        }

        @Override
        int height() {
            return 10;
        }

        @Override
        void render(ChroniclesScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        }
    }

    private static final class Line extends Element {
        private final FormattedCharSequence text;
        private final int color;
        private final boolean centered;

        Line(FormattedCharSequence text, int color, boolean centered) {
            this.text = text;
            this.color = color;
            this.centered = centered;
        }

        @Override
        int height() {
            return 10;
        }

        @Override
        void render(ChroniclesScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
            int dx = centered ? (COLUMN_W - screen.font.width(text)) / 2 : 0;
            g.drawString(screen.font, text, x + dx, y, color, false);
        }
    }

    private static final class ItemRow extends Element {
        private final ItemStack stack;
        private final Component name;

        ItemRow(ItemStack stack, Component name) {
            this.stack = stack;
            this.name = name;
        }

        @Override
        int height() {
            return 21;
        }

        @Override
        void render(ChroniclesScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
            g.renderItem(stack, x, y + 1);
            screen.hotspots.add(new Hotspot(x, y + 1, 16, 16, stack, null, null));
            List<FormattedCharSequence> lines = screen.font.split(name, COLUMN_W - 20);
            if (lines.size() == 1) {
                g.drawString(screen.font, lines.get(0), x + 20, y + 5, TITLE, false);
            } else if (!lines.isEmpty()) {
                g.drawString(screen.font, lines.get(0), x + 20, y, TITLE, false);
                g.drawString(screen.font, lines.get(1), x + 20, y + 10, TITLE, false);
            }
        }
    }

    /** A chapter of the table of contents: its icon and its name (on two lines if it is long). */
    private static final class Link extends Element {
        private final Chapter target;
        private final int lines;

        Link(Chapter target, Font font) {
            this.target = target;
            this.lines = Math.max(1, font.split(target.title(), COLUMN_W - 20).size());
        }

        @Override
        int height() {
            return lines > 1 ? 23 : 19;
        }

        @Override
        void render(ChroniclesScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
            int h = height() - 1;
            boolean hover = mouseX >= x && mouseX < x + COLUMN_W && mouseY >= y && mouseY < y + h;
            if (hover) {
                g.fill(x - 2, y, x + COLUMN_W + 2, y + h, 0x22000000 | target.color);
            }
            g.renderItem(target.icon.get(), x, y + (h - 16) / 2);
            MutableComponent text = target.title().copy();
            if (hover) {
                text.withStyle(ChatFormatting.UNDERLINE);
            }
            List<FormattedCharSequence> split = screen.font.split(text, COLUMN_W - 20);
            int ty = y + (h - split.size() * 10) / 2 + 1;
            for (FormattedCharSequence line : split) {
                g.drawString(screen.font, line, x + 20, ty, hover ? ACCENT : LINK, false);
                ty += 10;
            }
            screen.hotspots.add(new Hotspot(x - 2, y, COLUMN_W + 4, h, null, null, target));
        }
    }

    /**
     * The altar seen from above (a 5x5 platform, the pillars on the corners, the altar in the centre) or from the side
     * (the platform, the pillars two blocks high crowned with raw selenite, the altar standing on the platform).
     */
    private static final class AltarDiagram extends Element {
        private static final int SIZE = 17;
        private final boolean side;

        AltarDiagram(boolean side) {
            this.side = side;
        }

        private int rows() {
            return side ? 4 : 5;
        }

        @Override
        int height() {
            return rows() * SIZE + 4;
        }

        @Override
        void render(ChroniclesScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
            int x0 = x + (COLUMN_W - SIZE * 5) / 2;
            int y0 = y + 2;
            ItemStack polished = new ItemStack(ModItems.POLISHED_SELENITE.get());
            ItemStack pillar = new ItemStack(ModItems.SELENITE_PILLAR.get());
            ItemStack altar = new ItemStack(ModItems.SELENIAN_ALTAR.get());
            ItemStack crystal = new ItemStack(ModItems.SELENITE.get());
            g.fill(x0 - 2, y0 - 2, x0 + SIZE * 5 + 2, y0 + SIZE * rows() + 2, 0xFF000000 | GOLD);
            g.fill(x0 - 1, y0 - 1, x0 + SIZE * 5 + 1, y0 + SIZE * rows() + 1, side ? 0xFFDCEBF0 : 0xFFE9F2EC);
            for (int row = 0; row < rows(); row++) {
                for (int col = 0; col < 5; col++) {
                    boolean edge = col == 0 || col == 4;
                    ItemStack stack;
                    boolean marked;
                    if (side) {
                        // row 0: crowns, rows 1-2: pillars (the altar on row 2), row 3: the platform
                        stack = row == 3 ? polished : edge ? (row == 0 ? crystal : pillar) : (row == 2 && col == 2 ? altar : ItemStack.EMPTY);
                        marked = row < 3 && (edge || col == 2) && !stack.isEmpty();
                    } else {
                        boolean corner = (row == 0 || row == 4) && edge;
                        boolean center = row == 2 && col == 2;
                        stack = corner ? pillar : center ? altar : polished;
                        marked = corner || center;
                    }
                    int sx = x0 + col * SIZE + 1;
                    int sy = y0 + row * SIZE + 1;
                    if (side && col == 0) {
                        // the layer number, from the ground up
                        String layer = Integer.toString(rows() - row);
                        g.drawString(screen.font, layer, x0 - 4 - screen.font.width(layer), sy + 4, GOLD, false);
                    }
                    if (stack.isEmpty()) {
                        continue;
                    }
                    if (marked) {
                        g.fill(sx - 1, sy - 1, sx + 16, sy + 16, 0x5520B0A4);
                    }
                    g.renderItem(stack, sx, sy);
                    screen.hotspots.add(new Hotspot(sx, sy, 16, 16, stack, null, null));
                }
            }
        }
    }

    private static final class RecipeGrid extends Element {
        private final ResourceLocation id;

        RecipeGrid(ResourceLocation id) {
            this.id = id;
        }

        @Override
        int height() {
            return 60;
        }

        private static void slot(GuiGraphics g, int x, int y) {
            g.fill(x, y, x + 18, y + 18, 0xFF6F8F86);
            g.fill(x + 1, y + 1, x + 18, y + 18, 0xFFF4F8F2);
            g.fill(x + 1, y + 1, x + 17, y + 17, 0xFFD6E6DE);
        }

        @Override
        void render(ChroniclesScreen screen, GuiGraphics g, int x, int y, int mouseX, int mouseY) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) {
                return;
            }
            Optional<? extends Recipe<?>> found = mc.level.getRecipeManager().byKey(id);
            int gx = x + 4;
            int gy = y + 3;
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 3; col++) {
                    slot(g, gx + col * 18, gy + row * 18);
                }
            }
            int rx = x + COLUMN_W - 24;
            int ry = gy + 18;
            g.drawString(screen.font, "➜", gx + 58, ry + 5, MUTED, false);
            slot(g, rx, ry);
            if (found.isEmpty()) {
                g.drawString(screen.font, "?", rx + 6, ry + 5, ACCENT, false);
                return;
            }
            Recipe<?> recipe = found.get();
            int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
            List<Ingredient> ingredients = recipe.getIngredients();
            long tick = Util.getMillis() / 1000L;
            for (int i = 0; i < ingredients.size() && i < 9; i++) {
                ItemStack[] options = ingredients.get(i).getItems();
                if (options.length == 0) {
                    continue;
                }
                ItemStack stack = options[(int) (tick % options.length)];
                int sx = gx + (i % width) * 18 + 1;
                int sy = gy + (i / width) * 18 + 1;
                g.renderItem(stack, sx, sy);
                screen.hotspots.add(new Hotspot(sx, sy, 16, 16, stack, null, null));
            }
            ItemStack result = recipe.getResultItem(mc.level.registryAccess());
            g.renderItem(result, rx + 1, ry + 1);
            g.renderItemDecorations(screen.font, result, rx + 1, ry + 1);
            screen.hotspots.add(new Hotspot(rx + 1, ry + 1, 16, 16, result, null, null));
        }
    }
}
