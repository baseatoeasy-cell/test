package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.behemothmoon.block.MeteorBeaconBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.Vec3;

/** The violet beam of an active Meteor Beacon, drawn exactly like the vanilla beacon beam. */
public class MeteorBeaconRenderer implements BlockEntityRenderer<MeteorBeaconBlockEntity> {

    public MeteorBeaconRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(MeteorBeaconBlockEntity beacon, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
                       int light, int overlay) {
        if (beacon.getLevel() == null || !beacon.isActive() || beacon.beamHeight() <= 0) {
            return;
        }
        long time = beacon.getLevel().getGameTime();
        BeaconRenderer.renderBeaconBeam(poseStack, buffers, BeaconRenderer.BEAM_LOCATION, partialTick, 1.0F, time,
                0, beacon.beamHeight(), MeteorBeaconBlockEntity.BEAM_COLOR, 0.2F, 0.25F);
    }

    @Override
    public boolean shouldRenderOffScreen(MeteorBeaconBlockEntity beacon) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public boolean shouldRender(MeteorBeaconBlockEntity beacon, Vec3 camera) {
        return Vec3.atCenterOf(beacon.getBlockPos()).multiply(1.0, 0.0, 1.0)
                .closerThan(camera.multiply(1.0, 0.0, 1.0), getViewDistance());
    }
}
