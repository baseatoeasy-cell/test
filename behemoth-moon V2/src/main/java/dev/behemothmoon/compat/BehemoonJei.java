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

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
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
        } catch (Throwable t) {
            BehemothMoon.LOGGER.warn("[Behemoon] JEI crafting stations failed: {}", t.toString());
        }
    }
}
