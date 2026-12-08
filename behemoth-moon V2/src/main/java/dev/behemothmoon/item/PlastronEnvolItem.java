package dev.behemothmoon.item;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;

/**
 * v2.20.0 - Plastron d'Envol de jade (sheet 07): a selenite chestplate grafted with four Draconic Scales, carrying the
 * two wings of the Jade Dragon. Selenite's protection; it glides like elytra (same take-off, same controls, rockets
 * work) at twice their speed (client: PlastronFlight), losing 1 durability every 20 ticks in flight, and no longer
 * glides when one point is left. Worn, it is drawn from its own 3D model (client: PlastronLayer), the vanilla
 * armour layer stays empty.
 */
public class PlastronEnvolItem extends ArmorItem {

    public PlastronEnvolItem(Properties properties) {
        super(MoonMaterials.MoonArmor.SELENITE, Type.CHESTPLATE, properties);
    }

    @Override
    public boolean canElytraFly(ItemStack stack, LivingEntity entity) {
        return ElytraItem.isFlyEnabled(stack);
    }

    @Override
    public boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flightTicks) {
        if (!entity.level().isClientSide) {
            int next = flightTicks + 1;
            if (next % 20 == 0) {
                stack.hurtAndBreak(1, entity, e -> e.broadcastBreakEvent(EquipmentSlot.CHEST));
            }
            entity.gameEvent(net.minecraft.world.level.gameevent.GameEvent.ELYTRA_GLIDE);
        }
        return true;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return "behemothmoon:textures/models/armor/empty.png";
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(dev.behemothmoon.registry.ValeFarm.ECAILLE.get()) || super.isValidRepairItem(stack, repair);
    }
}
