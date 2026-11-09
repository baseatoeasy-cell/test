package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.registry.ModEffects;
import dev.behemothmoon.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Item looks that react to the sky: the hourglass sand turns violet and flows during the Behemoth Moon,
 * golden during the Happy Day; the almanac's moon emblem glows during the Behemoth Moon.
 * The client knows the state from the marker effects the server puts on the player.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemProperties.register(ModItems.LUNAR_HOURGLASS.get(), BehemothMoon.id("state"), (stack, level, entity, seed) -> {
                LivingEntity holder = entity != null ? entity : Minecraft.getInstance().player;
                if (holder == null) {
                    return 0.0F;
                }
                if (holder.hasEffect(ModEffects.BEHEMOTH_MOON.get())) {
                    return 1.0F;
                }
                return holder.hasEffect(ModEffects.HAPPY_DAY.get()) ? 0.5F : 0.0F;
            });
            ItemProperties.register(ModItems.LUNAR_ALMANAC.get(), BehemothMoon.id("awake"), (stack, level, entity, seed) -> {
                LivingEntity holder = entity != null ? entity : Minecraft.getInstance().player;
                return holder != null && holder.hasEffect(ModEffects.BEHEMOTH_MOON.get()) ? 1.0F : 0.0F;
            });
        });
    }
}
