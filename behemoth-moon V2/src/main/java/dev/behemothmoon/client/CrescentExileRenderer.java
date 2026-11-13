package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.CrescentExileModel;
import dev.behemothmoon.entity.CrescentExile;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** A Crescent exile explorer: the stars of his mantle, his eyes, his lantern and the edge of his sabre glow. */
public class CrescentExileRenderer extends MobRenderer<CrescentExile, CrescentExileModel> {

    private static final ResourceLocation TEXTURE = BehemothMoon.id("textures/entity/crescent_exile.png");
    private static final ResourceLocation GLOW = BehemothMoon.id("textures/entity/crescent_exile_glow.png");

    public CrescentExileRenderer(EntityRendererProvider.Context context) {
        super(context, new CrescentExileModel(context.bakeLayer(CrescentExileModel.LAYER)), 0.45F);
        addLayer(new Glow(this));
    }

    @Override
    public ResourceLocation getTextureLocation(CrescentExile entity) {
        return TEXTURE;
    }

    private static final class Glow extends RenderLayer<CrescentExile, CrescentExileModel> {
        Glow(RenderLayerParent<CrescentExile, CrescentExileModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, CrescentExile entity, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) {
                return;
            }
            VertexConsumer consumer = buffers.getBuffer(RenderType.eyes(GLOW));
            getParentModel().renderToBuffer(pose, consumer, 0xF000F0, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
