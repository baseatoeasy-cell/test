package dev.behemothmoon.item;

import dev.behemothmoon.registry.MoonSets;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.function.Supplier;

/**
 * The three materials of Behemoon (v2.12.0), from the validated balance (tools/art_kit2/equilibrage/stats.json):
 * <pre>
 *                 armour by piece    total  toughness  knockback  sword  attacks/s
 *   Behemoth      7 / 16 / 12 / 7     42       7         60 %       16     1.60
 *   lunar silver  8 / 17 / 13 / 8     46       8         64 %       19     1.70
 *   selenite     10 / 20 / 16 / 10    56      10         72 %       21     1.65
 *   sanguinite    9 / 19 / 15 / 9     52       9         84 %       24     1.50
 * </pre>
 * Selenite protects best, sanguinite strikes hardest and holds best against knockback, lunar silver is above the
 * Behemoth with less protection than the two others. Sword damage = 1 (hand) + the tier's bonus + the sword's own.
 */
public final class MoonMaterials {

    private MoonMaterials() {
    }

    public enum MoonTier implements Tier {
        LUNAR_SILVER(3200, 11.0F, 6.0F, 20, 12, -2.3F, () -> Ingredient.of(MoonSets.LUNAR_SILVER_INGOT.get())),
        SELENITE(3800, 13.0F, 6.0F, 16, 14, -2.35F, () -> Ingredient.of(MoonSets.SELENITE_GEM.get())),
        SANGUINITE(4200, 12.0F, 7.0F, 14, 16, -2.5F, () -> Ingredient.of(MoonSets.SANGUINITE_INGOT.get())),
        /** v2.14.0, the rare one (kit Héliorite): sword 1 + 10 + 29 = 40 at 1.5 attacks per second, mining speed 20. */
        HELIORITE(5500, 20.0F, 10.0F, 15, 29, -2.5F, () -> Ingredient.of(MoonSets.HELIORITE.get()));

        private final int uses;
        private final float speed;
        private final float bonus;
        private final int enchantment;
        /** The sword's own damage (added to 1 + the bonus) and its speed modifier (4 + it = attacks per second). */
        public final int swordDamage;
        public final float swordSpeed;
        private final Supplier<Ingredient> repair;

        MoonTier(int uses, float speed, float bonus, int enchantment, int swordDamage, float swordSpeed, Supplier<Ingredient> repair) {
            this.uses = uses;
            this.speed = speed;
            this.bonus = bonus;
            this.enchantment = enchantment;
            this.swordDamage = swordDamage;
            this.swordSpeed = swordSpeed;
            this.repair = repair;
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
            return bonus;
        }

        @Override
        public int getLevel() {
            return 4;
        }

        @Override
        public int getEnchantmentValue() {
            return enchantment;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return repair.get();
        }
    }

    public enum MoonArmor implements ArmorMaterial {
        LUNAR_SILVER("lunar_silver", 46, new int[]{8, 17, 13, 8}, 8.0F, 0.16F, 20, SoundEvents.ARMOR_EQUIP_IRON,
                () -> Ingredient.of(MoonSets.LUNAR_SILVER_INGOT.get())),
        SELENITE("selenite", 52, new int[]{10, 20, 16, 10}, 10.0F, 0.18F, 16, SoundEvents.ARMOR_EQUIP_DIAMOND,
                () -> Ingredient.of(MoonSets.SELENITE_GEM.get())),
        SANGUINITE("sanguinite", 56, new int[]{9, 19, 15, 9}, 9.0F, 0.21F, 14, SoundEvents.ARMOR_EQUIP_NETHERITE,
                () -> Ingredient.of(MoonSets.SANGUINITE_INGOT.get())),
        /** v2.14.0: 15 / 28 / 22 / 15 = 80, toughness 13 a piece (52), 23 % knockback a piece. */
        HELIORITE("heliorite", 64, new int[]{15, 28, 22, 15}, 13.0F, 0.23F, 15, SoundEvents.ARMOR_EQUIP_NETHERITE,
                () -> Ingredient.of(MoonSets.HELIORITE.get())),
        /** v2.31.0 - the Drake de Vesh's: a little above the selenite (11 / 21 / 17 / 11 = 60, toughness 10.5), its strength in its effects. */
        VESH("vesh", 54, new int[]{11, 21, 17, 11}, 10.5F, 0.18F, 18, SoundEvents.ARMOR_EQUIP_NETHERITE,
                () -> Ingredient.of(dev.behemothmoon.registry.CampFarm.ECAILLE_VESH.get())),
        // v2.37.0 - the bosses' heritages, on the way from the silver to the last king (ChatGPT's figures): Korvath a little under the
        // heliorite, the Lord of the Legions above it, Khar'Zuul above all
        HERITAGE_THALVEN("heritage_thalven", 56, new int[]{12, 22, 17, 11}, 11.0F, 0.15F, 18, SoundEvents.ARMOR_EQUIP_LEATHER,
                () -> Ingredient.of(dev.behemothmoon.heritage.Heritages.objet("thalven_geode"))),
        HERITAGE_YSMERA("heritage_ysmera", 57, new int[]{13, 23, 18, 12}, 11.5F, 0.16F, 20, SoundEvents.ARMOR_EQUIP_LEATHER,
                () -> Ingredient.of(dev.behemothmoon.heritage.Heritages.objet("ysmera_sun"))),
        HERITAGE_KORVATH("heritage_korvath", 62, new int[]{14, 27, 21, 14}, 12.5F, 0.22F, 15, SoundEvents.ARMOR_EQUIP_NETHERITE,
                () -> Ingredient.of(dev.behemothmoon.heritage.Heritages.objet("korvath_ingot"))),
        HERITAGE_LEGION("heritage_legion", 70, new int[]{16, 30, 24, 16}, 14.0F, 0.235F, 16, SoundEvents.ARMOR_EQUIP_NETHERITE,
                () -> Ingredient.of(dev.behemothmoon.heritage.Heritages.objet("legion_scale"))),
        HERITAGE_KHAR_ZUUL("heritage_khar_zuul", 78, new int[]{18, 33, 27, 18}, 15.5F, 0.25F, 18, SoundEvents.ARMOR_EQUIP_NETHERITE,
                () -> Ingredient.of(dev.behemothmoon.heritage.Heritages.objet("khar_zuul_meteor")));

        /** Durability by piece, as in the game: helmet 11, chestplate 16, leggings 15, boots 13, times the multiplier. */
        private static final int[] BASE = {11, 16, 15, 13};
        public final String id;
        private final int multiplier;
        /** Helmet, chestplate, leggings, boots. */
        private final int[] defense;
        private final float toughness;
        private final float knockback;
        private final int enchantment;
        private final SoundEvent sound;
        private final Supplier<Ingredient> repair;

        MoonArmor(String id, int multiplier, int[] defense, float toughness, float knockback, int enchantment, SoundEvent sound,
                  Supplier<Ingredient> repair) {
            this.id = id;
            this.multiplier = multiplier;
            this.defense = defense;
            this.toughness = toughness;
            this.knockback = knockback;
            this.enchantment = enchantment;
            this.sound = sound;
            this.repair = repair;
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
            return BASE[index(type)] * multiplier;
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return defense[index(type)];
        }

        @Override
        public int getEnchantmentValue() {
            return enchantment;
        }

        @Override
        public SoundEvent getEquipSound() {
            return sound;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return repair.get();
        }

        /** Forge reads textures/models/armor/&lt;id&gt;_layer_1.png and _layer_2.png in our namespace (the flat fallback). */
        @Override
        public String getName() {
            return "behemothmoon:" + id;
        }

        @Override
        public float getToughness() {
            return toughness;
        }

        @Override
        public float getKnockbackResistance() {
            return knockback;
        }
    }
}
