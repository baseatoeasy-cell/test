package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.BehemothRavagerModel;
import dev.behemothmoon.entity.BehemothRavager;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BehemothRavagerRenderer extends MobRenderer<BehemothRavager, BehemothRavagerModel> {

    private static final ResourceLocation TEXTURE = BehemothMoon.id("textures/entity/behemoth_ravager.png");
    private static final ResourceLocation GLOW = BehemothMoon.id("textures/entity/behemoth_ravager_glow.png");

    private final float scale;

    public BehemothRavagerRenderer(EntityRendererProvider.Context context) {
        this(context, 1.0F);
    }

    /** scale 0.42 = the Ravager Minion (same model, about 1.5 blocks tall). */
    public BehemothRavagerRenderer(EntityRendererProvider.Context context, float scale) {
        super(context, new BehemothRavagerModel(context.bakeLayer(BehemothRavagerModel.LAYER)), 1.5F * scale);
        this.scale = scale;
        addLayer(new BehemothGlowLayer<>(this, GLOW));
    }

    @Override
    protected void scale(BehemothRavager entity, PoseStack poseStack, float partialTick) {
        if (scale != 1.0F) {
            poseStack.scale(scale, scale, scale);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(BehemothRavager entity) {
        return TEXTURE;
    }
}
