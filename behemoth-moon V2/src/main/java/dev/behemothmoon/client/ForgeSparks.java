package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.registry.ModParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * v2.31.0 - the forge sparks (Alexandre: "des étincelles stylées propres à chaque enclume, pas que des étincelles
 * Minecraft"). Each family waits for the top's blow (7 ticks after the strike event, when the anvil's top lands), glows
 * at full brightness and fades: selenite shards tumbling down, lunar silver stars drifting up and twinkling, sanguinite
 * embers flying and bouncing as they cool, heliorite solar rays with a ring of light on the work.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ForgeSparks {

    /** The delay before the sparks show: the anvil's top comes down in 7 ticks (CampRenderers.AnvilRenderer). */
    public static final int DELAY = 7;

    private ForgeSparks() {
    }

    enum Kind { SELENITE, ARGENT, SANGUINITE, HELIORITE, FLASH }

    @SubscribeEvent
    public static void providers(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(ModParticles.FORGE_SELENITE.get(), s -> new Provider(s, Kind.SELENITE));
        e.registerSpriteSet(ModParticles.FORGE_ARGENT.get(), s -> new Provider(s, Kind.ARGENT));
        e.registerSpriteSet(ModParticles.FORGE_SANGUINITE.get(), s -> new Provider(s, Kind.SANGUINITE));
        e.registerSpriteSet(ModParticles.FORGE_HELIORITE.get(), s -> new Provider(s, Kind.HELIORITE));
        e.registerSpriteSet(ModParticles.FORGE_FLASH.get(), s -> new Provider(s, Kind.FLASH));
    }

    record Provider(SpriteSet sprites, Kind kind) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Spark createParticle(SimpleParticleType t, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new Spark(level, x, y, z, dx, dy, dz, sprites, kind);
        }
    }

    static final class Spark extends TextureSheetParticle {
        private final SpriteSet sprites;
        private final Kind kind;
        private final float size0, spin;
        private final double vx, vy, vz;
        private int wait = DELAY;

        Spark(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites, Kind kind) {
            super(level, x, y, z);
            this.sprites = sprites;
            this.kind = kind;
            this.vx = dx;
            this.vy = dy;
            this.vz = dz;
            this.xd = this.yd = this.zd = 0;
            this.hasPhysics = kind == Kind.SANGUINITE || kind == Kind.SELENITE;
            switch (kind) {
                case SELENITE -> {
                    lifetime = 18 + random.nextInt(9);
                    gravity = 0.55F;
                    friction = 0.94F;
                    size0 = 0.055F + random.nextFloat() * 0.03F;
                    setSprite(sprites.get(random.nextInt(3), 2));
                }
                case ARGENT -> {
                    lifetime = 28 + random.nextInt(14);
                    gravity = -0.025F;
                    friction = 0.9F;
                    size0 = 0.05F + random.nextFloat() * 0.035F;
                    setSpriteFromAge(sprites);
                }
                case SANGUINITE -> {
                    lifetime = 14 + random.nextInt(10);
                    gravity = 0.95F;
                    friction = 0.97F;
                    size0 = 0.04F + random.nextFloat() * 0.025F;
                    setSpriteFromAge(sprites);
                }
                case HELIORITE -> {
                    lifetime = 16 + random.nextInt(9);
                    gravity = 0.45F;
                    friction = 0.93F;
                    size0 = 0.06F + random.nextFloat() * 0.03F;
                    setSpriteFromAge(sprites);
                }
                default -> {
                    lifetime = 9;
                    gravity = 0;
                    friction = 1;
                    size0 = 0.28F;
                    pickSprite(sprites);
                }
            }
            spin = kind == Kind.SELENITE ? (random.nextFloat() - 0.5F) * 0.6F : kind == Kind.HELIORITE ? (random.nextFloat() - 0.5F) * 0.2F : 0;
            roll = oRoll = random.nextFloat() * Mth.TWO_PI;
            quadSize = 0;
            alpha = 0;
        }

        @Override
        public void tick() {
            if (wait > 0) {
                wait--;
                xo = x;
                yo = y;
                zo = z;
                if (wait == 0) {
                    xd = vx;
                    yd = vy;
                    zd = vz;
                    alpha = 1;
                }
                return; // the top has not come down yet
            }
            boolean ground = onGround;
            oRoll = roll;
            roll += spin;
            super.tick();
            if (kind == Kind.SANGUINITE && onGround && !ground && yd <= 0) {
                yd = 0.12 * random.nextFloat(); // an ember bounces once or twice on the floor
                xd *= 0.5;
                zd *= 0.5;
            }
            if (kind != Kind.SELENITE && kind != Kind.FLASH) {
                setSpriteFromAge(sprites);
            }
            float f = age / (float) lifetime;
            switch (kind) {
                case ARGENT -> {
                    quadSize = size0 * (0.75F + 0.25F * Mth.sin(age * 0.9F + size0 * 100));
                    alpha = f < 0.7F ? 1 : 1 - (f - 0.7F) / 0.3F;
                }
                case FLASH -> {
                    quadSize = size0 * (0.6F + 1.4F * f);
                    alpha = 1 - f * f;
                }
                default -> {
                    quadSize = size0 * (1 - 0.45F * f);
                    alpha = f < 0.6F ? 1 : 1 - (f - 0.6F) / 0.4F;
                }
            }
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        @Override
        protected int getLightColor(float pt) {
            return 0xF000F0; // they glow
        }
    }
}
