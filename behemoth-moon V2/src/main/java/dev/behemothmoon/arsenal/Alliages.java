package dev.behemothmoon.arsenal;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.camp.AnvilWork;
import dev.behemothmoon.fusion.Greffes;
import dev.behemothmoon.heritage.Pouvoirs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AnvilRepairEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * v2.48.0 - what the Heliorite anvil sets, besides the alloy and the grafts. On a weapon of L_Ender's Cataclysm: scarlet ignitium or lunar cursium,
 * that make it strike harder and add a mark, and take nothing from what it already does. On Behemoon's own gear: the eternal seal (the Eternal
 * Stella of Forbidden and Arcanus), that nothing wears out and that death does not take.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Alliages {

    private static final String PLAQUE = "PlaqueDeBehemoon", SCEAU = "SceauEternel", GARDE = "bm_eternel";
    public static final int PRIX = 80, PRIX_SCEAU = 200;
    public static final float PLUS = 1.4F, BU = 0.08F;

    private Alliages() {
    }

    /** "ignitium", "cursium", or nothing. */
    public static String plaque(ItemStack s) {
        return s.hasTag() ? s.getTag().getString(PLAQUE) : "";
    }

    public static ItemStack plaquer(ItemStack s, String quoi) {
        ItemStack o = s.copy();
        o.getOrCreateTag().putString(PLAQUE, quoi);
        return o;
    }

    private static String metal(ItemStack s) {
        return s.is(Arsenal.objet("ignitium_ecarlate")) ? "ignitium" : s.is(Arsenal.objet("cursium_lunaire")) ? "cursium" : "";
    }

    /** One of Cataclysm's weapons. */
    public static boolean recoit(ItemStack s) {
        var id = ForgeRegistries.ITEMS.getKey(s.getItem());
        return id != null && id.getNamespace().equals("cataclysm") && (Greffes.recoit(s) || id.getPath().endsWith("_shoulder_weapon") || id.getPath().equals("laser_gatling"));
    }

    public static boolean scelle(ItemStack s) {
        return s.hasTag() && s.getTag().getBoolean(SCEAU);
    }

    public static ItemStack sceller(ItemStack s) {
        ItemStack o = s.copy();
        o.setDamageValue(0);
        o.getOrCreateTag().putBoolean(SCEAU, true);
        o.getOrCreateTag().putBoolean("Unbreakable", true);
        return o;
    }

    /** Any piece of Behemoon that wears out. */
    public static boolean seScelle(ItemStack s) {
        var id = ForgeRegistries.ITEMS.getKey(s.getItem());
        return id != null && id.getNamespace().equals(BehemothMoon.MOD_ID) && s.getItem().canBeDepleted() && !scelle(s);
    }

    /** What only the forge of the Heliorite anvil can set. */
    public static boolean aLaForge(ItemStack s) {
        return !metal(s).isEmpty() || s.is(Arsenal.objet("sceau_eternel"));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void enclume(AnvilUpdateEvent e) {
        if (!AnvilWork.heliorite()) {
            return;
        }
        String m = metal(e.getRight());
        if (!m.isEmpty() && recoit(e.getLeft()) && !plaque(e.getLeft()).equals(m)) {
            e.setOutput(plaquer(e.getLeft(), m));
            e.setMaterialCost(1);
            e.setCost(PRIX);
        } else if (e.getRight().is(Arsenal.objet("sceau_eternel")) && seScelle(e.getLeft())) {
            e.setOutput(sceller(e.getLeft()));
            e.setMaterialCost(1);
            e.setCost(PRIX_SCEAU);
        }
    }

    @SubscribeEvent
    public static void prise(AnvilRepairEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            if (!metal(e.getRight()).isEmpty() && recoit(e.getLeft())) {
                ModTriggers.award(p, "arme_plaquee");
            } else if (e.getRight().is(Arsenal.objet("sceau_eternel")) && seScelle(e.getLeft())) {
                ModTriggers.award(p, "piece_eternelle");
            }
        }
    }

    // ------------------------------------------------------------------ the plated weapons

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void coup(LivingHurtEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || e.getEntity() == p || e.getAmount() <= 0 || Pouvoirs.enGeste()) {
            return;
        }
        String m = plaque(p.getMainHandItem());
        if (m.isEmpty()) {
            return;
        }
        LivingEntity v = e.getEntity();
        e.setAmount(e.getAmount() * PLUS);
        if (m.equals("ignitium")) {
            Pouvoirs.bruler(v, 5);
            p.serverLevel().sendParticles(ParticleTypes.FLAME, v.getX(), v.getY(0.6), v.getZ(), 8, 0.25, 0.35, 0.25, 0.04);
        } else {
            p.heal(Math.min(6, Math.min(e.getAmount(), v.getHealth()) * BU));
            v.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0), p);
            p.serverLevel().sendParticles(ParticleTypes.SOUL_FIRE_FLAME, v.getX(), v.getY(0.6), v.getZ(), 8, 0.25, 0.35, 0.25, 0.03);
        }
    }

    // ------------------------------------------------------------------ what death does not take

    /** The very last: he is really dying. What is sealed leaves the bag before anything (a grave, a mod) counts what is in it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void mort(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            return;
        }
        ListTag l = new ListTag();
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (scelle(s)) {
                CompoundTag t = s.save(new CompoundTag());
                t.putInt("Place", i);
                l.add(t);
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
        if (!l.isEmpty()) {
            CompoundTag g = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
            ListTag avant = g.getList(GARDE, Tag.TAG_COMPOUND);
            avant.addAll(l);
            g.put(GARDE, avant);
            p.getPersistentData().put(Player.PERSISTED_NBT_TAG, g);
        }
    }

    public static void rendre(ServerPlayer p) {
        CompoundTag g = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!g.contains(GARDE)) {
            return;
        }
        ListTag l = g.getList(GARDE, Tag.TAG_COMPOUND);
        g.remove(GARDE);
        for (int i = 0; i < l.size(); i++) {
            ItemStack s = ItemStack.of(l.getCompound(i));
            int at = l.getCompound(i).getInt("Place");
            if (at < p.getInventory().getContainerSize() && p.getInventory().getItem(at).isEmpty()) {
                p.getInventory().setItem(at, s);
            } else {
                p.getInventory().placeItemBackInInventory(s);
            }
        }
    }

    @SubscribeEvent
    public static void revient(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            rendre(p);
        }
    }

    /** (He did not die after all: something held him back at the last moment.) */
    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p && p.tickCount % 20 == 3 && p.isAlive()) {
            rendre(p);
        }
    }

    @SubscribeEvent
    public static void infobulle(ItemTooltipEvent e) {
        ItemStack s = e.getItemStack();
        int at = Math.min(1, e.getToolTip().size());
        if (scelle(s)) {
            e.getToolTip().add(at, Component.translatable("behemothmoon.arsenal.scelle").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        String m = plaque(s);
        if (!m.isEmpty()) {
            e.getToolTip().add(at, Component.translatable("behemothmoon.arsenal.plaque." + m + ".quoi").withStyle(ChatFormatting.GRAY));
            e.getToolTip().add(at, Component.translatable("behemothmoon.arsenal.plaque." + m).withStyle(m.equals("ignitium") ? ChatFormatting.GOLD : ChatFormatting.AQUA));
        }
    }
}
