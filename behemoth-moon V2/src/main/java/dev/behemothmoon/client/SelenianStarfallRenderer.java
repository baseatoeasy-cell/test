package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.SelenianStarfallModel;
import dev.behemothmoon.entity.SelenianStarfall;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** The great turquoise meteorite: a tumbling boulder of meteoric rock bristling with glowing selenite, full-bright. */
public class SelenianStarfallRenderer extends EntityRenderer<SelenianStarfall> {

    private static final ResourceLocation TEXTURE = BehemothMoon.id("textures/entity/selenian_starfall.png");
    private static final ResourceLocation GLOW = BehemothMoon.id("textures/entity/selenian_starfall_glow.png");
    private static final float SCALE = 2.4F;

    private final SelenianStarfallModel model;

    public SelenianStarfallRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SelenianStarfallModel(context.bakeLayer(SelenianStarfallModel.LAYER));
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(SelenianStarfall entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = entity.tickCount + partialTick;
        pose.pushPose();
        pose.translate(0.0F, 1.5F, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(age * entity.spinSpeed() * 0.7F));
        pose.mulPose(Axis.XP.rotationDegrees(age * entity.spinSpeed()));
        pose.scale(-SCALE, -SCALE, SCALE);
        pose.translate(0.0F, -0.875F, 0.0F); // the boulder's centre (model y = 14 px) on the pivot
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), 0xF000F0, OverlayTexture.NO_OVERLAY,
                1.0F, 1.0F, 1.0F, 1.0F);
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(GLOW)), 0xF000F0, OverlayTexture.NO_OVERLAY,
                1.0F, 1.0F, 1.0F, 1.0F);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(SelenianStarfall entity) {
        return TEXTURE;
    }
}
