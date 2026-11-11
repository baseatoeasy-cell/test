package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.network.MoonMerchantView;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The Moon Merchant's screen, in the colours of the mod: a starry night panel with a gold frame.
 * Two tabs: his gift (with his words about the player's night) and his shop (materials, seals, the lunar book of
 * the player's choice). Everything is decided by the server; the screen only shows it and sends the clicks.
 */
public class MoonMerchantScreen extends Screen {

    private static final ResourceLocation TEXTURE = BehemothMoon.id("textures/gui/moon_merchant.png");
    private static final int W = 256;
    private static final int H = 208;
    private static final int WELL_X = 9;
    private static final int WELL_Y = 46;
    private static final int WELL_W = 238;
    private static final int WELL_H = 132;
    private static final int ROW_H = 21;

    private static final int TITLE = 0xFFE7B0;
    private static final int TEXT = 0xEDE3FF;
    private static final int SPEECH = 0xD8C6F5;
    private static final int MUTED = 0x9C8AB8;
    private static final int GOLD = 0xFFD86B;
    private static final int VIOLET = 0xD98CFF;
    private static final int WARN = 0xFF7A8A;
    private static final int[] TIER_COLORS = {0xB9C4D6, 0x7FD1FF, 0xD98CFF, 0xFFD86B};

    private MoonMerchantView view;
    private boolean shopTab;
    private int left;
    private int top;
    private double scroll;

    public MoonMerchantScreen(MoonMerchantView view) {
        super(view.name());
        this.view = view;
        this.shopTab = view.giftClaimed();
    }

    /** Opens the screen, or refreshes it if it is already open on this merchant (after a purchase...). */
    public static void open(MoonMerchantView view) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof MoonMerchantScreen screen && screen.view.entityId() == view.entityId()) {
            screen.view = view;
            return;
        }
        mc.setScreen(new MoonMerchantScreen(view));
    }

    private static net.minecraft.network.chat.MutableComponent t(String key, Object... args) {
        return Component.translatable("behemothmoon.moon_merchant.screen." + key, args);
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        Entity merchant = mc.level == null ? null : mc.level.getEntity(view.entityId());
        if (mc.player == null || merchant == null || !merchant.isAlive() || mc.player.distanceToSqr(merchant) > 8.5 * 8.5) {
            onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ layout helpers

    private record Rect(int x, int y, int w, int h) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private Rect giftTab() {
        return new Rect(left + W / 2 - 92, top + 30, 88, 13);
    }

    private Rect shopTabRect() {
        return new Rect(left + W / 2 + 4, top + 30, 88, 13);
    }

    private Rect giftButton() {
        return new Rect(left + W / 2 - 60, top + H - 26, 120, 16);
    }

    private int shopRows() {
        int books = view.books().isEmpty() ? 0 : view.books().size() + 1;
        return view.offers().size() + books;
    }

    private int visibleRows() {
        return (WELL_H - 6) / ROW_H;
    }

    private Rect buyButton(int rowY) {
        return new Rect(left + WELL_X + WELL_W - 46, rowY + 3, 40, 14);
    }

    // ------------------------------------------------------------------ render

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.blit(TEXTURE, left, top, 0, 0, W, H, 256, 256);
        g.drawCenteredString(font, title, left + W / 2, top + 21, TITLE);
        drawTab(g, giftTab(), Component.literal("✦ ").append(t("tab.gift")), !shopTab, mouseX, mouseY, !view.giftClaimed());
        drawTab(g, shopTabRect(), Component.literal("✦ ").append(t("tab.shop")), shopTab, mouseX, mouseY, false);

        ItemStack hovered = ItemStack.EMPTY;
        if (shopTab) {
            hovered = renderShop(g, mouseX, mouseY);
        } else {
            hovered = renderGift(g, mouseX, mouseY);
        }
        super.render(g, mouseX, mouseY, partialTick);
        if (!hovered.isEmpty()) {
            g.renderTooltip(font, hovered, mouseX, mouseY);
        }
    }

    private void drawTab(GuiGraphics g, Rect r, Component label, boolean selected, int mouseX, int mouseY, boolean badge) {
        boolean hover = r.contains(mouseX, mouseY);
        int border = selected ? 0xFFFFE08A : hover ? 0xFFE0B24A : 0xFF8A5A12;
        g.fill(r.x, r.y, r.x + r.w, r.y + r.h, border);
        g.fillGradient(r.x + 1, r.y + 1, r.x + r.w - 1, r.y + r.h - (selected ? 0 : 1),
                selected ? 0xFF4B1F7E : 0xFF2A1248, selected ? 0xFF2E1250 : 0xFF1A0B30);
        g.drawCenteredString(font, label, r.x + r.w / 2, r.y + 3, selected ? TITLE : hover ? TEXT : MUTED);
        if (badge) {
            float pulse = 0.5F + 0.5F * Mth.sin((System.currentTimeMillis() % 100000L) / 180.0F);
            int alpha = (int) (120 + 135 * pulse) << 24;
            g.fill(r.x + r.w - 6, r.y + 2, r.x + r.w - 3, r.y + 5, alpha | 0xFFD86B);
        }
    }

    private void button(GuiGraphics g, Rect r, Component label, boolean active, int mouseX, int mouseY) {
        boolean hover = active && r.contains(mouseX, mouseY);
        int border = !active ? 0xFF3A3047 : hover ? 0xFFFFE7B0 : 0xFFB064E0;
        g.fill(r.x, r.y, r.x + r.w, r.y + r.h, border);
        g.fillGradient(r.x + 1, r.y + 1, r.x + r.w - 1, r.y + r.h - 1,
                !active ? 0xFF241B30 : hover ? 0xFF8E3FC8 : 0xFF7E2FB0, !active ? 0xFF1A1324 : 0xFF4A1870);
        g.drawCenteredString(font, label, r.x + r.w / 2, r.y + (r.h - 8) / 2, active ? 0xF4ECFF : 0x6E6280);
    }

    /** The gift tab: his words, the player's tier, the gift itself, and the button to take it. */
    private ItemStack renderGift(GuiGraphics g, int mouseX, int mouseY) {
        int x = left + WELL_X + 8;
        int y = top + WELL_Y + 7;
        int textW = WELL_W - 16;
        for (int i = 0; i < view.speech().size(); i++) {
            Component line = view.speech().get(i).copy().withStyle(i == 0 ? ChatFormatting.ITALIC : ChatFormatting.RESET);
            for (FormattedCharSequence seq : font.split(line, textW)) {
                g.drawString(font, seq, x, y, i == 0 ? SPEECH : TEXT, false);
                y += 10;
            }
            y += 2;
        }
        int tier = Mth.clamp(view.tier(), 1, 4);
        Component tierLine = t("tier", tier, Component.translatable("behemothmoon.tier." + new String[]{"survivor", "fighter", "champion", "legend"}[tier - 1])
                .withStyle(ChatFormatting.BOLD));
        g.drawString(font, Component.literal("☾ ").append(tierLine), x, y + 1, TIER_COLORS[tier - 1], false);
        // tier pips
        for (int i = 0; i < 4; i++) {
            int px = x + WELL_W - 16 - 4 * 9 + i * 9;
            g.fill(px, y + 1, px + 7, y + 8, i < tier ? 0xFF000000 | TIER_COLORS[tier - 1] : 0xFF3A2A55);
        }
        y += 16;

        ItemStack hovered = ItemStack.EMPTY;
        if (view.giftClaimed()) {
            for (FormattedCharSequence seq : font.split(t("gift.claimed").withStyle(ChatFormatting.ITALIC), textW)) {
                g.drawString(font, seq, x, y, MUTED, false);
                y += 10;
            }
            button(g, giftButton(), t("gift.button_done"), false, mouseX, mouseY);
            return hovered;
        }
        g.drawString(font, t("gift.title"), x, y, GOLD, false);
        y += 11;
        List<ItemStack> gift = view.gift();
        int perRow = 10;
        int rows = Math.max(1, (gift.size() + perRow - 1) / perRow);
        for (int i = 0; i < gift.size(); i++) {
            int sx = x + (i % perRow) * 22;
            int sy = y + (i / perRow) * 22;
            g.fill(sx - 1, sy - 1, sx + 19, sy + 19, 0xFF8A5A12);
            g.fill(sx, sy, sx + 18, sy + 18, 0xFF1A0B30);
            g.renderItem(gift.get(i), sx + 1, sy + 1);
            g.renderItemDecorations(font, gift.get(i), sx + 1, sy + 1);
            if (mouseX >= sx && mouseX < sx + 18 && mouseY >= sy && mouseY < sy + 18) {
                hovered = gift.get(i);
                g.fill(sx, sy, sx + 18, sy + 18, 0x40FFFFFF);
            }
        }
        if (rows * 22 + y > top + WELL_Y + WELL_H) {
            y = top + WELL_Y + WELL_H - rows * 22;
        }
        button(g, giftButton(), t("gift.button"), true, mouseX, mouseY);
        return hovered;
    }

    /** The shop tab: one row per offer, then the lunar books to choose from. */
    private ItemStack renderShop(GuiGraphics g, int mouseX, int mouseY) {
        int rows = shopRows();
        int visible = visibleRows();
        int maxScroll = Math.max(0, rows - visible);
        scroll = Mth.clamp(scroll, 0, maxScroll);
        int first = (int) scroll;
        int x = left + WELL_X + 6;
        int baseY = top + WELL_Y + 4;
        ItemStack hovered = ItemStack.EMPTY;
        Minecraft mc = Minecraft.getInstance();
        boolean creative = mc.player != null && mc.player.getAbilities().instabuild;

        g.enableScissor(left + WELL_X + 1, top + WELL_Y + 1, left + WELL_X + WELL_W - 1, top + WELL_Y + WELL_H - 1);
        for (int row = first; row < Math.min(rows, first + visible); row++) {
            int y = baseY + (row - first) * ROW_H;
            if ((row - first) % 2 == 0) {
                g.fill(left + WELL_X + 2, y, left + WELL_X + WELL_W - 2, y + ROW_H - 1, 0x22B064E0);
            }
            ItemStack result;
            ItemStack price;
            Component status = null;
            boolean canBuy;
            Component action;
            if (row < view.offers().size()) {
                MoonMerchantView.Offer offer = view.offers().get(row);
                if (offer.result().isEmpty()) {
                    continue;
                }
                result = offer.result();
                price = offer.price();
                boolean afford = creative || has(price);
                canBuy = offer.left() > 0 && afford;
                status = offer.left() > 0 ? t("shop.left", offer.left()) : t("shop.sold_out");
                action = offer.left() > 0 ? t("shop.buy") : t("shop.sold_out_short");
            } else if (row == view.offers().size()) {
                g.drawString(font, Component.literal("✦ ").append(t("shop.books")), x, y + 7, GOLD, false);
                continue;
            } else {
                int index = row - view.offers().size() - 1;
                result = view.books().get(index);
                price = view.bookPrice();
                canBuy = !view.bookBought() && (creative || has(price));
                status = view.bookBought() ? t("shop.book_taken") : t("shop.book_once");
                action = view.bookBought() ? t("shop.sold_out_short") : t("shop.choose");
            }
            // result
            g.renderItem(result, x, y + 2);
            g.renderItemDecorations(font, result, x, y + 2);
            Component name = result.getHoverName();
            String shown = font.plainSubstrByWidth(name.getString(), 92);
            g.drawString(font, shown, x + 20, y + 2, TEXT, false);
            if (status != null) {
                g.pose().pushPose();
                g.pose().translate(x + 20, y + 12, 0);
                g.pose().scale(0.75F, 0.75F, 1.0F);
                g.drawString(font, status, 0, 0, MUTED, false);
                g.pose().popPose();
            }
            // price
            int px = x + 122;
            g.drawString(font, "←", px - 10, y + 6, MUTED, false);
            g.renderItem(price, px, y + 2);
            g.renderItemDecorations(font, price, px, y + 2);
            if (!creative && !has(price)) {
                g.fill(px, y + 18, px + 16, y + 19, 0xFF000000 | WARN);
            }
            Rect buy = buyButton(y);
            button(g, buy, action, canBuy, mouseX, mouseY);
            if (mouseY >= y + 2 && mouseY < y + 18) {
                if (mouseX >= x && mouseX < x + 112) {
                    hovered = result;
                } else if (mouseX >= px && mouseX < px + 16) {
                    hovered = price;
                }
            }
        }
        g.disableScissor();
        // scroll bar
        if (maxScroll > 0) {
            int barX = left + WELL_X + WELL_W - 4;
            int trackY = top + WELL_Y + 3;
            int trackH = WELL_H - 6;
            g.fill(barX, trackY, barX + 2, trackY + trackH, 0xFF2A1A40);
            int knobH = Math.max(10, trackH * visible / rows);
            int knobY = trackY + (int) ((trackH - knobH) * (scroll / maxScroll));
            g.fill(barX, knobY, barX + 2, knobY + knobH, 0xFFB064E0);
        }
        drawCenteredSmall(g, t("shop.hint"), left + W / 2, top + H - 22, MUTED);
        return hovered;
    }

    private boolean has(ItemStack price) {
        Minecraft mc = Minecraft.getInstance();
        return price.isEmpty() || (mc.player != null && mc.player.getInventory().countItem(price.getItem()) >= price.getCount());
    }

    private void drawCenteredSmall(GuiGraphics g, Component text, int centerX, int y, int color) {
        g.pose().pushPose();
        g.pose().translate(Math.round(centerX - font.width(text) * 0.375F), y, 0);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (giftTab().contains(mouseX, mouseY) && shopTab) {
                shopTab = false;
                click();
                return true;
            }
            if (shopTabRect().contains(mouseX, mouseY) && !shopTab) {
                shopTab = true;
                click();
                return true;
            }
            if (!shopTab) {
                if (!view.giftClaimed() && giftButton().contains(mouseX, mouseY)) {
                    BMNetwork.moonMerchantAction(view.entityId(), 0, 0);
                    click();
                    return true;
                }
            } else if (mouseY >= top + WELL_Y && mouseY < top + WELL_Y + WELL_H) {
                int first = (int) scroll;
                int baseY = top + WELL_Y + 4;
                for (int row = first; row < Math.min(shopRows(), first + visibleRows()); row++) {
                    int y = baseY + (row - first) * ROW_H;
                    if (!buyButton(y).contains(mouseX, mouseY)) {
                        continue;
                    }
                    if (row < view.offers().size()) {
                        BMNetwork.moonMerchantAction(view.entityId(), 1, row);
                    } else if (row > view.offers().size() && !view.bookBought()) {
                        BMNetwork.moonMerchantAction(view.entityId(), 2, row - view.offers().size() - 1);
                    }
                    click();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (shopTab) {
            scroll = Mth.clamp(scroll - delta, 0, Math.max(0, shopRows() - visibleRows()));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }
}
