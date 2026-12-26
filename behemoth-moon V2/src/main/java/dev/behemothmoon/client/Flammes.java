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
        poser(l, buffers.getBuffer(RenderType.entityTranslucentEmissive(FEUILLE, false)), m, eye, now, false);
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
