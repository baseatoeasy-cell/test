package dev.behemothmoon.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** The Selenian Heart: given by the Emissary, forged into the Selenian altar that will lead to Behemoon. */
public class SelenianHeartItem extends Item {

    public SelenianHeartItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.behemothmoon.selenian_heart.tooltip").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
    }
}
