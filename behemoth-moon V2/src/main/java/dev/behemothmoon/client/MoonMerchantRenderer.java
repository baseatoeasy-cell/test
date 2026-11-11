package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.MoonMerchantModel;
import dev.behemothmoon.entity.MoonMerchant;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

public class MoonMerchantRenderer extends MobRenderer<MoonMerchant, MoonMerchantModel> {

    private static final ResourceLocation TEXTURE = BehemothMoon.id("textures/entity/moon_merchant.png");
    private static final ResourceLocation GLOW = BehemothMoon.id("textures/entity/moon_merchant_glow.png");

    public MoonMerchantRenderer(EntityRendererProvider.Context context) {
        super(context, new MoonMerchantModel(context.bakeLayer(MoonMerchantModel.LAYER)), 0.45F);
        addLayer(new BehemothGlowLayer<>(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(MoonMerchant entity) {
        return TEXTURE;
    }

    /** Lit by his own moonlight: never darker than half brightness. */
    @Override
    protected int getBlockLightLevel(MoonMerchant entity, BlockPos pos) {
        return Math.max(8, super.getBlockLightLevel(entity, pos));
    }
}
