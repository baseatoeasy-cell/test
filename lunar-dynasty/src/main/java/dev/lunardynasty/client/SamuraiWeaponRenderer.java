package dev.lunardynasty.client;

import dev.lunardynasty.LunarDynasty;
import java.util.UUID;
import mod.azure.azurelib.render.item.AzItemRenderer;
import mod.azure.azurelib.render.item.AzItemRendererConfig;
import mod.azure.azurelib.render.layer.AzAutoGlowingLayer;
import net.minecraft.world.item.ItemStack;

/** geo/item/[name].geo.json + textures/item/weapon/[name].png (+ "_glowmask"). */
public class SamuraiWeaponRenderer extends AzItemRenderer {
    public SamuraiWeaponRenderer(String name) {
        super(AzItemRendererConfig.builder(
                        LunarDynasty.id("geo/item/" + name + ".geo.json"),
                        LunarDynasty.id("textures/item/weapon/" + name + ".png"))
                .addRenderLayer(new AzAutoGlowingLayer<UUID, ItemStack>())
                .build());
    }
}
