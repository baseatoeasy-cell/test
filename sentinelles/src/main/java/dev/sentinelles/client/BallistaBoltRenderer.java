package dev.sentinelles.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.sentinelles.entity.BallistaBolt;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The bolt in flight, and planted where it struck. */
public class BallistaBoltRenderer extends EntityRenderer<BallistaBolt> {

    public BallistaBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BallistaBolt bolt, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, bolt.yRotO, bolt.getYRot())));
        poseStack.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, bolt.xRotO, bolt.getXRot())));
        float shake = bolt.shakeTime - partialTick;
        if (shake > 0) {
            poseStack.mulPose(Axis.XP.rotationDegrees(-Mth.sin(shake * 3) * shake));
        }
        poseStack.scale(0.7F, 0.7F, 0.7F);
        poseStack.translate(-0.5F, -0.5F, -1.2F);
        BehemoonTurrets.part("bolt", poseStack, buffers, light, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(bolt, yaw, partialTick, poseStack, buffers, light);
    }

    @SuppressWarnings("deprecation")
    @Override
    public ResourceLocation getTextureLocation(BallistaBolt bolt) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
