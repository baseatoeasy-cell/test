package dev.sentinelles.client;

import net.minecraft.world.level.block.state.BlockState;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.sentinelles.Sentinelles;
import dev.sentinelles.turret.TurretBlockEntity;
import dev.sentinelles.turret.TurretType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.EnumMap;
import java.util.Map;

/** Draws the turret's head, turned toward its target (yaw) and tilted (pitch), with a small recoil. */
public class TurretRenderer implements BlockEntityRenderer<TurretBlockEntity> {

    private static final Map<TurretType, ResourceLocation> HEADS = new EnumMap<>(TurretType.class);

    static {
        for (TurretType type : TurretType.values()) {
            HEADS.put(type, Sentinelles.id("block/" + type.id() + "_turret_head"));
        }
    }

    public TurretRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static ResourceLocation headModel(TurretType type) {
        return HEADS.get(type);
    }

    @Override
    public void render(TurretBlockEntity turret, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
                       int light, int overlay) {
        BlockState state = turret.getBlockState();
        if (state.hasProperty(dev.sentinelles.turret.TurretBlock.CARRIED) && state.getValue(dev.sentinelles.turret.TurretBlock.CARRIED)) return;
        draw(turret, partialTick, poseStack, buffers, light, overlay);
        if (turret.type().focuses()) {
            BehemoonTurrets.beam(turret, partialTick, poseStack, buffers);
        }
    }

    /** The beam goes far beyond the block: it is drawn even when the block itself is behind the player. */
    @Override
    public boolean shouldRenderOffScreen(TurretBlockEntity turret) {
        return turret.type().focuses();
    }

    @Override
    public int getViewDistance() {
        return 80;
    }

    /**
     * Draws a carried turret (base and head) wherever the pose stack says: called by the mod that moves it (Thieves of
     * the Tides draws the turrets on its ships with the ship, smoothly, instead of at their block).
     */
    public static void renderCarried(TurretBlockEntity turret, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
                                     int light, int overlay) {
        BlockState state = turret.getBlockState();
        if (state.hasProperty(dev.sentinelles.turret.TurretBlock.CARRIED)) state = state.setValue(dev.sentinelles.turret.TurretBlock.CARRIED, false);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, poseStack, buffers, light, overlay);
        draw(turret, partialTick, poseStack, buffers, light, overlay);
    }

    private static void draw(TurretBlockEntity turret, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
                             int light, int overlay) {
        TurretType type = turret.type();
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(headModel(type));
        float yaw = Mth.rotLerp(partialTick, turret.prevYaw, turret.yaw);
        float pitch = Mth.lerp(partialTick, turret.prevPitch, turret.pitch);
        float pivot = (float) type.pivotY();

        poseStack.pushPose();
        // turn the whole turret to the face it is attached to (same rotation as the blockstate)
        int[] angles = dev.sentinelles.turret.TurretOrientation.angles(turret.facing());
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-angles[1]));
        poseStack.mulPose(Axis.XP.rotationDegrees(-angles[0]));
        poseStack.translate(-0.5F, -0.5F, -0.5F);
        poseStack.translate(0.5F, pivot, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        if (type == TurretType.BALLISTA) {
            BehemoonTurrets.ballista(turret, partialTick, pitch, poseStack, buffers, light, overlay);
            poseStack.popPose();
            return;
        }
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        if (turret.recoil > 0) {
            poseStack.translate(0.0F, 0.0F, (turret.recoil - partialTick) * 0.015F);
        }
        poseStack.translate(-0.5F, -pivot, -0.5F);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(poseStack.last(),
                buffers.getBuffer(Sheets.cutoutBlockSheet()), null, model, 1.0F, 1.0F, 1.0F, light, overlay);
        if (type.focuses()) {
            BehemoonTurrets.ring(turret, partialTick, poseStack, buffers, overlay);
        }
        poseStack.popPose();
    }
}
