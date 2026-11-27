package dev.thievestides.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.thievestides.ThievesTides;
import dev.thievestides.entity.WaterBladeEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The water blade: a standing crescent of glowing sea water, curved forward, three layers one behind the other (the
 * wake), drawn full bright with the aura's texture, seen from both sides.
 */
public class WaterBladeRenderer extends EntityRenderer<WaterBladeEntity> {
    private static final ResourceLocation TEX = ThievesTides.id("textures/entity/sea_lord_aura.png");

    public WaterBladeRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(WaterBladeEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-e.bladeYaw()));
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(TEX));
        Matrix4f m = pose.last().pose();
        Matrix3f nm = pose.last().normal();
        float age = e.tickCount + partial;
        float grow = Math.min(1.0F, age / 4.0F);
        for (int layer = 0; layer < 3; layer++) {
            float back = layer * 0.55F, scale = (1.0F - layer * 0.18F) * grow, bright = (0.95F - layer * 0.3F);
            int steps = 18;
            float px = 0, py = 0, pz = 0, pw = 0;
            for (int i = 0; i <= steps; i++) {
                float u = i / (float) steps;
                float a = (u - 0.5F) * 2.6F;                      // -75 .. +75 degrees from the top
                float r = 1.5F * scale;
                float x = Mth.sin(a) * r;
                float y = 0.15F + Mth.cos(a) * r * 1.05F;
                float z = 0.45F * Mth.cos(a) * scale - back;     // the middle ahead of the tips
                float w = (0.08F + 0.22F * Mth.sin(u * Mth.PI)) * scale;
                if (i > 0) {
                    float c = bright * (0.35F + 0.65F * Mth.sin(u * Mth.PI));
                    float v0 = (i - 1) / (float) steps * 2.0F - age * 0.08F, v1 = u * 2.0F - age * 0.08F;
                    quad(vc, m, nm, px, py, pz, pw, x, y, z, w, v0, v1, c);
                }
                px = x;
                py = y;
                pz = z;
                pw = w;
            }
        }
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    /** A band from (x0,y0,z0) to (x1,y1,z1), its width along the depth (z) and up, both faces. */
    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f nm, float x0, float y0, float z0, float w0,
                             float x1, float y1, float z1, float w1, float v0, float v1, float c) {
        put(vc, m, nm, x0, y0 - w0, z0 - w0, 0.0F, v0, c);
        put(vc, m, nm, x0, y0 + w0, z0 + w0, 1.0F, v0, c);
        put(vc, m, nm, x1, y1 + w1, z1 + w1, 1.0F, v1, c);
        put(vc, m, nm, x1, y1 - w1, z1 - w1, 0.0F, v1, c);
        put(vc, m, nm, x1, y1 - w1, z1 - w1, 0.0F, v1, c);
        put(vc, m, nm, x1, y1 + w1, z1 + w1, 1.0F, v1, c);
        put(vc, m, nm, x0, y0 + w0, z0 + w0, 1.0F, v0, c);
        put(vc, m, nm, x0, y0 - w0, z0 - w0, 0.0F, v0, c);
    }

    private static void put(VertexConsumer vc, Matrix4f m, Matrix3f nm, float x, float y, float z, float u, float v, float c) {
        vc.vertex(m, x, y, z).color(c, c, c, 1.0F).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(nm, 0.0F, 1.0F, 0.0F).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(WaterBladeEntity e) {
        return TEX;
    }
}
