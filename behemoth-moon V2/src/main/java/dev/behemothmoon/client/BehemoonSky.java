package dev.behemothmoon.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Behemoon's sky (v2.11.0, rebuilt on the art director's kit: tools/art_kit).
 * <p>
 * Layers, from the back to the front:
 * <ol>
 * <li><b>The air</b>: one dome around the eye (18 rings, finer near the horizon, 48 slices), coloured vertex by vertex
 * from the day and night gradients of the land below (SkyPalette), with the glow of dawn and dusk toward the suns and
 * the light of the suns around them by day. No disc, no ring, no seam: the colour flows from below the horizon to the
 * zenith. The fog takes the colour of the horizon in the direction you look, so the land melts into the sky.</li>
 * <li><b>The deep sky</b> (it turns with the night): the band of the galaxy along an arc that rises and sets (its ends and
 * edges fade), two far galaxies, 1 500 stars of different sizes and colours that twinkle slowly in six groups, the four
 * constellations (the Great Bear, the Cart, the Lantern, the Scythe) with thin faint links; now and then a nova.</li>
 * <li><b>The worlds</b>, at night only: the Overworld at its fixed place, and the three moons (Kaelun, Ilun, Vesh) on
 * their own paths with their eight phases, lit side toward the suns. Their lit part hides the stars.</li>
 * <li><b>The two suns</b> (the main one where the game's sun is, so the light and the shadows follow it), coloured by the
 * land, each with a soft halo; they fade as they set.</li>
 * <li><b>Shooting stars</b>.</li>
 * </ol>
 * The lands blend smoothly (the land is sampled around you, then eased over a few seconds), as do dawn, day, dusk and
 * night. Everything static is built once into GPU buffers; only the air (its colours change) and a few quads are
 * rebuilt each frame.
 * <p>
 * Under shaders (Oculus / Iris, checked with Complementary Reimagined r5.9.3 in the automatic captures): the shader
 * paints the air itself (it replaces the dome) and adds its own stars, glare and bloom. So the mod keeps the dome plain
 * (as a textured dome its colours come out in flat facets), drops its own field of stars, softens the galaxy and the
 * suns; the shader takes each land's colours from its biome's sky and fog colours (aligned on the palette).
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class BehemoonSky {

    private static final String DIR = "textures/environment/behemoon/";
    private static final ResourceLocation SUN = BehemothMoon.id(DIR + "sun.png");
    /** Without shaders: the soft glow of the air around each sun (v2.11.0; shaders make their own). */
    private static final ResourceLocation SUN_GLOW = BehemothMoon.id(DIR + "sun_glow.png");
    private static final ResourceLocation STAR = BehemothMoon.id(DIR + "star.png");
    private static final ResourceLocation LINE = BehemothMoon.id(DIR + "line.png");
    private static final ResourceLocation STREAK = BehemothMoon.id(DIR + "streak.png");
    private static final ResourceLocation NEBULA = BehemothMoon.id(DIR + "nebula.png");
    private static final ResourceLocation GALAXY = BehemothMoon.id(DIR + "galaxy.png");
    private static final ResourceLocation WORLD = BehemothMoon.id(DIR + "world.png");
    private static final ResourceLocation WHITE = BehemothMoon.id(DIR + "white.png");
    private static final ResourceLocation AIRGLOW = BehemothMoon.id(DIR + "airglow.png");
    private static final ResourceLocation WASH = BehemothMoon.id(DIR + "wash.png");

    /** The three moons: texture, size, path tilt, drift (degrees per day, against the sun), start. */
    private record Moon(ResourceLocation texture, float size, float tilt, float drift, float start) {
    }

    /** Vesh larger than life, for the machine that shoots the films only. */
    public static float redMoonScale = 1.0F;

    static final Moon[] MOONS = {
            new Moon(BehemothMoon.id(DIR + "moon_kaelun.png"), 15.0F, 12.0F, -12.2F, 0.0F),
            new Moon(BehemothMoon.id(DIR + "moon_ilun.png"), 10.0F, -24.0F, 47.0F, 110.0F),
            new Moon(BehemothMoon.id(DIR + "moon_vesh.png"), 7.5F, 33.0F, -83.0F, 230.0F),
    };

    // per land (vale, regolith seas, scarlet wastes, scarlet sea)
    private static final float[] SUN_SIZE = {1.0F, 1.05F, 1.3F, 1.3F};
    private static final float[] SECOND_SIZE = {1.0F, 0.9F, 0.8F, 0.8F};
    /** How strongly the galaxy shows (the Crescent's seas show it best) and how warm it is. */
    private static final float[] GALAXY_STRENGTH = {0.85F, 1.0F, 0.7F, 0.72F};
    private static final float[][] GALAXY_TINT = {{0.92F, 1.0F, 1.0F}, {1.0F, 0.95F, 1.0F}, {1.0F, 0.82F, 0.78F}, {1.0F, 0.80F, 0.84F}};

    /** How much of each land is around (eased from one to the next). */
    private static final float[] LAND = {1.0F, 0.0F, 0.0F, 0.0F};
    private static final float[] TARGET = new float[4];
    private static boolean placed;

    // ------------------------------------------------------------------ the deep sky (fixed for the dimension)

    private static final int STARS = 1500;
    private static final int GROUPS = 6;
    /** Each twinkle group's slow pulse: speed (radians per second) and phase. */
    private static final float[] GROUP_SPEED = {0.31F, 0.47F, 0.23F, 0.62F, 0.38F, 0.53F};
    private static final float[] GROUP_PHASE = {0.0F, 1.7F, 3.1F, 4.4F, 2.2F, 5.3F};
    private static final float[] STAR_DIR = new float[STARS * 3];
    private static final float[] STAR_SIZE = new float[STARS];

    private record Constellation(float x, float z, float[][] stars, int[][] links) {
    }

    /** Around the zenith of midnight: offsets in degrees, and the links between the stars. */
    private static final Constellation[] CONSTELLATIONS = {
            // the Great Bear: the dipper and its handle
            new Constellation(-28.0F, 18.0F,
                    new float[][]{{0, 0}, {7, -1}, {8, 6}, {1, 7}, {-5, 10}, {-10, 13}, {-16, 12}},
                    new int[][]{{0, 1}, {1, 2}, {2, 3}, {3, 0}, {3, 4}, {4, 5}, {5, 6}}),
            // the Cart of the Crescent: a box, two handles and a wheel
            new Constellation(22.0F, -14.0F,
                    new float[][]{{0, 0}, {8, 0}, {8, 5}, {0, 5}, {-6, -3}, {-6, 8}, {4, 9}},
                    new int[][]{{0, 1}, {1, 2}, {2, 3}, {3, 0}, {0, 4}, {3, 5}, {2, 6}}),
            // the Lantern of the Seleniens
            new Constellation(4.0F, 34.0F,
                    new float[][]{{0, 0}, {4, 5}, {0, 10}, {-4, 5}, {0, 15}, {0, -5}},
                    new int[][]{{0, 1}, {1, 2}, {2, 3}, {3, 0}, {2, 4}, {0, 5}}),
            // the Scythe of the Legion
            new Constellation(36.0F, 26.0F,
                    new float[][]{{0, 0}, {2, 6}, {4, 12}, {7, 16}, {11, 17}, {15, 15}, {-1, -4}},
                    new int[][]{{6, 0}, {0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}}),
    };

    /** Galaxies far away: direction, size, colour. */
    private static final float[][] GALAXIES = {{0.55F, -0.62F, -0.56F, 5.0F, 0.85F, 0.80F, 1.0F}, {-0.70F, -0.45F, 0.55F, 3.2F, 1.0F, 0.86F, 0.80F}};

    // GPU buffers of the static layers (built once, kept for the session)
    @Nullable
    private static VertexBuffer[] starBuffers;
    @Nullable
    private static VertexBuffer nebulaBuffer, galaxyBuffer, linkBuffer, brightStarBuffer;

    // the air dome: elevations of its rings (degrees), finer near the horizon
    private static final float[] RINGS = {-90, -40, -18, -8, -3, 0, 1.5F, 3.5F, 6, 9.5F, 14, 20, 28, 38, 50, 63, 77, 90};
    private static final int SLICES = 48;
    private static final float DOME = 100.0F;
    private static final float[][][] DOME_COLOUR = new float[RINGS.length][SLICES + 1][3];
    // the gradients of the lands around, blended once per frame
    private static final float[][] DAY_NOW = new float[SkyPalette.SIZE][3];
    private static final float[][] NIGHT_NOW = new float[SkyPalette.SIZE][3];

    static {
        RandomSource random = RandomSource.create(1777L);
        for (int i = 0; i < STARS; i++) {
            double x, y, z, d;
            do {
                x = random.nextDouble() * 2 - 1;
                y = random.nextDouble() * 2 - 1;
                z = random.nextDouble() * 2 - 1;
                d = x * x + y * y + z * z;
            } while (d > 1.0 || d < 0.01);
            d = Math.sqrt(d);
            STAR_DIR[i * 3] = (float) (x / d);
            STAR_DIR[i * 3 + 1] = (float) (y / d);
            STAR_DIR[i * 3 + 2] = (float) (z / d);
        }
    }

    // ------------------------------------------------------------------ what moves: shooting stars and novas

    private static final class Meteor {
        final Vector3f from;
        final Vector3f to;
        final int life;
        final float width;
        int age;

        Meteor(Vector3f from, Vector3f to, int life, float width) {
            this.from = from;
            this.to = to;
            this.life = life;
            this.width = width;
        }
    }

    private static final List<Meteor> METEORS = new ArrayList<>();
    private static int novaStar = -1;
    private static int novaAge;
    private static final int NOVA_LIFE = 1200;

    private static boolean cloudsFaded;

    @SubscribeEvent
    public static void onFrameEnd(TickEvent.RenderTickEvent event) {
        if (cloudsFaded && event.phase == TickEvent.Phase.END) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            cloudsFaded = false;
        }
    }

    @SubscribeEvent
    public static void onRenderStage(net.minecraftforge.client.event.RenderLevelStageEvent event) {
        if (cloudsFaded && event.getStage() == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            cloudsFaded = false;
        }
    }

    /** Time spent drawing the sky (for the automatic captures: average milliseconds per frame). */
    static long renderNanos;
    static int renderFrames;

    private BehemoonSky() {
    }

    // ------------------------------------------------------------------ the dimension's effects

    /** The dimension's special effects (registered as behemothmoon:behemoon): the sky is drawn by the mod. */
    public static final class Effects extends DimensionSpecialEffects {
        public Effects() {
            // clouds higher than in the Overworld (v2.11.0): the great jade trees and the hills reach 160 and more, and
            // at 192 the clouds hung just over them, huge and close
            super(240.0F, true, SkyType.NORMAL, false, false);
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 colour, float brightness) {
            return colour.multiply(brightness * 0.94F + 0.06F, brightness * 0.94F + 0.06F, brightness * 0.91F + 0.09F);
        }

        @Override
        public boolean isFoggyAt(int x, int y) {
            return false;
        }

        /** No vanilla sunrise fan: dawn and dusk are part of the air dome, and of the fog colour. */
        @Nullable
        @Override
        public float[] getSunriseColor(float timeOfDay, float partialTicks) {
            return null;
        }

        /**
         * The game's clouds, faded out as night falls: by night their dark blocks would cut squares out of the stars
         * and the galaxy. (With rain they stay, as they are.) The fade is the shader colour, put back after the weather.
         */
        @Override
        public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack poseStack, double camX, double camY,
                                    double camZ, Matrix4f projectionMatrix) {
            if (level.getRainLevel(partialTick) > 0.05F) {
                return false;
            }
            float alpha = 1.0F - smooth(Mth.clamp((nightFactor(level, partialTick) - 0.1F) / 0.6F, 0.0F, 1.0F));
            if (alpha < 0.02F) {
                return true;
            }
            if (alpha < 0.999F) {
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
                cloudsFaded = true;
            }
            return false;
        }

        @Override
        public boolean renderSky(ClientLevel level, int ticks, float partialTick, PoseStack poseStack, Camera camera,
                                 Matrix4f projectionMatrix, boolean isFoggy, Runnable setupFog) {
            long start = System.nanoTime();
            BehemoonSky.render(level, partialTick, poseStack, projectionMatrix, camera, isFoggy, setupFog);
            renderNanos += System.nanoTime() - start;
            renderFrames++;
            return true;
        }
    }

    // ------------------------------------------------------------------ ticking: the land around, shooting stars

    /** Snap the lands to where the camera is (the automatic captures use it; entering Behemoon does it too). */
    public static void snapLands() {
        placed = false;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || !Behemoon.is(level)) {
            placed = false;
            METEORS.clear();
            novaStar = -1;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        // the lands around: a few points within 32 blocks, eased over a few seconds (no jump when flying or teleporting)
        Vec3 at = mc.gameRenderer.getMainCamera().getPosition();
        java.util.Arrays.fill(TARGET, 0.0F);
        addLand(level, at, 0, 0, 0.2F);
        for (int i = 0; i < 8; i++) {
            float a = i * Mth.TWO_PI / 8.0F;
            addLand(level, at, Mth.cos(a) * 32.0F, Mth.sin(a) * 32.0F, 0.1F);
        }
        for (int l = 0; l < 4; l++) {
            LAND[l] = placed ? LAND[l] + (TARGET[l] - LAND[l]) * 0.025F : TARGET[l];
        }
        placed = true;

        // shooting stars (a shower every seventh night); a nova now and then
        float night = nightFactor(level, 1.0F);
        RandomSource random = level.getRandom();
        long day = level.getDayTime() / 24000L;
        int odds = day % 7 == 3 ? 25 : 140;
        if (night > 0.4F && random.nextInt(odds) == 0 && METEORS.size() < 6) {
            float az = random.nextFloat() * Mth.TWO_PI;
            float el = (25.0F + random.nextFloat() * 50.0F) * Mth.DEG_TO_RAD;
            Vector3f from = new Vector3f(Mth.cos(el) * Mth.sin(az), Mth.sin(el), Mth.cos(el) * Mth.cos(az));
            Vector3f side = new Vector3f(random.nextFloat() - 0.5F, 0.0F, random.nextFloat() - 0.5F).normalize();
            float length = 0.25F + random.nextFloat() * 0.3F;
            Vector3f to = new Vector3f(from).add(side.mul(length)).add(0.0F, -0.12F - random.nextFloat() * 0.18F, 0.0F).normalize();
            METEORS.add(new Meteor(from, to, 14 + random.nextInt(14), 0.22F + random.nextFloat() * 0.2F));
        }
        Iterator<Meteor> it = METEORS.iterator();
        while (it.hasNext()) {
            if (++it.next().age > 40) {
                it.remove();
            }
        }
        if (novaStar < 0) {
            if (night > 0.6F && random.nextInt(9000) == 0) {
                novaStar = random.nextInt(STARS);
                novaAge = 0;
            }
        } else if (++novaAge > NOVA_LIFE) {
            novaStar = -1;
        }
    }

    private static void addLand(ClientLevel level, Vec3 at, float dx, float dz, float weight) {
        Holder<Biome> biome = level.getBiome(BlockPos.containing(at.x + dx, at.y, at.z + dz));
        int land = biome.is(Behemoon.REGOLITH_SEAS) ? 1 : biome.is(Behemoon.SCARLET_WASTES) ? 2 : biome.is(Behemoon.SCARLET_SEA) ? 3 : 0;
        TARGET[land] += weight;
    }

    // ------------------------------------------------------------------ the time of day

    /** The sun's height: 1 at noon, 0 on the horizon, -1 at midnight. */
    static float sunHeight(ClientLevel level, float partial) {
        return Mth.cos(level.getTimeOfDay(partial) * Mth.TWO_PI);
    }

    /** 0 by day, 1 in full night (eased through dusk and dawn). */
    static float nightFactor(ClientLevel level, float partial) {
        return nightFactorAt(level.getTimeOfDay(partial));
    }

    static float nightFactorAt(float timeOfDay) {
        return smooth(Mth.clamp((0.06F - Mth.cos(timeOfDay * Mth.TWO_PI)) / 0.30F, 0.0F, 1.0F));
    }

    private static float smooth(float t) {
        return t * t * (3.0F - 2.0F * t);
    }

    /** The main sun's direction (where the game's sun is). */
    static Vector3f sunDirection(float timeOfDay) {
        float a = timeOfDay * Mth.TWO_PI;
        return new Vector3f(-Mth.sin(a), Mth.cos(a), 0.0F);
    }

    /** The second sun: on its own tilted path, trailing the first by 34 degrees. */
    static Vector3f secondSunDirection(float timeOfDay) {
        return new Vector3f(0.0F, 1.0F, 0.0F).rotate(new Quaternionf(Axis.YP.rotationDegrees(-90.0F))
                .mul(Axis.ZP.rotationDegrees(22.0F)).mul(Axis.XP.rotationDegrees(timeOfDay * 360.0F + 34.0F)));
    }

    /** A moon's angle from the sun: 0 = opposite (full), 180 = with the sun (new). */
    public static float elongation(int moon, double days) {
        Moon m = MOONS[moon];
        return (float) Mth.positiveModulo(m.start() + days * m.drift(), 360.0);
    }

    static int phase(float elongation) {
        return Mth.floor((elongation + 22.5F) / 45.0F) & 7;
    }

    private static Quaternionf moonRotation(int moon, float timeOfDay, float elongation) {
        return new Quaternionf(Axis.YP.rotationDegrees(-90.0F)).mul(Axis.ZP.rotationDegrees(MOONS[moon].tilt()))
                .mul(Axis.XP.rotationDegrees(timeOfDay * 360.0F + 180.0F + elongation));
    }

    /** Where a moon is in the sky (for the automatic captures). */
    public static Vector3f moonDirection(int moon, float timeOfDay, double days) {
        return new Vector3f(0.0F, 1.0F, 0.0F).rotate(moonRotation(moon, timeOfDay, elongation(moon, days)));
    }

    private static Quaternionf worldRotation() {
        return new Quaternionf(Axis.YP.rotationDegrees(145.0F)).mul(Axis.XP.rotationDegrees(59.0F)).mul(Axis.YP.rotationDegrees(-20.0F));
    }

    /** Where a far galaxy is at that time (they turn with the stars). */
    static Vector3f galaxyDirection(int galaxy, float timeOfDay) {
        float[] g = GALAXIES[galaxy];
        return new Vector3f(g[0], g[1], g[2]).normalize().rotate(new Quaternionf(Axis.YP.rotationDegrees(-90.0F))
                .mul(Axis.XP.rotationDegrees(timeOfDay * 360.0F)));
    }

    /** Where the Overworld hangs (fixed). */
    public static Vector3f worldDirection() {
        return new Vector3f(0.0F, 1.0F, 0.0F).rotate(worldRotation());
    }

    // ------------------------------------------------------------------ the air

    private static void blendGradients() {
        for (int i = 0; i < SkyPalette.SIZE; i++) {
            for (int c = 0; c < 3; c++) {
                float d = 0.0F, n = 0.0F;
                for (int l = 0; l < 4; l++) {
                    d += SkyPalette.DAY[l][i][c] * LAND[l];
                    n += SkyPalette.NIGHT[l][i][c] * LAND[l];
                }
                DAY_NOW[i][c] = d;
                NIGHT_NOW[i][c] = n;
            }
        }
    }

    private static float[] blendSun(float[][] suns) {
        float[] out = new float[3];
        for (int l = 0; l < 4; l++) {
            for (int c = 0; c < 3; c++) {
                out[c] += suns[l][c] * LAND[l];
            }
        }
        return out;
    }

    /** What lights the air this frame. */
    private record Light(float day, float night, float twilight, float rain, float thunder, float flash,
                         Vector3f sun, Vector3f second, float[] sunColour, float[] secondColour, float[] dusk) {
    }

    private static Light light(ClientLevel level, float partial) {
        float timeOfDay = level.getTimeOfDay(partial);
        float h = sunHeight(level, partial);
        float night = nightFactor(level, partial);
        float twilight = (float) Math.pow(Mth.clamp(1.0F - Math.abs(h + 0.04F) / 0.34F, 0.0F, 1.0F), 1.6);
        float[] sun = blendSun(SkyPalette.SUN_MAIN);
        float[] second = blendSun(SkyPalette.SUN_SECOND);
        // the glow of dusk: the main sun's colour, warmed
        float[] dusk = {Mth.lerp(0.45F, sun[0], 1.0F), Mth.lerp(0.45F, sun[1], 0.50F), Mth.lerp(0.45F, sun[2], 0.32F)};
        return new Light(1.0F - night, night, twilight, level.getRainLevel(partial), level.getThunderLevel(partial),
                level.getSkyFlashTime() > 0 ? 1.0F : 0.0F, sunDirection(timeOfDay), secondSunDirection(timeOfDay), sun, second, dusk);
    }

    /** The colour of the air in that direction (x, y, z: a unit vector; y is the height). */
    private static void air(Light light, float x, float y, float z, float[] out) {
        float elevation = (float) Math.asin(Mth.clamp(y, -1.0F, 1.0F));
        float t = elevation > 0.0F ? (float) Math.pow(Mth.sin(elevation), 0.75) : 0.0F;
        float fi = t * (SkyPalette.SIZE - 1);
        int i0 = Math.min(SkyPalette.SIZE - 2, (int) fi);
        float k = fi - i0;
        for (int c = 0; c < 3; c++) {
            float d = Mth.lerp(k, DAY_NOW[i0][c], DAY_NOW[i0 + 1][c]);
            float n = Mth.lerp(k, NIGHT_NOW[i0][c], NIGHT_NOW[i0 + 1][c]);
            out[c] = Mth.lerp(light.night(), d, n);
        }
        // below the horizon the air darkens a little (only seen from high places)
        if (y < 0.0F) {
            float dim = 1.0F - 0.4F * Mth.clamp(-y / 0.55F, 0.0F, 1.0F);
            out[0] *= dim;
            out[1] *= dim;
            out[2] *= dim;
        }
        Vector3f s = light.sun();
        // dawn and dusk: a warm glow low on the horizon, strongest toward the sun
        if (light.twilight() > 0.001F) {
            float hx = x, hz = z, hl = Mth.sqrt(hx * hx + hz * hz);
            float sl = Mth.sqrt(s.x * s.x + s.z * s.z);
            float toward = hl > 1.0E-4F && sl > 1.0E-4F ? (hx * s.x + hz * s.z) / (hl * sl) : 0.0F;
            float side = (float) Math.pow((toward + 1.0F) * 0.5F, 3.0);
            float low = (float) Math.exp(-Math.max(0.0F, elevation) / 0.22F) * (y < 0.0F ? Mth.clamp(1.0F + y / 0.25F, 0.0F, 1.0F) : 1.0F);
            float g = light.twilight() * low * (0.18F + 0.82F * side) * 0.85F;
            for (int c = 0; c < 3; c++) {
                out[c] = Mth.lerp(g * 0.7F, out[c], light.dusk()[c]) + light.dusk()[c] * g * 0.18F;
            }
        }
        // by day, the light of the suns around them
        if (light.day() > 0.001F && !off("noglow")) {
            float mu = Math.max(0.0F, x * s.x + y * s.y + z * s.z);
            float mu2 = Math.max(0.0F, x * light.second().x + y * light.second().y + z * light.second().z);
            float g1 = (float) Math.pow(mu, 10.0) * 0.22F * light.day();
            float g2 = (float) Math.pow(mu2, 16.0) * 0.10F * light.day() * Mth.clamp(light.second().y * 4.0F + 0.3F, 0.0F, 1.0F);
            for (int c = 0; c < 3; c++) {
                out[c] += light.sunColour()[c] * g1 + light.secondColour()[c] * g2;
            }
        }
        // rain and storms grey the sky; lightning flashes it
        if (light.rain() > 0.0F) {
            float lum = out[0] * 0.3F + out[1] * 0.59F + out[2] * 0.11F;
            float r = light.rain() * 0.7F;
            float dark = 1.0F - light.rain() * 0.25F - light.thunder() * 0.3F;
            for (int c = 0; c < 3; c++) {
                out[c] = Mth.lerp(r, out[c], lum * 0.8F) * dark;
            }
        }
        if (light.flash() > 0.0F) {
            for (int c = 0; c < 3; c++) {
                out[c] = Mth.lerp(0.45F, out[c], 0.8F);
            }
        }
        for (int c = 0; c < 3; c++) {
            out[c] = Mth.clamp(out[c], 0.0F, 1.0F);
        }
    }

    /** The fog takes the colour of the horizon in the direction you look: the land melts into the sky. */
    @SubscribeEvent
    public static void onFogColour(ViewportEvent.ComputeFogColor event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Camera camera = event.getCamera();
        if (level == null || !Behemoon.is(level) || camera.getFluidInCamera() != FogType.NONE
                || camera.getEntity() instanceof LivingEntity living && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) {
            return;
        }
        blendGradients();
        Light light = light(level, (float) event.getPartialTick());
        Vector3f look = camera.getLookVector();
        float l = Mth.sqrt(look.x * look.x + look.z * look.z);
        float[] c = new float[3];
        if (l < 1.0E-3F) {
            air(light, 1.0F, 0.03F, 0.0F, c);
        } else {
            air(light, look.x / l * 0.9995F, 0.03F, look.z / l * 0.9995F, c);
        }
        event.setRed(c[0]);
        event.setGreen(c[1]);
        event.setBlue(c[2]);
    }

    // ------------------------------------------------------------------ drawing

    private static void render(ClientLevel level, float partial, PoseStack pose, Matrix4f projection, Camera camera,
                               boolean isFoggy, Runnable setupFog) {
        setupFog.run();
        if (isFoggy) {
            return;
        }
        FogType fog = camera.getFluidInCamera();
        if (fog == FogType.POWDER_SNOW || fog == FogType.LAVA
                || camera.getEntity() instanceof LivingEntity living && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) {
            return;
        }
        boolean shaders = shaders();
        shadersNow = shaders;
        RenderSystem.resetTextureMatrix(); // the glint program reads it (left over from an enchanted item, it would slide)
        float timeOfDay = level.getTimeOfDay(partial);
        float night = nightFactor(level, partial);
        float clear = 1.0F - level.getRainLevel(partial);
        float time = (level.getGameTime() % 240000L + partial) / 20.0F;
        double days = (level.getDayTime() + partial) / 24000.0;
        blendGradients();
        Light light = light(level, partial);

        RenderSystem.depthMask(false);
        RenderSystem.disableCull(); // the quads face the eye whichever way they were built
        FogRenderer.setupNoFog();

        // 1. the air (and, under shaders, the land's colours over the shader's own air)
        if (!off("nodome")) {
            dome(pose.last().pose(), light, shaders);
        }
        if (shaders) {
            tint(pose.last().pose(), light, clear);
        }
        primeBlend(layerShader());

        // 2. the deep sky, turning with the night
        buildStatic();
        float dark = night * clear;
        additive();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.XP.rotationDegrees(timeOfDay * 360.0F));
        Matrix4f turning = pose.last().pose();
        if (dark > 0.005F) {
            float g = 0.0F;
            float[] tint = new float[3];
            for (int l = 0; l < 4; l++) {
                g += GALAXY_STRENGTH[l] * LAND[l];
                for (int c = 0; c < 3; c++) {
                    tint[c] += GALAXY_TINT[l][c] * LAND[l];
                }
            }
            float nebula = dark * g * (shaders ? 0.45F : 0.58F);
            // the far galaxies first, the band over them (v2.11.2: under Complementary the band seemed cut along a
            // straight line beside the orange galaxy, as if its square hid what was drawn before it)
            if (!off("nogalaxies")) {
                if (glint()) {
                    galaxies(turning, dark * 0.5F);
                } else {
                    draw(galaxyBuffer, GALAXY, turning, projection, 1.0F, 1.0F, 1.0F, dark * (shaders ? 0.5F : 0.75F));
                }
            }
            if (!off("nonebula")) {
                draw(nebulaBuffer, NEBULA, turning, projection, tint[0], tint[1], tint[2], nebula);
            }
            if (!shaders) { // shaders draw their own field of stars
                for (int i = 0; i < GROUPS; i++) {
                    float twinkle = 0.84F + 0.16F * Mth.sin(time * GROUP_SPEED[i] + GROUP_PHASE[i]);
                    draw(starBuffers[i], STAR, turning, projection, 1.0F, 1.0F, 1.0F, dark * twinkle);
                }
            }
            if (!off("nolinks")) {
                draw(linkBuffer, LINE, turning, projection, 0.78F, 0.86F, 1.0F, dark * (shaders ? 0.22F : 0.16F));
            }
            float pulse = 0.9F + 0.1F * Mth.sin(time * 0.4F);
            if (!off("nobright")) {
                draw(brightStarBuffer, STAR, turning, projection, 0.92F, 0.96F, 1.0F, dark * pulse);
            }
            if (novaStar >= 0) {
                RenderSystem.setShader(BehemoonSky::layerShader);
                nova(turning, dark);
                RenderSystem.setShader(BehemoonSky::texShader);
            }
        }
        pose.popPose();

        // 3. at night: the Overworld at its fixed place, and the three moons
        float shown = smooth(Mth.clamp((night - 0.3F) / 0.5F, 0.0F, 1.0F)) * clear;
        if (shown > 0.005F) {
            if (glint()) { // v2.12.0: on the sun's half of the sky Complementary turned them orange or black too
                RenderSystem.setShader(BehemoonSky::layerShader);
                primeBlend(layerShader());
                glintNow = true;
            }
            normal();
            pose.pushPose();
            pose.mulPose(worldRotation());
            if (!off("noworld")) {
                flat(WORLD, pose.last().pose(), 13.0F, 1.0F, 1.0F, 1.0F, shown * above(worldDirection().y));
            }
            pose.popPose();
            if (shaders) {
                // under shaders the moons are added to the sky: their unlit side (opaque in the atlases, to hide the
                // stars) came out as a dark disc in the shader's lit night haze (seen by Alexandre in Complementary)
                additive();
            }
            for (int i = 0; i < MOONS.length && !off("nomoons"); i++) {
                moon(pose, i, timeOfDay, days, shown);
            }
            glintNow = false;
            RenderSystem.setShader(BehemoonSky::texShader);
        }

        // 4. the two suns
        additive();
        suns(pose, light, timeOfDay, clear, shaders);

        // 5. shooting stars (in the camera's sky, not the turning one)
        if (dark > 0.005F && !METEORS.isEmpty() && !off("nometeors")) {
            RenderSystem.setShader(BehemoonSky::layerShader);
            primeBlend(layerShader());
            additive();
            meteors(pose.last().pose(), dark, partial);
            RenderSystem.setShader(BehemoonSky::texShader);
        }

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        setupFog.run();
    }

    /** Test switches for the automatic captures (-Dbehemothmoon.sky.debug=nohalo,noglow,nosun,...): parts left out. */
    static boolean off(String part) {
        String debug = System.getProperty("behemothmoon.sky.debug");
        return debug != null && debug.contains(part);
    }

    /** Fades things as they sink below the horizon. */
    private static float above(float y) {
        return smooth(Mth.clamp((y + 0.03F) / 0.09F, 0.0F, 1.0F));
    }

    /**
     * How the air is drawn: "color" (plain coloured vertices, what the game itself uses for its sky) or "textured"
     * (the same, through a white texture: shaders treat it as a sky texture and keep its colours instead of drawing
     * their own sky there). Default: "color" without shaders, "textured" with them. Can be forced for tests with
     * -Dbehemothmoon.sky.dome=color|textured.
     */
    static String domeMode() {
        String forced = System.getProperty("behemothmoon.sky.dome");
        if (forced != null && !forced.isBlank()) {
            return forced;
        }
        return "color";
    }

    private static void dome(Matrix4f m, Light light, boolean shaders) {
        for (int r = 0; r < RINGS.length; r++) {
            float e = RINGS[r] * Mth.DEG_TO_RAD;
            float y = Mth.sin(e), cr = Mth.cos(e);
            for (int s = 0; s <= SLICES; s++) {
                float a = s * Mth.TWO_PI / SLICES;
                air(light, Mth.cos(a) * cr, y, Mth.sin(a) * cr, DOME_COLOUR[r][s]);
            }
        }
        boolean textured = "textured".equals(domeMode());
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        if (textured) {
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            texture(WHITE);
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        } else {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        }
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        for (int r = 0; r < RINGS.length - 1; r++) {
            for (int s = 0; s < SLICES; s++) {
                domeVertex(b, m, r, s, textured);
                domeVertex(b, m, r, s + 1, textured);
                domeVertex(b, m, r + 1, s + 1, textured);
                domeVertex(b, m, r + 1, s, textured);
            }
        }
        BufferUploader.drawWithShader(b.end());
        RenderSystem.setShader(BehemoonSky::texShader);
    }

    /**
     * Under shaders, for tests only (-Dbehemothmoon.sky.debug=withwash,withairglow): a wash over the sky and a glow
     * above the horizon in the land's colours. Both are left out: Complementary draws the wash as an opaque dark cap and
     * the glow's upper edge as a hard circle, and its own sky already takes each land's colours from the biome's sky
     * and fog colours (aligned on the palette).
     */
    private static void tint(Matrix4f m, Light light, float clear) {
        float[] zenith = new float[3], horizon = new float[3];
        air(light, 0.0F, 1.0F, 0.0F, zenith);
        air(light, 1.0F, 0.02F, 0.0F, horizon);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        // the wash: off (v2.11.0 captures: Complementary draws it as an opaque dark cap over the sky); only for tests
        if (off("withwash")) {
            normal();
            texture(WASH);
            float a = (0.16F + 0.14F * light.night()) * (0.5F + 0.5F * clear);
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (int r = 5; r < RINGS.length - 1; r++) {
                for (int s = 0; s < SLICES; s++) {
                    washVertex(b, m, r, s, zenith, a);
                    washVertex(b, m, r, s + 1, zenith, a);
                    washVertex(b, m, r + 1, s + 1, zenith, a);
                    washVertex(b, m, r + 1, s, zenith, a);
                }
            }
            BufferUploader.drawWithShader(b.end());
        }
        // the glow: off too (v2.11.0 captures: Complementary draws its upper edge as a hard circle 40 degrees up, and
        // without it the shader's sky already takes the land's colours); only for tests
        if (off("withairglow")) {
            additive();
            texture(AIRGLOW);
            float a = (0.22F + 0.30F * light.night()) * (0.5F + 0.5F * clear);
            float low = -6.0F * Mth.DEG_TO_RAD, high = 40.0F * Mth.DEG_TO_RAD;
            float yl = Mth.sin(low) * DOME, rl = Mth.cos(low) * DOME, yh = Mth.sin(high) * DOME, rh = Mth.cos(high) * DOME;
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (int s = 0; s < SLICES; s++) {
                float a0 = s * Mth.TWO_PI / SLICES, a1 = (s + 1) * Mth.TWO_PI / SLICES;
                vertex(b, m, Mth.cos(a0) * rl, yl, Mth.sin(a0) * rl, 0.0F, 1.0F, horizon[0], horizon[1], horizon[2], a);
                vertex(b, m, Mth.cos(a1) * rl, yl, Mth.sin(a1) * rl, 1.0F, 1.0F, horizon[0], horizon[1], horizon[2], a);
                vertex(b, m, Mth.cos(a1) * rh, yh, Mth.sin(a1) * rh, 1.0F, 0.0F, horizon[0], horizon[1], horizon[2], a);
                vertex(b, m, Mth.cos(a0) * rh, yh, Mth.sin(a0) * rh, 0.0F, 0.0F, horizon[0], horizon[1], horizon[2], a);
            }
            BufferUploader.drawWithShader(b.end());
        }
        RenderSystem.disableBlend();
    }

    private static void washVertex(BufferBuilder b, Matrix4f m, int r, int s, float[] c, float a) {
        float e = RINGS[r] * Mth.DEG_TO_RAD;
        float angle = (s % SLICES) * Mth.TWO_PI / SLICES;
        float y = Mth.sin(e) * DOME, cr = Mth.cos(e) * DOME;
        // the texture fades it out toward the horizon (the glow takes over there): v = 1 at the horizon, 0 at the zenith
        vertex(b, m, Mth.cos(angle) * cr, y, Mth.sin(angle) * cr, 0.5F, 1.0F - RINGS[r] / 90.0F, c[0], c[1], c[2], a);
    }

    private static void domeVertex(BufferBuilder b, Matrix4f m, int r, int s, boolean textured) {
        float e = RINGS[r] * Mth.DEG_TO_RAD;
        float a = (s % SLICES) * Mth.TWO_PI / SLICES;
        float y = Mth.sin(e) * DOME, cr = Mth.cos(e) * DOME;
        float[] c = DOME_COLOUR[r][s];
        b.vertex(m, Mth.cos(a) * cr, y, Mth.sin(a) * cr);
        if (textured) {
            b.uv(0.5F, 0.5F);
        }
        b.color(c[0], c[1], c[2], 1.0F).endVertex();
    }

    // ------------------------------------------------------------------ static layers (GPU buffers)

    private static void buildStatic() {
        if (starBuffers != null) {
            return;
        }
        RandomSource random = RandomSource.create(1777L + 31L);
        starBuffers = new VertexBuffer[GROUPS];
        for (int g = 0; g < GROUPS; g++) {
            BufferBuilder b = begin();
            for (int i = g; i < STARS; i += GROUPS) {
                float bright = random.nextFloat();
                float size = bright > 0.98F ? 0.7F + random.nextFloat() * 0.3F : 0.22F + random.nextFloat() * 0.3F;
                STAR_SIZE[i] = size;
                float alpha = bright > 0.98F ? 1.0F : 0.4F + random.nextFloat() * 0.5F;
                float kind = random.nextFloat();
                float[] c = kind < 0.6F ? new float[]{1.0F, 1.0F, 1.0F} : kind < 0.8F ? new float[]{0.74F, 0.85F, 1.0F}
                        : kind < 0.92F ? new float[]{1.0F, 0.93F, 0.70F} : new float[]{1.0F, 0.70F, 0.56F};
                billboard(b, null, STAR_DIR[i * 3], STAR_DIR[i * 3 + 1], STAR_DIR[i * 3 + 2], size, 0, 0, 1, 1, c[0], c[1], c[2], alpha);
            }
            starBuffers[g] = upload(b);
        }
        // the constellations: their stars and their thin links
        BufferBuilder stars = begin();
        BufferBuilder links = begin();
        for (Constellation c : CONSTELLATIONS) {
            List<float[]> dirs = new ArrayList<>();
            for (float[] s : c.stars()) {
                float x = Mth.sin((c.x() + s[0]) * Mth.DEG_TO_RAD);
                float z = Mth.sin((c.z() + s[1]) * Mth.DEG_TO_RAD);
                float y = -Mth.sqrt(Math.max(0.0F, 1.0F - x * x - z * z));
                dirs.add(new float[]{x, y, z});
                billboard(stars, null, x, y, z, 0.8F, 0, 0, 1, 1, 1.0F, 1.0F, 1.0F, 1.0F);
            }
            for (int[] link : c.links()) {
                band(links, null, dirs.get(link[0]), dirs.get(link[1]), 0.07F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F);
            }
        }
        brightStarBuffer = upload(stars);
        linkBuffer = upload(links);
        // two far galaxies
        BufferBuilder galaxies = begin();
        for (float[] g : GALAXIES) {
            float l = Mth.sqrt(g[0] * g[0] + g[1] * g[1] + g[2] * g[2]);
            billboard(galaxies, null, g[0] / l, g[1] / l, g[2] / l, g[3], 0, 0, 1, 1, g[4], g[5], g[6], 1.0F);
        }
        galaxyBuffer = upload(galaxies);
        // the band of the galaxy: an arc of 220 degrees on a great circle through the zenith of midnight, a little
        // tilted; the texture fades at its ends and edges, so it rises and sets without a seam
        BufferBuilder band = begin();
        Vector3f n = new Vector3f(0.82F, 0.16F, 0.55F).normalize();
        Vector3f e1 = new Vector3f(0.0F, -1.0F, 0.0F).sub(new Vector3f(n).mul(-n.y)).normalize();
        Vector3f e2 = new Vector3f(n).cross(e1).normalize();
        // v2.11.2: the whole great circle, with no ends. The band used to stop 110 degrees from the midnight zenith,
        // its texture fading there; Complementary does not weigh that fade, and the end of the band showed as a
        // straight cut in the sky after dusk (Alexandre's screens, reproduced in the captures). The texture runs from
        // its middle to near its end and back again (mirrored), so it is continuous all around.
        float span = 180.0F * Mth.DEG_TO_RAD, half = 30.0F * Mth.DEG_TO_RAD;
        int along = 96, across = 4;
        for (int i = 0; i < along; i++) {
            for (int j = 0; j < across; j++) {
                float a0 = (float) i / along, a1 = (float) (i + 1) / along;
                float v0 = (float) j / across, v1 = (float) (j + 1) / across;
                float u0 = mirrored(a0), u1 = mirrored(a1);
                float[] p00 = bandPoint(e1, e2, n, a0, v0, span, half), p10 = bandPoint(e1, e2, n, a1, v0, span, half);
                float[] p11 = bandPoint(e1, e2, n, a1, v1, span, half), p01 = bandPoint(e1, e2, n, a0, v1, span, half);
                vertex(band, null, p00[0], p00[1], p00[2], u0, v0, 1, 1, 1, 1);
                vertex(band, null, p10[0], p10[1], p10[2], u1, v0, 1, 1, 1, 1);
                vertex(band, null, p11[0], p11[1], p11[2], u1, v1, 1, 1, 1, 1);
                vertex(band, null, p01[0], p01[1], p01[2], u0, v1, 1, 1, 1, 1);
            }
        }
        nebulaBuffer = upload(band);
    }

    /** Along the full circle (0..1, the midnight zenith at 0.5): the texture from its middle to near its ends and back. */
    private static float mirrored(float a) {
        float t = (a - 0.5F) * 2.0F; // -1..1
        float tri = Math.abs(t) <= 0.5F ? t * 2.0F : Math.signum(t) * 2.0F - t * 2.0F; // 0 -> 1 -> 0 on each side
        return 0.5F + 0.40F * tri;
    }

    private static float[] bandPoint(Vector3f e1, Vector3f e2, Vector3f n, float u, float v, float span, float half) {
        float phi = (u * 2.0F - 1.0F) * span;
        float beta = (v * 2.0F - 1.0F) * half;
        float cb = Mth.cos(beta), sb = Mth.sin(beta);
        float cx = e1.x * Mth.cos(phi) + e2.x * Mth.sin(phi), cy = e1.y * Mth.cos(phi) + e2.y * Mth.sin(phi), cz = e1.z * Mth.cos(phi) + e2.z * Mth.sin(phi);
        return new float[]{(cx * cb + n.x * sb) * 100.0F, (cy * cb + n.y * sb) * 100.0F, (cz * cb + n.z * sb) * 100.0F};
    }

    private static BufferBuilder begin() {
        BufferBuilder b = new BufferBuilder(8192);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        return b;
    }

    private static VertexBuffer upload(BufferBuilder b) {
        VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
        buffer.bind();
        buffer.upload(b.end());
        VertexBuffer.unbind();
        return buffer;
    }

    /** The shader of Behemoon's textured sky without shaders (assets/behemothmoon/shaders/core/sky_soft): see there. */
    @Nullable
    private static net.minecraft.client.renderer.ShaderInstance softShader;
    private static boolean shadersNow;

    static void setSoftShader(net.minecraft.client.renderer.ShaderInstance shader) {
        softShader = shader;
    }

    /**
     * The game's textured shader drops every texel under 10 % opacity: soft glows came out with a hard edge (the ring
     * around the suns, the outline of the galaxy). Without shaders the sky uses its own copy that keeps them; under
     * shaders, the game's (the shader pack replaces it anyway).
     */
    static net.minecraft.client.renderer.ShaderInstance texShader() {
        return !shadersNow && softShader != null && !off("vanillashader") ? softShader : GameRenderer.getPositionTexColorShader();
    }

    /**
     * A shader applies its own blend mode the first time it draws after another shader, which would undo the
     * additive / normal blending chosen just before. Applied once here, its mode is the current one, and the blending
     * set for each layer is kept.
     */
    private static void primeBlend(net.minecraft.client.renderer.ShaderInstance shader) {
        shader.apply();
        shader.clear();
    }

    /**
     * The shader of the deep sky's layers (band, galaxies, stars, constellations, nova, shooting stars): always the
     * sky's own, with or without shaders (v2.11.4). Under Oculus, Complementary treats every textured piece of sky on
     * the sun's half of the sky as the sun itself (its gbuffers_skytextured: "if (sunSideCheck) isSun = true", a
     * workaround for older Iris versions): those parts turned into orange sparks, and the line between the two halves
     * of the sky cut the galaxy straight across (Alexandre's screens). Drawn with the sky's own shader, the shader pack
     * leaves them as they are. The suns, the moons and the Overworld keep the shader pack's handling.
     */
    static net.minecraft.client.renderer.ShaderInstance layerShader() {
        if (glint()) {
            return GameRenderer.getRendertypeGlintShader();
        }
        return softShader != null && !off("irislayers") ? softShader : texShader();
    }

    /**
     * v2.11.4, second try: under Oculus our own shader is not drawn at all (Iris only lets its own programs write into
     * the shader pack's buffers - the captures showed an empty sky). The deep sky's layers go through the shader pack's
     * program for the enchantment glint instead (gbuffers_armor_glint): the texture times the colour, nothing else -
     * no sun, no moon, no fog, no darkening - and its colour comes from the shader colour alone (setShaderColor).
     * Test switch: -Dbehemothmoon.sky.debug=irislayers puts them back on the shader pack's textured sky.
     */
    static boolean glint() {
        return shadersNow && !off("irislayers");
    }

    /** While the Overworld and the moons are drawn through the glint program: their colour goes in the shader colour. */
    private static boolean glintNow;

    /** The two far galaxies one by one, each with its colour (under shaders: the glint program has no vertex colour). */
    private static void galaxies(Matrix4f turning, float a) {
        if (a < 0.003F) {
            return;
        }
        texture(GALAXY);
        RenderSystem.setShader(BehemoonSky::layerShader);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        for (float[] g : GALAXIES) {
            float l = Mth.sqrt(g[0] * g[0] + g[1] * g[1] + g[2] * g[2]);
            RenderSystem.setShaderColor(g[4], g[5], g[6], Mth.sqrt(a));
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            billboard(b, turning, g[0] / l, g[1] / l, g[2] / l, g[3], 0, 0, 1, 1, 1.0F, 1.0F, 1.0F, 1.0F);
            BufferUploader.drawWithShader(b.end());
        }
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void draw(@Nullable VertexBuffer buffer, ResourceLocation tex, Matrix4f m, Matrix4f projection, float r, float g, float b, float a) {
        if (buffer == null || a < 0.003F) {
            return;
        }
        texture(tex);
        RenderSystem.setShaderColor(r, g, b, glint() ? Mth.sqrt(a) : a);
        buffer.bind();
        buffer.drawWithShader(m, projection, layerShader());
        VertexBuffer.unbind();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    // ------------------------------------------------------------------ dynamic quads

    private static void additive() {
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
    }

    private static void normal() {
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
    }

    private static void texture(ResourceLocation texture) {
        Minecraft.getInstance().getTextureManager().getTexture(texture).setFilter(true, false);
        RenderSystem.setShaderTexture(0, texture);
    }

    private static void vertex(BufferBuilder b, @Nullable Matrix4f m, float x, float y, float z, float u, float v, float r, float g, float bl, float a) {
        (m == null ? b.vertex(x, y, z) : b.vertex(m, x, y, z)).uv(u, v).color(r, g, bl, a).endVertex();
    }

    /** A square facing the eye, at 100 blocks in that direction. */
    private static void billboard(BufferBuilder b, @Nullable Matrix4f m, float dx, float dy, float dz, float size,
                                  float u0, float v0, float u1, float v1, float r, float g, float bl, float a) {
        float ux, uy, uz;
        if (Math.abs(dy) > 0.99F) {
            ux = 0.0F;
            uy = dz;
            uz = -dy;
        } else {
            ux = dz;
            uy = 0.0F;
            uz = -dx;
        }
        float ul = Mth.sqrt(ux * ux + uy * uy + uz * uz);
        ux = ux / ul * size;
        uy = uy / ul * size;
        uz = uz / ul * size;
        float vx = dy * uz - dz * uy;
        float vy = dz * ux - dx * uz;
        float vz = dx * uy - dy * ux;
        float cx = dx * 100.0F, cy = dy * 100.0F, cz = dz * 100.0F;
        vertex(b, m, cx - ux - vx, cy - uy - vy, cz - uz - vz, u0, v0, r, g, bl, a);
        vertex(b, m, cx - ux + vx, cy - uy + vy, cz - uz + vz, u0, v1, r, g, bl, a);
        vertex(b, m, cx + ux + vx, cy + uy + vy, cz + uz + vz, u1, v1, r, g, bl, a);
        vertex(b, m, cx + ux - vx, cy + uy - vy, cz + uz - vz, u1, v0, r, g, bl, a);
    }

    /** A thin band from one direction to another (at 100 blocks), facing the eye. */
    private static void band(BufferBuilder b, @Nullable Matrix4f m, float[] p, float[] q, float width, float r, float g, float bl, float a0, float a1) {
        float ax = p[0] * 100.0F, ay = p[1] * 100.0F, az = p[2] * 100.0F;
        float bx = q[0] * 100.0F, by = q[1] * 100.0F, bz = q[2] * 100.0F;
        float dx = bx - ax, dy = by - ay, dz = bz - az;
        float wx = dy * az - dz * ay;
        float wy = dz * ax - dx * az;
        float wz = dx * ay - dy * ax;
        float wl = Mth.sqrt(wx * wx + wy * wy + wz * wz);
        if (wl < 1.0E-4F) {
            return;
        }
        wx = wx / wl * width;
        wy = wy / wl * width;
        wz = wz / wl * width;
        vertex(b, m, ax - wx, ay - wy, az - wz, 0.0F, 0.0F, r, g, bl, a0);
        vertex(b, m, ax + wx, ay + wy, az + wz, 0.0F, 1.0F, r, g, bl, a0);
        vertex(b, m, bx + wx, by + wy, bz + wz, 1.0F, 1.0F, r, g, bl, a1);
        vertex(b, m, bx - wx, by - wy, bz - wz, 1.0F, 0.0F, r, g, bl, a1);
    }

    /**
     * A square at 100 blocks straight up in the current frame, its texture's u axis along +z (the shorter way along the
     * path toward the sun: for the moons, the lit side of the phase - the right of its atlas cell - faces the suns).
     */
    private static void quad(ResourceLocation texture, Matrix4f m, float size, float u0, float v0, float u1, float v1,
                             float r, float g, float bl, float a) {
        if (a < 0.003F) {
            return;
        }
        texture(texture);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        vertex(b, m, -size, 100.0F, -size, u0, v0, r, g, bl, a);
        vertex(b, m, size, 100.0F, -size, u0, v1, r, g, bl, a);
        vertex(b, m, size, 100.0F, size, u1, v1, r, g, bl, a);
        vertex(b, m, -size, 100.0F, size, u1, v0, r, g, bl, a);
        glintDraw(b, r, g, bl, a);
    }

    /** A square at 100 blocks straight up in the current frame, upright (the Overworld, the suns). */
    private static void flat(ResourceLocation texture, Matrix4f m, float size, float r, float g, float bl, float a) {
        if (a < 0.003F) {
            return;
        }
        texture(texture);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        vertex(b, m, -size, 100.0F, -size, 0.0F, 0.0F, r, g, bl, a);
        vertex(b, m, size, 100.0F, -size, 1.0F, 0.0F, r, g, bl, a);
        vertex(b, m, size, 100.0F, size, 1.0F, 1.0F, r, g, bl, a);
        vertex(b, m, -size, 100.0F, size, 0.0F, 1.0F, r, g, bl, a);
        glintDraw(b, r, g, bl, a);
    }

    /** Draws what was built; under the glint program (no vertex colour), with the colour as the shader colour. */
    private static void glintDraw(BufferBuilder b, float r, float g, float bl, float a) {
        boolean glint = glintNow;
        if (glint) {
            RenderSystem.setShaderColor(r, g, bl, Mth.sqrt(a));
        }
        BufferUploader.drawWithShader(b.end());
        if (glint) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private static void nova(Matrix4f turning, float dark) {
        float t = (float) novaAge / NOVA_LIFE;
        float flare = t < 0.08F ? smooth(t / 0.08F) : (float) Math.pow(1.0F - (t - 0.08F) / 0.92F, 2.0);
        if (flare < 0.01F) {
            return;
        }
        texture(STAR);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int i = novaStar;
        billboard(b, turning, STAR_DIR[i * 3], STAR_DIR[i * 3 + 1], STAR_DIR[i * 3 + 2], STAR_SIZE[i] + flare * 1.6F,
                0, 0, 1, 1, 1.0F, 0.96F, 0.9F, flare * dark);
        if (glint()) { // the glint program has no vertex colour
            RenderSystem.setShaderColor(1.0F, 0.96F, 0.9F, Mth.sqrt(flare * dark));
        }
        BufferUploader.drawWithShader(b.end());
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void moon(PoseStack pose, int i, float timeOfDay, double days, float shown) {
        float elongation = elongation(i, days);
        int phase = phase(elongation);
        // the atlas: 4 x 2 cells of 128 x 128 (full, then the phases in their native order); half a texel inside
        float u0 = (phase & 3) * 0.25F + 0.5F / 512.0F, v0 = (phase >> 2) * 0.5F + 0.5F / 256.0F;
        float u1 = u0 + 0.25F - 1.0F / 512.0F, v1 = v0 + 0.5F - 1.0F / 256.0F;
        Quaternionf rotation = moonRotation(i, timeOfDay, elongation);
        float height = new Vector3f(0.0F, 1.0F, 0.0F).rotate(rotation).y;
        pose.pushPose();
        pose.mulPose(rotation);
        quad(MOONS[i].texture(), pose.last().pose(), MOONS[i].size() * (i == 2 ? redMoonScale : 1.0F), u0, v0, u1, v1, 1.0F, 1.0F, 1.0F, shown * above(height));
        pose.popPose();
    }

    private static void suns(PoseStack pose, Light light, float timeOfDay, float clear, boolean shaders) {
        float size = 0.0F, secondSize = 0.0F;
        for (int l = 0; l < 4; l++) {
            size += SUN_SIZE[l] * LAND[l];
            secondSize += SECOND_SIZE[l] * LAND[l];
        }
        // shaders add their own glare and bloom: softer suns, no halo
        float bright = shaders ? 0.6F : 1.0F;
        float[] c1 = light.sunColour(), c2 = light.secondColour();
        float a1 = clear * above(light.sun().y), a2 = clear * above(light.second().y);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.XP.rotationDegrees(timeOfDay * 360.0F));
        Matrix4f m = pose.last().pose();
        if (!shaders && !off("nosunglow")) {
            flat(SUN_GLOW, m, 21.0F * size * 2.6F, c1[0], c1[1], c1[2], 0.30F * a1);
        }
        if (!off("nosun")) {
            flat(SUN, m, 21.0F * size, c1[0], c1[1], c1[2], bright * a1);
        }
        pose.popPose();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(22.0F));
        pose.mulPose(Axis.XP.rotationDegrees(timeOfDay * 360.0F + 34.0F));
        m = pose.last().pose();
        if (!shaders && !off("nosunglow")) {
            flat(SUN_GLOW, m, 11.5F * secondSize * 2.6F, c2[0], c2[1], c2[2], 0.22F * a2);
        }
        if (!off("nosun")) {
            flat(SUN, m, 11.5F * secondSize, c2[0], c2[1], c2[2], 0.9F * bright * a2);
        }
        pose.popPose();
    }

    private static void meteors(Matrix4f m, float dark, float partial) {
        boolean glint = glint(); // under shaders: one by one, each with its brightness in the shader colour
        texture(STREAK);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        List<float[]> heads = new ArrayList<>();
        for (Meteor meteor : METEORS) {
            float t = (meteor.age + partial) / meteor.life;
            if (t > 1.0F) {
                continue;
            }
            float a = Mth.sin(t * Mth.PI) * dark * 0.85F;
            Vector3f head = new Vector3f(meteor.from).lerp(meteor.to, t).normalize();
            Vector3f tail = new Vector3f(meteor.from).lerp(meteor.to, Math.max(0.0F, t - 0.3F)).normalize();
            band(b, m, new float[]{tail.x, tail.y, tail.z}, new float[]{head.x, head.y, head.z}, meteor.width, 1.0F, 0.96F, 0.92F, a, a);
            heads.add(new float[]{head.x, head.y, head.z, a, meteor.width});
            if (glint) {
                glintNow = true;
                glintDraw(b, 1.0F, 0.96F, 0.92F, a);
                glintNow = false;
                b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            }
        }
        BufferUploader.drawWithShader(b.end());
        if (heads.isEmpty()) {
            return;
        }
        texture(STAR);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (float[] h : heads) {
            billboard(b, m, h[0], h[1], h[2], h[4] * 2.4F, 0, 0, 1, 1, 1.0F, 1.0F, 0.96F, h[3]);
            if (glint) {
                glintNow = true;
                glintDraw(b, 1.0F, 1.0F, 0.96F, h[3]);
                glintNow = false;
                b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            }
        }
        BufferUploader.drawWithShader(b.end());
    }

    // ------------------------------------------------------------------ shaders

    @Nullable
    private static Object irisApi;
    @Nullable
    private static java.lang.reflect.Method irisInUse;
    private static boolean irisLooked;

    /** Whether a shader pack is in use (Oculus / Iris), asked through Iris' public API without depending on it. */
    static boolean shaders() {
        if (!irisLooked) {
            irisLooked = true;
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisApi = api.getMethod("getInstance").invoke(null);
                irisInUse = api.getMethod("isShaderPackInUse");
                BehemothMoon.LOGGER.info("[Behemoon] shader loader found (Iris API): the sky adapts when a shader pack is on");
            } catch (Throwable ignored) {
                irisInUse = null;
                BehemothMoon.LOGGER.info("[Behemoon] no shader loader (Iris API) found: the sky is drawn for the plain game");
            }
        }
        if (irisInUse == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(irisInUse.invoke(irisApi));
        } catch (Throwable ignored) {
            return false;
        }
    }
}
