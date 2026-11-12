package dev.behemothmoon.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.SkyWatcherDawnModel;
import dev.behemothmoon.client.model.SkyWatcherDuskModel;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.opengl.GL11;

/**
 * Draws the Presences in the sky: a colossal bust rising beyond the horizon, facing the player wherever they are
 * (it is "infinitely" far away, like the sun), ghostly translucent, with glowing eyes.
 * <ul>
 *     <li>Drawn right after the sky, before the world: mountains, trees and clouds pass in front of it.</li>
 *     <li>Fades in when it appears and with the light (sunrise / dusk), fades in rain and in the Behemoth fog.</li>
 *     <li>Looking straight at it: its eyes burn brighter, and you hear it (a deep chord by day, a heartbeat by night).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class SkyWatcherRenderer {

    private static final ResourceLocation DAWN_TEX = BehemothMoon.id("textures/entity/watcher_dawn.png");
    private static final ResourceLocation DAWN_GLOW = BehemothMoon.id("textures/entity/watcher_dawn_glow.png");
    private static final ResourceLocation DUSK_TEX = BehemothMoon.id("textures/entity/watcher_dusk.png");
    private static final ResourceLocation DUSK_GLOW = BehemothMoon.id("textures/entity/watcher_dusk_glow.png");
    /** Distance (blocks) at which the bust is drawn, and its scale (model pixels are 1/16 block). */
    private static final float DISTANCE = 110.0F;
    private static final float SCALE = 26.0F;
    /** How far below the horizon its base stands (fraction of the distance). */
    private static final float SINK = 0.2F;
    /** Height of its eyes above the base, in blocks before scaling (model: about 38 px). */
    private static final float EYES = 38.0F / 16.0F;

    private static int wanted;
    private static float wantedAzimuth;
    private static int shown;
    private static float azimuth;
    private static float presence;
    private static float previousPresence;
    private static float stare;
    private static float previousStare;
    private static int soundCooldown;

    private static SkyWatcherDawnModel dawnModel;
    private static SkyWatcherDuskModel duskModel;

    private SkyWatcherRenderer() {
    }

    /** From the server: which Presence watches now (0 none, 1 dawn, 2 dusk), and from which direction. */
    public static void sync(int kind, float az) {
        wanted = kind;
        wantedAzimuth = az;
    }

    // ------------------------------------------------------------------ tick: fades, staring

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        previousPresence = presence;
        previousStare = stare;
        if (mc.level == null || mc.player == null) {
            presence = previousPresence = 0.0F;
            shown = 0;
            wanted = 0;
            return;
        }
        boolean here = mc.level.dimension() == Level.OVERWORLD;
        if (shown != wanted || !here || Math.abs(azimuth - wantedAzimuth) > 0.01F) {
            presence = Math.max(0.0F, presence - 0.02F); // the old one fades away first
            if (presence <= 0.0F && here) {
                shown = wanted;
                azimuth = wantedAzimuth;
            }
        } else if (shown != 0) {
            presence = Math.min(1.0F, presence + 0.004F); // ~12 s to rise out of the haze
        }
        // Looking straight at it?
        float visible = presence * daylight(mc.level, shown, 1.0F);
        boolean staring = false;
        if (shown != 0 && visible > 0.3F && mc.gameRenderer.getMainCamera().getFluidInCamera() == FogType.NONE) {
            Vec3 eyes = eyesDirection();
            staring = mc.player.getViewVector(1.0F).dot(eyes) > 0.975 && mc.level.canSeeSky(mc.player.blockPosition().above());
        }
        stare = Mth.clamp(stare + (staring ? 0.05F : -0.03F), 0.0F, 1.0F);
        if (soundCooldown > 0) {
            soundCooldown--;
        }
        if (staring && stare > 0.6F && soundCooldown <= 0) {
            soundCooldown = 600;
            if (shown == 1) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BEACON_AMBIENT, 0.5F, 0.9F));
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.6F, 0.5F));
            } else {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WARDEN_HEARTBEAT, 0.5F, 1.0F));
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.4F, 0.15F));
            }
        }
    }

    /** Direction from the camera to its eyes. */
    private static Vec3 eyesDirection() {
        double a = Math.toRadians(azimuth);
        double y = -DISTANCE * SINK + EYES * SCALE;
        return new Vec3(Math.cos(a) * DISTANCE, y, Math.sin(a) * DISTANCE).normalize();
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
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || shown == 0) {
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
        float age = (float) (level.getGameTime() % 240000L) + partial;
        if (shown == 1) {
            ((SkyWatcherDawnModel) model).pose(age);
        } else {
            ((SkyWatcherDuskModel) model).pose(age);
        }
        float look = Mth.lerp(partial, previousStare, stare);

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        Lighting.setupLevel(pose.last().pose());
        double a = Math.toRadians(azimuth);
        double dx = Math.cos(a);
        double dz = Math.sin(a);
        pose.translate(dx * DISTANCE, -DISTANCE * SINK, dz * DISTANCE);
        // face the camera (same convention as the living entity renderer)
        float yaw = (float) Math.toDegrees(Math.atan2(dx, -dz));
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        pose.mulPose(Axis.XP.rotationDegrees(6.0F)); // leaning slightly over the world
        pose.scale(-SCALE, -SCALE, SCALE);
        pose.translate(0.0F, -1.501F, 0.0F);

        FogRenderer.setupNoFog();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        ResourceLocation tex = shown == 1 ? DAWN_TEX : DUSK_TEX;
        ResourceLocation glow = shown == 1 ? DAWN_GLOW : DUSK_GLOW;
        float alpha = (shown == 1 ? 0.72F : 0.85F) * vis;
        RenderType body = RenderType.entityTranslucent(tex);
        model.renderToBuffer(pose, buffers.getBuffer(body), 0xF000F0, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, alpha);
        buffers.endBatch(body);
        // the eyes, the halo, the crystals: brighter when you stare back, slowly pulsing
        float pulse = 0.85F + 0.15F * Mth.sin(age * 0.05F);
        float shine = Math.min(1.0F, vis * pulse * (0.75F + 0.25F * look) + 0.25F * look * vis);
        RenderType eyes = RenderType.eyes(glow);
        model.renderToBuffer(pose, buffers.getBuffer(eyes), 0xF000F0, OverlayTexture.NO_OVERLAY, shine, shine, shine, 1.0F);
        buffers.endBatch(eyes);
        pose.popPose();

        // it stays behind everything: the world is drawn over it
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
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
}
