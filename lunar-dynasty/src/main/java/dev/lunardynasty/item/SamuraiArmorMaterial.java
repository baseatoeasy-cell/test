package dev.lunardynasty.item;

import com.google.common.base.Suppliers;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Enderite samurai: 5/10/8/5, toughness 4.5 (Enderite armor +1 everywhere).
 * Behemoth samurai: 8/17/13/8, toughness 8 (Behemoth armor +1 everywhere).
 * Durability, enchantability and knockback resistance follow the source armors.
 */
public enum SamuraiArmorMaterial implements ArmorMaterial {
    ENDERITE("lunardynasty:enderite_samurai", 42, new int[]{5, 10, 8, 5}, 25, 4.5F, 0.1F,
            new ResourceLocation("enderite", "enderite_ingot")),
    BEHEMOTH("lunardynasty:behemoth_samurai", 42, new int[]{8, 17, 13, 8}, 18, 8.0F, 0.15F,
            new ResourceLocation("behemothmoon", "behemoth_ingot"));

    private final String name;
    private final int durabilityMultiplier;
    /** helmet, chestplate, leggings, boots */
    private final int[] defense;
    private final int enchantability;
    private final float toughness;
    private final float knockbackResistance;
    private final Supplier<Ingredient> repair;

    SamuraiArmorMaterial(String name, int durabilityMultiplier, int[] defense, int enchantability, float toughness,
                         float knockbackResistance, ResourceLocation repairItem) {
        this.name = name;
        this.durabilityMultiplier = durabilityMultiplier;
        this.defense = defense;
        this.enchantability = enchantability;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.repair = Suppliers.memoize(() -> {
            Item item = ForgeRegistries.ITEMS.getValue(repairItem);
            return item == null || item == Items.AIR ? Ingredient.EMPTY : Ingredient.of(item);
        });
    }

    private static int index(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> 0;
            case CHESTPLATE -> 1;
            case LEGGINGS -> 2;
            case BOOTS -> 3;
        };
    }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        int base = switch (type) {
            case HELMET -> 11;
            case CHESTPLATE -> 16;
            case LEGGINGS -> 15;
            case BOOTS -> 13;
        };
        return base * durabilityMultiplier;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return defense[index(type)];
    }

    @Override
    public int getEnchantmentValue() {
        return enchantability;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_NETHERITE;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return repair.get();
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public float getToughness() {
        return toughness;
    }

    @Override
    public float getKnockbackResistance() {
        return knockbackResistance;
    }
}
