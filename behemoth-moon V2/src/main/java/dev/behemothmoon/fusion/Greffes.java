package dev.behemothmoon.fusion;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.heritage.Heritages;
import dev.behemothmoon.heritage.Heritages.Tenue;
import dev.behemothmoon.heritage.Pouvoirs;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TridentItem;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AnvilRepairEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * v2.44.0 - the graft: at an anvil, a boss's power goes into any weapon of any mod, blade, tool, bow or crossbow. It asks nothing of the
 * weapon but what it already does: the power is a part of the blow it has just struck, so a sword of iron and one of chaos both keep their
 * own worth. One graft at a time; another takes its place. (A boss's own weapons need none.)
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Greffes {

    private static final String CLE = "GreffeDeBoss";
    /** One blow in how many, and what part of that blow the power is worth. */
    public static final int[] TOUS_LES = {3, 4, 4, 3, 5};
    public static final float[] PART = {0.5F, 0.6F, 0.8F, 0.7F, 1.0F};
    /** The king's graft: under what life the prey takes more, how much more, what comes back. */
    static final float ACHEVER = 0.35F, PLUS = 0.35F, BU = 0.03F;

    private static final class Compte {
        int coups;
        long vu, tour = -1;
    }

    private record Suite(long quand, ServerPlayer qui, Runnable quoi) {
    }

    private static final Map<UUID, Compte> COMPTES = new HashMap<>();
    private static final List<Suite> SUITES = new ArrayList<>();
    /** Powers let loose, by boss (the tests read it). */
    public static final int[] PARTIS = new int[Tenue.values().length];

    /** v2.46.0 (Alexandre, 29/12: "un peu plus chers"): the Heliorite anvil only, sixty levels a weapon. */
    public static final int PRIX = 60;

    private Greffes() {
    }

    static ChatFormatting couleur(Tenue t) {
        return switch (t) {
            case THALVEN -> ChatFormatting.LIGHT_PURPLE;
            case KORVATH, KHAR_ZUUL -> ChatFormatting.GOLD;
            case YSMERA -> ChatFormatting.RED;
            case LEGION -> ChatFormatting.DARK_RED;
        };
    }

    @Nullable
    public static Tenue de(ItemStack s) {
        if (!s.hasTag() || !s.getTag().contains(CLE)) {
            return null;
        }
        String k = s.getTag().getString(CLE);
        for (Tenue t : Tenue.values()) {
            if (t.id.equals(k)) {
                return t;
            }
        }
        return null;
    }

    public static ItemStack avec(ItemStack s, Tenue t) {
        ItemStack o = s.copy();
        o.getOrCreateTag().putString(CLE, t.id);
        return o;
    }

    /** Anything one strikes or shoots with; not armour, not a block, not what the bosses leave. */
    public static boolean recoit(ItemStack s) {
        if (s.isEmpty() || s.getMaxStackSize() > 1 || s.getItem() instanceof ArmorItem || s.getItem() instanceof BlockItem || dev.behemothmoon.vesh.Braises.recoit(s)) {
            return false;
        }
        if (s.getItem() instanceof ProjectileWeaponItem || s.getItem() instanceof TridentItem) {
            return true;
        }
        return s.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE).stream().anyMatch(m -> m.getAmount() > 0);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void enclume(AnvilUpdateEvent e) {
        if (dev.behemothmoon.camp.AnvilWork.heliorite() && e.getRight().getItem() instanceof Fusions.Greffon g && recoit(e.getLeft()) && de(e.getLeft()) != g.tenue) {
            e.setOutput(avec(e.getLeft(), g.tenue));
            e.setMaterialCost(1);
            e.setCost(PRIX);
        }
    }

    @SubscribeEvent
    public static void prise(AnvilRepairEvent e) {
        // (by what went in: with a shift-click, what comes out is already in the bag and the event shows nothing)
        if (e.getRight().getItem() instanceof Fusions.Greffon g && e.getEntity() instanceof ServerPlayer p && recoit(e.getLeft()) && de(e.getLeft()) != g.tenue) {
            ItemStack servi = Fusions.Greffon.servi(e.getRight()); // (the anvil keeps the whole of it: what is left comes back)
            if (!servi.isEmpty()) {
                p.getInventory().placeItemBackInInventory(servi);
            }
            ModTriggers.award(p, "greffe");
        }
    }

    // ------------------------------------------------------------------ the blows

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void coup(LivingHurtEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || p instanceof FakePlayer || e.getEntity() == p || e.getAmount() <= 0 || Pouvoirs.enGeste()) {
            return;
        }
        var par = e.getSource().getDirectEntity();
        ItemStack arme = p.getMainHandItem();
        Tenue t = de(arme);
        if (t == null || par != p && !(par instanceof AbstractArrow) || !Pouvoirs.victime(p, e.getEntity())) {
            return;
        }
        LivingEntity v = e.getEntity();
        if (t == Tenue.KHAR_ZUUL) {
            if (v.getHealth() < v.getMaxHealth() * ACHEVER) {
                e.setAmount(e.getAmount() * (1 + PLUS));
            }
            p.heal(Math.min(5, Math.min(e.getAmount(), v.getHealth()) * BU));
        }
        long now = p.level().getGameTime();
        Compte c = COMPTES.computeIfAbsent(p.getUUID(), k -> new Compte());
        if (c.tour == now) {
            return; // (one swing, however many it touches)
        }
        if (now - c.vu > 200) {
            c.coups = 0;
        }
        c.tour = c.vu = now;
        if (++c.coups < TOUS_LES[t.ordinal()]) {
            return;
        }
        c.coups = 0;
        float k = e.getAmount() * PART[t.ordinal()];
        SUITES.add(new Suite(now + switch (t) {
            case THALVEN -> 4;
            case YSMERA -> 0;
            default -> 1;
        }, p, () -> Pouvoirs.greffe(p, v, t, k)));
        if (t == Tenue.YSMERA) {
            SUITES.add(new Suite(now + 12, p, () -> Pouvoirs.foudre(p, v, k)));
        }
        PARTIS[t.ordinal()]++;
    }

    /** Something of his that comes a little later, if he is still there. */
    public static void plusTard(ServerPlayer p, int ticks, Runnable quoi) {
        SUITES.add(new Suite(p.level().getGameTime() + ticks, p, quoi));
    }

    @SubscribeEvent
    public static void suites(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || SUITES.isEmpty()) {
            return;
        }
        List<Suite> now = new ArrayList<>();
        for (Iterator<Suite> it = SUITES.iterator(); it.hasNext(); ) {
            Suite s = it.next();
            if (s.quand <= s.qui.level().getGameTime() || s.quand > s.qui.level().getGameTime() + 40) {
                it.remove();
                now.add(s);
            }
        }
        for (Suite s : now) {
            if (s.qui.isAlive() && !s.qui.hasDisconnected()) {
                s.quoi.run();
            }
        }
    }

    @SubscribeEvent
    public static void sort(PlayerEvent.PlayerLoggedOutEvent e) {
        COMPTES.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void fin(ServerStoppedEvent e) {
        COMPTES.clear();
        SUITES.clear();
    }

    @SubscribeEvent
    public static void infobulle(ItemTooltipEvent e) {
        Tenue t = de(e.getItemStack());
        if (t != null && !(e.getItemStack().getItem() instanceof Heritages.Piece)) {
            int at = Math.min(1, e.getToolTip().size());
            e.getToolTip().add(at, Component.translatable("behemothmoon.fusion.greffe." + t.id + ".quoi").withStyle(ChatFormatting.GRAY));
            e.getToolTip().add(at, Component.translatable("behemothmoon.fusion.greffe." + t.id).withStyle(couleur(t)));
        }
    }
}
