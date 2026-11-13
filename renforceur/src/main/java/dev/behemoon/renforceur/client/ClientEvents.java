package dev.behemoon.renforceur.client;

import dev.behemoon.renforceur.Reinforcement;
import dev.behemoon.renforceur.Renforceur;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class ClientEvents {
    private ClientEvents() {}

    @Mod.EventBusSubscriber(modid = Renforceur.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> MenuScreens.register(Renforceur.MENU.get(), ReinforcerScreen::new));
        }

        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(Renforceur.REINFORCER_BE.get(), ReinforcerRenderer::new);
        }

        @SubscribeEvent
        public static void models(ModelEvent.RegisterAdditional event) {
            event.register(ReinforcerRenderer.CORE_MODEL);
        }
    }

    @Mod.EventBusSubscriber(modid = Renforceur.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void tooltip(ItemTooltipEvent event) {
            if (!Reinforcement.isReinforced(event.getItemStack())) return;
            var lines = event.getToolTip();
            lines.add(Math.min(1, lines.size()), Component.translatable("tooltip.renforceur.reinforced").withStyle(ChatFormatting.GOLD));
        }
    }
}
