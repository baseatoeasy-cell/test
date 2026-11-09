package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.BehemothRavagerMinionModel;
import dev.behemothmoon.entity.BehemothRavagerMinion;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BehemothRavagerMinionRenderer extends MobRenderer<BehemothRavagerMinion, BehemothRavagerMinionModel> {

    private static final ResourceLocation TEXTURE = BehemothMoon.id("textures/entity/behemoth_ravager_minion.png");
    private static final ResourceLocation GLOW = BehemothMoon.id("textures/entity/behemoth_ravager_minion_glow.png");

    public BehemothRavagerMinionRenderer(EntityRendererProvider.Context context) {
        super(context, new BehemothRavagerMinionModel(context.bakeLayer(BehemothRavagerMinionModel.LAYER)), 0.7F);
        addLayer(new BehemothGlowLayer<>(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(BehemothRavagerMinion entity) {
        return TEXTURE;
    }
}
