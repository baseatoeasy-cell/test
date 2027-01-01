package dev.thievestides.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** An item that says what it is for, in a few lines under its name. */
public class TippedItem extends Item {
    private final int lines;

    public TippedItem(Properties properties, int lines) {
        super(properties);
        this.lines = lines;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        for (int i = 1; i <= lines; i++) tips.add(Component.translatable(getDescriptionId() + ".tip" + i).withStyle(ChatFormatting.GRAY));
    }
}
