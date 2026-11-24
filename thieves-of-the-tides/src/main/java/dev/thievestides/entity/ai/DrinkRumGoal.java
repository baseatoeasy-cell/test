package dev.thievestides.entity.ai;

import dev.thievestides.ThievesTides;
import dev.thievestides.entity.Seafarer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;

import java.util.EnumSet;

/**
 * Wounded in a fight: a swig of rum heals and gives a short boost. Pirates are used to it: only the good effects,
 * none of the nausea or slowness a player gets from the bottle.
 */
public class DrinkRumGoal extends Goal {
    private final PathfinderMob mob;
    private final Seafarer crew;
    private int ticks;
    private int lastDrink = -400;
    private ItemStack weapon = ItemStack.EMPTY;

    public DrinkRumGoal(PathfinderMob mob) {
        this.mob = mob;
        this.crew = (Seafarer) mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return crew.hasRum() && mob.getHealth() < mob.getMaxHealth() * 0.5F && mob.getTarget() != null && mob.tickCount - lastDrink > 240;
    }

    @Override
    public boolean canContinueToUse() {
        return ticks < Seafarer.duration(Seafarer.DRINK);
    }

    @Override
    public void start() {
        ticks = 0;
        crew.setAiming(false);
        crew.playAnim(Seafarer.DRINK);
        mob.getNavigation().stop();
        if (oneHand()) {
            weapon = mob.getMainHandItem().copy();
            mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ThievesTides.RUM.get()));
        } else {
            mob.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ThievesTides.RUM.get()));
            mob.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ticks++;
        if (ticks % 7 == 3 && ticks < 30) mob.playSound(SoundEvents.GENERIC_DRINK, 0.5F, 0.9F + mob.getRandom().nextFloat() * 0.2F);
        if (ticks == 31) {
            mob.heal(mob.getMaxHealth() * 0.35F);
            mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 0));
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 0));
            mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 0));
            mob.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
            // every rank of pirate (sailor, gunner, captain, Grand Corsair): only the good side of the bottle,
            // and it even washes away whatever harmful effect they had
            for (var bad : new java.util.ArrayList<>(mob.getActiveEffectsMap().keySet())) {
                if (bad.getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL) mob.removeEffect(bad);
            }
            crew.useRum();
        }
    }

    @Override
    public void stop() {
        if (oneHand()) {
            if (!weapon.isEmpty()) mob.setItemSlot(EquipmentSlot.MAINHAND, weapon);
            weapon = ItemStack.EMPTY;
        } else {
            mob.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }
        lastDrink = mob.tickCount;
    }

    private boolean oneHand() {
        return mob instanceof dev.thievestides.entity.PirateEntity p && p.drinksWithWeaponHand();
    }
}
