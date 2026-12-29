package dev.behemothmoon.fusion;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.heritage.Heritages.Piece;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.entity.player.AnvilRepairEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * v2.44.0 - the alloy of the five arts, at the Heliorite anvil, on a piece of a boss's suit: a quarter more armour and toughness; its temper, its
 * enchantments and its embers stay. The four pieces of one suit, all transcended: what the suit gives and what its powers do are worth
 * a quarter more, they come back sooner, and the five arts turn about their wearer.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Transcendance {

    private static final String CLE = "Transcende";
    public static final double PLUS = 1.25;
    /** v2.46.0 (Alexandre, 29/12): a hundred and fifty levels a piece, at the Heliorite anvil and nowhere else. */
    public static final int PRIX = 150;

    private Transcendance() {
    }

    public static boolean est(ItemStack s) {
        return s.hasTag() && s.getTag().getBoolean(CLE);
    }

    public static ItemStack avec(ItemStack s) {
        ItemStack o = s.copy();
        o.getOrCreateTag().putBoolean(CLE, true);
        return o;
    }

    /** His whole suit is transcended. */
    public static boolean complete(LivingEntity e) {
        dev.behemothmoon.heritage.Heritages.Tenue t = null;
        for (EquipmentSlot x : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack s = e.getItemBySlot(x);
            if (!(s.getItem() instanceof Piece p) || !est(s) || t != null && p.tenue != t) {
                return false;
            }
            t = p.tenue;
        }
        return true;
    }

    /** The armour and the toughness of a transcended piece. */
    public static Multimap<Attribute, AttributeModifier> monter(Multimap<Attribute, AttributeModifier> from) {
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        from.forEach((k, m) -> b.put(k, k == Attributes.ARMOR || k == Attributes.ARMOR_TOUGHNESS ? new AttributeModifier(m.getId(), m.getName(), m.getAmount() * PLUS, m.getOperation()) : m));
        return b.build();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void enclume(AnvilUpdateEvent e) {
        if (dev.behemothmoon.camp.AnvilWork.heliorite() && e.getRight().is(Fusions.objet("alliage_des_arts")) && e.getLeft().getItem() instanceof Piece && !est(e.getLeft())) {
            e.setOutput(avec(e.getLeft()));
            e.setMaterialCost(1);
            e.setCost(PRIX);
        }
    }

    @SubscribeEvent
    public static void prise(AnvilRepairEvent e) {
        if (e.getRight().is(Fusions.objet("alliage_des_arts")) && e.getEntity() instanceof ServerPlayer p && e.getLeft().getItem() instanceof Piece && !est(e.getLeft())) { // (what went in: a shift-click empties what comes out)
            ModTriggers.award(p, "transcendance");
        }
    }

    @SubscribeEvent
    public static void infobulle(ItemTooltipEvent e) {
        if (e.getItemStack().getItem() instanceof Piece && est(e.getItemStack())) {
            int at = Math.min(1, e.getToolTip().size());
            e.getToolTip().add(at, Component.translatable("behemothmoon.fusion.transcende.quoi").withStyle(ChatFormatting.GRAY));
            e.getToolTip().add(at, Component.translatable("behemothmoon.fusion.transcende").withStyle(ChatFormatting.AQUA));
        }
    }
}
