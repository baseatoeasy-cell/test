package dev.behemoon.renforceur;

import com.google.common.collect.ImmutableMultimap;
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
import net.minecraftforge.event.ItemAttributeModifierEvent;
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
        if (isBehemoth(target)) return Status.BEHEMOTH;
        if (!isEligible(target)) return Status.INVALID;
        if (!Cost.matches(cost.first(), cost.firstCount(), first) || !Cost.matches(cost.second(), cost.secondCount(), second)) {
            return Status.MATERIALS;
        }
        if (!player.getAbilities().instabuild && player.experienceLevel < cost.levels()) return Status.LEVELS;
        return Status.READY;
    }

    /** Doubles every positive attribute modifier of a reinforced item (armour, toughness, damage, speed bonuses...). */
    static void onAttributes(ItemAttributeModifierEvent event) {
        if (!isReinforced(event.getItemStack())) return;
        Multimap<Attribute, AttributeModifier> snapshot = ImmutableMultimap.copyOf(event.getModifiers());
        if (snapshot.isEmpty()) return;
        event.clearModifiers();
        snapshot.forEach((attribute, mod) -> {
            if (mod.getAmount() > 0) {
                // Same UUID, so the vanilla tooltip still shows e.g. "13 Attack Damage" on one line.
                event.addModifier(attribute, new AttributeModifier(mod.getId(), mod.getName(), mod.getAmount() * 2.0, mod.getOperation()));
            } else {
                // Negative base offsets (attack speed) are left alone, otherwise swords would get slower.
                event.addModifier(attribute, mod);
            }
        });
    }
}
