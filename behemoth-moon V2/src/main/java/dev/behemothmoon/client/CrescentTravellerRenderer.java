package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.CrescentTravellerModel;
import dev.behemothmoon.entity.CrescentTraveller;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** A Crescent traveller explorer: the stars of his mantle, his eyes, his lantern and the edge of his sabre glow. */
public class CrescentTravellerRenderer extends MobRenderer<CrescentTraveller, CrescentTravellerModel> {


    public CrescentTravellerRenderer(EntityRendererProvider.Context context) {
        super(context, new CrescentTravellerModel(context.bakeLayer(CrescentTravellerModel.LAYER)), 0.45F);
        addLayer(new Glow(this));
    }

    @Override
    public ResourceLocation getTextureLocation(CrescentTraveller entity) {
        return CrescentSkinTextures.texture(entity.skin());
    }

    private static final class Glow extends RenderLayer<CrescentTraveller, CrescentTravellerModel> {
        Glow(RenderLayerParent<CrescentTraveller, CrescentTravellerModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, CrescentTraveller entity, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) {
                return;
            }
            VertexConsumer consumer = buffers.getBuffer(RenderType.eyes(CrescentSkinTextures.glow(entity.skin())));
            getParentModel().renderToBuffer(pose, consumer, 0xF000F0, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
