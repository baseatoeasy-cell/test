package dev.thievestides.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.thievestides.entity.SeaLordEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The Lord of the Seas: a skinned polygonal mesh (SeaLordMesh, built in Blender), posed each frame from the keyframes
 * of SeaLordAnims: a base (idle or guard, blended with the walk and the run by speed), a one-shot action on top
 * (drawing, sheathing, the three cuts), the death, a jolt when hurt, his breathing and where he looks. Then the
 * secondary motion: the four skirts of the coat (three segments each) swing with inertia (SeaLordCloth) and keep clear
 * of the legs, the hair and the beard hang and sway, the epaulettes stay on the shoulders when the arms rise.
 * Every bone turns about its head in Minecraft's model axes (z, y, x order), like a ModelPart; the vertices follow
 * their bones with their weights (skinning on the CPU), and each triangle is drawn flat with its own normal.
 */
public class SeaLordModel extends EntityModel<SeaLordEntity> {
    final SeaLordMesh mesh;
    private final int n;
    /** Per bone: the pose of this frame (radians; offsets in pixels) and whether it is drawn. */
    final float[] rot, off;
    final boolean[] shown;
    private final float[] base, baseOff, tmp, tmpOff, tmpV1, tmpOffV1;
    /** The bones of SeaLordAnims (by name) in this mesh. */
    private final int[] animBone;
    private final boolean[] upper;
    private final int palmR, fistR, keg;
    private final int pelvis, torso, chest, neck, head, armR, armL, epR, epL, thighR, thighL, sabre, hilt, hairBack, hairLow, beardMid, beardTip,
            shoulderR, shoulderL;
    final int[][] panels = new int[4][3];
    /** Skinning matrices (3 x 4, row-major, blocks) and the skinned vertices of the last frame, in model space. */
    private final float[] skin, world, skinned;
    private final float[] nrm = new float[3];

    /** One walk cycle (two steps) covers 3.4 blocks, one run cycle 5 blocks: the feet keep to the ground (the stride
     *  between them as he speeds up, SeaLordCloth.phase). */
    static final float WALK_STRIDE = 3.4F, RUN_STRIDE = 5.0F;

    public SeaLordModel(SeaLordMesh mesh) {
        this.mesh = mesh;
        n = mesh.bones();
        rot = new float[n * 3];
        off = new float[n * 3];
        shown = new boolean[n];
        base = new float[n * 3];
        baseOff = new float[n * 3];
        tmp = new float[n * 3];
        tmpOff = new float[n * 3];
        tmpV1 = new float[SeaLordAnims.BONES.length * 3];
        tmpOffV1 = new float[SeaLordAnims.BONES.length * 3];
        animBone = new int[SeaLordAnims.BONES.length];
        for (int i = 0; i < animBone.length; i++) animBone[i] = mesh.bone(SeaLordAnims.BONES[i]);
        upper = new boolean[n];
        for (String b : new String[]{"arm_r", "arm_l", "forearm_r", "forearm_l", "hand_r", "hand_l", "fingers_l", "shoulder_r", "shoulder_l"}) {
            int i = mesh.bone(b);
            if (i >= 0) upper[i] = true;
        }
        pelvis = mesh.bone("pelvis");
        torso = mesh.bone("torso");
        chest = mesh.bone("chest");
        neck = mesh.bone("neck");
        head = mesh.bone("head");
        armR = mesh.bone("arm_r");
        armL = mesh.bone("arm_l");
        epR = mesh.bone("epaulette_r");
        epL = mesh.bone("epaulette_l");
        thighR = mesh.bone("thigh_r");
        thighL = mesh.bone("thigh_l");
        sabre = mesh.bone("sabre");
        hilt = mesh.bone("hilt_sheathed");
        palmR = mesh.bone("palm_r");
        fistR = mesh.bone("fist_r");
        keg = mesh.bone("keg");
        hairBack = mesh.bone("hair_back");
        hairLow = mesh.bone("hair_low");
        beardMid = mesh.bone("beard_mid");
        beardTip = mesh.bone("beard_tip");
        shoulderR = mesh.bone("shoulder_r");
        shoulderL = mesh.bone("shoulder_l");
        String[] names = {"front_r", "front_l", "back_r", "back_l"};
        for (int p = 0; p < 4; p++) for (int k = 0; k < 3; k++) panels[p][k] = mesh.bone("coat_" + names[p] + "_" + k);
        skin = new float[n * 12];
        world = new float[n * 12];
        skinned = new float[mesh.vertices() * 3];
    }

    // ------------------------------------------------------------------ keyframes

    /**
     * Samples animation `anim` at tick t into rot/off (by the bones of SeaLordAnims; zero for bones it leaves alone).
     * One-shot animations: smoothstep between keys (holds and snaps stay crisp). Loops (idle, guard, walk, run): cubic
     * Hermite with Catmull-Rom tangents across the wrap, so the motion never stops at a key (as make_sealord.sample).
     */
    static void sample(int anim, float t, float[] rot, float[] off) {
        java.util.Arrays.fill(rot, 0.0F);
        java.util.Arrays.fill(off, 0.0F);
        float[] d = SeaLordAnims.DATA[anim];
        int len = SeaLordAnims.LENGTH[anim];
        boolean loop = SeaLordAnims.LOOP[anim];
        if (loop) t = ((t % len) + len) % len;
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
                        float h = Math.max(1.0E-4F, d[b] - d[a]);
                        float u = (t - d[a]) / h;
                        if (!loop || keys < 3) {
                            u = u * u * (3.0F - 2.0F * u);
                            put(out, bone, Mth.lerp(u, d[a + 1], d[b + 1]), Mth.lerp(u, d[a + 2], d[b + 2]), Mth.lerp(u, d[a + 3], d[b + 3]));
                            break;
                        }
                        // the keys before and after, across the wrap (the last key repeats the first one)
                        int p = k > 0 ? a - 4 : k0 + (keys - 2) * 4;
                        float tp = k > 0 ? d[p] : d[p] - len;
                        int q = k + 2 < keys ? b + 4 : k0 + (k + 3 - keys) * 4;
                        float tq = k + 2 < keys ? d[q] : d[q] + len;
                        put(out, bone, hermite(d, a, b, p, q, tp, tq, h, u, 1), hermite(d, a, b, p, q, tp, tq, h, u, 2),
                                hermite(d, a, b, p, q, tp, tq, h, u, 3));
                        break;
                    }
                }
            }
            i = k0 + keys * 4;
        }
    }

    /** Component c of the cubic Hermite between keys a and b (tangents from keys p and q, at times tp and tq). */
    private static float hermite(float[] d, int a, int b, int p, int q, float tp, float tq, float h, float u, int c) {
        float u2 = u * u, u3 = u2 * u;
        float m0 = (d[b + c] - d[p + c]) / (d[b] - tp);
        float m1 = (d[q + c] - d[a + c]) / (tq - d[a]);
        return (2 * u3 - 3 * u2 + 1) * d[a + c] + (u3 - 2 * u2 + u) * h * m0 + (-2 * u3 + 3 * u2) * d[b + c] + (u3 - u2) * h * m1;
    }

    private static void put(float[] out, int bone, float x, float y, float z) {
        out[bone * 3] = x;
        out[bone * 3 + 1] = y;
        out[bone * 3 + 2] = z;
    }

    /** Samples into tmp/tmpOff (this mesh's bones). */
    private void sampleMesh(int anim, float t) {
        sample(anim, t, tmpV1, tmpOffV1);
        java.util.Arrays.fill(tmp, 0.0F);
        java.util.Arrays.fill(tmpOff, 0.0F);
        for (int i = 0; i < animBone.length; i++) {
            int b = animBone[i];
            if (b < 0) continue;
            for (int c = 0; c < 3; c++) {
                tmp[b * 3 + c] = tmpV1[i * 3 + c];
                tmpOff[b * 3 + c] = tmpOffV1[i * 3 + c];
            }
        }
    }

    /**
     * From one move to the next (or back to the guard), the pose goes over from where it was instead of jumping: a few
     * ticks inside a chain of cuts, a little longer otherwise. A whole turn (the whirlwind) counts as none.
     */
    private void crossFade(SeaLordEntity e, SeaLordCloth c, int action, float age) {
        if (c.lastBase == null || c.lastBase.length != n * 3) {
            c.lastBase = new float[n * 3];
            c.lastOff = new float[n * 3];
            c.snapBase = new float[n * 3];
            c.snapOff = new float[n * 3];
            c.fadeKey = Long.MIN_VALUE;
        }
        long key = action < 0 ? -1L : ((long) action << 32) | (e.actionStart() & 0xFFFFFFFFL);
        if (key != c.fadeKey) {
            if (c.fadeKey != Long.MIN_VALUE) {
                for (int i = 0; i < n * 3; i++) {
                    float v = c.lastBase[i];
                    c.snapBase[i] = i % 3 == 1 ? v - Mth.TWO_PI * Math.round(v / Mth.TWO_PI) : v;
                    c.snapOff[i] = c.lastOff[i];
                }
                c.fadeFrom = age;
                c.fadeLen = action < 0 ? 6.0F : FAST_FADE.contains(action) ? 3.0F : 5.0F;
            }
            c.fadeKey = key;
        }
        float w = c.fadeLen <= 0.0F ? 1.0F : (age - c.fadeFrom) / c.fadeLen;
        if (w < 1.0F) {
            w = Mth.clamp(w, 0.0F, 1.0F);
            w = w * w * (3.0F - 2.0F * w);
            for (int i = 0; i < n * 3; i++) {
                base[i] = Mth.lerp(w, c.snapBase[i], base[i]);
                baseOff[i] = Mth.lerp(w, c.snapOff[i], baseOff[i]);
            }
        }
        System.arraycopy(base, 0, c.lastBase, 0, n * 3);
        System.arraycopy(baseOff, 0, c.lastOff, 0, n * 3);
    }

    /** The moves that follow on from the one before quickly (the chained cuts, the riposte, the rush and its blow). */
    private static final java.util.Set<Integer> FAST_FADE = java.util.Set.of(SeaLordEntity.ATTACK1, SeaLordEntity.ATTACK2, SeaLordEntity.ATTACK3,
            SeaLordEntity.CUT_DIAG, SeaLordEntity.RIPOSTE, SeaLordEntity.DASH, SeaLordEntity.DASH_HIT);

    /** base := lerp(base, tmp, w) (the upper body by wUpper). */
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
        float partial = age - e.tickCount;
        boolean dying = e.deathTime > 0;
        boolean drawn = e.drawn();

        // base: still (idle, or the guard when the sabre is out), the walk, the run: from how fast he really goes
        SeaLordCloth cloth = e.cloth instanceof SeaLordCloth c ? c : new SeaLordCloth();
        e.cloth = cloth;
        cloth.update(e, age, cloth.lastTwistInput);
        sampleMesh(drawn ? SeaLordAnims.STANCE : SeaLordAnims.IDLE, age);
        System.arraycopy(tmp, 0, base, 0, n * 3);
        System.arraycopy(tmpOff, 0, baseOff, 0, n * 3);
        float speed = cloth.speed;
        float walkW = Mth.clamp((speed - 0.01F) / 0.05F, 0.0F, 1.0F), runW = Mth.clamp((speed - 0.17F) / 0.08F, 0.0F, 1.0F);
        boolean helm = !dying && e.atHelm();
        if (helm) {
            // (V4.4) at the wheel of his flagship: hands on the rim, going round with it as the ship turns
            sampleMesh(SeaLordAnims.HELM, age);
            System.arraycopy(tmp, 0, base, 0, n * 3);
            System.arraycopy(tmpOff, 0, baseOff, 0, n * 3);
            float turn = e.getVehicle() instanceof dev.thievestides.ship.ShipEntity ship ? Mth.clamp(ship.wheelTurn(partial), -1.0F, 1.0F) : 0.0F;
            if (turn > 0.02F) {
                sampleMesh(SeaLordAnims.HELM_STARBOARD, age);
                blend(turn, turn);
            } else if (turn < -0.02F) {
                sampleMesh(SeaLordAnims.HELM_PORT, age);
                blend(-turn, -turn);
            }
            walkW = 0.0F;                       // the ship carries him: he does not walk
        }
        if (walkW > 0.0F && !dying) {
            sampleMesh(SeaLordAnims.WALK, cloth.phase * SeaLordAnims.LENGTH[SeaLordAnims.WALK]);
            blend(walkW, drawn ? walkW * 0.7F : walkW);
            if (runW > 0.0F) {
                sampleMesh(SeaLordAnims.RUN, cloth.phase * SeaLordAnims.LENGTH[SeaLordAnims.RUN]);
                blend(runW, drawn ? runW * 0.8F : runW);
            }
        }
        // the action under way, then death over everything
        int action = e.action();
        float at = action >= 0 ? e.actionTime(partial) : 0.0F;
        if (action >= 0 && !dying) {
            sampleMesh(action, Math.min(at, SeaLordAnims.LENGTH[action]));   // the server ends it (the dash flies on, held)
            blend(1.0F, 1.0F);
        }
        crossFade(e, cloth, action, age);
        if (dying) {
            sampleMesh(SeaLordAnims.DEATH, e.deathTime - 1 + partial);
            blend(1.0F, 1.0F);
        } else if (e.hurtTime > 0) {
            sampleMesh(SeaLordAnims.HURT, 10 - e.hurtTime + partial);
            for (int i = 0; i < n * 3; i++) base[i] += tmp[i];
        }
        System.arraycopy(base, 0, rot, 0, n * 3);
        System.arraycopy(baseOff, 0, off, 0, n * 3);
        java.util.Arrays.fill(shown, true);
        if (!dying) {
            // breathing: the chest rises, the shoulders with it
            float breath = Mth.sin(age * 0.065F);
            rot[chest * 3] -= breath * 0.022F;
            rot[shoulderR * 3 + 2] -= breath * 0.02F;
            rot[shoulderL * 3 + 2] += breath * 0.02F;
            // where he looks: the neck takes a third
            float look = action == SeaLordEntity.DRINK ? 0.0F : 1.0F;     // drinking: the head goes back, not to his foe
            float yaw = Mth.clamp(headYaw, -70.0F, 70.0F) * Mth.DEG_TO_RAD * look, pitch = Mth.clamp(headPitch, -40.0F, 40.0F) * Mth.DEG_TO_RAD * look;
            rot[neck * 3 + 1] += yaw * 0.35F;
            rot[head * 3 + 1] += yaw * 0.65F;
            rot[neck * 3] += pitch * 0.3F;
            rot[head * 3] += pitch * 0.7F;
        }
        // the epaulettes stay level on the shoulders whatever the arms do
        for (int[] ea : new int[][]{{epR, armR}, {epL, armL}}) {
            rot[ea[0] * 3] = -base[ea[1] * 3] * 0.75F;
            rot[ea[0] * 3 + 1] = -base[ea[1] * 3 + 1] * 0.5F;
            rot[ea[0] * 3 + 2] = -base[ea[1] * 3 + 2] * 0.75F;
        }
        // the sabre: out of the scabbard from the moment his hand closes on it when drawing, back in it when sheathing
        boolean inHand = drawn && !helm;
        if (action == SeaLordEntity.DRAW && at < 9.0F) inHand = false;
        if (action == SeaLordEntity.SHEATHE && at < 19.0F && !dying) inHand = true;
        shown[sabre] = inHand;
        shown[hilt] = !inHand;
        if (palmR >= 0) shown[palmR] = !inHand && !helm;    // the right hand open, or closed on the grip (V4.3) or the wheel
        if (fistR >= 0) shown[fistR] = inHand || helm;
        // the rum barrel (V4.4): in his left hand from when it comes round from his back until he throws it away
        if (keg >= 0) shown[keg] = !dying && action == SeaLordEntity.DRINK && at >= 10.5F && at < SeaLordEntity.KEG_THROW_TICK;

        // ---- secondary motion
        float lean = rot[pelvis * 3] + rot[torso * 3] + rot[chest * 3] + rot[neck * 3] + rot[head * 3];
        cloth.lastTwistInput = rot[torso * 3 + 1] + rot[pelvis * 3 + 1] + rot[chest * 3 + 1];
        float time = age / 20.0F;
        // hair and beard hang down whatever the head does, and sway
        rot[hairBack * 3] += -lean * 0.6F + cloth.drag * 0.35F + Mth.sin(time * 1.7F) * 0.025F;
        rot[hairLow * 3] += cloth.drag * 0.25F + Mth.sin(time * 2.3F + 1.0F) * 0.04F;
        rot[hairBack * 3 + 2] += cloth.turn * 0.5F;
        rot[beardMid * 3] += -lean * 0.75F + Mth.sin(time * 1.9F) * 0.02F;
        rot[beardTip * 3] += cloth.drag * 0.15F + Mth.sin(time * 2.6F + 0.7F) * 0.035F;
        rot[beardMid * 3 + 2] += cloth.turn * 0.4F;
        // the skirts, then kept clear of the legs
        for (int p = 0; p < 4; p++) {
            for (int k = 0; k < 3; k++) {
                int s = panels[p][k];
                float share = k == 0 ? 0.55F : k == 1 ? 0.3F : 0.25F;
                rot[s * 3] += cloth.ax[p] * share + Mth.sin(time * 6.0F - k * 1.2F + p) * 0.04F * Math.min(1.0F, Math.abs(cloth.drag) * 3.0F);
                rot[s * 3 + 2] += cloth.az[p] * share;
                if (k == 0) rot[s * 3] -= lean * 0.35F;           // the skirts hang when he leans or kneels
            }
        }
        clearLeg(0, thighR, true);
        clearLeg(1, thighL, true);
        clearLeg(2, thighR, false);
        clearLeg(3, thighL, false);
    }

    /** A front skirt never goes behind the thigh swinging forward, nor a back skirt in front of one swinging back. */
    private void clearLeg(int panel, int thigh, boolean front) {
        int top = panels[panel][0], mid = panels[panel][1];
        float leg = rot[thigh * 3] + rot[pelvis * 3];
        if (front) {
            float max = leg - 0.12F;
            if (leg < 0.0F && rot[top * 3] > max) {
                float push = rot[top * 3] - max;
                rot[top * 3] = max;
                rot[mid * 3] += push * 0.55F;
            }
        } else {
            float min = leg + 0.12F;
            if (leg > 0.0F && rot[top * 3] < min) {
                float push = min - rot[top * 3];
                rot[top * 3] = min;
                rot[mid * 3] -= push * 0.55F;
            }
        }
    }

    // ------------------------------------------------------------------ skinning

    /** The bones' matrices for this pose, then every vertex where its bones take it (model space, blocks). */
    void skin() {
        float[] h = mesh.heads;
        for (int b = 0; b < n; b++) {
            int p = mesh.parents[b];
            float tx = (h[b * 3] - (p >= 0 ? h[p * 3] : 0.0F) + off[b * 3]) / 16.0F;
            float ty = (h[b * 3 + 1] - (p >= 0 ? h[p * 3 + 1] : 0.0F) + off[b * 3 + 1]) / 16.0F;
            float tz = (h[b * 3 + 2] - (p >= 0 ? h[p * 3 + 2] : 0.0F) + off[b * 3 + 2]) / 16.0F;
            // local = T * Rz * Ry * Rx
            float cx = Mth.cos(rot[b * 3]), sx = Mth.sin(rot[b * 3]);
            float cy = Mth.cos(rot[b * 3 + 1]), sy = Mth.sin(rot[b * 3 + 1]);
            float cz = Mth.cos(rot[b * 3 + 2]), sz = Mth.sin(rot[b * 3 + 2]);
            float r00 = cz * cy, r01 = cz * sy * sx - sz * cx, r02 = cz * sy * cx + sz * sx;
            float r10 = sz * cy, r11 = sz * sy * sx + cz * cx, r12 = sz * sy * cx - cz * sx;
            float r20 = -sy, r21 = cy * sx, r22 = cy * cx;
            int o = b * 12;
            if (p < 0) {
                world[o] = r00; world[o + 1] = r01; world[o + 2] = r02; world[o + 3] = tx;
                world[o + 4] = r10; world[o + 5] = r11; world[o + 6] = r12; world[o + 7] = ty;
                world[o + 8] = r20; world[o + 9] = r21; world[o + 10] = r22; world[o + 11] = tz;
            } else {
                int q = p * 12;
                for (int row = 0; row < 3; row++) {
                    float a0 = world[q + row * 4], a1 = world[q + row * 4 + 1], a2 = world[q + row * 4 + 2], a3 = world[q + row * 4 + 3];
                    world[o + row * 4] = a0 * r00 + a1 * r10 + a2 * r20;
                    world[o + row * 4 + 1] = a0 * r01 + a1 * r11 + a2 * r21;
                    world[o + row * 4 + 2] = a0 * r02 + a1 * r12 + a2 * r22;
                    world[o + row * 4 + 3] = a0 * tx + a1 * ty + a2 * tz + a3;
                }
            }
            // skin = world * T(-head)
            float hx = -h[b * 3] / 16.0F, hy = -h[b * 3 + 1] / 16.0F, hz = -h[b * 3 + 2] / 16.0F;
            for (int row = 0; row < 3; row++) {
                int r = o + row * 4;
                skin[r] = world[r];
                skin[r + 1] = world[r + 1];
                skin[r + 2] = world[r + 2];
                skin[r + 3] = world[r] * hx + world[r + 1] * hy + world[r + 2] * hz + world[r + 3];
            }
        }
        float[] pos = mesh.pos, wts = mesh.vWeights;
        short[] bns = mesh.vBones;
        int nv = mesh.vertices();
        for (int v = 0; v < nv; v++) {
            float x = pos[v * 3] / 16.0F, y = pos[v * 3 + 1] / 16.0F, z = pos[v * 3 + 2] / 16.0F;
            float ox = 0, oy = 0, oz = 0;
            for (int k = 0; k < 4; k++) {
                float w = wts[v * 4 + k];
                if (w <= 0.0F) continue;
                int o = bns[v * 4 + k] * 12;
                ox += w * (skin[o] * x + skin[o + 1] * y + skin[o + 2] * z + skin[o + 3]);
                oy += w * (skin[o + 4] * x + skin[o + 5] * y + skin[o + 6] * z + skin[o + 7]);
                oz += w * (skin[o + 8] * x + skin[o + 9] * y + skin[o + 10] * z + skin[o + 11]);
            }
            skinned[v * 3] = ox;
            skinned[v * 3 + 1] = oy;
            skinned[v * 3 + 2] = oz;
        }
    }

    /** Where vertex v is now (model space, blocks). */
    float sx(int v) {
        return skinned[v * 3];
    }

    float sy(int v) {
        return skinned[v * 3 + 1];
    }

    float sz(int v) {
        return skinned[v * 3 + 2];
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        skin();
        draw(pose, buffer, light, overlay, r, g, b, a, false);
    }

    /** The triangles that may glow (eyes, the collar's edge, the blade's crack), with the pose of the last frame. */
    void renderGlow(PoseStack pose, VertexConsumer buffer, float bright, boolean blade) {
        draw(pose, buffer, 0xF000F0, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, bright, bright, bright, 1.0F, true, blade);
    }

    private void draw(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a, boolean glowOnly) {
        draw(pose, buffer, light, overlay, r, g, b, a, glowOnly, true);
    }

    private void draw(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a, boolean glowOnly, boolean blade) {
        Matrix4f m = pose.last().pose();
        Matrix3f nm = pose.last().normal();
        short[] tris = mesh.tris;
        float[] uv = mesh.uvs;
        int nt = mesh.triangles();
        for (int t = 0; t < nt; t++) {
            if (glowOnly && !mesh.glow[t]) continue;
            int vb = mesh.vis[t];
            if (vb >= 0 && !shown[vb]) continue;
            if (glowOnly && !blade && vb == sabre) continue;
            int i0 = tris[t * 3], i1 = tris[t * 3 + 1], i2 = tris[t * 3 + 2];
            float x0 = sx(i0), y0 = sy(i0), z0 = sz(i0);
            float ax = sx(i1) - x0, ay = sy(i1) - y0, az = sz(i1) - z0;
            float bx = sx(i2) - x0, by = sy(i2) - y0, bz = sz(i2) - z0;
            float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
            float len = Mth.sqrt(nx * nx + ny * ny + nz * nz);
            if (len < 1.0E-9F) continue;
            nx /= len;
            ny /= len;
            nz /= len;
            int u = t * 6;
            vertex(buffer, m, nm, i0, uv[u], uv[u + 1], light, overlay, r, g, b, a, nx, ny, nz);
            vertex(buffer, m, nm, i1, uv[u + 2], uv[u + 3], light, overlay, r, g, b, a, nx, ny, nz);
            vertex(buffer, m, nm, i2, uv[u + 4], uv[u + 5], light, overlay, r, g, b, a, nx, ny, nz);
            vertex(buffer, m, nm, i2, uv[u + 4], uv[u + 5], light, overlay, r, g, b, a, nx, ny, nz);    // quads: the last corner twice
        }
    }

    private void vertex(VertexConsumer buffer, Matrix4f m, Matrix3f nm, int v, float u, float w, int light, int overlay, float r, float g, float b, float a,
                        float nx, float ny, float nz) {
        buffer.vertex(m, sx(v), sy(v), sz(v)).color(r, g, b, a).uv(u, w).overlayCoords(overlay).uv2(light).normal(nm, nx, ny, nz).endVertex();
    }

    /** Model-space position (blocks) of the points along the blade, last frame: guard to point. */
    float[] bladeLine() {
        int[] line = mesh.bladeLine;
        float[] out = new float[line.length * 3];
        for (int i = 0; i < line.length; i++) {
            out[i * 3] = sx(line[i]);
            out[i * 3 + 1] = sy(line[i]);
            out[i * 3 + 2] = sz(line[i]);
        }
        return out;
    }

    boolean sabreShown() {
        return shown[sabre];
    }
}
