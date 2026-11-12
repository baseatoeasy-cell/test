package dev.lunardynasty.item;

import dev.lunardynasty.LunarDynasty;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.SmithingTemplateItem;

/** Lunar upgrade smithing template: Netherite samurai gear + this template + a Behemoth ingot. */
public final class LunarTemplate {
    private LunarTemplate() {
    }

    private static Component text(String kind, String path, ChatFormatting style) {
        Component c = Component.translatable(Util.makeDescriptionId(kind, LunarDynasty.id(path)));
        return style == null ? c : c.copy().withStyle(style);
    }

    public static SmithingTemplateItem create() {
        return new SmithingTemplateItem(
                text("item", "smithing_template.lunar_upgrade.applies_to", ChatFormatting.BLUE),
                text("item", "smithing_template.lunar_upgrade.ingredients", ChatFormatting.BLUE),
                text("upgrade", "lunar_upgrade", ChatFormatting.GRAY),
                text("item", "smithing_template.lunar_upgrade.base_slot_description", null),
                text("item", "smithing_template.lunar_upgrade.additions_slot_description", null),
                List.of(new ResourceLocation("item/empty_armor_slot_helmet"),
                        new ResourceLocation("item/empty_slot_sword"),
                        new ResourceLocation("item/empty_armor_slot_chestplate"),
                        new ResourceLocation("item/empty_armor_slot_leggings"),
                        new ResourceLocation("item/empty_armor_slot_boots")),
                List.of(new ResourceLocation("item/empty_slot_ingot")));
    }
}
