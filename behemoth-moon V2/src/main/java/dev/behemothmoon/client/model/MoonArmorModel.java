package dev.behemothmoon.client.model;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/**
 * A 3D armour of Behemoon (v2.12.0): one model per material holding the four pieces (geometry in MoonArmorMeshes).
 * Each piece is a group under the humanoid part it follows (head_helmet under the head, the leggings' groups under
 * the body and the legs...); for each slot only that slot's groups are shown, so mixed sets draw right.
 */
public class MoonArmorModel extends HumanoidModel<LivingEntity> {

    public static ModelLayerLocation layer(String material) {
        return new ModelLayerLocation(BehemothMoon.id(material + "_armor"), "main");
    }

    private final ModelPart helmet, bodyChest, rightArmChest, leftArmChest, bodyLegs, rightLegLegs, leftLegLegs, rightBoot, leftBoot;

    public MoonArmorModel(ModelPart root) {
        super(root);
        this.helmet = head.getChild("head_helmet");
        this.bodyChest = body.getChild("body_chestplate");
        this.rightArmChest = rightArm.getChild("right_arm_chestplate");
        this.leftArmChest = leftArm.getChild("left_arm_chestplate");
        this.bodyLegs = body.getChild("body_leggings");
        this.rightLegLegs = rightLeg.getChild("right_leg_leggings");
        this.leftLegLegs = leftLeg.getChild("left_leg_leggings");
        this.rightBoot = rightLeg.getChild("right_leg_boots");
        this.leftBoot = leftLeg.getChild("left_leg_boots");
    }

    /** Shows only the groups of that slot (the humanoid parts' own visibility is copied from the wearer by Forge). */
    public MoonArmorModel forSlot(EquipmentSlot slot) {
        helmet.visible = slot == EquipmentSlot.HEAD;
        bodyChest.visible = rightArmChest.visible = leftArmChest.visible = slot == EquipmentSlot.CHEST;
        bodyLegs.visible = rightLegLegs.visible = leftLegLegs.visible = slot == EquipmentSlot.LEGS;
        rightBoot.visible = leftBoot.visible = slot == EquipmentSlot.FEET;
        return this;
    }

    /** For the glow pass: the humanoid parts this slot needs. */
    public void showParts(EquipmentSlot slot) {
        setAllVisible(false);
        switch (slot) {
            case HEAD -> head.visible = true;
            case CHEST -> body.visible = rightArm.visible = leftArm.visible = true;
            case LEGS -> body.visible = rightLeg.visible = leftLeg.visible = true;
            default -> rightLeg.visible = leftLeg.visible = true;
        }
        forSlot(slot);
    }
}
