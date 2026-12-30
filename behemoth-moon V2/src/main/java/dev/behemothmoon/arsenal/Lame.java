package dev.behemothmoon.arsenal;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import dev.behemothmoon.heritage.Heritages;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeMod;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/** v2.48.0 - the blades and the great hammer of the arsenal: a sword's blow, and a gesture of their own on the right click ({@link Lames}). */
public final class Lame extends SwordItem implements Heritages.Relief {

    private static final UUID PORTEE = UUID.fromString("5f0c2d5a-5b7e-4a57-8a5e-7f1f0c8e4d21");
    public final String id;
    private final Multimap<Attribute, AttributeModifier> mods;

    /** One metal for all of them: heliorite mends it. */
    record Metal(int uses, float speed) implements Tier {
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
            return 6;
        }

        @Override
        public int getLevel() {
            return 4;
        }

        @Override
        public int getEnchantmentValue() {
            return 20;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(Heritages.objet("heliorite"));
        }
    }

    Lame(String id, int damage, float speed, int uses, double reach) {
        super(new Metal(uses, 14), damage, speed, new Properties().durability(uses).fireResistant().rarity(Rarity.EPIC));
        this.id = id;
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        b.putAll(super.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND));
        b.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(PORTEE, "Arsenal reach", reach, AttributeModifier.Operation.ADDITION));
        mods = b.build();
    }

    @Override
    public String modele() {
        return "butin_" + id;
    }

    @Override
    @SuppressWarnings("deprecation")
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? mods : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack s, Enchantment e) {
        return super.canApplyAtEnchantingTable(s, e) || Peuples.est(s) && e.category.canEnchant(Items.BOW);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(s);
        }
        if (Peuples.est(s) && p.isSecondaryUseActive()) {
            if (p instanceof ServerPlayer sp) {
                Peuples.changer(sp);
            }
            return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand), l.isClientSide);
        }
        if (p.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(s);
        }
        if (p instanceof ServerPlayer sp) {
            Lames.geste(sp, id);
            s.hurtAndBreak(2, p, x -> x.broadcastBreakEvent(hand));
        }
        return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
        Arsenal.lignes(id, t, switch (id) {
            case "peuples_lame" -> ChatFormatting.AQUA;
            case "peuples_marteau" -> ChatFormatting.RED;
            case "lame_des_dragons" -> ChatFormatting.LIGHT_PURPLE;
            case "soif_ysmera" -> ChatFormatting.DARK_RED;
            default -> ChatFormatting.GOLD;
        });
        if (dev.behemothmoon.alliances.SangYsmera.soif(s)) {
            t.add(dev.behemothmoon.alliances.SangYsmera.jauge(s, dev.behemothmoon.alliances.SangYsmera.LAME));
        }
        if (Peuples.est(s)) {
            t.add(Component.translatable("behemothmoon.arsenal.peuples.changer").withStyle(ChatFormatting.WHITE));
        }
    }

    /** v2.49.0 - Ysmera's Thirst holds blood. */
    @Override
    public net.minecraftforge.common.capabilities.ICapabilityProvider initCapabilities(ItemStack s, @org.jetbrains.annotations.Nullable net.minecraft.nbt.CompoundTag nbt) {
        return id.equals("soif_ysmera") ? dev.behemothmoon.alliances.SangYsmera.cuve(s, dev.behemothmoon.alliances.SangYsmera.LAME) : super.initCapabilities(s, nbt);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean change) {
        return id.equals("soif_ysmera") ? change || a.getItem() != b.getItem() : super.shouldCauseReequipAnimation(a, b, change);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> c) {
        Heritages.rendu(c);
    }
}
