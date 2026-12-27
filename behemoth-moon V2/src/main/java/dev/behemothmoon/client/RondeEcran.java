package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.ronde.PierreDeRonde;
import dev.behemothmoon.ronde.RondeReseau;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.function.Supplier;

/**
 * v2.41.0 - the round stone's menu (creative only): on the left who, on the right what they do, at the bottom what is going on, in plain words.
 * Every click is carried out at once: the soldiers come and go around the stone.
 */
public final class RondeEcran extends Screen {

    private static final int L = 316, H = 226, LIGNE = 19;

    private RondeReseau.Page page;
    private final int[] nombre = new int[PierreDeRonde.MAX];
    private int mode, rayon, releve, points;
    private boolean colonne;
    private int x0, y0;

    private RondeEcran(RondeReseau.Page p) {
        super(Component.translatable("block.behemothmoon." + (p.camp() == PierreDeRonde.LEGION ? "pierre_de_ronde_legion" : "pierre_de_ronde_val")));
        lire(p);
    }

    public static void recevoir(RondeReseau.Page p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof RondeEcran e && e.page.pierre().equals(p.pierre())) {
            e.lire(p);
            e.rebuildWidgets();
        } else if (p.ouvre() && mc.player != null) {
            mc.setScreen(new RondeEcran(p));
        }
    }

    private void lire(RondeReseau.Page p) {
        page = p;
        CompoundTag t = p.ordres();
        int[] n = t.getIntArray("Nombre");
        System.arraycopy(n, 0, nombre, 0, Math.min(n.length, nombre.length));
        mode = t.getInt("Mode");
        rayon = t.getInt("Rayon");
        releve = t.getInt("Releve");
        colonne = t.getBoolean("Colonne");
        points = t.getList("Chemin", Tag.TAG_COMPOUND).size();
    }

    private void envoyer(int quoi) {
        CompoundTag t = new CompoundTag();
        t.putIntArray("Nombre", nombre.clone());
        t.putInt("Mode", mode);
        t.putInt("Rayon", rayon);
        t.putInt("Releve", releve);
        t.putBoolean("Colonne", colonne);
        RondeReseau.envoyer(page.pierre(), quoi, t);
    }

    private void change(Runnable r) {
        r.run();
        envoyer(RondeReseau.REGLER);
        rebuildWidgets();
    }

    private static Component t(String k, Object... a) {
        return Component.translatable("behemothmoon.ronde." + k, a);
    }

    // ------------------------------------------------------------------ colours: the Legion's blood and copper, the Val's jade and ivory

    private boolean legion() {
        return page.camp() == PierreDeRonde.LEGION;
    }

    private int fond() {
        return legion() ? 0xF21A1218 : 0xF20E2A2C;
    }

    private int bord() {
        return legion() ? 0xFFB5562E : 0xFFC9A253;
    }

    private int clair() {
        return legion() ? 0xFFF3D9C6 : 0xFFF3ECD6;
    }

    private int doux() {
        return legion() ? 0xFFB89C90 : 0xFF9CC4B8;
    }

    private int creux() {
        return legion() ? 0xFF2C1C24 : 0xFF17403F;
    }

    private int vif() {
        return legion() ? 0xFF8E2A1C : 0xFF1F7F70;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        x0 = (width - L) / 2;
        y0 = (height - H) / 2;
        for (int i = 0; i < nombre.length; i++) {
            int k = i, y = y0 + 28 + i * LIGNE;
            bouton(x0 + 112, y, 15, 16, () -> Component.literal("−"), false, nombre[i] > 0, () -> change(() -> nombre[k] = Math.max(0, nombre[k] - 1)));
            bouton(x0 + 143, y, 15, 16, () -> Component.literal("+"), false, nombre[i] < PierreDeRonde.MAX, () -> change(() -> nombre[k] = Math.min(PierreDeRonde.MAX, nombre[k] + 1)));
        }
        int x = x0 + 170, w = L - 170 - 8, y = y0 + 38;
        for (int i = 0; i < 3; i++) {
            int k = i;
            bouton(x, y + i * 17, w, 15, () -> t("mode." + k), mode == i, true, () -> {
                if (k == PierreDeRonde.RONDE && points < 2) {
                    mode = k;
                    tracer();
                } else {
                    change(() -> mode = k);
                }
            });
        }
        y += 55;
        if (mode == PierreDeRonde.RODE) {
            bouton(x, y, w, 15, () -> t("rayon", PierreDeRonde.RAYONS[rayon]), false, true, () -> change(() -> rayon = (rayon + 1) % PierreDeRonde.RAYONS.length));
        } else if (mode == PierreDeRonde.RONDE) {
            bouton(x, y, w, 15, () -> t(colonne ? "colonne" : "espaces"), false, true, () -> change(() -> colonne = !colonne));
            bouton(x, y + 17, w, 15, () -> points < 2 ? t("tracer") : t("retracer", points), false, true, this::tracer);
        }
        y += 48;
        bouton(x, y, w, 15, () -> t("releve." + releve), false, true, () -> change(() -> releve = (releve + 3) % 4));
        if (page.attendus() > 0) {
            bouton(x, y + 17, w, 15, () -> t("relever", page.attendus()), false, true, () -> envoyer(RondeReseau.RELEVER));
        }
        bouton(x + w - 60, y0 + H - 20, 60, 15, () -> t("fini"), false, true, this::onClose);
    }

    private void tracer() {
        envoyer(RondeReseau.TRACER);
        onClose();
    }

    private void bouton(int x, int y, int w, int h, Supplier<Component> texte, boolean choisi, boolean actif, Runnable fait) {
        Bouton b = new Bouton(x, y, w, h, texte.get(), choisi, fait);
        b.active = actif;
        addRenderableWidget(b);
    }

    private final class Bouton extends AbstractButton {
        private final boolean choisi;
        private final Runnable fait;

        Bouton(int x, int y, int w, int h, Component c, boolean choisi, Runnable fait) {
            super(x, y, w, h, c);
            this.choisi = choisi;
            this.fait = fait;
        }

        @Override
        public void onPress() {
            fait.run();
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            boolean on = isHoveredOrFocused() && active;
            g.fill(getX(), getY(), getX() + width, getY() + height, choisi ? vif() : creux());
            g.renderOutline(getX(), getY(), width, height, on ? 0xFFFFFFFF : choisi ? bord() : 0x60FFFFFF & bord());
            ligne(g, getMessage(), getX() + width / 2, getY() + (height - 8) / 2, width - 6, active ? clair() : 0xFF6F6A6A, true);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput n) {
            defaultButtonNarrationText(n);
        }
    }

    /** One line that never leaves its place: drawn smaller when it is too long. */
    private void ligne(GuiGraphics g, Component c, int x, int y, int large, int teinte, boolean milieu) {
        int w = font.width(c);
        float k = w > large ? large / (float) w : 1;
        g.pose().pushPose();
        g.pose().translate(milieu ? x - w * k / 2 : x, y + (1 - k) * 4, 0);
        g.pose().scale(k, k, 1);
        g.drawString(font, c, 0, 0, teinte, false);
        g.pose().popPose();
    }

    private Component nom(int i) {
        return Component.translatable("entity.behemothmoon." + PierreDeRonde.TROUPES[page.camp()][i]);
    }

    private int total() {
        int n = 0;
        for (int i : nombre) {
            n += i;
        }
        return n;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.fill(x0, y0, x0 + L, y0 + H, fond());
        g.renderOutline(x0, y0, L, H, bord());
        g.renderOutline(x0 + 2, y0 + 2, L - 4, H - 4, 0x50FFFFFF & bord());
        ligne(g, title, x0 + L / 2, y0 + 8, L - 20, bord(), true);
        g.fill(x0 + 8, y0 + 20, x0 + L - 8, y0 + 21, 0x80FFFFFF & bord());
        for (int i = 0; i < nombre.length; i++) {
            int y = y0 + 28 + i * LIGNE;
            Item egg = ForgeRegistries.ITEMS.getValue(BehemothMoon.id(PierreDeRonde.TROUPES[page.camp()][i] + "_spawn_egg"));
            if (egg != null) {
                g.renderItem(new ItemStack(egg), x0 + 8, y);
            }
            ligne(g, nom(i), x0 + 27, y + 4, 82, nombre[i] > 0 ? clair() : doux(), false);
            ligne(g, Component.literal(String.valueOf(nombre[i])), x0 + 135, y + 4, 14, nombre[i] > 0 ? 0xFFFFFFFF : doux(), true);
        }
        g.fill(x0 + 163, y0 + 26, x0 + 164, y0 + 198, 0x50FFFFFF & bord());
        int x = x0 + 170, w = L - 170 - 8;
        ligne(g, t("que"), x, y0 + 27, w, doux(), false);
        ligne(g, t("mort"), x, y0 + 131, w, doux(), false);
        // in plain words
        int y = y0 + 178;
        for (FormattedCharSequence s : lignes(t("aide." + mode), w)) {
            petit(g, s, x, y, doux());
            y += 7;
        }
        Component etat = page.sansPlace() >= 0 ? t("sans_place", nom(page.sansPlace())) : page.coince() >= 0 && mode == PierreDeRonde.RONDE ? t("coince", nom(page.coince()), page.coinceOu())
                : total() == 0 ? t("vide") : page.attendus() > 0 ? t("etat.releve", page.presents(), page.attendus()) : t("etat", page.presents());
        boolean mal = page.sansPlace() >= 0 || page.coince() >= 0 && mode == PierreDeRonde.RONDE;
        ligne(g, etat, x0 + 10, y0 + H - 16, L - 88, mal ? 0xFFFFA040 : clair(), false);
        super.render(g, mx, my, pt);
    }

    private List<FormattedCharSequence> lignes(Component c, int w) {
        List<FormattedCharSequence> l = font.split(c, Mth.floor(w / 0.75F));
        return l.size() > 4 ? l.subList(0, 4) : l;
    }

    private void petit(GuiGraphics g, FormattedCharSequence s, int x, int y, int teinte) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.75F, 0.75F, 1);
        g.drawString(font, s, 0, 0, teinte, false);
        g.pose().popPose();
    }

    /** For the pictures. */
    static void choisir(int soldat, int combien, int mode) {
        if (Minecraft.getInstance().screen instanceof RondeEcran e) {
            e.change(() -> {
                e.nombre[soldat] = combien;
                e.mode = mode;
            });
        }
    }
}
