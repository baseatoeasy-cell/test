package dev.thievestides.item;

import dev.thievestides.Grudge;
import dev.thievestides.entity.CopixEntity;
import dev.thievestides.entity.GrandCorsairEntity;
import dev.thievestides.entity.PirateEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Handcuffs: on a pirate worn down to a third of his life, he is taken alive. Disarmed, he follows the one who took
 * him; brought near an officer or a commander of the Navy (or the Admiral), he is handed over: the Admiral's order
 * of captures counts him, the Navy pays a little and thinks better of you. Copix and the Grand Corsairs are too
 * strong to be bound.
 */
public class HandcuffsItem extends Item {
    public static final float WEAK = 0.34F;

    public HandcuffsItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof PirateEntity pirate) || pirate.prisoner() || !pirate.isAlive()) return InteractionResult.PASS;
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        if (pirate instanceof CopixEntity || pirate instanceof GrandCorsairEntity) {
            player.displayClientMessage(Component.translatable("message.thieves_tides.handcuffs.too_strong").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        if (pirate.getHealth() > pirate.getMaxHealth() * WEAK) {
            player.displayClientMessage(Component.translatable("message.thieves_tides.handcuffs.too_fresh").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        pirate.capture(player);
        player.level().playSound(null, pirate.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0F, 0.9F);
        player.level().playSound(null, pirate.blockPosition(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.6F, 1.4F);
        player.displayClientMessage(Component.translatable("message.thieves_tides.handcuffs.taken", pirate.getDisplayName()).withStyle(ChatFormatting.AQUA), true);
        if (player instanceof ServerPlayer sp) Grudge.award(sp, "handcuffs");
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("item.thieves_tides.handcuffs.tip").withStyle(ChatFormatting.GRAY));
    }
}
