package dev.behemothmoon.client;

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
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * Behemoon's sky (v2.8.0). Each biome colours it (data: sky and fog colours - bright turquoise-blue over the Seleniens,
 * grey-orange over the Crescent's seas, blood-red over the Legion); over the Selenian vale, a second sun, pale and
 * turquoise, follows the first on its own path. The dimension's effects dim the fog at night like the Overworld's.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class BehemoonSky {

    private static final ResourceLocation SUN = new ResourceLocation("textures/environment/sun.png");
    /** How much of the second sun shows (fades in and out as one walks in and out of the Selenian vale). */
    private static float selenian;

    private BehemoonSky() {
    }

    /** The dimension's special effects (registered as behemothmoon:behemoon). */
    public static final class Effects extends DimensionSpecialEffects {
        public Effects() {
            super(192.0F, true, SkyType.NORMAL, false, false);
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 colour, float brightness) {
            return colour.multiply(brightness * 0.94F + 0.06F, brightness * 0.94F + 0.06F, brightness * 0.91F + 0.09F);
        }

        @Override
        public boolean isFoggyAt(int x, int y) {
            return false;
        }
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !Behemoon.is(level)) {
            selenian = 0.0F;
            return;
        }
        Camera camera = event.getCamera();
        if (camera.getFluidInCamera() != FogType.NONE) {
            return;
        }
        boolean inVale = level.getBiome(BlockPos.containing(camera.getPosition())).is(Behemoon.SELENIAN_VALE);
        selenian += ((inVale ? 1.0F : 0.0F) - selenian) * 0.02F;
        float partial = event.getPartialTick();
        float day = Mth.clamp(1.0F - level.getStarBrightness(partial) * 2.2F, 0.0F, 1.0F);
        float alpha = selenian * day * (1.0F - level.getRainLevel(partial));
        if (alpha < 0.01F) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(22.0F));                                          // its own path across the sky
        pose.mulPose(Axis.XP.rotationDegrees(level.getTimeOfDay(partial) * 360.0F + 34.0F)); // it trails the first sun
        Matrix4f matrix = pose.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE,
                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ZERO);
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, SUN);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float size = 21.0F;
        float r = 0.72F, g = 1.0F, b = 0.94F;
        buffer.vertex(matrix, -size, 100.0F, -size).uv(0.0F, 0.0F).color(r, g, b, alpha).endVertex();
        buffer.vertex(matrix, size, 100.0F, -size).uv(1.0F, 0.0F).color(r, g, b, alpha).endVertex();
        buffer.vertex(matrix, size, 100.0F, size).uv(1.0F, 1.0F).color(r, g, b, alpha).endVertex();
        buffer.vertex(matrix, -size, 100.0F, size).uv(0.0F, 1.0F).color(r, g, b, alpha).endVertex();
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        pose.popPose();
    }
}
