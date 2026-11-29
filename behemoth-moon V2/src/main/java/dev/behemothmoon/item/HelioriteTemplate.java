package dev.behemothmoon.item;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SmithingTemplateItem;

import java.util.List;

/**
 * The heliorite upgrade smithing template (v2.15.0), built like the game's netherite upgrade: at the smithing table,
 * this template + a piece of selenite, lunar silver or sanguinite + a heliorite = the same piece in heliorite. Its
 * picture is the game's netherite template recoloured at load time (assets/minecraft/atlases/blocks.json, palettes).
 */
public final class HelioriteTemplate {

    private HelioriteTemplate() {
    }

    private static Component text(String key, ChatFormatting style) {
        Component c = Component.translatable("item." + BehemothMoon.MOD_ID + ".smithing_template.heliorite_upgrade." + key);
        return style == null ? c : c.copy().withStyle(style);
    }

    public static Item create() {
        List<ResourceLocation> base = List.of(
                new ResourceLocation("item/empty_armor_slot_helmet"), new ResourceLocation("item/empty_slot_sword"),
                new ResourceLocation("item/empty_armor_slot_chestplate"), new ResourceLocation("item/empty_slot_pickaxe"),
                new ResourceLocation("item/empty_armor_slot_leggings"), new ResourceLocation("item/empty_slot_axe"),
                new ResourceLocation("item/empty_armor_slot_boots"), new ResourceLocation("item/empty_slot_hoe"),
                new ResourceLocation("item/empty_slot_shovel"));
        List<ResourceLocation> addition = List.of(new ResourceLocation("item/empty_slot_amethyst_shard"));
        return new SmithingTemplateItem(text("applies_to", ChatFormatting.BLUE), text("ingredients", ChatFormatting.BLUE),
                text("title", ChatFormatting.GRAY), text("base_slot_description", null), text("additions_slot_description", null), base, addition);
    }
}
