package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.SelenianEmissaryModel;
import dev.behemothmoon.entity.SelenianEmissary;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** The Selenian Emissary: his eyes, crystals and glyphs glow. */
public class SelenianEmissaryRenderer extends MobRenderer<SelenianEmissary, SelenianEmissaryModel> {

    private static final ResourceLocation TEXTURE = BehemothMoon.id("textures/entity/selenian_emissary.png");
    private static final ResourceLocation GLOW = BehemothMoon.id("textures/entity/selenian_emissary_glow.png");

    public SelenianEmissaryRenderer(EntityRendererProvider.Context context) {
        super(context, new SelenianEmissaryModel(context.bakeLayer(SelenianEmissaryModel.LAYER)), 0.5F);
        addLayer(new BehemothGlowLayer<>(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(SelenianEmissary entity) {
        return TEXTURE;
    }

    /** A being of light: never darker than half brightness. */
    @Override
    protected int getBlockLightLevel(SelenianEmissary entity, BlockPos pos) {
        return Math.max(8, super.getBlockLightLevel(entity, pos));
    }
}
