package dev.behemothmoon.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * v2.32.0 - the Vesh elytra's wings on the back (Alexandre: "des vraies ailes qui se déploient, et un vrai mouvement
 * d'ailes au battement"). Folded along the back at rest (arm down, forearm folded up, membranes gathered), they spread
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
        float beat = flap >= 0 ? Mth.sin(flap * Mth.TWO_PI) : 0;           // down (+) then up (-)
        float breathe = Mth.sin(age * 0.08F) * 0.04F * (1 - k);
        boolean crouch = e.isCrouching();
        for (Side w : new Side[]{left, right}) {
            float s = w.s();
            // root: folded = arm pointing down along the back; spread = arm outward, membrane trailing behind
            w.wing().y = crouch ? 4.0F : 1.0F;
            w.wing().xRot = Mth.lerp(k, 0.22F + (crouch ? 0.5F : 0), 1.38F) + beat * 0.25F;
            w.wing().yRot = s * Mth.lerp(k, 0.35F, 0.12F);
            w.wing().zRot = s * (Mth.lerp(k, 1.2F, -0.12F) + breathe + beat * 0.75F);
            // the forearm folds back up along the arm at rest, opens when gliding
            w.forearm().zRot = -s * Mth.lerp(k, 2.55F, 0.08F) + s * beat * 0.25F;
            w.arm().zRot = s * beat * 0.12F;
            // the fingers close together at rest, fan when open
            w.a().zRot = s * Mth.lerp(k, 0.12F, 0.35F);
            w.b().zRot = s * Mth.lerp(k, 0.2F, 0.85F);
            w.c().zRot = s * Mth.lerp(k, 0.28F, 1.35F);
            // the membranes gather when folded
            float g = Mth.lerp(k, 0.35F, 1.0F);
            w.armSkin().yScale = g;
            w.foreSkin().yScale = g;
            w.tipSkin().yScale = g;
            w.tipSkin().visible = k > 0.2F;
        }
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        root.render(ps, vc, light, overlay, r, g, b, a);
    }
}
