package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.behemothmoon.BehemothMoon;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.List;

/**
 * v2.38.0 - real fire (Alexandre: "too pale, one would say a filter"): tongues painted in flat colours like the game's own fire
 * (tools/v238/feux.py), standing on any point and turned to the eye, and the billows a dragon spits.
 */
public final class Flammes {
    public static final int FEU = 0, RUBIS = 1, VIOLET = 2, NOIR = 3;
    private static final ResourceLocation FEUILLE = BehemothMoon.id("textures/heritage/flammes.png");

    /** A tongue: its foot, which way it rises, its size, its fire, where it is in its dance. */
    record Langue(Vec3 pied, Vec3 haut, double large, double long_, int feu, double pas, double alpha) {
    }

    private Flammes() {
    }

    /** Draws them all (positions of the world, or of the view when the eye is at zero). */
    static void dessiner(List<Langue> l, MultiBufferSource buffers, Matrix4f m, Vec3 eye, double now) {
        if (l.isEmpty()) {
            return;
        }
        // (a shader pack adds the emissive kinds to what is behind them: over a clear sky a flame would fade, a black one would vanish.
        //  There the flame is first laid down as a solid thing, full lit, and its light comes over it)
        if (BehemoonSky.shaders()) {
            poser(l, buffers.getBuffer(RenderType.entityCutoutNoCull(FEUILLE)), m, eye, now, false);
            List<Langue> clear = l.stream().filter(f -> f.feu != NOIR).toList();
            if (!clear.isEmpty()) {
                poser(clear, buffers.getBuffer(RenderType.entityTranslucentEmissive(FEUILLE, false)), m, eye, now, true);
            }
            return;
        }
        poser(l, buffers.getBuffer(Lumieres.pleine(FEUILLE)), m, eye, now, false); // (v2.38.2: it hides the water behind it)
    }

    // ------------------------------------------------------------------ Korvath's trident (v2.38.2)

    private static final ResourceLocation TRIDENT = BehemothMoon.id("textures/heritage/trident.png");
    /** Its picture (tools/v2382/trident.py), in its own points; its thickness, half of it. */
    static final int LARGE = 44, HAUT = 60;
    private static final double EPAIS = 1.6;
    /** The edge of its outline: x, y of the point, which side. */
    private static int[] contour;

    /** Its foot, and what one of its points is worth to the right, up and to the back. */
    record Trident(Vec3 pied, Vec3 x, Vec3 y, Vec3 z, double alpha) {
    }

    private static int[] contour() {
        if (contour == null) {
            it.unimi.dsi.fastutil.ints.IntArrayList l = new it.unimi.dsi.fastutil.ints.IntArrayList();
            try (var in = net.minecraft.client.Minecraft.getInstance().getResourceManager().open(TRIDENT); var im = com.mojang.blaze3d.platform.NativeImage.read(in)) {
                for (int y = 0; y < HAUT; y++) {
                    for (int x = 0; x < LARGE; x++) {
                        if (im.getPixelRGBA(x, y) >>> 24 < 128) {
                            continue;
                        }
                        for (int s = 0; s < 4; s++) {
                            int a = x + (s == 0 ? -1 : s == 1 ? 1 : 0), b = y + (s == 2 ? -1 : s == 3 ? 1 : 0);
                            if (a < 0 || b < 0 || a >= LARGE || b >= HAUT || im.getPixelRGBA(a, b) >>> 24 < 128) {
                                l.add(x);
                                l.add(y);
                                l.add(s);
                            }
                        }
                    }
                }
            } catch (java.io.IOException | RuntimeException e) {
                BehemothMoon.LOGGER.warn("[Behemoon] Korvath's trident has no outline: {}", e.toString());
            }
            contour = l.toIntArray();
        }
        return contour;
    }

    static void tridents(List<Trident> l, MultiBufferSource buffers, Matrix4f m, Vec3 eye, double now) {
        if (l.isEmpty()) {
            return;
        }
        if (BehemoonSky.shaders()) { // (as for the flames: solid first, its light over it)
            forger(l, buffers.getBuffer(RenderType.entityCutoutNoCull(TRIDENT)), m, eye, now, false);
            forger(l, buffers.getBuffer(RenderType.entityTranslucentEmissive(TRIDENT, false)), m, eye, now, true);
            return;
        }
        forger(l, buffers.getBuffer(Lumieres.pleine(TRIDENT)), m, eye, now, false);
    }

    private static void forger(List<Trident> l, VertexConsumer v, Matrix4f m, Vec3 eye, double now, boolean over) {
        float u = 1F / (LARGE * 8), w = 1F / HAUT;
        int n = Math.floorMod((int) Math.floor(now * 0.28), 8);
        for (Trident t : l) {
            Vec3 o = t.pied.subtract(eye);
            int a = (int) (255 * Mth.clamp(t.alpha, 0, 1) * (over ? 0.5 : 1));
            double e = EPAIS + (over ? 0.12 : 0);
            for (int s = -1; s <= 1; s += 2) {
                Vec3 c = o.add(t.z.scale(e * s)), r = t.x.scale(LARGE / 2.0), h = t.y.scale(HAUT);
                bord(v, m, c.subtract(r), n * LARGE * u, 1, 255, a);
                bord(v, m, c.add(r), (n + 1) * LARGE * u, 1, 255, a);
                bord(v, m, c.add(r).add(h), (n + 1) * LARGE * u, 0, 255, a);
                bord(v, m, c.subtract(r).add(h), n * LARGE * u, 0, 255, a);
            }
            if (over) {
                continue;
            }
            int[] k = contour();
            for (int i = 0; i + 2 < k.length; i += 3) {
                int x = k[i], y = k[i + 1], s = k[i + 2];
                double x0 = x - LARGE / 2.0 + (s == 1 ? 1 : 0), x1 = s < 2 ? x0 : x0 + 1, y0 = HAUT - y - (s == 3 ? 1 : 0), y1 = s < 2 ? y0 - 1 : y0;
                Vec3 p = o.add(t.x.scale(x0)).add(t.y.scale(y0)), q = o.add(t.x.scale(x1)).add(t.y.scale(y1)), d = t.z.scale(EPAIS);
                float uu = (n * LARGE + x + 0.5F) * u, vv = (y + 0.5F) * w;
                int c = s == 2 ? 235 : s == 3 ? 130 : 180;
                bord(v, m, p.subtract(d), uu, vv, c, a);
                bord(v, m, q.subtract(d), uu, vv, c, a);
                bord(v, m, q.add(d), uu, vv, c, a);
                bord(v, m, p.add(d), uu, vv, c, a);
            }
        }
    }

    private static void bord(VertexConsumer v, Matrix4f m, Vec3 p, float u, float t, int c, int a) {
        v.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(c, c, c, a).uv(u, t).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
    }

    private static void poser(List<Langue> l, VertexConsumer v, Matrix4f m, Vec3 eye, double now, boolean over) {
        for (Langue f : l) {
            Vec3 up = f.haut.normalize(), at = f.pied.subtract(eye), side = up.cross(at);
            side = side.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : side.normalize();
            int n = Math.floorMod((int) Math.floor(now * 0.55 + f.pas), 8);
            boolean turned = ((int) (f.pas * 7) & 1) == 0;
            float u0 = f.feu / 4.0F, u1 = u0 + 0.25F, v0 = n / 8.0F, v1 = v0 + 0.125F;
            Vec3 w = side.scale(f.large * (turned ? -0.5 : 0.5)), top = at.add(up.scale(f.long_));
            if (over) {
                Vec3 near = at.normalize().scale(-0.004); // (a hair before the solid one)
                at = at.add(near);
                top = top.add(near);
            }
            int a = (int) (255 * Mth.clamp(f.alpha, 0, 1) * (over ? 0.55 : 1));
            coin(v, m, at.subtract(w), u0, v1, a);
            coin(v, m, at.add(w), u1, v1, a);
            coin(v, m, top.add(w), u1, v0, a);
            coin(v, m, top.subtract(w), u0, v0, a);
        }
    }

    private static void coin(VertexConsumer v, Matrix4f m, Vec3 p, float u, float t, int a) {
        v.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(255, 255, 255, a).uv(u, t).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
    }

    /** A billow of the dragon's fire: white as it leaves, then it swells, tears, reddens and smokes; a wall spreads it. */
    static final class Brasier extends TextureSheetParticle {
        private final SpriteSet sprites;
        private final float size;

        Brasier(ClientLevel l, double x, double y, double z, double dx, double dy, double dz, SpriteSet s) {
            super(l, x, y, z);
            sprites = s;
            xd = dx;
            yd = dy;
            zd = dz;
            size = 0.85F + random.nextFloat() * 0.5F;
            lifetime = 13 + random.nextInt(5);
            friction = 0.965F;
            gravity = -0.02F;
            hasPhysics = true;
            roll = oRoll = random.nextFloat() * Mth.TWO_PI;
            quadSize = 0.12F;
            setSize(0.2F, 0.2F);
            setSpriteFromAge(s);
        }

        @Override
        public void tick() {
            super.tick();
            if (removed) {
                return;
            }
            float f = (float) age / lifetime;
            oRoll = roll;
            roll += 0.10F * (1 - f);
            quadSize = size * (0.14F + 1.25F * (float) Math.sqrt(f));
            setSpriteFromAge(sprites);
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        @Override
        protected int getLightColor(float partial) {
            return LightTexture.FULL_BRIGHT;
        }
    }
}
