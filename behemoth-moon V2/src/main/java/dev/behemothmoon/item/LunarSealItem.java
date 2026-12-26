package dev.behemothmoon.item;

import dev.behemothmoon.advancement.ModTriggers;

import dev.behemothmoon.compat.ECBridge;
import dev.behemothmoon.registry.ModSounds;
import dev.behemothmoon.world.MoonScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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

/**
 * A Lunar Seal: broken during the day, it calls its moon for the coming night. Single use.
 * The moon that was planned for that night is pushed back one night, nothing is lost.
 */
public class LunarSealItem extends Item {

    private final ResourceLocation moon;
    private final boolean foil;

    public LunarSealItem(Properties properties, ResourceLocation moon, boolean foil) {
        super(properties);
        this.moon = moon;
        this.foil = foil;
    }

    public ResourceLocation moon() {
        return moon;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return foil || super.isFoil(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.consume(stack);
        }
        ServerLevel overworld = serverPlayer.server.overworld();
        boolean vesh = moon.equals(dev.behemothmoon.vesh.LuneVesh.ID);
        if (vesh && !dev.behemothmoon.vesh.LuneVesh.vainqueur(serverPlayer) && !player.getAbilities().instabuild) {
            serverPlayer.displayClientMessage(Component.translatable("behemothmoon.seal.fail.vesh").withStyle(s -> s.withColor(0xE0355F)), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 1.0F, 0.5F);
            return InteractionResultHolder.fail(stack);
        }
        MoonScheduler.SummonResult result = MoonScheduler.summon(overworld, moon);
        if (result != MoonScheduler.SummonResult.OK) {
            String key = switch (result) {
                case NIGHT -> "behemothmoon.seal.fail.night";
                case ALREADY_SUMMONED -> "behemothmoon.seal.fail.already";
                case SAME_MOON -> "behemothmoon.seal.fail.same";
                default -> "behemothmoon.seal.fail.unavailable";
            };
            serverPlayer.displayClientMessage(Component.translatable(key, ECBridge.eventName(overworld, moon)).withStyle(ChatFormatting.GRAY), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 1.0F, 0.6F);
            return InteractionResultHolder.fail(stack);
        }

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        serverPlayer.server.getPlayerList().broadcastSystemMessage(
                Component.translatable("behemothmoon.seal.broken", player.getDisplayName(), ECBridge.eventName(overworld, moon))
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC), false);
        boolean behemoth = moon.getNamespace().equals("behemothmoon");
        ModTriggers.award(serverPlayer, vesh ? "seal_vesh" : behemoth ? "seal_behemoth" : "seal_used");
        if (behemoth) {
            ModTriggers.award(serverPlayer, "seal_used");
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                behemoth ? ModSounds.BEHEMOTH_RISE.get() : SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, behemoth ? 0.6F : 1.0F, behemoth ? 1.3F : 0.7F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(behemoth ? ParticleTypes.DRAGON_BREATH : ParticleTypes.END_ROD,
                    player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.6, 0.8, 0.6, 0.05);
            serverLevel.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.5, player.getZ(), 60, 0.8, 0.8, 0.8, 0.5);
        }
        player.getCooldowns().addCooldown(this, 40);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("behemothmoon.seal.tooltip.calls",
                Component.translatable("behemothmoon.moon." + moon.getNamespace() + "." + moon.getPath())).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("behemothmoon.seal.tooltip.use").withStyle(ChatFormatting.DARK_PURPLE));
        if (moon.equals(dev.behemothmoon.vesh.LuneVesh.ID)) {
            tooltip.add(Component.translatable("behemothmoon.seal.tooltip.vesh").withStyle(ChatFormatting.DARK_RED));
        }
        tooltip.add(Component.translatable("behemothmoon.seal.tooltip.shift").withStyle(ChatFormatting.DARK_GRAY));
    }
}
