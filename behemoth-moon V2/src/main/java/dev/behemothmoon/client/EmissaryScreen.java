package dev.behemothmoon.client;

import dev.behemothmoon.network.BMNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Talking with the Selenian Emissary (kind 0) or a Crescent explorer (kind 1): the speaker on the left, their words on
 * the right, page after page. At the end of the Emissary's words, he gives the Chronicles of Behemoon and the Selenian
 * Heart.
 */
public class EmissaryScreen extends Screen {

    private static final int W = 300;
    private static final int H = 168;
    private static final int EMISSARY_PAGES = 7;
    private static final int EXPLORER_PAGES = 3;
    /** Three pages of their own, and one about the world they are passing through. */
    private static final int TRAVELLER_PAGES = 4;

    private final int entityId;
    private final int kind;
    private final int variant;
    private boolean hasBook;
    private boolean hasHeart;
    private int page;
    private int left;
    private int top;
    private Button previous;
    private Button next;
    private Button action;

    private EmissaryScreen(int entityId, int kind, int variant, boolean hasBook, boolean hasHeart, int page) {
        super(Component.translatable(switch (kind) {
            case 0 -> "entity.behemothmoon.selenian_emissary";
            case 2 -> "entity.behemothmoon.crescent_traveller";
            case 3 -> "entity.behemothmoon.crescent_mage";
            default -> "entity.behemothmoon.crescent_explorer";
        }));
        this.entityId = entityId;
        this.kind = kind;
        this.variant = variant;
        this.hasBook = hasBook;
        this.hasHeart = hasHeart;
        this.page = page;
    }

    /** Opens the dialogue, or refreshes it (after the gifts) on the page it was on. */
    /** v2.16.0, for the CI captures: the Emissary's dialogue open on a page. */
    public static void openPage(int page) {
        Minecraft.getInstance().setScreen(new EmissaryScreen(-1, 0, 0, false, true, page));
    }

    public static void open(int entityId, int kind, int variant, boolean hasBook, boolean hasHeart) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof EmissaryScreen current && current.entityId == entityId) {
            current.hasBook = hasBook;
            current.hasHeart = hasHeart;
            current.updateButtons();
            return;
        }
        mc.setScreen(new EmissaryScreen(entityId, kind, variant, hasBook, hasHeart, 0));
    }

    private int pages() {
        return switch (kind) {
            case 0 -> EMISSARY_PAGES;
            case 2, 3 -> TRAVELLER_PAGES;
            default -> EXPLORER_PAGES;
        };
    }

    private Component text(int index) {
        if (kind == 2 || kind == 3) {
            if (index < TRAVELLER_PAGES - 1) {
                return Component.translatable("behemothmoon.traveller." + (kind == 2 ? "explorer" : "mage") + "." + (index + 1));
            }
            return dimensionPage();
        }
        String key = kind == 0 ? "behemothmoon.emissary.talk." + (index + 1)
                : "behemothmoon.explorer." + (variant == 0 ? "a" : "b") + "." + (index + 1);
        return Component.translatable(key);
    }

    /** What the travellers say about the world they are passing through (a generic page for worlds they have no words for). */
    private static Component dimensionPage() {
        net.minecraft.resources.ResourceLocation dim = Minecraft.getInstance().level != null
                ? Minecraft.getInstance().level.dimension().location() : new net.minecraft.resources.ResourceLocation("overworld");
        String key = "behemothmoon.traveller.dim." + dim.getNamespace() + "." + dim.getPath().replace('/', '.');
        if (net.minecraft.client.resources.language.I18n.exists(key)) {
            return Component.translatable(key);
        }
        StringBuilder name = new StringBuilder();
        for (String word : dim.getPath().replace('/', '_').split("_")) {
            if (!word.isEmpty()) {
                name.append(name.length() > 0 ? " " : "").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }
        return Component.translatable("behemothmoon.traveller.dim.other", name.toString());
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        previous = addRenderableWidget(Button.builder(Component.literal("◀"), b -> turn(-1)).bounds(left + 96, top + H - 28, 20, 20).build());
        next = addRenderableWidget(Button.builder(Component.literal("▶"), b -> turn(1)).bounds(left + W - 32, top + H - 28, 20, 20).build());
        action = addRenderableWidget(Button.builder(Component.empty(), b -> act()).bounds(left + 120, top + H - 28, W - 156, 20).build());
        updateButtons();
    }

    private void turn(int direction) {
        page = Mth.clamp(page + direction, 0, pages() - 1);
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        updateButtons();
    }

    private void updateButtons() {
        if (previous == null) {
            return;
        }
        boolean last = page >= pages() - 1;
        previous.visible = page > 0;
        next.visible = !last;
        action.visible = last;
        if (kind == 0 && (!hasBook || !hasHeart)) {
            action.setMessage(Component.translatable("behemothmoon.emissary.receive"));
        } else {
            action.setMessage(Component.translatable("behemothmoon.emissary.farewell"));
        }
    }

    private void act() {
        if (kind == 0 && (!hasBook || !hasHeart)) {
            BMNetwork.emissaryAction(entityId, 0);
        } else {
            onClose();
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int accent = kind == 0 ? 0xFF5FE8D6 : 0xFFC9A0FF;
        int deep = kind == 0 ? 0xF0082A2C : 0xF0160C2A;
        int mid = kind == 0 ? 0xF0103E40 : 0xF0241542;
        // the panel: gold frame, deep background, a lighter band behind the speaker
        g.fill(left - 2, top - 2, left + W + 2, top + H + 2, 0xFF7A5A1C);
        g.fill(left - 1, top - 1, left + W + 1, top + H + 1, 0xFFD9AD45);
        g.fillGradient(left, top, left + W, top + H, mid, deep);
        g.fill(left + 6, top + 6, left + 88, top + H - 6, 0x40000000);
        g.fill(left + 6, top + 6, left + 88, top + 7, accent);
        g.fill(left + 6, top + H - 7, left + 88, top + H - 6, accent);
        // the speaker
        Entity entity = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getEntity(entityId) : null;
        if (entity instanceof LivingEntity living) {
            int cx = left + 47;
            int cy = top + H - 14;
            int scale = kind == 0 ? 50 : kind == 3 ? 54 : 58;
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, cx, cy, scale, cx - mouseX, cy - 105 - mouseY, living);
        }
        // name and words
        int tx = left + 98;
        int tw = W - 110;
        g.drawString(font, title, tx, top + 10, 0xFFE9A6, false);
        g.fill(tx, top + 21, tx + tw, top + 22, accent);
        List<FormattedCharSequence> lines = new ArrayList<>(font.split(text(page), tw));
        int y = top + 28;
        for (FormattedCharSequence line : lines) {
            if (y > top + H - 40) {
                break;
            }
            g.drawString(font, line, tx, y, 0xEAF6F2, false);
            y += 11;
        }
        String number = (page + 1) + " / " + pages();
        g.drawString(font, number, left + W - 10 - font.width(number), top + 10, 0x9FB8B2, false);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
