package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/**
 * v2.38.2 - full-lit things that are really there: the game's emissive kind leaves no trace in the depth, so the water, drawn after it, came
 * over the black sun and the flames of the heritages. This one is the same light, and hides what is behind it.
 */
public final class Lumieres extends RenderType {

    private static final Function<ResourceLocation, RenderType> PLEINE = Util.memoize(texture -> create(
            "behemothmoon_pleine", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_DEPTH_WRITE)
                    .setOverlayState(OVERLAY)
                    .createCompositeState(false)));

    private Lumieres(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    static RenderType pleine(ResourceLocation texture) {
        return PLEINE.apply(texture);
    }
}
