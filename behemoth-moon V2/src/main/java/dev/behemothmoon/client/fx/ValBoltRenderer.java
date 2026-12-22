package dev.behemothmoon.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.client.glb.GlbCreatureRenderer;
import dev.behemothmoon.client.glb.GlbModels;
import dev.behemothmoon.client.glb.GlbPose;
import dev.behemothmoon.entity.ValBolt;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** v2.35.0 - the archer's arrow and the rider's bolt in flight: the very ones their hands held (cut out of their models). */
public final class ValBoltRenderer extends EntityRenderer<ValBolt> {

    private final GlbPose[] poses = new GlbPose[2];

    public ValBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ValBolt bolt, float yaw, float partial, PoseStack ps, MultiBufferSource buffers, int light) {
        int k = bolt.kind();
        if (k == ValBolt.SHARD) {
            return; // (light: ValSpells)
        }
        GlbModels.Loaded model = GlbModels.INSTANCE.get(k == ValBolt.QUARREL ? "carreau_du_val" : "fleche_du_val");
        if (model == null) {
            return;
        }
        GlbPose pose = poses[k];
        if (pose == null || pose.glb() != model.glb) {
            pose = poses[k] = new GlbPose(model.glb);
            pose.rest();
            pose.bake();
        }
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partial, bolt.yRotO, bolt.getYRot())));
        ps.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partial, bolt.xRotO, bolt.getXRot())));
        GlbCreatureRenderer.draw(model, pose, ps, buffers, light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
        super.render(bolt, yaw, partial, ps, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ValBolt bolt) {
        return net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation();
    }
}
