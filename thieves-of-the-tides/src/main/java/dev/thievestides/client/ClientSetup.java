package dev.thievestides.client;

import dev.thievestides.ThievesTides;
import dev.thievestides.ship.ShipClass;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void reload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> ShipRenderer.clearCache());
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(PirateRenderer.LAYER, () -> LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 64));
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ThievesTides.PIRATE.get(), ctx -> new PirateRenderer<>(ctx, "pirate", 1.0F));
        event.registerEntityRenderer(ThievesTides.PIRATE_GUNNER.get(), ctx -> new PirateRenderer<>(ctx, "pirate_gunner", 1.0F));
        event.registerEntityRenderer(ThievesTides.PIRATE_CAPTAIN.get(), ctx -> new PirateRenderer<>(ctx, "pirate_captain", 1.12F));
        event.registerEntityRenderer(ThievesTides.CORSAIR.get(), ctx -> new PirateRenderer<>(ctx, "corsair", 1.04F));
        event.registerEntityRenderer(ThievesTides.MARINE.get(), ctx -> new PirateRenderer<>(ctx, "marine", 1.0F));
        event.registerEntityRenderer(ThievesTides.MERCHANT_SAILOR.get(), ctx -> new PirateRenderer<>(ctx, "merchant_sailor", 0.98F));
        event.registerEntityRenderer(ThievesTides.NAVY_OFFICER.get(), ctx -> new PirateRenderer<>(ctx, "navy_officer", 1.05F));
        for (ShipClass cls : ShipClass.values()) event.registerEntityRenderer(ThievesTides.ship(cls), ShipRenderer::new);
        event.registerEntityRenderer(ThievesTides.CANNONBALL.get(), ctx -> new ThrownItemRenderer<>(ctx, 1.5F, false));
        event.registerEntityRenderer(ThievesTides.MUSKET_BALL.get(), NoopRenderer::new);
    }
}
