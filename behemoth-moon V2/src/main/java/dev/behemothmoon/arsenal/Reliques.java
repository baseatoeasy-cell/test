package dev.behemothmoon.arsenal;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.heritage.Poignet;
import dev.behemothmoon.heritage.Pouvoirs;
import dev.behemothmoon.vesh.VeshRegistre;
import dev.behemothmoon.world.Behemoon;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.UUID;

/**
 * v2.48.0 - worn among Curios's trinkets: one relic for each people of Behemoon, that grows by fighting there (ten levels), and the ring of the
 * black heart, of the kind Enigmatic Legacy likes: a great deal of strength, and a true curse. Nothing of them is drawn on the body.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Reliques {

    public enum Peuple {
        VAL("relique_val", "necklace", ChatFormatting.AQUA), CROISSANT("relique_croissant", "belt", ChatFormatting.LIGHT_PURPLE), LEGION("relique_legion", "ring", ChatFormatting.RED);

        public final String id, place;
        final ChatFormatting couleur;

        Peuple(String id, String place, ChatFormatting c) {
            this.id = id;
            this.place = place;
            couleur = c;
        }
    }

    public static final int MAX = 10;
    /** The ring: what it adds, what it drinks (no more than this a blow), what it leaves of the life and of the healing. */
    public static final float RAGE = 0.6F, BOIRE = 0.08F, GORGEE = 8, SOIN = 0.5F;
    static final double VIE = -0.5;
    private static final UUID COEURS = UUID.fromString("c0a3f1f0-7a0b-4a0e-9f37-5f0f6a1b0e01"), PAS = UUID.fromString("c0a3f1f0-7a0b-4a0e-9f37-5f0f6a1b0e02"), NAGE = UUID.fromString("c0a3f1f0-7a0b-4a0e-9f37-5f0f6a1b0e03"),
            MOITIE = UUID.fromString("c0a3f1f0-7a0b-4a0e-9f37-5f0f6a1b0e04");
    private static boolean gorgee;

    private Reliques() {
    }

    // ------------------------------------------------------------------ the levels

    /** All that must be earned to reach this level. */
    public static int seuil(int niveau) {
        return 30 * niveau * (niveau + 1);
    }

    public static int xp(ItemStack s) {
        return s.hasTag() ? s.getTag().getInt("Vecu") : 0;
    }

    public static int niveau(ItemStack s) {
        int x = xp(s), n = 0;
        while (n < MAX && x >= seuil(n + 1)) {
            n++;
        }
        return n;
    }

    public static ItemStack avec(ItemStack s, int niveau) {
        s.getOrCreateTag().putInt("Vecu", seuil(niveau));
        return s;
    }

    /** The level of this relic if he wears it, or -1. */
    public static int porte(LivingEntity e, Peuple p) {
        ItemStack s = Poignet.porte(e, Arsenal.objet(p.id));
        return s.isEmpty() ? -1 : niveau(s);
    }

    public static boolean anneau(LivingEntity e) {
        return !Poignet.porte(e, Arsenal.objet("anneau_coeur_noir")).isEmpty();
    }

    /** Goes to its place among the trinkets on a right click. */
    abstract static class Porte extends Item {
        final String place, mots;

        Porte(String place, String mots) {
            super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
            this.place = place;
            this.mots = mots;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
            ItemStack s = p.getItemInHand(h);
            if (!Poignet.existe()) {
                return InteractionResultHolder.pass(s);
            }
            if (p instanceof ServerPlayer sp && Poignet.passer(sp, s, place, mots) && this instanceof Anneau) {
                ModTriggers.award(sp, "anneau_porte");
            }
            return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
        }
    }

    public static final class Relique extends Porte {
        public final Peuple peuple;

        Relique(Peuple p) {
            super(p.place, "behemothmoon.arsenal.relique.mise");
            peuple = p;
        }

        @Override
        public boolean isBarVisible(ItemStack s) {
            return niveau(s) < MAX && xp(s) > 0;
        }

        @Override
        public int getBarWidth(ItemStack s) {
            int n = niveau(s), a = seuil(n);
            return n >= MAX ? 13 : Math.round(13F * (xp(s) - a) / (seuil(n + 1) - a));
        }

        @Override
        public int getBarColor(ItemStack s) {
            return peuple == Peuple.VAL ? 0x4CC4AE : peuple == Peuple.CROISSANT ? 0xC4BFE0 : 0xD8492E;
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            int n = niveau(s);
            t.add(Component.translatable("behemothmoon.arsenal.relique.niveau", n, MAX).withStyle(peuple.couleur));
            if (n < MAX) {
                t.add(Component.translatable("behemothmoon.arsenal.relique.vecu", xp(s) - seuil(n), seuil(n + 1) - seuil(n)).withStyle(ChatFormatting.WHITE));
            }
            String k = "behemothmoon.arsenal." + peuple.id;
            int un = peuple == Peuple.VAL ? n : peuple == Peuple.CROISSANT ? 2 * n : 3 * n;
            t.add(Component.translatable(k + ".a", un, 10 * n).withStyle(n > 0 ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
            t.add(Component.translatable("behemothmoon.arsenal.relique.a5", Component.translatable(k + ".b")).withStyle(n >= 5 ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
            t.add(Component.translatable("behemothmoon.arsenal.relique.a10", Component.translatable(k + ".c")).withStyle(n >= 10 ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
            t.add(Component.translatable("behemothmoon.arsenal.relique.grandit").withStyle(ChatFormatting.GRAY));
        }
    }

    public static final class Anneau extends Porte {
        Anneau() {
            super("ring", "behemothmoon.arsenal.anneau.mis");
        }

        @Override
        public boolean isFoil(ItemStack s) {
            return false;
        }

        @Override
        public void inventoryTick(ItemStack s, Level l, net.minecraft.world.entity.Entity e, int slot, boolean held) {
            lier(s);
        }

        @Override
        public void onCraftedBy(ItemStack s, Level l, Player p) {
            lier(s);
        }

        /** The curse is the game's own: Curios knows it, and does not let go of what bears it. */
        private static void lier(ItemStack s) {
            if (!EnchantmentHelper.hasBindingCurse(s)) {
                s.enchant(Enchantments.BINDING_CURSE, 1);
            }
        }

        @Override
        public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
            t.add(Component.translatable("behemothmoon.arsenal.anneau.a", Math.round(100 * RAGE)).withStyle(ChatFormatting.GREEN));
            t.add(Component.translatable("behemothmoon.arsenal.anneau.b", Math.round(100 * BOIRE)).withStyle(ChatFormatting.GREEN));
            t.add(Component.translatable("behemothmoon.arsenal.anneau.c").withStyle(ChatFormatting.RED));
            t.add(Component.translatable("behemothmoon.arsenal.anneau.d").withStyle(ChatFormatting.RED));
            t.add(Component.translatable("behemothmoon.arsenal.anneau.e").withStyle(ChatFormatting.GRAY));
        }
    }

    // ------------------------------------------------------------------ worn

    private static void poser(ServerPlayer p, Attribute a, UUID id, double v, AttributeModifier.Operation op) {
        var i = p.getAttribute(a);
        if (i == null) {
            return;
        }
        AttributeModifier m = i.getModifier(id);
        if (m == null ? v == 0 : m.getAmount() == v) {
            return;
        }
        float part = p.getHealth() / p.getMaxHealth();
        i.removeModifier(id);
        if (v != 0) {
            i.addPermanentModifier(new AttributeModifier(id, "Behemoon relic", v, op)); // (kept in his file: he comes back as full as he left)
        }
        if (a == Attributes.MAX_HEALTH && p.isAlive()) { // (as full as before)
            p.setHealth(Math.max(1, part * p.getMaxHealth()));
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 10 != 1 || !p.isAlive() || !Poignet.existe()) {
            return;
        }
        int val = porte(p, Peuple.VAL), cro = porte(p, Peuple.CROISSANT);
        poser(p, Attributes.MAX_HEALTH, COEURS, Math.max(0, val) * 2, AttributeModifier.Operation.ADDITION);
        poser(p, Attributes.MOVEMENT_SPEED, PAS, Math.max(0, cro) * 0.02, AttributeModifier.Operation.MULTIPLY_BASE);
        poser(p, ForgeMod.SWIM_SPEED.get(), NAGE, cro >= 5 ? 0.5 : 0, AttributeModifier.Operation.MULTIPLY_BASE);
        poser(p, Attributes.MAX_HEALTH, MOITIE, anneau(p) ? VIE : 0, AttributeModifier.Operation.MULTIPLY_TOTAL);
        if (val >= 5 && p.tickCount % 60 == 1 && p.getHealth() < p.getMaxHealth()) {
            p.heal(1);
        }
        if (val >= MAX && p.getHealth() < p.getMaxHealth() * 0.25F && Pouvoirs.attente(p, "relique_val") <= 0) {
            Pouvoirs.repos(p, "relique_val", 3600);
            p.heal(p.getMaxHealth() * 0.4F);
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, false, false, true));
            p.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 30, 0.5, 0.8, 0.5, 0.1);
            p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 0.8F);
            p.displayClientMessage(Component.translatable("behemothmoon.arsenal.relique_val.sauve").withStyle(ChatFormatting.AQUA), true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void coup(LivingHurtEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || e.getEntity() == p || e.getAmount() <= 0) {
            return;
        }
        int leg = porte(p, Peuple.LEGION);
        float k = 1 + 0.03F * Math.max(0, leg);
        if (leg >= 5) {
            Pouvoirs.bruler(e.getEntity(), 3);
        }
        if (anneau(p)) {
            k *= 1 + RAGE;
            float bu = Math.min(GORGEE, Math.min(e.getAmount() * k, e.getEntity().getHealth()) * BOIRE);
            gorgee = true;
            try {
                p.heal(bu);
            } finally {
                gorgee = false;
            }
        }
        e.setAmount(e.getAmount() * k);
    }

    /** The black heart only drinks well from others. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void soin(LivingHealEvent e) {
        if (!gorgee && e.getEntity() instanceof ServerPlayer p && anneau(p)) {
            e.setAmount(e.getAmount() * SOIN);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void esquive(LivingAttackEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getSource().getEntity() != null && e.getSource().getEntity() != p && porte(p, Peuple.CROISSANT) >= MAX && p.getRandom().nextFloat() < 0.1F) {
            e.setCanceled(true);
            p.serverLevel().sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1, p.getZ(), 10, 0.3, 0.5, 0.3, 0.05);
            p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, 1.7F);
        }
    }

    @SubscribeEvent
    public static void chute(LivingFallEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            int n = porte(p, Peuple.CROISSANT);
            if (n > 0) {
                e.setDamageMultiplier(e.getDamageMultiplier() * (1 - 0.1F * n));
            }
        }
    }

    /** What is killed on Behemoon teaches the relics he wears. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void mort(LivingDeathEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || e.getEntity() == p || !Poignet.existe()) {
            return;
        }
        if (porte(p, Peuple.LEGION) >= MAX) {
            p.heal(p.getMaxHealth() * 0.05F);
        }
        if (p.level().dimension() == Behemoon.LEVEL && !(e.getEntity() instanceof Player)) {
            vivre(p, Math.max(1, Math.round(e.getEntity().getMaxHealth() / 10)));
        }
    }

    public static void vivre(ServerPlayer p, int gain) {
        for (Peuple x : Peuple.values()) {
            ItemStack s = Poignet.porte(p, Arsenal.objet(x.id));
            if (s.isEmpty() || niveau(s) >= MAX) {
                continue;
            }
            int avant = niveau(s);
            s.getOrCreateTag().putInt("Vecu", Math.min(seuil(MAX), xp(s) + gain));
            int n = niveau(s);
            if (n > avant) {
                p.displayClientMessage(Component.translatable("behemothmoon.arsenal.relique.monte", s.getHoverName(), n).withStyle(x.couleur), false);
                p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.3F);
                if (n >= MAX) {
                    ModTriggers.award(p, x.id + "_max");
                }
            }
        }
    }

    // ------------------------------------------------------------------ the only way out of the ring

    @SubscribeEvent
    public static void delivrer(PlayerInteractEvent.RightClickItem e) {
        if (!e.getItemStack().is(VeshRegistre.BRAISE.get()) || !e.getEntity().isSecondaryUseActive() || !Poignet.existe() || !anneau(e.getEntity())) {
            return;
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
        if (e.getEntity() instanceof ServerPlayer p) {
            ItemStack a = Poignet.retirer(p, Arsenal.objet("anneau_coeur_noir"));
            if (!a.isEmpty()) {
                if (!p.getAbilities().instabuild) {
                    e.getItemStack().shrink(1);
                }
                p.getInventory().placeItemBackInInventory(a);
                p.level().playSound(null, p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 0.7F);
                p.serverLevel().sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.6, 0.4, 0.05);
                p.displayClientMessage(Component.translatable("behemothmoon.arsenal.anneau.ote").withStyle(ChatFormatting.GOLD), true);
            }
        }
    }
}
