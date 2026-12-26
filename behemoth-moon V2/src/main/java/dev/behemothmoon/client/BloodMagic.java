package dev.behemothmoon.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.registry.ModParticles;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * v2.26.0 - Ysmera's blood magic drawn as light (Alexandre: "more spectacular, not basic Minecraft particles"): a runic
 * seal that draws itself on the ground and turns, rings of light that spread, a beam with a white-hot core, runes that
 * rise, glows and sparks - all added to the scene (additive blending, full bright). The Legion's shield throws golden
 * sparks and a ring when it stops a blow.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BloodMagic {

    private BloodMagic() {
    }

    /** Light added to the scene: it glows over the dark (no depth write). */
    static final ParticleRenderType LIGHT = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder b, TextureManager tm) {
            RenderSystem.depthMask(false);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            RenderSystem.disableCull();
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public void end(Tesselator t) {
            t.end();
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(true);
        }

        @Override
        public String toString() {
            return "behemothmoon:light";
        }
    };

    @SubscribeEvent
    public static void onRegister(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.LUEUR_SANG.get(), s -> glow(s, 0.95F, 0.10F, 0.06F, 0.30F, 16));
        event.registerSpriteSet(ModParticles.ECLAT_SANG.get(), s -> glow(s, 1.0F, 0.45F, 0.25F, 0.12F, 12));
        event.registerSpriteSet(ModParticles.ETINCELLE.get(), s -> glow(s, 1.0F, 0.80F, 0.35F, 0.10F, 9));
        event.registerSpriteSet(ModParticles.RUNE_SANG.get(), s -> (t, l, x, y, z, dx, dy, dz) -> new Rune(l, x, y, z, dx, dy, dz, s));
        event.registerSpriteSet(ModParticles.SCEAU_SANG.get(), s -> (t, l, x, y, z, dx, dy, dz) -> new Seal(l, x, y, z, dx, dy, dz, s));
        event.registerSpriteSet(ModParticles.ANNEAU_SANG.get(), s -> (t, l, x, y, z, dx, dy, dz) -> new Ring(l, x, y, z, dx, dy, dz, s, 0.95F, 0.12F, 0.06F));
        event.registerSpriteSet(ModParticles.ANNEAU_OR.get(), s -> (t, l, x, y, z, dx, dy, dz) -> new Ring(l, x, y, z, dx, dy, dz, s, 1.0F, 0.78F, 0.35F));
        event.registerSpriteSet(ModParticles.RAYON_SANG.get(), s -> (t, l, x, y, z, dx, dy, dz) -> new Beam(l, x, y, z, dx, dy, dz, s));
        event.registerSpriteSet(ModParticles.FLAMME_DRAKE.get(), s -> (t, l, x, y, z, dx, dy, dz) -> new Flame(l, x, y, z, dx, dy, dz, s));
        event.registerSpriteSet(ModParticles.BRASIER.get(), s -> (t, l, x, y, z, dx, dy, dz) -> new Flammes.Brasier(l, x, y, z, dx, dy, dz, s));
        event.registerSpriteSet(ModParticles.BRAISE.get(), s -> glow(s, 1.0F, 0.55F, 0.15F, 0.08F, 22));
        event.registerSpriteSet(ModParticles.KHAR_OR.get(), s -> khar(s, 1.0F, 0.80F, 0.36F, 0.34F, 14));
        event.registerSpriteSet(ModParticles.KHAR_BRAISE.get(), s -> khar(s, 1.0F, 0.46F, 0.12F, 0.32F, 18));
        event.registerSpriteSet(ModParticles.KHAR_CENDRE.get(), s -> khar(s, 0.40F, 0.37F, 0.40F, 0.24F, 22));
        event.registerSpriteSet(ModParticles.KHAR_ROUGE.get(), s -> khar(s, 1.0F, 0.17F, 0.06F, 0.42F, 18));
    }

    /**
     * v2.27.0 - a puff of the Drake's fire: white-hot as it leaves the mouth, orange, red, then a dark wisp; it swells
     * as it goes (Alexandre: "more impressive than plain particles").
     */
    static class Flame extends Glow {
        Flame(ClientLevel l, double x, double y, double z, double dx, double dy, double dz, SpriteSet s) {
            super(l, x, y, z, dx, dy, dz, s, 1.0F, 0.9F, 0.6F, 0.45F, 14);
            friction = 0.94F;
            roll = random.nextFloat() * Mth.TWO_PI;
            oRoll = roll;
        }

        @Override
        public void tick() {
            super.tick();
            float f = (float) age / lifetime;
            oRoll = roll;
            roll += 0.08F;
            quadSize = 0.45F * (1.0F + 4.5F * f);
            if (f < 0.25F) {
                float k = f / 0.25F;
                rCol = 1.0F;
                gCol = 0.92F - 0.37F * k;
                bCol = 0.65F - 0.5F * k;
            } else if (f < 0.65F) {
                float k = (f - 0.25F) / 0.4F;
                rCol = 1.0F - 0.15F * k;
                gCol = 0.55F - 0.4F * k;
                bCol = 0.15F - 0.1F * k;
            } else {
                float k = (f - 0.65F) / 0.35F;
                rCol = 0.85F - 0.6F * k;
                gCol = 0.15F - 0.1F * k;
                bCol = 0.05F;
            }
            alpha = f < 0.7F ? 0.95F : 0.95F * (1.0F - (f - 0.7F) / 0.3F);
            yd += 0.006; // the fire rises a little
        }
    }

    private static ParticleProvider<SimpleParticleType> glow(SpriteSet s, float r, float g, float b, float size, int life) {
        return (t, l, x, y, z, dx, dy, dz) -> new Glow(l, x, y, z, dx, dy, dz, s, r, g, b, size, life);
    }

    /** Khar'Zuul's: in the colours of the fight one has asked for. */
    private static ParticleProvider<SimpleParticleType> khar(SpriteSet s, float r, float g, float b, float size, int life) {
        return (t, l, x, y, z, dx, dy, dz) -> {
            float[] c = dev.behemothmoon.client.fx.KharZuulTeinte.rgb(r, g, b);
            return new Glow(l, x, y, z, dx, dy, dz, s, Math.min(1, c[0]), Math.min(1, c[1]), Math.min(1, c[2]), size, life);
        };
    }

    /** A light that drifts with its speed, swells a little and fades. */
    static class Glow extends TextureSheetParticle {
        private final float size0;

        Glow(ClientLevel l, double x, double y, double z, double dx, double dy, double dz, SpriteSet s, float r, float g, float b, float size, int life) {
            super(l, x, y, z);
            xd = dx;
            yd = dy;
            zd = dz;
            pickSprite(s);
            rCol = r;
            gCol = g;
            bCol = b;
            size0 = size * (0.75F + random.nextFloat() * 0.5F);
            quadSize = size0;
            lifetime = life + random.nextInt(Math.max(1, life / 2));
            hasPhysics = false;
            friction = 0.88F;
            gravity = 0.0F;
        }

        @Override
        public void tick() {
            super.tick();
            float f = (float) age / lifetime;
            quadSize = size0 * (1.0F + 0.4F * f);
            alpha = 1.0F - f * f;
        }

        @Override
        public ParticleRenderType getRenderType() {
            return LIGHT;
        }

        @Override
        protected int getLightColor(float partialTicks) {
            return 0xF000F0;
        }
    }

    /** A rune rising from the seal or around the reinforced, turning slowly, fading out. */
    static class Rune extends Glow {
        Rune(ClientLevel l, double x, double y, double z, double dx, double dy, double dz, SpriteSet s) {
            super(l, x, y, z, dx, dy, dz, s, 1.0F, 0.35F, 0.25F, 0.22F, 26);
            friction = 0.96F;
            roll = random.nextFloat() * Mth.TWO_PI;
            oRoll = roll;
        }

        @Override
        public void tick() {
            super.tick();
            oRoll = roll;
            roll += 0.04F;
            float f = (float) age / lifetime;
            alpha = f < 0.2F ? f / 0.2F : 1.0F - (f - 0.2F) / 0.8F;
        }
    }

    /** Draws a textured quad lying flat (on the ground), turned by 'turn' radians. */
    static void flat(VertexConsumer buf, Camera cam, double x, double y, double z, float half, float turn, float[] uvb,
                     float r, float g, float b, float a) {
        Vec3 c = cam.getPosition();
        float px = (float) (x - c.x), py = (float) (y - c.y), pz = (float) (z - c.z);
        float co = Mth.cos(turn) * half, si = Mth.sin(turn) * half;
        float[][] k = {{-co + si, -si - co}, {-co - si, -si + co}, {co - si, si + co}, {co + si, si - co}};
        float u0 = uvb[0], u1 = uvb[1], v0 = uvb[2], v1 = uvb[3];
        float[][] uv = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
        for (int i = 0; i < 4; i++) {
            buf.vertex(px + k[i][0], py, pz + k[i][1]).uv(uv[i][0], uv[i][1]).color(r, g, b, a).uv2(0xF000F0).endVertex();
        }
    }

    /**
     * The seal (dx: its radius, dy: ticks before it bursts): it draws itself from nothing in half a second, turns,
     * beats faster as the burst comes, flares and is gone.
     */
    static class Seal extends TextureSheetParticle {
        private final float radius;
        private final int burst;

        Seal(ClientLevel l, double x, double y, double z, double dx, double dy, double dz, SpriteSet s) {
            super(l, x, y, z);
            pickSprite(s);
            radius = (float) Math.max(0.5, dx);
            burst = (int) Math.max(4, dy);
            lifetime = burst + 8;
            hasPhysics = false;
            gravity = 0.0F;
        }

        @Override
        public void tick() {
            xo = x;
            yo = y;
            zo = z;
            if (age++ >= lifetime) {
                remove();
            }
        }

        private float[] uvs() {
            return new float[]{getU0(), getU1(), getV0(), getV1()};
        }

        @Override
        public void render(VertexConsumer buf, Camera cam, float pt) {
            float t = age + pt;
            float grow = Math.min(1.0F, t / 10.0F);
            float left = Math.max(0.0F, (burst - t) / burst);
            float beat = 0.75F + 0.25F * Mth.sin(t * (0.35F + (1.0F - left) * 0.9F));
            float a = t < burst ? grow * beat : Math.max(0.0F, 1.0F - (t - burst) / 8.0F) * 1.3F;
            float size = radius * (t < burst ? (0.4F + 0.6F * grow) : 1.0F + (t - burst) / 8.0F * 0.35F);
            float turn = t * 0.045F;
            flat(buf, cam, Mth.lerp(pt, xo, x), Mth.lerp(pt, yo, y) + 0.03, Mth.lerp(pt, zo, z), size, turn, uvs(), 1.0F, 1.0F, 1.0F, Math.min(1.0F, a));
            // a second, wider and fainter, turning the other way: the seal seems to float over its own glow
            flat(buf, cam, Mth.lerp(pt, xo, x), Mth.lerp(pt, yo, y) + 0.05, Mth.lerp(pt, zo, z), size * 1.15F, -turn * 0.7F, uvs(), 1.0F, 0.3F, 0.2F, Math.min(1.0F, a) * 0.35F);
        }

        @Override
        public ParticleRenderType getRenderType() {
            return LIGHT;
        }
    }

    /** A ring of light on the ground (dx: its last radius) spreading out in 0.6 s. */
    static class Ring extends TextureSheetParticle {
        private final float radius;

        Ring(ClientLevel l, double x, double y, double z, double dx, double dy, double dz, SpriteSet s, float r, float g, float b) {
            super(l, x, y, z);
            pickSprite(s);
            radius = (float) Math.max(0.5, dx);
            rCol = r;
            gCol = g;
            bCol = b;
            lifetime = dy > 0 ? (int) dy : 12;
            hasPhysics = false;
            gravity = 0.0F;
        }

        @Override
        public void tick() {
            xo = x;
            yo = y;
            zo = z;
            if (age++ >= lifetime) {
                remove();
            }
        }

        private float[] uvs() {
            return new float[]{getU0(), getU1(), getV0(), getV1()};
        }

        @Override
        public void render(VertexConsumer buf, Camera cam, float pt) {
            float f = Math.min(1.0F, (age + pt) / lifetime);
            float e = 1.0F - (1.0F - f) * (1.0F - f);
            flat(buf, cam, Mth.lerp(pt, xo, x), Mth.lerp(pt, yo, y) + 0.06, Mth.lerp(pt, zo, z), radius * (0.15F + 0.85F * e), 0.0F, uvs(), rCol, gCol, bCol, Math.min(1.0F, (1.0F - f) * 1.2F));
        }

        @Override
        public ParticleRenderType getRenderType() {
            return LIGHT;
        }
    }

    /** A beam from here to here + (dx, dy, dz): a ribbon turned toward the eye, a dark-red edge and a white core. */
    static class Beam extends TextureSheetParticle {
        private final Vec3 span;

        Beam(ClientLevel l, double x, double y, double z, double dx, double dy, double dz, SpriteSet s) {
            super(l, x, y, z);
            pickSprite(s);
            span = new Vec3(dx, dy, dz);
            lifetime = 3;
            hasPhysics = false;
            gravity = 0.0F;
            // a short span is a needle's streak (Aiguilleur), a long one the Graveur's beam
            quadSize = span.length() < 2.5 ? 0.07F : 0.22F;
        }

        @Override
        public void tick() {
            xo = x;
            yo = y;
            zo = z;
            if (age++ >= lifetime) {
                remove();
            }
        }

        @Override
        public void render(VertexConsumer buf, Camera cam, float pt) {
            Vec3 c = cam.getPosition();
            Vec3 a = new Vec3(Mth.lerp(pt, xo, x) - c.x, Mth.lerp(pt, yo, y) - c.y, Mth.lerp(pt, zo, z) - c.z);
            Vec3 b = a.add(span);
            Vec3 mid = a.add(b).scale(0.5);
            Vec3 side = span.cross(mid);
            if (side.lengthSqr() < 1.0E-8) {
                return;
            }
            float f = (age + pt) / lifetime;
            float w = quadSize * (1.0F + 0.25F * Mth.sin((age + pt) * 2.1F));
            side = side.normalize().scale(w);
            float u0 = getU0(), u1 = getU1(), v0 = getV0(), v1 = getV1();
            float al = 1.0F - 0.4F * f;
            Vec3[] q = {a.subtract(side), a.add(side), b.add(side), b.subtract(side)};
            float[][] uv = {{u0, v0}, {u1, v0}, {u1, v1}, {u0, v1}};
            for (int i = 0; i < 4; i++) {
                buf.vertex((float) q[i].x, (float) q[i].y, (float) q[i].z).uv(uv[i][0], uv[i][1]).color(1.0F, 1.0F, 1.0F, al).uv2(0xF000F0).endVertex();
            }
        }

        @Override
        public ParticleRenderType getRenderType() {
            return LIGHT;
        }
    }
}
