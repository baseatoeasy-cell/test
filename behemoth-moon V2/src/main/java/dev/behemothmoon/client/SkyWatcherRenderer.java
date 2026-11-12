package dev.behemothmoon.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.SkyWatcherDawnModel;
import dev.behemothmoon.client.model.SkyWatcherDuskModel;
import dev.behemothmoon.registry.ModSounds;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;

/**
 * Draws the Presences in the sky: a colossal figure standing far beyond the horizon, high in the sky.
 * <ul>
 *     <li>Drawn right after the sky, before the world: mountains, trees and clouds pass in front of it.</li>
 *     <li>Below the waist it dissolves into the haze, smoothly (by elevation, vertex by vertex): no cut, never in the
 *     ground.</li>
 *     <li>It stands a few hundred blocks away and follows you: walk, and its head turns to keep looking at you while
 *     its body slowly turns after it.</li>
 *     <li>Its eyes burn (glow pass + light flares, so they shine with or without shaders); stare back and they burn
 *     brighter, it leans in, and you hear it.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class SkyWatcherRenderer {

    private static final ResourceLocation DAWN_TEX = BehemothMoon.id("textures/entity/watcher_dawn.png");
    private static final ResourceLocation DAWN_GLOW = BehemothMoon.id("textures/entity/watcher_dawn_glow.png");
    private static final ResourceLocation DUSK_TEX = BehemothMoon.id("textures/entity/watcher_dusk.png");
    private static final ResourceLocation DUSK_GLOW = BehemothMoon.id("textures/entity/watcher_dusk_glow.png");
    private static final ResourceLocation FLARE = BehemothMoon.id("textures/environment/presence_flare.png");

    /** Distance (blocks) at which it is drawn, and its scale (model pixels are 1/16 block). */
    private static final float DISTANCE = 110.0F;
    private static final float SCALE = 23.0F;
    /** Elevation of its waist above the horizon (degrees). */
    private static final float WAIST_ELEVATION = 9.0F;
    /** The dissolve (degrees of elevation): nothing left below FADE_LOW, solid above FADE_HIGH. */
    private static final float FADE_LOW = -1.0F;
    private static final float FADE_HIGH = 9.5F;
    /** It leans slightly over the world (degrees), a little more when you stare at it. */
    private static final float LEAN = 7.0F;
    /** Height of its eyes above the waist (model pixels). */
    private static final float EYES_PX = 36.5F;
    /** Where it "stands" (blocks, horizontally): far enough to be beyond everything, close enough to follow you. */
    private static final double ANCHOR = 230.0D;
    private static final double ANCHOR_MIN = 150.0D;
    private static final double ANCHOR_MAX = 340.0D;

    /** Our own buffers: every pass is drawn immediately, in order (depth pre-pass, body, glow, flares). */
    private static MultiBufferSource.BufferSource buffers;

    private static int wanted;
    private static float wantedAzimuth;
    private static int shown;
    private static float azimuth;
    private static float presence;
    private static float previousPresence;
    private static float stare;
    private static float previousStare;
    private static float look;
    private static int soundCooldown;

    private static boolean anchored;
    private static double anchorX;
    private static double anchorZ;
    private static boolean turned;
    private static float bodyYaw;
    private static float previousBodyYaw;
    private static float headYaw;
    private static float previousHeadYaw;

    private static SkyWatcherDawnModel dawnModel;
    private static SkyWatcherDuskModel duskModel;

    private SkyWatcherRenderer() {
    }

    /** From the server: which Presence watches now (0 none, 1 dawn, 2 dusk), and from which direction. */
    public static void sync(int kind, float az) {
        wanted = kind;
        wantedAzimuth = az;
    }

    /** How loud its hum should be now (0..1) for the given Presence. */
    static float humVolume(int kind) {
        if (shown != kind || kind == 0) {
            return 0.0F;
        }
        return Mth.clamp(0.6F * look + 0.45F * stare, 0.0F, 1.0F) * (kind == 1 ? 0.9F : 1.0F);
    }

    // ------------------------------------------------------------------ tick: fades, following you, staring

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        previousPresence = presence;
        previousStare = stare;
        previousBodyYaw = bodyYaw;
        previousHeadYaw = headYaw;
        PresenceSound.clientTick();
        if (mc.level == null || mc.player == null) {
            presence = previousPresence = 0.0F;
            stare = previousStare = look = 0.0F;
            shown = 0;
            wanted = 0;
            anchored = false;
            return;
        }
        boolean here = mc.level.dimension() == Level.OVERWORLD;
        if (shown != wanted || !here || Math.abs(azimuth - wantedAzimuth) > 0.01F) {
            presence = Math.max(0.0F, presence - 0.02F); // the old one fades away first
            if (presence <= 0.0F && here) {
                shown = wanted;
                azimuth = wantedAzimuth;
                anchored = false;
            }
        } else if (shown != 0) {
            presence = Math.min(1.0F, presence + 0.004F); // ~12 s to rise out of the haze
        }
        if (shown == 0) {
            look = Math.max(0.0F, look - 0.04F);
            stare = Math.max(0.0F, stare - 0.03F);
            return;
        }

        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        updateAnchor(cam);
        // its head follows you at once, its body slowly turns after it
        float toCamera = yawTowardCamera(cam);
        if (!turned) {
            bodyYaw = previousBodyYaw = headYaw = previousHeadYaw = toCamera;
            turned = true;
        }
        headYaw += Mth.clamp(Mth.wrapDegrees(toCamera - headYaw) * 0.12F, -6.0F, 6.0F);
        bodyYaw += Mth.clamp(Mth.wrapDegrees(toCamera - bodyYaw) * 0.006F, -0.4F, 0.4F);
        float twist = Mth.wrapDegrees(headYaw - bodyYaw);
        if (Math.abs(twist) > 55.0F) {
            bodyYaw = headYaw - Math.signum(twist) * 55.0F;
        }

        // are you looking at it?
        ClientLevel level = mc.level;
        float visible = presence * daylight(level, shown, 1.0F) * (1.0F - 0.6F * level.getRainLevel(1.0F));
        BlockPos at = BlockPos.containing(cam);
        boolean outdoors = level.getBrightness(LightLayer.SKY, at) >= 10;
        boolean clear = mc.gameRenderer.getMainCamera().getFluidInCamera() == FogType.NONE;
        double dot = mc.player.getViewVector(1.0F).dot(eyesDirection(cam));
        float lookTarget = outdoors && clear ? visible * smoothstep(0.55F, 0.96F, (float) dot) : 0.0F;
        look += Mth.clamp(lookTarget - look, -0.04F, 0.03F);
        boolean staring = visible > 0.3F && outdoors && clear && dot > 0.975D;
        stare = Mth.clamp(stare + (staring ? 0.04F : -0.03F), 0.0F, 1.0F);
        if (soundCooldown > 0) {
            soundCooldown--;
        }
        if (staring && stare > 0.6F && soundCooldown <= 0) {
            soundCooldown = 600;
            mc.getSoundManager().play(new SimpleSoundInstance(
                    (shown == 1 ? ModSounds.PRESENCE_DAWN_GAZE : ModSounds.PRESENCE_DUSK_GAZE).get().getLocation(),
                    SoundSource.AMBIENT, 0.9F, 1.0F, SoundInstance.createUnseededRandom(), false, 0,
                    SoundInstance.Attenuation.NONE, 0.0D, 0.0D, 0.0D, true));
        }
        PresenceSound.keep(shown, humVolume(shown));
    }

    /** Where it stands: it slides along to stay a few hundred blocks away from you, whatever you do. */
    private static void updateAnchor(Vec3 cam) {
        if (!anchored) {
            double a = Math.toRadians(azimuth);
            anchorX = cam.x + Math.cos(a) * ANCHOR;
            anchorZ = cam.z + Math.sin(a) * ANCHOR;
            anchored = true;
            turned = false;
            return;
        }
        double dx = anchorX - cam.x;
        double dz = anchorZ - cam.z;
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d < 1.0D) {
            double a = Math.toRadians(azimuth);
            dx = Math.cos(a);
            dz = Math.sin(a);
            d = 1.0D;
        }
        if (d > 1500.0D) { // teleported: keep its direction
            anchorX = cam.x + dx / d * ANCHOR;
            anchorZ = cam.z + dz / d * ANCHOR;
        } else if (d > ANCHOR_MAX || d < ANCHOR_MIN) {
            anchorX += (cam.x + dx / d * ANCHOR - anchorX) * 0.02D;
            anchorZ += (cam.z + dz / d * ANCHOR - anchorZ) * 0.02D;
        }
    }

    /** The yaw (entity convention) that faces the camera from where it stands. */
    private static float yawTowardCamera(Vec3 cam) {
        double dx = anchorX - cam.x;
        double dz = anchorZ - cam.z;
        return (float) Math.toDegrees(Math.atan2(dx, -dz));
    }

    private static double waistHeight() {
        return DISTANCE * Math.tan(Math.toRadians(WAIST_ELEVATION));
    }

    /** Direction from the camera to its eyes. */
    private static Vec3 eyesDirection(Vec3 cam) {
        double dx = anchorX - cam.x;
        double dz = anchorZ - cam.z;
        double len = Math.max(1.0E-3D, Math.sqrt(dx * dx + dz * dz));
        double y = waistHeight() + EYES_PX * SCALE / 16.0F;
        return new Vec3(dx / len * DISTANCE, y, dz / len * DISTANCE).normalize();
    }

    private static float smoothstep(float lo, float hi, float x) {
        float t = Mth.clamp((x - lo) / (hi - lo), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    /** 0..1: the Watcher of the Dawn shows by day, the Watcher of the Dusk by night, fading at sunrise and dusk. */
    private static float daylight(ClientLevel level, int kind, float partialTick) {
        float t = (float) Math.floorMod(level.getDayTime(), 24000L) + partialTick;
        if (kind == 1) {
            if (t >= 23000.0F) {
                return (t - 23000.0F) / 1000.0F;
            }
            if (t <= 11000.0F) {
                return 1.0F;
            }
            return t < 12500.0F ? 1.0F - (t - 11000.0F) / 1500.0F : 0.0F;
        }
        if (kind == 2) {
            if (t < 12500.0F || t >= 23500.0F) {
                return 0.0F;
            }
            if (t < 13500.0F) {
                return (t - 12500.0F) / 1000.0F;
            }
            return t <= 22500.0F ? 1.0F : 1.0F - (t - 22500.0F) / 1000.0F;
        }
        return 0.0F;
    }

    // ------------------------------------------------------------------ render

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || shown == 0 || !anchored) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level.dimension() != Level.OVERWORLD) {
            return;
        }
        Camera camera = event.getCamera();
        if (camera.getFluidInCamera() != FogType.NONE) {
            return;
        }
        float partial = event.getPartialTick();
        float vis = Mth.lerp(partial, previousPresence, presence) * daylight(level, shown, partial);
        vis *= 1.0F - 0.6F * level.getRainLevel(partial);
        vis *= 1.0F - 0.45F * ClientFog.strengthNow(partial);
        if (vis < 0.01F) {
            return;
        }
        HierarchicalModel<Entity> model = model(mc, shown);
        if (model == null) {
            return;
        }
        Vec3 cam = camera.getPosition();
        double dx = anchorX - cam.x;
        double dz = anchorZ - cam.z;
        double len = Math.max(1.0E-3D, Math.sqrt(dx * dx + dz * dz));
        dx /= len;
        dz /= len;
        float body = Mth.rotLerp(partial, previousBodyYaw, bodyYaw);
        float head = Mth.rotLerp(partial, previousHeadYaw, headYaw);
        float stared = Mth.lerp(partial, previousStare, stare);
        float age = (float) (level.getGameTime() % 240000L) + partial;

        // pose: the animation, then the head turned toward you and bowed to look down at you
        float lean = LEAN + 3.0F * stared;
        double waist = waistHeight();
        float eyesElevation = (float) Math.toDegrees(Math.atan2(waist + EYES_PX * SCALE / 16.0F, DISTANCE));
        float[][] eyesPx;
        if (shown == 1) {
            ((SkyWatcherDawnModel) model).pose(age);
            ((SkyWatcherDawnModel) model).look(Mth.wrapDegrees(head - body), eyesElevation * 0.8F - lean + 3.0F * stared);
            eyesPx = SkyWatcherDawnModel.EYES;
        } else {
            ((SkyWatcherDuskModel) model).pose(age);
            ((SkyWatcherDuskModel) model).look(Mth.wrapDegrees(head - body), eyesElevation * 0.8F - lean + 3.0F * stared);
            eyesPx = SkyWatcherDuskModel.EYES;
        }

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        Matrix4f view = new Matrix4f(pose.last().pose());
        Lighting.setupLevel(view);
        pose.translate(dx * DISTANCE, waist, dz * DISTANCE);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - body));
        pose.mulPose(Axis.XP.rotationDegrees(-lean));
        pose.scale(-SCALE, -SCALE, SCALE);
        pose.translate(0.0F, -1.501F, 0.0F);

        if (buffers == null) {
            buffers = MultiBufferSource.immediate(new BufferBuilder(1 << 16));
        }
        MultiBufferSource.BufferSource BUFFERS = buffers;
        FogRenderer.setupNoFog();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        ResourceLocation tex = shown == 1 ? DAWN_TEX : DUSK_TEX;
        ResourceLocation glow = shown == 1 ? DAWN_GLOW : DUSK_GLOW;
        FadingConsumer fading = new FadingConsumer(view, FADE_LOW, FADE_HIGH);
        // by day it is fully lit; by night the tyrant stays in a half-light, its eyes burning
        int light = shown == 1 ? LightTexture.pack(15, 15) : LightTexture.pack(11, 15);

        // 1) depth only: keeps the nearest surface, so the slightly translucent body never shows its insides
        RenderType depth = RenderType.entityCutoutNoCull(tex);
        RenderSystem.colorMask(false, false, false, false);
        model.renderToBuffer(pose, fading.wrap(BUFFERS.getBuffer(depth), false), light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        BUFFERS.endBatch(depth);
        RenderSystem.colorMask(true, true, true, true);

        // 2) the body
        float alpha = (shown == 1 ? 0.9F : 0.95F) * vis;
        RenderType bodyType = RenderType.entityTranslucent(tex);
        model.renderToBuffer(pose, fading.wrap(BUFFERS.getBuffer(bodyType), false), light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, alpha);
        BUFFERS.endBatch(bodyType);

        // 3) what glows (eyes, halo, crystals, glyphs): brighter when you stare back, slowly pulsing
        float pulse = 0.85F + 0.15F * Mth.sin(age * 0.05F);
        float shine = Math.min(1.0F, vis * pulse * (0.8F + 0.2F * stared) + 0.3F * stared * vis);
        RenderType glowType = RenderType.eyes(glow);
        model.renderToBuffer(pose, fading.wrap(BUFFERS.getBuffer(glowType), true), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, shine, shine, shine, 1.0F);
        BUFFERS.endBatch(glowType);

        // 4) the light of its eyes: soft flares facing you
        float r = shown == 1 ? 0.55F : 1.0F;
        float g = shown == 1 ? 1.0F : 0.12F;
        float b = shown == 1 ? 0.9F : 0.08F;
        float k = vis * pulse * (0.75F + 0.75F * stared);
        RenderType flareType = RenderType.eyes(FLARE);
        VertexConsumer flares = BUFFERS.getBuffer(flareType);
        for (float[] eye : eyesPx) {
            pose.pushPose();
            if (shown == 1) {
                ((SkyWatcherDawnModel) model).toHead(pose);
            } else {
                ((SkyWatcherDuskModel) model).toHead(pose);
            }
            pose.translate(eye[0] / 16.0F, eye[1] / 16.0F, (eye[2] - 1.5F) / 16.0F);
            Vector4f p = pose.last().pose().transform(new Vector4f(0.0F, 0.0F, 0.0F, 1.0F));
            pose.popPose();
            float size = eye[3] * SCALE / 16.0F * (1.0F + 0.5F * stared);
            flare(flares, p, size, r * k, g * k, b * k);
            flare(flares, p, size * 3.2F, r * k * 0.3F, g * k * 0.3F, b * k * 0.3F);
        }
        BUFFERS.endBatch(flareType);
        pose.popPose();

        // it stays behind everything: the world is drawn over it
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    /** A camera-facing square around p (view space). */
    private static void flare(VertexConsumer out, Vector4f p, float size, float r, float g, float b) {
        float x = p.x();
        float y = p.y();
        float z = p.z();
        int light = LightTexture.FULL_BRIGHT;
        int overlay = OverlayTexture.NO_OVERLAY;
        out.vertex(x - size, y - size, z, r, g, b, 1.0F, 0.0F, 1.0F, overlay, light, 0.0F, 0.0F, 1.0F);
        out.vertex(x + size, y - size, z, r, g, b, 1.0F, 1.0F, 1.0F, overlay, light, 0.0F, 0.0F, 1.0F);
        out.vertex(x + size, y + size, z, r, g, b, 1.0F, 1.0F, 0.0F, overlay, light, 0.0F, 0.0F, 1.0F);
        out.vertex(x - size, y + size, z, r, g, b, 1.0F, 0.0F, 0.0F, overlay, light, 0.0F, 0.0F, 1.0F);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static HierarchicalModel<Entity> model(Minecraft mc, int kind) {
        try {
            if (kind == 1) {
                if (dawnModel == null) {
                    dawnModel = new SkyWatcherDawnModel(mc.getEntityModels().bakeLayer(SkyWatcherDawnModel.LAYER));
                }
                return (HierarchicalModel) dawnModel;
            }
            if (duskModel == null) {
                duskModel = new SkyWatcherDuskModel(mc.getEntityModels().bakeLayer(SkyWatcherDuskModel.LAYER));
            }
            return (HierarchicalModel) duskModel;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** After a resource reload the baked layers change: build the models again. */
    public static void clearModels() {
        dawnModel = null;
        duskModel = null;
    }

    // ------------------------------------------------------------------ the dissolve

    /**
     * Fades every vertex by its elevation above the horizon (seen from the camera): the figure melts smoothly into
     * the haze below its waist, across all its cubes at once. Additive passes fade their colour, the others their
     * alpha.
     */
    private static final class FadingConsumer implements VertexConsumer {
        private final Matrix4f toWorld;
        private final float low;
        private final float high;
        private final Vector4f scratch = new Vector4f();
        private VertexConsumer out;
        private boolean additive;

        FadingConsumer(Matrix4f view, float lowDegrees, float highDegrees) {
            this.toWorld = new Matrix4f(view).invert();
            this.low = (float) Math.sin(Math.toRadians(lowDegrees));
            this.high = (float) Math.sin(Math.toRadians(highDegrees));
        }

        FadingConsumer wrap(VertexConsumer target, boolean additivePass) {
            this.out = target;
            this.additive = additivePass;
            return this;
        }

        private float fade(float x, float y, float z) {
            this.toWorld.transform(this.scratch.set(x, y, z, 1.0F));
            float len = (float) Math.sqrt(this.scratch.x() * this.scratch.x() + this.scratch.y() * this.scratch.y()
                    + this.scratch.z() * this.scratch.z());
            if (len < 1.0E-4F) {
                return 1.0F;
            }
            return smoothstep(this.low, this.high, this.scratch.y() / len);
        }

        @Override
        public void vertex(float x, float y, float z, float r, float g, float b, float a, float u, float v,
                           int overlay, int light, float nx, float ny, float nz) {
            float f = fade(x, y, z);
            if (this.additive) {
                this.out.vertex(x, y, z, r * f, g * f, b * f, a, u, v, overlay, light, nx, ny, nz);
            } else {
                this.out.vertex(x, y, z, r, g, b, a * f, u, v, overlay, light, nx, ny, nz);
            }
        }

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            this.out.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int r, int g, int b, int a) {
            this.out.color(r, g, b, a);
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            this.out.uv(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            this.out.overlayCoords(u, v);
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            this.out.uv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            this.out.normal(x, y, z);
            return this;
        }

        @Override
        public void endVertex() {
            this.out.endVertex();
        }

        @Override
        public void defaultColor(int r, int g, int b, int a) {
            this.out.defaultColor(r, g, b, a);
        }

        @Override
        public void unsetDefaultColor() {
            this.out.unsetDefaultColor();
        }
    }
}
