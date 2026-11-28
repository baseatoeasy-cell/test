package dev.behemothmoon.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.Boat;

/**
 * The art director's boats (v2.12.0, tools/art_kit2/modeles/bateaux, meshes in MoonBoatMeshes): the bow towards -Z,
 * the chest towards +Z; the paddles stick out sideways (+X on the left, -X on the right) and row as the game's do.
 */
public class MoonBoatModel extends EntityModel<Boat> {

    private final ModelPart hull;
    private final ModelPart leftPaddle;
    private final ModelPart rightPaddle;
    private final ModelPart waterPatch;

    public MoonBoatModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.hull = root.getChild("hull");
        this.leftPaddle = root.getChild("left_paddle");
        this.rightPaddle = root.getChild("right_paddle");
        this.waterPatch = root.getChild("water_patch");
    }

    @Override
    public void setupAnim(Boat boat, float partialTicks, float unused, float unused2, float unused3, float unused4) {
        paddle(boat, 0, leftPaddle, partialTicks, 1.0F);
        paddle(boat, 1, rightPaddle, partialTicks, -1.0F);
    }

    /** The blade dips (about Z) and sweeps towards the stern while in the water (about Y), as the game's paddles. */
    private static void paddle(Boat boat, int side, ModelPart paddle, float partialTicks, float sign) {
        float f = boat.getRowingTime(side, partialTicks);
        paddle.zRot = sign * Mth.clampedLerp((float) Math.PI / 3.0F, (float) Math.PI / 12.0F, (Mth.sin(-f) + 1.0F) / 2.0F);
        paddle.yRot = sign * Mth.clampedLerp(-(float) Math.PI / 4.0F, (float) Math.PI / 4.0F, (Mth.sin(-f + 1.0F) + 1.0F) / 2.0F);
    }

    public ModelPart waterPatch() {
        return waterPatch;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        hull.render(pose, buffer, light, overlay, r, g, b, a);
        leftPaddle.render(pose, buffer, light, overlay, r, g, b, a);
        rightPaddle.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
