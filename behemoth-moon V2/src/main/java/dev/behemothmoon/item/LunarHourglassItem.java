package dev.behemothmoon.item;

import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.world.LunarReport;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Held in a hand: shows above the hotbar how long the current moon / Happy Day still lasts.
 * Right-click: the same in the chat, plus the next special moon.
 */
public class LunarHourglassItem extends Item {

    public LunarHourglassItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            // The moons happen in the Overworld: the hourglass follows the Overworld from anywhere.
            ServerLevel overworld = serverPlayer.server.overworld();
            serverPlayer.sendSystemMessage(Component.translatable("item.behemothmoon.lunar_hourglass").withStyle(ChatFormatting.DARK_PURPLE)
                    .append(Component.literal(": ").withStyle(ChatFormatting.DARK_PURPLE))
                    .append(LunarReport.status(overworld)));
            serverPlayer.sendSystemMessage(LunarReport.nextLine(overworld));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.8F);
            player.getCooldowns().addCooldown(this, 20);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) {
            return;
        }
        if (level.getGameTime() % 20 != 0 || !BMConfig.getB(BMConfig.HOURGLASS_ACTIONBAR)) {
            return;
        }
        boolean inHand = selected || player.getOffhandItem() == stack;
        if (inHand) {
            player.displayClientMessage(LunarReport.status(player.server.overworld()), true);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.behemothmoon.lunar_hourglass.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.behemothmoon.lunar_hourglass.use").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
