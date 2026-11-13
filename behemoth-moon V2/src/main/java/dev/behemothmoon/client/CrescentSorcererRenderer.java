package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.CrescentSorcererModel;
import dev.behemothmoon.entity.CrescentSorcerer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** A Crescent exile sorcerer: his constellations, eyes, staff runes, orb and rune-stones glow. */
public class CrescentSorcererRenderer extends MobRenderer<CrescentSorcerer, CrescentSorcererModel> {

    private static final ResourceLocation TEXTURE = BehemothMoon.id("textures/entity/crescent_sorcerer.png");
    private static final ResourceLocation GLOW = BehemothMoon.id("textures/entity/crescent_sorcerer_glow.png");

    public CrescentSorcererRenderer(EntityRendererProvider.Context context) {
        super(context, new CrescentSorcererModel(context.bakeLayer(CrescentSorcererModel.LAYER)), 0.45F);
        addLayer(new Glow(this));
    }

    @Override
    public ResourceLocation getTextureLocation(CrescentSorcerer entity) {
        return TEXTURE;
    }

    private static final class Glow extends RenderLayer<CrescentSorcerer, CrescentSorcererModel> {
        Glow(RenderLayerParent<CrescentSorcerer, CrescentSorcererModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, CrescentSorcerer entity, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) {
                return;
            }
            VertexConsumer consumer = buffers.getBuffer(RenderType.eyes(GLOW));
            getParentModel().renderToBuffer(pose, consumer, 0xF000F0, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
