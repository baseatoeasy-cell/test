package dev.thievestides.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.thievestides.ThievesTides;
import dev.thievestides.entity.ThrownKegEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** The Lord of the Seas' thrown rum barrel: the rum barrel block, a little bigger, tumbling end over end. */
public class ThrownKegRenderer extends EntityRenderer<ThrownKegEntity> {
    private final BlockRenderDispatcher blocks;

    public ThrownKegRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        blocks = ctx.getBlockRenderDispatcher();
    }

    @Override
    public void render(ThrownKegEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0.0, 0.5, 0.0);
        pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
        pose.mulPose(Axis.XP.rotationDegrees((e.tickCount + partial) * 19.0F));
        pose.scale(1.15F, 1.15F, 1.15F);
        pose.translate(-0.5, -0.5, -0.5);
        blocks.renderSingleBlock(ThievesTides.RUM_BARREL.get().defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ThrownKegEntity e) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
