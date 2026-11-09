package fr.arthagame.rottweilercompanions.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.arthagame.rottweilercompanions.RottweilerCompanions;
import fr.arthagame.rottweilercompanions.entity.RottweilerEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** Yeux rouges lumineux pendant l'effet du Biscuit de rage. */
public class RedEyesLayer extends GeoRenderLayer<RottweilerEntity> {
    private static final ResourceLocation EYES = new ResourceLocation(RottweilerCompanions.MOD_ID, "textures/entity/rottweiler_red_eyes.png");

    public RedEyesLayer(GeoRenderer<RottweilerEntity> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, RottweilerEntity animatable, BakedGeoModel bakedModel, RenderType renderType,
                       MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        if (!animatable.isEnraged()) return;
        RenderType eyes = RenderType.eyes(EYES);
        getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, eyes, bufferSource.getBuffer(eyes),
                partialTick, 15728640, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
    }
}
