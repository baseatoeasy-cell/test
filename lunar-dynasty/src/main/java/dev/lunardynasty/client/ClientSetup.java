package dev.lunardynasty.client;

import dev.lunardynasty.LunarDynasty;
import dev.lunardynasty.item.SamuraiTheme;
import dev.lunardynasty.item.WeaponKind;
import dev.lunardynasty.registry.ModItems;
import mod.azure.azurelib.render.item.AzItemRendererRegistry;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = LunarDynasty.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {
    }

    /** Weapons in the hand: AzureLib 3D models. (The armor uses classic models, see SamuraiArmorModels.) */
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        for (SamuraiTheme theme : SamuraiTheme.values()) {
            for (WeaponKind kind : WeaponKind.values()) {
                String name = theme.id() + "_" + kind.id();
                AzItemRendererRegistry.register(() -> new SamuraiWeaponRenderer(name), ModItems.WEAPONS.get(theme).get(kind).get());
            }
        }
    }

    /** Glow of the armor's crystals and eyes, on players and armor stands. */
    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new SamuraiGlowLayer<>(renderer));
            }
        }
        ArmorStandRenderer stand = event.getRenderer(EntityType.ARMOR_STAND);
        if (stand != null) {
            stand.addLayer(new SamuraiGlowLayer<>(stand));
        }
    }
}
