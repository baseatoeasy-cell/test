package dev.behemoon.renforceur;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Locale;

/** Reinforcement rules: what can be reinforced, what it costs, and the doubling itself. */
public final class Reinforcement {
    public static final String TAG = "BehemoonReinforced";
    /** Extra items that may be reinforced (datapack tag). */
    public static final TagKey<Item> REINFORCEABLE = ItemTags.create(new ResourceLocation(Renforceur.MODID, "reinforceable"));
    /** Items that may never be reinforced (datapack tag). */
    public static final TagKey<Item> UNREINFORCEABLE = ItemTags.create(new ResourceLocation(Renforceur.MODID, "unreinforceable"));

    public record Cost(int levels, Item first, int firstCount, Item second, int secondCount) {
        static boolean matches(Item item, int count, ItemStack stack) {
            return count <= 0 || (stack.is(item) && stack.getCount() >= count);
        }
    }

    public enum Status {
        EMPTY, ALREADY, BEHEMOTH, INVALID, MATERIALS, LEVELS, READY;

        public String key() {
            return "gui.renforceur.status." + name().toLowerCase(Locale.ROOT);
        }
    }

    private Reinforcement() {}

    public static boolean isReinforced(ItemStack stack) {
        return !stack.isEmpty() && stack.getTag() != null && stack.getTag().getBoolean(TAG);
    }

    public static void setReinforced(ItemStack stack) {
        stack.getOrCreateTag().putBoolean(TAG, true);
    }

    /** Everything from Behemoth Moon, plus any other item whose id mentions "behemoth" (Lunar Dynasty katanas, armour...). */
    public static boolean isBehemoth(ItemStack stack) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) return false;
        return id.getNamespace().equals("behemothmoon") || id.getPath().contains("behemoth");
    }

    /** What every stat of this item is multiplied by once reinforced: 2, or 1.5 for Behemoon's gear. */
    public static double factor(ItemStack stack) {
        return isBehemoth(stack) ? 1.0 + RenforceurConfig.BEHEMOON_BONUS.get() / 100.0 : 2.0;
    }

    /** Armour and weapons. */
    public static boolean isEligible(ItemStack stack) {
        if (stack.is(UNREINFORCEABLE)) return false;
        if (stack.is(REINFORCEABLE)) return true;
        Item item = stack.getItem();
        if (item instanceof ArmorItem || item instanceof SwordItem || item instanceof AxeItem || item instanceof TridentItem) {
            return true;
        }
        if (item instanceof DiggerItem || !stack.isDamageableItem()) return false;
        // Modded weapons that don't extend SwordItem: anything damageable that adds attack damage in the main hand.
        for (AttributeModifier mod : item.getAttributeModifiers(EquipmentSlot.MAINHAND, stack).get(Attributes.ATTACK_DAMAGE)) {
            if (mod.getAmount() > 0) return true;
        }
        return false;
    }

    public static Status status(ItemStack target, ItemStack first, ItemStack second, Cost cost, Player player) {
        if (target.isEmpty()) return Status.EMPTY;
        if (isReinforced(target)) return Status.ALREADY;
        if (isBehemoth(target) && RenforceurConfig.BEHEMOON_BONUS.get() <= 0) return Status.BEHEMOTH;
        if (!isEligible(target)) return Status.INVALID;
        if (!Cost.matches(cost.first(), cost.firstCount(), first) || !Cost.matches(cost.second(), cost.secondCount(), second)) {
            return Status.MATERIALS;
        }
        if (!player.getAbilities().instabuild && player.experienceLevel < cost.levels()) return Status.LEVELS;
        return Status.READY;
    }

    /**
     * Multiplies every positive modifier (armor, toughness, damage, bonuses added by other mods...).
     * Negative base offsets (sword attack speed) are kept, otherwise weapons would get slower.
     * The same UUIDs are kept, so tooltips still show e.g. "13 Attack Damage" on a single line.
     */
    public static Multimap<Attribute, AttributeModifier> raised(Multimap<Attribute, AttributeModifier> source, double factor) {
        Multimap<Attribute, AttributeModifier> out = LinkedHashMultimap.create();
        source.forEach((attribute, mod) -> out.put(attribute, mod.getAmount() > 0
                ? new AttributeModifier(mod.getId(), mod.getName(), mod.getAmount() * factor, mod.getOperation())
                : mod));
        return out;
    }
}
