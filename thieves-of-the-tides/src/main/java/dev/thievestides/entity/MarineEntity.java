package dev.thievestides.entity;

import dev.thievestides.ThievesTides;
import dev.thievestides.entity.ai.GunAttackGoal;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Navy rifleman: shoulders his musket, fires, reloads with the ramrod. Never fights hand to hand: steps back to shoot. */
public class MarineEntity extends NavyEntity {

    public MarineEntity(EntityType<? extends MarineEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return navyAttributes(30.0, 5.0, 4.0).add(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE, 44.0);
    }

    @Override
    protected int variantCount() {
        return 4;
    }

    @Override
    protected void registerAttackGoals() {
        // Riflemen never fight hand to hand: they keep their distance and shoot (up to 40 blocks).
        goalSelector.addGoal(2, new GunAttackGoal(this, 1.0, 40.0F, 20, 56, () -> true).keepDistance(6.0F));
    }

    @Override
    protected void equip() {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ThievesTides.MUSKET.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.04F);
    }

    @Override
    public boolean isSheathed() {
        return false;
    }

    @Override
    public void fireGun(LivingEntity target) {
        // ~90 % of the shots hit a standing man at 40 blocks
        Guns.shoot(this, target, 9.0F * dev.thievestides.PaliersLink.gunScale(this), 4.2F, 0.55F, true);
    }
}
