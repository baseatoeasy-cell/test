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

    /** The Seleniens' turquoise light (the altar, the Emissary's escort). */
    public static final Palette TURQUOISE = new Palette(new float[]{0.10F, 0.62F, 0.60F}, SelenianAltarBlockEntity.BEAM_COLOR, new float[]{0.88F, 1.0F, 0.98F});
    /** The People of the Crescent's violet light (the Super Kaelun Merchant going home). */
    public static final Palette VIOLET = new Palette(new float[]{0.42F, 0.16F, 0.68F}, new float[]{0.74F, 0.42F, 1.0F}, new float[]{0.97F, 0.88F, 1.0F});

    /** The three colours of a light: the wide haze, the beam, the white-hot core. */
    public record Palette(float[] haze, float[] beam, float[] core) {
    }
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
        render(pose, buffers, partialTick, gameTime, yOffset, strength, TURQUOISE);
    }

    public static void render(PoseStack pose, MultiBufferSource buffers, float partialTick, long gameTime, int yOffset, float strength, Palette palette) {
        if (strength <= 0.0F) {
            return;
        }
        float t = gameTime % 24000L + partialTick;
        float breath = 1.0F + 0.10F * Mth.sin(t * 0.08F);
        BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partialTick, 0.5F, gameTime,
                yOffset, 1024, palette.haze(), 0.05F * strength, 1.15F * breath * strength);
        BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partialTick, 1.0F, gameTime,
                yOffset, 1024, palette.beam(), 0.34F * breath * strength, 0.62F * breath * strength);
        BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partialTick, 2.0F, gameTime,
                yOffset, 1024, palette.core(), 0.13F * strength, 0.2F * strength);
        rings(pose, buffers, t, yOffset, strength, palette.beam());
    }

    /** Rings of light that climb the beam, narrowing and fading as they go. */
    private static void rings(PoseStack pose, MultiBufferSource buffers, float t, int yOffset, float strength, float[] colour) {
        VertexConsumer consumer = buffers.getBuffer(RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, true));
        PoseStack.Pose last = pose.last();
        for (int i = 0; i < RINGS; i++) {
            float phase = ((t / RING_CYCLE) + i / (float) RINGS) % 1.0F;
            float y = yOffset + 0.3F + phase * RING_HEIGHT;
            float radius = Mth.lerp(phase, 1.7F, 0.5F) * strength;
            float alpha = (phase < 0.1F ? phase / 0.1F : 1.0F - (phase - 0.1F) / 0.9F) * 0.75F * strength;
            float spin = t * 0.05F + i * 1.3F;
            ring(last, consumer, y, radius, 0.32F, alpha, spin, colour);
        }
    }

    private static void ring(PoseStack.Pose last, VertexConsumer consumer, float y, float radius, float height, float alpha, float spin, float[] c) {
        int segments = 28;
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

    // ------------------------------------------------------------------ on the ground

    /**
     * The aura of an awakened altar on its platform: a wide halo turning slowly, a thin rune-ring turning the other
     * way at its edge, both breathing with the beam (drawn just above the platform, centred on (0.5, y, 0.5)).
     */
    public static void halo(PoseStack pose, MultiBufferSource buffers, float partialTick, long gameTime, float y, float strength, Palette palette) {
        if (strength <= 0.0F) {
            return;
        }
        float t = gameTime % 24000L + partialTick;
        float breath = 0.75F + 0.25F * Mth.sin(t * 0.08F);
        VertexConsumer consumer = buffers.getBuffer(RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, true));
        PoseStack.Pose last = pose.last();
        annulus(last, consumer, y, 0.6F, 2.6F, 0.45F * breath * strength, 0.05F * strength, t * 0.01F, palette.beam());
        annulus(last, consumer, y + 0.01F, 2.55F, 2.85F, 0.8F * breath * strength, 0.8F * breath * strength, -t * 0.02F, palette.core());
        annulus(last, consumer, y + 0.02F, 0.0F, 0.8F, 0.7F * strength, 0.25F * strength, t * 0.03F, palette.core());
    }

    /** A ring of light rolling out over the ground (the altar's awakening): radius in blocks, alpha 0..1. */
    public static void shockwave(PoseStack pose, MultiBufferSource buffers, float y, float radius, float alpha, Palette palette) {
        if (alpha <= 0.0F) {
            return;
        }
        VertexConsumer consumer = buffers.getBuffer(RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, true));
        PoseStack.Pose last = pose.last();
        annulus(last, consumer, y, Math.max(0.0F, radius - 1.4F), radius, 0.0F, alpha, 0.0F, palette.beam());
        annulus(last, consumer, y + 0.01F, Math.max(0.0F, radius - 0.35F), radius + 0.05F, alpha, alpha, 0.0F, palette.core());
        // and a wall of light rising from it
        ring(last, consumer, y, radius, 1.2F * alpha + 0.2F, alpha * 0.8F, 0.0F, palette.beam());
    }

    /** A flat ring (or disc) of light, seen from above and below; the alpha goes from the inner to the outer edge. */
    private static void annulus(PoseStack.Pose last, VertexConsumer consumer, float y, float inner, float outer, float alphaIn, float alphaOut,
                                float spin, float[] c) {
        int segments = 40;
        for (int s = 0; s < segments; s++) {
            float a0 = spin + Mth.TWO_PI * s / segments;
            float a1 = spin + Mth.TWO_PI * (s + 1) / segments;
            float u0 = (s % 4) / 4.0F;
            float u1 = u0 + 0.25F;
            float ix0 = 0.5F + Mth.cos(a0) * inner, iz0 = 0.5F + Mth.sin(a0) * inner;
            float ix1 = 0.5F + Mth.cos(a1) * inner, iz1 = 0.5F + Mth.sin(a1) * inner;
            float ox0 = 0.5F + Mth.cos(a0) * outer, oz0 = 0.5F + Mth.sin(a0) * outer;
            float ox1 = 0.5F + Mth.cos(a1) * outer, oz1 = 0.5F + Mth.sin(a1) * outer;
            // a brighter mark every few segments, so the ring visibly turns
            float boost = s % 5 == 0 ? 1.5F : 1.0F;
            float ai = Math.min(1.0F, alphaIn * boost);
            float ao = Math.min(1.0F, alphaOut * boost);
            vertex(last, consumer, ix0, y, iz0, c, ai, u0, 0.0F);
            vertex(last, consumer, ox0, y, oz0, c, ao, u0, 1.0F);
            vertex(last, consumer, ox1, y, oz1, c, ao, u1, 1.0F);
            vertex(last, consumer, ix1, y, iz1, c, ai, u1, 0.0F);
            vertex(last, consumer, ix1, y, iz1, c, ai, u1, 0.0F);
            vertex(last, consumer, ox1, y, oz1, c, ao, u1, 1.0F);
            vertex(last, consumer, ox0, y, oz0, c, ao, u0, 1.0F);
            vertex(last, consumer, ix0, y, iz0, c, ai, u0, 0.0F);
        }
    }
}
