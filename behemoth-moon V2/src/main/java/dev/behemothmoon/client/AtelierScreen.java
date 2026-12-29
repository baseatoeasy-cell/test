package dev.behemothmoon.client;

import dev.behemothmoon.camp.AnvilWork;
import dev.behemothmoon.camp.AnvilWork.Mode;
import dev.behemothmoon.camp.AtelierMenu;
import dev.behemothmoon.camp.RegionAnvil;
import dev.behemothmoon.camp.Tempering;
import dev.behemothmoon.network.BMNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * v2.30.0 - the four regional anvils' screens (ChatGPT's menus, 01-INTERFACES): one theme each, a background per tab
 * (256 x 228, drawn at its own size), the tabs and the action button from their state sprites, every word and number
 * written live at the layout's anchors (never the examples), the result shown in its frame (not to be taken: the action
 * puts it in the piece's place). Arrow keys change tab, Enter acts; the name box takes the keys while it has the focus.
 */
public class AtelierScreen extends AbstractContainerScreen<AtelierMenu> {
    private final AnvilLayouts.Layout layout;
    private EditBox name;
    private AnvilWork.Result result;
    private String key = "";
    private ItemStack lastLeft = ItemStack.EMPTY;
    private boolean confirm;
    private int pressedTab = -1;
    private boolean pressedButton;
    private final List<Object[]> hints = new ArrayList<>();

    public AtelierScreen(AtelierMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.layout = AnvilLayouts.of(menu.kind);
        imageWidth = 256;
        imageHeight = 228;
    }

    private AnvilLayouts.Tab tab() {
        return layout.tabs()[Math.max(0, Math.min(layout.tabs().length - 1, menu.tab))];
    }

    private Mode mode() {
        return layout.modes()[Math.max(0, Math.min(layout.modes().length - 1, menu.tab))];
    }

    private String theme() {
        return layout.theme();
    }

    private static ResourceLocation tex(String path) {
        return new ResourceLocation("behemothmoon", path);
    }

    @Override
    protected void init() {
        super.init();
        int nx = 34, ny = 105, right = 127;
        int color = 0xFFFFFF;
        for (int i = 0; i < layout.modes().length; i++) {
            if (layout.modes()[i] == Mode.RENAME) {
                for (AnvilLayouts.Text t : layout.tabs()[i].texts()) {
                    if (t.id().equals("name")) {
                        nx = t.x();
                        ny = t.y();
                        color = t.color();
                    }
                }
            }
        }
        if (menu.kind == RegionAnvil.Kind.ARGENT) {
            right = 78 + 51 - 4;
        } else {
            right = 25 + 102 - 4;
        }
        name = new EditBox(font, leftPos + nx, topPos + ny, right - nx, 12, Component.translatable("container.repair"));
        name.setCanLoseFocus(true);
        name.setTextColor(color);
        name.setTextColorUneditable(color);
        name.setBordered(false);
        name.setMaxLength(50);
        name.setResponder(s -> refresh(true));
        addWidget(name);
        name.setValue(menu.getSlot(0).getItem().isEmpty() ? "" : menu.getSlot(0).getItem().getHoverName().getString());
        name.setEditable(!menu.getSlot(0).getItem().isEmpty());
        name.visible = mode() == Mode.RENAME;
    }

    @Override
    public void resize(net.minecraft.client.Minecraft mc, int w, int h) {
        String v = name.getValue();
        init(mc, w, h);
        name.setValue(v);
    }

    private boolean aForger;

    @Override
    protected void containerTick() {
        super.containerTick();
        name.tick();
        ItemStack left = menu.getSlot(0).getItem();
        if (!ItemStack.matches(left, lastLeft)) {
            if (!ItemStack.isSameItemSameTags(left, lastLeft)) {
                name.setValue(left.isEmpty() ? "" : left.getHoverName().getString());
                confirm = false;
            }
            name.setEditable(!left.isEmpty());
            lastLeft = left.copy();
        }
        // v2.46.0: the alloy or a graft just set down opens the Forge tab by itself, the only one that takes them
        ItemStack right = menu.getSlot(1).getItem();
        boolean forge = dev.behemothmoon.fusion.Fusions.aLaForge(right);
        if (forge && !aForger && mode() != Mode.FORGE) {
            select(java.util.Arrays.asList(layout.modes()).indexOf(Mode.FORGE));
        }
        aForger = forge;
        refresh(false);
    }

    /** The preview, computed again whenever the piece, the second item, the name or the tab change. */
    private void refresh(boolean force) {
        ItemStack l = menu.getSlot(0).getItem(), r = menu.getSlot(1).getItem();
        String k = menu.tab + "|" + l + l.getTag() + "|" + r + r.getTag() + "|" + name.getValue() + "|" + minecraft.player.experienceLevel;
        if (!force && k.equals(key)) {
            return;
        }
        key = k;
        result = AnvilWork.compute(minecraft.player, menu.kind, mode(), l, r, name.getValue());
    }

    private boolean ready() {
        return result != null && result.ok() && (minecraft.player.getAbilities().instabuild || minecraft.player.experienceLevel >= result.cost());
    }

    private void act() {
        if (!ready()) {
            return;
        }
        boolean spec = mode() == Mode.TEMPER && result.rank() >= 3 && Tempering.rank(menu.getSlot(0).getItem()) < 3;
        if (spec && !confirm) {
            confirm = true; // the specialization is told and confirmed before anything is spent
            return;
        }
        BMNetwork.anvilAction(menu.containerId, menu.getStateId(), menu.tab, name.getValue(), true);
        confirm = false;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ANVIL_USE, 1.0F, 0.6F));
    }

    private void select(int i) {
        if (i < 0 || i >= layout.modes().length || i == menu.tab) {
            return;
        }
        menu.tab = i;
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i);
        name.visible = mode() == Mode.RENAME;
        name.setFocused(false);
        setFocused(null);
        confirm = false;
        refresh(true);
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = (int) mx - leftPos, y = (int) my - topPos;
        if (button == 0) {
            int[][] tabs = tab().tabs();
            for (int i = 0; i < tabs.length; i++) {
                if (in(x, y, tabs[i])) {
                    pressedTab = i;
                    return true;
                }
            }
            if (in(x, y, tab().button())) {
                pressedButton = true;
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        int x = (int) mx - leftPos, y = (int) my - topPos;
        if (button == 0 && pressedTab >= 0) {
            int t = pressedTab;
            pressedTab = -1;
            if (in(x, y, tab().tabs()[t])) {
                select(t);
            }
            return true;
        }
        if (button == 0 && pressedButton) {
            pressedButton = false;
            if (in(x, y, tab().button())) {
                act();
            }
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    private static boolean in(int x, int y, int[] r) {
        return x >= r[0] && x < r[0] + r[2] && y >= r[1] && y < r[1] + r[3];
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            minecraft.player.closeContainer();
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            act();
            return true;
        }
        if (name.visible && name.isFocused()) {
            return name.keyPressed(key, scan, mods) || name.canConsumeInput() || super.keyPressed(key, scan, mods);
        }
        if (key == GLFW.GLFW_KEY_LEFT) {
            select(menu.tab - 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_RIGHT) {
            select(menu.tab + 1);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        super.render(g, mx, my, pt);
        if (name.visible) {
            name.render(g, mx, my, pt);
        }
        int x = mx - leftPos, y = my - topPos;
        int[] pv = tab().preview();
        if (result != null && !result.out().isEmpty() && x >= pv[0] && x < pv[0] + 16 && y >= pv[1] && y < pv[1] + 16 && menu.getCarried().isEmpty()) {
            g.renderTooltip(font, result.out(), mx, my);
        } else if (in(x, y, tab().button())) {
            Component tip = buttonTip();
            if (tip != null) {
                g.renderTooltip(font, font.split(tip, 200), mx, my);
            }
        } else {
            for (Object[] h : hints) {
                int[] r = (int[]) h[0];
                if (in(x, y, r)) {
                    g.renderTooltip(font, font.split((Component) h[1], 220), mx, my);
                    break;
                }
            }
            renderTooltip(g, mx, my);
        }
    }

    private Component buttonTip() {
        if (result == null) {
            return null;
        }
        if (!result.ok()) {
            return result.error();
        }
        if (!ready()) {
            return Component.translatable("behemothmoon.atelier.err.niveaux", result.cost());
        }
        if (mode() == Mode.TEMPER && result.rank() >= 3 && Tempering.rank(menu.getSlot(0).getItem()) < 3) {
            String cat = Tempering.category(menu.getSlot(0).getItem());
            return Component.translatable(confirm ? "behemothmoon.atelier.spec.confirmer" : "behemothmoon.atelier.spec.annonce",
                    Component.translatable("behemothmoon.trempe.spec." + cat, Math.round(specShare(cat) * 100)));
        }
        if (mode() == Mode.REPAIR || mode() == Mode.FUSION && menu.kind.thrift || mode() == Mode.FORGE && !dev.behemothmoon.fusion.Fusions.aLaForge(menu.getSlot(1).getItem())) {
            return Component.translatable("behemothmoon.atelier.matiere.rabais");
        }
        return null;
    }

    private static double specShare(String cat) {
        return switch (cat == null ? "" : cat) {
            case "epee" -> dev.behemothmoon.config.BMConfig.TREMPE_EPEE.get();
            case "hache" -> dev.behemothmoon.config.BMConfig.TREMPE_HACHE.get();
            case "pioche", "outil" -> dev.behemothmoon.config.BMConfig.TREMPE_PIOCHE.get();
            case "armure" -> dev.behemothmoon.config.BMConfig.TREMPE_ARMURE.get();
            case "arc" -> dev.behemothmoon.config.BMConfig.TREMPE_ARC.get();
            case "bouclier" -> dev.behemothmoon.config.BMConfig.TREMPE_BOUCLIER.get();
            default -> 0.0;
        };
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x0 = leftPos, y0 = topPos;
        AnvilLayouts.Tab t = tab();
        g.blit(tex(t.background()), x0, y0, 0, 0, 256, 228, 256, 228);
        int x = mx - x0, y = my - y0;
        int[][] tabs = t.tabs();
        int tw = theme().equals("eclipsite") ? 54 : 70;
        for (int i = 0; i < tabs.length; i++) {
            String st = i == menu.tab ? "active" : pressedTab == i ? "pressed" : in(x, y, tabs[i]) ? "hover" : "normal";
            sliced(g, tex("textures/gui/enclumes/" + theme() + "_onglet_" + st + ".png"), x0 + tabs[i][0], y0 + tabs[i][1], tabs[i][2], tw);
        }
        int[] b = t.button();
        String bs = !ready() ? "disabled" : pressedButton ? "pressed" : in(x, y, b) ? "hover" : "active";
        g.blit(tex("textures/gui/enclumes/" + theme() + "_action_" + bs + ".png"), x0 + b[0], y0 + b[1], 0, 0, 95, 16, 95, 16);
        // the result, shown
        int[] pv = t.preview();
        if (result != null && !result.out().isEmpty()) {
            g.renderItem(result.out(), x0 + pv[0], y0 + pv[1]);
            g.renderItemDecorations(font, result.out(), x0 + pv[0], y0 + pv[1]);
        }
        // the durability bars (the selenite's repair): before, after
        int[][] bars = t.bars();
        if (bars.length == 2) {
            bar(g, x0 + bars[0][0], y0 + bars[0][1], bars[0][2], menu.getSlot(0).getItem());
            bar(g, x0 + bars[1][0], y0 + bars[1][1], bars[1][2], result != null && result.ok() ? result.out() : ItemStack.EMPTY);
        }
        // the tempering's ranks beyond reach, darkened
        if (mode() == Mode.TEMPER && menu.kind == RegionAnvil.Kind.SANGUINITE) {
            int target = targetRank();
            for (AnvilLayouts.Text tx : t.texts()) {
                if (tx.id().startsWith("rank")) {
                    int r = tx.id().charAt(4) - '0' + 1;
                    if (r > Math.max(1, target)) {
                        g.fill(x0 + tx.x() - 15, y0 + tx.y() - 3, x0 + tx.x() + 6, y0 + tx.y() + 10, 0x88100606);
                    }
                }
            }
        }
    }

    private int targetRank() {
        ItemStack l = menu.getSlot(0).getItem();
        if (l.isEmpty()) {
            return 0;
        }
        int has = Tempering.rank(l);
        // v2.31.0 - at the Heliorite anvil the plate decides (ranks may be skipped)
        if (menu.kind == RegionAnvil.Kind.HELIORITE && menu.getSlot(1).getItem().getItem() instanceof Tempering.Plate plate && plate.rank > has) {
            return plate.rank;
        }
        return Math.min(4, has + 1);
    }

    private static void sliced(GuiGraphics g, ResourceLocation tex, int x, int y, int w, int tw) {
        if (w == tw) {
            g.blit(tex, x, y, 0, 0, tw, 15, tw, 15);
            return;
        }
        g.blit(tex, x, y, 0, 0, 3, 15, tw, 15);
        g.blit(tex, x + 3, y, w - 6, 15, 3, 0, tw - 6, 15, tw, 15);
        g.blit(tex, x + w - 3, y, tw - 3, 0, 3, 15, tw, 15);
    }

    private static void bar(GuiGraphics g, int x, int y, int w, ItemStack s) {
        g.fill(x, y, x + w, y + 2, 0xFF0B1A14);
        if (s.isEmpty() || !s.isDamageableItem()) {
            return;
        }
        float f = 1.0F - s.getDamageValue() / (float) s.getMaxDamage();
        int c = net.minecraft.util.Mth.hsvToRgb(f / 3.0F, 1.0F, 1.0F);
        g.fill(x, y, x + Math.round(w * f), y + 1, 0xFF000000 | c);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        hints.clear();
        for (AnvilLayouts.Text t : tab().texts()) {
            if (t.id().equals("name")) {
                continue; // the name box
            }
            Component c = text(t.id());
            if (c == null) {
                continue;
            }
            int color = t.color();
            if (t.id().equals("button") && !ready()) {
                color = dim(color);
            }
            if (t.id().startsWith("rank") && mode() == Mode.TEMPER) {
                int r = t.id().charAt(4) - '0' + 1;
                if (r > Math.max(1, targetRank())) {
                    color = dim(color);
                }
            }
            if (t.id().equals("price") && result != null && !result.ok() && result.error() != null && !menu.getSlot(0).getItem().isEmpty()) {
                fitted(g, result.error(), t, 0xFF6A5A);
                continue;
            }
            String full = c.getString();
            String shown = full;
            if (font.width(shown) > t.maxWidth()) {
                shown = font.plainSubstrByWidth(full, t.maxWidth() - font.width("…")) + "…";
            }
            int w = font.width(shown);
            int x = t.align() == 'c' ? t.x() - w / 2 : t.align() == 'r' ? t.x() - w : t.x();
            g.drawString(font, shown, x, t.y(), color, false);
            if (!shown.equals(full)) {
                hints.add(new Object[]{new int[]{x, t.y() - 1, w, 10}, c});
            }
        }
    }

    /** A text squeezed into its anchor: smaller when too wide, on two lines when still too wide; the whole in a tooltip. */
    private void fitted(GuiGraphics g, Component c, AnvilLayouts.Text t, int color) {
        String full = c.getString();
        float scale = Math.min(1.0F, Math.max(0.7F, t.maxWidth() / (float) Math.max(1, font.width(full))));
        java.util.List<net.minecraft.util.FormattedCharSequence> lines = font.split(c, (int) (t.maxWidth() / scale));
        if (lines.size() > 2) {
            lines = lines.subList(0, 2);
        }
        int lh = Math.round(9 * scale);
        float y0 = t.y() + 4 - lines.size() * lh / 2.0F;
        for (int i = 0; i < lines.size(); i++) {
            int w = font.width(lines.get(i));
            float x = t.align() == 'c' ? t.x() - w * scale / 2 : t.align() == 'r' ? t.x() - w * scale : t.x();
            g.pose().pushPose();
            g.pose().translate(x, y0 + i * lh, 0);
            g.pose().scale(scale, scale, 1);
            g.drawString(font, lines.get(i), 0, 0, color, false);
            g.pose().popPose();
        }
        hints.add(new Object[]{new int[]{t.x() - t.maxWidth() / 2, t.y() - 3, t.maxWidth(), 14}, c});
    }

    private static int dim(int c) {
        return ((c >> 16 & 255) * 5 / 10) << 16 | ((c >> 8 & 255) * 5 / 10) << 8 | (c & 255) * 5 / 10;
    }

    private static Component tr(String k, Object... a) {
        return Component.translatable("behemothmoon.atelier." + k, a);
    }

    /** The words of each anchor, live. */
    private Component text(String id) {
        AnvilWork.Result r = result;
        boolean ok = r != null && r.ok();
        ItemStack left = menu.getSlot(0).getItem(), right = menu.getSlot(1).getItem();
        Mode m = mode();
        if (id.startsWith("tab")) {
            int i = id.charAt(3) - '0';
            return i < layout.modes().length ? tr("tab." + layout.modes()[i].name().toLowerCase(java.util.Locale.ROOT)) : null;
        }
        return switch (id) {
            case "heading" -> title;
            case "inventory" -> playerInventoryTitle;
            case "button" -> confirm ? tr("btn.confirmer") : m == Mode.TEMPER && menu.kind == RegionAnvil.Kind.HELIORITE
                    ? tr("btn.trempe_rang", Tempering.roman(Math.max(1, targetRank()))) : tr("btn." + m.name().toLowerCase(java.util.Locale.ROOT));
            case "price" -> !ok ? Component.literal("—") : switch (m) {
                case RESTORE -> tr("lingot");
                case TEMPER -> menu.kind == RegionAnvil.Kind.HELIORITE ? tr("avant_apres", r.raw(), r.cost())
                        : tr("rang_prix", Tempering.roman(r.rank()), r.cost());
                default -> r.raw() != r.cost() ? tr("avant_apres", r.raw(), r.cost()) : levels(r.cost());
            };
            case "detail" -> switch (m) {
                case RESTORE -> ok ? tr("penalite_change", r.penalty()) : tr("penalite");
                case FORGE -> tr("forge." + (right.isEmpty() ? "vide" : dev.behemothmoon.fusion.Fusions.aLaForge(right) ? "fixe" : AnvilWork.secondKind(left, right).equals("reparation") ? "reparation" : "fusion"));
                default -> tr("second." + AnvilWork.secondKind(left, right));
            };
            case "info" -> m == Mode.RENAME ? (ok ? (r.cost() == 0 ? tr("gratuit") : levels(r.cost())) : menu.kind.thrift ? tr("gratuit") : Component.literal("—"))
                    : tr("sans_plafond");
            case "input" -> tr("piece." + (left.isEmpty() ? "outil" : AnvilWork.pieceKind(left)));
            case "material" -> material(left, right);
            case "result" -> tr("resultat");
            case "discount" -> menu.kind == RegionAnvil.Kind.HELIORITE ? tr("moins75") : tr("moins50");
            case "saved" -> tr("niveaux_mot");
            case "parameter" -> tr("penalite");
            case "change" -> tr("vers_zero", left.isEmpty() ? 0 : left.getBaseRepairCost());
            case "keep" -> tr("bonus_intacts");
            case "rank0", "rank1", "rank2" -> Component.literal(String.valueOf(id.charAt(4) - '0' + 1));
            case "bonus" -> {
                // v2.31.0 - what the rank gives this piece besides durability (damage, armour, mining, arrows, shield)
                int target = ok ? r.rank() : targetRank();
                Component b = target <= 0 ? null : Tempering.bonus(Tempering.category(left), Math.min(4, target));
                yield b == null ? tr("durabilite") : b;
            }
            case "gain" -> {
                int target = ok ? r.rank() : targetRank();
                yield target <= 0 ? Component.literal("—") : tr("gain", Math.round((Tempering.FACTOR[Math.min(4, target)] - 1.0F) * 100));
            }
            case "mode" -> tr("trempe_rang", Tempering.roman(Math.max(1, targetRank())));
            default -> null;
        };
    }

    private static Component levels(int n) {
        return n == 1 ? tr("niveau1") : tr("niveaux", n);
    }

    /** The selenite's "Gem": the piece's own repair material, else what lies in the second place. */
    private static Component material(ItemStack left, ItemStack right) {
        if (!right.isEmpty()) {
            return right.getHoverName();
        }
        try {
            net.minecraft.world.item.crafting.Ingredient ing = null;
            if (left.getItem() instanceof TieredItem t) {
                ing = t.getTier().getRepairIngredient();
            } else if (left.getItem() instanceof ArmorItem a) {
                ing = a.getMaterial().getRepairIngredient();
            }
            if (ing != null && ing.getItems().length > 0) {
                return ing.getItems()[0].getHoverName();
            }
        } catch (RuntimeException ignored) {
            // a mod's tier without a material
        }
        return tr("matiere");
    }
}
