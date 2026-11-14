package dev.behemothmoon.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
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
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Behemoon's sky (v2.9.0), drawn whole by the mod - you are not on the Overworld any more.
 * <ul>
 * <li>By day, two suns whose light changes with the land below: white-gold and turquoise over the Seleniens, amber and
 * violet over the Crescent's seas, a swollen red sun and an ember over the Legion. Each has its corona and its glow in
 * the air.</li>
 * <li>The world you came from hangs in the sky, always at the same place (the moon turns one face to it): faint by day,
 * bright at night.</li>
 * <li>At night, three moons on their own paths, with their own phases: Kaelun the grey-violet (the Crescent's), Ilun the
 * turquoise (the Seleniens'), Vesh the red (the Legion's). Stars that twinkle, some that pulse; the band of the galaxy
 * across the sky with its clouds and dust; far galaxies; constellations (the Great Bear, the Cart, the Lantern, the
 * Scythe) linked by faint lines; shooting stars, and now and then a star that flares up for a while (a nova).</li>
 * <li>The night is the same everywhere, only tinted by the land: turquoise over the Seleniens, violet over the Crescent,
 * red over the Legion (the sky, the fog and the horizon). Tints fade from one land to the next.</li>
 * </ul>
 * Everything is drawn with textures (tools/make_behemoon_sky.py), the lights additively, so shaders such as Complementary
 * keep them and make them glow; the sky's base colour and the fog stay the game's (shaders draw their own).
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class BehemoonSky {

    private static final String DIR = "textures/environment/behemoon/";
    private static final ResourceLocation SUN = BehemothMoon.id(DIR + "sun.png");
    private static final ResourceLocation HALO = BehemothMoon.id(DIR + "halo.png");
    private static final ResourceLocation STAR = BehemothMoon.id(DIR + "star.png");
    private static final ResourceLocation LINE = BehemothMoon.id(DIR + "line.png");
    private static final ResourceLocation STREAK = BehemothMoon.id(DIR + "streak.png");
    private static final ResourceLocation NEBULA = BehemothMoon.id(DIR + "nebula.png");
    private static final ResourceLocation GALAXY = BehemothMoon.id(DIR + "galaxy.png");
    private static final ResourceLocation WORLD = BehemothMoon.id(DIR + "world.png");
    private static final ResourceLocation AIRGLOW = BehemothMoon.id(DIR + "airglow.png");

    /** The three moons: texture, size, path tilt, drift (degrees per day, against the sun), start, phase offset. */
    private record Moon(ResourceLocation texture, float size, float tilt, float drift, float start) {
    }

    private static final Moon[] MOONS = {
            new Moon(BehemothMoon.id(DIR + "moon_kaelun.png"), 24.0F, 12.0F, -12.2F, 0.0F),
            new Moon(BehemothMoon.id(DIR + "moon_ilun.png"), 13.0F, -24.0F, 47.0F, 110.0F),
            new Moon(BehemothMoon.id(DIR + "moon_vesh.png"), 9.5F, 33.0F, -83.0F, 230.0F),
    };

    // the lands' colours: Seleniens, Crescent, Legion
    private static final float[][] SUN_COLOUR = {{1.0F, 0.96F, 0.86F}, {1.0F, 0.76F, 0.46F}, {1.0F, 0.40F, 0.22F}};
    private static final float[] SUN_SIZE = {1.0F, 1.05F, 1.4F};
    private static final float[][] SECOND_SUN = {{0.66F, 1.0F, 0.92F}, {0.80F, 0.58F, 1.0F}, {1.0F, 0.30F, 0.14F}};
    private static final float[] SECOND_SIZE = {1.0F, 0.9F, 0.75F};
    private static final float[][] NIGHT_TINT = {{0.10F, 0.62F, 0.58F}, {0.46F, 0.20F, 0.78F}, {0.78F, 0.10F, 0.07F}};
    /** The air's colour by day near the horizon. */
    private static final float[][] DAY_GLOW = {{0.35F, 1.0F, 0.88F}, {0.72F, 0.48F, 1.0F}, {1.0F, 0.30F, 0.16F}};

    /** How much of each land is around (fades from one to the next). */
    private static final float[] LAND = {1.0F, 0.0F, 0.0F};
    private static boolean placed;

    // ------------------------------------------------------------------ the stars (fixed for the dimension)

    private static final int STARS = 1500;
    private static final float[] STAR_DIR = new float[STARS * 3];
    private static final float[] STAR_SIZE = new float[STARS];
    private static final float[] STAR_COLOUR = new float[STARS * 3];
    private static final float[] STAR_ALPHA = new float[STARS];
    private static final float[] STAR_PHASE = new float[STARS];
    private static final float[] STAR_SPEED = new float[STARS];
    private static final float[] STAR_PULSE = new float[STARS];

    /** Constellations, around the zenith of midnight: offsets in degrees, and the links between their stars. */
    private record Constellation(float x, float z, float[][] stars, int[][] links) {
    }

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
    private static final List<float[]> CONSTELLATION_STARS = new ArrayList<>();
    private static final List<float[]> CONSTELLATION_LINKS = new ArrayList<>();

    /** Galaxies far away: direction, size, colour. */
    private static final float[][] GALAXIES = {{0.55F, -0.62F, -0.56F, 7.0F, 0.85F, 0.80F, 1.0F}, {-0.70F, -0.45F, 0.55F, 4.5F, 1.0F, 0.86F, 0.80F}};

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
            float bright = random.nextFloat();
            STAR_SIZE[i] = bright > 0.97F ? 0.9F + random.nextFloat() * 0.5F : 0.25F + random.nextFloat() * 0.4F;
            STAR_ALPHA[i] = bright > 0.97F ? 1.0F : 0.35F + random.nextFloat() * 0.5F;
            float kind = random.nextFloat();
            float[] c = kind < 0.6F ? new float[]{1.0F, 1.0F, 1.0F} : kind < 0.8F ? new float[]{0.72F, 0.84F, 1.0F}
                    : kind < 0.92F ? new float[]{1.0F, 0.92F, 0.66F} : new float[]{1.0F, 0.62F, 0.48F};
            System.arraycopy(c, 0, STAR_COLOUR, i * 3, 3);
            STAR_PHASE[i] = random.nextFloat() * Mth.TWO_PI;
            STAR_SPEED[i] = 0.6F + random.nextFloat() * 2.4F;
            STAR_PULSE[i] = random.nextFloat() < 0.03F ? 0.85F : 0.3F; // a few variable stars
        }
        for (Constellation c : CONSTELLATIONS) {
            List<float[]> dirs = new ArrayList<>();
            for (float[] s : c.stars()) {
                float x = Mth.sin((c.x() + s[0]) * Mth.DEG_TO_RAD);
                float z = Mth.sin((c.z() + s[1]) * Mth.DEG_TO_RAD);
                float y = -Mth.sqrt(Math.max(0.0F, 1.0F - x * x - z * z));
                dirs.add(new float[]{x, y, z});
                CONSTELLATION_STARS.add(new float[]{x, y, z});
            }
            for (int[] link : c.links()) {
                float[] a = dirs.get(link[0]);
                float[] b = dirs.get(link[1]);
                CONSTELLATION_LINKS.add(new float[]{a[0], a[1], a[2], b[0], b[1], b[2]});
            }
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

    private BehemoonSky() {
    }

    // ------------------------------------------------------------------ the dimension's effects

    /** The dimension's special effects (registered as behemothmoon:behemoon): the sky is drawn by the mod. */
    public static final class Effects extends DimensionSpecialEffects {
        public Effects() {
            super(192.0F, true, SkyType.NORMAL, false, false);
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 colour, float brightness) {
            float[] tint = nightTint();
            float night = 1.0F - Mth.clamp(brightness, 0.0F, 1.0F);
            return colour.multiply(brightness * 0.94F + 0.06F, brightness * 0.94F + 0.06F, brightness * 0.91F + 0.09F)
                    .add(tint[0] * night * 0.07F, tint[1] * night * 0.07F, tint[2] * night * 0.07F);
        }

        @Override
        public boolean isFoggyAt(int x, int y) {
            return false;
        }

        @Nullable
        @Override
        public float[] getSunriseColor(float timeOfDay, float partialTicks) {
            float f = Mth.cos(timeOfDay * Mth.TWO_PI);
            if (f < -0.4F || f > 0.4F) {
                return null;
            }
            float t = f / 0.4F * 0.5F + 0.5F;
            float alpha = 1.0F - (1.0F - Mth.sin(t * Mth.PI)) * 0.99F;
            alpha *= alpha;
            float[][] lands = {
                    {0.62F + t * 0.33F, 0.74F + t * 0.2F, 0.64F - t * 0.24F},   // teal turning to gold
                    {0.82F + t * 0.18F, 0.36F + t * t * 0.42F, 0.66F - t * 0.36F}, // violet turning to orange
                    {0.92F, 0.12F + t * t * 0.26F, 0.08F},                         // blood red
            };
            float[] out = blend(lands);
            return new float[]{out[0], out[1], out[2], alpha};
        }

        @Override
        public boolean renderSky(ClientLevel level, int ticks, float partialTick, PoseStack poseStack, Camera camera,
                                 Matrix4f projectionMatrix, boolean isFoggy, Runnable setupFog) {
            BehemoonSky.render(level, partialTick, poseStack, camera, isFoggy, setupFog);
            return true;
        }
    }

    private static float[] blend(float[][] lands) {
        float[] out = new float[3];
        for (int l = 0; l < 3; l++) {
            for (int c = 0; c < 3; c++) {
                out[c] += lands[l][c] * LAND[l];
            }
        }
        return out;
    }

    private static float[] nightTint() {
        return blend(NIGHT_TINT);
    }

    // ------------------------------------------------------------------ ticking

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || !Behemoon.is(level) || mc.isPaused()) {
            if (level == null || !Behemoon.is(level)) {
                placed = false;
                METEORS.clear();
                novaStar = -1;
            }
            return;
        }
        // which land is around
        Vec3 at = mc.gameRenderer.getMainCamera().getPosition();
        Holder<Biome> biome = level.getBiome(BlockPos.containing(at));
        int land = biome.is(Behemoon.SELENIAN_VALE) ? 0 : biome.is(Behemoon.REGOLITH_SEAS) ? 1 : 2;
        for (int l = 0; l < 3; l++) {
            float target = l == land ? 1.0F : 0.0F;
            LAND[l] = placed ? LAND[l] + (target - LAND[l]) * 0.02F : target;
        }
        placed = true;

        // shooting stars, more on some nights; a nova now and then
        float night = Mth.clamp(level.getStarBrightness(1.0F) * 2.0F, 0.0F, 1.0F);
        RandomSource random = level.getRandom();
        long day = level.getDayTime() / 24000L;
        int odds = day % 7 == 3 ? 25 : 140; // a shower every seventh night
        if (night > 0.4F && random.nextInt(odds) == 0 && METEORS.size() < 6) {
            float az = random.nextFloat() * Mth.TWO_PI;
            float el = (25.0F + random.nextFloat() * 50.0F) * Mth.DEG_TO_RAD;
            Vector3f from = new Vector3f(Mth.cos(el) * Mth.sin(az), Mth.sin(el), Mth.cos(el) * Mth.cos(az));
            Vector3f side = new Vector3f(random.nextFloat() - 0.5F, 0.0F, random.nextFloat() - 0.5F).normalize();
            float length = 0.25F + random.nextFloat() * 0.3F;
            Vector3f to = new Vector3f(from).add(side.mul(length)).add(0.0F, -0.12F - random.nextFloat() * 0.18F, 0.0F).normalize();
            METEORS.add(new Meteor(from, to, 12 + random.nextInt(14), 0.35F + random.nextFloat() * 0.35F));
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

    // ------------------------------------------------------------------ drawing

    private static void render(ClientLevel level, float partial, PoseStack pose, Camera camera, boolean isFoggy, Runnable setupFog) {
        setupFog.run();
        if (isFoggy) {
            return;
        }
        FogType fog = camera.getFluidInCamera();
        if (fog == FogType.POWDER_SNOW || fog == FogType.LAVA
                || camera.getEntity() instanceof LivingEntity living && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float night = Mth.clamp(level.getStarBrightness(partial) * 2.0F, 0.0F, 1.0F);
        float clear = 1.0F - level.getRainLevel(partial);
        float time = (level.getGameTime() % 240000L + partial) / 20.0F;
        double days = (level.getDayTime() + partial) / 24000.0;
        float[] tint = nightTint();

        // the sky's base: the game's colour for this place, tinted at night by the land
        Vec3 sky = level.getSkyColor(camera.getPosition(), partial);
        FogRenderer.levelFogColor();
        RenderSystem.depthMask(false);
        RenderSystem.setShaderColor((float) sky.x + tint[0] * 0.11F * night, (float) sky.y + tint[1] * 0.11F * night,
                (float) sky.z + tint[2] * 0.11F * night, 1.0F);
        RenderSystem.setShader(GameRenderer::getPositionShader);
        disc(pose.last().pose(), 16.0F);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        sunrise(level, partial, pose);

        FogRenderer.setupNoFog();
        RenderSystem.disableCull(); // the quads face the eye whichever way they were built
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        additive();

        boolean shaders = shaders();
        float[] land = blend(DAY_GLOW);

        // the air above the horizon glows with the colour of the land (also under shaders, which draw their own sky)
        airglow(buffer, pose.last().pose(), night, clear, tint, land, shaders);

        // the night: the galaxy, the stars, the constellations (they turn with the sky)
        float dark = night * clear;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.XP.rotationDegrees(level.getTimeOfDay(partial) * 360.0F));
        Matrix4f turning = pose.last().pose();
        if (dark > 0.01F) {
            nebula(buffer, turning, dark, tint);
            if (!shaders) {
                stars(buffer, turning, dark, time); // shaders draw their own field of stars
            }
            galaxies(buffer, turning, dark);
            constellations(buffer, turning, dark, time);
        }
        pose.popPose();

        // at night only: the world you came from, always at the same place, and the three moons
        float shown = smooth(Mth.clamp((night - 0.12F) / 0.55F, 0.0F, 1.0F)) * clear;
        if (shown > 0.005F) {
            normal();
            world(pose, shown);
            for (Moon moon : MOONS) {
                moon(pose, level, partial, days, moon, shown);
            }
        }

        // the two suns
        additive();
        suns(pose, level, partial, clear, shaders);

        // shooting stars (in the camera's sky, not the turning one)
        if (dark > 0.01F) {
            meteors(buffer, pose.last().pose(), dark, partial);
        }

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
        setupFog.run();

        // under the horizon, the dark
        if (mc.player != null && mc.player.getEyePosition(partial).y - level.getLevelData().getHorizonHeight(level) < 0.0) {
            RenderSystem.setShader(GameRenderer::getPositionShader);
            RenderSystem.setShaderColor(0.0F, 0.0F, 0.0F, 1.0F);
            pose.pushPose();
            pose.translate(0.0F, 12.0F, 0.0F);
            disc(pose.last().pose(), -16.0F);
            pose.popPose();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        RenderSystem.depthMask(true);
    }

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

    /** The flat disc of the sky (as the game draws it), above or below. */
    private static void disc(Matrix4f matrix, float y) {
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION);
        float f = Math.signum(y) * 512.0F;
        buffer.vertex(matrix, 0.0F, y, 0.0F).endVertex();
        for (int i = -180; i <= 180; i += 45) {
            buffer.vertex(matrix, f * Mth.cos(i * Mth.DEG_TO_RAD), y, 512.0F * Mth.sin(i * Mth.DEG_TO_RAD)).endVertex();
        }
        BufferUploader.drawWithShader(buffer.end());
    }

    /** The glow of dawn and dusk on the horizon, coloured by the land. */
    private static void sunrise(ClientLevel level, float partial, PoseStack pose) {
        float[] c = level.effects().getSunriseColor(level.getTimeOfDay(partial), partial);
        if (c == null) {
            return;
        }
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(level.getSunAngle(partial)) < 0.0F ? 180.0F : 0.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(90.0F));
        Matrix4f m = pose.last().pose();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        buffer.vertex(m, 0.0F, 100.0F, 0.0F).color(c[0], c[1], c[2], c[3]).endVertex();
        for (int i = 0; i <= 16; i++) {
            float a = i * Mth.TWO_PI / 16.0F;
            float s = Mth.sin(a);
            float co = Mth.cos(a);
            buffer.vertex(m, s * 120.0F, co * 120.0F, -co * 40.0F * c[3]).color(c[0], c[1], c[2], 0.0F).endVertex();
        }
        BufferUploader.drawWithShader(buffer.end());
        pose.popPose();
    }

    // ------------------------------------------------------------------ quads

    private static void vertex(BufferBuilder b, Matrix4f m, float x, float y, float z, float u, float v, float r, float g, float bl, float a) {
        b.vertex(m, x, y, z).uv(u, v).color(r, g, bl, a).endVertex();
    }

    /** A square facing the eye, at 100 blocks in that direction. */
    private static void billboard(BufferBuilder b, Matrix4f m, float dx, float dy, float dz, float size,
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
        // v = d x u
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
    private static void band(BufferBuilder b, Matrix4f m, float[] p, float[] q, float width, float r, float g, float bl, float a0, float a1) {
        float ax = p[0] * 100.0F, ay = p[1] * 100.0F, az = p[2] * 100.0F;
        float bx = q[0] * 100.0F, by = q[1] * 100.0F, bz = q[2] * 100.0F;
        float dx = bx - ax, dy = by - ay, dz = bz - az;
        // across = (b - a) x a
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

    // ------------------------------------------------------------------ the night

    private static void nebula(BufferBuilder b, Matrix4f m, float dark, float[] tint) {
        texture(NEBULA);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        // a great circle through the midnight zenith, a little tilted
        Vector3f n = new Vector3f(0.82F, 0.16F, 0.55F).normalize();
        Vector3f e1 = new Vector3f(0.0F, 1.0F, 0.0F).sub(new Vector3f(n).mul(n.y)).normalize();
        Vector3f e2 = new Vector3f(n).cross(e1).normalize();
        float half = 22.0F * Mth.DEG_TO_RAD;
        float ch = Mth.cos(half) * 100.0F, sh = Mth.sin(half) * 100.0F;
        float r = 0.82F + tint[0] * 0.18F, g = 0.82F + tint[1] * 0.18F, bl = 0.82F + tint[2] * 0.18F;
        float a = dark * 0.9F;
        int segments = 48;
        for (int i = 0; i < segments; i++) {
            float p0 = i * Mth.TWO_PI / segments;
            float p1 = (i + 1) * Mth.TWO_PI / segments;
            float c0x = e1.x * Mth.cos(p0) + e2.x * Mth.sin(p0), c0y = e1.y * Mth.cos(p0) + e2.y * Mth.sin(p0), c0z = e1.z * Mth.cos(p0) + e2.z * Mth.sin(p0);
            float c1x = e1.x * Mth.cos(p1) + e2.x * Mth.sin(p1), c1y = e1.y * Mth.cos(p1) + e2.y * Mth.sin(p1), c1z = e1.z * Mth.cos(p1) + e2.z * Mth.sin(p1);
            float u0 = (float) i / segments, u1 = (float) (i + 1) / segments;
            vertex(b, m, c0x * ch - n.x * sh, c0y * ch - n.y * sh, c0z * ch - n.z * sh, u0, 1.0F, r, g, bl, a);
            vertex(b, m, c1x * ch - n.x * sh, c1y * ch - n.y * sh, c1z * ch - n.z * sh, u1, 1.0F, r, g, bl, a);
            vertex(b, m, c1x * ch + n.x * sh, c1y * ch + n.y * sh, c1z * ch + n.z * sh, u1, 0.0F, r, g, bl, a);
            vertex(b, m, c0x * ch + n.x * sh, c0y * ch + n.y * sh, c0z * ch + n.z * sh, u0, 0.0F, r, g, bl, a);
        }
        BufferUploader.drawWithShader(b.end());
    }

    private static void stars(BufferBuilder b, Matrix4f m, float dark, float time) {
        texture(STAR);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < STARS; i++) {
            float twinkle = 1.0F - STAR_PULSE[i] * (0.5F + 0.5F * Mth.sin(time * STAR_SPEED[i] + STAR_PHASE[i]));
            float size = STAR_SIZE[i];
            float a = STAR_ALPHA[i] * twinkle * dark;
            if (i == novaStar) {
                float t = (float) novaAge / NOVA_LIFE;
                float flare = t < 0.08F ? t / 0.08F : (float) Math.pow(1.0F - (t - 0.08F) / 0.92F, 2.0);
                size += flare * 2.4F;
                a = Math.max(a, flare * dark);
            }
            if (a < 0.02F) {
                continue;
            }
            billboard(b, m, STAR_DIR[i * 3], STAR_DIR[i * 3 + 1], STAR_DIR[i * 3 + 2], size, 0.0F, 0.0F, 1.0F, 1.0F,
                    STAR_COLOUR[i * 3], STAR_COLOUR[i * 3 + 1], STAR_COLOUR[i * 3 + 2], a);
        }
        BufferUploader.drawWithShader(b.end());
    }

    private static void galaxies(BufferBuilder b, Matrix4f m, float dark) {
        texture(GALAXY);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (float[] g : GALAXIES) {
            float l = Mth.sqrt(g[0] * g[0] + g[1] * g[1] + g[2] * g[2]);
            billboard(b, m, g[0] / l, g[1] / l, g[2] / l, g[3], 0.0F, 0.0F, 1.0F, 1.0F, g[4], g[5], g[6], dark * 0.85F);
        }
        BufferUploader.drawWithShader(b.end());
    }

    private static void constellations(BufferBuilder b, Matrix4f m, float dark, float time) {
        texture(LINE);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (float[] link : CONSTELLATION_LINKS) {
            band(b, m, new float[]{link[0], link[1], link[2]}, new float[]{link[3], link[4], link[5]}, 0.12F,
                    0.75F, 0.85F, 1.0F, dark * 0.22F, dark * 0.22F);
        }
        BufferUploader.drawWithShader(b.end());
        texture(STAR);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int i = 0;
        for (float[] s : CONSTELLATION_STARS) {
            float twinkle = 0.85F + 0.15F * Mth.sin(time * 1.3F + i++ * 1.7F);
            billboard(b, m, s[0], s[1], s[2], 1.25F, 0.0F, 0.0F, 1.0F, 1.0F, 0.9F, 0.95F, 1.0F, dark * twinkle);
        }
        BufferUploader.drawWithShader(b.end());
    }

    private static void meteors(BufferBuilder b, Matrix4f m, float dark, float partial) {
        if (METEORS.isEmpty()) {
            return;
        }
        texture(STREAK);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        List<float[]> heads = new ArrayList<>();
        for (Meteor meteor : METEORS) {
            float t = (meteor.age + partial) / meteor.life;
            if (t > 1.0F) {
                continue;
            }
            float a = Mth.sin(t * Mth.PI) * dark;
            Vector3f head = new Vector3f(meteor.from).lerp(meteor.to, t).normalize();
            Vector3f tail = new Vector3f(meteor.from).lerp(meteor.to, Math.max(0.0F, t - 0.35F)).normalize();
            band(b, m, new float[]{tail.x, tail.y, tail.z}, new float[]{head.x, head.y, head.z}, meteor.width, 1.0F, 0.95F, 0.9F, a, a);
            heads.add(new float[]{head.x, head.y, head.z, a, meteor.width});
        }
        BufferUploader.drawWithShader(b.end());
        texture(STAR);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (float[] h : heads) {
            billboard(b, m, h[0], h[1], h[2], h[4] * 3.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.95F, h[3]);
        }
        BufferUploader.drawWithShader(b.end());
    }

    // ------------------------------------------------------------------ worlds and moons

    /** A square at 100 blocks straight up in the current frame (the way the game draws its sun). */
    private static void up(BufferBuilder b, Matrix4f m, float size, float u0, float v0, float u1, float v1, float r, float g, float bl, float a) {
        vertex(b, m, -size, 100.0F, -size, u0, v0, r, g, bl, a);
        vertex(b, m, size, 100.0F, -size, u1, v0, r, g, bl, a);
        vertex(b, m, size, 100.0F, size, u1, v1, r, g, bl, a);
        vertex(b, m, -size, 100.0F, size, u0, v1, r, g, bl, a);
    }

    private static void draw(ResourceLocation texture, Matrix4f m, float size, float u0, float v0, float u1, float v1, float r, float g, float bl, float a) {
        if (a < 0.005F) {
            return;
        }
        texture(texture);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        up(b, m, size, u0, v0, u1, v1, r, g, bl, a);
        BufferUploader.drawWithShader(b.end());
    }

    private static float smooth(float t) {
        return t * t * (3.0F - 2.0F * t);
    }

    /** The glow of the air: a ring above the horizon, coloured by the land; stronger at night. */
    private static void airglow(BufferBuilder b, Matrix4f m, float night, float clear, float[] tint, float[] day, boolean shaders) {
        texture(AIRGLOW);
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float low = -8.0F * Mth.DEG_TO_RAD, high = 58.0F * Mth.DEG_TO_RAD;
        float yl = Mth.sin(low) * 100.0F, rl = Mth.cos(low) * 100.0F;
        float yh = Mth.sin(high) * 100.0F, rh = Mth.cos(high) * 100.0F;
        float a = (night * (shaders ? 0.42F : 0.55F) + (1.0F - night) * 0.16F) * (0.4F + 0.6F * clear);
        float r = Mth.lerp(night, day[0], tint[0]), g = Mth.lerp(night, day[1], tint[1]), bl = Mth.lerp(night, day[2], tint[2]);
        int segments = 32;
        for (int i = 0; i < segments; i++) {
            float a0 = i * Mth.TWO_PI / segments, a1 = (i + 1) * Mth.TWO_PI / segments;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            vertex(b, m, c0 * rl, yl, s0 * rl, 0.0F, 1.0F, r, g, bl, a);
            vertex(b, m, c1 * rl, yl, s1 * rl, 1.0F, 1.0F, r, g, bl, a);
            vertex(b, m, c1 * rh, yh, s1 * rh, 1.0F, 0.0F, r, g, bl, a);
            vertex(b, m, c0 * rh, yh, s0 * rh, 0.0F, 0.0F, r, g, bl, a);
        }
        BufferUploader.drawWithShader(b.end());
    }

    private static void world(PoseStack pose, float shown) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(145.0F));
        pose.mulPose(Axis.XP.rotationDegrees(90.0F - 31.0F));
        pose.mulPose(Axis.YP.rotationDegrees(-20.0F));
        draw(WORLD, pose.last().pose(), 15.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, shown);
        pose.popPose();
    }

    private static void moon(PoseStack pose, ClientLevel level, float partial, double days, Moon moon, float shown) {
        // its angle from the sun: 0 = opposite (full), 180 = with the sun (new)
        float elongation = (float) Mth.positiveModulo(moon.start() + days * moon.drift(), 360.0);
        int phase = Mth.floor((elongation + 22.5F) / 45.0F) & 7;
        float u0 = (phase & 3) * 0.25F;
        float v0 = (phase >> 2) * 0.5F;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(moon.tilt()));
        pose.mulPose(Axis.XP.rotationDegrees(level.getTimeOfDay(partial) * 360.0F + 180.0F + elongation));
        // its dark side is painted in the texture: it hides the stars behind it
        draw(moon.texture(), pose.last().pose(), moon.size(), u0, v0, u0 + 0.25F, v0 + 0.5F, 1.0F, 1.0F, 1.0F, shown);
        pose.popPose();
    }

    private static void suns(PoseStack pose, ClientLevel level, float partial, float clear, boolean shaders) {
        float[] colour = blend(SUN_COLOUR);
        float[] second = blend(SECOND_SUN);
        float size = 0.0F, secondSize = 0.0F;
        for (int l = 0; l < 3; l++) {
            size += SUN_SIZE[l] * LAND[l];
            secondSize += SECOND_SIZE[l] * LAND[l];
        }
        // shaders make bright things glow by themselves: softer suns, no halo
        float bright = shaders ? 0.55F : 1.0F;
        float angle = level.getTimeOfDay(partial) * 360.0F;
        // the first sun, where the game's sun is (the light and the shadows follow it)
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.XP.rotationDegrees(angle));
        Matrix4f m = pose.last().pose();
        if (!shaders) {
            draw(HALO, m, 34.0F * size, 0.0F, 0.0F, 1.0F, 1.0F, colour[0], colour[1], colour[2], 0.14F * clear);
        }
        draw(SUN, m, 17.0F * size, 0.0F, 0.0F, 1.0F, 1.0F, colour[0], colour[1], colour[2], bright * clear);
        pose.popPose();
        // the second sun, on its own path, trailing the first
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(22.0F));
        pose.mulPose(Axis.XP.rotationDegrees(angle + 34.0F));
        m = pose.last().pose();
        if (!shaders) {
            draw(HALO, m, 20.0F * secondSize, 0.0F, 0.0F, 1.0F, 1.0F, second[0], second[1], second[2], 0.12F * clear);
        }
        draw(SUN, m, 10.0F * secondSize, 0.0F, 0.0F, 1.0F, 1.0F, second[0], second[1], second[2], 0.9F * bright * clear);
        pose.popPose();
    }

    // ------------------------------------------------------------------ shaders

    @Nullable
    private static Object irisApi;
    @Nullable
    private static java.lang.reflect.Method irisInUse;
    private static boolean irisLooked;

    /** Whether a shader pack is in use (Oculus / Iris), asked without depending on them. */
    private static boolean shaders() {
        if (!irisLooked) {
            irisLooked = true;
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisApi = api.getMethod("getInstance").invoke(null);
                irisInUse = api.getMethod("isShaderPackInUse");
            } catch (Throwable ignored) {
                irisInUse = null;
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
