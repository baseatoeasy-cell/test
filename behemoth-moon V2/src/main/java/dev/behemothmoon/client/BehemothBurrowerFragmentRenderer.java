package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.BehemothBurrowerFragmentModel;
import dev.behemothmoon.entity.BehemothBurrowerFragment;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BehemothBurrowerFragmentRenderer extends MobRenderer<BehemothBurrowerFragment, BehemothBurrowerFragmentModel> {

    private static final ResourceLocation TEXTURE = BehemothMoon.id("textures/entity/behemoth_burrower_fragment.png");
    private static final ResourceLocation GLOW = BehemothMoon.id("textures/entity/behemoth_burrower_fragment_glow.png");

    public BehemothBurrowerFragmentRenderer(EntityRendererProvider.Context context) {
        super(context, new BehemothBurrowerFragmentModel(context.bakeLayer(BehemothBurrowerFragmentModel.LAYER)), 0.35F);
        addLayer(new BehemothGlowLayer<>(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(BehemothBurrowerFragment entity) {
        return TEXTURE;
    }
}
