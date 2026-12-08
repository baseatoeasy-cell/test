package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.client.glb.Glb;
import dev.behemothmoon.client.glb.GlbCreatureRenderer;
import dev.behemothmoon.client.glb.GlbModels;
import dev.behemothmoon.client.glb.GlbPose;
import dev.behemothmoon.item.PlastronEnvolItem;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * v2.20.0 - draws the Plastron d'Envol de jade on its wearer from the delivered 3D model (plastron and the Jade
 * Dragon's two wings), fixed on the torso: the wings stay folded on the ground (ailes.repliees), open when gliding
 * starts (ailes.deploiement), flex in flight (ailes.plane) and fold back on landing (ailes.repli).
 */
public class PlastronLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private static final String MODEL = "plastron_envol_jade";
    /** Height of the wearer's neck in the model (the torso's top), in blocks. */
    private static final float NECK = 1.5F;

    private static final class Wings {
        GlbPose pose;
        String clip = "ailes.repliees";
        double start;
    }

    private final Map<AbstractClientPlayer, Wings> wings = new WeakHashMap<>();

    public PlastronLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible() || !(player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof PlastronEnvolItem)) {
            return;
        }
        GlbModels.Loaded model = GlbModels.INSTANCE.get(MODEL);
        if (model == null) {
            return;
        }
        Wings w = wings.computeIfAbsent(player, p -> new Wings());
        if (w.pose == null || w.pose.glb() != model.glb) {
            w.pose = new GlbPose(model.glb);
        }
        double now = player.level().getGameTime() + partialTick;
        boolean flying = player.isFallFlying();
        String want = w.clip;
        float t = (float) ((now - w.start) / 20.0);
        Glb.Clip current = model.glb.clips.get(w.clip);
        float duration = current != null ? current.duration : 0.0F;
        if (flying && (w.clip.equals("ailes.repliees") || w.clip.equals("ailes.repli"))) {
            want = "ailes.deploiement";
        } else if (flying && w.clip.equals("ailes.deploiement") && t >= duration) {
            want = "ailes.plane";
        } else if (!flying && (w.clip.equals("ailes.plane") || w.clip.equals("ailes.deploiement"))) {
            want = "ailes.repli";
        } else if (!flying && w.clip.equals("ailes.repli") && t >= duration) {
            want = "ailes.repliees";
        }
        if (!want.equals(w.clip)) {
            w.clip = want;
            w.start = now;
            t = 0.0F;
            current = model.glb.clips.get(want);
            duration = current != null ? current.duration : 0.0F;
        }
        boolean loop = w.clip.equals("ailes.repliees") || w.clip.equals("ailes.plane");
        float time = loop && duration > 0.0F ? t % duration : Math.min(t, duration);
        w.pose.rest();
        if (current != null) {
            w.pose.apply(current, time, 1.0F);
        }
        w.pose.bake();
        poseStack.pushPose();
        getParentModel().body.translateAndRotate(poseStack);
        // model space (y down, face toward -z) to the delivered model (y up, face toward +z, feet at 0)
        poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
        poseStack.translate(0.0F, -NECK, 0.0F);
        GlbCreatureRenderer.draw(model, w.pose, poseStack, buffers, light, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }
}
