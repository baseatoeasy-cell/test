package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.food.FoodProperties;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** v2.21.1 - the effects a food of Behemoon gives, under its name (as a potion shows them). */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class FoodTooltips {

    private FoodTooltips() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        var key = ForgeRegistries.ITEMS.getKey(event.getItemStack().getItem());
        if (key == null || !key.getNamespace().equals(BehemothMoon.MOD_ID)) {
            return;
        }
        FoodProperties food = event.getItemStack().getFoodProperties(event.getEntity());
        if (food == null || food.getEffects().isEmpty()) {
            return;
        }
        event.getToolTip().add(Component.translatable("behemothmoon.food.when_eaten").withStyle(ChatFormatting.GRAY));
        for (var pair : food.getEffects()) {
            MobEffectInstance e = pair.getFirst();
            if (e == null) {
                continue;
            }
            Component name = e.getAmplifier() > 0
                    ? Component.translatable("potion.withAmplifier", Component.translatable(e.getDescriptionId()),
                    Component.translatable("potion.potency." + e.getAmplifier()))
                    : Component.translatable(e.getDescriptionId());
            event.getToolTip().add(Component.translatable("potion.withDuration", name, MobEffectUtil.formatDuration(e, 1.0F))
                    .withStyle(e.getEffect().getCategory().getTooltipFormatting()));
        }
    }
}
