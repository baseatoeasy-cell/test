package dev.linkedcrafting.client;

import dev.linkedcrafting.LinkedCrafting;
import dev.linkedcrafting.menu.LinkedCraftingMenu;
import dev.linkedcrafting.network.ModNetwork;
import dev.linkedcrafting.network.StorageClickPacket;
import dev.linkedcrafting.storage.StorageEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Crafting table screen with a storage panel on the left:
 * search field, sort button, 5x7 item list with scrollbar, and two buttons under the result slot.
 */
public class LinkedCraftingScreen extends AbstractContainerScreen<LinkedCraftingMenu> {

    public static final ResourceLocation TEXTURE = LinkedCrafting.id("textures/gui/linked_crafting_table.png");
    public static final int TEX_W = 512;
    public static final int TEX_H = 256;

    // Panel geometry (relative to the GUI origin)
    public static final int COLS = 5;
    public static final int ROWS = 7;
    public static final int GRID_X = 8;
    public static final int GRID_Y = 32;
    private static final int CELL = 18;
    private static final int SCROLL_X = 101;
    private static final int SCROLL_Y = 32;
    private static final int SCROLL_H = ROWS * CELL - 2;
    private static final int KNOB_W = 12;
    private static final int KNOB_H = 15;
    private static final int MAIN_X = LinkedCraftingMenu.PANEL_WIDTH;

    // Sprite sheet
    private static final int KNOB_U = 0, KNOB_V = 176;
    private static final int SMALL_BG_U = 24, SMALL_BG_V = 176;
    private static final int BIG_BG_U = 48, BIG_BG_V = 176;
    private static final int SORT_ICON_V = 192;
    private static final int ACTION_ICON_V = 202;

    // Remembered while the game runs
    private static String lastSearch = "";
    private static SortMode sortMode = SortMode.COUNT;

    private EditBox searchBox;
    private IconButton sortButton;
    private int scrollRow;
    private boolean draggingScroll;

    private List<StorageEntry> view = List.of();
    private int viewVersion = -1;
    private String viewQuery = null;
    private SortMode viewSort = null;

    public LinkedCraftingScreen(LinkedCraftingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = MAIN_X + 176;
        this.imageHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = MAIN_X + 28;
        this.titleLabelY = 6;
        this.inventoryLabelX = MAIN_X + 8;
        this.inventoryLabelY = this.imageHeight - 94;

        searchBox = new EditBox(this.font, leftPos + 10, topPos + 19, 84, 9, Component.translatable("gui.linkedcrafting.search"));
        searchBox.setMaxLength(64);
        searchBox.setBordered(false);
        searchBox.setTextColor(0xFFFFFF);
        searchBox.setValue(lastSearch);
        searchBox.setResponder(text -> {
            lastSearch = text;
            scrollRow = 0;
        });
        this.addRenderableWidget(searchBox);

        sortButton = this.addRenderableWidget(new IconButton(leftPos + SCROLL_X, topPos + 17, 12, TEXTURE,
                SMALL_BG_U, SMALL_BG_V, () -> sortMode.iconU, SORT_ICON_V, 8, sortTooltip(), this::cycleSort));

        int buttonsY = topPos + 61;
        this.addRenderableWidget(new IconButton(leftPos + MAIN_X + 117, buttonsY, 14, TEXTURE,
                BIG_BG_U, BIG_BG_V, () -> 0, ACTION_ICON_V, 10,
                Component.translatable("gui.linkedcrafting.clear_grid"),
                () -> pressMenuButton(LinkedCraftingMenu.BUTTON_CLEAR_GRID)));
        this.addRenderableWidget(new IconButton(leftPos + MAIN_X + 133, buttonsY, 14, TEXTURE,
                BIG_BG_U, BIG_BG_V, () -> 10, ACTION_ICON_V, 10,
                Component.translatable("gui.linkedcrafting.deposit_inventory"),
                () -> pressMenuButton(LinkedCraftingMenu.BUTTON_DEPOSIT_INVENTORY)));
    }

    private void pressMenuButton(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    private Component sortTooltip() {
        return Component.translatable("gui.linkedcrafting.sort", Component.translatable(sortMode.key));
    }

    private void cycleSort() {
        SortMode[] all = SortMode.values();
        sortMode = all[(sortMode.ordinal() + 1) % all.length];
        sortButton.setTooltipText(sortTooltip());
    }

    // ------------------------------------------------------------------------------------------------
    // Data
    // ------------------------------------------------------------------------------------------------

    private List<StorageEntry> view() {
        String query = searchBox == null ? "" : searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        if (menu.getClientVersion() != viewVersion || !query.equals(viewQuery) || sortMode != viewSort) {
            viewVersion = menu.getClientVersion();
            viewQuery = query;
            viewSort = sortMode;
            view = buildView(menu.getClientEntries(), query, sortMode);
            scrollRow = Mth.clamp(scrollRow, 0, maxScroll());
        }
        return view;
    }

    private static List<StorageEntry> buildView(List<StorageEntry> entries, String query, SortMode mode) {
        Map<Integer, String> names = new HashMap<>();
        String[] tokens = query.isEmpty() ? new String[0] : query.split("\\s+");
        List<StorageEntry> out = new ArrayList<>(entries.size());
        for (StorageEntry e : entries) {
            if (tokens.length == 0 || matches(e.stack(), tokens, names, e.id())) {
                out.add(e);
            }
        }
        Comparator<StorageEntry> byName = Comparator.comparing(e -> name(e, names));
        Comparator<StorageEntry> comparator = switch (mode) {
            case COUNT -> Comparator.comparingLong(StorageEntry::count).reversed().thenComparing(byName);
            case NAME -> byName.thenComparing(Comparator.comparingLong(StorageEntry::count).reversed());
            case MOD -> Comparator.<StorageEntry, String>comparing(e -> modId(e.stack())).thenComparing(byName);
        };
        out.sort(comparator);
        return out;
    }

    private static String name(StorageEntry e, Map<Integer, String> cache) {
        return cache.computeIfAbsent(e.id(), id -> e.stack().getHoverName().getString().toLowerCase(Locale.ROOT));
    }

    private static String modId(ItemStack stack) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key == null ? "" : key.getNamespace();
    }

    private static boolean matches(ItemStack stack, String[] tokens, Map<Integer, String> names, int id) {
        for (String token : tokens) {
            if (token.startsWith("@") && token.length() > 1) {
                String q = token.substring(1);
                String mod = modId(stack);
                String modName = ModList.get().getModContainerById(mod)
                        .map(c -> c.getModInfo().getDisplayName().toLowerCase(Locale.ROOT)).orElse(mod);
                if (!mod.contains(q) && !modName.contains(q)) {
                    return false;
                }
            } else if (token.startsWith("#") && token.length() > 1) {
                String q = token.substring(1);
                if (stack.getTags().noneMatch(t -> t.location().toString().contains(q))) {
                    return false;
                }
            } else {
                String n = names.computeIfAbsent(id, i -> stack.getHoverName().getString().toLowerCase(Locale.ROOT));
                if (!n.contains(token)) {
                    return false;
                }
            }
        }
        return true;
    }

    private int totalRows() {
        return (view.size() + COLS - 1) / COLS;
    }

    private int maxScroll() {
        return Math.max(0, totalRows() - ROWS);
    }

    /** Index in {@link #view} of the entry under the mouse, or -1. */
    private int entryIndexAt(double mouseX, double mouseY) {
        if (!inGrid(mouseX, mouseY)) {
            return -1;
        }
        int col = (int) ((mouseX - leftPos - GRID_X + 1) / CELL);
        int row = (int) ((mouseY - topPos - GRID_Y + 1) / CELL);
        if (col < 0 || col >= COLS || row < 0 || row >= ROWS) {
            return -1;
        }
        int index = (scrollRow + row) * COLS + col;
        return index < view().size() ? index : -1;
    }

    private boolean inGrid(double mouseX, double mouseY) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos;
        return x >= GRID_X - 1 && x < GRID_X - 1 + COLS * CELL && y >= GRID_Y - 1 && y < GRID_Y - 1 + ROWS * CELL;
    }

    private boolean inPanel(double mouseX, double mouseY) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos;
        return x >= 0 && x < MAIN_X && y >= 0 && y < imageHeight;
    }

    private boolean inScrollbar(double mouseX, double mouseY) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos;
        return x >= SCROLL_X && x < SCROLL_X + KNOB_W && y >= SCROLL_Y && y < SCROLL_Y + SCROLL_H;
    }

    /** The stack under the mouse in the panel (used by JEI for R / U lookups). */
    @Nullable
    public ItemStack getPanelStackAt(double mouseX, double mouseY) {
        int index = entryIndexAt(mouseX, mouseY);
        return index < 0 ? null : view().get(index).stack();
    }

    /** Screen-space top-left corner of the panel cell under the mouse, or null. */
    @Nullable
    public int[] getPanelCellAt(double mouseX, double mouseY) {
        int index = entryIndexAt(mouseX, mouseY);
        if (index < 0) {
            return null;
        }
        int visible = index - scrollRow * COLS;
        return new int[]{leftPos + GRID_X + (visible % COLS) * CELL, topPos + GRID_Y + (visible / COLS) * CELL};
    }

    // ------------------------------------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------------------------------------

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        renderPanelTooltip(g, mouseX, mouseY);
        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, TEX_W, TEX_H);

        List<StorageEntry> entries = view();

        // scrollbar knob
        int max = maxScroll();
        int knobY = topPos + SCROLL_Y + (max == 0 ? 0 : (int) ((SCROLL_H - KNOB_H) * (scrollRow / (float) max)));
        g.blit(TEXTURE, leftPos + SCROLL_X, knobY, KNOB_U + (max == 0 ? KNOB_W : 0), KNOB_V, KNOB_W, KNOB_H, TEX_W, TEX_H);

        // items
        int hovered = entryIndexAt(mouseX, mouseY);
        int first = scrollRow * COLS;
        for (int i = 0; i < ROWS * COLS; i++) {
            int index = first + i;
            if (index >= entries.size()) {
                break;
            }
            StorageEntry e = entries.get(index);
            int x = leftPos + GRID_X + (i % COLS) * CELL;
            int y = topPos + GRID_Y + (i / COLS) * CELL;
            g.renderItem(e.stack(), x, y);
            renderCount(g, e, x, y);
            if (index == hovered) {
                renderSlotHighlight(g, x, y, 0);
            }
        }
    }

    private void renderCount(GuiGraphics g, StorageEntry e, int x, int y) {
        long count = e.count();
        if (count < 100) {
            // vanilla look (also draws the durability bar of damaged tools)
            g.renderItemDecorations(this.font, e.stack(), x, y, count == 1 ? null : Long.toString(count));
            return;
        }
        // 3+ digits: half-size text, like storage terminals, so the icon stays readable
        g.renderItemDecorations(this.font, e.stack(), x, y, "");
        String text = compact(count);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.pose().scale(0.5f, 0.5f, 1f);
        int tx = (x + 17) * 2 - this.font.width(text) - 1;
        int ty = (y + 17) * 2 - this.font.lineHeight;
        g.drawString(this.font, text, tx, ty, 0xFFFFFF, true);
        g.pose().popPose();
    }

    static String compact(long n) {
        if (n < 1000) {
            return Long.toString(n);
        }
        String[] units = {"k", "M", "G", "T"};
        double value = n;
        int unit = -1;
        while (value >= 1000 && unit < units.length - 1) {
            value /= 1000;
            unit++;
        }
        String number = value < 10 ? String.format(Locale.ROOT, "%.1f", Math.floor(value * 10) / 10) : Long.toString((long) value);
        if (number.endsWith(".0")) {
            number = number.substring(0, number.length() - 2);
        }
        return number + units[unit];
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);

        int blocks = menu.getClientStorageBlocks();
        Component panelTitle = Component.translatable("gui.linkedcrafting.storage", blocks);
        g.drawString(this.font, panelTitle, 8, 6, 0x404040, false);

        if (searchBox != null && searchBox.getValue().isEmpty() && !searchBox.isFocused()) {
            g.drawString(this.font, Component.translatable("gui.linkedcrafting.search_hint"), 10, 19, 0x8B8B8B, false);
        }

        List<StorageEntry> entries = view();
        if (entries.isEmpty()) {
            Component message = blocks == 0
                    ? Component.translatable("gui.linkedcrafting.no_storage")
                    : menu.getClientEntries().isEmpty()
                    ? Component.translatable("gui.linkedcrafting.storage_empty")
                    : Component.translatable("gui.linkedcrafting.no_match");
            List<FormattedCharSequence> lines = this.font.split(message, COLS * CELL - 8);
            int centerX = GRID_X - 1 + COLS * CELL / 2;
            int y = GRID_Y + (ROWS * CELL - lines.size() * 10) / 2;
            for (FormattedCharSequence line : lines) {
                g.drawString(this.font, line, centerX - this.font.width(line) / 2, y, 0x404040, false);
                y += 10;
            }
        }
    }

    private void renderPanelTooltip(GuiGraphics g, int mouseX, int mouseY) {
        if (!this.menu.getCarried().isEmpty()) {
            return;
        }
        int index = entryIndexAt(mouseX, mouseY);
        if (index < 0) {
            return;
        }
        StorageEntry e = view().get(index);
        List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(this.minecraft, e.stack()));
        lines.add(Component.translatable("gui.linkedcrafting.amount",
                NumberFormat.getIntegerInstance().format(e.count())).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("gui.linkedcrafting.click_help").withStyle(ChatFormatting.DARK_GRAY));
        g.renderTooltip(this.font, lines, e.stack().getTooltipImage(), mouseX, mouseY);
    }

    // ------------------------------------------------------------------------------------------------
    // Input
    // ------------------------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (searchBox != null && !searchBox.isMouseOver(mouseX, mouseY) && searchBox.isFocused()) {
            searchBox.setFocused(false);
            this.setFocused(null);
        }
        if (searchBox != null && button == 1 && searchBox.isMouseOver(mouseX, mouseY)) {
            searchBox.setValue("");
            return true;
        }
        if (inScrollbar(mouseX, mouseY)) {
            if (maxScroll() > 0) {
                draggingScroll = true;
                scrollTo(mouseY);
            }
            return true;
        }
        if (inGrid(mouseX, mouseY) && (button == 0 || button == 1)) {
            ItemStack carried = this.menu.getCarried();
            if (!carried.isEmpty()) {
                send(-1, button == 1 ? LinkedCraftingMenu.ACTION_DEPOSIT_ONE : LinkedCraftingMenu.ACTION_DEPOSIT_CARRIED);
                return true;
            }
            int index = entryIndexAt(mouseX, mouseY);
            if (index >= 0) {
                StorageEntry e = view().get(index);
                int action;
                if (hasShiftDown()) {
                    action = button == 1 ? LinkedCraftingMenu.ACTION_TAKE_ONE : LinkedCraftingMenu.ACTION_TAKE_TO_INVENTORY;
                } else {
                    action = button == 1 ? LinkedCraftingMenu.ACTION_TAKE_HALF : LinkedCraftingMenu.ACTION_TAKE_STACK;
                }
                send(e.id(), action);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void send(int entryId, int action) {
        ModNetwork.sendToServer(new StorageClickPacket(this.menu.containerId, entryId, action));
    }

    private void scrollTo(double mouseY) {
        int max = maxScroll();
        float f = (float) ((mouseY - topPos - SCROLL_Y - KNOB_H / 2.0) / (SCROLL_H - KNOB_H));
        scrollRow = Mth.clamp(Math.round(Mth.clamp(f, 0f, 1f) * max), 0, max);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScroll) {
            scrollTo(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingScroll) {
            draggingScroll = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (inPanel(mouseX, mouseY)) {
            view();
            scrollRow = Mth.clamp(scrollRow - (int) Math.signum(delta), 0, maxScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchBox != null && searchBox.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                searchBox.setFocused(false);
                this.setFocused(null);
                return true;
            }
            if (searchBox.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
            // swallow everything else (inventory key, hotbar keys...) while typing
            return searchBox.canConsumeInput();
        }
        // Quick access: Ctrl+F focuses the search field.
        if (keyCode == GLFW.GLFW_KEY_F && hasControlDown() && searchBox != null) {
            this.setFocused(searchBox);
            searchBox.setFocused(true);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (searchBox != null && searchBox.isFocused()) {
            return searchBox.charTyped(codePoint, modifiers);
        }
        return super.charTyped(codePoint, modifiers);
    }

    enum SortMode {
        COUNT(0, "gui.linkedcrafting.sort.count"),
        NAME(8, "gui.linkedcrafting.sort.name"),
        MOD(16, "gui.linkedcrafting.sort.mod");

        final int iconU;
        final String key;

        SortMode(int iconU, String key) {
            this.iconU = iconU;
            this.key = key;
        }
    }
}
