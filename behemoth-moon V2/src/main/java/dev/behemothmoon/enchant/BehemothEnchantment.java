package dev.behemothmoon.enchant;

import dev.behemothmoon.config.BMConfig;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

/**
 * Exclusive Behemoth enchantments. Like Mending they never appear at the enchanting table, but they can be
 * found in loot chests and bought from librarians (both configurable), and their books can be crafted.
 */
public class BehemothEnchantment extends Enchantment {

    /**
     * Melee weapons: swords (and the warhammer), axes, tridents, and modded weapons that deal attack damage
     * without being a mining tool. Vanilla's WEAPON category only accepts swords.
     */
    public static final EnchantmentCategory MELEE = EnchantmentCategory.create("BEHEMOTHMOON_MELEE", BehemothEnchantment::isMeleeWeapon);

    private final int maxLevel;

    public BehemothEnchantment(EnchantmentCategory category, EquipmentSlot[] slots, int maxLevel) {
        super(Rarity.RARE, category, slots);
        this.maxLevel = maxLevel;
    }

    @SuppressWarnings("deprecation")
    private static boolean isMeleeWeapon(Item item) {
        if (item instanceof SwordItem || item instanceof AxeItem || item instanceof TridentItem) {
            return true;
        }
        if (item instanceof DiggerItem) {
            return false; // pickaxes, shovels, hoes
        }
        try {
            return item.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(Attributes.ATTACK_DAMAGE);
        } catch (RuntimeException e) {
            return false;
        }
    }

    @Override
    public int getMaxLevel() {
        return maxLevel;
    }

    @Override
    public int getMinCost(int level) {
        return 20 + level * 10;
    }

    @Override
    public int getMaxCost(int level) {
        return getMinCost(level) + 30;
    }

    /** Never at the enchanting table. */
    @Override
    public boolean isTreasureOnly() {
        return true;
    }

    /** Random enchanted books and gear in loot chests. */
    @Override
    public boolean isDiscoverable() {
        return BMConfig.getB(BMConfig.ENCHANTS_IN_LOOT);
    }

    /** Librarian villagers. */
    @Override
    public boolean isTradeable() {
        return BMConfig.getB(BMConfig.ENCHANTS_IN_TRADES);
    }
}
