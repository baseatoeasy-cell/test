package dev.behemothmoon.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * v2.32.0 - the Vesh elytra's wings on the back (Alexandre: "des vraies ailes qui se déploient, et un vrai mouvement
 * d'ailes au battement"). Folded along the back at rest (the wrist above the shoulder, forearm and fingers down, membranes gathered), they spread
 * when the wearer glides (in 8 ticks), and beat once, down then up, at each wing beat (12 ticks), with a slight breathing
 * sway. Built by VeshWingsLayers (tools/vesh/wings.py).
 */
public class VeshWingsModel<T extends LivingEntity> extends EntityModel<T> {

    private final ModelPart root;
    private final Side left, right;
    /** Set by the layer before setupAnim: the wing beat's progress (0 to 1, or -1 when none) and the spread (0 to 1). */
    public float flap = -1, spread;

    record Side(int s, ModelPart wing, ModelPart arm, ModelPart armSkin, ModelPart forearm, ModelPart foreSkin, ModelPart a, ModelPart b, ModelPart c, ModelPart tipSkin) {
        static Side of(ModelPart root, String n, int s) {
            ModelPart w = root.getChild(n + "_wing"), arm = w.getChild(n + "_arm"), fore = arm.getChild(n + "_forearm");
            return new Side(s, w, arm, arm.getChild(n + "_arm_skin"), fore, fore.getChild(n + "_fore_skin"),
                    fore.getChild(n + "_finger_a"), fore.getChild(n + "_finger_b"), fore.getChild(n + "_finger_c"), fore.getChild(n + "_finger_b").getChild(n + "_tip_skin"));
        }
    }

    public VeshWingsModel(ModelPart root) {
        this.root = root;
        this.left = Side.of(root, "left", 1);
        this.right = Side.of(root, "right", -1);
    }

    @Override
    public void setupAnim(T e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        float k = Mth.clamp(spread, 0, 1);
        float beat = flap >= 0 ? Mth.sin(flap * Mth.TWO_PI) : 0;           // down stroke (+, toward the chest) then up (-)
        float breathe = Mth.sin(age * 0.08F) * 0.03F * (1 - k);
        for (Side w : new Side[]{left, right}) {
            float s = w.s();
            // folded: the wrist above the shoulder, forearm and fingers down along the back, membranes gathered;
            // spread: the whole wing in the plane of the back, outward (flat in the air when the wearer glides)
            w.wing().y = 1.0F;
            w.wing().xRot = Mth.lerp(k, 0.12F, 0.3F);
            w.wing().yRot = s * beat * 0.7F;
            w.wing().zRot = s * (Mth.lerp(k, -1.2F, -0.12F) + breathe);
            w.forearm().zRot = s * (Mth.lerp(k, 2.72F, 0.3F) + beat * 0.15F);
            w.forearm().yRot = s * Mth.lerp(k, -0.14F, 0.0F);
            w.arm().zRot = 0;
            w.a().zRot = s * Mth.lerp(k, -0.06F, 0.35F);
            w.b().zRot = s * Mth.lerp(k, 0.0F, 0.85F);
            w.c().zRot = s * Mth.lerp(k, 0.06F, 1.35F);
            w.armSkin().yScale = Mth.lerp(k, 0.3F, 1.0F);
            w.foreSkin().yScale = Mth.lerp(k, 0.55F, 1.0F);
            w.tipSkin().yScale = Mth.lerp(k, 0.35F, 1.0F);
            w.tipSkin().visible = true;
        }
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        root.render(ps, vc, light, overlay, r, g, b, a);
    }
}
