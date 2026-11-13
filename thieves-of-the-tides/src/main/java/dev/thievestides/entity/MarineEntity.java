package dev.thievestides.entity;

import dev.thievestides.ThievesTides;
import dev.thievestides.entity.ai.GunAttackGoal;
import dev.thievestides.entity.ai.SaberAttackGoal;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Navy rifleman: shoulders his musket, fires, reloads with the ramrod, and uses the bayonet up close. */
public class MarineEntity extends NavyEntity {
    private boolean bayonet;

    public MarineEntity(EntityType<? extends MarineEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return navyAttributes(30.0, 5.0, 4.0);
    }

    @Override
    protected int variantCount() {
        return 4;
    }

    @Override
    protected void registerAttackGoals() {
        goalSelector.addGoal(2, new GunAttackGoal(this, 1.0, 22.0F, 24, 62, () -> !bayonet));
        goalSelector.addGoal(2, new SaberAttackGoal(this, 1.1, 24, () -> bayonet, THRUST));
    }

    @Override
    protected void equip() {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ThievesTides.MUSKET.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.04F);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (target != null) {
            double d2 = distanceToSqr(target);
            bayonet = bayonet ? d2 < 25.0 : d2 < 9.0;
        }
    }

    @Override
    public boolean isSheathed() {
        return false;
    }

    @Override
    public void fireGun(LivingEntity target) {
        Guns.shoot(this, target, 9.0F, 3.6F, 3.0F, true);
    }
}
