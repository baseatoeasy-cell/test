package dev.behemoon.ironworks.furnace;

import dev.behemoon.ironworks.Ironworks;
import dev.behemoon.ironworks.Link;
import dev.behemoon.ironworks.Tier;
import ironfurnaces.init.Registration;
import ironfurnaces.items.upgrades.ItemUpgrade;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Turns a placed furnace into the next one: what it holds, its augments, its settings and its link are kept. */
public class FurnaceUpgrade extends ItemUpgrade {

    private final Block from;

    public FurnaceUpgrade(Tier tier, Item.Properties properties) {
        super(properties, before(tier), Ironworks.FURNACES.get(tier).get());
        this.from = before(tier);
    }

    private static Block before(Tier tier) {
        return tier == Tier.ENDERITE ? Registration.NETHERITE_FURNACE.get() : Ironworks.FURNACES.get(Tier.values()[tier.ordinal() - 1]).get();
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        if (!level.getBlockState(context.getClickedPos()).is(from)) {
            return InteractionResult.PASS;
        }
        useOn(context);
        // done: the screen of the furnace must not open on top of it
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Link link = level.getBlockEntity(context.getClickedPos()) instanceof FurnaceEntity furnace ? furnace.getLink() : null;
        InteractionResult result = super.useOn(context);
        if (!level.isClientSide && link != null && level.getBlockEntity(context.getClickedPos()) instanceof FurnaceEntity furnace) {
            furnace.setLink(link);
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.behemoon_ironworks.upgrade", from.getName()).withStyle(ChatFormatting.GRAY));
    }
}
