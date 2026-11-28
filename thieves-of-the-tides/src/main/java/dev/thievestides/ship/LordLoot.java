package dev.thievestides.ship;

import dev.thievestides.ThievesTides;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The two chests of the Lord of the Seas' office: he has already taken the whole world, and this is what he kept of
 * it. Filled in code rather than by a loot table so that the treasures of the pack's other mods (Cataclysm,
 * Aquamirae, Iron's Spells, Ice and Fire...) can be in it when they are installed, and simply left out when not.
 * Each chest: one great weapon, half a suit of netherite (the other chest has the other half), the best books,
 * enchanted golden apples, totems, nether stars, precious blocks, doubloons, and three trophies of other mods.
 */
public final class LordLoot {
    private LordLoot() {
    }

    /** Trophies of the pack's mods: taken if the item exists in this game. */
    private static final String[] TROPHIES = {
            "cataclysm:tidal_claws", "cataclysm:meat_shredder", "cataclysm:gauntlet_of_guard", "cataclysm:void_forge", "cataclysm:infernal_forge",
            "cataclysm:bulwark_of_the_flame", "cataclysm:the_annihilator", "cataclysm:soul_render", "cataclysm:wither_assault_shoulder_weapon",
            "cataclysm:void_assault_shoulder_weapon", "cataclysm:laser_gatling", "cataclysm:ignitium_ingot", "cataclysm:witherite_ingot",
            "aquamirae:terrible_sword", "aquamirae:fin_cutter", "aquamirae:whisper_of_the_abyss", "aquamirae:divider", "aquamirae:remnants_saber",
            "aquamirae:dagger_of_greed", "aquamirae:abyssal_amethyst", "aquamirae:three_bolt_helmet",
            "irons_spellbooks:legendary_ink", "irons_spellbooks:netherite_spell_book", "irons_spellbooks:arcane_ingot",
            "iceandfire:dragonsteel_fire_ingot", "iceandfire:dragonsteel_ice_ingot", "iceandfire:dragonsteel_lightning_ingot",
            "ars_nouveau:source_gem_block", "forbidden_arcanus:eternal_stella", "mowziesmobs:wrought_axe", "aquamirae:sea_stew"};

    private static int filled;

    public static void fillOffice(RandomizableContainerBlockEntity box, RandomSource random) {
        boolean first = (filled++ & 1) == 0;
        List<ItemStack> loot = new ArrayList<>();
        // the great weapon: his trident or his old netherite blade
        if (first) {
            ItemStack trident = new ItemStack(Items.TRIDENT);
            ench(trident, Enchantments.LOYALTY, 3, Enchantments.IMPALING, 5, Enchantments.CHANNELING, 1, Enchantments.UNBREAKING, 3, Enchantments.MENDING, 1);
            name(trident, "item.thieves_tides.lord_trident");
            loot.add(trident);
        } else {
            ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
            ench(sword, Enchantments.SHARPNESS, 5, Enchantments.MOB_LOOTING, 3, Enchantments.FIRE_ASPECT, 2, Enchantments.SWEEPING_EDGE, 3,
                    Enchantments.UNBREAKING, 3, Enchantments.MENDING, 1);
            name(sword, "item.thieves_tides.lord_blade");
            loot.add(sword);
        }
        // half a suit of netherite each
        for (Item piece : first ? new Item[]{Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE} : new Item[]{Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS}) {
            ItemStack armour = new ItemStack(piece);
            ench(armour, Enchantments.ALL_DAMAGE_PROTECTION, 4, Enchantments.UNBREAKING, 3, Enchantments.MENDING, 1);
            if (piece == Items.NETHERITE_HELMET) ench(armour, Enchantments.RESPIRATION, 3, Enchantments.AQUA_AFFINITY, 1);
            if (piece == Items.NETHERITE_BOOTS) ench(armour, Enchantments.DEPTH_STRIDER, 3, Enchantments.FALL_PROTECTION, 4);
            loot.add(armour);
        }
        if (first) {
            ItemStack elytra = new ItemStack(Items.ELYTRA);
            ench(elytra, Enchantments.UNBREAKING, 3, Enchantments.MENDING, 1);
            loot.add(elytra);
        } else {
            ItemStack pick = new ItemStack(Items.NETHERITE_PICKAXE);
            ench(pick, Enchantments.BLOCK_EFFICIENCY, 5, Enchantments.BLOCK_FORTUNE, 3, Enchantments.UNBREAKING, 3, Enchantments.MENDING, 1);
            loot.add(pick);
        }
        loot.add(book(Enchantments.MENDING, 1));
        loot.add(book(random.nextBoolean() ? Enchantments.SHARPNESS : Enchantments.ALL_DAMAGE_PROTECTION, random.nextBoolean() ? 5 : 4));
        loot.add(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 2 + random.nextInt(3)));
        loot.add(new ItemStack(Items.TOTEM_OF_UNDYING, 1 + random.nextInt(2)));
        loot.add(new ItemStack(Items.NETHER_STAR, 1 + random.nextInt(2)));
        loot.add(new ItemStack(Items.NETHERITE_BLOCK, 1 + random.nextInt(2)));
        loot.add(new ItemStack(Items.DIAMOND_BLOCK, 3 + random.nextInt(4)));
        loot.add(new ItemStack(first ? Items.HEART_OF_THE_SEA : Items.BEACON, 1));
        if (first) loot.add(new ItemStack(Items.CONDUIT));
        loot.add(new ItemStack(ThievesTides.DOUBLOON.get(), 48 + random.nextInt(17)));
        loot.add(new ItemStack(ThievesTides.DOUBLOON.get(), 32 + random.nextInt(33)));
        // three trophies of the pack's other mods, if any are here
        List<Item> found = new ArrayList<>();
        for (String id : TROPHIES) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
            if (item != null && item != Items.AIR) found.add(item);
        }
        Collections.shuffle(found, new java.util.Random(random.nextLong()));
        for (int i = 0; i < Math.min(3, found.size()); i++) loot.add(new ItemStack(found.get(i)));
        // scattered over the chest
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < box.getContainerSize(); i++) slots.add(i);
        Collections.shuffle(slots, new java.util.Random(random.nextLong()));
        box.setLootTable(null, 0L);
        for (int i = 0; i < loot.size() && i < slots.size(); i++) box.setItem(slots.get(i), loot.get(i));
        box.setChanged();
    }

    private static void ench(ItemStack stack, Object... pairs) {
        for (int i = 0; i + 1 < pairs.length; i += 2) stack.enchant((Enchantment) pairs[i], (Integer) pairs[i + 1]);
    }

    private static void name(ItemStack stack, String key) {
        stack.setHoverName(Component.translatable(key).withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC));
    }

    private static ItemStack book(Enchantment e, int level) {
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(e, level));
    }
}
