package dev.behemothmoon.fusion;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.heritage.Poignet;
import dev.behemothmoon.heritage.Pouvoirs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * v2.44.0 - the prism of the worlds. v2.46.0 (Alexandre, 29/12: "I do not really see what it is for, it costs a lot and does not look that
 * interesting"; and another mod hung a brown box on him from the charm's place) - one rule instead of three families: each different mod one
 * wears - armour, both hands, every place of Curios - makes him stronger, up to eight; the third, the fifth and the eighth open something
 * more. v2.47.0 (Alexandre, 30/12: "I want the prism to stay an artifact that goes in the relics' places of the inventory") - it is worn
 * again, in a place of its own among Curios's, "Relic"; nothing of it is drawn on the body. Without Curios, the bag does.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Prisme {

    /** Its place among Curios's (data/behemothmoon/curios/slots/relic.json). */
    public static final String PLACE = "relic";
    public static final int MAX = 8, GARDE = 3, VIE = 5, SPECTRE = 8;
    static final float FORCE = 0.05F, PEAU = 0.03F, ECLATS = 0.30F;
    static final int REPOS_GARDE = 400, REPOS_VIE = 6000;
    private static final Map<UUID, Integer> LUS = new HashMap<>();

    private Prisme() {
    }

    public static final class Objet extends Fusions.Chose {
        Objet() {
            super("prisme", Rarity.EPIC, ChatFormatting.AQUA);
        }

        @Override
        public int getMaxStackSize(ItemStack s) {
            return 1;
        }

        /** Right click: from the hand to its place. */
        @Override
        public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
            ItemStack s = p.getItemInHand(h);
            if (!Poignet.existe()) {
                return InteractionResultHolder.pass(s);
            }
            if (p instanceof ServerPlayer sp) {
                Poignet.passer(sp, s, PLACE, "behemothmoon.fusion.prisme.relique");
            }
            return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
        }
    }

    /** The mods he wears (the game itself is none). */
    public static Set<String> mods(LivingEntity e) {
        Set<String> m = new LinkedHashSet<>();
        List<ItemStack> l = new java.util.ArrayList<>(Poignet.tous(e));
        for (EquipmentSlot x : EquipmentSlot.values()) {
            ItemStack s = e.getItemBySlot(x);
            // (in the hands, only what is a tool, a weapon, a relic: not a stack of blocks)
            if (x.getType() == EquipmentSlot.Type.ARMOR || s.getMaxStackSize() == 1) {
                l.add(s);
            }
        }
        for (ItemStack s : l) {
            var id = s.isEmpty() || s.getItem() instanceof Objet ? null : ForgeRegistries.ITEMS.getKey(s.getItem());
            if (id != null && !id.getNamespace().equals("minecraft")) {
                m.add(id.getNamespace());
            }
        }
        return m;
    }

    public static boolean porte(Player p) {
        Item i = Fusions.objet("prisme_des_mondes");
        return Poignet.existe() ? !Poignet.porte(p, i).isEmpty() : p.getInventory().contains(new ItemStack(i));
    }

    /** How many worlds shine on him now, from 0 to {@link #MAX} (server). */
    public static int lue(Player p) {
        return LUS.getOrDefault(p.getUUID(), 0);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 20 != 7) {
            return;
        }
        if (p.isAlive() && porte(p)) {
            LUS.put(p.getUUID(), Math.min(MAX, mods(p).size()));
        } else {
            LUS.remove(p.getUUID());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void blesse(LivingHurtEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer a && a != e.getEntity()) {
            int n = lue(a);
            e.setAmount(e.getAmount() * (1 + FORCE * n));
            if (n >= SPECTRE && !Pouvoirs.enGeste() && e.getAmount() > 0) {
                Pouvoirs.eclater(a, e.getEntity(), e.getAmount() * ECLATS / (1 + FORCE * n)); // (what bursts is itself a blow of his, made stronger in its turn)
            }
        }
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        int n = lue(p);
        if (n >= GARDE && e.getSource().getEntity() != null && e.getAmount() >= 4 && Pouvoirs.attente(p, "prisme") <= 0) {
            Pouvoirs.repos(p, "prisme", REPOS_GARDE);
            p.getCooldowns().addCooldown(Fusions.objet("prisme_des_mondes"), REPOS_GARDE);
            e.setCanceled(true);
            arc(p, 48);
            return;
        }
        e.setAmount(e.getAmount() * (1 - PEAU * n));
    }

    /** After what else may refuse this death (the king's second life). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void mort(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || lue(p) < VIE || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || Pouvoirs.attente(p, "prisme_vie") > 0) {
            return;
        }
        Pouvoirs.repos(p, "prisme_vie", REPOS_VIE);
        e.setCanceled(true);
        p.setHealth(Math.max(1, p.getMaxHealth() * 0.4F));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 3, false, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, false, false, true));
        p.displayClientMessage(Component.translatable("behemothmoon.fusion.prisme.sauve").withStyle(ChatFormatting.AQUA), true);
        arc(p, 120);
    }

    /** A ring of its six colours bursts about him. */
    private static void arc(ServerPlayer p, int n) {
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.5F, 0.7F);
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 1.4F);
        float[][] c = {{1, 0.3F, 0.35F}, {1, 0.65F, 0.2F}, {1, 0.95F, 0.4F}, {0.35F, 0.95F, 0.5F}, {0.3F, 0.85F, 0.95F}, {0.7F, 0.4F, 1}};
        for (int i = 0; i < n; i++) {
            double t = i * Math.PI * 2 / 48;
            p.serverLevel().sendParticles(new DustParticleOptions(new Vector3f(c[i % 6]), 1.4F), p.getX() + Math.cos(t) * 1.1, p.getY() + 1 + 0.5 * Math.sin(t * 3), p.getZ() + Math.sin(t) * 1.1, 1, 0.02, 0.02, 0.02, 0);
        }
    }

    @SubscribeEvent
    public static void sort(PlayerEvent.PlayerLoggedOutEvent e) {
        LUS.remove(e.getEntity().getUUID());
    }

    /** How many mods now, what it gives now; what the next ones would open, in grey. */
    @SubscribeEvent
    public static void infobulle(ItemTooltipEvent e) {
        if (!(e.getItemStack().getItem() instanceof Objet) || e.getEntity() == null) {
            return;
        }
        int n = Math.min(MAX, mods(e.getEntity()).size());
        List<Component> t = e.getToolTip();
        boolean mis = !Poignet.existe() || porte(e.getEntity());
        if (!mis) {
            t.add(Component.translatable("behemothmoon.fusion.prisme.range").withStyle(ChatFormatting.RED));
        }
        t.add(Component.translatable("behemothmoon.fusion.prisme.compte", n, MAX).withStyle(ChatFormatting.WHITE));
        if (n > 0) {
            t.add(Component.translatable("behemothmoon.fusion.prisme.force", Math.round(100 * FORCE * n), Math.round(100 * PEAU * n)).withStyle(mis ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        }
        ligne(t, mis, n, GARDE, "garde", REPOS_GARDE / 20);
        ligne(t, mis, n, VIE, "vie", REPOS_VIE / 1200);
        ligne(t, mis, n, SPECTRE, "spectre", Math.round(100 * ECLATS));
    }

    private static void ligne(List<Component> t, boolean mis, int n, int seuil, String cle, int combien) {
        MutableComponent c = Component.translatable("behemothmoon.fusion.prisme." + cle, combien);
        t.add(n >= seuil ? c.withStyle(mis ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY) : Component.translatable("behemothmoon.fusion.prisme.seuil", seuil, c).withStyle(ChatFormatting.DARK_GRAY));
    }
}
