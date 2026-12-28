package dev.behemothmoon.vesh;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.heritage.Heritages;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AnvilRepairEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/**
 * The embers of the moon's heart: at any anvil they give a boss's gear a rank more, three at most (1, 2, then 3 embers). A weapon or a
 * relic strikes 12 % harder per rank, its powers too; each piece of a suit takes 1.5 % less damage per rank.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Braises {

    public static final int MAX = 3;
    static final float FORCE = 0.12F, GARDE = 0.015F;
    private static final String CLE = "RangDeVesh";

    private Braises() {
    }

    public static final class Objet extends Item {
        Objet() {
            super(new Properties().fireResistant().rarity(Rarity.EPIC));
        }

        @Override
        public boolean isFoil(ItemStack s) {
            return true;
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            t.add(Component.translatable("behemothmoon.vesh.braise.a").withStyle(ChatFormatting.LIGHT_PURPLE));
            t.add(Component.translatable("behemothmoon.vesh.braise.b").withStyle(ChatFormatting.GRAY));
        }
    }

    public static int rang(ItemStack s) {
        return s.hasTag() ? Math.min(MAX, s.getTag().getInt(CLE)) : 0;
    }

    /** What the bosses leave: suits, weapons, relics, the bow. */
    public static boolean recoit(ItemStack s) {
        Item i = s.getItem();
        if (i instanceof Heritages.Piece || i instanceof Heritages.Arme || i instanceof Heritages.Relique) {
            return true;
        }
        var id = ForgeRegistries.ITEMS.getKey(i);
        return id != null && id.equals(BehemothMoon.id("khar_zuul_bow"));
    }

    public static ItemStack avec(ItemStack s, int rang) {
        ItemStack o = s.copy();
        o.getOrCreateTag().putInt(CLE, rang);
        return o;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void enclume(AnvilUpdateEvent e) {
        int r = rang(e.getLeft());
        if (!e.getRight().is(VeshRegistre.BRAISE.get()) || !recoit(e.getLeft()) || r >= MAX || e.getRight().getCount() < r + 1) {
            return;
        }
        e.setOutput(avec(e.getLeft(), r + 1));
        e.setMaterialCost(r + 1);
        e.setCost(10 * (r + 1));
    }

    @SubscribeEvent
    public static void prise(AnvilRepairEvent e) {
        if (e.getRight().is(VeshRegistre.BRAISE.get()) && e.getEntity() instanceof ServerPlayer p && recoit(e.getLeft()) && rang(e.getLeft()) < MAX) { // (what went in: a shift-click empties what comes out)
            ModTriggers.award(p, "vesh_rank");
            if (rang(e.getLeft()) + 1 == MAX) {
                ModTriggers.award(p, "vesh_rank_max");
            }
        }
    }

    /** What is in his hands, what is on his back. */
    @SubscribeEvent
    public static void coup(LivingHurtEvent e) {
        float k = 1;
        if (e.getSource().getEntity() instanceof LivingEntity a && a != e.getEntity()) {
            ItemStack d = a.getMainHandItem(), g = a.getOffhandItem();
            int r = Math.max(d.getItem() instanceof ArmorItem ? 0 : rang(d), g.getItem() instanceof Heritages.Relique ? rang(g) : 0);
            k += FORCE * r;
        }
        int s = 0;
        for (EquipmentSlot x : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack i = e.getEntity().getItemBySlot(x);
            s += i.getItem() instanceof Heritages.Piece ? rang(i) : 0;
        }
        k *= 1 - GARDE * s;
        if (k != 1) {
            e.setAmount(e.getAmount() * k);
        }
    }

    @SubscribeEvent
    public static void infobulle(ItemTooltipEvent e) {
        ItemStack s = e.getItemStack();
        int r = rang(s);
        if (r > 0 && recoit(s)) {
            boolean piece = s.getItem() instanceof Heritages.Piece;
            String n = piece ? String.format(java.util.Locale.ROOT, "%.1f", 100 * GARDE * r) : String.valueOf(Math.round(100 * FORCE * r));
            e.getToolTip().add(Math.min(1, e.getToolTip().size()), Component.translatable(piece ? "behemothmoon.vesh.rang.garde" : "behemothmoon.vesh.rang.force", Component.translatable("enchantment.level." + r), n).withStyle(x -> x.withColor(0xE0355F)));
        }
    }
}
