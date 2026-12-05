package dev.thievestides.client;

import dev.thievestides.ThievesTides;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Map;

/**
 * (05/12) An enchanted book of ours tells what its enchantment does, under its name (the line
 * enchantment.thieves_tides.&lt;name&gt;.desc). Left to Enchantment Descriptions when it is there (it reads the same lines).
 */
@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class EnchantmentTooltips {
    private static Boolean other;

    private EnchantmentTooltips() {}

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.ENCHANTED_BOOK)) return;
        if (other == null) other = ModList.get().isLoaded("enchdesc");
        if (other) return;
        List<Component> lines = event.getToolTip();
        for (Map.Entry<Enchantment, Integer> en : EnchantmentHelper.getEnchantments(stack).entrySet()) {
            ResourceLocation id = ForgeRegistries.ENCHANTMENTS.getKey(en.getKey());
            if (id == null || !id.getNamespace().equals(ThievesTides.MODID)) continue;
            String name = en.getKey().getFullName(en.getValue()).getString();
            int at = lines.size();
            for (int i = 0; i < lines.size(); i++) {
                if (lines.get(i).getString().equals(name)) {
                    at = i + 1;
                    break;
                }
            }
            lines.add(at, Component.literal(" ").append(Component.translatable(en.getKey().getDescriptionId() + ".desc")).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
