package dev.thievestides.entity;

import dev.thievestides.ThievesTides;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

/** Elite pirate: fast, armoured, leaps at its prey. Sails on frigates and men-of-war. */
public class CorsairEntity extends PirateEntity {
    public CorsairEntity(EntityType<? extends CorsairEntity> type, Level level) {
        super(type, level);
        xpReward = 20;
    }

    public static AttributeSupplier.Builder createCorsairAttributes() {
        return createAttributes()
                .add(Attributes.MAX_HEALTH, 44.0)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.33)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.25);
    }

    @Override
    protected void registerAttackGoal() {
        goalSelector.addGoal(1, new LeapAtTargetGoal(this, 0.4F));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, false));
    }

    @Override
    public int grudgeValue() {
        return 2;
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        ItemStack saber = new ItemStack(ThievesTides.PIRATE_SABER.get());
        if (random.nextFloat() < 0.5F) saber.enchant(Enchantments.SHARPNESS, 1 + random.nextInt(2));
        setItemSlot(EquipmentSlot.MAINHAND, saber);
        setDropChance(EquipmentSlot.MAINHAND, 0.1F);
        if (random.nextFloat() < 0.5F) {
            setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CHAINMAIL_HELMET));
            setDropChance(EquipmentSlot.HEAD, 0.05F);
        }
    }
}
