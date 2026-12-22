package dev.behemothmoon.client.fx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * v2.35.0 - the light the Val's film is drawn with (ChatGPT's lot V3, Source/decor.py and energy.py), in the game: small
 * bright boxes (rings of boxes, stars, prisms, strokes) and soft glows that face the eye. Sizes in sixteenths of a block
 * as in the film, positions in blocks relative to the camera. Two passes: the boxes, then the glows added over them.
 */
public final class LightPart {

    public static final int WHITE = 0xFFFFFF;
    static final float PX = 1.0F / 16.0F;

    private final VertexConsumer solid;
    private final VertexConsumer glow;
    private final Matrix4f view;
    private final Vector3f right;
    private final Vector3f up;
    /** Where the eye is, in the coordinates drawn in. */
    Vec3 eye = Vec3.ZERO;
    /** Fades the whole spell (1 = as in the film). */
    public float fade = 1.0F;

    LightPart(VertexConsumer solid, VertexConsumer glow, Matrix4f view, Vector3f right, Vector3f up) {
        this.solid = solid;
        this.glow = glow;
        this.view = view;
        this.right = right;
        this.up = up;
    }

    /** v2.35.0 - the light left by a blade along its tracks (species file, "trails"), drawn in the model's own frame. */
    public static void trails(com.google.gson.JsonObject trails, dev.behemothmoon.creature.CreatureSpecies species, String clip, float time,
                              com.mojang.blaze3d.vertex.PoseStack ps, net.minecraft.client.renderer.MultiBufferSource buffers) {
        if (!trails.has(clip)) {
            return;
        }
        Matrix4f m = ps.last().pose();
        Matrix4f inv = new Matrix4f(m).invert();
        Vector3f e = inv.transformPosition(new Vector3f());
        LightPart g = new LightPart(buffers.getBuffer(Type.SOLID), buffers.getBuffer(Type.GLOW), m, new Vector3f(1, 0, 0), new Vector3f(0, 1, 0));
        g.eye = new Vec3(e.x, e.y, e.z);
        var o = trails.getAsJsonObject(clip);
        int rgb = o.has("color") ? Integer.parseInt(o.get("color").getAsString(), 16) : 0x9FF3E6;
        for (var w : o.getAsJsonArray("windows")) {
            float a = w.getAsJsonArray().get(0).getAsFloat(), b = w.getAsJsonArray().get(1).getAsFloat();
            if (time < a || time > b + 0.18F) {
                continue;
            }
            String track = clip + "@" + w.getAsJsonArray().get(2).getAsString();
            int n = 14;
            Vec3 prev = null;
            for (int i = 0; i <= n; i++) {
                float t = time - 0.18F * i / n;
                float[] q = t < a || t > b ? null : species.fxAt(track, t);
                Vec3 p = q == null ? null : new Vec3(q[0], q[1], q[2]);
                if (p != null && prev != null) {
                    g.line(i > 3 ? rgb : WHITE, prev, p, 1.5F * (1 - (float) i / n));
                }
                prev = p;
            }
        }
    }

    static float ease(float t, float a, float b) {
        float k = Mth.clamp((t - a) / (b - a), 0.0F, 1.0F);
        return k * k * (3.0F - 2.0F * k);
    }

    static float gate(float t, float a, float b, float c, float d) {
        return ease(t, a, b) * (1.0F - ease(t, c, d));
    }

    static Matrix3f y(float deg) {
        return new Matrix3f().rotateY(deg * Mth.DEG_TO_RAD);
    }

    static Vec3 at(Matrix3f m, float x, float y, float z) {
        Vector3f v = m.transform(new Vector3f(x, y, z)).mul(PX);
        return new Vec3(v.x, v.y, v.z);
    }

    private void corner(VertexConsumer out, Vec3 c, Matrix3f m, float x, float y, float z, int rgb, float a) {
        Vector3f v = m == null ? new Vector3f(x, y, z) : m.transform(new Vector3f(x, y, z));
        out.vertex(view, (float) c.x + v.x, (float) c.y + v.y, (float) c.z + v.z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (255 * Mth.clamp(a * fade, 0, 1))).endVertex();
    }

    private static final int[][] FACES = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};

    /** A bright box (size in sixteenths), turned by m. */
    void box(int rgb, Vec3 c, float sx, float sy, float sz, Matrix3f m) {
        if (sx <= 0.01F || sy <= 0.01F || sz <= 0.01F) {
            return;
        }
        float x = sx * PX / 2, y = sy * PX / 2, z = sz * PX / 2;
        for (int[] f : FACES) {
            for (int i : f) {
                corner(solid, c, m, (i & 1) == 0 ? -x : x, (i & 2) == 0 ? -y : y, (i & 4) == 0 ? -z : z, rgb, 0.92F);
            }
        }
    }

    /** A stroke of light between two points, w sixteenths wide, facing the eye, with a halo. */
    void line(int rgb, Vec3 a, Vec3 b, float w) {
        Vec3 d = b.subtract(a);
        if (w <= 0.005F || d.lengthSqr() < 1.0E-8) {
            return;
        }
        Vec3 mid = a.add(b).scale(0.5);
        Vec3 side = d.cross(mid.subtract(eye));
        side = side.lengthSqr() < 1.0E-10 ? new Vec3(right.x, right.y, right.z) : side.normalize();
        strip(solid, a, b, side.scale(w * PX * 0.5), rgb, 0.95F, 0.95F);
        halo(a, b, side.scale(w * PX * 2.4), rgb, 0.34F);
    }

    private void strip(VertexConsumer out, Vec3 a, Vec3 b, Vec3 s, int rgb, float ka, float kb) {
        corner(out, a.subtract(s), null, 0, 0, 0, rgb, ka);
        corner(out, a.add(s), null, 0, 0, 0, rgb, ka);
        corner(out, b.add(s), null, 0, 0, 0, rgb, kb);
        corner(out, b.subtract(s), null, 0, 0, 0, rgb, kb);
    }

    private void halo(Vec3 a, Vec3 b, Vec3 s, int rgb, float k) {
        for (int q = -1; q <= 1; q += 2) {
            corner(glow, a, null, 0, 0, 0, rgb, k);
            corner(glow, b, null, 0, 0, 0, rgb, k);
            corner(glow, b.add(s.scale(q)), null, 0, 0, 0, rgb, 0);
            corner(glow, a.add(s.scale(q)), null, 0, 0, 0, rgb, 0);
        }
    }

    /** A soft glow of radius r sixteenths, facing the eye. */
    void light(Vec3 p, int rgb, float r, float k) {
        if (k <= 0.01F) {
            return;
        }
        float s = r * PX;
        for (int i = 0; i < 12; i++) {
            float a = i * Mth.TWO_PI / 12, b = (i + 1) * Mth.TWO_PI / 12, h = (a + b) / 2;
            corner(glow, p, null, 0, 0, 0, rgb, 0.5F * k);
            rim(p, a, s, rgb);
            rim(p, h, s, rgb);
            rim(p, b, s, rgb);
        }
    }

    private void rim(Vec3 p, float a, float s, int rgb) {
        float c = Mth.cos(a) * s, n = Mth.sin(a) * s;
        corner(glow, p, null, right.x * c + up.x * n, right.y * c + up.y * n, right.z * c + up.z * n, rgb, 0);
    }

    /** A ring of n small boxes lying flat (or turned by m), radius r and thickness w in sixteenths. */
    void ring(Vec3 p, float r, int rgb, float w, int n, float spin, Matrix3f m) {
        if (r <= 0.05F || w < 0.01F) {
            return;
        }
        for (int i = 0; i < n; i++) {
            Matrix3f q = y((i + 0.5F) * 360F / n + spin);
            if (m != null) {
                q = new Matrix3f(m).mul(q);
            }
            box(rgb, p.add(at(q, 0, 0, r * Mth.cos(Mth.PI / n))), 2 * r * Mth.sin(Mth.PI / n) + 0.03F, w, w, q);
        }
    }

    void star(Vec3 p, float s, int rgb, Matrix3f m) {
        box(rgb, p, s * 0.4F, s * 2, s * 0.4F, m);
        box(rgb, p, s * 1.6F, s * 0.44F, s * 0.43F, m);
        box(rgb, p, s * 0.46F, s * 0.42F, s * 1.39F, m);
    }

    /** Something breaks into light: k 0..1 of its life. */
    void burst(Vec3 o, int rgb, float k, float size, long seed) {
        if (k < 0 || k >= 1) {
            return;
        }
        if (k < 0.55F) {
            star(o, 2.53F * (1 - k / 0.55F) * size, WHITE, y(k * 173));
        }
        light(o, rgb, 15 * Math.max(1, size), (1 - k) * 1.24F);
        RandomSource r = RandomSource.create(seed);
        for (int i = 0; i < 18; i++) {
            Vec3 v = new Vec3(r.nextFloat() * 2 - 1, r.nextFloat() * 1.85 - 0.6, r.nextFloat() * 2 - 1).scale(size * 10 * PX);
            Vec3 q = o.add(v.scale(1 - (1 - k) * (1 - k))).add(0, -k * k * 6 * PX, 0);
            line(i % 4 != 0 ? rgb : WHITE, q, q.add(v.scale((1 - k) * 0.25)), 0.25F * (1 - k) + 0.01F);
        }
    }

    /** A cut selenite prism, sz sixteenths. */
    void gem(Vec3 o, float sz, Matrix3f m, int rgb) {
        if (sz <= 0.02F) {
            return;
        }
        for (int a = -3; a < 4; a++) {
            float w = (1.74F - 0.42F * Math.abs(a)) * sz;
            box(Math.abs(a) < 2 ? rgb : 0x93EAFF, o.add(at(m, 0, a * 0.69F * sz, 0)), w, 0.71F * sz, w, m);
        }
        box(WHITE, o.add(at(m, 0.1F, 0, 0.92F * sz)), 0.24F * sz, 1.82F * sz, 0.16F * sz, m);
    }

    /** A thrown thread of light: its head at t (0..1) of the curve from a to b, its tail behind. */
    void arc(Vec3 a, Vec3 b, float t, int rgb, Vec3 bend, float w) {
        if (t < 0 || t >= 1.46F) {
            return;
        }
        for (int i = 0; i < 16; i++) {
            float x = t - 0.027F * i;
            if (x >= 0 && x <= 1) {
                line(i > 5 ? rgb : WHITE, curve(a, b, bend, x), curve(a, b, bend, Math.min(x + 0.029F, 1)), w * (17 - i) / 13);
            }
        }
        if (t <= 1) {
            star(curve(a, b, bend, t), 1.18F, rgb, y(650 * t));
            light(curve(a, b, bend, t), rgb, 14, 0.55F);
        }
    }

    static Vec3 curve(Vec3 a, Vec3 b, Vec3 bend, float x) {
        return a.add(b.subtract(a).scale(x)).add(bend.scale(Mth.sin(Mth.PI * x)));
    }

    interface Path {
        Vec3 at(float u);
    }

    /** A ribbon drawn along a path up to t, span long, thinning at its tail. */
    void ribbon(Path f, float t, float span, float w, int rgb, int n) {
        for (int i = 0; i < n; i++) {
            float a = t - span * i / n, d = t - span * (i + 1) / n;
            if (d < 0) {
                break;
            }
            line(i > 3 ? rgb : WHITE, f.at(a), f.at(d), w * (1 - (float) i / n));
        }
    }

    // ------------------------------------------------------------------ the two passes

    static final class Type extends RenderType {
        static final RenderType SOLID = create("behemothmoon_light_solid", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1 << 18, false, false,
                CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                        .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        static final RenderType GLOW = create("behemothmoon_light_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1 << 18, false, false,
                CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL)
                        .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false));

        private Type(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
            super(name, format, mode, size, crumbling, sort, setup, clear);
        }
    }
}
