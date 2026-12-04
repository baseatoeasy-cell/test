package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.BehemothArmorModel;
import dev.behemothmoon.item.BehemothArmorItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * The glowing parts of the 3D Behemoth armour (crystals, seams, runes, the moon core): drawn full-bright like the
 * Behemoth creatures' crystals, on whoever wears it (players, armour stands, zombies...). Shaders treat it as an
 * emissive "eyes" layer, so it shines with them too.
 */
public class BehemothArmorGlowLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {

    private static final RenderType OUTER_GLOW = ArmorGlowType.of(new ResourceLocation(BehemothMoon.MOD_ID, "textures/models/armor/behemoth_outer_glow.png"));
    private static final RenderType INNER_GLOW = ArmorGlowType.of(new ResourceLocation(BehemothMoon.MOD_ID, "textures/models/armor/behemoth_inner_glow.png"));
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HEAD};

    public BehemothArmorGlowLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    /** Full-bright, additive pass with the glow texture of the model this slot uses (shared with the Epic Fight compat). */
    public static RenderType glowType(EquipmentSlot slot) {
        return slot == EquipmentSlot.LEGS ? INNER_GLOW : OUTER_GLOW;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, T entity, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isInvisible() || !(this.getParentModel() instanceof HumanoidModel)) {
            return;
        }
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = entity.getItemBySlot(slot);
            // v2.12.0: the armours of Behemoon glow the same way, on their own 3D models (v2.13.0: outer / inner), and
            // their light breathes slowly
            if (stack.getItem() instanceof dev.behemothmoon.item.MoonArmorItem moon && moon.getEquipmentSlot() == slot) {
                dev.behemothmoon.client.model.MoonArmorModel model = MoonArmorModels.forSlot(moon.moon, slot);
                if (model != null) {
                    ((HumanoidModel) this.getParentModel()).copyPropertiesTo(model);
                    show(model, slot);
                    float breath = 0.82F + 0.18F * net.minecraft.util.Mth.sin(ageInTicks * 0.07F);
                    model.renderToBuffer(poseStack, buffers.getBuffer(ArmorGlowType.of(new ResourceLocation(moon.glow(slot)))),
                            LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, breath, breath, breath, 1.0F);
                }
                continue;
            }
            if (!(stack.getItem() instanceof BehemothArmorItem piece) || piece.getEquipmentSlot() != slot) {
                continue;
            }
            BehemothArmorModel model = BehemothArmorModels.forSlot(slot);
            if (model == null) {
                continue;
            }
            ((HumanoidModel) this.getParentModel()).copyPropertiesTo(model);
            show(model, slot);
            model.renderToBuffer(poseStack, buffers.getBuffer(glowType(slot)),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    /** Only the parts of the piece in this slot, as the armour layer shows them. */
    private static void show(HumanoidModel<?> model, EquipmentSlot slot) {
        model.setAllVisible(false);
        switch (slot) {
            case HEAD -> {
                model.head.visible = true;
                model.hat.visible = true;
            }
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
    }
}
