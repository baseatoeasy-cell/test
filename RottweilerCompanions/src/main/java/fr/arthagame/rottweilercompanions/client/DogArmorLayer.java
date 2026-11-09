package fr.arthagame.rottweilercompanions.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.arthagame.rottweilercompanions.entity.RottweilerEntity;
import fr.arthagame.rottweilercompanions.item.DogArmorItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** Armure : le modèle est redessiné légèrement agrandi avec la texture d'armure (transparente hors des plaques). */
public class DogArmorLayer extends GeoRenderLayer<RottweilerEntity> {
    private static final float INFLATE = 1.045F;

    public DogArmorLayer(GeoRenderer<RottweilerEntity> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, RottweilerEntity animatable, BakedGeoModel bakedModel, RenderType renderType,
                       MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        if (!(animatable.getArmorStack().getItem() instanceof DogArmorItem armor)) return;
        RenderType armorType = RenderType.armorCutoutNoCull(armor.texture());
        poseStack.pushPose();
        poseStack.scale(INFLATE, INFLATE, INFLATE);
        getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, armorType, bufferSource.getBuffer(armorType),
                partialTick, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
    }
}
