package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.CrescentCartModel;
import dev.behemothmoon.entity.CrescentCart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The travellers' wheelbarrow: posed like a mob (front toward the explorer), its wheel turning as it rolls. */
public class CrescentCartRenderer extends EntityRenderer<CrescentCart> {

    private static final ResourceLocation TEXTURE = BehemothMoon.id("textures/entity/crescent_cart.png");
    private static final ResourceLocation GLOW = BehemothMoon.id("textures/entity/crescent_cart_glow.png");

    private final CrescentCartModel model;

    public CrescentCartRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new CrescentCartModel(context.bakeLayer(CrescentCartModel.LAYER));
        this.shadowRadius = 0.6F;
    }

    @Override
    public void render(CrescentCart cart, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        float bodyYaw = Mth.rotLerp(partialTick, cart.yRotO, cart.getYRot());
        dev.behemothmoon.entity.CrescentTraveller holder = cart.heldBy();
        if (holder != null) {
            // held: drawn right behind his hands, with his own smoothed position and turn (no lag, no drift); just
            // after he takes the handles, it blends there from where it stood, so it never jumps nor spins
            float blend = cart.attachBlend(partialTick);
            float holderYaw = Mth.rotLerp(partialTick, holder.yBodyRotO, holder.yBodyRot);
            double hx = Mth.lerp(partialTick, holder.xOld, holder.getX());
            double hy = Mth.lerp(partialTick, holder.yOld, holder.getY());
            double hz = Mth.lerp(partialTick, holder.zOld, holder.getZ());
            net.minecraft.world.phys.Vec3 back = net.minecraft.world.phys.Vec3.directionFromRotation(0.0F, holderYaw).scale(-dev.behemothmoon.entity.CrescentCart.DISTANCE);
            double cx = Mth.lerp(partialTick, cart.xOld, cart.getX());
            double cy = Mth.lerp(partialTick, cart.yOld, cart.getY());
            double cz = Mth.lerp(partialTick, cart.zOld, cart.getZ());
            pose.translate((hx + back.x - cx) * blend, (hy - cy) * blend, (hz + back.z - cz) * blend);
            bodyYaw = Mth.rotLerp(blend, bodyYaw, holderYaw);
        }
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0.0F, -1.501F, 0.0F);
        model.setupAnim(cart, 0.0F, 0.0F, cart.tickCount + partialTick, 0.0F, 0.0F);
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY,
                1.0F, 1.0F, 1.0F, 1.0F);
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(GLOW)), 0xF000F0, OverlayTexture.NO_OVERLAY,
                1.0F, 1.0F, 1.0F, 1.0F);
        pose.popPose();
        super.render(cart, yaw, partialTick, pose, buffers, light);
    }

    /** Drawn with its holder: never culled on its own while held. */
    @Override
    public boolean shouldRender(CrescentCart cart, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return cart.heldBy() != null || super.shouldRender(cart, frustum, x, y, z);
    }

    @Override
    public ResourceLocation getTextureLocation(CrescentCart cart) {
        return TEXTURE;
    }
}
