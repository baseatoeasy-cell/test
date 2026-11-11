package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.BehemothDeepBurrowerModel;
import dev.behemothmoon.entity.BehemothDeepBurrower;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BehemothDeepBurrowerRenderer extends MobRenderer<BehemothDeepBurrower, BehemothDeepBurrowerModel> {

    private static final ResourceLocation TEXTURE = BehemothMoon.id("textures/entity/behemoth_deep_burrower.png");
    private static final ResourceLocation GLOW = BehemothMoon.id("textures/entity/behemoth_deep_burrower_glow.png");

    public BehemothDeepBurrowerRenderer(EntityRendererProvider.Context context) {
        super(context, new BehemothDeepBurrowerModel(context.bakeLayer(BehemothDeepBurrowerModel.LAYER)), 1.2F);
        addLayer(new BehemothGlowLayer<>(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(BehemothDeepBurrower entity) {
        return TEXTURE;
    }
}
