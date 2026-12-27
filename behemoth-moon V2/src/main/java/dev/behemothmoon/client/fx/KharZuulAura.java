package dev.behemothmoon.client.fx;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.glb.Glb;
import dev.behemothmoon.client.glb.GlbModels;
import dev.behemothmoon.client.glb.GlbPose;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.kharzuul.KharZuul;
import dev.behemothmoon.kharzuul.Ombre;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * v2.37.0-kharzuul12 (Alexandre: the flames were great square particles, and they hid the body he had been given) - his aura is born
 * from his own silhouette. What the renderer has just drawn of him is drawn once more, plain white, in a small picture of its own; then
 * one sheet lets the fire leave the edge of that shape, in full definition. It never lies over him, and costs one draw.
 */
public final class KharZuulAura {

    static ShaderInstance aura, masque;
    private static TextureTarget forme;
    private static DynamicTexture bruit;
    private static int image;
    private static boolean rate;

    /** coupe: what is further back is gone; droit, gauche: what is further ahead of each arm is gone (KharZuul.portails). */
    private record Morceau(GlbModels.Loaded modele, GlbPose pose, Matrix4f m, float coupe, float droit, float gauche) {
    }

    private static final class Prise {
        int image = -1;
        final List<Morceau> morceaux = new ArrayList<>();
    }

    private static final Map<BehemoonCreature, Prise> PRISES = new WeakHashMap<>();
    /** What is being drawn (its weapons come after it, in the same call). */
    private static Prise courante;

    private KharZuulAura() {
    }

    /** From the renderer: this creature is on this image, in this pose. */
    public static void prendre(BehemoonCreature e, GlbModels.Loaded modele, GlbPose pose, Matrix4f m, float coupe, float droit, float gauche) {
        courante = null;
        if (!(e instanceof KharZuul || e instanceof Ombre) || aura == null || SousPack.ombre()) {
            return;
        }
        Prise p = PRISES.computeIfAbsent(e, x -> new Prise());
        p.image = image;
        p.morceaux.clear();
        p.morceaux.add(new Morceau(modele, pose, new Matrix4f(m), coupe, droit, gauche));
        courante = p;
    }

    /** What it holds belongs to its shape. */
    public static void avec(GlbModels.Loaded modele, GlbPose pose, Matrix4f m) {
        if (courante != null) {
            courante.morceaux.add(new Morceau(modele, pose, new Matrix4f(m), -1.0E9F, 1.0E9F, 1.0E9F));
        }
    }

    public static void fini() {
        courante = null;
    }

    /** One that burns: where the middle of him is, how large he is (1: the King), how strongly, how much of it is black. */
    record Feu(BehemoonCreature e, Vec3 milieu, float taille, float force, float noire, boolean roi) {
    }

    /** The shapes of all those who burn on this image; what it returns are the ones to be drawn. */
    static List<Feu> formes(List<Feu> tous) {
        List<Feu> l = new ArrayList<>();
        for (Feu f : tous) {
            Prise p = PRISES.get(f.e);
            if (p != null && p.image == image && f.force > 0.02F) {
                l.add(f);
            }
        }
        image++;
        if (l.isEmpty() || rate || aura == null || masque == null) {
            return List.of();
        }
        int cadre = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        int[] v = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, v);
        try {
            int w = Math.max(16, v[2] / 2), h = Math.max(16, v[3] / 2);
            if (forme == null) {
                forme = new TextureTarget(w, h, false, Minecraft.ON_OSX);
                forme.setClearColor(0, 0, 0, 0);
            } else if (forme.width != w || forme.height != h) {
                forme.resize(w, h, Minecraft.ON_OSX);
            }
            forme.clear(Minecraft.ON_OSX);
            forme.bindWrite(true);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
            RenderSystem.disableDepthTest();
            RenderSystem.disableCull();
            RenderSystem.setShader(() -> masque);
            PoseStack s = RenderSystem.getModelViewStack();
            s.pushPose();
            s.setIdentity();
            RenderSystem.applyModelViewMatrix();
            for (int c = 0; c < 2; c++) {
                BufferBuilder b = Tesselator.getInstance().getBuilder();
                b.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION);
                for (Feu f : l) {
                    if (f.roi == (c == 0)) {
                        for (Morceau m : PRISES.get(f.e).morceaux) {
                            forme(b, m);
                        }
                    }
                }
                BufferBuilder.RenderedBuffer fini = b.endOrDiscardIfEmpty();
                if (fini != null) {
                    masque.safeGetUniform("Canal").set(c == 0 ? 1.0F : 0.0F, c == 0 ? 0.0F : 1.0F, 0.0F, 0.0F);
                    BufferUploader.drawWithShader(fini);
                }
            }
            s.popPose();
            RenderSystem.applyModelViewMatrix();
            // its reductions: the light in the air is read in them
            RenderSystem.bindTexture(forme.getColorTextureId());
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
            RenderSystem.bindTexture(0);
        } catch (RuntimeException x) {
            rate = true;
            BehemothMoon.LOGGER.warn("[Behemoon] Khar'Zuul's aura is left out: {}", x.toString());
        } finally {
            GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, cadre);
            GlStateManager._viewport(v[0], v[1], v[2], v[3]);
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
        }
        return rate ? List.of() : l;
    }

    private static void forme(BufferBuilder b, Morceau q) {
        Glb glb = q.modele.glb;
        Matrix4f m = q.m;
        float[] x = new float[9];
        int[] bras = q.droit < 1.0E8F || q.gauche < 1.0E8F ? dev.behemothmoon.client.glb.GlbCreatureRenderer.bras(glb) : null;
        for (int k = 0; k < glb.nodes.size(); k++) {
            Glb.Node node = glb.nodes.get(k);
            if (node.mesh < 0) {
                continue;
            }
            float avant = bras == null || bras[k] == 0 ? 1.0E9F : bras[k] == 1 ? q.droit : q.gauche;
            Glb.Mesh mesh = glb.meshes.get(node.mesh);
            for (int p = 0; p < mesh.primitives.size(); p++) {
                float[] pos = q.pose.positions[node.mesh][p];
                int[] idx = mesh.primitives.get(p).indices;
                if (idx.length < 3 || Math.abs(pos[idx[0] * 3] - pos[idx[1] * 3]) + Math.abs(pos[idx[0] * 3 + 1] - pos[idx[1] * 3 + 1]) + Math.abs(pos[idx[0] * 3 + 2] - pos[idx[1] * 3 + 2]) < 1.0E-4F) {
                    continue; // (folded away)
                }
                for (int t = 0; t + 2 < idx.length; t += 3) {
                    if (pos[idx[t] * 3 + 2] < q.coupe && pos[idx[t + 1] * 3 + 2] < q.coupe && pos[idx[t + 2] * 3 + 2] < q.coupe) {
                        continue;
                    }
                    if (pos[idx[t] * 3 + 2] > avant && pos[idx[t + 1] * 3 + 2] > avant && pos[idx[t + 2] * 3 + 2] > avant) {
                        continue;
                    }
                    for (int c = 0; c < 3; c++) {
                        int i = idx[t + c] * 3;
                        float a = pos[i], d = pos[i + 1], e = Math.min(avant, Math.max(q.coupe, pos[i + 2]));
                        x[c * 3] = m.m00() * a + m.m10() * d + m.m20() * e + m.m30();
                        x[c * 3 + 1] = m.m01() * a + m.m11() * d + m.m21() * e + m.m31();
                        x[c * 3 + 2] = m.m02() * a + m.m12() * d + m.m22() * e + m.m32();
                    }
                    // one side of each box is enough for its shape
                    float ux = x[3] - x[0], uy = x[4] - x[1], uz = x[5] - x[2], vx = x[6] - x[0], vy = x[7] - x[1], vz = x[8] - x[2];
                    if ((uy * vz - uz * vy) * x[0] + (uz * vx - ux * vz) * x[1] + (ux * vy - uy * vx) * x[2] > 0) {
                        continue;
                    }
                    b.vertex(x[0], x[1], x[2]).endVertex();
                    b.vertex(x[3], x[4], x[5]).endVertex();
                    b.vertex(x[6], x[7], x[8]).endVertex();
                }
            }
        }
    }

    /** The fire itself. vue: the way the camera is turned; t: seconds. */
    static void dessiner(List<Feu> l, Matrix4f vue, Vec3 oeil, float t) {
        if (l.isEmpty() || rate) {
            return;
        }
        Matrix4f proj = RenderSystem.getProjectionMatrix();
        int[] v = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, v);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> aura);
        RenderSystem.setShaderTexture(0, forme.getColorTextureId());
        RenderSystem.setShaderTexture(1, bruit());
        PoseStack s = RenderSystem.getModelViewStack();
        s.pushPose();
        s.setIdentity();
        RenderSystem.applyModelViewMatrix();
        for (Feu f : l) {
            Vec3 d = f.milieu.subtract(oeil);
            Vector4f c = vue.transform(new Vector4f((float) d.x, (float) d.y, (float) d.z, 1)), h = vue.transform(new Vector4f(0, 1, 0, 0));
            float e = f.taille, pres = -c.z - 2.2F * e;
            if (-c.z < 1.2F * e) {
                continue; // (inside him)
            }
            float[] a = ecran(proj, c), x = ecran(proj, new Vector4f(c.x + 1, c.y, c.z, 1)), y1 = ecran(proj, new Vector4f(c).add(h)), y0 = ecran(proj, new Vector4f(c).sub(h));
            float cx = x[0] - a[0], cy = x[1] - a[1], hx = (y1[0] - y0[0]) / 2 * v[2], hy = (y1[1] - y0[1]) / 2 * v[3], lc = (float) Math.hypot(cx * v[2], cy * v[3]), lh = (float) Math.hypot(hx, hy);
            // seen from right above or below, up is a point: the fire then leaves him towards the top of the screen
            if (lh < 0.55F * lc) {
                hy += 0.55F * lc - lh;
                lh = (float) Math.hypot(hx, hy);
                float k = Math.max(lh, 0.45F * lc) / Math.max(lh, 1.0E-3F);
                hx *= k;
                hy *= k;
            }
            hx /= v[2];
            hy /= v[3];
            aura.safeGetUniform("Temps").set(t);
            aura.safeGetUniform("Teinte").set(KharZuulTeinte.de(Minecraft.getInstance().getFrameTime()));
            aura.safeGetUniform("Ecran").set((float) v[2], (float) v[3]);
            aura.safeGetUniform("Pied").set(a[0] - hx * 4.4F * e, a[1] - hy * 4.4F * e);
            aura.safeGetUniform("Haut").set(hx, hy);
            aura.safeGetUniform("Cote").set(cx, cy);
            aura.safeGetUniform("Canal").set(f.roi ? 1.0F : 0.0F, f.roi ? 0.0F : 1.0F, 0.0F, 0.0F);
            aura.safeGetUniform("Force").set(Math.min(1.45F, f.force));
            aura.safeGetUniform("Echelle").set(e);
            aura.safeGetUniform("Noire").set(f.noire);
            aura.safeGetUniform("Graine").set((f.e.getId() % 17) * 0.231F);
            float z = -Math.max(0.35F, pres), k = z / c.z, r = 10.5F * e * k;
            BufferBuilder b = Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
            b.vertex(c.x * k - r, c.y * k - r, z).endVertex();
            b.vertex(c.x * k + r, c.y * k - r, z).endVertex();
            b.vertex(c.x * k + r, c.y * k + r, z).endVertex();
            b.vertex(c.x * k - r, c.y * k + r, z).endVertex();
            BufferUploader.drawWithShader(b.end());
        }
        s.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
    }

    private static float[] ecran(Matrix4f proj, Vector4f p) {
        Vector4f q = proj.transform(new Vector4f(p));
        float w = Math.max(1.0E-3F, q.w);
        return new float[]{q.x / w * 0.5F + 0.5F, q.y / w * 0.5F + 0.5F};
    }

    // ------------------------------------------------------------------ the noise all his fire is cut in

    private static final int N = 256;
    private static final int[][] COUCHES = {{4, 5, 11}, {4, 5, 31}, {3, 3, 51}, {9, 4, 71}};
    private static final float[][] BORNES = {{0.28F, 0.72F}, {0.42F, 0.92F}, {0.26F, 0.74F}, {0.42F, 0.92F}};

    /** 256 x 256, joining on all sides: r smooth, g ridges, b wide, a fine ridges. Made once, on this machine: nothing to carry in the mod. */
    static int bruit() {
        if (bruit == null) {
            float[][] c = new float[4][N * N];
            for (int k = 0; k < 4; k++) {
                float total = 0;
                for (int o = 0; o < COUCHES[k][1]; o++) {
                    float poids = 1.0F / (1 << o);
                    total += poids;
                    int p = COUCHES[k][0] << o, g = COUCHES[k][2] + o;
                    float[] ax = new float[p * p], ay = new float[p * p];
                    for (int i = 0; i < p * p; i++) {
                        float a = Mth.TWO_PI * KharZuulFx.alea(i, g);
                        ax[i] = (float) Math.cos(a);
                        ay[i] = (float) Math.sin(a);
                    }
                    for (int j = 0; j < N; j++) {
                        for (int i = 0; i < N; i++) {
                            float x = (float) i / N * p, y = (float) j / N * p, fx = x - (int) x, fy = y - (int) y;
                            int x0 = (int) x, y0 = (int) y, x1 = (x0 + 1) % p, y1 = (y0 + 1) % p;
                            float u = fx * fx * fx * (fx * (fx * 6 - 15) + 10), w = fy * fy * fy * (fy * (fy * 6 - 15) + 10);
                            int q00 = x0 + y0 * p, q10 = x1 + y0 * p, q01 = x0 + y1 * p, q11 = x1 + y1 * p;
                            float b0 = Mth.lerp(u, ax[q00] * fx + ay[q00] * fy, ax[q10] * (fx - 1) + ay[q10] * fy), b1 = Mth.lerp(u, ax[q01] * fx + ay[q01] * (fy - 1), ax[q11] * (fx - 1) + ay[q11] * (fy - 1));
                            float v = 1.5F * Mth.lerp(w, b0, b1);
                            c[k][j * N + i] += poids * (k % 2 == 0 ? 0.5F + 0.5F * v : 1 - Math.abs(v) * 1.6F);
                        }
                    }
                }
                for (int i = 0; i < N * N; i++) {
                    c[k][i] = Mth.clamp((c[k][i] / total - BORNES[k][0]) / (BORNES[k][1] - BORNES[k][0]), 0, 1);
                }
            }
            NativeImage im = new NativeImage(N, N, false);
            for (int i = 0; i < N * N; i++) {
                im.setPixelRGBA(i % N, i / N, (int) (c[3][i] * 255 + 0.5F) << 24 | (int) (c[2][i] * 255 + 0.5F) << 16 | (int) (c[1][i] * 255 + 0.5F) << 8 | (int) (c[0][i] * 255 + 0.5F));
            }
            bruit = new DynamicTexture(im);
            RenderSystem.bindTexture(bruit.getId());
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, 33085, 8); // (GL_TEXTURE_MAX_LEVEL)
            GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
            RenderSystem.bindTexture(0);
        }
        return bruit.getId();
    }
}
