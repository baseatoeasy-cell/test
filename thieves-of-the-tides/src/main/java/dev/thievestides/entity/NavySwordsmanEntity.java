package dev.thievestides.entity;

import dev.thievestides.ThievesTides;
import dev.thievestides.entity.ai.SaberAttackGoal;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Navy swordsman: boards and repels boarders with the cutlass. */
public class NavySwordsmanEntity extends NavyEntity {
    public NavySwordsmanEntity(EntityType<? extends NavySwordsmanEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return navyAttributes(36.0, 1.0, 6.0);
    }

    @Override
    protected int variantCount() {
        return 4;
    }

    @Override
    protected void registerAttackGoals() {
        goalSelector.addGoal(2, new SaberAttackGoal(this, 1.15, 24, () -> true, SLASH_R, SLASH_L, THRUST));
    }

    @Override
    protected void equip() {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ThievesTides.NAVY_CUTLASS.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.05F);
    }
}
