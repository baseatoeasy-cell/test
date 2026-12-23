package dev.behemothmoon.val;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** v2.32.0 - the Sélénien egg's colours (jade and ivory, on the game's spawn egg). */
@Mod.EventBusSubscriber(modid = "behemothmoon", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ValClient {

    @SubscribeEvent
    public static void colors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> tint == 0 ? 0xFF2E9C8E : 0xFFF2E6C8, ValCitizens.EGG.get());
        event.register((stack, tint) -> tint == 0 ? 0xFF4A2A78 : 0xFFE9B765, dev.behemothmoon.croissant.Escales.OEUF.get());
    }

    private ValClient() {
    }
}
