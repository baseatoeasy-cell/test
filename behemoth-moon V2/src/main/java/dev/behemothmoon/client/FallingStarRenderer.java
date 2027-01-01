package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.entity.MeteorEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The falling star: a soft violet halo plus a spinning four-pointed star, both always facing the camera,
 * at full brightness.
 */
public class FallingStarRenderer extends EntityRenderer<MeteorEntity> {

    private static final ResourceLocation STAR = BehemothMoon.id("textures/entity/falling_star.png");
    private static final ResourceLocation HALO = BehemothMoon.id("textures/entity/falling_star_halo.png");
    // Emissive (full bright, no shading), no back-face culling, soft alpha edges.
    private static final RenderType STAR_TYPE = RenderType.entityTranslucentEmissive(STAR);
    private static final RenderType HALO_TYPE = RenderType.entityTranslucentEmissive(HALO);

    public FallingStarRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(MeteorEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partialTick;
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.25F, 0.0F);
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));

        if (entity.verre()) {
            poseStack.scale(4.0F, 4.0F, 4.0F); // v2.49.0 - a star of Behemoon, to be seen from forty blocks away
        }

        // Halo: big, slowly pulsing.
        poseStack.pushPose();
        float pulse = 2.6F + 0.25F * (float) Math.sin(time * 0.35F);
        poseStack.scale(pulse, pulse, pulse);
        quad(buffers.getBuffer(HALO_TYPE), poseStack.last(), 200);
        poseStack.popPose();

        // Star: spinning, with a quick twinkle.
        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(time * 9.0F));
        float twinkle = 1.35F + 0.2F * (float) Math.sin(time * 1.3F);
        poseStack.scale(twinkle, twinkle, twinkle);
        if (entity.verre()) {
            clair(buffers.getBuffer(STAR_TYPE), poseStack.last().pose());
        } else {
            quad(buffers.getBuffer(STAR_TYPE), poseStack.last(), 255);
        }
        poseStack.popPose();

        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    /** (Its light does not turn with it: as big as it is, it would be seen going dark.) */
    private static void clair(VertexConsumer c, Matrix4f m) {
        for (float[] v : new float[][]{{-0.5F, -0.5F, 0, 1}, {0.5F, -0.5F, 1, 1}, {0.5F, 0.5F, 1, 0}, {-0.5F, 0.5F, 0, 0}}) {
            c.vertex(m, v[0], v[1], 0.0F).color(255, 255, 255, 255).uv(v[2], v[3]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0.0F, 1.0F, 0.0F).endVertex();
        }
    }

    private static void quad(VertexConsumer consumer, PoseStack.Pose pose, int alpha) {
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        vertex(consumer, matrix, normal, -0.5F, -0.5F, 0.0F, 1.0F, alpha);
        vertex(consumer, matrix, normal, 0.5F, -0.5F, 1.0F, 1.0F, alpha);
        vertex(consumer, matrix, normal, 0.5F, 0.5F, 1.0F, 0.0F, alpha);
        vertex(consumer, matrix, normal, -0.5F, 0.5F, 0.0F, 0.0F, alpha);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Matrix3f normal, float x, float y, float u, float v, int alpha) {
        consumer.vertex(matrix, x, y, 0.0F)
                .color(255, 255, 255, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, 0.0F, 1.0F, 0.0F)
                .endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(MeteorEntity entity) {
        return STAR;
    }
}
