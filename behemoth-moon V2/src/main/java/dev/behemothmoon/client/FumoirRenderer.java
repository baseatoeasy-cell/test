package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.behemothmoon.farm.Fumoir;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.model.data.ModelData;

/**
 * v2.28.0 - the Fumoir ecarlate's moving parts (Alexandre 14/12): its door swings open on its hinges while someone looks
 * in and shuts after; on the rail, a hook for each of the five lanes, and on it the piece it really holds, darkening as
 * it smokes; the embers of the firebox flicker while it burns.
 */
public class FumoirRenderer implements BlockEntityRenderer<Fumoir.FumoirEntity> {
    public static final ResourceLocation DOOR = new ResourceLocation("behemothmoon", "block/fumoir_porte");
    public static final ResourceLocation HOOK = new ResourceLocation("behemothmoon", "block/fumoir_crochet");

    public FumoirRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(Fumoir.FumoirEntity be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        Direction facing = be.getBlockState().getValue(Fumoir.FumoirBlock.FACING);
        ps.pushPose();
        // the models are drawn facing north: turned about the block's centre to its facing
        ps.translate(0.5, 0.0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-facing.toYRot() + 180.0F));
        ps.translate(-0.5, 0.0, -0.5);
        var renderer = mc.getBlockRenderer().getModelRenderer();
        VertexConsumer cutout = buffers.getBuffer(RenderType.cutout());
        // the door, hinged at x 14/16 in front (z 1/16): up to 115 degrees, eased
        float open = Mth.lerp(pt, be.doorO, be.door);
        open = open * open * (3 - 2 * open);
        ps.pushPose();
        ps.translate(14.0 / 16.0, 0.0, 1.0 / 16.0);
        ps.mulPose(Axis.YP.rotationDegrees(-115.0F * open));
        ps.translate(-14.0 / 16.0, 0.0, -1.0 / 16.0);
        BakedModel door = mc.getModelManager().getModel(DOOR);
        renderer.renderModel(ps.last(), cutout, be.getBlockState(), door, 1.0F, 1.0F, 1.0F, light, overlay, ModelData.EMPTY, RenderType.cutout());
        ps.popPose();
        // the hooks and what hangs on them
        BakedModel hook = mc.getModelManager().getModel(HOOK);
        for (int i = 0; i < Fumoir.LANES; i++) {
            float x = (3.4F + i * 2.3F) / 16.0F;
            ps.pushPose();
            ps.translate(x - 0.5F, 0.0F, 0.0F);
            renderer.renderModel(ps.last(), cutout, be.getBlockState(), hook, 1.0F, 1.0F, 1.0F, light, overlay, ModelData.EMPTY, RenderType.cutout());
            ps.popPose();
            ItemStack s = be.shown(i);
            if (s.isEmpty()) {
                continue;
            }
            float done = be.done[i];
            float tint = 1.0F - 0.38F * done; // the meat darkens as it smokes (to a smoked brown, not black)
            ps.pushPose();
            ps.translate(x, 9.4F / 16.0F, 7.3F / 16.0F);
            // it sways a little, each its own way
            float sway = Mth.sin((be.getLevel().getGameTime() + pt) * 0.05F + i * 1.7F) * 4.0F;
            ps.mulPose(Axis.ZP.rotationDegrees(sway));
            ps.mulPose(Axis.YP.rotationDegrees(90.0F + i * 17.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(-135.0F)); // the piece hangs from its end
            ps.scale(0.42F, 0.42F, 0.42F);
            item(mc, s, tint, ps, buffers, light, overlay, be);
            ps.popPose();
        }
        ps.popPose();
    }

    /** The item's own quads, tinted (vanilla draws items untinted). */
    private static void item(Minecraft mc, ItemStack s, float tint, PoseStack ps, MultiBufferSource buffers, int light, int overlay, Fumoir.FumoirEntity be) {
        BakedModel model = mc.getItemRenderer().getModel(s, be.getLevel(), null, 0);
        model = net.minecraftforge.client.ForgeHooksClient.handleCameraTransforms(ps, model, ItemDisplayContext.FIXED, false);
        ps.translate(-0.5F, -0.5F, -0.5F);
        VertexConsumer vc = buffers.getBuffer(RenderType.cutout());
        RandomSource r = RandomSource.create(42L);
        for (Direction d : Direction.values()) {
            r.setSeed(42L);
            quads(vc, ps, model.getQuads(null, d, r), tint, light, overlay);
        }
        r.setSeed(42L);
        quads(vc, ps, model.getQuads(null, null, r), tint, light, overlay);
    }

    private static void quads(VertexConsumer vc, PoseStack ps, java.util.List<BakedQuad> qs, float tint, int light, int overlay) {
        for (BakedQuad q : qs) {
            vc.putBulkData(ps.last(), q, tint, tint * 0.92F, tint * 0.88F, light, overlay);
        }
    }
}
