package dev.behemothmoon.client.fx;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.BehemoonSky;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * v2.38.2-vesh2 (Alexandre, 27/12: with Complementary not one of the lights of the moon or of Khar'Zuul was there) - while a shader pack
 * (Oculus, Iris) makes its picture of the world, only its own programs may paint: ours are refused, all of them. So under a pack they
 * wait until its picture is finished (AFTER_LEVEL) and go over it, behind and in front of what it drew: its depth is still there.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class SousPack {

    private static boolean actif;
    private static ShaderInstance lumiere;
    private static TextureTarget copie;
    private static int cadre = -1, couleur = -1;
    private static boolean ouvert;
    private static java.lang.reflect.Method ombres;
    private static Object api;
    private static boolean cherche;

    private SousPack() {
    }

    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class NaissanceSousPack {
        @SubscribeEvent
        public static void lumieresDuPack(RegisterShadersEvent e) {
            KharZuulScene.Naissance.un(e, "pack_lumiere", DefaultVertexFormat.POSITION, s -> lumiere = s);
        }
    }

    /** Is a shader pack making this image? */
    public static boolean actif() {
        return actif;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void image(TickEvent.RenderTickEvent e) {
        if (e.phase == TickEvent.Phase.START) {
            actif = BehemoonSky.shaders();
        }
    }

    /** Is this the time to draw what belongs at a stage of the plain game? Under a pack: once its picture is done. */
    public static boolean etape(RenderLevelStageEvent e, RenderLevelStageEvent.Stage sans) {
        return e.getStage() == (actif ? RenderLevelStageEvent.Stage.AFTER_LEVEL : sans);
    }

    /** The pack draws everything a first time for its shadows, seen from the sun: nothing must be learnt from that picture. */
    public static boolean ombre() {
        if (!actif) {
            return false;
        }
        try {
            if (!cherche) {
                cherche = true;
                Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                api = c.getMethod("getInstance").invoke(null);
                ombres = c.getMethod("isRenderingShadowPass");
            }
            return ombres != null && Boolean.TRUE.equals(ombres.invoke(api));
        } catch (ReflectiveOperationException | LinkageError x) {
            ombres = null;
            return false;
        }
    }

    static float loin() {
        return Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0F;
    }

    /** From here to {@link #fermer} one paints on the finished picture with its depth to be read, not tested. */
    static boolean ouvrir() {
        RenderTarget m = Minecraft.getInstance().getMainRenderTarget();
        if (copie == null) {
            copie = new TextureTarget(m.width, m.height, false, Minecraft.ON_OSX);
        } else if (copie.width != m.width || copie.height != m.height) {
            copie.resize(m.width, m.height, Minecraft.ON_OSX);
        }
        if (cadre < 0) {
            cadre = GlStateManager.glGenFramebuffers();
        }
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, cadre);
        if (couleur != m.getColorTextureId()) {
            couleur = m.getColorTextureId();
            GlStateManager._glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, couleur, 0);
            int etat = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
            if (etat != GL30.GL_FRAMEBUFFER_COMPLETE) {
                BehemothMoon.LOGGER.warn("[Behemoon] the picture of the shader pack cannot be painted on: {}", etat);
                couleur = -1;
                m.bindWrite(true);
                return false;
            }
        }
        GlStateManager._viewport(0, 0, m.width, m.height);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        ouvert = true;
        return true;
    }

    static void fermer() {
        ouvert = false;
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
    }

    static boolean peint() {
        return ouvert;
    }

    /** What a sky must know to stay behind things, and to take in the furthest of them. */
    static void profondeur(ShaderInstance s, Matrix4f projection) {
        RenderTarget m = Minecraft.getInstance().getMainRenderTarget();
        s.safeGetUniform("Pack").set(ouvert ? 1.0F : 0.0F);
        if (ouvert) {
            RenderSystem.setShaderTexture(0, m.getDepthTextureId());
            s.safeGetUniform("InvProj").set(new Matrix4f(projection).invert());
            s.safeGetUniform("Ecran").set((float) m.width, (float) m.height);
            s.safeGetUniform("Loin").set(0.66F * loin(), 0.97F * loin());
        }
    }

    /**
     * The world, relit: what is dark goes to one colour, what is bright to another; fires keep theirs. force: how much of it;
     * soi: how much of its own colours each thing keeps.
     */
    static void eclairer(float force, Vector3f sombre, Vector3f clair, float gain, float soi) {
        if (lumiere == null || !ouvert || force < 0.004F) {
            return;
        }
        RenderTarget m = Minecraft.getInstance().getMainRenderTarget();
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, cadre);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copie.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, m.width, m.height, 0, 0, m.width, m.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, cadre);
        RenderSystem.disableBlend();
        RenderSystem.colorMask(true, true, true, false);
        RenderSystem.setShader(() -> lumiere);
        RenderSystem.setShaderTexture(0, copie.getColorTextureId());
        RenderSystem.setShaderTexture(1, m.getDepthTextureId());
        lumiere.safeGetUniform("Force").set(force);
        lumiere.safeGetUniform("Sombre").set(sombre.x, sombre.y, sombre.z);
        lumiere.safeGetUniform("Clair").set(clair.x, clair.y, clair.z);
        lumiere.safeGetUniform("Gain").set(gain);
        lumiere.safeGetUniform("Soi").set(soi);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        b.vertex(-1, -1, 0).endVertex();
        b.vertex(1, -1, 0).endVertex();
        b.vertex(1, 1, 0).endVertex();
        b.vertex(-1, 1, 0).endVertex();
        BufferUploader.drawWithShader(b.end());
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static Matrix4f avant;
    /** (trial of the automatic pictures: how the finished picture is painted on) */
    public static int essai = 1;
    public static boolean bavard;

    /** The world's own matrices, whatever the pack has left behind: the view goes in with each thing drawn. */
    static void placer(RenderLevelStageEvent e) {
        if (bavard) {
            bavard = false;
            BehemothMoon.LOGGER.info("[SkyShots] film: matrices, essai {}\nprojection {}\nevenement {}\nvue {}\npose {}\ncadre {} principal {} test {} {} masque {} ciseaux {} borne {} erreur {} {}", essai, RenderSystem.getProjectionMatrix(), e.getProjectionMatrix(), RenderSystem.getModelViewMatrix(),
                    e.getPoseStack().last().pose(), GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING), Minecraft.getInstance().getMainRenderTarget().frameBufferId, GL11.glIsEnabled(GL11.GL_DEPTH_TEST), GL11.glGetInteger(GL11.GL_DEPTH_FUNC), GL11.glGetInteger(GL11.GL_COLOR_WRITEMASK),
                    GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), GL11.glGetFloat(GL11.GL_DEPTH_RANGE), GL11.glGetError(), sonde());
            Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        }
        avant = null;
        if (essai == 0) {
            return;
        }
        avant = new Matrix4f(RenderSystem.getProjectionMatrix());
        RenderSystem.setProjectionMatrix(new Matrix4f(e.getProjectionMatrix()), com.mojang.blaze3d.vertex.VertexSorting.DISTANCE_TO_ORIGIN);
        var s = RenderSystem.getModelViewStack();
        s.pushPose();
        s.setIdentity();
        RenderSystem.applyModelViewMatrix();
    }

    static void deplacer() {
        if (avant != null) {
            RenderSystem.setProjectionMatrix(avant, com.mojang.blaze3d.vertex.VertexSorting.DISTANCE_TO_ORIGIN);
            RenderSystem.getModelViewStack().popPose();
            RenderSystem.applyModelViewMatrix();
        }
    }

    /** For the automatic pictures: what the depth of the finished picture holds, in the middle and at the four quarters. */
    public static String sonde() {
        RenderTarget m = Minecraft.getInstance().getMainRenderTarget();
        float[] f = new float[1];
        StringBuilder b = new StringBuilder("pack " + actif + ", profondeur");
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, m.frameBufferId);
        for (int[] q : new int[][]{{2, 2}, {1, 1}, {3, 1}, {1, 3}, {3, 3}, {2, 1}, {2, 3}}) {
            GL11.glReadPixels(m.width * q[0] / 4, m.height * q[1] / 4, 1, 1, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, f);
            b.append(String.format(java.util.Locale.ROOT, " %.6f", f[0]));
        }
        return b.toString();
    }
}
