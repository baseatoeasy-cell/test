package dev.behemothmoon.croissant;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.val.ValPrices;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * v2.36.0 - the Crescent's counter (after ChatGPT's own screens: night purple, gold thread, lozenges for the ranks): the
 * trader in his frame, his word, three tabs. The first is the game's own trade menu; the two others are his services
 * (EscaleServices), the last one a Grand Master's.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class ComptoirEscale extends AbstractContainerScreen<MerchantMenu> {
    private static final int W = 304, H = 218, ROWS = 6, ROW = 23;
    private static final int IVORY = 0xFFFBEBD0, LILAC = 0xFFCDB8E8, GOLD = 0xFFF8C978, MINT = 0xFF8BF0C0, RED = 0xFFFF9C94, DIM = 0xFF8D7BA6;
    private static EscaleServices.Etat last;

    private final Escales.Metier role;
    private final Villager trader;
    private int tab, selected, first;
    private final int[] choice = new int[3];
    private ItemStack info = ItemStack.EMPTY;
    private float[] glow = new float[3];

    static void recevoir(EscaleServices.Etat e) {
        last = e;
    }

    /** (The CI reads it, and moves the tabs.) */
    public static EscaleServices.Etat etat() {
        return last;
    }

    public void onglet(int t) {
        tab = t;
        choice[t] = Math.max(0, Math.min(choice[t], Math.max(0, lines().size() - 1)));
    }

    public void presser(String id) {
        BMNetwork.CHANNEL.sendToServer(new EscaleServices.Demande(trader.getId(), id));
    }

    @SubscribeEvent
    public static void open(ScreenEvent.Opening e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !(e.getNewScreen() instanceof MerchantScreen vanilla) || vanilla.getClass() != MerchantScreen.class) {
            return;
        }
        Villager v = mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Villager aimed ? aimed
                : mc.level.getEntitiesOfClass(Villager.class, mc.player.getBoundingBox().inflate(6), x -> Escales.metier(x) != null && !x.isBaby())
                .stream().min(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(mc.player))).orElse(null);
        if (v != null && !v.isBaby() && Escales.variante(v) > 0 && Escales.metier(v) != null) {
            if (last != null && last.villageois() != v.getId()) {
                last = null;
            }
            e.setNewScreen(new ComptoirEscale(vanilla.getMenu(), mc.player.getInventory(), vanilla.getTitle(), v));
        }
    }

    private ComptoirEscale(MerchantMenu menu, Inventory inv, Component title, Villager trader) {
        super(menu, inv, title);
        this.trader = trader;
        role = Escales.metier(trader);
        imageWidth = W;
        imageHeight = H;
    }

    @Override
    protected void init() {
        // (the game's own slot places are kept: the origin is moved instead)
        imageWidth = W;
        imageHeight = H;
        super.init();
        leftPos += 14;
        topPos += 46;
        imageWidth = 276;
        imageHeight = 166;
    }

    private int X() {
        return leftPos - 14;
    }

    private int Y() {
        return topPos - 46;
    }

    private static String tr(String key, Object... args) {
        return Component.translatable("behemothmoon.croissant." + key, args).getString();
    }

    private void tex(GuiGraphics g, String name, int x, int y, int w, int h) {
        g.blit(new ResourceLocation(BehemothMoon.MOD_ID, "textures/gui/croissant/" + name + ".png"), X() + x, Y() + y, w, h, 0f, 0f, w, h, w, h);
    }

    /** side: 0 from x, 1 centred on x, 2 to x; as high as asked, narrower when it would not fit. */
    private void txt(GuiGraphics g, String t, double x, double cy, double width, double height, int color, int side) {
        float s = (float) Math.min(height / 9, width / Math.max(font.width(t), 1));
        g.pose().pushPose();
        g.pose().translate(X() + x - side * font.width(t) * s / 2, Y() + cy - 4 * s, 0);
        g.pose().scale(s, s, 1);
        g.drawString(font, t, 0, 0, color, true);
        g.pose().popPose();
    }

    private void item(GuiGraphics g, ItemStack a, int x, int y, int mx, int my, int count) {
        if (a.isEmpty()) {
            return;
        }
        g.renderItem(a, X() + x, Y() + y);
        if (a.getCount() > 1) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            txt(g, "" + a.getCount(), x + 17, y + 14, 17, 8, count, 2);
            g.pose().popPose();
        }
        if (mx >= x && mx < x + 17 && my >= y && my < y + 17) {
            info = a;
        }
    }

    private List<EscaleServices.Ligne> lines() {
        return last == null || last.villageois() != trader.getId() ? List.of() : last.lignes().stream().filter(l -> l.onglet() == tab).toList();
    }

    private boolean grand() {
        return last != null && last.villageois() == trader.getId() && last.grand();
    }

    private int count() {
        return tab == 0 ? menu.getOffers().size() : lines().size();
    }

    private static int penalty(MerchantOffer o) {
        int n = o.getBaseCostA().getCount(), qty = o.getCostA().getCount();
        return qty == ValPrices.price(n, 50) && n >= 3 ? 50 : qty > n ? 25 : 0;
    }

    @Override
    protected void renderBg(GuiGraphics g, float delta, int mouseX, int mouseY) {
        int mx = mouseX - X(), my = mouseY - Y();
        info = ItemStack.EMPTY;
        tex(g, "fond", 0, 0, W, H);
        head(g, mouseX, mouseY);
        for (int t = 0; t < 3; t++) {
            boolean over = mx >= tabX(t) && mx < tabX(t) + 92 && my >= 48 && my < 62;
            glow[t] += ((t == tab ? 1 : over ? 0.45F : 0) - glow[t]) * Math.min(1, delta * 0.5F + 0.15F);
            tex(g, t == tab ? "onglet_actif" : "onglet", tabX(t), 48, 92, 14);
            boolean closed = t == 2 && !grand() && !waiting();
            txt(g, (closed ? "✦ " : "") + tr("onglet." + role.id().substring(10) + "." + t), tabX(t) + 46, 55, 84, 8, t == tab ? IVORY : closed ? DIM : over ? GOLD : LILAC, 1);
        }
        int n = count();
        selected = Math.max(0, Math.min(choice[tab], n - 1));
        first = Math.max(0, Math.min(first, Math.max(0, n - ROWS)));
        for (int k = 0; k < ROWS; k++) {
            int i = k + first, y = 66 + ROW * k;
            boolean over = mx >= 10 && mx < 110 && my >= y && my < y + ROW - 1;
            if (i >= n) {
                if (tab == 0 && i < 10) {
                    tex(g, "case_vide", 10, y, 100, 22);
                    txt(g, Component.translatable("merchant.level." + (Math.min(i / 2, 4) + 1)).getString(), 60, y + 11, 90, 7.5, DIM, 1);
                }
                continue;
            }
            tex(g, i == selected ? "case_choisie" : over ? "case_survol" : "case", 10, y, 100, 22);
            if (tab == 0) {
                MerchantOffer o = menu.getOffers().get(i);
                item(g, o.getCostA(), 15, y + 3, mx, my, penalty(o) > 0 ? RED : IVORY);
                item(g, o.getCostB(), 37, y + 3, mx, my, IVORY);
                txt(g, "→", 67, y + 11, 10, 9, o.isOutOfStock() ? RED : GOLD, 1);
                item(g, o.getResult(), 83, y + 3, mx, my, IVORY);
                if (o.isOutOfStock()) {
                    g.pose().pushPose();
                    g.pose().translate(0, 0, 260);
                    g.fill(X() + 12, Y() + y + 2, X() + 108, Y() + y + 20, 0x90140A22);
                    txt(g, tr("epuise"), 60, y + 11, 90, 8, RED, 1);
                    g.pose().popPose();
                }
            } else {
                var l = lines().get(i);
                item(g, l.icone(), 14, y + 3, mx, my, IVORY);
                txt(g, l.titre().getString(), 34, y + 11, 73, 8, l.possible() ? IVORY : DIM, 0);
            }
        }
        if (n > ROWS) {
            int h = ROWS * ROW - 1, bar = Math.max(16, h * ROWS / n);
            g.fill(X() + 111, Y() + 66, X() + 113, Y() + 66 + h, 0x60301848);
            int by = 66 + (h - bar) * first / (n - ROWS);
            g.fill(X() + 111, Y() + by, X() + 113, Y() + by + bar, 0xFFD9A65C);
        }
        if (tab == 0) {
            tex(g, "echange", 117, 66, 178, 58);
            if (!menu.getOffers().isEmpty()) {
                MerchantOffer o = menu.getOffers().get(selected);
                txt(g, o.getResult().getHoverName().getString(), 206, 73, 168, 8.5, GOLD, 1);
                txt(g, o.isOutOfStock() ? tr("epuise") : tr("reste", o.getMaxUses() - o.getUses(), o.getMaxUses()), 123, 115, 90, 7, o.isOutOfStock() ? RED : MINT, 0);
                txt(g, menu.getTraderLevel() >= 5 ? "" : "+" + o.getXp() + " XP", 289, 115, 60, 7, LILAC, 2);
            }
        }
    }

    /** A basket waits for him whatever the rank: the tab is open. */
    private boolean waiting() {
        return last != null && last.lignes().stream().anyMatch(l -> l.id().equals("retirer"));
    }

    private static int tabX(int t) {
        return 10 + t * 96;
    }

    private void head(GuiGraphics g, int mouseX, int mouseY) {
        g.enableScissor(X() + 12, Y() + 10, X() + 44, Y() + 42);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, X() + 28, Y() + 76, 29, Mth.clamp(X() + 28 - mouseX, -45, 45), Mth.clamp(Y() + 26 - mouseY, -12, 12), trader);
        g.disableScissor();
        g.pose().pushPose();
        g.pose().translate(0, 0, 260);
        tex(g, "cadre", 10, 8, 36, 36);
        g.pose().popPose();
        txt(g, Component.translatable("entity.minecraft.villager.behemothmoon." + role.id()).getString(), 53, 15, 150, 11, IVORY, 0);
        int lv = Math.max(1, Math.min(5, menu.getTraderLevel())), xp = menu.getTraderXp();
        for (int i = 0; i < 6; i++) {
            boolean on = i < lv || i == 5 && grand();
            tex(g, on ? i == 5 ? "losange_grand" : "losange" : "losange_eteint", 214 + i * 13, 10, 11, 11);
        }
        String rank = grand() ? tr("grand_maitre") : Component.translatable("merchant.level." + lv).getString();
        txt(g, rank, 291, 27, 78, 8, GOLD, 2);
        int tax = menu.getOffers().stream().mapToInt(ComptoirEscale::penalty).max().orElse(0);
        boolean mine = last != null && last.villageois() == trader.getId();
        String word = tax > 0 && tab == 0 ? tr("mefiance", tax) : mine ? last.note().getString() : "";
        txt(g, word, 53, 28, 156, 7.5, tax > 0 && tab == 0 ? RED : mine && last.humeur() == 1 ? MINT : mine && last.humeur() == 2 ? RED : LILAC, 0);
        // the way to the next rank
        int[] levels = ValPrices.XP;
        float fill = lv == 5 ? 1 : Math.max(0, Math.min(1, (xp - levels[lv - 1]) / (float) (levels[lv] - levels[lv - 1])));
        g.fill(X() + 53, Y() + 37, X() + 292, Y() + 39, 0xFF1C0E2C);
        g.fillGradient(X() + 53, Y() + 37, X() + 53 + (int) (239 * fill), Y() + 39, 0xFFF5C46E, 0xFFB97AE0);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
    }

    /** The two payment slots and the result belong to the first tab. */
    @Override
    protected boolean isHovering(int x, int y, int w, int h, double mx, double my) {
        return (tab == 0 || y != 37) && super.isHovering(x, y, w, h, mx, my);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        renderBackground(g);
        super.render(g, mx, my, delta);
        if (tab != 0) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 300);
            service(g, mx - X(), my - Y());
            g.pose().popPose();
        }
        if (!info.isEmpty()) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.renderTooltip(font, info, mx, my);
            g.pose().popPose();
        } else {
            renderTooltip(g, mx, my);
        }
    }

    private void service(GuiGraphics g, int mx, int my) {
        tex(g, "service", 117, 66, 178, 58);
        var all = lines();
        if (all.isEmpty()) {
            return;
        }
        var l = all.get(Math.min(selected, all.size() - 1));
        txt(g, l.titre().getString(), 206, 73, 168, 8.5, GOLD, 1);
        // the detail, on two lines at most, in smaller letters
        float s = 0.78F;
        var words = font.split(l.detail(), (int) (168 / s));
        for (int i = 0; i < Math.min(3, words.size()); i++) {
            g.pose().pushPose();
            g.pose().translate(X() + 206 - font.width(words.get(i)) * s / 2, Y() + 80 + i * 7.6F, 0);
            g.pose().scale(s, s, 1);
            g.drawString(font, words.get(i), 0, 0, IVORY, true);
            g.pose().popPose();
        }
        boolean over = l.possible() && button(mx, my);
        tex(g, !l.possible() ? "bouton_eteint" : over ? "bouton_survol" : "bouton", 163, 105, 126, 15);
        g.pose().pushPose();
        String t = l.bouton().getString();
        float k = Math.min(0.95F, 112F / Math.max(1, font.width(t)));
        g.pose().translate(X() + 226 - font.width(t) * k / 2, Y() + 112.7F - 4 * k, 0);
        g.pose().scale(k, k, 1);
        g.drawString(font, t, 0, 0, l.possible() ? 0xFF3A1B2E : 0xFF8D7BA6, false);
        g.pose().popPose();
        item(g, l.a(), 123, 104, mx, my, IVORY);
        item(g, l.b(), 142, 104, mx, my, IVORY);
    }

    private static boolean button(double u, double v) {
        return u >= 163 && u < 289 && v >= 105 && v < 120;
    }

    private void select(int i) {
        if (i < 0 || i >= count()) {
            return;
        }
        choice[tab] = selected = i;
        first = Math.max(0, Math.min(first, i));
        if (i >= first + ROWS) {
            first = i - ROWS + 1;
        }
        click();
        if (tab == 0 && minecraft != null && minecraft.getConnection() != null) {
            menu.setSelectionHint(i);
            menu.tryMoveItems(i);
            minecraft.getConnection().send(new ServerboundSelectTradePacket(i));
        }
    }

    private void click() {
        Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.2F, 0.3F));
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        double u = x - X(), v = y - Y();
        if (button == 0) {
            for (int t = 0; t < 3; t++) {
                if (u >= tabX(t) && u < tabX(t) + 92 && v >= 48 && v < 62) {
                    first = 0;
                    onglet(t);
                    click();
                    return true;
                }
            }
            if (u >= 10 && u < 110 && v >= 66 && v < 66 + ROWS * ROW) {
                select(first + (int) ((v - 66) / ROW));
                return true;
            }
            if (tab != 0 && button(u, v) && !lines().isEmpty()) {
                var l = lines().get(Math.min(selected, lines().size() - 1));
                if (l.possible()) {
                    click();
                    presser(l.id());
                }
                return true;
            }
        }
        if (u >= 0 && u < W && v >= 0 && v < H && (u < 121 || v < 80 || u > 285 || v > 206 || tab != 0 && v < 128)) {
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        if (x >= X() + 8 && x < X() + 115) {
            first = Math.max(0, Math.min(Math.max(0, count() - ROWS), first - (int) Math.signum(delta)));
            return true;
        }
        return super.mouseScrolled(x, y, delta);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 264 || key == 265) {
            select(selected + (key == 264 ? 1 : -1));
            return true;
        }
        if (key == 258) {
            first = 0;
            onglet((tab + 1) % 3);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
