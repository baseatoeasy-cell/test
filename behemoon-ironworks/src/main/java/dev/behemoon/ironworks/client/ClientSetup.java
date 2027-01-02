package dev.behemoon.ironworks.client;

import dev.behemoon.ironworks.Ironworks;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;

@Mod.EventBusSubscriber(modid = Ironworks.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(Ironworks.FURNACE_MENU.get(), FurnaceScreen::new);
            MenuScreens.register(Ironworks.REMOTE_MENU.get(), RemoteChestScreen::new);
        });
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        TierChestRenderer.registerLayers(event);
    }

    /** After Sophisticated Storage (this mod loads after it): its chests go on being drawn by its own code. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlocks.CHEST_BLOCK_ENTITY_TYPE.get(), TierChestRenderer::new);
    }
}
