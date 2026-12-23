package dev.behemothmoon.client.glb;

import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * v2.17.0 - one pose of a GLB: the local TRS of every node (rest values, then the clip's keys), morph weights, the
 * world matrices, and the skinned / rigid vertices of every primitive, in model space (glTF metres = blocks).
 * One instance per entity (no allocation per frame once built).
 */
public final class GlbPose {

    private final Glb glb;

    /** The model this pose belongs to. */
    public Glb glb() {
        return glb;
    }
    /** Per node: tx ty tz, rx ry rz rw, sx sy sz. */
    final float[][] trs;
    final float[][] morph;
    private final Matrix4f[] world;
    private final Matrix4f[][] jointMatrices;
    /** Skinned positions and normals, per mesh, per primitive. */
    public final float[][][] positions;
    public final float[][][] normals;
    private final Quaternionf qa = new Quaternionf();
    private final Quaternionf qb = new Quaternionf();
    private final Matrix4f tmp = new Matrix4f();

    public GlbPose(Glb glb) {
        this.glb = glb;
        int n = glb.nodes.size();
        trs = new float[n][10];
        morph = new float[n][];
        world = new Matrix4f[n];
        for (int i = 0; i < n; i++) {
            world[i] = new Matrix4f();
            Glb.Node node = glb.nodes.get(i);
            int targets = node.mesh >= 0 ? maxTargets(glb.meshes.get(node.mesh)) : 0;
            morph[i] = new float[targets];
        }
        jointMatrices = new Matrix4f[glb.skins.size()][];
        for (int s = 0; s < glb.skins.size(); s++) {
            jointMatrices[s] = new Matrix4f[glb.skins.get(s).joints.length];
            for (int j = 0; j < jointMatrices[s].length; j++) {
                jointMatrices[s][j] = new Matrix4f();
            }
        }
        positions = new float[glb.meshes.size()][][];
        normals = new float[glb.meshes.size()][][];
        for (int m = 0; m < glb.meshes.size(); m++) {
            Glb.Mesh mesh = glb.meshes.get(m);
            positions[m] = new float[mesh.primitives.size()][];
            normals[m] = new float[mesh.primitives.size()][];
            for (int p = 0; p < mesh.primitives.size(); p++) {
                int count = mesh.primitives.get(p).positions.length;
                positions[m][p] = new float[count];
                normals[m][p] = new float[count];
            }
        }
        rest();
    }

    private static int maxTargets(Glb.Mesh mesh) {
        int t = mesh.weights.length;
        for (Glb.Primitive p : mesh.primitives) {
            t = Math.max(t, p.targets.size());
        }
        return t;
    }

    /** Every node back to its rest TRS (and the mesh's default morph weights). */
    public void rest() {
        for (int i = 0; i < trs.length; i++) {
            Glb.Node node = glb.nodes.get(i);
            float[] o = trs[i];
            if (node.matrix != null) {
                Matrix4f m = new Matrix4f().set(node.matrix);
                org.joml.Vector3f t = m.getTranslation(new org.joml.Vector3f());
                org.joml.Vector3f s = m.getScale(new org.joml.Vector3f());
                Quaternionf r = m.getUnnormalizedRotation(new Quaternionf()).normalize();
                o[0] = t.x; o[1] = t.y; o[2] = t.z;
                o[3] = r.x; o[4] = r.y; o[5] = r.z; o[6] = r.w;
                o[7] = s.x; o[8] = s.y; o[9] = s.z;
            } else {
                System.arraycopy(node.t, 0, o, 0, 3);
                System.arraycopy(node.r, 0, o, 3, 4);
                System.arraycopy(node.s, 0, o, 7, 3);
            }
            float[] w = morph[i];
            float[] def = node.weights.length > 0 ? node.weights : node.mesh >= 0 ? glb.meshes.get(node.mesh).weights : new float[0];
            for (int k = 0; k < w.length; k++) {
                w[k] = k < def.length ? def[k] : 0.0F;
            }
        }
    }

    /** Writes the clip's values at this time (seconds) over the current pose; k &lt; 1 blends toward them. */
    /** v2.36.0 - the pose shown, kept to fade from (whatever was under way, a fade included). */
    public float[][] keep(float[][] into) {
        if (into == null || into.length != trs.length) {
            into = new float[trs.length][];
        }
        for (int i = 0; i < trs.length; i++) {
            into[i] = into[i] == null ? trs[i].clone() : into[i];
            System.arraycopy(trs[i], 0, into[i], 0, trs[i].length);
        }
        return into;
    }

    /** Back toward a kept pose: k = 1 is the kept pose, 0 leaves this one. */
    public void toward(float[][] kept, float k) {
        for (int i = 0; i < trs.length && i < kept.length; i++) {
            float[] o = trs[i], a = kept[i];
            for (int c = 0; c < 3; c++) {
                o[c] += (a[c] - o[c]) * k;
            }
            float dot = o[3] * a[3] + o[4] * a[4] + o[5] * a[5] + o[6] * a[6];
            float s = dot < 0 ? -1.0F : 1.0F;
            float n = 0;
            for (int c = 3; c < 7; c++) {
                o[c] += (a[c] * s - o[c]) * k;
                n += o[c] * o[c];
            }
            n = n < 1.0E-8F ? 1.0F : (float) (1.0 / Math.sqrt(n));
            for (int c = 3; c < 7; c++) {
                o[c] *= n;
            }
            for (int c = 7; c < 10 && c < o.length; c++) {
                o[c] += (a[c] - o[c]) * k;
            }
        }
    }

    public void apply(Glb.Clip clip, float time, float k) {
        for (Glb.Channel ch : clip.channels) {
            float[] t = ch.times;
            if (t.length == 0) {
                continue;
            }
            int a = 0;
            int b = 0;
            float f = 0.0F;
            if (time <= t[0]) {
                a = b = 0;
            } else if (time >= t[t.length - 1]) {
                a = b = t.length - 1;
            } else {
                int lo = 0;
                int hi = t.length - 1;
                while (hi - lo > 1) {
                    int mid = (lo + hi) >>> 1;
                    if (t[mid] <= time) {
                        lo = mid;
                    } else {
                        hi = mid;
                    }
                }
                a = lo;
                b = hi;
                f = ch.step ? 0.0F : (time - t[lo]) / Math.max(1.0E-6F, t[hi] - t[lo]);
            }
            float[] v = ch.values;
            int w = ch.width;
            float[] o = trs[ch.node];
            switch (ch.path) {
                case TRANSLATION -> blend3(o, 0, v, a * w, b * w, f, k);
                case SCALE -> blend3(o, 7, v, a * w, b * w, f, k);
                case ROTATION -> {
                    qa.set(v[a * w], v[a * w + 1], v[a * w + 2], v[a * w + 3]);
                    qb.set(v[b * w], v[b * w + 1], v[b * w + 2], v[b * w + 3]);
                    qa.slerp(qb, f).normalize();
                    if (k < 1.0F) {
                        qb.set(o[3], o[4], o[5], o[6]);
                        qb.slerp(qa, k).normalize();
                        qa.set(qb);
                    }
                    o[3] = qa.x;
                    o[4] = qa.y;
                    o[5] = qa.z;
                    o[6] = qa.w;
                }
                case WEIGHTS -> {
                    float[] m = morph[ch.node];
                    for (int i = 0; i < Math.min(w, m.length); i++) {
                        float val = v[a * w + i] + (v[b * w + i] - v[a * w + i]) * f;
                        m[i] += (val - m[i]) * k;
                    }
                }
            }
        }
    }

    private static void blend3(float[] o, int at, float[] v, int a, int b, float f, float k) {
        for (int i = 0; i < 3; i++) {
            float val = v[a + i] + (v[b + i] - v[a + i]) * f;
            o[at + i] += (val - o[at + i]) * k;
        }
    }

    /** v2.35.0 - a node made too small to be seen (what the hand no longer holds). */
    public void shrink(int node) {
        trs[node][7] = trs[node][8] = trs[node][9] = 1.0E-4F;
    }

    /** v2.36.0 - a node at a fraction of its size (what grows on a body). */
    public void grow(int node, float k) {
        for (int i = 7; i < 10; i++) {
            trs[node][i] *= Math.max(1.0E-4F, k);
        }
    }

    /** World matrices of every node, then the vertices of every mesh (skinned, morphed, or carried by their node). */
    public void bake() {
        for (int root : glb.roots) {
            walk(root, null);
        }
        for (int s = 0; s < glb.skins.size(); s++) {
            Glb.Skin skin = glb.skins.get(s);
            for (int j = 0; j < skin.joints.length; j++) {
                jointMatrices[s][j].set(world[skin.joints[j]]).mul(tmp.set(skin.inverseBind[j]));
            }
        }
        for (int i = 0; i < glb.nodes.size(); i++) {
            Glb.Node node = glb.nodes.get(i);
            if (node.mesh < 0) {
                continue;
            }
            Glb.Mesh mesh = glb.meshes.get(node.mesh);
            for (int p = 0; p < mesh.primitives.size(); p++) {
                Glb.Primitive prim = mesh.primitives.get(p);
                float[] outP = positions[node.mesh][p];
                float[] outN = normals[node.mesh][p];
                boolean skinned = node.skin >= 0 && prim.joints != null;
                Matrix4f[] joints = skinned ? jointMatrices[node.skin] : null;
                Matrix4f rigid = world[i];
                float[] mw = morph[i];
                int count = prim.vertexCount();
                for (int v = 0; v < count; v++) {
                    float x = prim.positions[v * 3];
                    float y = prim.positions[v * 3 + 1];
                    float z = prim.positions[v * 3 + 2];
                    for (int t = 0; t < prim.targets.size() && t < mw.length; t++) {
                        float wt = mw[t];
                        if (wt != 0.0F) {
                            float[] d = prim.targets.get(t);
                            x += d[v * 3] * wt;
                            y += d[v * 3 + 1] * wt;
                            z += d[v * 3 + 2] * wt;
                        }
                    }
                    float nx = prim.normals != null ? prim.normals[v * 3] : 0.0F;
                    float ny = prim.normals != null ? prim.normals[v * 3 + 1] : 1.0F;
                    float nz = prim.normals != null ? prim.normals[v * 3 + 2] : 0.0F;
                    float px = 0, py = 0, pz = 0, qx = 0, qy = 0, qz = 0;
                    if (skinned) {
                        for (int c = 0; c < 4; c++) {
                            float w = prim.weights[v * 4 + c];
                            if (w <= 0.0F) {
                                continue;
                            }
                            Matrix4f m = joints[Math.min(prim.joints[v * 4 + c], joints.length - 1)];
                            px += w * (m.m00() * x + m.m10() * y + m.m20() * z + m.m30());
                            py += w * (m.m01() * x + m.m11() * y + m.m21() * z + m.m31());
                            pz += w * (m.m02() * x + m.m12() * y + m.m22() * z + m.m32());
                            qx += w * (m.m00() * nx + m.m10() * ny + m.m20() * nz);
                            qy += w * (m.m01() * nx + m.m11() * ny + m.m21() * nz);
                            qz += w * (m.m02() * nx + m.m12() * ny + m.m22() * nz);
                        }
                    } else {
                        Matrix4f m = rigid;
                        px = m.m00() * x + m.m10() * y + m.m20() * z + m.m30();
                        py = m.m01() * x + m.m11() * y + m.m21() * z + m.m31();
                        pz = m.m02() * x + m.m12() * y + m.m22() * z + m.m32();
                        qx = m.m00() * nx + m.m10() * ny + m.m20() * nz;
                        qy = m.m01() * nx + m.m11() * ny + m.m21() * nz;
                        qz = m.m02() * nx + m.m12() * ny + m.m22() * nz;
                    }
                    float len = (float) Math.sqrt(qx * qx + qy * qy + qz * qz);
                    if (len > 1.0E-6F) {
                        qx /= len;
                        qy /= len;
                        qz /= len;
                    }
                    outP[v * 3] = px;
                    outP[v * 3 + 1] = py;
                    outP[v * 3 + 2] = pz;
                    outN[v * 3] = qx;
                    outN[v * 3 + 1] = qy;
                    outN[v * 3 + 2] = qz;
                }
            }
        }
    }

    private void walk(int index, Matrix4f parent) {
        float[] o = trs[index];
        Matrix4f m = world[index];
        if (parent != null) {
            m.set(parent);
        } else {
            m.identity();
        }
        m.translate(o[0], o[1], o[2]).rotate(qa.set(o[3], o[4], o[5], o[6]).normalize()).scale(o[7], o[8], o[9]);
        for (int child : glb.nodes.get(index).children) {
            walk(child, m);
        }
    }

    /** v2.18.0 - turns a node about one of its local axes, after the clips (pose corrections). */
    public void rotateLocal(int node, float ax, float ay, float az, float angle) {
        if (node < 0 || node >= trs.length || angle == 0.0F) {
            return;
        }
        float[] o = trs[node];
        qa.set(o[3], o[4], o[5], o[6]).mul(qb.identity().rotationAxis(angle, ax, ay, az)).normalize();
        o[3] = qa.x;
        o[4] = qa.y;
        o[5] = qa.z;
        o[6] = qa.w;
    }

    private int[] parents;

    /** Which way a node is turned in the model's space, as the pose stands (before bake). */
    public Quaternionf turned(int node, Quaternionf out) {
        if (parents == null) {
            parents = new int[glb.nodes.size()];
            java.util.Arrays.fill(parents, -1);
            for (int i = 0; i < parents.length; i++) {
                for (int c : glb.nodes.get(i).children) {
                    parents[c] = i;
                }
            }
        }
        out.identity();
        for (int i = node; i >= 0; i = parents[i]) {
            float[] o = trs[i];
            out.premul(qa.set(o[3], o[4], o[5], o[6]).normalize());
        }
        return out;
    }

    /** Turns a node toward a direction given in the model's space, whatever its parents do; k: how much of the way. */
    public void face(int node, Quaternionf to, float k) {
        if (k <= 0.0F) {
            return;
        }
        turned(node, new Quaternionf());
        Quaternionf up = parents[node] < 0 ? new Quaternionf() : turned(parents[node], new Quaternionf());
        Quaternionf local = up.conjugate().mul(to);
        float[] o = trs[node];
        qb.set(o[3], o[4], o[5], o[6]).normalize().slerp(local, Math.min(1.0F, k)).normalize();
        o[3] = qb.x;
        o[4] = qb.y;
        o[5] = qb.z;
        o[6] = qb.w;
    }

    /** v2.34.0 - moves a node in its parent's space, after the clips (the seated Séléniens' boots). */
    public void offset(int node, float x, float y, float z) {
        if (node < 0 || node >= trs.length) {
            return;
        }
        trs[node][0] += x;
        trs[node][1] += y;
        trs[node][2] += z;
    }

    /** v2.36.0 - moves a node in the model's space, wherever its parents have turned (the Chief's freed dragon). */
    public void carry(int node, org.joml.Vector3f by) {
        for (int root : glb.roots) {
            walk(root, null);
        }
        for (int i = 0; i < glb.nodes.size(); i++) {
            for (int c : glb.nodes.get(i).children) {
                if (c == node) {
                    org.joml.Vector3f d = new Matrix4f(world[i]).invert().transformDirection(new org.joml.Vector3f(by));
                    offset(node, d.x, d.y, d.z);
                    return;
                }
            }
        }
    }

    /** World matrix of a node (after bake): anchors for effects (mouth, breath...). */
    public Matrix4f world(int node) {
        return world[node];
    }
}
