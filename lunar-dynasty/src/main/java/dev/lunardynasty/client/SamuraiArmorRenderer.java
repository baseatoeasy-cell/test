package dev.lunardynasty.client;

import dev.lunardynasty.LunarDynasty;
import dev.lunardynasty.item.SamuraiTheme;
import java.util.UUID;
import mod.azure.azurelib.render.armor.AzArmorRenderer;
import mod.azure.azurelib.render.armor.AzArmorRendererConfig;
import mod.azure.azurelib.render.layer.AzAutoGlowingLayer;
import net.minecraft.world.item.ItemStack;

/**
 * One renderer per set: geo/armor/[theme]_samurai_armor.geo.json + textures/armor/[theme]_samurai_armor.png.
 * The "_glowmask" texture next to it is drawn full-bright (crystals, eyes, moon crests).
 * The Behemoth set glows at about 65% and at full strength under the Behemoth Moon.
 */
public class SamuraiArmorRenderer extends AzArmorRenderer {
    private static final int FULL = 0xFFFFFFFF;
    private static final int DIMMED = 0xFFA6A6A6;

    public SamuraiArmorRenderer(SamuraiTheme theme) {
        super(AzArmorRendererConfig.builder(
                        LunarDynasty.id("geo/armor/" + theme.id() + "_samurai_armor.geo.json"),
                        LunarDynasty.id("textures/armor/" + theme.id() + "_samurai_armor.png"))
                .addRenderLayer(new AzAutoGlowingLayer<UUID, ItemStack>(
                        ctx -> theme == SamuraiTheme.BEHEMOTH && !ClientAccess.behemothMoonHere() ? DIMMED : FULL))
                .build());
    }
}
