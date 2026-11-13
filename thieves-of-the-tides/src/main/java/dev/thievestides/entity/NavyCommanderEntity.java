package dev.thievestides.entity;

import dev.thievestides.ThievesTides;
import dev.thievestides.entity.ai.GunAttackGoal;
import dev.thievestides.entity.ai.SaberAttackGoal;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Navy commander: commands the ships of the line. Musket at range, great saber in close combat, rallies his men. */
public class NavyCommanderEntity extends NavyEntity {
    private boolean gunMode = true;
    private int rallyCooldown = 120;

    public NavyCommanderEntity(EntityType<? extends NavyCommanderEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 60;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return navyAttributes(160.0, 3.0, 12.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.ARMOR_TOUGHNESS, 2.0).add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected int variantCount() {
        return 2;
    }

    @Override
    protected void registerAttackGoals() {
        goalSelector.addGoal(2, new SaberAttackGoal(this, 1.2, 20, () -> !gunMode, SLASH_R, THRUST, SLASH_L, OVERHEAD));
        goalSelector.addGoal(2, new GunAttackGoal(this, 1.0, 26.0F, 20, 55, () -> gunMode));
    }

    @Override
    protected void equip() {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ThievesTides.MUSKET.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    @Override
    public boolean isSheathed() {
        return false;
    }

    @Override
    public float getVoicePitch() {
        return 0.75F;
    }

    @Override
    public void fireGun(LivingEntity target) {
        Guns.shoot(this, target, 12.0F, 3.8F, 2.0F, true);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;
        double d2 = distanceToSqr(target);
        boolean want = gunMode ? d2 > 30.0 : d2 > 72.0;
        if (want != gunMode) {
            gunMode = want;
            setAiming(false);
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(gunMode ? ThievesTides.MUSKET.get() : ThievesTides.GREAT_SABER.get()));
        }
        if (--rallyCooldown <= 0) {
            rallyCooldown = 300;
            if (!gunMode) playAnim(RALLY);
            playSound(ThievesTides.WAR_DRUM.get(), 1.2F, 1.2F);
            for (NavyEntity mate : level().getEntitiesOfClass(NavyEntity.class, getBoundingBox().inflate(16.0))) {
                mate.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 0));
            }
        }
    }
}
