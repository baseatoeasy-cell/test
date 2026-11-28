package dev.thievestides.client;

import dev.thievestides.ThievesTides;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDefinition;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

import java.io.DataInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * The Lord of the Seas' tricorne on a player's (or any humanoid's) head: the triangles of his own hat
 * (models/entity/lord_hat.bin, written by tools/blender/sealord_hat.py, in pixels of the head: pivot at the neck,
 * y down, -z the face).
 * <p>
 * The triangles are put in real model cubes of the head part (each face of a cube becomes one triangle: its fourth
 * corner on its third), not drawn by hand: Epic Fight rebuilds worn armour from the cubes of the model, and drew
 * the plain head cube of the old model instead of the hat. Vanilla draws the same cubes.
 */
public class LordHatModel extends HumanoidModel<LivingEntity> {
    /**
     * The hat was cut for the Lord's head (32 pixels from tip to tip): to a player's head (8 wide) it is scaled down to
     * about 18 (a little wider than the head, Alexandre 28/11), its brim (y = -6 in the file) set just under the top of the head (y = -8), so it rests on it.
     */
    private static final float SCALE = 0.56F, BRIM = -6.0F, SEAT = -6.9F;
    private static LordHatModel instance;

    private LordHatModel(ModelPart root) {
        super(root);
    }

    public static LordHatModel on(HumanoidModel<?> original) {
        if (instance == null) instance = new LordHatModel(build());
        return instance;
    }

    public static void reload() {
        instance = null;
    }

    private static float[] tris() {
        try (InputStream in = Minecraft.getInstance().getResourceManager()
                .getResourceOrThrow(ThievesTides.id("models/entity/lord_hat.bin")).open();
             DataInputStream d = new DataInputStream(new GZIPInputStream(in))) {
            int n = d.readInt();
            float[] t = new float[n * 15];
            for (int i = 0; i < t.length; i++) t[i] = d.readFloat();
            for (int i = 0; i < t.length; i += 5) {
                t[i] *= SCALE;
                t[i + 1] = (t[i + 1] - BRIM) * SCALE + SEAT;
                t[i + 2] *= SCALE;
            }
            return t;
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("Lord's hat model missing", e);
            return new float[0];
        }
    }

    /** A humanoid with nothing but the hat, in its head part. */
    private static ModelPart build() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        for (String p : new String[]{"hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"})
            root.addOrReplaceChild(p, CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        ModelPart baked = mesh.getRoot().bake(64, 64);

        float[] t = tris();
        int n = t.length / 15;
        CubeListBuilder b = CubeListBuilder.create();
        for (int i = 0; i < (n + 5) / 6; i++) b.addBox(0, 0, 0, 1, 1, 1);
        List<ModelPart.Cube> cubes = new ArrayList<>();
        int tri = 0;
        Vector3f e1 = new Vector3f(), e2 = new Vector3f();
        for (CubeDefinition def : b.getCubes()) {
            ModelPart.Cube cube = def.bake(64, 64);
            for (ModelPart.Polygon poly : cube.polygons) {
                int i = Math.min(tri, n - 1) * 15;
                boolean real = tri < n;
                tri++;
                for (int k = 0; k < 4; k++) {
                    int o = i + Math.min(k, 2) * 5;
                    // spare faces of the last cube: folded to a point
                    int src = real ? o : i;
                    poly.vertices[k] = new ModelPart.Vertex(t[src], t[src + 1], t[src + 2], t[src + 3], t[src + 4]);
                }
                e1.set(t[i + 5] - t[i], t[i + 6] - t[i + 1], t[i + 7] - t[i + 2]);
                e2.set(t[i + 10] - t[i], t[i + 11] - t[i + 1], t[i + 12] - t[i + 2]);
                e1.cross(e2);
                if (e1.lengthSquared() > 1.0E-12F) e1.normalize();
                else e1.set(0, -1, 0);
                poly.normal.set(e1);
            }
            cubes.add(cube);
        }
        ModelPart head = new ModelPart(cubes, Map.of());
        // the wearer's head pose is copied onto it every frame
        return new ModelPart(List.of(), Map.of(
                "head", head,
                "hat", baked.getChild("hat"),
                "body", baked.getChild("body"),
                "right_arm", baked.getChild("right_arm"),
                "left_arm", baked.getChild("left_arm"),
                "right_leg", baked.getChild("right_leg"),
                "left_leg", baked.getChild("left_leg")));
    }
}
