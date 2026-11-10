package dev.linkedcrafting.block;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class LinkedCraftingTableItem extends BlockItem {

    public LinkedCraftingTableItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.linkedcrafting.linked_crafting_table.1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.linkedcrafting.linked_crafting_table.2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
