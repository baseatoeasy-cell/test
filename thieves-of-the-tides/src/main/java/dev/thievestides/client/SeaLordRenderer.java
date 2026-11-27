package dev.thievestides.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.thievestides.ThievesTides;
import dev.thievestides.entity.SeaLordEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The Lord of the Seas: his skinned mesh (SeaLordModel), then drawn unlit on top what glows (his eyes, the edge of his
 * collar, the crack in Brise-Horizon while the blade's sea effects are on), and his aura when it is up: turquoise
 * ribbons of sea water winding up around him and rings spreading on the ground at his feet, all of it glowing at
 * night (the droplets and the blade's spray are particles, see SeaLordEntity). His own death: no vanilla topple, he
 * kneels.
 */
public class SeaLordRenderer extends MobRenderer<SeaLordEntity, SeaLordModel> {
    private static final ResourceLocation TEXTURE = ThievesTides.id("textures/entity/sea_lord.png");
    private static final ResourceLocation GLOW = ThievesTides.id("textures/entity/sea_lord_glow.png");
    private static final ResourceLocation AURA = ThievesTides.id("textures/entity/sea_lord_aura.png");

    public SeaLordRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SeaLordModel(SeaLordMesh.load()), 1.3F);
        addLayer(new Glow(this));
    }

    @Override
    public ResourceLocation getTextureLocation(SeaLordEntity e) {
        return TEXTURE;
    }

    @Override
    protected RenderType getRenderType(SeaLordEntity e, boolean visible, boolean translucent, boolean glowing) {
        // both sides of every face: the skirts and the collar are thin sheets
        if (translucent) return RenderType.itemEntityTranslucentCull(TEXTURE);
        if (visible) return RenderType.entityCutoutNoCull(TEXTURE);
        return glowing ? RenderType.outline(TEXTURE) : null;
    }

    @Override
    protected void setupRotations(SeaLordEntity e, PoseStack pose, float bob, float bodyYaw, float partial) {
        if (e.deathTime > 0) {
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
            return;
        }
        super.setupRotations(e, pose, bob, bodyYaw, partial);
    }

    @Override
    protected float getFlipDegrees(SeaLordEntity e) {
        return 0.0F;
    }

    @Override
    public void render(SeaLordEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(e, yaw, partial, pose, buffers, light);
        int aura = e.aura();
        if (aura > 0 && !e.isInvisible()) aura(e, aura, e.tickCount + partial, pose, buffers);
    }

    // ------------------------------------------------------------------ the aura

    /**
     * Ribbons of sea water spiralling up around him, rings spreading over the ground; stronger with the level (1-3);
     * level 4 is his second phase: twice as many ribbons, wider and taller, three rings. While he charges his dash
     * the ribbons draw in tight and bright about him.
     */
    private void aura(SeaLordEntity e, int level, float age, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(AURA));
        Matrix4f m = pose.last().pose();
        Matrix3f nm = pose.last().normal();
        boolean second = level >= 4;
        float k = second ? 1.6F : level / 3.0F;
        float fade = e.deathTime > 0 ? Math.max(0.0F, 1.0F - e.deathTime / 40.0F) : 1.0F;
        int ribbons = second ? 8 : 1 + level;
        float wide = second ? 1.35F : 1.0F;
        if (e.action() == SeaLordEntity.DASH_CHARGE) {
            float u = Math.min(1.0F, e.actionTime(age - e.tickCount) / 20.0F);
            wide *= 1.0F - 0.35F * u;
            k += 0.8F * u;
        }
        for (int rbn = 0; rbn < ribbons; rbn++) {
            float a0 = rbn * Mth.TWO_PI / ribbons + age * 0.045F * (rbn % 2 == 0 ? 1.0F : -0.8F);
            int steps = 44;
            float prevX = 0, prevY = 0, prevZ = 0, prevW = 0, prevV = 0;
            for (int i = 0; i <= steps; i++) {
                float u = i / (float) steps;
                float ang = a0 + u * 3.4F;
                float r = (1.25F + 0.3F * Mth.sin(u * 5.0F + rbn * 1.3F + age * 0.06F) + 0.15F * u) * wide;
                float x = Mth.cos(ang) * r, z = Mth.sin(ang) * r;
                float y = 0.1F + u * (3.3F + 0.8F * k) + 0.12F * Mth.sin(age * 0.08F + rbn + u * 7.0F);
                float w = (0.05F + 0.13F * Mth.sin(u * Mth.PI)) * (0.7F + 0.3F * k);
                float v = u * 4.0F - age * 0.03F;
                if (i > 0) {
                    float bright = (0.25F + 0.45F * k) * fade * Mth.sin(u * Mth.PI);
                    ribbonQuad(vc, m, nm, prevX, prevY, prevZ, prevW, prevV, x, y, z, w, v, bright);
                }
                prevX = x;
                prevY = y;
                prevZ = z;
                prevW = w;
                prevV = v;
            }
        }
        // rings on the ground, spreading out and fading (one every second)
        if (e.onGround() || e.deathTime > 0) {
            int rings = second ? 3 : 2;
            for (int ring = 0; ring < rings; ring++) {
                float t = ((age / 30.0F) + ring / (float) rings) % 1.0F;
                float rad = (0.8F + t * 1.8F) * wide;
                float bright = (1.0F - t) * (0.3F + 0.4F * k) * fade;
                ring(vc, m, nm, rad, 0.12F + t * 0.1F, 0.04F, bright, age);
            }
        }
    }

    private static void ribbonQuad(VertexConsumer vc, Matrix4f m, Matrix3f nm, float x0, float y0, float z0, float w0, float v0,
                                   float x1, float y1, float z1, float w1, float v1, float bright) {
        float c = bright;
        // the band stands up (its width vertical), seen from both sides
        put(vc, m, nm, x0, y0 - w0, z0, 0.0F, v0, c);
        put(vc, m, nm, x0, y0 + w0, z0, 1.0F, v0, c);
        put(vc, m, nm, x1, y1 + w1, z1, 1.0F, v1, c);
        put(vc, m, nm, x1, y1 - w1, z1, 0.0F, v1, c);
        put(vc, m, nm, x1, y1 - w1, z1, 0.0F, v1, c);
        put(vc, m, nm, x1, y1 + w1, z1, 1.0F, v1, c);
        put(vc, m, nm, x0, y0 + w0, z0, 1.0F, v0, c);
        put(vc, m, nm, x0, y0 - w0, z0, 0.0F, v0, c);
    }

    private static void ring(VertexConsumer vc, Matrix4f m, Matrix3f nm, float rad, float width, float y, float bright, float age) {
        int seg = 40;
        for (int i = 0; i < seg; i++) {
            float a0 = i * Mth.TWO_PI / seg, a1 = (i + 1) * Mth.TWO_PI / seg;
            float r0 = rad - width / 2, r1 = rad + width / 2;
            float v0 = i / (float) seg * 6.0F + age * 0.02F, v1 = (i + 1) / (float) seg * 6.0F + age * 0.02F;
            put(vc, m, nm, Mth.cos(a0) * r0, y, Mth.sin(a0) * r0, 0.0F, v0, bright);
            put(vc, m, nm, Mth.cos(a1) * r0, y, Mth.sin(a1) * r0, 0.0F, v1, bright);
            put(vc, m, nm, Mth.cos(a1) * r1, y, Mth.sin(a1) * r1, 1.0F, v1, bright);
            put(vc, m, nm, Mth.cos(a0) * r1, y, Mth.sin(a0) * r1, 1.0F, v0, bright);
        }
    }

    private static void put(VertexConsumer vc, Matrix4f m, Matrix3f nm, float x, float y, float z, float u, float v, float c) {
        vc.vertex(m, x, y, z).color(c, c, c, 1.0F).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(nm, 0.0F, 1.0F, 0.0F).endVertex();
    }

    // ------------------------------------------------------------------ the glow

    /** Drawn full bright, over the skin; and where the blade is, for its spray. */
    private static class Glow extends RenderLayer<SeaLordEntity, SeaLordModel> {
        Glow(RenderLayerParent<SeaLordEntity, SeaLordModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, SeaLordEntity e, float limbSwing, float limbSwingAmount,
                           float partial, float age, float headYaw, float headPitch) {
            if (e.isInvisible()) return;
            SeaLordModel model = getParentModel();
            float pulse = 0.78F + 0.22F * (float) Math.sin(age * 0.12F);
            model.renderGlow(pose, buffers.getBuffer(RenderType.eyes(GLOW)), pulse, e.bladeFx());
            // the blade in the world, for the spray the entity throws up along it: model space back to the world
            // (LivingEntityRenderer: turned by the body's yaw, flipped, lowered by 1.501)
            if (model.sabreShown()) {
                float[] line = model.bladeLine();
                float yaw = (180.0F - Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot)) * Mth.DEG_TO_RAD;
                float c = Mth.cos(yaw), s = Mth.sin(yaw);
                double ex = Mth.lerp(partial, e.xo, e.getX()), ey = Mth.lerp(partial, e.yo, e.getY()), ez = Mth.lerp(partial, e.zo, e.getZ());
                double[] out = new double[line.length];
                for (int i = 0; i < line.length / 3; i++) {
                    float x = -line[i * 3], y = 1.501F - line[i * 3 + 1], z = line[i * 3 + 2];
                    out[i * 3] = ex + x * c + z * s;
                    out[i * 3 + 1] = ey + y;
                    out[i * 3 + 2] = ez - x * s + z * c;
                }
                e.blade = out;
            } else {
                e.blade = null;
            }
        }
    }
}
