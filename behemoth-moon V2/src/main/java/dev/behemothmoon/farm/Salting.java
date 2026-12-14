package dev.behemothmoon.farm;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * v2.28.0 - the scarlet salt's use (Alexandre: give it a real use): what the fumoir smokes with salt in its salt slot
 * comes out salted (one salt seasons four pieces): eaten, it feeds 2 more points and 2 more of saturation, and its own
 * effect lasts half as long again.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Salting {

    private Salting() {
    }

    @SubscribeEvent
    public static void onEaten(LivingEntityUseItemEvent.Finish event) {
        ItemStack s = event.getItem();
        if (!(event.getEntity() instanceof Player p) || p.level().isClientSide || !Fumoir.isSalted(s) || !s.isEdible()) {
            return;
        }
        p.getFoodData().eat(2, 0.5F);
        FoodProperties food = s.getFoodProperties(p);
        if (food != null) {
            for (var pair : food.getEffects()) {
                MobEffectInstance e = pair.getFirst();
                MobEffectInstance now = p.getEffect(e.getEffect());
                if (now != null) {
                    p.addEffect(new MobEffectInstance(e.getEffect(), now.getDuration() + e.getDuration() / 2, now.getAmplifier(), now.isAmbient(), now.isVisible(), now.showIcon()));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (Fumoir.isSalted(event.getItemStack())) {
            event.getToolTip().add(1, Component.translatable("behemothmoon.sale").withStyle(ChatFormatting.GOLD));
        }
    }
}
