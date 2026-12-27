package dev.behemothmoon.compat;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.behemothmoon.BehemothMoon;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * v2.38.0 - what each boss leaves, and how likely (Alexandre: "a list of the chances of what the bosses may drop or not"). Read from the
 * very loot tables of the mod, so that the page always says what the game does.
 */
public final class ButinBoss {

    /** One thing left: which, how many, how likely; "again" when it is a second one of the same. */
    record Ligne(ItemStack quoi, int min, int max, double chance, String note) {
    }

    /** quand: at which victory, for the one who is not always as hard ("" for the others). */
    public record Boss(String id, ItemStack oeuf, ItemStack pierre, List<Ligne> lignes, String quand) {
    }

    static final RecipeType<Boss> TYPE = RecipeType.create(BehemothMoon.MOD_ID, "butin_boss", Boss.class);
    private static final String[][] TOUS = {{"thalven", "veille_de_thalven"}, {"korvath", "veille_de_korvath"}, {"ysmera", "veille_d_ysmera"}, {"chef_des_legions", "veille_du_chef"}};
    /** Khar'Zuul's tables, as kharzuul/Revanche reads them. */
    private static final String[][] ROI = {{"khar_zuul", "premiere"}, {"khar_zuul_normal", "normal"}, {"khar_zuul_difficile", "difficile"}, {"khar_zuul_cauchemar", "cauchemar"}};
    private static final int LIGNES = 6, W = 172, H = 28 + LIGNES * 20 + 12;

    private ButinBoss() {
    }

    private static ItemStack objet(String id) {
        Item i = id.isEmpty() ? null : ForgeRegistries.ITEMS.getValue(new ResourceLocation(id.contains(":") ? id : BehemothMoon.MOD_ID + ":" + id));
        return i == null ? ItemStack.EMPTY : new ItemStack(i);
    }

    private static JsonObject table(String path) {
        try (InputStream in = ButinBoss.class.getResourceAsStream("/data/behemothmoon/loot_tables/" + path + ".json")) {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException | RuntimeException e) {
            BehemothMoon.LOGGER.warn("[Behemoon] the boss table {} cannot be read: {}", path, e.toString());
            return null;
        }
    }

    private static void lire(String path, double chance, List<Ligne> out) {
        JsonObject t = table(path);
        if (t == null) {
            return;
        }
        for (JsonElement p : t.getAsJsonArray("pools")) {
            JsonObject pool = p.getAsJsonObject();
            double k = chance;
            if (pool.has("conditions")) {
                for (JsonElement c : pool.getAsJsonArray("conditions")) {
                    if (c.getAsJsonObject().get("condition").getAsString().equals("minecraft:random_chance")) {
                        k *= c.getAsJsonObject().get("chance").getAsDouble();
                    }
                }
            }
            JsonArray entries = pool.getAsJsonArray("entries");
            double all = 0;
            for (JsonElement e : entries) {
                all += e.getAsJsonObject().has("weight") ? e.getAsJsonObject().get("weight").getAsDouble() : 1;
            }
            for (JsonElement x : entries) {
                JsonObject e = x.getAsJsonObject();
                double share = k * (e.has("weight") ? e.get("weight").getAsDouble() : 1) / all;
                String name = e.get("name").getAsString();
                if (e.get("type").getAsString().equals("minecraft:loot_table")) {
                    lire(new ResourceLocation(name).getPath(), share, out);
                    continue;
                }
                int min = 1, max = 1;
                if (e.has("functions")) {
                    for (JsonElement f : e.getAsJsonArray("functions")) {
                        JsonObject o = f.getAsJsonObject();
                        if (o.get("function").getAsString().equals("minecraft:set_count") && o.get("count").isJsonObject()) {
                            min = o.getAsJsonObject("count").get("min").getAsInt();
                            max = o.getAsJsonObject("count").get("max").getAsInt();
                        } else if (o.has("count") && o.get("count").isJsonPrimitive()) {
                            min = max = o.get("count").getAsInt();
                        }
                    }
                }
                ItemStack s = objet(name);
                if (!s.isEmpty()) {
                    boolean again = out.stream().anyMatch(l -> l.quoi.is(s.getItem()));
                    out.add(new Ligne(s, min, max, share, again ? "encore" : ""));
                }
            }
        }
    }

    /** Every boss in the world of today, with what he leaves. */
    public static List<Boss> tous() {
        List<Boss> out = new ArrayList<>();
        for (String[] b : TOUS) {
            ItemStack egg = objet(b[0] + "_spawn_egg");
            List<Ligne> l = new ArrayList<>();
            if (!egg.isEmpty()) {
                lire("entities/" + b[0], 1, l);
            }
            if (b[0].equals("thalven")) {
                l.add(new Ligne(objet("astrolabe_des_routes_perdues"), 1, 1, 1, "une_fois"));
            }
            l.sort(java.util.Comparator.<Ligne>comparingDouble(x -> -x.chance));
            if (l.size() > (b[0].equals("thalven") ? 1 : 0)) {
                out.add(new Boss(b[0], egg, objet(b[1]), l, ""));
            }
        }
        for (String[] b : ROI) {
            List<Ligne> l = new ArrayList<>();
            lire("butin/" + b[0], 1, l);
            if (b[1].equals("premiere") || b[1].equals("normal")) { // (left where he sat, not in the stone's memory of him)
                l.add(new Ligne(objet("statue_de_khar_zuul"), 1, 1, 1, "trone"));
            }
            l.sort(java.util.Comparator.<Ligne>comparingDouble(x -> -x.chance));
            out.add(new Boss("khar_zuul", objet("khar_zuul_spawn_egg"), objet("veille_de_khar_zuul"), l, b[1]));
        }
        return out;
    }

    static String pourcent(double k) {
        double v = k * 100;
        String s = Math.abs(v - Math.rint(v)) < 0.05 ? String.valueOf(Math.round(v)) : String.format(Locale.ROOT, "%.1f", v);
        boolean fr = Minecraft.getInstance().getLanguageManager().getSelected().startsWith("fr");
        return fr ? s.replace('.', ',') + " %" : s + "%";
    }

    static void categories(IRecipeCategoryRegistration reg) {
        reg.addRecipeCategories(new Page(reg.getJeiHelpers().getGuiHelper()));
    }

    static void recipes(IRecipeRegistration reg) {
        List<Boss> l = tous();
        reg.addRecipes(TYPE, l);
        for (Boss b : l) {
            StringBuilder s = new StringBuilder();
            b.lignes.forEach(x -> s.append(ForgeRegistries.ITEMS.getKey(x.quoi.getItem()).getPath()).append(' ').append(x.min).append('-').append(x.max).append(' ').append(pourcent(x.chance)).append("; "));
            BehemothMoon.LOGGER.info("[Behemoon] JEI spoils of {} {}: {}", b.id, b.quand, s);
        }
    }

    private static final class Page implements IRecipeCategory<Boss> {
        private final IDrawable background, icon, slot;

        Page(IGuiHelper gui) {
            background = gui.createBlankDrawable(W, H);
            icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, objet("trophee_chef"));
            slot = gui.getSlotDrawable();
        }

        @Override
        public RecipeType<Boss> getRecipeType() {
            return TYPE;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("behemothmoon.butin_boss");
        }

        @Override
        public IDrawable getBackground() {
            return background;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        private static int x(int i) {
            return i / LIGNES * 86 + 3;
        }

        private static int y(int i) {
            return 27 + i % LIGNES * 20;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, Boss r, IFocusGroup focuses) {
            b.addSlot(RecipeIngredientRole.INPUT, 3, 4).addItemStack(r.oeuf).setBackground(slot, -1, -1);
            if (!r.pierre.isEmpty()) {
                b.addInvisibleIngredients(RecipeIngredientRole.INPUT).addItemStack(r.pierre);
            }
            for (int i = 0; i < Math.min(r.lignes.size(), LIGNES * 2); i++) {
                Ligne l = r.lignes.get(i);
                b.addSlot(RecipeIngredientRole.OUTPUT, x(i), y(i)).addItemStack(l.quoi).setBackground(slot, -1, -1)
                        .addTooltipCallback((view, tip) -> tip.add(Component.translatable("behemothmoon.butin_boss.chance", pourcent(l.chance)).withStyle(ChatFormatting.GOLD)));
            }
        }

        @Override
        public void draw(Boss r, IRecipeSlotsView view, GuiGraphics g, double mx, double my) {
            var font = Minecraft.getInstance().font;
            g.drawString(font, Component.translatable((r.id.equals("khar_zuul") ? "entity.behemothmoon." : "dialogue.behemothmoon.") + r.id + (r.id.equals("khar_zuul") ? "" : ".nom")).withStyle(ChatFormatting.BOLD), 25, r.quand.isEmpty() ? 8 : 3, 0xFF5A1410, false);
            if (!r.quand.isEmpty()) {
                g.drawString(font, Component.translatable("behemothmoon.butin_boss.quand." + r.quand), 25, 13, 0xFF7A4A20, false);
            }
            g.fill(2, 23, W - 2, 24, 0xFFB08A60);
            for (int i = 0; i < Math.min(r.lignes.size(), LIGNES * 2); i++) {
                Ligne l = r.lignes.get(i);
                int color = l.chance >= 0.999 ? 0xFF2E7D32 : l.chance >= 0.2 ? 0xFFB26A00 : 0xFFB3261E;
                g.drawString(font, pourcent(l.chance), x(i) + 21, y(i), color, false);
                Component n = l.note.isEmpty() ? Component.literal(l.min == l.max ? "× " + l.min : "× " + l.min + " - " + l.max) : Component.translatable("behemothmoon.butin_boss." + l.note);
                g.drawString(font, n, x(i) + 21, y(i) + 9, 0xFF606060, false);
            }
            g.drawString(font, Component.translatable(r.quand.isEmpty() ? "behemothmoon.butin_boss.joueur" : "behemothmoon.butin_boss.chacun"), 3, H - 10, 0xFF808080, false);
        }
    }
}
