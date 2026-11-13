package dev.behemoon.pirates.client;

import dev.behemoon.pirates.BehemoonPirates;
import dev.behemoon.pirates.entity.PirateEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.item.ItemStack;

/** Humanoid model: holds its weapon, aims the flintlock with the arm stretched out. */
public class PirateModel extends HumanoidModel<PirateEntity> {
    public PirateModel(ModelPart root) {
        super(root);
    }

    @Override
    public void prepareMobModel(PirateEntity pirate, float limbSwing, float limbSwingAmount, float partialTick) {
        rightArmPose = ArmPose.EMPTY;
        leftArmPose = ArmPose.EMPTY;
        ItemStack main = pirate.getMainHandItem();
        if (main.is(BehemoonPirates.FLINTLOCK.get()) && pirate.isAggressive()) {
            rightArmPose = ArmPose.CROSSBOW_HOLD;
        } else if (!main.isEmpty()) {
            rightArmPose = ArmPose.ITEM;
        }
        super.prepareMobModel(pirate, limbSwing, limbSwingAmount, partialTick);
    }
}
