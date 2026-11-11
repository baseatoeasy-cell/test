package dev.behemothmoon.item;

import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.world.LunarReport;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** Right-click: opens a book with the moons to come, the past moons and the Happy Days. */
public class LunarAlmanacItem extends Item {

    public LunarAlmanacItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            // The forecast lives in the Overworld: the almanac reads it from anywhere.
            ServerLevel overworld = serverPlayer.server.overworld();
            BMNetwork.openAlmanac(serverPlayer, LunarReport.almanacData(overworld, serverPlayer));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.behemothmoon.lunar_almanac.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.behemothmoon.lunar_almanac.use").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
