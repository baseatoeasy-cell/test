package dev.thievestides.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.thievestides.ThievesTides;
import dev.thievestides.block.PirateCannonBlock;
import dev.thievestides.block.PirateCannonBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws an aimed cannon: the carriage turned about the middle of its two blocks, the barrel raised on its trunnions and
 * kicking back when it fires. A manned cannon follows its gunner's view every frame.
 */
public class CannonRenderer implements BlockEntityRenderer<PirateCannonBlockEntity> {
    public static final ResourceLocation CARRIAGE = ThievesTides.id("block/cannon_carriage");
    public static final ResourceLocation BARREL = ThievesTides.id("block/cannon_barrel");

    public CannonRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(PirateCannonBlockEntity cannon, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = cannon.getBlockState();
        if (!state.hasProperty(PirateCannonBlock.BARREL) || state.getValue(PirateCannonBlock.BARREL)) return;
        Direction facing = state.getValue(PirateCannonBlock.FACING);
        float yaw = cannon.getYaw(), pitch = cannon.getPitch();
        if (cannon.getManner() != null && cannon.getLevel() != null) {
            Player p = cannon.getLevel().getPlayerByUUID(cannon.getManner());
            if (p != null) {
                float base = facing.toYRot();
                yaw = base + Mth.clamp(Mth.wrapDegrees(p.getViewYRot(partialTick) - base), -PirateCannonBlockEntity.MAX_TRAVERSE, PirateCannonBlockEntity.MAX_TRAVERSE);
                pitch = Mth.clamp(-p.getViewXRot(partialTick), PirateCannonBlockEntity.MIN_PITCH, PirateCannonBlockEntity.MAX_PITCH);
            }
        }
        float traverse = Mth.wrapDegrees(yaw - facing.toYRot());
        float recoil = cannon.recoil > 0 ? Mth.sin((cannon.recoil - partialTick) / 10.0F * Mth.PI) * 0.25F : 0.0F;
        var models = Minecraft.getInstance().getModelManager();
        VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
        var renderer = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        int modelY = switch (facing) { case EAST -> 90; case SOUTH -> 180; case WEST -> 270; default -> 0; };

        pose.pushPose();
        // into the NORTH-facing frame of the models
        pose.translate(0.5, 0.0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-modelY));
        pose.translate(-0.5, 0.0, -0.5);
        // traverse: the whole gun turns about the middle of its two blocks
        pose.translate(0.5, 0.0, PirateCannonBlockEntity.TRAVERSE_Z);
        pose.mulPose(Axis.YP.rotationDegrees(-traverse));
        pose.translate(-0.5, 0.0, -PirateCannonBlockEntity.TRAVERSE_Z);
        renderer.renderModel(pose.last(), vc, null, models.getModel(CARRIAGE), 1.0F, 1.0F, 1.0F, light, overlay);
        // elevation on the trunnions, then the recoil
        pose.translate(0.5, PirateCannonBlockEntity.TRUNNION_Y, PirateCannonBlockEntity.TRUNNION_Z);
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.translate(0.0, 0.0, recoil);
        pose.translate(-0.5, -PirateCannonBlockEntity.TRUNNION_Y, -PirateCannonBlockEntity.TRUNNION_Z);
        renderer.renderModel(pose.last(), vc, null, models.getModel(BARREL), 1.0F, 1.0F, 1.0F, light, overlay);
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(PirateCannonBlockEntity cannon) {
        return true;
    }
}
