package dev.thievestides.entity;

import dev.thievestides.ThievesTides;
import dev.thievestides.entity.ai.GunAttackGoal;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Pirate armed with a flintlock pistol: draws it from its holster, aims, fires and reloads. */
public class PirateGunnerEntity extends PirateEntity {
    public PirateGunnerEntity(EntityType<? extends PirateGunnerEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createGunnerAttributes() {
        return createAttributes().add(Attributes.MAX_HEALTH, 26.0).add(Attributes.ARMOR, 2.0);
    }

    @Override
    protected int variantCount() {
        return 4;
    }

    @Override
    protected void registerAttackGoal() {
        goalSelector.addGoal(2, new GunAttackGoal(this, 1.0, 20.0F, 18, 46, () -> true).keepDistance(4.0F));
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ThievesTides.FLINTLOCK.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.06F);
    }

    @Override
    public void fireGun(LivingEntity target) {
        Guns.shoot(this, target, 6.0F, 3.2F, 2.6F - level().getDifficulty().getId() * 0.4F, false);
    }
}
