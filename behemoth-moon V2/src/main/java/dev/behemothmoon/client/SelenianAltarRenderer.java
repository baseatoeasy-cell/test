package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.behemothmoon.block.SelenianAltarBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.Vec3;

/** The turquoise beam of an awakened Selenian altar, rising toward Behemoon. */
public class SelenianAltarRenderer implements BlockEntityRenderer<SelenianAltarBlockEntity> {

    public SelenianAltarRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SelenianAltarBlockEntity altar, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        if (altar.getLevel() == null || !altar.isAwake()) {
            return;
        }
        long time = altar.getLevel().getGameTime();
        BeaconRenderer.renderBeaconBeam(poseStack, buffers, BeaconRenderer.BEAM_LOCATION, partialTick, 1.0F, time,
                1, 1024, SelenianAltarBlockEntity.BEAM_COLOR, 0.25F, 0.32F);
    }

    @Override
    public boolean shouldRenderOffScreen(SelenianAltarBlockEntity altar) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public boolean shouldRender(SelenianAltarBlockEntity altar, Vec3 camera) {
        return Vec3.atCenterOf(altar.getBlockPos()).multiply(1.0, 0.0, 1.0).closerThan(camera.multiply(1.0, 0.0, 1.0), getViewDistance());
    }
}
