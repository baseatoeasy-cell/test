package dev.behemothmoon.compat;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.camp.RegionAnvil.Kind;
import dev.behemothmoon.camp.Tempering;
import dev.behemothmoon.client.AtelierGuide;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * v2.31.0 - the workshops' visual guides in JEI (Alexandre, 15/12: "sur U, des exemples d'usage avec le même menu que
 * la forge, intuitif, pas un gros bloc de texte ... pour tous les nouveaux blocs"): each regional anvil's examples on its
 * own screen (each tab), the tempering press's plates on its own screen, and for the workshops without a screen (drying
 * rack, jade loom, camp fires, slag bac, saline, trough, lighthouse, seismograph, fumoir's salt) what goes in, the block
 * as it stands, what comes out, and one or two lines. Each block is the catalyst of its page (U on it opens them).
 */
public final class BehemoonGuides {

    public interface Painter {
        void draw(GuiGraphics g);
    }

    public record Slot(List<ItemStack> stacks, int x, int y, boolean output) {
    }

    public record Guide(List<Slot> slots, Painter painter) {
    }

    static final RecipeType<Guide> ANVIL = RecipeType.create(BehemothMoon.MOD_ID, "guide_enclume", Guide.class);
    static final RecipeType<Guide> PRESS = RecipeType.create(BehemothMoon.MOD_ID, "guide_presse", Guide.class);
    static final String[] STATIONS = {"sechoir", "metier_jade", "feu", "bac_a_scories", "saline_de_basalte", "fumoir_de_campagne", "abreuvoir", "phare", "sismographe"};
    static final Map<String, RecipeType<Guide>> TYPES = new java.util.LinkedHashMap<>();

    static {
        for (String s : STATIONS) {
            TYPES.put(s, RecipeType.create(BehemothMoon.MOD_ID, "guide_" + s, Guide.class));
        }
    }

    private BehemoonGuides() {
    }

    static ItemStack st(String id) {
        Item i = ForgeRegistries.ITEMS.getValue(BehemothMoon.id(id));
        return i == null ? ItemStack.EMPTY : new ItemStack(i);
    }

    static ItemStack st(String id, int n) {
        ItemStack s = st(id);
        s.setCount(n);
        return s;
    }

    static Slot in(int x, int y, ItemStack... s) {
        return new Slot(List.of(s), x, y, false);
    }

    static Slot in(int x, int y, List<ItemStack> s) {
        return new Slot(s, x, y, false);
    }

    static Slot out(int x, int y, ItemStack... s) {
        return new Slot(List.of(s), x, y, true);
    }

    static Slot out(int x, int y, List<ItemStack> s) {
        return new Slot(s, x, y, true);
    }

    // ---------------------------------------------------------------- the categories

    static final class Category implements IRecipeCategory<Guide> {
        private final RecipeType<Guide> type;
        private final Component title;
        private final IDrawable background, icon, frame;

        Category(IGuiHelper gui, RecipeType<Guide> type, String key, ItemStack icon, int w, int h, boolean frames) {
            this.type = type;
            this.title = Component.translatable("behemothmoon.guide." + key);
            this.background = gui.createBlankDrawable(w, h);
            this.icon = gui.createDrawableItemStack(icon);
            this.frame = frames ? gui.getSlotDrawable() : null;
        }

        @Override
        public RecipeType<Guide> getRecipeType() {
            return type;
        }

        @Override
        public Component getTitle() {
            return title;
        }

        @Override
        public IDrawable getBackground() {
            return background;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, Guide r, IFocusGroup focuses) {
            for (Slot s : r.slots()) {
                IRecipeSlotBuilder sb = b.addSlot(s.output() ? RecipeIngredientRole.OUTPUT : RecipeIngredientRole.INPUT, s.x(), s.y()).addItemStacks(s.stacks());
                if (frame != null) {
                    sb.setBackground(frame, -1, -1);
                }
            }
        }

        @Override
        public void draw(Guide r, IRecipeSlotsView view, GuiGraphics g, double mx, double my) {
            r.painter().draw(g);
        }
    }

    public static void categories(IRecipeCategoryRegistration reg) {
        IGuiHelper gui = reg.getJeiHelpers().getGuiHelper();
        reg.addRecipeCategories(new Category(gui, ANVIL, "enclume", st("enclume_heliorite"), AtelierGuide.W, AtelierGuide.H + 22, false));
        VeshGuide.categories(reg);
        PasAPas.categories(reg); // v2.45.0
        reg.addRecipeCategories(new Category(gui, PRESS, "presse", st("presse_trempe"), 176, 76, false));
        for (String s : STATIONS) {
            reg.addRecipeCategories(new Category(gui, TYPES.get(s), s, station(s), 160, 62, true));
        }
    }

    static ItemStack station(String s) {
        return st(s.equals("feu") ? "feu_legion" : s);
    }

    public static void catalysts(IRecipeCatalystRegistration reg) {
        for (String a : new String[]{"enclume_selenite", "enclume_argent_lunaire", "enclume_sanguinite", "enclume_heliorite"}) {
            reg.addRecipeCatalyst(st(a), ANVIL);
        }
        VeshGuide.catalysts(reg);
        reg.addRecipeCatalyst(st("presse_trempe"), PRESS);
        for (String s : STATIONS) {
            if (s.equals("feu")) {
                for (String f : new String[]{"feu_val", "feu_croissants", "feu_legion"}) {
                    reg.addRecipeCatalyst(st(f), TYPES.get(s), mezz.jei.api.constants.RecipeTypes.CAMPFIRE_COOKING);
                }
            } else {
                reg.addRecipeCatalyst(station(s), TYPES.get(s));
            }
        }
        reg.addRecipeCatalyst(st("fumoir_de_campagne"), mezz.jei.api.constants.RecipeTypes.SMOKING);
    }

    // ---------------------------------------------------------------- the painters

    static Painter anvil(Kind kind, int tab, Component price, String note) {
        return g -> AtelierGuide.draw(g, kind, tab, price, Component.translatable("behemothmoon.guide.note." + note));
    }

    static final ResourceLocation ARROW = new ResourceLocation("minecraft", "textures/gui/container/furnace.png");

    /** Inputs | arrow | the block as it stands (twice the size) | arrow | output; one or two lines under. */
    static Painter process(ItemStack station, String note) {
        return g -> {
            g.blit(ARROW, 57, 7, 176, 14, 18, 17, 256, 256);
            g.blit(ARROW, 113, 7, 176, 14, 18, 17, 256, 256);
            g.pose().pushPose();
            g.pose().translate(77, 0, 0);
            g.pose().scale(2.0F, 2.0F, 1.0F);
            g.renderItem(station, 0, 0);
            g.pose().popPose();
            var font = Minecraft.getInstance().font;
            int y = 38;
            for (var line : font.split(Component.translatable("behemothmoon.guide.note." + note), 158)) {
                g.drawString(font, line, 1, y, 0xFF404040, false);
                y += 10;
            }
        };
    }

    static final ResourceLocation PRESS_GUI = BehemothMoon.id("textures/gui/presse_trempe.png");

    static Painter press(int rank) {
        return g -> {
            g.blit(PRESS_GUI, 0, 0, 0, 14, 176, 50, 256, 256);
            var font = Minecraft.getInstance().font;
            g.drawString(font, Component.translatable("behemothmoon.guide.presse.rang", Tempering.roman(rank), Tempering.LEVELS[rank]), 4, 2, 0xFF404040, false);
            int y = 52;
            for (var line : font.split(Component.translatable("behemothmoon.guide.note.presse"), 172)) {
                g.drawString(font, line, 2, y, 0xFF404040, false);
                y += 10;
            }
        };
    }

    // ---------------------------------------------------------------- the examples

    static ItemStack ench(ItemStack s, Enchantment e, int level) {
        ItemStack c = s.copy();
        Map<Enchantment, Integer> m = EnchantmentHelper.getEnchantments(c);
        m.put(e, level);
        EnchantmentHelper.setEnchantments(m, c);
        return c;
    }

    static ItemStack book(Enchantment e, int level) {
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(e, level));
    }

    static Guide anvilGuide(Kind kind, int tab, ItemStack left, ItemStack right, ItemStack result, Component price, String note) {
        int[] p = AtelierGuide.slots(kind, tab);
        List<Slot> s = new ArrayList<>();
        s.add(in(p[0], p[1], left));
        if (!right.isEmpty()) {
            s.add(in(p[2], p[3], right));
        }
        s.add(out(p[4], p[5], result));
        return new Guide(s, anvil(kind, tab, price, note));
    }

    static Component pr(String key, Object... a) {
        return Component.translatable("behemothmoon.guide.prix." + key, a);
    }

    public static void recipes(IRecipeRegistration reg) {
        List<Guide> anvils = new ArrayList<>();
        ItemStack sel = st("selenite_sword"), worn = sel.copy();
        worn.setDamageValue(worn.getMaxDamage() / 2);
        ItemStack named = sel.copy();
        named.setHoverName(Component.translatable("behemothmoon.guide.nom"));
        ItemStack chest = st("selenite_chestplate"), heavy = chest.copy();
        heavy.setRepairCost(31);
        ItemStack fresh = chest.copy();
        fresh.setRepairCost(0);
        // selenite: repair, fusion, rename
        anvils.add(anvilGuide(Kind.SELENITE, 0, worn, st("selenite_gem", 2), sel, pr("moitie"), "selenite_reparer"));
        anvils.add(anvilGuide(Kind.SELENITE, 1, sel, book(Enchantments.SHARPNESS, 4), ench(sel, Enchantments.SHARPNESS, 4), pr("moitie"), "selenite_fusion"));
        anvils.add(anvilGuide(Kind.SELENITE, 2, sel, ItemStack.EMPTY, named, pr("gratuit"), "selenite_nom"));
        // lunar silver: the work penalty back to zero
        anvils.add(anvilGuide(Kind.ARGENT, 2, heavy, st("lunar_silver_ingot"), fresh, pr("lingot"), "argent_restaurer"));
        anvils.add(anvilGuide(Kind.ARGENT, 0, book(Enchantments.BLOCK_EFFICIENCY, 3), book(Enchantments.BLOCK_EFFICIENCY, 3), book(Enchantments.BLOCK_EFFICIENCY, 4), pr("plein"), "argent_fusion"));
        // sanguinite: tempering I -> III, in order
        ItemStack s0 = st("sanguinite_sword");
        ItemStack s1 = Tempering.temper(s0, 1), s2 = Tempering.temper(s1, 2), s3 = Tempering.temper(s2, 3);
        anvils.add(anvilGuide(Kind.SANGUINITE, 2, s0, st("plaque_trempe_1"), s1, pr("trempe", "I", Tempering.LEVELS[1]), "sanguinite_trempe1"));
        anvils.add(anvilGuide(Kind.SANGUINITE, 2, s1, st("plaque_trempe_2"), s2, pr("trempe", "II", Tempering.LEVELS[2]), "sanguinite_trempe2"));
        anvils.add(anvilGuide(Kind.SANGUINITE, 2, s2, st("plaque_trempe_3"), s3, pr("trempe", "III", Tempering.LEVELS[3]), "sanguinite_trempe3"));
        // heliorite: beyond the maximum, tempering IV at once, the penalty back to zero
        ItemStack h = st("heliorite_sword"), h5 = ench(h, Enchantments.SHARPNESS, 5);
        anvils.add(anvilGuide(Kind.HELIORITE, 0, h5, h5.copy(), ench(h, Enchantments.SHARPNESS, 6), pr("quart"), "heliorite_forge"));
        ItemStack pick = ench(st("heliorite_pickaxe"), Enchantments.BLOCK_EFFICIENCY, 6);
        anvils.add(anvilGuide(Kind.HELIORITE, 0, pick, ench(st("heliorite_pickaxe"), Enchantments.BLOCK_EFFICIENCY, 6), ench(st("heliorite_pickaxe"), Enchantments.BLOCK_EFFICIENCY, 7), pr("quart"), "heliorite_forge10"));
        ItemStack h4 = Tempering.temper(h, 4);
        anvils.add(anvilGuide(Kind.HELIORITE, 3, h, st("plaque_trempe_4"), h4, pr("trempe", "IV", 50 + 75 + 100 + 150), "heliorite_trempe"));
        anvils.add(anvilGuide(Kind.HELIORITE, 2, heavy, st("lunar_silver_ingot"), fresh, pr("lingot"), "argent_restaurer"));
        anvils.addAll(VeshGuide.enclumes());
        anvils.removeIf(g -> g.slots().stream().anyMatch(s -> s.stacks().stream().allMatch(ItemStack::isEmpty)));
        reg.addRecipes(ANVIL, anvils);
        VeshGuide.recipes(reg);
        PasAPas.recipes(reg);

        // the press: its four plates
        List<Guide> plates = new ArrayList<>();
        int rank = 4;
        for (var e : dev.behemothmoon.camp.TemperPress.recipes().entrySet()) {
            List<Slot> s = new ArrayList<>();
            int i = 0;
            for (var ing : e.getValue().entrySet()) {
                s.add(in(30 + i * 18, 21, new ItemStack(ing.getKey().get(), ing.getValue())));
                i++;
            }
            s.add(out(124, 21, new ItemStack(e.getKey().get())));
            plates.add(0, new Guide(s, press(rank)));
            rank--;
        }
        reg.addRecipes(PRESS, plates);

        // the workshops without a screen
        add(reg, "sechoir", sechoir());
        add(reg, "metier_jade", metier());
        add(reg, "feu", feux());
        add(reg, "bac_a_scories", List.of(proc("bac_a_scories", "bac", List.of(st("scarlet_ash")), List.of(), List.of(st("scorie_vitrifiee")))));
        add(reg, "saline_de_basalte", List.of(proc("saline_de_basalte", "saline", List.of(new ItemStack(Items.WATER_BUCKET)), List.of(), List.of(st("sel_ecarlate")))));
        ItemStack salted = st("viande_de_tusker_rotie");
        dev.behemothmoon.farm.Fumoir.salt(salted);
        add(reg, "fumoir_de_campagne", List.of(proc("fumoir_de_campagne", "fumoir_sel", List.of(st("viande_de_tusker")), List.of(st("sel_ecarlate")), List.of(salted))));
        add(reg, "abreuvoir", List.of(proc("abreuvoir", "abreuvoir", List.of(new ItemStack(Items.WATER_BUCKET)), List.of(st("valcorne_spawn_egg")), List.of(st("criniere_valcorne")))));
        List<ItemStack> glass = new ArrayList<>();
        for (net.minecraft.world.item.DyeColor c : net.minecraft.world.item.DyeColor.values()) {
            glass.add(new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("minecraft", c.getName() + "_stained_glass"))));
        }
        add(reg, "phare", List.of(proc("phare", "phare_couleur", glass, List.of(), List.of(st("phare"))),
                proc("phare", "phare_argent", List.of(st("lunar_silver_block", 9)), List.of(), List.of(st("phare")))));
        add(reg, "sismographe", List.of(proc("sismographe", "sismographe", List.of(st("lava_golem_spawn_egg")), List.of(), List.of(new ItemStack(Items.REDSTONE))),
                proc("sismographe", "sismographe_portatif", List.of(st("sismographe")), List.of(new ItemStack(Items.COMPASS)), List.of(st("sismographe_portatif")))));
    }

    static void add(IRecipeRegistration reg, String station, List<Guide> list) {
        List<Guide> ok = new ArrayList<>(list);
        ok.removeIf(g -> g.slots().stream().anyMatch(s -> s.stacks().isEmpty() || s.stacks().stream().allMatch(ItemStack::isEmpty)));
        reg.addRecipes(TYPES.get(station), ok);
    }

    static Guide proc(String station, String note, List<ItemStack> a, List<ItemStack> b, List<ItemStack> result) {
        List<Slot> s = new ArrayList<>();
        s.add(in(1, 8, a));
        if (!b.isEmpty()) {
            s.add(in(19, 8, b));
        }
        s.add(out(136, 8, result));
        return new Guide(s, process(st(station.equals("feu") ? "feu_legion" : station), note));
    }

    static List<Guide> sechoir() {
        String[] fish = {"truite_ilun_cru", "anguille_racines_cru", "deux_rames_cru", "poisson_jade_cru", "goujon_fronde_cru", "gobie_des_greves_cru",
                "hareng_de_brume_cru", "chabot_du_corail_cru", "fusant_amethyste_cru", "voilier_des_brisants_cru", "gobie_des_scories_cru", "hareng_de_braise_cru",
                "raie_des_cendres_cru", "anguille_des_events_cru"};
        List<ItemStack> raw = new ArrayList<>(), dried = new ArrayList<>();
        for (String f : fish) {
            ItemStack r = st(f);
            if (r.isEmpty()) {
                continue;
            }
            raw.add(r);
            ItemStack d = st("poisson_seche");
            d.getOrCreateTag().putString("espece", BehemothMoon.id(f).toString());
            dried.add(d);
        }
        ItemStack any = dried.isEmpty() ? st("poisson_seche") : dried.get(0);
        ItemStack bait = st("appat_seche");
        bait.getOrCreateTag().putString("espece", any.getOrCreateTag().getString("espece"));
        return List.of(proc("sechoir", "sechoir_poisson", raw, List.of(), dried),
                proc("sechoir", "sechoir_appat", List.of(any), List.of(st("lamelle_varech_du_croissant")), List.of(bait)),
                proc("sechoir", "sechoir_friandise", List.of(any), List.of(st("sautefaille_cuit")), List.of(st("friandise_du_loup"))),
                proc("sechoir", "sechoir_ration", List.of(any), List.of(st("pain_des_embruns")), List.of(st("ration_des_iles"))));
    }

    static List<Guide> metier() {
        List<Guide> out = new ArrayList<>();
        String[][] linings = {{"criniere_valcorne", "froid"}, {"membrane_mue_plieur", "chute"}, {"etoffe_de_jade", "poison"}, {"fourrure_de_lynx", "discretion"}};
        for (String[] l : linings) {
            ItemStack piece = st("selenite_chestplate");
            ItemStack lined = piece.copy();
            lined.getOrCreateTag().putString(dev.behemothmoon.camp.Loom.KEY, l[1]);
            List<Slot> s = new ArrayList<>();
            s.add(in(1, 8, st("etoffe_vert_mousse")));
            s.add(in(19, 8, st(l[0])));
            s.add(in(38, 8, piece));
            s.add(out(136, 8, lined));
            out.add(new Guide(s, process(st("metier_jade"), "metier_" + l[1])));
        }
        return out;
    }

    static List<Guide> feux() {
        List<Guide> out = new ArrayList<>();
        Item[][] food = {{Items.BEEF, Items.COOKED_BEEF}, {Items.PORKCHOP, Items.COOKED_PORKCHOP}, {Items.CHICKEN, Items.COOKED_CHICKEN}, {Items.MUTTON, Items.COOKED_MUTTON}};
        for (dev.behemothmoon.camp.RegionFire.Region r : dev.behemothmoon.camp.RegionFire.Region.values()) {
            List<ItemStack> raw = new ArrayList<>(), cooked = new ArrayList<>();
            for (Item[] f : food) {
                raw.add(new ItemStack(f[0]));
                ItemStack c = new ItemStack(f[1]);
                c.getOrCreateTag().putString(dev.behemothmoon.camp.RegionFire.MARK, r.id);
                cooked.add(c);
            }
            List<Slot> s = new ArrayList<>();
            s.add(in(1, 8, raw));
            s.add(in(19, 8, new ItemStack(r.charge())));
            s.add(out(136, 8, cooked));
            String fire = r.id.equals("croissants") ? "feu_croissants" : "feu_" + r.id;
            out.add(new Guide(s, process(st(fire), "feu_" + r.id)));
        }
        return out;
    }
}
