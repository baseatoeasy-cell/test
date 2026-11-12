package dev.lunardynasty.item;

import com.google.common.base.Suppliers;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Weapon tiers. Both keep Samurai Dynasty's +5 damage bonus (like its Netherite samurai tier), so the per-weapon
 * modifiers in {@link WeaponKind} give the final damage. Durability/speed/enchantability follow the source mods.
 */
public enum SamuraiTier implements Tier {
    ENDERITE(2777, 11.0F, 25, new ResourceLocation("enderite", "enderite_ingot")),
    BEHEMOTH(2800, 10.0F, 18, new ResourceLocation("behemothmoon", "behemoth_ingot"));

    private final int uses;
    private final float speed;
    private final int enchantability;
    private final Supplier<Ingredient> repair;

    SamuraiTier(int uses, float speed, int enchantability, ResourceLocation repairItem) {
        this.uses = uses;
        this.speed = speed;
        this.enchantability = enchantability;
        this.repair = Suppliers.memoize(() -> {
            Item item = ForgeRegistries.ITEMS.getValue(repairItem);
            return item == null || item == Items.AIR ? Ingredient.EMPTY : Ingredient.of(item);
        });
    }

    @Override
    public int getUses() {
        return uses;
    }

    @Override
    public float getSpeed() {
        return speed;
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
        return enchantability;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return repair.get();
    }
}
