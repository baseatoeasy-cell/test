package dev.sentinelles.client;

import dev.sentinelles.Sentinelles;
import dev.sentinelles.registry.ModBlocks;
import dev.sentinelles.registry.ModEntities;
import dev.sentinelles.registry.ModMenus;
import dev.sentinelles.turret.TurretType;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Sentinelles.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(ModMenus.TURRET.get(), TurretScreen::new));
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlocks.TURRET_ENTITY.get(), TurretRenderer::new);
        event.registerEntityRenderer(ModEntities.MORTAR_SHELL.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.BALLISTA_BOLT.get(), BallistaBoltRenderer::new);
    }

    /** The heads are separate models (models/block/*_head.json), drawn rotated by the block entity renderer. */
    @SubscribeEvent
    public static void onRegisterModels(ModelEvent.RegisterAdditional event) {
        for (TurretType type : TurretType.values()) {
            event.register(TurretRenderer.headModel(type));
        }
        BehemoonTurrets.PARTS.forEach(event::register);
    }
}
