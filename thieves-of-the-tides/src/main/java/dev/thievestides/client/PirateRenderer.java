package dev.thievestides.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.thievestides.ThievesTides;
import net.minecraft.world.entity.Mob;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;

public class PirateRenderer<T extends Mob> extends HumanoidMobRenderer<T, PirateModel<T>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ThievesTides.id("pirate"), "main");
    private final ResourceLocation texture;
    private final float scale;

    public PirateRenderer(EntityRendererProvider.Context ctx, String textureName, float scale) {
        super(ctx, new PirateModel<>(ctx.bakeLayer(LAYER)), 0.5F * scale);
        this.texture = ThievesTides.id("textures/entity/" + textureName + ".png");
        this.scale = scale;
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), ctx.getModelManager()));
    }

    @Override
    protected void scale(T pirate, PoseStack pose, float partialTick) {
        pose.scale(scale, scale, scale);
    }

    @Override
    public ResourceLocation getTextureLocation(T pirate) {
        return texture;
    }
}
