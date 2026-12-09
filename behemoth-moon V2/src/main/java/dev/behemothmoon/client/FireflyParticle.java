package dev.behemothmoon.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;

/**
 * A firefly of the Selenian vale (v2.11.0): a tiny turquoise-gold light that wanders slowly, blinks softly and glows
 * in the dark (full brightness). In a jar it stays small and close, and lives briefly.
 */
public class FireflyParticle extends TextureSheetParticle {

    private final float blinkSpeed;
    private final float blinkPhase;
    private final float baseSize;
    private final boolean jarred;
    /** v2.21.0: a firefly of the swarm around the player (Fireflies): long-lived, kept in its layer, fades on demand. */
    private boolean swarm;
    private int groundY;
    private int fadeIn = 40;
    private int fadingOut = -1;

    protected FireflyParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, boolean jarred) {
        super(level, x, y, z, vx, vy, vz);
        this.jarred = jarred;
        this.pickSprite(sprites);
        this.hasPhysics = !jarred;
        this.gravity = 0.0F;
        this.friction = jarred ? 0.7F : 0.96F;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.lifetime = jarred ? 25 + random.nextInt(20) : 120 + random.nextInt(140);
        // v2.11.0 captures: at 0.06-0.11 they were specks a few blocks away; larger, with a 16 px glow
        this.baseSize = jarred ? 0.03F + random.nextFloat() * 0.02F : 0.10F + random.nextFloat() * 0.07F;
        this.quadSize = baseSize;
        this.blinkSpeed = 0.08F + random.nextFloat() * 0.12F;
        this.blinkPhase = random.nextFloat() * Mth.TWO_PI;
        // turquoise-green to pale gold, the Seleniens' colours
        float k = random.nextFloat();
        this.rCol = Mth.lerp(k, 0.55F, 1.0F);
        this.gCol = Mth.lerp(k, 1.0F, 0.92F);
        this.bCol = Mth.lerp(k, 0.82F, 0.55F);
    }

    /** Joins the swarm: lives until told to go, flies between the ground and 5 blocks above it, fades in slowly. */
    void swarm(int ground) {
        this.swarm = true;
        this.groundY = ground;
        this.lifetime = 20 * 60 * 10;
        this.alpha = 0.0F;
    }

    /** Leaves the swarm: fades out over a second and a half, then goes. */
    void fadeOut() {
        if (fadingOut < 0) {
            fadingOut = 30;
        }
    }

    double x() {
        return x;
    }

    double y() {
        return y;
    }

    double z() {
        return z;
    }

    @Override
    public void tick() {
        if (swarm) {
            swarmTick();
            return;
        }
        super.tick();
        if (!jarred) {
            // a slow wandering flight
            this.xd += (random.nextFloat() - 0.5F) * 0.006F;
            this.yd += (random.nextFloat() - 0.5F) * 0.004F + Mth.sin((age + blinkPhase * 10.0F) * 0.07F) * 0.0006F;
            this.zd += (random.nextFloat() - 0.5F) * 0.006F;
            this.xd = Mth.clamp(this.xd, -0.05, 0.05);
            this.yd = Mth.clamp(this.yd, -0.03, 0.03);
            this.zd = Mth.clamp(this.zd, -0.05, 0.05);
        } else {
            this.xd += (random.nextFloat() - 0.5F) * 0.002F;
            this.yd += (random.nextFloat() - 0.5F) * 0.002F;
            this.zd += (random.nextFloat() - 0.5F) * 0.002F;
        }
        float life = (float) age / lifetime;
        float fade = Math.min(1.0F, Math.min(life * 6.0F, (1.0F - life) * 5.0F));
        float blink = 0.35F + 0.65F * Math.max(0.0F, Mth.sin(age * blinkSpeed + blinkPhase));
        this.alpha = fade * blink;
        this.quadSize = baseSize * (0.8F + 0.3F * blink);
    }

    private void swarmTick() {
        if (age >= lifetime - 32) {
            fadeOut(); // its time is up: it goes softly too
        }
        super.tick();
        if (!isAlive()) {
            return;
        }
        // a slow wandering flight, kept in its layer: from just over the grass (or the water) to 5 blocks above
        this.xd += (random.nextFloat() - 0.5F) * 0.004F;
        this.zd += (random.nextFloat() - 0.5F) * 0.004F;
        double over = y - groundY;
        float lift = over < 0.4 ? 0.002F : over > 5.0 ? -0.002F : 0.0F;
        this.yd += (random.nextFloat() - 0.5F) * 0.003F + lift + Mth.sin((age + blinkPhase * 10.0F) * 0.05F) * 0.0004F;
        this.xd = Mth.clamp(this.xd, -0.035, 0.035);
        this.yd = Mth.clamp(this.yd, -0.02, 0.02);
        this.zd = Mth.clamp(this.zd, -0.035, 0.035);
        // a slow glow, never off: no blinking
        float glow = 0.7F + 0.3F * Mth.sin(age * blinkSpeed * 0.5F + blinkPhase);
        float fade = Math.min(1.0F, age / (float) fadeIn);
        if (fadingOut >= 0) {
            fade = Math.min(fade, fadingOut / 30.0F);
            if (fadingOut-- == 0) {
                remove();
                return;
            }
        }
        this.alpha = fade * glow;
        this.quadSize = baseSize * (0.9F + 0.15F * glow);
    }

    /** v2.21.1 - seen from afar (from up a hill, in flight), a swarm firefly stays a visible spark. */
    @Override
    public float getQuadSize(float partialTicks) {
        float size = super.getQuadSize(partialTicks);
        if (swarm) {
            net.minecraft.world.phys.Vec3 cam = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            double d = Math.sqrt(cam.distanceToSqr(x, y, z));
            size *= (float) Mth.clamp(d / 14.0, 1.0, 2.6);
        }
        return size;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final boolean jarred;

        public Provider(SpriteSet sprites, boolean jarred) {
            this.sprites = sprites;
            this.jarred = jarred;
        }

        @Nullable
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new FireflyParticle(level, x, y, z, vx, vy, vz, sprites, jarred);
        }
    }
}
