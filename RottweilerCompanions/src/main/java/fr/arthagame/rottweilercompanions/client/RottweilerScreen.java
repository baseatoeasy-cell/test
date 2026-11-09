package fr.arthagame.rottweilercompanions.client;

import fr.arthagame.rottweilercompanions.entity.DogStat;
import fr.arthagame.rottweilercompanions.entity.RottweilerEntity;
import fr.arthagame.rottweilercompanions.entity.RottweilerEntity.DogMode;
import fr.arthagame.rottweilercompanions.menu.RottweilerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Écran du Rottweiler : aperçu 3D du chien à gauche, deux onglets à droite
 * (« Ordres » : Suis / Assis / Couché / Garde, « Stats » : niveau et améliorations).
 * Tout est dessiné en code (pas de texture d'interface à maintenir).
 */
public class RottweilerScreen extends AbstractContainerScreen<RottweilerMenu> {
    private static final int TAB_ORDERS = 0;
    private static final int TAB_STATS = 1;
    /** Onglet mémorisé entre deux ouvertures. */
    private static int lastTab = TAB_ORDERS;

    // palette noir et feu
    private static final int C_BORDER = 0xFF120E0B;
    private static final int C_FRAME = 0xFF4A2F1C;
    private static final int C_PANEL = 0xFF1E1814;
    private static final int C_INSET = 0xFF2B221C;
    private static final int C_ACCENT = 0xFFD08A45;
    private static final int C_TEXT = 0xFFEEDFCB;
    private static final int C_MUTED = 0xFFA08D78;
    private static final int C_TRACK = 0xFF3D322A;
    private static final int C_HEALTH = 0xFFC0392B;
    private static final int C_XP = 0xFF86C34A;
    private static final int C_GROWTH = 0xFFD08A45;
    private static final int C_RAGE = 0xFFFF4A3A;

    /** Ordre d'affichage des boutons : Suis, Assis, Couché, Garde. */
    private static final DogMode[] MODE_LAYOUT = {DogMode.FOLLOW, DogMode.SIT, DogMode.LIE, DogMode.GUARD};
    private static final int RIGHT_X = 98;
    private static final int RIGHT_W = 142;
    private static final int STATS_ROW_Y = 72;
    private static final int STATS_ROW_H = 23;

    private int tab = lastTab;
    private Button ordersTab;
    private Button statsTab;
    private Button removeArmorButton;
    private final List<Button> modeButtons = new ArrayList<>();
    private final List<Button> statButtons = new ArrayList<>();

    public RottweilerScreen(RottweilerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 248;
        this.imageHeight = 196;
    }

    @Override
    protected void init() {
        super.init();
        modeButtons.clear();
        statButtons.clear();
        int x = this.leftPos + RIGHT_X;
        int y = this.topPos;

        ordersTab = this.addRenderableWidget(Button.builder(Component.translatable("gui.rottweilercompanions.tab.orders"), b -> setTab(TAB_ORDERS))
                .bounds(x, y + 18, 69, 16).build());
        statsTab = this.addRenderableWidget(Button.builder(Component.translatable("gui.rottweilercompanions.tab.stats"), b -> setTab(TAB_STATS))
                .bounds(x + 73, y + 18, 69, 16).build());

        for (int i = 0; i < MODE_LAYOUT.length; i++) {
            DogMode mode = MODE_LAYOUT[i];
            int bx = x + (i % 2) * 73;
            int by = y + 40 + (i / 2) * 24;
            Button button = Button.builder(Component.translatable(mode.translationKey()), b -> sendButton(mode.ordinal()))
                    .bounds(bx, by, 69, 20)
                    .tooltip(Tooltip.create(Component.translatable(mode.descriptionKey())))
                    .build();
            modeButtons.add(this.addRenderableWidget(button));
        }

        removeArmorButton = this.addRenderableWidget(Button.builder(Component.translatable("gui.rottweilercompanions.armor.remove"),
                        b -> sendButton(RottweilerEntity.BUTTON_REMOVE_ARMOR))
                .bounds(x + RIGHT_W - 50, y + 166, 50, 16).build());

        for (DogStat stat : DogStat.values()) {
            int by = y + STATS_ROW_Y + stat.ordinal() * STATS_ROW_H;
            Button button = Button.builder(Component.literal("+"), b -> sendButton(RottweilerEntity.BUTTON_STAT_OFFSET + stat.ordinal()))
                    .bounds(x + RIGHT_W - 20, by, 20, 20)
                    .tooltip(Tooltip.create(Component.translatable(stat.descriptionKey())))
                    .build();
            statButtons.add(this.addRenderableWidget(button));
        }
        refreshWidgets();
    }

    private void setTab(int tab) {
        this.tab = tab;
        lastTab = tab;
        refreshWidgets();
    }

    private void sendButton(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    private void refreshWidgets() {
        boolean orders = tab == TAB_ORDERS;
        ordersTab.active = !orders;
        statsTab.active = orders;
        for (Button b : modeButtons) b.visible = orders;
        RottweilerEntity dog = this.menu.getDog();
        removeArmorButton.visible = orders;
        removeArmorButton.active = dog != null && !dog.getArmorStack().isEmpty();
        int points = this.menu.get(RottweilerMenu.D_POINTS);
        for (DogStat stat : DogStat.values()) {
            Button b = statButtons.get(stat.ordinal());
            b.visible = !orders;
            b.active = points > 0 && rank(stat) < DogStat.MAX_RANK;
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refreshWidgets();
    }

    private int rank(DogStat stat) {
        return this.menu.get(RottweilerMenu.D_RANK_0 + stat.ordinal());
    }

    // ------------------------------------------------------------------ rendu

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int l = this.leftPos;
        int t = this.topPos;
        int w = this.imageWidth;
        int h = this.imageHeight;

        // cadre
        g.fill(l - 1, t - 1, l + w + 1, t + h + 1, C_BORDER);
        g.fill(l, t, l + w, t + h, C_FRAME);
        g.fill(l + 3, t + 3, l + w - 3, t + h - 3, C_PANEL);
        g.fill(l + 3, t + 3, l + w - 3, t + 4, C_ACCENT);

        // titre + niveau
        g.drawString(this.font, this.title, l + 8, t + 7, C_TEXT, false);
        Component lvl = Component.translatable("gui.rottweilercompanions.level_short", this.menu.get(RottweilerMenu.D_LEVEL));
        g.drawString(this.font, lvl, l + w - 8 - this.font.width(lvl), t + 7, C_ACCENT, false);

        renderPreview(g, l, t, mouseX, mouseY);
        renderLeftInfo(g, l, t);

        if (tab == TAB_ORDERS) renderOrders(g, l, t);
        else renderStats(g, l, t);
    }

    private void renderPreview(GuiGraphics g, int l, int t, int mouseX, int mouseY) {
        g.fill(l + 8, t + 20, l + 90, t + 112, C_BORDER);
        g.fill(l + 9, t + 21, l + 89, t + 111, C_INSET);
        RottweilerEntity dog = this.menu.getDog();
        if (dog != null) {
            int cx = l + 49;
            int cy = t + 102;
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, cx, cy, 34, (float) cx - mouseX, (float) (cy - 30) - mouseY, dog);
        }
    }

    private void renderLeftInfo(GuiGraphics g, int l, int t) {
        float health = this.menu.get(RottweilerMenu.D_HEALTH) / 10.0F;
        float maxHealth = Math.max(1.0F, this.menu.get(RottweilerMenu.D_MAX_HEALTH) / 10.0F);
        g.drawString(this.font, Component.translatable("gui.rottweilercompanions.health", fmt0(health), fmt0(maxHealth)), l + 8, t + 117, C_TEXT, false);
        bar(g, l + 8, t + 127, 82, health / maxHealth, C_HEALTH);

        int growth = this.menu.get(RottweilerMenu.D_GROWTH);
        Component growthText = growth >= 100
                ? Component.translatable("gui.rottweilercompanions.growth.adult")
                : Component.translatable(growth >= 34 ? "gui.rottweilercompanions.growth.young" : "gui.rottweilercompanions.growth.puppy", growth);
        g.drawString(this.font, growthText, l + 8, t + 136, C_TEXT, false);
        bar(g, l + 8, t + 146, 82, growth / 100.0F, C_GROWTH);

        g.drawString(this.font, Component.translatable("gui.rottweilercompanions.kills", this.menu.get(RottweilerMenu.D_KILLS)), l + 8, t + 157, C_MUTED, false);
        int rage = this.menu.get(RottweilerMenu.D_RAGE_SECONDS);
        if (rage > 0) {
            String time = String.format(Locale.ROOT, "%d:%02d", rage / 60, rage % 60);
            g.drawString(this.font, Component.translatable("gui.rottweilercompanions.rage", time), l + 8, t + 170, C_RAGE, false);
        }
    }

    private void renderOrders(GuiGraphics g, int l, int t) {
        DogMode current = DogMode.byIndex(this.menu.get(RottweilerMenu.D_MODE));
        for (int i = 0; i < modeButtons.size(); i++) {
            if (MODE_LAYOUT[i] == current) {
                Button b = modeButtons.get(i);
                g.fill(b.getX() - 2, b.getY() - 2, b.getX() + b.getWidth() + 2, b.getY() + b.getHeight() + 2, C_ACCENT);
            }
        }
        int x = l + RIGHT_X;
        int y = t + 94;
        g.fill(x, y, x + RIGHT_W, t + 152, C_INSET);
        g.drawString(this.font, Component.translatable("gui.rottweilercompanions.current_mode", Component.translatable(current.translationKey())), x + 5, y + 5, C_ACCENT, false);
        g.drawWordWrap(this.font, Component.translatable(current.descriptionKey()), x + 5, y + 18, RIGHT_W - 10, C_TEXT);

        // armure
        int ay = t + 158;
        g.fill(x, ay, x + RIGHT_W, t + 188, C_INSET);
        g.fill(x + 4, ay + 6, x + 22, ay + 24, C_BORDER);
        g.fill(x + 5, ay + 7, x + 21, ay + 23, C_TRACK);
        RottweilerEntity dog = this.menu.getDog();
        ItemStack armor = dog != null ? dog.getArmorStack() : ItemStack.EMPTY;
        g.drawString(this.font, Component.translatable("gui.rottweilercompanions.armor"), x + 26, ay + 4, C_MUTED, false);
        if (!armor.isEmpty()) {
            g.renderItem(armor, x + 5, ay + 7);
            g.drawString(this.font, Component.translatable("gui.rottweilercompanions.armor.points", fmt0(this.menu.get(RottweilerMenu.D_ARMOR) / 10.0F)), x + 26, ay + 16, C_ACCENT, false);
        } else {
            g.drawString(this.font, Component.translatable("gui.rottweilercompanions.armor.none"), x + 26, ay + 16, C_TEXT, false);
        }
    }

    private void renderStats(GuiGraphics g, int l, int t) {
        int x = l + RIGHT_X;
        int level = this.menu.get(RottweilerMenu.D_LEVEL);
        int xp = this.menu.get(RottweilerMenu.D_XP);
        int next = this.menu.get(RottweilerMenu.D_XP_NEXT);
        int points = this.menu.get(RottweilerMenu.D_POINTS);

        g.drawString(this.font, Component.translatable("gui.rottweilercompanions.level", level), x, t + 40, C_TEXT, false);
        Component xpText = next > 0
                ? Component.translatable("gui.rottweilercompanions.xp", xp, next)
                : Component.translatable("gui.rottweilercompanions.xp_max");
        g.drawString(this.font, xpText, x + RIGHT_W - this.font.width(xpText), t + 40, C_MUTED, false);
        bar(g, x, t + 51, RIGHT_W, next > 0 ? xp / (float) next : 1.0F, C_XP);
        g.drawString(this.font, Component.translatable("gui.rottweilercompanions.points", points), x, t + 60, points > 0 ? C_ACCENT : C_MUTED, false);

        for (DogStat stat : DogStat.values()) {
            int y = t + STATS_ROW_Y + stat.ordinal() * STATS_ROW_H;
            int r = rank(stat);
            g.drawString(this.font, Component.translatable(stat.translationKey()), x, y + 1, C_TEXT, false);
            Component value = statValue(stat);
            g.drawString(this.font, value, x + RIGHT_W - 24 - this.font.width(value), y + 1, C_ACCENT, false);
            for (int i = 0; i < DogStat.MAX_RANK; i++) {
                int px = x + i * 7;
                g.fill(px, y + 12, px + 6, y + 17, i < r ? C_ACCENT : C_TRACK);
            }
        }
    }

    private Component statValue(DogStat stat) {
        return switch (stat) {
            case VITALITY -> Component.translatable("stat.rottweilercompanions.vitality.value", fmt0(this.menu.get(RottweilerMenu.D_MAX_HEALTH) / 10.0F));
            case STRENGTH -> Component.translatable("stat.rottweilercompanions.strength.value", fmt1(this.menu.get(RottweilerMenu.D_DAMAGE) / 10.0F));
            case TOUGHNESS -> Component.translatable("stat.rottweilercompanions.toughness.value", fmt1(this.menu.get(RottweilerMenu.D_ARMOR) / 10.0F));
            case AGILITY -> Component.translatable("stat.rottweilercompanions.agility.value",
                    Math.round(this.menu.get(RottweilerMenu.D_SPEED) / (RottweilerEntity.SPEED_ADULT * 10.0D)));
            case RECOVERY -> Component.translatable("stat.rottweilercompanions.recovery.value", fmt2(this.menu.get(RottweilerMenu.D_REGEN) / 100.0F));
        };
    }

    private static void bar(GuiGraphics g, int x, int y, int width, float fraction, int color) {
        float f = Math.max(0.0F, Math.min(1.0F, fraction));
        g.fill(x, y, x + width, y + 5, C_BORDER);
        g.fill(x + 1, y + 1, x + width - 1, y + 4, C_TRACK);
        int fillW = Math.round((width - 2) * f);
        if (fillW > 0) g.fill(x + 1, y + 1, x + 1 + fillW, y + 4, color);
    }

    private static String fmt0(float value) {
        return String.format(Locale.ROOT, "%.0f", value);
    }

    private static String fmt2(float value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String fmt1(float value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // titre dessiné dans renderBg ; pas de libellé « Inventaire »
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
