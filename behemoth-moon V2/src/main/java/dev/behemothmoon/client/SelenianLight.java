package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.behemothmoon.block.SelenianAltarBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/**
 * The light of the Seleniens, shared by the awakened altar and the beam the visitors go home in: three beams one inside
 * the other (a wide turquoise haze, the beam itself, a white-hot core), all breathing slowly, and rings of light that
 * climb the beam and narrow as they rise.
 */
public final class SelenianLight {

    private static final float[] HAZE = {0.10F, 0.62F, 0.60F};
    private static final float[] CORE = {0.88F, 1.0F, 0.98F};
    private static final int RINGS = 5;
    private static final float RING_CYCLE = 90.0F;
    private static final float RING_HEIGHT = 36.0F;

    private SelenianLight() {
    }

    /**
     * Draws the light rising from (0.5, yOffset, 0.5) of the current pose.
     * @param strength 0..1, how open the light is (1 for the altar; the visitors' beam opens and closes)
     */
    public static void render(PoseStack pose, MultiBufferSource buffers, float partialTick, long gameTime, int yOffset, float strength) {
        if (strength <= 0.0F) {
            return;
        }
        float t = gameTime % 24000L + partialTick;
        float breath = 1.0F + 0.10F * Mth.sin(t * 0.08F);
        BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partialTick, 0.5F, gameTime,
                yOffset, 1024, HAZE, 0.05F * strength, 1.15F * breath * strength);
        BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partialTick, 1.0F, gameTime,
                yOffset, 1024, SelenianAltarBlockEntity.BEAM_COLOR, 0.34F * breath * strength, 0.62F * breath * strength);
        BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partialTick, 2.0F, gameTime,
                yOffset, 1024, CORE, 0.13F * strength, 0.2F * strength);
        rings(pose, buffers, t, yOffset, strength);
    }

    /** Rings of light that climb the beam, narrowing and fading as they go. */
    private static void rings(PoseStack pose, MultiBufferSource buffers, float t, int yOffset, float strength) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, true));
        PoseStack.Pose last = pose.last();
        for (int i = 0; i < RINGS; i++) {
            float phase = ((t / RING_CYCLE) + i / (float) RINGS) % 1.0F;
            float y = yOffset + 0.3F + phase * RING_HEIGHT;
            float radius = Mth.lerp(phase, 1.7F, 0.5F) * strength;
            float alpha = (phase < 0.1F ? phase / 0.1F : 1.0F - (phase - 0.1F) / 0.9F) * 0.75F * strength;
            float spin = t * 0.05F + i * 1.3F;
            ring(last, consumer, y, radius, 0.32F, alpha, spin);
        }
    }

    private static void ring(PoseStack.Pose last, VertexConsumer consumer, float y, float radius, float height, float alpha, float spin) {
        int segments = 28;
        float[] c = SelenianAltarBlockEntity.BEAM_COLOR;
        for (int s = 0; s < segments; s++) {
            float a0 = spin + Mth.TWO_PI * s / segments;
            float a1 = spin + Mth.TWO_PI * (s + 1) / segments;
            float x0 = 0.5F + Mth.cos(a0) * radius;
            float z0 = 0.5F + Mth.sin(a0) * radius;
            float x1 = 0.5F + Mth.cos(a1) * radius;
            float z1 = 0.5F + Mth.sin(a1) * radius;
            // a brighter streak every few segments, so the rings visibly turn
            float a = s % 7 == 0 ? Math.min(1.0F, alpha * 1.6F) : alpha;
            float u0 = s / (float) segments;
            float u1 = (s + 1) / (float) segments;
            // outside and inside faces (the beam render type culls back faces)
            vertex(last, consumer, x0, y, z0, c, a, u0, 1.0F);
            vertex(last, consumer, x0, y + height, z0, c, a * 0.2F, u0, 0.0F);
            vertex(last, consumer, x1, y + height, z1, c, a * 0.2F, u1, 0.0F);
            vertex(last, consumer, x1, y, z1, c, a, u1, 1.0F);
            vertex(last, consumer, x1, y, z1, c, a, u1, 1.0F);
            vertex(last, consumer, x1, y + height, z1, c, a * 0.2F, u1, 0.0F);
            vertex(last, consumer, x0, y + height, z0, c, a * 0.2F, u0, 0.0F);
            vertex(last, consumer, x0, y, z0, c, a, u0, 1.0F);
        }
    }

    private static void vertex(PoseStack.Pose last, VertexConsumer consumer, float x, float y, float z, float[] c, float alpha, float u, float v) {
        consumer.vertex(last.pose(), x, y, z).color(c[0], c[1], c[2], alpha).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(15728880).normal(last.normal(), 0.0F, 1.0F, 0.0F).endVertex();
    }
}
