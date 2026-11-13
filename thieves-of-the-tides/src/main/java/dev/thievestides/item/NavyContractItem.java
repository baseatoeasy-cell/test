package dev.thievestides.item;

import dev.thievestides.Contracts;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A contract from the Navy. Keep it on you while you do the job, then hand it back to an officer. */
public class NavyContractItem extends Item {
    public NavyContractItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        Contracts.Type type = Contracts.type(stack);
        if (type == null) return super.getName(stack);
        return Component.translatable("item.thieves_tides.navy_contract.named", Component.translatable("contract.thieves_tides." + type.id));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return Contracts.isComplete(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        Contracts.Type type = Contracts.type(stack);
        if (type == null) return;
        tooltip.add(Component.translatable("contract.thieves_tides." + type.id + ".desc").withStyle(ChatFormatting.GRAY));
        boolean done = Contracts.isComplete(stack);
        tooltip.add(Component.translatable("item.thieves_tides.navy_contract.progress", Math.min(type.goal, Contracts.progress(stack)), type.goal)
                .withStyle(done ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("item.thieves_tides.navy_contract.reward", type.doubloons).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable(done ? "item.thieves_tides.navy_contract.done" : "item.thieves_tides.navy_contract.hint").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
