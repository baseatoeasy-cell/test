package dev.behemothmoon.heritage;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.heritage.Heritages.Tenue;
import dev.behemothmoon.network.BMNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * v2.38.0 - the trade of each suit, worn whole (Alexandre, 23/12: "every armour must really have its speciality").
 * Thalven, the traveller: fast, steps over a block, never hurt by a fall. Korvath, the colossus: ten more hearts, unmoved, and every blow
 * taken makes his next power stronger. Ysmera, the sorceress: magic slides off her, her spells heal her and come back sooner. The Lord of
 * the Legions, the assault: he strikes harder and faster, fire does nothing to him, who touches him burns. Khar'Zuul, the king: a quarter
 * less of everything, his powers are the strongest, and death has to come twice.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Specialites {

    /** Blows remembered by the colossus: at most five, for ten seconds. */
    public static final int COUPS = 5;
    static final int SECONDE_VIE = 3600;
    private static final Map<UUID, Integer> RAGE = new HashMap<>();
    private static final Map<UUID, Long> RAGE_FIN = new HashMap<>();
    private static final Map<UUID, Tenue> PORTEE = new HashMap<>();
    /** v2.44.0 - whose suit is transcended: its gifts are worth a quarter more. */
    private static final java.util.Set<UUID> HAUTE = new java.util.HashSet<>();

    private record Don(Attribute quoi, double combien, AttributeModifier.Operation comment) {
        UUID cle() {
            return UUID.nameUUIDFromBytes(("behemothmoon suit " + quoi.getDescriptionId()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
    }

    private Specialites() {
    }

    private static List<Don> dons(Tenue t) {
        AttributeModifier.Operation plus = AttributeModifier.Operation.ADDITION, fois = AttributeModifier.Operation.MULTIPLY_TOTAL;
        return switch (t) {
            case THALVEN -> List.of(new Don(Attributes.MOVEMENT_SPEED, 0.25, fois), new Don(ForgeMod.STEP_HEIGHT_ADDITION.get(), 0.5, plus));
            case KORVATH -> List.of(new Don(Attributes.MAX_HEALTH, 20, plus));
            case YSMERA -> List.of();
            case LEGION -> List.of(new Don(Attributes.ATTACK_DAMAGE, 0.25, fois), new Don(Attributes.ATTACK_SPEED, 0.15, fois));
            case KHAR_ZUUL -> List.of(new Don(Attributes.MAX_HEALTH, 20, plus), new Don(Attributes.ATTACK_DAMAGE, 0.15, fois));
        };
    }

    /** The suit this one wears whole, or null. */
    public static Tenue tenue(LivingEntity e) {
        for (Tenue t : Tenue.values()) {
            if (Heritages.complete(e, t)) {
                return t;
            }
        }
        return null;
    }

    static void tick(ServerPlayer p) {
        if (p.tickCount % 10 != 0) {
            return;
        }
        Tenue now = tenue(p), was = PORTEE.get(p.getUUID());
        float avant = p.getMaxHealth(), vie = p.getHealth();
        boolean neuve = false;
        boolean haut = now != null && dev.behemothmoon.fusion.Transcendance.complete(p);
        if (now != was || haut != HAUTE.contains(p.getUUID())) {
            if (haut) {
                HAUTE.add(p.getUUID());
            } else {
                HAUTE.remove(p.getUUID());
            }
            if (was != null) {
                for (Don d : dons(was)) {
                    var in = p.getAttribute(d.quoi);
                    if (in != null) {
                        in.removeModifier(d.cle());
                    }
                }
                RAGE.remove(p.getUUID());
            }
            PORTEE.put(p.getUUID(), now);
            neuve = now != null;
        }
        if (now != null) {
            for (Don d : dons(now)) { // (again after a death: the body is a new one)
                var in = p.getAttribute(d.quoi);
                if (in != null && in.getModifier(d.cle()) == null) {
                    in.addTransientModifier(new AttributeModifier(d.cle(), "Heritage suit", d.combien * (haut ? dev.behemothmoon.fusion.Transcendance.PLUS : 1), d.comment));
                }
            }
        }
        // v2.46.0 (Alexandre, 29/12: "+10 hearts, and I do not see them"): one is hurt as much with it as without it, in proportion. Before,
        // the hearts it gives came empty - again at each return to the world - and had to be healed one by one.
        if (p.getMaxHealth() != avant && avant > 0 && p.isAlive()) {
            p.setHealth(Math.min(p.getMaxHealth(), vie * p.getMaxHealth() / avant));
        }
        if (p.getHealth() > p.getMaxHealth()) {
            p.setHealth(p.getMaxHealth());
        }
        if (neuve) {
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("behemothmoon.heritage.tenue.mise", net.minecraft.network.chat.Component.translatable("behemothmoon.heritage.tenue." + now.id + (haut ? ".haut" : ".a"))).withStyle(now.couleur), true);
        }
    }

    static void sort(UUID u) {
        RAGE.remove(u);
        RAGE_FIN.remove(u);
        PORTEE.remove(u);
        HAUTE.remove(u);
    }

    /** How many blows the colossus holds. */
    public static int rage(ServerPlayer p) {
        return RAGE_FIN.getOrDefault(p.getUUID(), 0L) >= p.level().getGameTime() ? RAGE.getOrDefault(p.getUUID(), 0) : 0;
    }

    /** What a suit adds to its wearer's powers. */
    static float elan(net.minecraft.world.entity.player.Player p) {
        return (dev.behemothmoon.fusion.Transcendance.complete(p) ? (float) dev.behemothmoon.fusion.Transcendance.PLUS : 1) * sien(p);
    }

    private static float sien(net.minecraft.world.entity.player.Player p) {
        if (Heritages.complete(p, Tenue.KHAR_ZUUL)) {
            return 1.25F;
        }
        return p instanceof ServerPlayer s && Heritages.complete(p, Tenue.KORVATH) ? 1 + 0.1F * rage(s) : 1;
    }

    /** A power has been used: the colossus starts again from nothing. */
    static void depenser(ServerPlayer p) {
        RAGE.remove(p.getUUID());
    }

    /** What part of its recharge a power keeps, when its own suit is worn. */
    static float repos(ServerPlayer p, String objet) {
        Tenue t = objet.startsWith("astrolabe") ? Tenue.THALVEN : Heritages.de(objet);
        return !Heritages.complete(p, t) ? 1 : (dev.behemothmoon.fusion.Transcendance.complete(p) ? 0.85F : 1) * switch (t) {
            case THALVEN, LEGION, KHAR_ZUUL -> 0.7F;
            case KORVATH -> 0.8F;
            case YSMERA -> 0.6F;
        };
    }

    private static boolean magie(DamageSource s) {
        return s.is(DamageTypeTags.WITCH_RESISTANT_TO) || s.is(DamageTypes.MAGIC) || s.is(DamageTypes.INDIRECT_MAGIC);
    }

    /** The sorceress and the king take back a little of the life their powers take. */
    static void boire(net.minecraft.world.entity.player.Player p, DamageSource src, float taken) {
        if (taken <= 0) {
            return;
        }
        if (magie(src) && Heritages.complete(p, Tenue.YSMERA)) {
            p.heal(Math.min(6, taken * 0.05F));
        } else if (Heritages.complete(p, Tenue.KHAR_ZUUL)) {
            p.heal(Math.min(5, taken * 0.03F));
        }
    }

    // ------------------------------------------------------------------ what they take

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void feu(LivingAttackEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getSource().is(DamageTypeTags.IS_FIRE) && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && Heritages.complete(p, Tenue.LEGION)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void chute(LivingFallEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && Heritages.complete(p, Tenue.THALVEN)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void coup(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getAmount() <= 0 || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        Tenue t = tenue(p);
        if (t == null) {
            return;
        }
        switch (t) {
            case YSMERA -> {
                if (magie(e.getSource())) {
                    e.setAmount(e.getAmount() * 0.5F);
                }
            }
            case KORVATH -> {
                if (e.getSource().getEntity() != null) {
                    int n = Math.min(COUPS, rage(p) + 1);
                    RAGE.put(p.getUUID(), n);
                    RAGE_FIN.put(p.getUUID(), p.level().getGameTime() + 200);
                    p.displayClientMessage(Component.translatable("behemothmoon.heritage.rage", n * 10).withStyle(ChatFormatting.GOLD), true);
                }
            }
            case LEGION -> {
                if (e.getSource().getDirectEntity() instanceof LivingEntity a && a != p) {
                    Pouvoirs.bruler(a, 6);
                }
            }
            default -> {
            }
        }
    }

    /** After the armour: the two last suits turn a part of what is left. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void reste(LivingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getAmount() <= 0 || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (Heritages.complete(p, Tenue.KHAR_ZUUL)) {
            e.setAmount(e.getAmount() * 0.75F);
        } else if (Heritages.complete(p, Tenue.LEGION)) {
            e.setAmount(e.getAmount() * 0.9F);
        }
    }

    /** The king dies twice: the first death throws everything back. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void mort(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !Heritages.complete(p, Tenue.KHAR_ZUUL) || Pouvoirs.attente(p, "vie") > 0) {
            return;
        }
        e.setCanceled(true);
        Pouvoirs.noter(p, "vie", SECONDE_VIE);
        p.setHealth(Math.max(1, p.getMaxHealth() * 0.5F));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 3, false, true, true));
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 2, false, true, true));
        for (LivingEntity x : Pouvoirs.autour(p, p.position(), 8, x -> Pouvoirs.hostile(p, x))) {
            Pouvoirs.frapper(p, x, p.damageSources().indirectMagic(p, p), 300 * Pouvoirs.force(p), 1.4);
        }
        p.displayClientMessage(Component.translatable("behemothmoon.heritage.vie").withStyle(ChatFormatting.DARK_RED), true);
        Pouvoirs.montrer(p, Pouvoirs.VIE, InteractionHand.MAIN_HAND, List.of(), List.of(p.position()));
        p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.4F, 0.6F);
        p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.0F, 0.6F);
        p.serverLevel().sendParticles(ParticleTypes.LAVA, p.getX(), p.getY(0.6), p.getZ(), 40, 0.6, 0.6, 0.6, 0);
        BMNetwork.shake(p.serverLevel(), p.position(), 24, 2.4F, 20);
    }
}
