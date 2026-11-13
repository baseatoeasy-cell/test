package dev.behemoon.renforceur.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemoon.renforceur.ReinforcerBlockEntity;
import dev.behemoon.renforceur.Renforceur;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.model.data.ModelData;

/** The floating, spinning arcane crystal above the Reinforcer. It flares up after each reinforcement. */
public class ReinforcerRenderer implements BlockEntityRenderer<ReinforcerBlockEntity> {
    public static final ResourceLocation CORE_MODEL = new ResourceLocation(Renforceur.MODID, "block/reinforcer_core");

    public ReinforcerRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(ReinforcerBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null) return;
        long gameTime = be.getLevel().getGameTime();
        float time = gameTime + partialTick;
        float flash = be.flashAmount(gameTime, partialTick);
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(CORE_MODEL);

        float spin = time * 2.5F + flash * flash * 720.0F;
        float bob = Mth.sin(time * 0.08F) * 0.07F;
        float scale = 1.0F + flash * 0.7F;

        pose.pushPose();
        pose.translate(0.5, 1.4 + bob + flash * 0.25, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        pose.mulPose(Axis.ZP.rotationDegrees(45.0F));
        pose.mulPose(Axis.XP.rotationDegrees(35.264F));
        pose.scale(scale, scale, scale);
        pose.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(RenderType.cutout()), null, model, 1.0F, 1.0F, 1.0F,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, RenderType.cutout());
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
