package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.behemothmoon.entity.TarantulaWeb;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** v2.28.0 - the web a Tarantula throws: a small web, facing the eye, turning as it flies and opening out. */
public class TarantulaWebRenderer extends EntityRenderer<TarantulaWeb> {

    private static final ResourceLocation TEXTURE = new ResourceLocation("behemothmoon", "textures/entity/toile_de_tarantule.png");

    public TarantulaWebRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(TarantulaWeb web, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        poseStack.pushPose();
        float age = web.tickCount + partialTick;
        float size = 0.35F + Math.min(1.0F, age / 8.0F) * 0.55F;
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
        poseStack.mulPose(Axis.ZP.rotationDegrees(age * 18.0F));
        poseStack.scale(size, size, size);
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        Matrix4f m = poseStack.last().pose();
        Matrix3f n = poseStack.last().normal();
        vertex(vc, m, n, light, -0.5F, -0.5F, 0, 1);
        vertex(vc, m, n, light, 0.5F, -0.5F, 1, 1);
        vertex(vc, m, n, light, 0.5F, 0.5F, 1, 0);
        vertex(vc, m, n, light, -0.5F, 0.5F, 0, 0);
        poseStack.popPose();
        super.render(web, yaw, partialTick, poseStack, buffers, light);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, float x, float y, float u, float v) {
        vc.vertex(m, x, y, 0.0F).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(n, 0.0F, 1.0F, 0.0F).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(TarantulaWeb web) {
        return TEXTURE;
    }
}
