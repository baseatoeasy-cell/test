package dev.behemothmoon.compat;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.registry.MoonSets;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * JEI (v2.15.0): the recipes of Behemoon show by themselves (crafting, furnace, stonecutter, smithing table); this adds
 * the information page of what has no recipe - where each ore, crystal and plant of the moon is found, which tool it
 * wants, what the armour sets and the heliorite sword do - and the three crafting tables of the moon's woods as
 * crafting stations. The texts are lang keys "jei.behemothmoon.info.&lt;item&gt;" (EN, FR, FR-CA).
 * Only loaded by JEI (compiled against stubs, src/efstubs).
 */
@JeiPlugin
public class BehemoonJei implements IModPlugin {

    /** Every item with an information page (one lang key each). */
    public static final String[] INFO = {
            "behemoth_ore", "deep_behemoth_ore", "selenite_ore", "deep_selenite_ore", "lunar_silver_ore", "deep_lunar_silver_ore",
            "sanguinite_ore", "deep_sanguinite_ore", "deep_heliorite_ore", "lunar_coal_ore", "deep_lunar_coal_ore", "lunar_coal", "lunar_coal_block",
            "heliorite", "heliorite_upgrade_smithing_template", "heliorite_sword", "selenite_gem", "raw_lunar_silver", "raw_sanguinite",
            "behemoth_shard", "selenite_helmet", "lunar_silver_helmet", "sanguinite_helmet", "heliorite_helmet",
            "crescent_bud", "crescent_geode", "selenite_lichen", "ember_vein", "jade_spike", "crescent_spike", "scarlet_spike",
            "jade_vines", "violet_vines", "jade_moss", "crescent_moss", "scarlet_crystal", "scarlet_crystal_block",
            "jade_crafting_table", "jade_chest", "deep_lunar_stone", "lunar_stone"};

    @Override
    public ResourceLocation getPluginUid() {
        return BehemothMoon.id("jei");
    }

    /** v2.31.0 - the workshops' visual guides (compat/BehemoonGuides). */
    @Override
    public void registerCategories(mezz.jei.api.registration.IRecipeCategoryRegistration registration) {
        try {
            BehemoonGuides.categories(registration);
            ButinBoss.categories(registration);
        } catch (Throwable t) {
            BehemothMoon.LOGGER.warn("[Behemoon] JEI guides (categories) failed: {}", t.toString());
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        try {
            BehemoonGuides.recipes(registration);
            ButinBoss.recipes(registration);
            BehemothMoon.LOGGER.info("[Behemoon] JEI: the workshops' visual guides");
        } catch (Throwable t) {
            BehemothMoon.LOGGER.warn("[Behemoon] JEI guides (recipes) failed: {}", t.toString());
        }
        // v2.21.0 (Alexandre: everything explained with U): every item of the Vale, its creatures (by their eggs) -
        // the list in /behemothmoon_creatures/jei_info.json (tools/vale221_data.py), one or more paragraphs each
        java.util.List<String> vale = new java.util.ArrayList<>();
        try (var in = BehemoonJei.class.getResourceAsStream("/behemothmoon_creatures/jei_info.json")) {
            if (in != null) {
                com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8))
                        .getAsJsonArray().forEach(e -> vale.add(e.getAsString()));
            }
        } catch (Exception e) {
            BehemothMoon.LOGGER.warn("[Behemoon] JEI page list unreadable: {}", e.toString());
        }
        int pages = 0;
        for (String name : vale) {
            Item item = ForgeRegistries.ITEMS.getValue(BehemothMoon.id(name));
            if (item == null || item == net.minecraft.world.item.Items.AIR) {
                BehemothMoon.LOGGER.warn("[Behemoon] JEI page for a missing item: {}", name);
                continue;
            }
            java.util.List<Component> text = new java.util.ArrayList<>();
            String key = "jei.behemothmoon.info." + name;
            text.add(Component.translatable(key));
            for (int i = 2; net.minecraft.client.resources.language.I18n.exists(key + "." + i); i++) {
                text.add(Component.translatable(key + "." + i));
            }
            try {
                registration.addItemStackInfo(new ItemStack(item), text.toArray(new Component[0]));
                pages++;
            } catch (Throwable t) {
                BehemothMoon.LOGGER.warn("[Behemoon] JEI information page for {} failed: {}", name, t.toString());
                return;
            }
        }
        BehemothMoon.LOGGER.info("[Behemoon] JEI: {} pages of the Vale", pages);
        // v2.43.0 - the links with the pack's other mods, on what they start from as well as on what they give
        int liens = 0;
        for (var g : dev.behemothmoon.liens.Liens.PAGES) {
            try {
                java.util.List<ItemStack> on = dev.behemothmoon.liens.Liens.objets(g);
                if (!on.isEmpty()) {
                    registration.addIngredientInfo(on, mezz.jei.api.constants.VanillaTypes.ITEM_STACK, Component.translatable("jei.behemothmoon.liens." + g.cle()));
                    liens++;
                }
            } catch (Throwable t) {
                BehemothMoon.LOGGER.warn("[Behemoon] JEI page of the links {} failed: {}", g.cle(), t.toString());
            }
        }
        BehemothMoon.LOGGER.info("[Behemoon] JEI: {} pages of the links with other mods", liens);
        for (String name : INFO) {
            Item item = ForgeRegistries.ITEMS.getValue(BehemothMoon.id(name));
            if (item == null || item == net.minecraft.world.item.Items.AIR) {
                continue;
            }
            try {
                registration.addItemStackInfo(new ItemStack(item), Component.translatable("jei.behemothmoon.info." + name));
            } catch (Throwable t) {
                BehemothMoon.LOGGER.warn("[Behemoon] JEI information page for {} failed: {}", name, t.toString());
                return;
            }
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        try {
            for (MoonSets.Wood wood : MoonSets.WOODS) {
                registration.addRecipeCatalyst(new ItemStack(wood.craftingTable.get()), RecipeTypes.CRAFTING);
            }
            BehemoonGuides.catalysts(registration);
        } catch (Throwable t) {
            BehemothMoon.LOGGER.warn("[Behemoon] JEI crafting stations failed: {}", t.toString());
        }
    }

    /** v2.21.0 - for the test captures (SkyShots, plan jei): the running JEI, reached by reflection only. */
    private static Object runtime;

    @Override
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    private static Object focus(ItemStack stack) throws Exception {
        Class<?> rt = Class.forName("mezz.jei.api.runtime.IJeiRuntime");
        Object helpers = rt.getMethod("getJeiHelpers").invoke(runtime);
        Object ff = Class.forName("mezz.jei.api.helpers.IJeiHelpers").getMethod("getFocusFactory").invoke(helpers);
        Class<?> role = Class.forName("mezz.jei.api.recipe.RecipeIngredientRole");
        @SuppressWarnings({"unchecked", "rawtypes"})
        Object input = Enum.valueOf((Class) role, "INPUT");
        Object itemType = Class.forName("mezz.jei.api.constants.VanillaTypes").getField("ITEM_STACK").get(null);
        return Class.forName("mezz.jei.api.recipe.IFocusFactory").getMethod("createFocus", role, Class.forName("mezz.jei.api.ingredients.IIngredientType"), Object.class)
                .invoke(ff, input, itemType, stack);
    }

    /** Opens JEI's page of the uses of an item, as the U key does (as an ingredient and as a station: v2.31.0). */
    public static boolean showUses(ItemStack stack) {
        return show(stack, mezz.jei.api.recipe.RecipeIngredientRole.INPUT, mezz.jei.api.recipe.RecipeIngredientRole.CATALYST);
    }

    /** v2.31.0 - opens JEI's page of the ways to make an item (the R key). */
    public static boolean showRecipes(ItemStack stack) {
        return show(stack, mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT);
    }

    private static boolean show(ItemStack stack, mezz.jei.api.recipe.RecipeIngredientRole... roles) {
        try {
            var rt = (mezz.jei.api.runtime.IJeiRuntime) runtime;
            var ff = rt.getJeiHelpers().getFocusFactory();
            java.util.List<mezz.jei.api.recipe.IFocus<?>> focuses = new java.util.ArrayList<>();
            for (var role : roles) {
                focuses.add(ff.createFocus(role, mezz.jei.api.constants.VanillaTypes.ITEM_STACK, stack));
            }
            rt.getRecipesGui().show(focuses);
            return true;
        } catch (Throwable t) {
            BehothLog.warn("JEI show failed: " + t);
            return false;
        }
    }

    /** (For the tests: the page of what this boss leaves.) */
    public static void montrerButin(String egg) {
        var rt = (mezz.jei.api.runtime.IJeiRuntime) runtime;
        rt.getRecipesGui().show(java.util.List.of(rt.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.INPUT, mezz.jei.api.constants.VanillaTypes.ITEM_STACK,
                new ItemStack(ForgeRegistries.ITEMS.getValue(BehemothMoon.id(egg))))));
    }

    /** (For the tests: what U shows on an ember, then one tab further each time.) */
    public static String montrerBraises(boolean suivant) {
        var rt = (mezz.jei.api.runtime.IJeiRuntime) runtime;
        if (!suivant) {
            rt.getRecipesGui().show(java.util.List.of(rt.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.INPUT, mezz.jei.api.constants.VanillaTypes.ITEM_STACK,
                    new ItemStack(dev.behemothmoon.vesh.VeshRegistre.BRAISE.get()))));
            return "";
        }
        try { // (JEI gives no way to turn its tabs from outside: by its own logic, whatever its version)
            Object gui = rt.getRecipesGui();
            for (var f : gui.getClass().getDeclaredFields()) {
                if (f.getName().equals("logic")) {
                    f.setAccessible(true);
                    Object l = f.get(gui);
                    var m = l.getClass().getMethod("nextRecipeCategory");
                    m.setAccessible(true);
                    m.invoke(l);
                    var c = l.getClass().getMethod("getSelectedRecipeCategory");
                    c.setAccessible(true);
                    return ((mezz.jei.api.recipe.category.IRecipeCategory<?>) c.invoke(l)).getTitle().getString();
                }
            }
        } catch (ReflectiveOperationException e) {
            return e.toString();
        }
        return "?";
    }

    /** (For the tests: the tab "Step by step", from its first page, then one page further each time.) */
    public static String montrerPas(boolean suivante) {
        var rt = (mezz.jei.api.runtime.IJeiRuntime) runtime;
        if (!suivante) {
            rt.getRecipesGui().showTypes(java.util.List.of(PasAPas.TYPE));
            return "";
        }
        try {
            Object gui = rt.getRecipesGui();
            var f = gui.getClass().getDeclaredField("logic");
            f.setAccessible(true);
            Object l = f.get(gui);
            for (Class<?> c = l.getClass(); c != null; c = c.getSuperclass()) {
                for (var m : c.getDeclaredMethods()) {
                    if (m.getName().equals("nextPage") && m.getParameterCount() == 0) {
                        m.setAccessible(true);
                        m.invoke(l);
                        return "next";
                    }
                }
            }
            return "no nextPage in " + l.getClass();
        } catch (ReflectiveOperationException e) {
            return e.toString();
        }
    }

    /** How many information pages JEI has for an item (its uses, U). */
    public static int infoPages(ItemStack stack) {
        try {
            Object manager = Class.forName("mezz.jei.api.runtime.IJeiRuntime").getMethod("getRecipeManager").invoke(runtime);
            Object type = Class.forName("mezz.jei.api.constants.RecipeTypes").getField("INFORMATION").get(null);
            Object lookup = Class.forName("mezz.jei.api.recipe.IRecipeManager").getMethod("createRecipeLookup", Class.forName("mezz.jei.api.recipe.RecipeType"))
                    .invoke(manager, type);
            Class<?> lk = Class.forName("mezz.jei.api.recipe.IRecipeLookup");
            lookup = lk.getMethod("limitFocus", java.util.Collection.class).invoke(lookup, java.util.List.of(focus(stack)));
            return (int) ((java.util.stream.Stream<?>) lk.getMethod("get").invoke(lookup)).count();
        } catch (Throwable t) {
            BehothLog.warn("JEI lookup failed: " + t);
            return -1;
        }
    }

    private static final class BehothLog {
        static void warn(String s) {
            BehemothMoon.LOGGER.warn("[Behemoon] " + s);
        }
    }
}
