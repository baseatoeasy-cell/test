package fr.arthagame.rottweilercompanions.client;

import fr.arthagame.rottweilercompanions.RottweilerCompanions;
import fr.arthagame.rottweilercompanions.entity.RottweilerEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;

public class RottweilerModel extends GeoModel<RottweilerEntity> {
    private static final ResourceLocation MODEL = new ResourceLocation(RottweilerCompanions.MOD_ID, "geo/rottweiler.geo.json");
    private static final ResourceLocation TEXTURE = new ResourceLocation(RottweilerCompanions.MOD_ID, "textures/entity/rottweiler.png");
    private static final ResourceLocation ANIMATION = new ResourceLocation(RottweilerCompanions.MOD_ID, "animations/rottweiler.animation.json");

    @Override
    public ResourceLocation getModelResource(RottweilerEntity entity) { return MODEL; }
    @Override
    public ResourceLocation getTextureResource(RottweilerEntity entity) { return TEXTURE; }
    @Override
    public ResourceLocation getAnimationResource(RottweilerEntity entity) { return ANIMATION; }

    @Override
    public void setCustomAnimations(RottweilerEntity entity, long instanceId, AnimationState<RottweilerEntity> animationState) {
        super.setCustomAnimations(entity, instanceId, animationState);
        CoreGeoBone root = this.getAnimationProcessor().getBone("root");
        if (root != null) {
            float scale = entity.getGrowthScale();
            root.setScaleX(scale);
            root.setScaleY(scale);
            root.setScaleZ(scale);
        }
        CoreGeoBone head = this.getAnimationProcessor().getBone("head");
        if (head != null && !entity.isEatingTreat() && !entity.isBeingPetted()) {
            float pt = animationState.getPartialTick();
            float headYaw = Mth.rotLerp(pt, entity.yHeadRotO, entity.yHeadRot);
            float bodyYaw = Mth.rotLerp(pt, entity.yBodyRotO, entity.yBodyRot);
            float netYaw = Mth.clamp(Mth.wrapDegrees(headYaw - bodyYaw), -50.0F, 50.0F);
            float pitch = Mth.clamp(Mth.lerp(pt, entity.xRotO, entity.getXRot()), -20.0F, 25.0F);
            head.setRotY(head.getRotY() + netYaw * Mth.DEG_TO_RAD * 0.8F);
            head.setRotX(head.getRotX() + pitch * Mth.DEG_TO_RAD * 0.5F);
        }
    }
}
