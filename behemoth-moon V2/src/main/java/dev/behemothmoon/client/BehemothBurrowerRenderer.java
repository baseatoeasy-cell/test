package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.BehemothBurrowerModel;
import dev.behemothmoon.entity.BehemothBurrower;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BehemothBurrowerRenderer extends MobRenderer<BehemothBurrower, BehemothBurrowerModel> {

    private static final ResourceLocation TEXTURE = BehemothMoon.id("textures/entity/behemoth_burrower.png");
    private static final ResourceLocation GLOW = BehemothMoon.id("textures/entity/behemoth_burrower_glow.png");

    public BehemothBurrowerRenderer(EntityRendererProvider.Context context) {
        super(context, new BehemothBurrowerModel(context.bakeLayer(BehemothBurrowerModel.LAYER)), 0.65F);
        addLayer(new BehemothGlowLayer<>(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(BehemothBurrower entity) {
        return TEXTURE;
    }

    @Override
    public void render(BehemothBurrower entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        // under the floor: no shadow, only the ridge of shards breaks the surface
        shadowRadius = entity.isBurrowed() ? 0.0F : 0.65F;
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }
}
