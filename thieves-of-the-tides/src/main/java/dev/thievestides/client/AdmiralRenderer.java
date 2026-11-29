package dev.thievestides.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.thievestides.ThievesTides;
import dev.thievestides.entity.AdmiralEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The Admiral: his skinned mesh (AdmiralModel), what glows drawn full bright over it (his red eyes, the cigar's tip, the
 * blade's incandescent edge and veins of lava, the light through the scabbard's seams), and the sword's fire: tongues
 * of flame all along the blade, rising whatever way it points, swept back as it swings, roaring higher in the wind-ups
 * of his fire moves (AdmiralEntity.fury). The embers and the cigar's smoke are particles (AdmiralEntity).
 */
public class AdmiralRenderer extends MobRenderer<AdmiralEntity, AdmiralModel> {
    private static final ResourceLocation TEXTURE = ThievesTides.id("textures/entity/admiral.png");
    private static final ResourceLocation GLOW = ThievesTides.id("textures/entity/admiral_glow.png");
    static final ResourceLocation FLAME = ThievesTides.id("textures/entity/admiral_flame.png");

    public AdmiralRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new AdmiralModel(SeaLordMesh.load(ThievesTides.id("models/entity/admiral.slm"))), 1.2F);
        addLayer(new Glow(this));
    }

    @Override
    public ResourceLocation getTextureLocation(AdmiralEntity e) {
        return TEXTURE;
    }

    @Override
    protected RenderType getRenderType(AdmiralEntity e, boolean visible, boolean translucent, boolean glowing) {
        if (translucent) return RenderType.itemEntityTranslucentCull(TEXTURE);
        if (visible) return RenderType.entityCutoutNoCull(TEXTURE);     // the coat is a thin sheet: both sides
        return glowing ? RenderType.outline(TEXTURE) : null;
    }

    @Override
    protected void setupRotations(AdmiralEntity e, PoseStack pose, float bob, float bodyYaw, float partial) {
        if (e.deathTime > 0) {
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));       // no vanilla topple: he kneels
            return;
        }
        super.setupRotations(e, pose, bob, bodyYaw, partial);
    }

    @Override
    protected float getFlipDegrees(AdmiralEntity e) {
        return 0.0F;
    }

    @Override
    public void render(AdmiralEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(e, yaw, partial, pose, buffers, light);
        if (!e.isInvisible()) {
            swordFire(e, partial, pose, buffers);
            bodyFire(e, partial, pose, buffers);
        }
    }

    // ------------------------------------------------------------------ the sword's fire

    /** Last frame's blade (world), to sweep the flames back as it moves, and when. */
    private static final java.util.WeakHashMap<AdmiralEntity, double[]> LAST = new java.util.WeakHashMap<>();

    private void swordFire(AdmiralEntity e, float partial, PoseStack pose, MultiBufferSource buffers) {
        double[] bl = e.blade;
        float fury = e.fury(partial);
        if (bl == null || fury <= 0.0F) return;
        double ex = Mth.lerp(partial, e.xo, e.getX()), ey = Mth.lerp(partial, e.yo, e.getY()), ez = Mth.lerp(partial, e.zo, e.getZ());
        Vec3 cam = entityRenderDispatcher.camera.getPosition();
        float age = e.tickCount + partial;
        double[] last = LAST.get(e);
        double lastAge = last == null ? age : last[last.length - 1];
        double dtTicks = Math.max(0.05, age - lastAge);
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(FLAME));
        Matrix4f m = pose.last().pose();
        Matrix3f nm = pose.last().normal();
        int pts = bl.length / 3;
        for (int i = 1; i < pts; i++) {
            float u = i / (float) (pts - 1);
            double x = bl[i * 3] - ex, y = bl[i * 3 + 1] - ey, z = bl[i * 3 + 2] - ez;
            // the swing: the flame trails behind where the blade went (blocks a tick, up to a block)
            double sx = 0, sy = 0, sz = 0;
            if (last != null && last.length == bl.length + 1 && age - lastAge < 3.0) {
                sx = (bl[i * 3] - last[i * 3]) / dtTicks;
                sy = (bl[i * 3 + 1] - last[i * 3 + 1]) / dtTicks;
                sz = (bl[i * 3 + 2] - last[i * 3 + 2]) / dtTicks;
                double s = Math.sqrt(sx * sx + sy * sy + sz * sz);
                if (s > 0.6) {
                    sx *= 0.6 / s;
                    sy *= 0.6 / s;
                    sz *= 0.6 / s;
                }
            }
            float flick = 0.75F + 0.15F * Mth.sin(age * 0.9F + i * 2.3F) + 0.1F * Mth.sin(age * 2.3F + i * 1.1F);
            float k = Math.min(2.2F, fury);
            float h = (0.32F + 0.22F * Mth.sin(u * Mth.PI)) * flick * (0.6F + 0.4F * k) * (i == pts - 1 ? 0.7F : 1.0F);
            float w = (0.24F + 0.1F * Mth.sin(u * Mth.PI)) * (0.75F + 0.25F * k);
            float bright = Math.min(1.0F, 0.55F + 0.3F * k);
            int frame = (int) (age * 0.45F + i * 1.7F) & 3;
            flame(vc, m, nm, cam, ex, ey, ez, x, y - 0.08, z, w, h, -sx * 0.5, -sy * 0.3, -sz * 0.5, frame, bright);
        }
        double[] keep = new double[bl.length + 1];
        System.arraycopy(bl, 0, keep, 0, bl.length);
        keep[bl.length] = age;
        LAST.put(e, keep);
    }

    /** The second phase: flames out of his shoulders, arms, chest, back and legs, rising, flickering each its own way. */
    private void bodyFire(AdmiralEntity e, float partial, PoseStack pose, MultiBufferSource buffers) {
        double[] pts = e.body;
        float blaze = e.blaze(partial);
        if (pts == null || blaze <= 0.0F) return;
        double ex = Mth.lerp(partial, e.xo, e.getX()), ey = Mth.lerp(partial, e.yo, e.getY()), ez = Mth.lerp(partial, e.zo, e.getZ());
        Vec3 cam = entityRenderDispatcher.camera.getPosition();
        float age = e.tickCount + partial;
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(FLAME));
        Matrix4f m = pose.last().pose();
        Matrix3f nm = pose.last().normal();
        double vx = (e.getX() - e.xo) * 2.0, vz = (e.getZ() - e.zo) * 2.0;     // swept back as he moves
        for (int i = 0; i < pts.length / 3; i++) {
            float flick = 0.62F + 0.22F * Mth.sin(age * 0.9F + i * 2.3F) + 0.16F * Mth.sin(age * 2.3F + i * 1.1F);
            float h = 0.62F * blaze * flick, w = 0.26F * Math.min(1.6F, blaze);
            int frame = (int) (age * 0.5F + i * 1.3F) & 3;
            flame(vc, m, nm, cam, ex, ey, ez, pts[i * 3] - ex, pts[i * 3 + 1] - ey - 0.1, pts[i * 3 + 2] - ez, w, h, -vx, 0, -vz, frame,
                    Math.min(1.0F, 0.6F + 0.25F * blaze));
        }
    }

    /**
     * A tongue of fire: a quad turned to the camera about the vertical, its base at (x, y, z) (relative to the
     * entity), its top up by h and swept by (tx, ty, tz); one of the four frames of the flame texture.
     */
    static void flame(VertexConsumer vc, Matrix4f m, Matrix3f nm, Vec3 cam, double ex, double ey, double ez, double x, double y, double z,
                      float w, float h, double tx, double ty, double tz, int frame, float bright) {
        double cx = cam.x - (ex + x), cz = cam.z - (ez + z);
        double cl = Math.sqrt(cx * cx + cz * cz);
        // its right, as the camera sees it (so the quad faces it: counter-clockwise)
        float rx = cl < 1.0E-4 ? 1.0F : (float) (cz / cl), rz = cl < 1.0E-4 ? 0.0F : (float) (-cx / cl);
        float hw = w * 0.5F;
        float bx0 = (float) x - rx * hw, bz0 = (float) z - rz * hw, bx1 = (float) x + rx * hw, bz1 = (float) z + rz * hw;
        float topX = (float) (x + tx), topY = (float) (y + h + ty), topZ = (float) (z + tz);
        float ux0 = topX - rx * hw, uz0 = topZ - rz * hw, ux1 = topX + rx * hw, uz1 = topZ + rz * hw;
        float v0 = frame / 4.0F, v1 = (frame + 1) / 4.0F;
        put(vc, m, nm, bx0, (float) y, bz0, 0.0F, v1, bright);
        put(vc, m, nm, bx1, (float) y, bz1, 1.0F, v1, bright);
        put(vc, m, nm, ux1, topY, uz1, 1.0F, v0, bright);
        put(vc, m, nm, ux0, topY, uz0, 0.0F, v0, bright);
    }

    private static void put(VertexConsumer vc, Matrix4f m, Matrix3f nm, float x, float y, float z, float u, float v, float c) {
        vc.vertex(m, x, y, z).color(c, c, c, 1.0F).uv(u, v).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                .uv2(0xF000F0).normal(nm, 0.0F, 1.0F, 0.0F).endVertex();
    }

    // ------------------------------------------------------------------ the glow

    /** Drawn full bright over the skin; and where the blade and the cigar are in the world, for the fire and the smoke. */
    private static class Glow extends RenderLayer<AdmiralEntity, AdmiralModel> {
        Glow(RenderLayerParent<AdmiralEntity, AdmiralModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AdmiralEntity e, float limbSwing, float limbSwingAmount,
                           float partial, float age, float headYaw, float headPitch) {
            if (e.isInvisible()) return;
            AdmiralModel model = getParentModel();
            float fury = e.fury(partial);
            float pulse = 0.8F + 0.12F * Mth.sin(age * 0.5F) + 0.08F * Mth.sin(age * 1.7F) + 0.1F * Math.max(0.0F, fury - 1.0F)
                    + 0.2F * e.blaze(partial);
            model.renderGlow(pose, buffers.getBuffer(RenderType.eyes(GLOW)), Math.min(1.0F, pulse));
            // model space back to the world (LivingEntityRenderer: turned by the body's yaw, flipped, lowered by 1.501)
            float yaw = (180.0F - Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot)) * Mth.DEG_TO_RAD;
            float c = Mth.cos(yaw), s = Mth.sin(yaw);
            double ex = Mth.lerp(partial, e.xo, e.getX()), ey = Mth.lerp(partial, e.yo, e.getY()), ez = Mth.lerp(partial, e.zo, e.getZ());
            e.blade = model.swordShown() ? toWorld(model.bladeLine(), c, s, ex, ey, ez) : null;
            e.cigar = toWorld(model.cigarTip(), c, s, ex, ey, ez);
            e.body = e.blaze(partial) > 0.0F ? toWorld(model.bodyFlames(), c, s, ex, ey, ez) : null;
        }

        private static double[] toWorld(float[] line, float c, float s, double ex, double ey, double ez) {
            double[] out = new double[line.length];
            for (int i = 0; i < line.length / 3; i++) {
                float x = -line[i * 3], y = 1.501F - line[i * 3 + 1], z = line[i * 3 + 2];
                out[i * 3] = ex + x * c + z * s;
                out[i * 3 + 1] = ey + y;
                out[i * 3 + 2] = ez - x * s + z * c;
            }
            return out;
        }
    }
}
