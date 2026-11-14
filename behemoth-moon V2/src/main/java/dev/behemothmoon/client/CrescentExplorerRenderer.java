package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.CrescentExplorerModel;
import dev.behemothmoon.entity.CrescentExplorer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** A Crescent explorer of the Emissary's escort: the same scouts as the travellers, with their skins (CrescentSkins). */
public class CrescentExplorerRenderer extends MobRenderer<CrescentExplorer, CrescentExplorerModel> {


    public CrescentExplorerRenderer(EntityRendererProvider.Context context) {
        super(context, new CrescentExplorerModel(context.bakeLayer(CrescentExplorerModel.LAYER)), 0.45F);
        addLayer(new Glow(this));
    }

    @Override
    public ResourceLocation getTextureLocation(CrescentExplorer entity) {
        return CrescentSkinTextures.texture(entity.skin());
    }

    private static final class Glow extends RenderLayer<CrescentExplorer, CrescentExplorerModel> {
        Glow(RenderLayerParent<CrescentExplorer, CrescentExplorerModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, CrescentExplorer entity, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) {
                return;
            }
            VertexConsumer consumer = buffers.getBuffer(RenderType.eyes(CrescentSkinTextures.glow(entity.skin())));
            getParentModel().renderToBuffer(pose, consumer, 0xF000F0, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
