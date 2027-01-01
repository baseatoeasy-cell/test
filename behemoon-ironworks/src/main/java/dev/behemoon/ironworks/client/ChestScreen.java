package dev.behemoon.ironworks.client;

import dev.behemoon.ironworks.Ironworks;
import dev.behemoon.ironworks.Tier;
import dev.behemoon.ironworks.chest.ChestMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The screen of the chests: twelve slots a row, as many rows as the window can hold (nine at most), a scroll bar and a search.
 * It is drawn with pieces of the game's own chest screen, so that a resource pack changes it too.
 */
public class ChestScreen extends AbstractContainerScreen<ChestMenu> {

    private static final ResourceLocation CHEST = new ResourceLocation("textures/gui/container/generic_54.png");
    private static final ResourceLocation TABS = new ResourceLocation("textures/gui/container/creative_inventory/tabs.png");
    private static final ResourceLocation ICONS = Ironworks.id("textures/gui/buttons.png");
    private static final int HEADER = 20;
    private static final int FOOTER = 97;
    private static final int GRID_X = 8;
    private static final int BAR_X = GRID_X + Tier.COLUMNS * 18 + 4;

    private int rows;
    private int scroll;
    private int lines;
    private int used;
    private boolean dragging;
    private EditBox search;
    private String searched = "";
    private final List<SideButton> buttons = new ArrayList<>();

    public ChestScreen(ChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        rows = Mth.clamp((height - HEADER - FOOTER - 4) / 18, 3, Math.min(9, Mth.positiveCeilDiv(menu.tier.slots, Tier.COLUMNS)));
        imageWidth = BAR_X + 12 + 8;
        imageHeight = HEADER + rows * 18 + FOOTER;
        titleLabelX = 8;
        titleLabelY = 7;
        inventoryLabelX = 35;
        inventoryLabelY = HEADER + rows * 18 + 4;
        super.init();
        search = new EditBox(font, leftPos + imageWidth - 8 - 92, topPos + 6, 90, 10, Component.translatable("gui.behemoon_ironworks.search"));
        search.setBordered(true);
        search.setMaxLength(50);
        search.setValue(searched);
        search.setHint(Component.translatable("gui.behemoon_ironworks.search").withStyle(ChatFormatting.DARK_GRAY));
        search.setResponder(text -> {
            searched = text;
            scroll = 0;
            layOut();
        });
        addRenderableWidget(search);
        buttons.clear();
        int y = topPos + 4;
        if (menu.tier.has(Tier.LUNAR_SILVER)) {
            buttons.add(addRenderableWidget(new SideButton(leftPos - 21, y, ChestMenu.MAGNET, "magnet")));
            y += 22;
        }
        if (menu.tier.has(Tier.SANGUINITE)) {
            buttons.add(addRenderableWidget(new SideButton(leftPos - 21, y, ChestMenu.REFILL, "refill")));
            y += 22;
        }
        buttons.add(addRenderableWidget(new SideButton(leftPos - 21, y, ChestMenu.SORT, "sort")));
        int inventoryY = HEADER + rows * 18 + 15;
        for (int i = 0; i < 36; i++) {
            Slot slot = menu.slots.get(menu.tier.slots + i);
            slot.x = 36 + i % 9 * 18;
            slot.y = inventoryY + (i < 27 ? i / 9 * 18 : 58);
        }
        layOut();
    }

    /** Puts the slots that are seen in their place, and hides the others. */
    private void layOut() {
        List<ChestMenu.ChestSlot> found = new ArrayList<>();
        String text = searched.trim().toLowerCase(Locale.ROOT);
        used = 0;
        for (int i = 0; i < menu.tier.slots; i++) {
            ChestMenu.ChestSlot slot = (ChestMenu.ChestSlot) menu.slots.get(i);
            slot.shown = false;
            used += slot.hasItem() ? 1 : 0;
            if (text.isEmpty() || slot.hasItem() && matches(slot.getItem(), text)) {
                found.add(slot);
            }
        }
        lines = Mth.positiveCeilDiv(found.size(), Tier.COLUMNS);
        scroll = Mth.clamp(scroll, 0, Math.max(0, lines - rows));
        for (int i = scroll * Tier.COLUMNS; i < Math.min(found.size(), (scroll + rows) * Tier.COLUMNS); i++) {
            ChestMenu.ChestSlot slot = found.get(i);
            int at = i - scroll * Tier.COLUMNS;
            slot.shown = true;
            slot.x = GRID_X + 1 + at % Tier.COLUMNS * 18;
            slot.y = HEADER + 1 + at / Tier.COLUMNS * 18;
        }
    }

    /** By name, or by mod with an @. */
    private static boolean matches(ItemStack stack, String text) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (text.startsWith("@")) {
            return id != null && id.getNamespace().contains(text.substring(1));
        }
        return stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(text) || id != null && id.getPath().contains(text);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        search.tick();
        layOut();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        String name = font.plainSubstrByWidth(title.getString(), imageWidth - 8 - 92 - 8 - 6);
        graphics.drawString(font, name, titleLabelX, titleLabelY, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
        String count = used + " / " + menu.tier.slots;
        graphics.drawString(font, count, 35 + 9 * 18 - font.width(count), inventoryLabelY, 0x404040, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        panel(graphics, x, y, imageWidth, imageHeight);
        graphics.fill(x + 4, y + 3, x + imageWidth - 4, y + 4, 0xFF000000 | menu.tier.color);
        graphics.fill(x + 4, y + imageHeight - 4, x + imageWidth - 4, y + imageHeight - 3, 0xFF000000 | menu.tier.color);
        for (Slot slot : menu.slots) {
            if (slot.isActive()) {
                graphics.blit(CHEST, x + slot.x - 1, y + slot.y - 1, 7, 17, 18, 18);
            }
        }
        int barY = y + HEADER;
        int barHeight = rows * 18;
        graphics.fill(x + BAR_X, barY, x + BAR_X + 14, barY + barHeight, 0xFF373737);
        graphics.fill(x + BAR_X + 1, barY + 1, x + BAR_X + 14, barY + barHeight, 0xFFFFFFFF);
        graphics.fill(x + BAR_X + 1, barY + 1, x + BAR_X + 13, barY + barHeight - 1, 0xFF8B8B8B);
        boolean canScroll = lines > rows;
        int knob = canScroll ? Math.round((barHeight - 17) * (float) scroll / (lines - rows)) : 0;
        graphics.blit(TABS, x + BAR_X + 1, barY + 1 + knob, canScroll ? 232 : 244, 0, 12, 15);
    }

    /** The background of the game's chest screen, at any size: its corners, its sides and its middle. */
    private static void panel(GuiGraphics graphics, int x, int y, int width, int height) {
        int c = 4;
        graphics.blit(CHEST, x, y, 0, 0, c, c);
        graphics.blit(CHEST, x + width - c, y, 176 - c, 0, c, c);
        graphics.blit(CHEST, x, y + height - c, 0, 222 - c, c, c);
        graphics.blit(CHEST, x + width - c, y + height - c, 176 - c, 222 - c, c, c);
        graphics.blit(CHEST, x + c, y, width - 2 * c, c, c, 0, 1, c, 256, 256);
        graphics.blit(CHEST, x + c, y + height - c, width - 2 * c, c, c, 222 - c, 1, c, 256, 256);
        graphics.blit(CHEST, x, y + c, c, height - 2 * c, 0, c, c, 1, 256, 256);
        graphics.blit(CHEST, x + width - c, y + c, c, height - 2 * c, 176 - c, c, c, 1, 256, 256);
        graphics.blit(CHEST, x + c, y + c, width - 2 * c, height - 2 * c, c, c, 1, 1, 256, 256);
    }

    // ---- the scroll bar and the search

    private void scrollTo(double mouseY) {
        double at = (mouseY - topPos - HEADER - 8.0D) / (rows * 18 - 15.0D);
        scroll = (int) Math.round(Mth.clamp(at, 0.0D, 1.0D) * Math.max(0, lines - rows));
        layOut();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 1 && search.isMouseOver(mouseX, mouseY)) {
            search.setValue("");
        }
        if (button == 0 && mouseX >= leftPos + BAR_X && mouseX < leftPos + BAR_X + 14 && mouseY >= topPos + HEADER && mouseY < topPos + HEADER + rows * 18) {
            dragging = true;
            scrollTo(mouseY);
            return true;
        }
        if (!search.isMouseOver(mouseX, mouseY)) {
            search.setFocused(false);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging) {
            scrollTo(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX >= leftPos && mouseX < leftPos + imageWidth && mouseY >= topPos && mouseY < topPos + imageHeight && lines > rows) {
            scroll -= (int) Math.signum(delta);
            layOut();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (search.isFocused() && key != 256) {
            search.keyPressed(key, scan, modifiers);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** The buttons stand on the left of the screen: JEI must leave them their place. */
    public List<Rect2i> sides() {
        return buttons.stream().map(b -> new Rect2i(b.getX(), b.getY(), b.getWidth(), b.getHeight())).toList();
    }

    /** What is searched for and seen, for the tests. */
    public void search(String text) {
        search.setValue(text);
    }

    public void scrollLines(int line) {
        scroll = line;
        layOut();
    }

    private final class SideButton extends AbstractButton {

        private final int id;
        private final String key;
        private Boolean state;

        private SideButton(int x, int y, int id, String key) {
            super(x, y, 20, 20, Component.translatable("gui.behemoon_ironworks." + key));
            this.id = id;
            this.key = key;
        }

        private boolean on() {
            return id == ChestMenu.SORT || menu.isOn(id);
        }

        @Override
        public void onPress() {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
            setFocused(false);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            if (state == null || state != on()) {
                state = on();
                Component title = Component.empty().append(getMessage());
                if (id != ChestMenu.SORT) {
                    title = Component.empty().append(getMessage()).append(": ").append(Component.translatable("gui.behemoon_ironworks." + (state ? "on" : "off")).withStyle(state ? ChatFormatting.GREEN : ChatFormatting.RED));
                }
                setTooltip(Tooltip.create(Component.empty().append(title).append("\n").append(Component.translatable("gui.behemoon_ironworks." + key + ".tip").withStyle(ChatFormatting.GRAY))));
            }
            panel(graphics, getX(), getY(), width, height);
            graphics.blit(ICONS, getX() + 2, getY() + 2, id * 16, state ? 0 : 16, 16, 16, 48, 32);
            if (isHovered()) {
                graphics.fill(getX() + 3, getY() + 3, getX() + width - 3, getY() + height - 3, 0x40FFFFFF);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
