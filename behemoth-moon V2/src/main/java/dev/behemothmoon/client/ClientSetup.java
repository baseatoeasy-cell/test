package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.registry.ModBlocks;
import dev.behemothmoon.registry.ModEffects;
import dev.behemothmoon.registry.ModEntities;
import dev.behemothmoon.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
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
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // The falling star: glowing star + halo. The Meteor Beacon: its violet beam.
        event.registerEntityRenderer(ModEntities.METEOR.get(), FallingStarRenderer::new);
        event.registerBlockEntityRenderer(ModBlocks.METEOR_BEACON_ENTITY.get(), MeteorBeaconRenderer::new);
        event.registerEntityRenderer(ModEntities.BEHEMOTH_RAVAGER.get(), BehemothRavagerRenderer::new);
        event.registerEntityRenderer(ModEntities.BEHEMOTH_STALKER.get(), BehemothStalkerRenderer::new);
        event.registerEntityRenderer(ModEntities.BEHEMOTH_RAVAGER_MINION.get(), BehemothRavagerMinionRenderer::new);
        event.registerEntityRenderer(ModEntities.MOON_MERCHANT.get(), MoonMerchantRenderer::new);
        event.registerEntityRenderer(ModEntities.BEHEMOTH_BURROWER.get(), BehemothBurrowerRenderer::new);
        event.registerEntityRenderer(ModEntities.BEHEMOTH_DEEP_BURROWER.get(), BehemothDeepBurrowerRenderer::new);
        event.registerEntityRenderer(ModEntities.BEHEMOTH_BURROWER_FRAGMENT.get(), BehemothBurrowerFragmentRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(dev.behemothmoon.client.model.BehemothRavagerModel.LAYER,
                dev.behemothmoon.client.model.BehemothRavagerModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.BehemothStalkerModel.LAYER,
                dev.behemothmoon.client.model.BehemothStalkerModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.BehemothRavagerMinionModel.LAYER,
                dev.behemothmoon.client.model.BehemothRavagerMinionModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.MoonMerchantModel.LAYER,
                dev.behemothmoon.client.model.MoonMerchantModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.BehemothBurrowerModel.LAYER,
                dev.behemothmoon.client.model.BehemothBurrowerModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.BehemothDeepBurrowerModel.LAYER,
                dev.behemothmoon.client.model.BehemothDeepBurrowerModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.SkyWatcherDawnModel.LAYER,
                dev.behemothmoon.client.model.SkyWatcherDawnModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.SkyWatcherDuskModel.LAYER,
                dev.behemothmoon.client.model.SkyWatcherDuskModel::createBodyLayer);
        event.registerLayerDefinition(dev.behemothmoon.client.model.BehemothBurrowerFragmentModel.LAYER,
                dev.behemothmoon.client.model.BehemothBurrowerFragmentModel::createBodyLayer);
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
