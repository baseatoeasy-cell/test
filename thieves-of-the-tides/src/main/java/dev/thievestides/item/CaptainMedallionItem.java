package dev.thievestides.item;

import dev.thievestides.ThievesTides;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Dropped by a pirate captain. Give it to the Navy (officer or Navy frigate) for a reward. */
public class CaptainMedallionItem extends Item {
    public CaptainMedallionItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(String name, long bountyId) {
        ItemStack stack = new ItemStack(ThievesTides.MEDALLION.get());
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString("CaptainName", name);
        if (bountyId != 0) {
            tag.putBoolean("Bounty", true);
            tag.putLong("BountyId", bountyId);
        }
        return stack;
    }

    public static String captainName(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains("CaptainName") ? tag.getString("CaptainName") : "?";
    }

    public static boolean isBounty(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getBoolean("Bounty");
    }

    public static long bountyId(ItemStack stack) {
        return stack.getTag() != null ? stack.getTag().getLong("BountyId") : 0L;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isBounty(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.thieves_tides.captain_medallion.owner", captainName(stack)).withStyle(ChatFormatting.GOLD));
        if (isBounty(stack)) tooltip.add(Component.translatable("item.thieves_tides.captain_medallion.bounty").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("item.thieves_tides.captain_medallion.hint").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
