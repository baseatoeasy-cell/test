package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.behemothmoon.block.SelenianAltarBlockEntity;
import dev.behemothmoon.entity.SelenianBeam;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** The turquoise beam the visitors go back to Behemoon in: the altar's beam, opening and closing. */
public class SelenianBeamRenderer extends EntityRenderer<SelenianBeam> {

    public SelenianBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SelenianBeam beam, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float s = beam.strength(partialTick);
        if (s <= 0.0F) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(-0.5, 0.0, -0.5); // renderBeaconBeam centres the beam on (0.5, 0.5)
        BeaconRenderer.renderBeaconBeam(poseStack, buffers, BeaconRenderer.BEAM_LOCATION, partialTick, 1.0F, beam.level().getGameTime(),
                0, 1024, SelenianAltarBlockEntity.BEAM_COLOR, 0.32F * s, 0.45F * s);
        poseStack.popPose();
    }

    @Override
    public boolean shouldRender(SelenianBeam beam, Frustum frustum, double x, double y, double z) {
        return beam.shouldRenderAtSqrDistance(beam.distanceToSqr(x, beam.getY(), z));
    }

    @Override
    public ResourceLocation getTextureLocation(SelenianBeam beam) {
        return BeaconRenderer.BEAM_LOCATION;
    }
}
