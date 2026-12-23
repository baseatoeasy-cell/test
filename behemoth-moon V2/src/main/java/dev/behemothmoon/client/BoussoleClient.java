package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.boussole.Boussole;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** The needle of the son's compass: the game's own, turned to his father. */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BoussoleClient {

    private BoussoleClient() {
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> ItemProperties.register(Boussole.OBJET.get(), new ResourceLocation("angle"), new CompassItemPropertyFunction((level, stack, entity) -> Boussole.cible(stack))));
    }
}
