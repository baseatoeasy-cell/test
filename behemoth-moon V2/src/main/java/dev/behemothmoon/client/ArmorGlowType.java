package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/**
 * v2.15.0: the light of the armours. Vanilla draws armour with a small depth offset towards the camera
 * (VIEW_OFFSET_Z_LAYERING, so it never fights the skin); a plain {@code RenderType.eyes} glow sits exactly on the
 * un-offset surface, so it always lost the depth test against the armour it was meant to light - the glow never
 * showed, with or without Epic Fight. This is the same additive, full-bright glow, with the armour's own offset.
 */
public final class ArmorGlowType extends RenderType {

    private static final Function<ResourceLocation, RenderType> GLOW = Util.memoize(texture -> create(
            "behemothmoon_armor_glow", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_EYES_SHADER)
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(ADDITIVE_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                    .createCompositeState(false)));

    private ArmorGlowType(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling,
                          boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    public static RenderType of(ResourceLocation texture) {
        return GLOW.apply(texture);
    }
}
