package dev.behemothmoon.compat;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.camp.RegionAnvil.Kind;
import dev.behemothmoon.vesh.Braises;
import dev.behemothmoon.vesh.VeshRegistre;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * v2.38.2-vesh2 (Alexandre, 27/12: "vraiment que ça m'explique tout, comment m'en servir, pas juste un i, avec des illustrations") - the
 * embers of Vesh in JEI: a tab of their own (where they come from, the three ranks on weapons, on armour, what takes them, what each
 * anvil asks), and their examples in the regional anvils' tab and in the game's own.
 */
final class VeshGuide {

    record Page(String quoi) {
    }

    static final RecipeType<Page> TYPE = RecipeType.create(BehemothMoon.MOD_ID, "guide_braises", Page.class);
    private static final String[] BOSS = {"thalven", "korvath", "ysmera", "legion", "khar_zuul"};
    private static final String[][] ARMES = {{"thalven_claw"}, {"korvath_hammer", "korvath_horn"}, {"ysmera_grimoire", "ysmera_bracelet"}, {"legion_sword", "legion_dragon"}, {"khar_zuul_bow", "khar_zuul_heart"}};
    private static final String[] ENCLUMES = {"", "enclume_selenite", "enclume_argent_lunaire", "enclume_sanguinite", "enclume_heliorite"};
    private static final int[][] NIVEAUX = {{10, 20, 30}, {5, 10, 15}, {10, 20, 30}, {10, 20, 30}, {3, 5, 8}};
    private static final int W = 178, H = 121, ROUGE = 0xFF9C1236, ENCRE = 0xFF404040, GRIS = 0xFF6A6A6A;

    private VeshGuide() {
    }

    private static List<ItemStack> armures(int boss, int rang) {
        List<ItemStack> l = new ArrayList<>();
        for (int i = 0; i < BOSS.length; i++) {
            if (boss < 0 || boss == i) {
                for (String p : new String[]{"helmet", "chestplate", "leggings", "boots"}) {
                    l.add(rang(BehemoonGuides.st(BOSS[i] + "_" + p), rang));
                }
            }
        }
        l.removeIf(ItemStack::isEmpty);
        return l;
    }

    private static List<ItemStack> armes(int boss, int rang) {
        List<ItemStack> l = new ArrayList<>();
        for (int i = 0; i < BOSS.length; i++) {
            if (boss < 0 || boss == i) {
                for (String a : ARMES[i]) {
                    l.add(rang(BehemoonGuides.st(a), rang));
                }
            }
        }
        l.removeIf(ItemStack::isEmpty);
        return l;
    }

    private static ItemStack rang(ItemStack s, int r) {
        return s.isEmpty() || r == 0 ? s : Braises.avec(s, r);
    }

    private static ItemStack braises(int n) {
        return new ItemStack(VeshRegistre.BRAISE.get(), n);
    }

    static void categories(IRecipeCategoryRegistration reg) {
        reg.addRecipeCategories(new Onglet(reg.getJeiHelpers().getGuiHelper()));
    }

    static void catalysts(IRecipeCatalystRegistration reg) {
        for (String e : ENCLUMES) {
            reg.addRecipeCatalyst(enclume(e), TYPE);
        }
    }

    private static ItemStack enclume(String id) {
        return id.isEmpty() ? new ItemStack(Items.ANVIL) : BehemoonGuides.st(id);
    }

    /** One page for each regional anvil, on its own screen: the three ranks one after the other. */
    static List<BehemoonGuides.Guide> enclumes() {
        List<BehemoonGuides.Guide> l = new ArrayList<>();
        Kind[] k = {Kind.SELENITE, Kind.ARGENT, Kind.SANGUINITE, Kind.HELIORITE};
        for (int i = 0; i < 4; i++) {
            int onglet = k[i] == Kind.SELENITE ? 1 : 0; // (its fusion tab; the heliorite one's forge)
            int[] p = dev.behemothmoon.client.AtelierGuide.slots(k[i], onglet), n = NIVEAUX[i + 1];
            List<ItemStack> avant = new ArrayList<>(), b = new ArrayList<>(), apres = new ArrayList<>();
            for (String id : new String[]{"legion_sword", "khar_zuul_chestplate"}) {
                for (int r = 0; r < Braises.MAX; r++) {
                    avant.add(rang(BehemoonGuides.st(id), r));
                    b.add(braises(r + 1));
                    apres.add(rang(BehemoonGuides.st(id), r + 1));
                }
            }
            l.add(new BehemoonGuides.Guide(List.of(BehemoonGuides.in(p[0], p[1], avant), BehemoonGuides.in(p[2], p[3], b), BehemoonGuides.out(p[4], p[5], apres)),
                    BehemoonGuides.anvil(k[i], onglet, Component.translatable("behemothmoon.guide.prix.braise", n[0], n[1], n[2]), "braise")));
        }
        return l;
    }

    static void recipes(IRecipeRegistration reg) {
        List<Page> l = new ArrayList<>();
        for (String s : new String[]{"quoi", "armes", "armures", "enclumes", "venue"}) {
            l.add(new Page(s));
        }
        reg.addRecipes(TYPE, l);
        // the game's own anvil, in its own tab
        List<mezz.jei.api.recipe.vanilla.IJeiAnvilRecipe> v = new ArrayList<>();
        for (int r = 0; r < Braises.MAX; r++) {
            for (List<ItemStack> avant : List.of(armes(-1, r), armures(-1, r))) {
                List<ItemStack> apres = new ArrayList<>();
                for (ItemStack s : avant) {
                    apres.add(rang(s, r + 1));
                }
                v.add(reg.getVanillaRecipeFactory().createAnvilRecipe(avant, java.util.Collections.nCopies(avant.size(), braises(r + 1)), apres));
            }
        }
        // v2.44.0: a graft on any weapon, the alloy on any piece of a boss's suit
        List<ItemStack> lames = new ArrayList<>();
        for (net.minecraft.world.item.Item i : net.minecraftforge.registries.ForgeRegistries.ITEMS) {
            ItemStack s = new ItemStack(i);
            if (lames.size() < 400 && i != Items.AIR && dev.behemothmoon.fusion.Greffes.recoit(s)) {
                lames.add(s);
            }
        }
        for (var t : dev.behemothmoon.heritage.Heritages.Tenue.values()) {
            ItemStack g = BehemoonGuides.st("greffon_" + t.id);
            v.add(reg.getVanillaRecipeFactory().createAnvilRecipe(lames, java.util.Collections.nCopies(lames.size(), g), lames.stream().map(s -> dev.behemothmoon.fusion.Greffes.avec(s, t)).toList()));
        }
        List<ItemStack> pieces = new ArrayList<>();
        dev.behemothmoon.heritage.Heritages.ITEMS.getEntries().forEach(i -> {
            if (i.get() instanceof dev.behemothmoon.heritage.Heritages.Piece) {
                pieces.add(new ItemStack(i.get()));
            }
        });
        v.add(reg.getVanillaRecipeFactory().createAnvilRecipe(pieces, java.util.Collections.nCopies(pieces.size(), BehemoonGuides.st("alliage_des_arts")), pieces.stream().map(dev.behemothmoon.fusion.Transcendance::avec).toList()));
        reg.addRecipes(RecipeTypes.ANVIL, v);
    }

    private static final class Onglet implements IRecipeCategory<Page> {
        private final IDrawable background, icon, slot;

        Onglet(IGuiHelper gui) {
            background = gui.createBlankDrawable(W, H);
            icon = gui.createDrawableItemStack(braises(1));
            slot = gui.getSlotDrawable();
        }

        @Override
        public RecipeType<Page> getRecipeType() {
            return TYPE;
        }

        @Override
        public Component getTitle() {
            return t("titre");
        }

        @Override
        public IDrawable getBackground() {
            return background;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        private static Component t(String k, Object... a) {
            return Component.translatable("behemothmoon.guide.braises." + k, a);
        }

        private IRecipeSlotBuilder mettre(IRecipeLayoutBuilder b, RecipeIngredientRole role, int x, int y, List<ItemStack> s) {
            return b.addSlot(role, x, y).addItemStacks(s).setBackground(slot, -1, -1);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, Page r, IFocusGroup f) {
            // (all five pages, whether one asks what the embers are for or where they come from)
            b.addInvisibleIngredients(RecipeIngredientRole.INPUT).addItemStack(braises(1));
            b.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStack(braises(1));
            switch (r.quoi) {
                case "armes", "armures" -> {
                    for (int i = 0; i < Braises.MAX; i++) {
                        int y = 17 + 22 * i;
                        List<ItemStack> avant = r.quoi.equals("armes") ? armes(-1, i) : armures(-1, i), apres = r.quoi.equals("armes") ? armes(-1, i + 1) : armures(-1, i + 1);
                        var a = mettre(b, RecipeIngredientRole.INPUT, 3, y, avant);
                        mettre(b, RecipeIngredientRole.INPUT, 33, y, List.of(braises(i + 1)));
                        b.createFocusLink(a, mettre(b, RecipeIngredientRole.OUTPUT, 80, y, apres));
                    }
                }
                case "quoi" -> {
                    for (int i = 0; i < BOSS.length; i++) {
                        mettre(b, RecipeIngredientRole.INPUT, 82, 15 + 19 * i, armures(i, 0));
                        List<ItemStack> l = armes(i, 0);
                        for (int k = 0; k < l.size(); k++) {
                            mettre(b, RecipeIngredientRole.INPUT, 112 + 20 * k, 15 + 19 * i, List.of(l.get(k)));
                        }
                    }
                }
                case "enclumes" -> {
                    for (int i = 0; i < ENCLUMES.length; i++) {
                        mettre(b, RecipeIngredientRole.CATALYST, 3, 15 + 19 * i, List.of(enclume(ENCLUMES[i])));
                    }
                }
                default -> {
                    mettre(b, RecipeIngredientRole.INPUT, 3, 20, List.of(BehemoonGuides.st("seal_vesh_moon")));
                    mettre(b, RecipeIngredientRole.OUTPUT, 98, 20, List.of(braises(2), braises(3), braises(4)));
                    mettre(b, RecipeIngredientRole.OUTPUT, 126, 20, List.of(new ItemStack(VeshRegistre.COEUR.get())));
                    mettre(b, RecipeIngredientRole.OUTPUT, 154, 20, List.of(new ItemStack(VeshRegistre.MAIN.get())));
                }
            }
        }

        private static String nombre(double v) {
            String s = v == Math.rint(v) ? String.valueOf((int) v) : String.format(Locale.ROOT, "%.1f", v);
            return Minecraft.getInstance().getLanguageManager().getSelected().startsWith("fr") ? s.replace('.', ',') : s;
        }

        private static int texte(GuiGraphics g, Component c, int x, int y, int large, int couleur) {
            var font = Minecraft.getInstance().font;
            for (var l : font.split(c, large)) {
                g.drawString(font, l, x, y, couleur, false);
                y += 9;
            }
            return y;
        }

        /** (a line that must hold in its place whatever the language: smaller if it has to be) */
        private static void ligne(GuiGraphics g, Component c, int x, int y, int large, int couleur) {
            var font = Minecraft.getInstance().font;
            float k = Math.min(1, large / (float) Math.max(1, font.width(c)));
            g.pose().pushPose();
            g.pose().translate(x, y + (1 - k) * 4, 0);
            g.pose().scale(k, k, 1);
            g.drawString(font, c, 0, 0, couleur, false);
            g.pose().popPose();
        }

        @Override
        public void draw(Page r, IRecipeSlotsView view, GuiGraphics g, double mx, double my) {
            ligne(g, t(r.quoi).copy().withStyle(ChatFormatting.BOLD), 2, 1, W - 4, ROUGE);
            g.fill(2, 11, W - 2, 12, 0xFFC98A9C);
            switch (r.quoi) {
                case "armes", "armures" -> {
                    boolean arme = r.quoi.equals("armes");
                    for (int i = 0; i < Braises.MAX; i++) {
                        int y = 17 + 22 * i;
                        ligne(g, Component.literal("+"), 23, y + 4, 8, ENCRE);
                        g.blit(BehemoonGuides.ARROW, 54, y, 176, 14, 22, 17, 256, 256);
                        ligne(g, t(arme ? "force" : "garde", Component.translatable("enchantment.level." + (i + 1)), nombre((arme ? 12 : 1.5) * (i + 1))), 101, y, W - 103, ROUGE);
                        ligne(g, t("prix", i + 1, 10 * (i + 1)), 101, y + 9, W - 103, GRIS);
                    }
                    texte(g, t(arme ? "armes.note" : "armures.note"), 2, 84, W - 4, ENCRE);
                }
                case "quoi" -> {
                    for (int i = 0; i < BOSS.length; i++) {
                        ligne(g, t("boss." + BOSS[i]), 3, 19 + 19 * i, 74, ENCRE);
                    }
                }
                case "enclumes" -> {
                    for (int i = 0; i < ENCLUMES.length; i++) {
                        ligne(g, enclume(ENCLUMES[i]).getHoverName(), 24, 15 + 19 * i, W - 26, ENCRE);
                        ligne(g, t("niveaux", NIVEAUX[i][0], NIVEAUX[i][1], NIVEAUX[i][2]), 24, 24 + 19 * i, W - 26, ROUGE);
                    }
                }
                default -> {
                    g.blit(BehemoonGuides.ARROW, 22, 20, 176, 14, 22, 17, 256, 256);
                    g.pose().pushPose();
                    g.pose().translate(44, 13, 0);
                    g.pose().scale(1.8F, 1.8F, 1);
                    g.renderItem(BehemoonGuides.st("coeur_de_vesh"), 0, 0);
                    g.pose().popPose();
                    g.blit(BehemoonGuides.ARROW, 73, 20, 176, 14, 22, 17, 256, 256);
                    texte(g, t("venue.note"), 2, 46, W - 4, ENCRE);
                }
            }
        }
    }
}
