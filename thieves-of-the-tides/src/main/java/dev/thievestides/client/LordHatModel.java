package dev.thievestides.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.thievestides.ThievesTides;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.DataInputStream;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;

/**
 * The Lord of the Seas' tricorne on a player's (or any humanoid's) head: the triangles of his own hat
 * (models/entity/lord_hat.bin, written by tools/blender/sealord_hat.py, in pixels of the head: pivot at the neck,
 * y down, -z the face), drawn where the wearer's head is (the pose of the model it is worn on).
 */
public class LordHatModel extends HumanoidModel<LivingEntity> {
    private static LordHatModel instance;
    private static float[] tris;            // per vertex: x, y, z, u, v (3 vertices per triangle)
    private HumanoidModel<?> wearer;

    private LordHatModel() {
        super(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F).getRoot().bake(64, 64));
    }

    public static LordHatModel on(HumanoidModel<?> original) {
        if (instance == null) instance = new LordHatModel();
        instance.wearer = original;
        return instance;
    }

    private static float[] tris() {
        if (tris == null) {
            try (InputStream in = Minecraft.getInstance().getResourceManager()
                    .getResourceOrThrow(ThievesTides.id("models/entity/lord_hat.bin")).open();
                 DataInputStream d = new DataInputStream(new GZIPInputStream(in))) {
                int n = d.readInt();
                float[] t = new float[n * 15];
                for (int i = 0; i < t.length; i++) t[i] = d.readFloat();
                tris = t;
            } catch (Exception e) {
                tris = new float[0];
            }
        }
        return tris;
    }

    public static void reload() {
        tris = null;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        HumanoidModel<?> m = wearer != null ? wearer : this;
        if (!m.head.visible && m != this) return;
        float[] t = tris();
        pose.pushPose();
        m.head.translateAndRotate(pose);
        Matrix4f mat = pose.last().pose();
        Matrix3f nm = pose.last().normal();
        Vector3f e1 = new Vector3f(), e2 = new Vector3f();
        for (int i = 0; i + 14 < t.length; i += 15) {
            e1.set(t[i + 5] - t[i], t[i + 6] - t[i + 1], t[i + 7] - t[i + 2]);
            e2.set(t[i + 10] - t[i], t[i + 11] - t[i + 1], t[i + 12] - t[i + 2]);
            Vector3f n = e1.cross(e2);
            if (n.lengthSquared() < 1.0E-12F) continue;
            n.normalize();
            // triangles sent as quads (the last corner twice)
            for (int k = 0; k < 4; k++) {
                int o = i + Math.min(k, 2) * 5;
                vc.vertex(mat, t[o] / 16.0F, t[o + 1] / 16.0F, t[o + 2] / 16.0F).color(r, g, b, a).uv(t[o + 3], t[o + 4])
                        .overlayCoords(overlay).uv2(light).normal(nm, n.x(), n.y(), n.z()).endVertex();
            }
        }
        pose.popPose();
    }
}
