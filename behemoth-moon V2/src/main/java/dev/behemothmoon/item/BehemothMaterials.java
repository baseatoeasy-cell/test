package dev.behemothmoon.item;

import dev.behemothmoon.registry.ModItems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * "Netherite+" materials, forged from Behemoth Ingots. For comparison, netherite: tool level 4, 2031 uses,
 * +4 attack, armor 3/8/6/3, toughness 3, knockback resistance 0.1.
 * Since 1.4 armor, toughness and weapon damage are 75% higher than the 1.3 values (armor 4/9/7/4 -> 7/16/12/7,
 * toughness 4 -> 7, sword 9 -> 16, warhammer 14 -> 25).
 */
public final class BehemothMaterials {

    private BehemothMaterials() {
    }

    public enum BehemothTier implements Tier {
        INSTANCE;

        @Override
        public int getUses() {
            return 2800;
        }

        @Override
        public float getSpeed() {
            return 10.0F;
        }

        @Override
        public float getAttackDamageBonus() {
            return 5.0F;
        }

        @Override
        public int getLevel() {
            return 4;
        }

        @Override
        public int getEnchantmentValue() {
            return 18;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(ModItems.BEHEMOTH_INGOT.get());
        }
    }

    public enum BehemothArmor implements ArmorMaterial {
        INSTANCE;

        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            int base = switch (type) {
                case HELMET -> 11;
                case CHESTPLATE -> 16;
                case LEGGINGS -> 15;
                case BOOTS -> 13;
            };
            return base * 42;
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return switch (type) {
                case HELMET -> 7;
                case CHESTPLATE -> 16;
                case LEGGINGS -> 12;
                case BOOTS -> 7;
            };
        }

        @Override
        public int getEnchantmentValue() {
            return 18;
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_NETHERITE;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(ModItems.BEHEMOTH_INGOT.get());
        }

        /** "modid:name": Forge looks for textures/models/armor/behemoth_layer_1.png in the behemothmoon namespace. */
        @Override
        public String getName() {
            return "behemothmoon:behemoth";
        }

        @Override
        public float getToughness() {
            return 7.0F;
        }

        @Override
        public float getKnockbackResistance() {
            return 0.15F;
        }
    }
}
