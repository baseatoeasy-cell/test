package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.BehemothStalkerModel;
import dev.behemothmoon.entity.BehemothStalker;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BehemothStalkerRenderer extends MobRenderer<BehemothStalker, BehemothStalkerModel> {

    private static final ResourceLocation TEXTURE = BehemothMoon.id("textures/entity/behemoth_stalker.png");
    private static final ResourceLocation GLOW = BehemothMoon.id("textures/entity/behemoth_stalker_glow.png");

    public BehemothStalkerRenderer(EntityRendererProvider.Context context) {
        super(context, new BehemothStalkerModel(context.bakeLayer(BehemothStalkerModel.LAYER)), 0.9F);
        addLayer(new BehemothGlowLayer<>(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(BehemothStalker entity) {
        return TEXTURE;
    }
}
