package dev.thievestides.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.thievestides.entity.AdmiralEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The Admiral: a skinned polygonal mesh (models/entity/admiral.slm, built in Blender by tools/blender/admiral_model.py
 * and admiral_export.py; read by SeaLordMesh, the same format as the Lord's), posed each frame from AdmiralAnims: a base
 * (idle, or his guard when the sword is out), the walk (the heavy patrol step) or the advance (closing in, sword ready)
 * by how fast he really goes, a one-shot action on top (the draw, the Fangs, the fire moves), the death, a jolt when
 * hurt, his breathing and where he looks. Then the coat (AdmiralCloth): four panels and two empty sleeves, swinging
 * with inertia. An arm raised high takes its shoulder (and the cloth on it) up with it. Skinning on the CPU, every
 * bone turning about its head in Minecraft's model axes (z, y, x), as SeaLordModel.
 */
public class AdmiralModel extends EntityModel<AdmiralEntity> {
    final SeaLordMesh mesh;
    private final int n;
    final float[] rot, off;
    final boolean[] shown;
    private final float[] base, baseOff, tmp, tmpOff, tmpA, tmpOffA;
    private final int[] animBone;
    private final boolean[] upper;
    private final int pelvis, torso, chest, neck, head, armR, armL, shoulderR, shoulderL, thighR, thighL, sabre, hilt, palmR, fistR, cigar, cigarHeld, quill;
    private final int[] bodyBone;
    private final int[] panels = new int[12], sleeves = new int[4];
    private final float[] skin, world, skinned;

    /** One walk cycle (two steps) covers 2.9 blocks, one advance cycle 3.6 (make_admiral: the feet keep to the ground). */
    static final float WALK_STRIDE = 2.9F, ADVANCE_STRIDE = 3.6F;

    public AdmiralModel(SeaLordMesh mesh) {
        this.mesh = mesh;
        n = mesh.bones();
        rot = new float[n * 3];
        off = new float[n * 3];
        shown = new boolean[n];
        base = new float[n * 3];
        baseOff = new float[n * 3];
        tmp = new float[n * 3];
        tmpOff = new float[n * 3];
        tmpA = new float[AdmiralAnims.BONES.length * 3];
        tmpOffA = new float[AdmiralAnims.BONES.length * 3];
        animBone = new int[AdmiralAnims.BONES.length];
        for (int i = 0; i < animBone.length; i++) animBone[i] = mesh.bone(AdmiralAnims.BONES[i]);
        upper = new boolean[n];
        for (String b : new String[]{"arm_r", "arm_l", "forearm_r", "forearm_l", "hand_r", "hand_l", "shoulder_r", "shoulder_l"}) {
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
        shoulderR = mesh.bone("shoulder_r");
        shoulderL = mesh.bone("shoulder_l");
        thighR = mesh.bone("thigh_r");
        thighL = mesh.bone("thigh_l");
        sabre = mesh.bone("sabre");
        hilt = mesh.bone("hilt_sheathed");
        palmR = mesh.bone("palm_r");
        fistR = mesh.bone("fist_r");
        cigar = mesh.bone("cigar");
        cigarHeld = mesh.bone("cigar_held");
        quill = mesh.bone("quill");
        bodyBone = new int[AdmiralPoints.BODY_BONES.length];
        for (int i = 0; i < bodyBone.length; i++) bodyBone[i] = mesh.bone(AdmiralPoints.BODY_BONES[i]);
        for (int p = 0; p < 4; p++) for (int k = 0; k < 3; k++) panels[p * 3 + k] = mesh.bone("coat_" + AdmiralCloth.PANELS[p] + "_" + k);
        for (int s = 0; s < 2; s++) for (int k = 0; k < 2; k++) sleeves[s * 2 + k] = mesh.bone("sleeve_" + (s == 0 ? "r" : "l") + "_" + k);
        skin = new float[n * 12];
        world = new float[n * 12];
        skinned = new float[mesh.vertices() * 3];
    }

    // ------------------------------------------------------------------ keyframes

    /** Samples animation `anim` at tick t (as SeaLordModel.sample: smoothstep for one-shots, Hermite across the wrap for loops). */
    static void sample(int anim, float t, float[] rot, float[] off) {
        java.util.Arrays.fill(rot, 0.0F);
        java.util.Arrays.fill(off, 0.0F);
        float[] d = AdmiralAnims.DATA[anim];
        int len = AdmiralAnims.LENGTH[anim];
        boolean loop = AdmiralAnims.LOOP[anim];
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

    private void sampleMesh(int anim, float t) {
        sample(anim, t, tmpA, tmpOffA);
        java.util.Arrays.fill(tmp, 0.0F);
        java.util.Arrays.fill(tmpOff, 0.0F);
        for (int i = 0; i < animBone.length; i++) {
            int b = animBone[i];
            if (b < 0) continue;
            for (int c = 0; c < 3; c++) {
                tmp[b * 3 + c] = tmpA[i * 3 + c];
                tmpOff[b * 3 + c] = tmpOffA[i * 3 + c];
            }
        }
    }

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

    /** From one move to the next the pose goes over from where it was: 3 ticks inside the Fangs, 5 otherwise, 6 back to the guard. */
    private void crossFade(AdmiralEntity e, AdmiralCloth c, int action, float age) {
        if (c.lastBase == null || c.lastBase.length != n * 3) {
            c.lastBase = new float[n * 3];
            c.lastOff = new float[n * 3];
            c.snapBase = new float[n * 3];
            c.snapOff = new float[n * 3];
            c.fadeKey = Long.MIN_VALUE;
        }
        long key = action < 0 ? -1L - e.deskMode() : ((long) action << 32) | (e.actionStart() & 0xFFFFFFFFL);
        if (key != c.fadeKey) {
            if (c.fadeKey != Long.MIN_VALUE) {
                for (int i = 0; i < n * 3; i++) {
                    float v = c.lastBase[i];
                    c.snapBase[i] = i % 3 == 1 ? v - Mth.TWO_PI * Math.round(v / Mth.TWO_PI) : v;   // after the whole turn
                    c.snapOff[i] = c.lastOff[i];
                }
                c.fadeFrom = age;
                boolean fang = action == AdmiralEntity.BACKHAND || action == AdmiralEntity.SWEEP;
                boolean deskSwitch = action < 0 && e.deskMode() != AdmiralEntity.DESK_NONE;
                c.fadeLen = deskSwitch ? 16.0F : action < 0 ? 6.0F : fang ? 2.0F : 3.5F;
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

    // ------------------------------------------------------------------ posing

    @Override
    public void setupAnim(AdmiralEntity e, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        float partial = age - e.tickCount;
        boolean dying = e.deathTime > 0;
        boolean drawn = e.drawn();
        AdmiralCloth cloth = e.cloth instanceof AdmiralCloth c ? c : new AdmiralCloth();
        e.cloth = cloth;
        double px = Mth.lerp(partial, e.xo, e.getX()), pz = Mth.lerp(partial, e.zo, e.getZ());
        float bodyYaw = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
        float dt = cloth.advance(age, px, pz, bodyYaw, drawn ? ADVANCE_STRIDE : WALK_STRIDE);

        int desk = e.deskMode();
        int baseAnim = desk == AdmiralEntity.DESK_WORK ? AdmiralAnims.SIT_WORK : desk == AdmiralEntity.DESK_SIT ? AdmiralAnims.SIT
                : drawn ? AdmiralAnims.STANCE : AdmiralAnims.IDLE;
        sampleMesh(baseAnim, age);
        System.arraycopy(tmp, 0, base, 0, n * 3);
        System.arraycopy(tmpOff, 0, baseOff, 0, n * 3);
        float speed = cloth.speed;
        float walkW = Mth.clamp((speed - 0.01F) / 0.04F, 0.0F, 1.0F);
        int action = e.action();
        float at = action >= 0 ? e.actionTime(partial) : 0.0F;
        if (walkW > 0.0F && !dying && action < 0 && desk == AdmiralEntity.DESK_NONE) {
            int gait = drawn ? AdmiralAnims.ADVANCE : AdmiralAnims.WALK;
            sampleMesh(gait, cloth.phase * AdmiralAnims.LENGTH[gait]);
            blend(walkW, walkW);
        }
        if (action >= 0 && !dying) {
            sampleMesh(action, Math.min(at, AdmiralAnims.LENGTH[action]));
            blend(1.0F, 1.0F);
        }
        crossFade(e, cloth, dying ? -2 : action, age);
        if (dying) {
            sampleMesh(AdmiralAnims.DEATH, e.deathTime - 1 + partial);
            blend(1.0F, 1.0F);
        } else if (e.hurtTime > 0) {
            sampleMesh(AdmiralAnims.HURT, 10 - e.hurtTime + partial);
            for (int i = 0; i < n * 3; i++) base[i] += tmp[i];
        }
        System.arraycopy(base, 0, rot, 0, n * 3);
        System.arraycopy(baseOff, 0, off, 0, n * 3);
        java.util.Arrays.fill(shown, true);
        if (!dying) {
            float breath = Mth.sin(age * 0.06F);
            rot[chest * 3] -= breath * 0.02F;
            rot[shoulderR * 3 + 2] -= breath * 0.015F;
            rot[shoulderL * 3 + 2] += breath * 0.015F;
            float look = action == AdmiralEntity.INFERNO || action == AdmiralEntity.FLAME_TIDE ? 0.3F
                    : desk == AdmiralEntity.DESK_WORK || action == AdmiralEntity.SIT_DOWN || action == AdmiralEntity.STAND_UP ? 0.25F : 1.0F;
            float yaw = Mth.clamp(headYaw, -70.0F, 70.0F) * Mth.DEG_TO_RAD * look, pitch = Mth.clamp(headPitch, -40.0F, 40.0F) * Mth.DEG_TO_RAD * look;
            rot[neck * 3 + 1] += yaw * 0.35F;
            rot[head * 3 + 1] += yaw * 0.65F;
            rot[neck * 3] += pitch * 0.3F;
            rot[head * 3] += pitch * 0.7F;
        }
        // an arm lifted high takes its shoulder up with it (and the cloth riding on it)
        for (int s = 0; s < 2; s++) {
            int arm = s == 0 ? armR : armL, sh = s == 0 ? shoulderR : shoulderL;
            float u = Mth.clamp((-rot[arm * 3] - 1.1F) / 1.3F, 0.0F, 1.0F);
            u = u * u * (3.0F - 2.0F * u);
            rot[sh * 3 + 2] += (s == 0 ? 0.32F : -0.32F) * u;
        }
        // the sword: in his hand from the moment it leaves the scabbard
        boolean inHand = e.swordInHand(partial) || dying && drawn;
        shown[sabre] = inHand;
        shown[hilt] = !inHand;
        if (palmR >= 0) shown[palmR] = !inHand;
        if (fistR >= 0) shown[fistR] = inHand;
        // the cigar: in his mouth, in his left hand (the second phase), thrown
        int cs = e.cigarState(partial);
        if (cigar >= 0) shown[cigar] = cs == 0;
        if (cigarHeld >= 0) shown[cigarHeld] = cs == 1;
        // his quill: in his hand while he works at his desk
        if (quill >= 0) shown[quill] = desk == AdmiralEntity.DESK_WORK && action < 0;
        // seated (and sitting down, getting up), the coat lies as the animation lays it: no swing
        boolean still = desk != AdmiralEntity.DESK_NONE || action == AdmiralEntity.SIT_DOWN || action == AdmiralEntity.STAND_UP;

        // ---- the coat
        float lean = rot[pelvis * 3] + rot[torso * 3] + rot[chest * 3];
        float twist = rot[pelvis * 3 + 1] + rot[torso * 3 + 1] + rot[chest * 3 + 1];
        double vx = e.getX() - e.xo, vz = e.getZ() - e.zo;
        float yawR = bodyYaw * Mth.DEG_TO_RAD;
        float fwd = (float) (vx * -Mth.sin(yawR) + vz * Mth.cos(yawR));
        cloth.step(dt, Math.max(0.0F, fwd), bodyYaw, twist, lean, rot[armR * 3], rot[armR * 3 + 2], rot[armL * 3], rot[armL * 3 + 2],
                rot[thighR * 3], rot[thighL * 3]);
        float time = age / 20.0F;
        for (int i = 0; i < 12; i++) {
            int b = panels[i];
            if (b < 0) continue;
            if (still) continue;
            rot[b * 3] += cloth.ax[i] + Mth.sin(time * 1.3F + i * 0.9F) * 0.008F;
            rot[b * 3 + 2] += cloth.az[i];
        }
        for (int i = 0; i < 4; i++) {
            int b = sleeves[i];
            if (b < 0) continue;
            if (still) continue;
            rot[b * 3] += cloth.sx[i];
            rot[b * 3 + 2] += cloth.sz[i];
        }
    }

    // ------------------------------------------------------------------ skinning

    void skin() {
        float[] h = mesh.heads;
        for (int b = 0; b < n; b++) {
            int p = mesh.parents[b];
            float tx = (h[b * 3] - (p >= 0 ? h[p * 3] : 0.0F) + off[b * 3]) / 16.0F;
            float ty = (h[b * 3 + 1] - (p >= 0 ? h[p * 3 + 1] : 0.0F) + off[b * 3 + 1]) / 16.0F;
            float tz = (h[b * 3 + 2] - (p >= 0 ? h[p * 3 + 2] : 0.0F) + off[b * 3 + 2]) / 16.0F;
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

    /** Points at rest (pixels, model space, x y z) carried by a bone, where the last pose puts them (blocks). */
    float[] carried(int bone, float[] rest) {
        float[] out = new float[rest.length];
        if (bone < 0) return out;
        int o = bone * 12;
        for (int i = 0; i < rest.length / 3; i++) {
            float x = rest[i * 3] / 16.0F, y = rest[i * 3 + 1] / 16.0F, z = rest[i * 3 + 2] / 16.0F;
            out[i * 3] = skin[o] * x + skin[o + 1] * y + skin[o + 2] * z + skin[o + 3];
            out[i * 3 + 1] = skin[o + 4] * x + skin[o + 5] * y + skin[o + 6] * z + skin[o + 7];
            out[i * 3 + 2] = skin[o + 8] * x + skin[o + 9] * y + skin[o + 10] * z + skin[o + 11];
        }
        return out;
    }

    float[] bladeLine() {
        return carried(sabre, AdmiralPoints.BLADE);
    }

    /** The points the flames come out of in his second phase (model space, blocks). */
    float[] bodyFlames() {
        float[] out = new float[AdmiralPoints.BODY.length];
        float[] one = new float[3];
        for (int i = 0; i < bodyBone.length; i++) {
            System.arraycopy(AdmiralPoints.BODY, i * 3, one, 0, 3);
            float[] p = carried(bodyBone[i], one);
            System.arraycopy(p, 0, out, i * 3, 3);
        }
        return out;
    }

    float[] cigarTip() {
        return carried(cigar, AdmiralPoints.CIGAR_TIP);
    }

    boolean swordShown() {
        return shown[sabre];
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        skin();
        draw(pose, buffer, light, overlay, r, g, b, a, false);
    }

    /** What glows (his eyes, the cigar's tip, the blade's edge and veins, the scabbard's seams), over the last pose. */
    void renderGlow(PoseStack pose, VertexConsumer buffer, float bright) {
        draw(pose, buffer, 0xF000F0, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, bright, bright, bright, 1.0F, true);
    }

    private void draw(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a, boolean glowOnly) {
        Matrix4f m = pose.last().pose();
        Matrix3f nm = pose.last().normal();
        short[] tris = mesh.tris;
        float[] uv = mesh.uvs;
        int nt = mesh.triangles();
        for (int t = 0; t < nt; t++) {
            if (glowOnly && !mesh.glow[t]) continue;
            int vb = mesh.vis[t];
            if (vb >= 0 && !shown[vb]) continue;
            int i0 = tris[t * 3], i1 = tris[t * 3 + 1], i2 = tris[t * 3 + 2];
            float x0 = skinned[i0 * 3], y0 = skinned[i0 * 3 + 1], z0 = skinned[i0 * 3 + 2];
            float ax = skinned[i1 * 3] - x0, ay = skinned[i1 * 3 + 1] - y0, az = skinned[i1 * 3 + 2] - z0;
            float bx = skinned[i2 * 3] - x0, by = skinned[i2 * 3 + 1] - y0, bz = skinned[i2 * 3 + 2] - z0;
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
            vertex(buffer, m, nm, i2, uv[u + 4], uv[u + 5], light, overlay, r, g, b, a, nx, ny, nz);
        }
    }

    private void vertex(VertexConsumer buffer, Matrix4f m, Matrix3f nm, int v, float u, float w, int light, int overlay, float r, float g, float b, float a,
                        float nx, float ny, float nz) {
        buffer.vertex(m, skinned[v * 3], skinned[v * 3 + 1], skinned[v * 3 + 2]).color(r, g, b, a).uv(u, w).overlayCoords(overlay).uv2(light)
                .normal(nm, nx, ny, nz).endVertex();
    }
}
