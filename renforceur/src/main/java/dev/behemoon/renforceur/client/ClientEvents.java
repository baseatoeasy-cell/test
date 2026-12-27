package dev.behemoon.renforceur.client;

import dev.behemoon.renforceur.Reinforcement;
import dev.behemoon.renforceur.Renforceur;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.List;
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
            List<Component> lines = event.getToolTip();
            // Under the name...
            lines.add(Math.min(1, lines.size()), Component.translatable("tooltip.renforceur.reinforced").withStyle(ChatFormatting.GOLD));
            // ...and inside the stats block, right after the last attribute line ("+12 Attack Damage"...).
            int last = -1;
            for (int i = 0; i < lines.size(); i++) {
                if (isAttributeLine(lines.get(i))) last = i;
            }
            if (last >= 0) {
                lines.add(last + 1, Component.literal(" ").append(Reinforcement.isBehemoth(event.getItemStack())
                                ? Component.translatable("tooltip.renforceur.reinforced_stats_behemoon", (int) Math.round(Reinforcement.factor(event.getItemStack()) * 100 - 100))
                                : Component.translatable("tooltip.renforceur.reinforced_stats"))
                        .withStyle(ChatFormatting.GOLD));
            }
        }

        private static boolean isAttributeLine(Component line) {
            if (line.getContents() instanceof TranslatableContents tc && (tc.getKey().startsWith("attribute.modifier.") || tc.getKey().startsWith("attributeslib.modifier."))) return true;
            for (Component sibling : line.getSiblings()) {
                if (isAttributeLine(sibling)) return true;
            }
            return false;
        }
    }
}
