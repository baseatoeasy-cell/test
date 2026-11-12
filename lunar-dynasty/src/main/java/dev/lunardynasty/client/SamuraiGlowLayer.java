package dev.lunardynasty.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lunardynasty.item.SamuraiArmorItem;
import dev.lunardynasty.item.SamuraiTheme;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/**
 * Draws the glowing parts of the samurai armor (crystals, eyes, moon crests) full-bright on top of the armor,
 * with the "_glowmask" textures. The Behemoth set glows at 65% and at full strength under the Behemoth Moon.
 */
public class SamuraiGlowLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int FULL_BRIGHT = 0xF000F0;

    public SamuraiGlowLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isInvisible()) {
            return;
        }
        for (EquipmentSlot slot : SLOTS) {
            if (!(entity.getItemBySlot(slot).getItem() instanceof SamuraiArmorItem armor)) {
                continue;
            }
            HumanoidModel<LivingEntity> model = SamuraiArmorModels.get(armor.theme(), slot);
            ((HumanoidModel) getParentModel()).copyPropertiesTo(model);
            model.setAllVisible(false);
            switch (slot) {
                case HEAD -> model.head.visible = true;
                case CHEST -> {
                    model.body.visible = true;
                    model.rightArm.visible = true;
                    model.leftArm.visible = true;
                }
                case LEGS -> {
                    model.body.visible = true;
                    model.rightLeg.visible = true;
                    model.leftLeg.visible = true;
                }
                default -> {
                    model.rightLeg.visible = true;
                    model.leftLeg.visible = true;
                }
            }
            float k = armor.theme() == SamuraiTheme.BEHEMOTH && !ClientAccess.behemothMoonHere() ? 0.65F : 1.0F;
            model.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(SamuraiArmorModels.glowTexture(armor.theme()))),
                    FULL_BRIGHT, OverlayTexture.NO_OVERLAY, k, k, k, 1.0F);
        }
    }
}
