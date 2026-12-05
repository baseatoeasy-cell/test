package dev.thievestides.client;

import dev.thievestides.ThievesTides;
import dev.thievestides.ship.ShipClass;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        CannonClient.hookEpicFight();
        AutoShot.init();
        event.enqueueWork(() -> {
            // One coin, a few coins or a pile, depending on the size of the stack.
            ItemProperties.register(ThievesTides.DOUBLOON.get(), ThievesTides.id("count"), (stack, level, entity, seed) -> stack.getCount() / 64.0F);
            // a player drinking rum tips the bottle up to his mouth (model rum_drinking, solved for Epic Fight's drinking pose)
            ItemProperties.register(ThievesTides.RUM.get(), ThievesTides.id("drinking"), (stack, level, entity, seed) ->
                    entity instanceof net.minecraft.world.entity.player.Player && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
            // under Epic Fight a player aiming the pistol holds it in the crossbow aim: the hand turns, so the pistol switches
            // to a display solved for that pose (model flintlock_pistol_aiming)
            boolean epicFight = net.minecraftforge.fml.ModList.get().isLoaded("epicfight");
            ItemProperties.register(ThievesTides.FLINTLOCK.get(), ThievesTides.id("aiming"), (stack, level, entity, seed) ->
                    epicFight && entity instanceof net.minecraft.world.entity.player.Player && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
            BlockEntityRenderers.register(ThievesTides.CANNON_BE.get(), CannonRenderer::new);
        });
    }

    @SubscribeEvent
    public static void models(ModelEvent.RegisterAdditional event) {
        event.register(CannonRenderer.CARRIAGE);
        event.register(CannonRenderer.BARREL);
        event.register(ShipRenderer.WHEEL_STAND);
        event.register(ShipRenderer.WHEEL);
        event.register(ShipRenderer.LORD_WHEEL_STAND);
        event.register(ShipRenderer.LORD_WHEEL);
        event.register(ShipRenderer.LORD_WHEEL_HEAD);
    }

    @SubscribeEvent
    public static void reload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> ShipRenderer.clearCache());
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SeafarerRenderer.layer("pirate"), SeafarerMeshes::pirate);
        event.registerLayerDefinition(SeafarerRenderer.layer("pirate_gunner"), SeafarerMeshes::pirate_gunner);
        event.registerLayerDefinition(SeafarerRenderer.layer("pirate_captain"), SeafarerMeshes::pirate_captain);
        event.registerLayerDefinition(SeafarerRenderer.layer("grand_corsair"), SeafarerMeshes::grand_corsair);
        event.registerLayerDefinition(SeafarerRenderer.layer("marine"), SeafarerMeshes::marine);
        event.registerLayerDefinition(SeafarerRenderer.layer("navy_officer"), SeafarerMeshes::navy_officer);
        event.registerLayerDefinition(SeafarerRenderer.layer("navy_commander"), SeafarerMeshes::navy_commander);
        event.registerLayerDefinition(SeafarerRenderer.layer("navy_warden"), SeafarerMeshes::navy_warden);
        event.registerLayerDefinition(SeafarerRenderer.layer("merchant"), SeafarerMeshes::merchant);
        event.registerLayerDefinition(SeafarerRenderer.layer("copix"), SeafarerMeshes::copix);
        event.registerLayerDefinition(ArtistRenderer.LAYER, ArtistMeshes::artist);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ThievesTides.PIRATE.get(), ctx -> new SeafarerRenderer<>(ctx, "pirate", SeafarerMeshes.PIRATE_FLAGS, 1.0F));
        event.registerEntityRenderer(ThievesTides.PIRATE_GUNNER.get(), ctx -> new SeafarerRenderer<>(ctx, "pirate_gunner", SeafarerMeshes.PIRATE_GUNNER_FLAGS, 1.0F));
        event.registerEntityRenderer(ThievesTides.PIRATE_CAPTAIN.get(), ctx -> new SeafarerRenderer<>(ctx, "pirate_captain", SeafarerMeshes.PIRATE_CAPTAIN_FLAGS, 1.12F));
        event.registerEntityRenderer(ThievesTides.GRAND_CORSAIR.get(), ctx -> new SeafarerRenderer<>(ctx, "grand_corsair", SeafarerMeshes.GRAND_CORSAIR_FLAGS, 1.34F));
        event.registerEntityRenderer(ThievesTides.MARINE.get(), ctx -> new SeafarerRenderer<>(ctx, "marine", SeafarerMeshes.MARINE_FLAGS, 1.0F));
        event.registerEntityRenderer(ThievesTides.NAVY_SWORDSMAN.get(), ctx -> new SeafarerRenderer<>(ctx, "marine", SeafarerMeshes.MARINE_FLAGS, 1.0F));
        event.registerEntityRenderer(ThievesTides.NAVY_OFFICER.get(), ctx -> new SeafarerRenderer<>(ctx, "navy_officer", SeafarerMeshes.NAVY_OFFICER_FLAGS, 1.08F));
        event.registerEntityRenderer(ThievesTides.NAVY_COMMANDER.get(), ctx -> new SeafarerRenderer<>(ctx, "navy_commander", SeafarerMeshes.NAVY_COMMANDER_FLAGS, 1.22F));
        event.registerEntityRenderer(ThievesTides.NAVY_WARDEN.get(), ctx -> new SeafarerRenderer<>(ctx, "navy_warden", SeafarerMeshes.NAVY_WARDEN_FLAGS, 1.0F));
        event.registerEntityRenderer(ThievesTides.MERCHANT.get(), ctx -> new SeafarerRenderer<>(ctx, "merchant", SeafarerMeshes.MERCHANT_FLAGS, 1.0F));
        event.registerEntityRenderer(ThievesTides.COPIX.get(), ctx -> new SeafarerRenderer<>(ctx, "copix", SeafarerMeshes.COPIX_FLAGS, 1.54F));
        event.registerEntityRenderer(ThievesTides.SEAT.get(), NoopRenderer::new);
        event.registerEntityRenderer(ThievesTides.CABARET_ARTIST.get(), ArtistRenderer::new);
        event.registerEntityRenderer(ThievesTides.SEA_LORD.get(), SeaLordRenderer::new);
        event.registerEntityRenderer(ThievesTides.WATER_BLADE.get(), WaterBladeRenderer::new);
        event.registerEntityRenderer(ThievesTides.ADMIRAL.get(), AdmiralRenderer::new);
        event.registerEntityRenderer(ThievesTides.ADMIRAL_FIRE.get(), AdmiralFireRenderer::new);
        event.registerEntityRenderer(ThievesTides.THROWN_KEG.get(), ThrownKegRenderer::new);
        event.registerEntityRenderer(ThievesTides.TORTUGA_TRADER.get(), ctx -> new SeafarerRenderer<>(ctx, "pirate", SeafarerMeshes.PIRATE_FLAGS, 1.0F));
        for (ShipClass cls : ShipClass.values()) event.registerEntityRenderer(ThievesTides.ship(cls), ShipRenderer::new);
        event.registerEntityRenderer(ThievesTides.CANNONBALL.get(), ctx -> new ThrownItemRenderer<>(ctx, 1.5F, false));
        event.registerEntityRenderer(ThievesTides.MUSKET_BALL.get(), NoopRenderer::new);
    }
}
