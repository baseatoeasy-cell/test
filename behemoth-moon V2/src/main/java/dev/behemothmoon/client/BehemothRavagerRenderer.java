package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.BehemothRavagerModel;
import dev.behemothmoon.entity.BehemothRavager;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BehemothRavagerRenderer extends MobRenderer<BehemothRavager, BehemothRavagerModel> {

    private static final ResourceLocation TEXTURE = BehemothMoon.id("textures/entity/behemoth_ravager.png");
    private static final ResourceLocation GLOW = BehemothMoon.id("textures/entity/behemoth_ravager_glow.png");

    public BehemothRavagerRenderer(EntityRendererProvider.Context context) {
        super(context, new BehemothRavagerModel(context.bakeLayer(BehemothRavagerModel.LAYER)), 1.5F);
        addLayer(new BehemothGlowLayer<>(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(BehemothRavager entity) {
        return TEXTURE;
    }
}
