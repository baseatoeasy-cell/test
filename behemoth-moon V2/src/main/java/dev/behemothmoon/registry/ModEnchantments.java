package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.enchant.BehemothEnchantment;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEnchantments {

    public static final DeferredRegister<Enchantment> ENCHANTMENTS = DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, BehemothMoon.MOD_ID);

    private static final EquipmentSlot[] HAND = {EquipmentSlot.MAINHAND};
    private static final EquipmentSlot[] CHEST = {EquipmentSlot.CHEST};

    /** +15% damage per level against big monsters (40+ max health), +25% per level against Behemoth mobs. */
    public static final RegistryObject<Enchantment> COLOSSUS_SLAYER = ENCHANTMENTS.register("colossus_slayer",
            () -> new BehemothEnchantment(BehemothEnchantment.MELEE, HAND, 3));

    /** Each melee hit has 8% chance per level to call a falling star onto the target. */
    public static final RegistryObject<Enchantment> STARFALL = ENCHANTMENTS.register("starfall",
            () -> new BehemothEnchantment(BehemothEnchantment.MELEE, HAND, 3));

    public static java.util.List<RegistryObject<Enchantment>> all() {
        return java.util.List.of(COLOSSUS_SLAYER, STARFALL, LUNAR_AEGIS);
    }

    /** -4% damage per level from monsters, -10% per level from Behemoth mobs. */
    public static final RegistryObject<Enchantment> LUNAR_AEGIS = ENCHANTMENTS.register("lunar_aegis",
            () -> new BehemothEnchantment(EnchantmentCategory.ARMOR_CHEST, CHEST, 3));

    private ModEnchantments() {
    }
}
