package dev.thievestides.client;

import dev.thievestides.ThievesTides;
import net.minecraft.world.entity.Mob;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.item.ItemStack;

/** Humanoid model: holds its weapon, aims the flintlock with the arm stretched out. */
public class PirateModel<T extends Mob> extends HumanoidModel<T> {
    public PirateModel(ModelPart root) {
        super(root);
    }

    @Override
    public void prepareMobModel(T pirate, float limbSwing, float limbSwingAmount, float partialTick) {
        rightArmPose = ArmPose.EMPTY;
        leftArmPose = ArmPose.EMPTY;
        ItemStack main = pirate.getMainHandItem();
        if (main.is(ThievesTides.FLINTLOCK.get()) && pirate.isAggressive()) {
            rightArmPose = ArmPose.CROSSBOW_HOLD;
        } else if (!main.isEmpty()) {
            rightArmPose = ArmPose.ITEM;
        }
        super.prepareMobModel(pirate, limbSwing, limbSwingAmount, partialTick);
    }
}
