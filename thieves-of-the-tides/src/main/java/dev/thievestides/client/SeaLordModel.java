package dev.thievestides.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.thievestides.entity.SeaLordEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/**
 * The Lord of the Seas. Every bone of SeaLordMeshes is posed each frame from the keyframes of SeaLordAnims:
 * a base (idle or guard, blended with the walk and the run by speed), a one-shot action on top (drawing, sheathing,
 * the three cuts), the death, a jolt when hurt, his breathing and where he looks. Then the secondary motion: the six
 * skirts of the coat (three segments each) swing with inertia (SeaLordCloth) and keep clear of the legs, the hair
 * and the beard hang and sway, the epaulettes stay on the shoulders when the arms rise.
 */
public class SeaLordModel extends EntityModel<SeaLordEntity> {
    private final ModelPart root;
    private final ModelPart[] bones;
    private final PartPose[] rest;
    private final Map<String, Integer> index = new HashMap<>();
    private final int n;
    private final float[] base, baseOff, tmp, tmpOff;

    /** One walk cycle (two steps) covers 3.4 blocks, one run cycle 5 blocks: the feet keep to the ground. */
    private static final float WALK_STRIDE = 3.4F, RUN_STRIDE = 5.0F;
    /** Bones of the upper body: while the sabre is out they keep the guard as he walks. */
    private final boolean[] upper;
    private final int pelvis, torso, chest, neck, head, armR, armL, epR, epL, thighR, thighL, sabre, hilt, hairBack, hairLow, beardMid, beardTip, fringeR, fringeL;
    final int[][] panels = new int[6][3];

    public SeaLordModel(ModelPart root) {
        this.root = root;
        n = SeaLordMeshes.BONES.length;
        bones = new ModelPart[n];
        rest = new PartPose[n];
        for (int i = 0; i < n; i++) {
            String parent = SeaLordMeshes.PARENTS[i];
            ModelPart p = parent.isEmpty() ? root : bones[index.get(parent)];
            bones[i] = p.getChild(SeaLordMeshes.BONES[i]);
            rest[i] = bones[i].storePose();
            index.put(SeaLordMeshes.BONES[i], i);
        }
        base = new float[n * 3];
        baseOff = new float[n * 3];
        tmp = new float[n * 3];
        tmpOff = new float[n * 3];
        upper = new boolean[n];
        for (String b : new String[]{"arm_r", "arm_l", "forearm_r", "forearm_l", "hand_r", "hand_l", "fingers_l", "shoulder_r", "shoulder_l"}) upper[index.get(b)] = true;
        pelvis = index.get("pelvis");
        torso = index.get("torso");
        chest = index.get("chest");
        neck = index.get("neck");
        head = index.get("head");
        armR = index.get("arm_r");
        armL = index.get("arm_l");
        epR = index.get("epaulette_r");
        epL = index.get("epaulette_l");
        fringeR = index.get("fringe_r");
        fringeL = index.get("fringe_l");
        thighR = index.get("thigh_r");
        thighL = index.get("thigh_l");
        sabre = index.get("sabre");
        hilt = index.get("hilt_sheathed");
        hairBack = index.get("hair_back");
        hairLow = index.get("hair_low");
        beardMid = index.get("beard_mid");
        beardTip = index.get("beard_tip");
        String[] names = {"front_r", "front_l", "side_r", "side_l", "back_r", "back_l"};
        for (int p = 0; p < 6; p++) for (int k = 0; k < 3; k++) panels[p][k] = index.get("coat_" + names[p] + "_" + k);
    }

    // ------------------------------------------------------------------ keyframes

    /** Samples animation `anim` at tick t into rot/off (bones it does not move stay at zero: the rest pose). */
    static void sample(int anim, float t, float[] rot, float[] off) {
        java.util.Arrays.fill(rot, 0.0F);
        java.util.Arrays.fill(off, 0.0F);
        float[] d = SeaLordAnims.DATA[anim];
        int len = SeaLordAnims.LENGTH[anim];
        if (SeaLordAnims.LOOP[anim]) t = ((t % len) + len) % len;
        int i = 0;
        while (i < d.length) {
            int bone = (int) d[i], kind = (int) d[i + 1], keys = (int) d[i + 2];
            int k0 = i + 3;
            float[] out = kind == 0 ? rot : off;
            int last = k0 + (keys - 1) * 4;
            if (t <= d[k0]) {
                put(out, bone, d[k0 + 1], d[k0 + 2], d[k0 + 3]);
            } else if (t >= d[last]) {
                put(out, bone, d[last + 1], d[last + 2], d[last + 3]);
            } else {
                for (int k = 0; k < keys - 1; k++) {
                    int a = k0 + k * 4, b = a + 4;
                    if (t >= d[a] && t <= d[b]) {
                        float u = (t - d[a]) / Math.max(1.0E-4F, d[b] - d[a]);
                        u = u * u * (3.0F - 2.0F * u);
                        put(out, bone, Mth.lerp(u, d[a + 1], d[b + 1]), Mth.lerp(u, d[a + 2], d[b + 2]), Mth.lerp(u, d[a + 3], d[b + 3]));
                        break;
                    }
                }
            }
            i = k0 + keys * 4;
        }
    }

    private static void put(float[] out, int bone, float x, float y, float z) {
        out[bone * 3] = x;
        out[bone * 3 + 1] = y;
        out[bone * 3 + 2] = z;
    }

    /** base := lerp(base, other, w) (the upper body by wUpper). */
    private void blend(float w, float wUpper) {
        for (int b = 0; b < n; b++) {
            float ww = upper[b] ? wUpper : w;
            if (ww <= 0.0F) continue;
            for (int c = 0; c < 3; c++) {
                int i = b * 3 + c;
                base[i] = Mth.lerp(ww, base[i], tmp[i]);
                baseOff[i] = Mth.lerp(ww, baseOff[i], tmpOff[i]);
            }
        }
    }

    // ------------------------------------------------------------------ posing

    @Override
    public void setupAnim(SeaLordEntity e, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        for (int i = 0; i < n; i++) bones[i].loadPose(rest[i]);
        float partial = age - e.tickCount;
        boolean dying = e.deathTime > 0;
        boolean drawn = e.drawn();

        // base: still (idle, or the guard when the sabre is out), the walk, the run: from how fast he really goes
        SeaLordCloth cloth = e.cloth instanceof SeaLordCloth c ? c : new SeaLordCloth();
        e.cloth = cloth;
        cloth.update(e, age, cloth.lastTwistInput);
        sample(drawn ? SeaLordAnims.STANCE : SeaLordAnims.IDLE, age, base, baseOff);
        float speed = cloth.speed;
        float walkW = Mth.clamp((speed - 0.01F) / 0.05F, 0.0F, 1.0F), runW = Mth.clamp((speed - 0.17F) / 0.08F, 0.0F, 1.0F);
        if (walkW > 0.0F && !dying) {
            sample(SeaLordAnims.WALK, cloth.distance / WALK_STRIDE * SeaLordAnims.LENGTH[SeaLordAnims.WALK], tmp, tmpOff);
            blend(walkW, drawn ? walkW * 0.7F : walkW);
            if (runW > 0.0F) {
                sample(SeaLordAnims.RUN, cloth.distance / RUN_STRIDE * SeaLordAnims.LENGTH[SeaLordAnims.RUN], tmp, tmpOff);
                blend(runW, drawn ? runW * 0.8F : runW);
            }
        }
        // the action under way, then death over everything
        int action = e.action();
        float at = action >= 0 ? e.actionTime(partial) : 0.0F;
        if (action >= 0 && at < SeaLordAnims.LENGTH[action] && !dying) {
            sample(action, at, tmp, tmpOff);
            blend(1.0F, 1.0F);
        }
        if (dying) {
            sample(SeaLordAnims.DEATH, e.deathTime - 1 + partial, tmp, tmpOff);
            blend(1.0F, 1.0F);
        } else if (e.hurtTime > 0) {
            sample(SeaLordAnims.HURT, 10 - e.hurtTime + partial, tmp, tmpOff);
            for (int i = 0; i < n * 3; i++) base[i] += tmp[i];
        }
        for (int b = 0; b < n; b++) {
            ModelPart p = bones[b];
            p.xRot += base[b * 3];
            p.yRot += base[b * 3 + 1];
            p.zRot += base[b * 3 + 2];
            p.x += baseOff[b * 3];
            p.y += baseOff[b * 3 + 1];
            p.z += baseOff[b * 3 + 2];
        }
        if (!dying) {
            // breathing: the chest rises, the shoulders with it
            float breath = Mth.sin(age * 0.065F);
            bones[chest].xRot -= breath * 0.022F;
            bones[index.get("shoulder_r")].zRot -= breath * 0.02F;
            bones[index.get("shoulder_l")].zRot += breath * 0.02F;
            // where he looks: the neck takes a third
            float yaw = Mth.clamp(headYaw, -70.0F, 70.0F) * Mth.DEG_TO_RAD, pitch = Mth.clamp(headPitch, -40.0F, 40.0F) * Mth.DEG_TO_RAD;
            bones[neck].yRot += yaw * 0.35F;
            bones[head].yRot += yaw * 0.65F;
            bones[neck].xRot += pitch * 0.3F;
            bones[head].xRot += pitch * 0.7F;
        }
        // the epaulettes stay level on the shoulders whatever the arms do
        bones[epR].xRot = -base[armR * 3] * 0.75F;
        bones[epR].yRot = -base[armR * 3 + 1] * 0.5F;
        bones[epR].zRot = -base[armR * 3 + 2] * 0.75F;
        bones[epL].xRot = -base[armL * 3] * 0.75F;
        bones[epL].yRot = -base[armL * 3 + 1] * 0.5F;
        bones[epL].zRot = -base[armL * 3 + 2] * 0.75F;
        // the sabre: out of the scabbard from the moment his hand closes on it when drawing, back in it when sheathing
        boolean inHand = drawn;
        if (action == SeaLordEntity.DRAW && at < 9.0F) inHand = false;
        if (action == SeaLordEntity.SHEATHE && at < 19.0F && !dying) inHand = true;
        bones[sabre].visible = inHand;
        bones[hilt].visible = !inHand;

        // ---- secondary motion
        float lean = bones[pelvis].xRot + bones[torso].xRot + bones[chest].xRot + bones[neck].xRot + bones[head].xRot;
        cloth.lastTwistInput = bones[torso].yRot + bones[pelvis].yRot + bones[chest].yRot;
        float time = age / 20.0F;
        // hair and beard hang down whatever the head does, and sway
        bones[hairBack].xRot += -lean * 0.6F + cloth.drag * 0.35F + Mth.sin(time * 1.7F) * 0.025F;
        bones[hairLow].xRot += cloth.drag * 0.25F + Mth.sin(time * 2.3F + 1.0F) * 0.04F;
        bones[hairBack].zRot += cloth.turn * 0.5F;
        bones[beardMid].xRot += -lean * 0.75F + Mth.sin(time * 1.9F) * 0.02F;
        bones[beardTip].xRot += cloth.drag * 0.15F + Mth.sin(time * 2.6F + 0.7F) * 0.035F;
        bones[beardMid].zRot += cloth.turn * 0.4F;
        bones[fringeR].xRot = -bones[epR].xRot - bones[armR].xRot;
        bones[fringeL].xRot = -bones[epL].xRot - bones[armL].xRot;
        // the skirts, then kept clear of the legs
        for (int p = 0; p < 6; p++) {
            for (int k = 0; k < 3; k++) {
                ModelPart s = bones[panels[p][k]];
                float share = k == 0 ? 0.55F : k == 1 ? 0.3F : 0.25F;
                s.xRot += cloth.ax[p] * share + Mth.sin(time * 6.0F - k * 1.2F + p) * 0.04F * Math.min(1.0F, Math.abs(cloth.drag) * 3.0F);
                s.zRot += cloth.az[p] * share;
                if (k == 0) s.xRot -= lean * 0.35F;           // the skirts hang when he leans or kneels
            }
        }
        clearLeg(0, thighR, true);
        clearLeg(1, thighL, true);
        clearLeg(4, thighR, false);
        clearLeg(5, thighL, false);
    }

    /** A front skirt never goes behind the thigh swinging forward, nor a back skirt in front of one swinging back. */
    private void clearLeg(int panel, int thigh, boolean front) {
        ModelPart top = bones[panels[panel][0]], mid = bones[panels[panel][1]];
        float leg = bones[thigh].xRot + bones[pelvis].xRot;
        if (front) {
            float max = leg - 0.12F;
            if (leg < 0.0F && top.xRot > max) {
                float push = top.xRot - max;
                top.xRot = max;
                mid.xRot += push * 0.55F;                     // the lower skirt falls back towards the vertical
            }
        } else {
            float min = leg + 0.12F;
            if (leg > 0.0F && top.xRot < min) {
                float push = min - top.xRot;
                top.xRot = min;
                mid.xRot -= push * 0.55F;
            }
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        root.render(pose, buffer, light, overlay, r, g, b, a);
    }
}
