package dev.behemoon.ironworks.furnace;

import dev.behemoon.ironworks.IWConfig;
import dev.behemoon.ironworks.Link;
import dev.behemoon.ironworks.Tier;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The furnaces in the hand: how fast, and every power they have. */
public class FurnaceItem extends BlockItem {

    private final Tier tier;

    public FurnaceItem(TierFurnaceBlock block, Item.Properties properties) {
        super(block, properties);
        this.tier = block.tier();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        int ticks = IWConfig.TICKS[tier.ordinal()].get();
        int batch = IWConfig.BATCH[tier.ordinal()].get();
        lines.add(Component.translatable("tooltip.behemoon_ironworks.furnace.speed", batch * 20 / ticks).withStyle(tier.format));
        for (Tier power : Tier.values()) {
            // from the Heliorite on, the better power says it all
            if (tier.has(power) && !(tier == Tier.HELIORITE && (power == Tier.LUNAR_SILVER || power == Tier.SANGUINITE))) {
                lines.add(Component.literal("• ").append(Component.translatable("tooltip.behemoon_ironworks.furnace." + power.id)).withStyle(power == tier ? ChatFormatting.WHITE : ChatFormatting.GRAY));
            }
        }
        CompoundTag tag = getBlockEntityData(stack);
        Link link = tag != null && tag.contains("EnderLink") ? Link.read(tag.getCompound("EnderLink")) : null;
        if (link != null) {
            lines.add(Component.translatable("tooltip.behemoon_ironworks.linked", link.describe()).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}
