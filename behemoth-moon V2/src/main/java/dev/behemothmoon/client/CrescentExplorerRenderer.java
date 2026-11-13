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

/** A Crescent explorer: violet (variant 0) or indigo (variant 1) mantle; the stars, the eyes and the lantern glow. */
public class CrescentExplorerRenderer extends MobRenderer<CrescentExplorer, CrescentExplorerModel> {

    private static final ResourceLocation[] TEXTURES = {
            BehemothMoon.id("textures/entity/crescent_explorer.png"),
            BehemothMoon.id("textures/entity/crescent_explorer_b.png")};
    private static final ResourceLocation[] GLOWS = {
            BehemothMoon.id("textures/entity/crescent_explorer_glow.png"),
            BehemothMoon.id("textures/entity/crescent_explorer_b_glow.png")};

    public CrescentExplorerRenderer(EntityRendererProvider.Context context) {
        super(context, new CrescentExplorerModel(context.bakeLayer(CrescentExplorerModel.LAYER)), 0.45F);
        addLayer(new Glow(this));
    }

    @Override
    public ResourceLocation getTextureLocation(CrescentExplorer entity) {
        return TEXTURES[entity.variant() & 1];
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
            VertexConsumer consumer = buffers.getBuffer(RenderType.eyes(GLOWS[entity.variant() & 1]));
            getParentModel().renderToBuffer(pose, consumer, 0xF000F0, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
