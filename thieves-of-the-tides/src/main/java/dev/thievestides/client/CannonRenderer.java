package dev.thievestides.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.thievestides.ThievesTides;
import dev.thievestides.block.PirateCannonBlock;
import dev.thievestides.block.PirateCannonBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/** Draws the barrel of a cannon that has been aimed: turned towards its target, raised, and kicking back when it fires. */
public class CannonRenderer implements BlockEntityRenderer<PirateCannonBlockEntity> {
    public static final ResourceLocation BARREL = ThievesTides.id("block/cannon_barrel");

    public CannonRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(PirateCannonBlockEntity cannon, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = cannon.getBlockState();
        if (!state.hasProperty(PirateCannonBlock.BARREL) || state.getValue(PirateCannonBlock.BARREL)) return;
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(BARREL);
        float recoil = cannon.recoil > 0 ? Mth.sin((cannon.recoil - partialTick) / 10.0F * Mth.PI) * 0.22F : 0.0F;
        pose.pushPose();
        pose.translate(0.5, PirateCannonBlockEntity.PIVOT_Y, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - cannon.getYaw()));
        pose.mulPose(Axis.XP.rotationDegrees(cannon.getPitch()));
        pose.translate(0.0, 0.0, recoil);
        pose.translate(-0.5, -PirateCannonBlockEntity.PIVOT_Y, -0.5);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer()
                .renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null, model, 1.0F, 1.0F, 1.0F, light, overlay);
        pose.popPose();
    }
}
