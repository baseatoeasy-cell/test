package dev.thievestides.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.thievestides.ThievesTides;
import dev.thievestides.entity.SeaLordEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * The Lord of the Seas: his model at full size (the mesh is built at 5.6 blocks), the glow of his eyes and of the crack
 * in Brise-Horizon drawn unlit on top (the crack only while the blade's sea effects are on), and his own death: no
 * vanilla topple, he kneels (SeaLordModel).
 */
public class SeaLordRenderer extends MobRenderer<SeaLordEntity, SeaLordModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ThievesTides.id("sea_lord"), "main");
    private static final ResourceLocation TEXTURE = ThievesTides.id("textures/entity/sea_lord.png");
    private static final ResourceLocation GLOW = ThievesTides.id("textures/entity/sea_lord_glow.png");
    private static final ResourceLocation GLOW_EYES = ThievesTides.id("textures/entity/sea_lord_glow_eyes.png");

    public SeaLordRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SeaLordModel(ctx.bakeLayer(LAYER)), 1.3F);
        addLayer(new Glow(this));
    }

    @Override
    public ResourceLocation getTextureLocation(SeaLordEntity e) {
        return TEXTURE;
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

    /** Drawn full bright, over the skin. */
    private static class Glow extends RenderLayer<SeaLordEntity, SeaLordModel> {
        Glow(RenderLayerParent<SeaLordEntity, SeaLordModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, SeaLordEntity e, float limbSwing, float limbSwingAmount,
                           float partial, float age, float headYaw, float headPitch) {
            if (e.isInvisible()) return;
            float pulse = 0.75F + 0.25F * (float) Math.sin(age * 0.12F);
            var vc = buffers.getBuffer(RenderType.eyes(e.bladeFx() ? GLOW : GLOW_EYES));
            getParentModel().renderToBuffer(pose, vc, 0xF00000, OverlayTexture.NO_OVERLAY, pulse, pulse, pulse, 1.0F);
        }
    }
}
