package dev.thievestides.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.thievestides.entity.AdmiralFireEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The Admiral's fire on the ground: tongues of flame (AdmiralRenderer.flame, the flame texture, glowing), a cluster of
 * them for a patch, a tall column for a geyser bursting (then a patch), a crown of them round the spreading ring.
 * Each grows in and dies down at the end of its life.
 */
public class AdmiralFireRenderer extends EntityRenderer<AdmiralFireEntity> {
    public AdmiralFireRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(AdmiralFireEntity e) {
        return AdmiralRenderer.FLAME;
    }

    @Override
    public boolean shouldRender(AdmiralFireEntity e, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return e.distanceToSqr(x, y, z) < 96.0 * 96.0;
    }

    @Override
    public void render(AdmiralFireEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(AdmiralRenderer.FLAME));
        Matrix4f m = pose.last().pose();
        Matrix3f nm = pose.last().normal();
        Vec3 cam = entityRenderDispatcher.camera.getPosition();
        double ex = Mth.lerp(partial, e.xo, e.getX()), ey = Mth.lerp(partial, e.yo, e.getY()), ez = Mth.lerp(partial, e.zo, e.getZ());
        float age = e.tickCount + partial;
        int life = e.life();
        float fade = Mth.clamp(age / 4.0F, 0.0F, 1.0F) * Mth.clamp((life - age) / 15.0F, 0.0F, 1.0F);
        if (fade <= 0.0F) return;
        int seed = e.getId() * 31;
        if (e.kind() == AdmiralFireEntity.CIGAR) {
            // the cigar in the air: its glowing tip and a little flame
            AdmiralRenderer.flame(vc, m, nm, cam, ex, ey, ez, 0.0, -0.08, 0.0, 0.22F, 0.35F, 0, 0, 0, (int) (age * 0.8F) & 3, 1.0F);
            return;
        }
        if (e.kind() == AdmiralFireEntity.RING) {
            float r = e.ringRadius(partial);
            int count = Math.max(12, (int) (r * 6.0F));
            float bright = fade * (1.0F - 0.5F * Mth.clamp(age / life, 0.0F, 1.0F));
            for (int i = 0; i < count; i++) {
                float a = i * Mth.TWO_PI / count + seed;
                float flick = 0.7F + 0.3F * Mth.sin(age * 1.1F + i * 2.1F);
                AdmiralRenderer.flame(vc, m, nm, cam, ex, ey, ez, Mth.cos(a) * r, 0.0, Mth.sin(a) * r, 0.7F, 1.25F * flick, 0, 0, 0,
                        (int) (age * 0.5F + i) & 3, bright);
            }
            return;
        }
        float s = e.size();
        boolean geyser = e.kind() == AdmiralFireEntity.GEYSER;
        // the geyser's column: up out of the ground at its burst, then sinking into the patch
        float burst = geyser ? Mth.clamp((age - AdmiralFireEntity.BURST + 2) / 3.0F, 0.0F, 1.0F) * Mth.clamp(1.0F - (age - AdmiralFireEntity.BURST - 6) / 10.0F, 0.0F, 1.0F) : 0.0F;
        if (burst > 0.0F) {
            for (int i = 0; i < 4; i++) {
                float a = i * Mth.HALF_PI + seed;
                float flick = 0.8F + 0.2F * Mth.sin(age * 1.3F + i);
                AdmiralRenderer.flame(vc, m, nm, cam, ex, ey, ez, Mth.cos(a) * 0.25, 0.0, Mth.sin(a) * 0.25, 1.1F * burst, 3.6F * burst * flick, 0, 0, 0,
                        (int) (age * 0.6F + i) & 3, 1.0F);
            }
        }
        int tongues = 4 + (int) (s * 3.0F);
        for (int i = 0; i < tongues; i++) {
            // spread over the patch (a fixed scatter from the id), each flickering on its own
            float a = (seed + i * 2.39996F), rr = s * Mth.sqrt((i + 0.5F) / tongues) * 0.9F;
            float flick = 0.65F + 0.2F * Mth.sin(age * 0.9F + i * 2.7F) + 0.15F * Mth.sin(age * 2.1F + i * 1.3F);
            float h = (0.55F + 0.35F * ((i * 7 + seed) % 5) / 4.0F) * flick * fade;
            AdmiralRenderer.flame(vc, m, nm, cam, ex, ey, ez, Mth.cos(a) * rr, 0.0, Mth.sin(a) * rr, 0.45F * fade + 0.1F, h, 0, 0, 0,
                    (int) (age * 0.45F + i * 1.3F) & 3, 0.85F * fade + 0.15F);
        }
    }
}
