package dev.thievestides.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.thievestides.ship.ShipClass;
import dev.thievestides.ship.ShipDesign;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Draws a ship from its block design. The block models are baked once per ship class into a list of quads
 * already moved to their place in the ship (hidden faces removed), then drawn in one pass every frame.
 */
public class ShipRenderer extends EntityRenderer<ShipEntity> {
    private static final Map<ShipClass, List<BakedQuad>> CACHE = new EnumMap<>(ShipClass.class);
    private static final int STRIDE = 8; // ints per vertex in the BLOCK vertex format

    public ShipRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius = 0.0F;
    }

    public static void clearCache() {
        synchronized (CACHE) {
            CACHE.clear();
        }
    }

    private static List<BakedQuad> quads(ShipClass cls) {
        synchronized (CACHE) {
            return CACHE.computeIfAbsent(cls, ShipRenderer::bake);
        }
    }

    private static List<BakedQuad> bake(ShipClass cls) {
        ShipDesign design = ShipDesign.get(cls);
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        RandomSource random = RandomSource.create(42L);
        List<BakedQuad> out = new ArrayList<>();
        for (Map.Entry<BlockPos, BlockState> e : design.blocks.entrySet()) {
            BlockPos pos = e.getKey();
            BlockState state = e.getValue();
            if (state.getRenderShape() != RenderShape.MODEL) continue;
            BakedModel model = dispatcher.getBlockModel(state);
            for (Direction dir : Direction.values()) {
                BlockState neighbour = design.blocks.get(pos.relative(dir));
                if (neighbour != null && neighbour.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
                        && state.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) continue;
                random.setSeed(42L);
                for (BakedQuad q : model.getQuads(state, dir, random, ModelData.EMPTY, null)) out.add(offset(q, pos));
            }
            random.setSeed(42L);
            for (BakedQuad q : model.getQuads(state, null, random, ModelData.EMPTY, null)) out.add(offset(q, pos));
        }
        return out;
    }

    /** Copies a quad, moving its vertices so that the block's centre sits at (x, y + 0.5, z). */
    private static BakedQuad offset(BakedQuad quad, BlockPos pos) {
        int[] v = quad.getVertices().clone();
        float dx = pos.getX() - 0.5F, dy = pos.getY(), dz = pos.getZ() - 0.5F;
        for (int i = 0; i + 2 < v.length; i += STRIDE) {
            v[i] = Float.floatToRawIntBits(Float.intBitsToFloat(v[i]) + dx);
            v[i + 1] = Float.floatToRawIntBits(Float.intBitsToFloat(v[i + 1]) + dy);
            v[i + 2] = Float.floatToRawIntBits(Float.intBitsToFloat(v[i + 2]) + dz);
        }
        return new BakedQuad(v, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade());
    }

    @Override
    public void render(ShipEntity ship, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        ShipDesign design = ship.design();
        float yaw = Mth.rotLerp(partialTick, ship.yRotO, ship.getYRot());
        float time = ship.tickCount + partialTick;
        int sinking = ship.sinkingTicks();

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        // Gentle rocking on the swell.
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.05F) * 1.6F));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(time * 0.037F + 1.3F) * 0.8F));
        double y = -design.draft + Mth.sin(time * 0.06F) * 0.08;
        if (sinking > 0) {
            float s = sinking + partialTick;
            y -= s * 0.09;
            pose.mulPose(Axis.XP.rotationDegrees(Math.min(25.0F, s * 0.3F)));
            pose.mulPose(Axis.ZP.rotationDegrees(Math.min(18.0F, s * 0.2F)));
        }
        if (ship.hitTime() > 0) {
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(ship.hitTime() * 1.7F) * ship.hitTime() * 0.25F));
        }
        pose.translate(0.0, y, 0.0);

        VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
        int overlay = OverlayTexture.NO_OVERLAY;
        PoseStack.Pose last = pose.last();
        for (BakedQuad q : quads(ship.cls)) {
            vc.putBulkData(last, q, 1.0F, 1.0F, 1.0F, light, overlay);
        }
        pose.popPose();
        super.render(ship, entityYaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ShipEntity ship) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
