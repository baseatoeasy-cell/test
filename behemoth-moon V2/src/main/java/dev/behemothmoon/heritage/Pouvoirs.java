package dev.behemothmoon.heritage;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.creature.Veilleur;
import dev.behemothmoon.creature.VoyageurLibere;
import dev.behemothmoon.heritage.Heritages.Tenue;
import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.val.BehemoonElder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * v2.37.0 - what the heritages do. Each is its boss's gesture at a player's size: the server decides (what is held, the recharge, the
 * line of sight, who may be struck), the client shows it ({@link dev.behemothmoon.client.HeritageClient}). One gesture at a time for a
 * player; the recharge is the item's own, seen on its icon, and survives a reconnection. Friends, pets, villagers and peaceful
 * beasts are never struck by what sweeps.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Pouvoirs {

    /** The gestures: the item, the clip of its model, how long it lasts and recharges (ticks). */
    public enum Geste {
        ASCENSION("thalven_claw", "ascension", 20, 100), LANCER("korvath_hammer", "lancer", 12, 160), BOND("korvath_hammer", "verdict", 60, 160), APPEL("korvath_horn", "appel", 24, 400),
        RAYON("ysmera_grimoire", "eclipse", 36, 180), ECLAIRS("ysmera_grimoire", "eclipse", 36, 180), ENTRAVE("ysmera_bracelet", "entrave", 20, 240),
        CROISSANT("legion_sword", "incandescence", 21, 100), SOUFFLE("legion_dragon", "souffle", 48, 200), SALVE("khar_zuul_bow", "tension", 5, 70), BOUCLIER("khar_zuul_heart", "pulsation", 40, 360),
        PARADE("astrolabe_des_routes_perdues", "lecture", 30, 240);

        public final String objet, clip;
        public final int duree, recharge;

        Geste(String objet, String clip, int duree, int recharge) {
            this.objet = objet;
            this.clip = clip;
            this.duree = duree;
            this.recharge = recharge;
        }
    }

    /** Messages after the gestures' own numbers: it stops; a chain holds (who, for how long) or breaks; a shock on the ground; marks and strikes of light; the shield's answer; the parry. */
    public static final int FIN = 20, LIEN = 21, RUPTURE = 22, CHOC = 23, MARQUE = 24, FOUDRE = 25, RENVOI = 26, PARE = 27, RATTRAPE = 28, TOUCHE = 29;

    /** Held this long before the hammer flies, the bow is full; the breath's longest time. */
    public static final int ARMER = 10, TENDRE = 20, SOUFFLER = 40;
    static final int COMBO = 40;

    // the figures (hit points, before the armour), in one place
    static final float GRIFFE = 40, LANCE = 40, ONDE_LANCE = 20, CHUTE = 46, RAYON = 9, ECLAIR = 30, LAME = 60, ONDE = 40, SOUFFLE = 7, FLECHE = 30, GARDE = 40, RENDU = 24, MAILLON = 60;

    private static final class Acte {
        final Geste geste;
        final InteractionHand main;
        final int debut;
        final Set<Integer> touches = new HashSet<>();
        final List<LivingEntity> cibles = new ArrayList<>();
        final List<Vec3> lieux = new ArrayList<>();
        boolean relache, enVol;
        float pris;
        int lache = -1;

        Acte(Geste g, InteractionHand h, int t) {
            geste = g;
            main = h;
            debut = t;
        }
    }

    private record Lien(LivingEntity cible, ServerPlayer maitre, Vec3 lieu, long fin, float[] tient, boolean lourd) {
    }

    private static final Map<UUID, Acte> ACTES = new HashMap<>();
    private static final List<Lien> LIENS = new ArrayList<>();
    /** The hammers in the air (both sides), and until when the leap may follow (player's own ticks). */
    private static final Map<UUID, Integer> DEHORS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<UUID, Long> BONDS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<UUID, Double> MANA = new HashMap<>();
    private static final Map<UUID, Long> VOILE = new HashMap<>(), VOILE_REPOS = new HashMap<>();
    private static final UUID PAS = UUID.fromString("a2f0a6a1-21a7-4a68-a9a8-3d6f0c1a90b1"), POIDS = UUID.fromString("a2f0a6a1-21a7-4a68-a9a8-3d6f0c1a90b2");
    private static boolean balaie, rend;

    private Pouvoirs() {
    }

    // ------------------------------------------------------------------ asking

    static boolean marteauDehors(Player p) {
        Integer id = DEHORS.get(p.getUUID());
        if (id == null) {
            return false;
        }
        boolean there = p.level().getEntity(id) instanceof Trait t && t.isAlive();
        if (!there && !p.level().isClientSide) {
            DEHORS.remove(p.getUUID());
        }
        return there;
    }

    static boolean pretAuBond(Player p) {
        Long t = BONDS.get(p.getUUID());
        return t != null && t >= p.level().getGameTime();
    }

    /** (For the tests: may the leap of the Verdict follow now?) */
    public static boolean auBond(Player p) {
        return pretAuBond(p);
    }

    /** The client learns it from the server's messages. */
    public static void surClient(UUID who, int kind, int entity, long until) {
        if (kind == Geste.LANCER.ordinal()) {
            DEHORS.put(who, entity);
        } else if (kind == RATTRAPE) {
            DEHORS.remove(who);
            BONDS.put(who, until);
        } else if (kind == Geste.BOND.ordinal()) {
            BONDS.remove(who);
        }
    }

    /** Asked by a right click, on both sides: may this gesture begin? On the server, it does. */
    static boolean demander(Player who, InteractionHand hand, Geste g) {
        ItemStack s = who.getItemInHand(hand);
        if (who.isSpectator() || who.getCooldowns().isOnCooldown(s.getItem()) && g != Geste.PARADE) {
            return false;
        }
        if (!(who instanceof ServerPlayer p)) {
            return true;
        }
        Acte old = ACTES.get(p.getUUID());
        if (old != null && old.geste != Geste.PARADE) {
            return false;
        }
        Acte a = new Acte(g, hand, p.tickCount);
        List<Integer> ids = new ArrayList<>();
        switch (g) {
            case RAYON -> {
                LivingEntity t = visee(p, 22, 14, e -> hostile(p, e));
                if (t == null) {
                    return refuser(p, "cible");
                }
                a.cibles.add(t);
            }
            case ECLAIRS -> {
                a.cibles.addAll(autour(p, p.position(), 12, e -> hostile(p, e) && voit(p, e)).stream().limit(3).toList());
                if (a.cibles.isEmpty()) {
                    return refuser(p, "cible");
                }
            }
            case ENTRAVE -> {
                a.cibles.addAll(devant(p, 12, 45, e -> hostile(p, e)).stream().limit(2).toList());
                if (a.cibles.isEmpty()) {
                    return refuser(p, "cible");
                }
            }
            case SALVE -> {
                if (!libre(p)) {
                    return refuser(p, "bouche");
                }
            }
            case BOND -> BONDS.remove(p.getUUID());
            default -> {
            }
        }
        if ((g == Geste.RAYON || g == Geste.ECLAIRS) && !p.getAbilities().instabuild && !Heritages.Ars.payer(p, 35)) {
            return refuser(p, "mana");
        }
        a.cibles.forEach(e -> ids.add(e.getId()));
        ACTES.put(p.getUUID(), a);
        if (g != Geste.PARADE && g != Geste.LANCER) {
            recharger(p, g, g.recharge);
            if (!p.getAbilities().instabuild) {
                s.hurtAndBreak(g == Geste.SALVE ? 3 : 1, p, e -> e.broadcastBreakEvent(hand));
            }
        }
        if (g == Geste.LANCER) {
            Trait t = Trait.marteau(p);
            DEHORS.put(p.getUUID(), t.getId());
            ids.add(t.getId());
            s.hurtAndBreak(1, p, e -> e.broadcastBreakEvent(hand));
            son(p, "creature.korvath.lancer", 1.1F);
        }
        montrer(p, g.ordinal(), hand, ids, List.of());
        commencer(p, a);
        return true;
    }

    private static boolean refuser(ServerPlayer p, String why) {
        p.displayClientMessage(Component.translatable("behemothmoon.heritage.refus." + why).withStyle(ChatFormatting.GRAY), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.4F, 1.6F);
        return false;
    }

    private static void commencer(ServerPlayer p, Acte a) {
        switch (a.geste) {
            case ASCENSION -> son(p, "creature.thalven.souffle", 1.4F);
            case BOND -> {
                Vec3 v = p.getLookAngle();
                Vec3 f = new Vec3(v.x, 0, v.z).normalize().scale(0.72);
                p.setDeltaMovement(f.x, 0.78, f.z);
                p.hurtMarked = true;
                son(p, "creature.korvath.bond", 1.1F);
            }
            case APPEL -> {
            }
            case RAYON, ECLAIRS -> {
                son(p, "creature.ysmera.appel", 1.2F);
                voile(p);
            }
            case ENTRAVE -> {
                son(p, "creature.ysmera.chaines", 1.2F);
                voile(p);
            }
            case CROISSANT -> son(p, "creature.chef_des_legions.lame", 1.0F);
            case SOUFFLE -> son(p, "creature.chef_des_legions.souffle", 1.1F);
            case BOUCLIER -> p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.4F, 0.8F);
            case SALVE -> salve(p, a);
            default -> {
            }
        }
    }

    /** The button is let go. */
    static void relacher(LivingEntity e) {
        if (e instanceof ServerPlayer p) {
            Acte a = ACTES.get(p.getUUID());
            if (a != null) {
                a.relache = true;
            }
        }
    }

    // ------------------------------------------------------------------ the gesture, tick after tick

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) {
            return;
        }
        Long b = BONDS.get(p.getUUID());
        if (b != null && b < p.level().getGameTime()) {
            BONDS.remove(p.getUUID()); // (the moment is past: the hammer rests)
            recharger(p, Geste.LANCER, Geste.LANCER.recharge - COMBO);
        }
        mana(p);
        Acte a = ACTES.get(p.getUUID());
        if (a == null) {
            return;
        }
        int t = p.tickCount - a.debut;
        boolean held = p.getItemInHand(a.main).is(Heritages.objet(a.geste.objet));
        if (!p.isAlive() || p.isSpectator() || !held && a.geste != Geste.BOND || t < 0) {
            finir(p, a);
            return;
        }
        pas(p, a, t);
        if (ACTES.get(p.getUUID()) == a && t >= a.geste.duree) {
            finir(p, a);
        }
    }

    private static void finir(ServerPlayer p, Acte a) {
        ACTES.remove(p.getUUID(), a);
        if (a.geste == Geste.BOUCLIER) {
            rendre(p, a);
        }
        montrer(p, FIN, a.main, List.of(), List.of());
    }

    private static void pas(ServerPlayer p, Acte a, int t) {
        ServerLevel w = p.serverLevel();
        switch (a.geste) {
            case ASCENSION -> {
                if (t == 7) {
                    son(p, "creature.thalven.griffe", 1.15F);
                    boolean hit = false;
                    for (LivingEntity e : devant(p, 4.0, 38, x -> victime(p, x))) {
                        if (frapper(p, e, melee(p), GRIFFE * force(p) + tranchant(p, a.main, e), 0)) {
                            hit = true;
                            double up = lourd(e) ? 0.12 : 0.62 * (1 - 0.8 * e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                            e.setDeltaMovement(e.getDeltaMovement().x * 0.4, up, e.getDeltaMovement().z * 0.4);
                            e.hurtMarked = true;
                            w.sendParticles(ParticleTypes.DRAGON_BREATH, e.getX(), e.getY(0.6), e.getZ(), 10, 0.2, 0.3, 0.2, 0.02);
                        }
                    }
                    if (hit) {
                        pasDuCroissant(p);
                    }
                }
            }
            case CROISSANT -> {
                if (t == 11) {
                    son(p, "creature.chef_des_legions.salve", 1.15F);
                    boolean hit = false;
                    for (LivingEntity e : devant(p, 3.8, 40, x -> victime(p, x))) {
                        a.touches.add(e.getId());
                        if (frapper(p, e, melee(p), LAME * force(p) + tranchant(p, a.main, e), 0.7)) {
                            hit = true;
                            bruler(e, 4);
                        }
                    }
                    Trait.croissant(p, a.touches, ONDE * force(p));
                    if (hit) {
                        riposte(p);
                    }
                }
            }
            case BOND -> {
                p.fallDistance = 0;
                if (t > 3 && (p.onGround() || p.isInWater())) {
                    p.fallDistance = 0;
                    Vec3 v = p.getLookAngle(), at = p.position().add(new Vec3(v.x, 0, v.z).normalize().scale(1.2));
                    for (LivingEntity e : autour(p, at, 3.6, x -> victime(p, x))) {
                        double k = 1 - 0.45 * Mth.clamp(e.position().distanceTo(at) / 3.6, 0, 1);
                        frapper(p, e, melee(p), (float) (CHUTE * k) * force(p) + tranchant(p, a.main, e), 0.9);
                    }
                    montrer(p, CHOC, a.main, List.of(36), List.of(at));
                    son(p, "creature.korvath.fracas", 1.0F);
                    BMNetwork.shake(w, at, 14, 0.8F, 10);
                    finir(p, a);
                }
            }
            case APPEL -> {
                if (t == 10) {
                    w.playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.get(), SoundSource.PLAYERS, 24.0F, 1.25F);
                    for (LivingEntity e : autour(p, p.position(), 8, x -> ami(p, x))) {
                        e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 1, false, true, true), p);
                    }
                    p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 1, false, true, true), p);
                    for (LivingEntity e : autour(p, p.position(), 5.5, x -> hostile(p, x))) {
                        pousser(e, e.position().subtract(p.position()), lourd(e) ? 0.35 : 1.15, 0.28);
                    }
                }
            }
            case RAYON -> {
                LivingEntity e = a.cibles.get(0);
                if (t >= 10 && t <= 30 && (t - 10) % 4 == 0) {
                    if (t == 10) {
                        son(p, "creature.ysmera.rayon", 1.25F);
                    }
                    if (e.isAlive() && e.level() == p.level() && e.distanceTo(p) < 24 && voit(p, e)) {
                        frapper(p, e, w.damageSources().indirectMagic(p, p), RAYON * force(p), 0);
                    }
                }
            }
            case ECLAIRS -> {
                if (t == 6 || t == 12) {
                    a.lieux.clear();
                    a.cibles.forEach(e -> a.lieux.add(e.position()));
                    montrer(p, MARQUE, a.main, a.cibles.stream().map(Entity::getId).toList(), List.copyOf(a.lieux));
                }
                if (t == 19) {
                    for (Vec3 at : a.lieux) {
                        for (LivingEntity e : autour(p, at, 1.9, x -> victime(p, x))) {
                            if (a.touches.add(e.getId())) {
                                frapper(p, e, w.damageSources().indirectMagic(p, p), ECLAIR * force(p), 0);
                            }
                        }
                        w.playSound(null, at.x, at.y, at.z, or("creature.ysmera.chute", SoundEvents.LIGHTNING_BOLT_IMPACT), SoundSource.PLAYERS, 1.0F, 1.2F);
                    }
                    montrer(p, FOUDRE, a.main, List.of(), List.copyOf(a.lieux));
                }
            }
            case ENTRAVE -> {
                if (t == 8) {
                    for (LivingEntity e : a.cibles) {
                        if (e.isAlive() && e.distanceTo(p) < 14 && voit(p, e)) {
                            lier(p, e);
                        }
                    }
                }
            }
            case SOUFFLE -> {
                boolean ends = a.relache || t >= SOUFFLER || !p.isUsingItem();
                if (ends && a.lache < 0) {
                    a.lache = t;
                    montrer(p, FIN, a.main, List.of(), List.of());
                }
                if (a.lache >= 0) {
                    if (t - a.lache > 6) {
                        ACTES.remove(p.getUUID(), a);
                    }
                    return;
                }
                if (t >= 8 && t % 4 == 0) {
                    for (LivingEntity e : devant(p, 10, 16, x -> victime(p, x))) {
                        if (frapper(p, e, w.damageSources().playerAttack(p), SOUFFLE * force(p), 0)) {
                            bruler(e, 5);
                        }
                    }
                }
            }
            case BOUCLIER -> {
                if (t == 20) {
                    w.playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.4F, 0.9F);
                }
                if (t > 1 && (a.relache || !p.isUsingItem())) {
                    finir(p, a);
                }
            }
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ the common blows of the claw and the hammer

    /** What the claw (an arc of 100 degrees) and the hammer (all round the blow) do beside their first target. */
    static void balayage(ServerPlayer p, LivingEntity first, String id) {
        if (balaie || id.equals("legion_sword")) {
            return;
        }
        boolean claw = id.equals("thalven_claw");
        float dmg = (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE) * (claw ? 0.6F : 0.4F);
        balaie = true;
        try {
            List<LivingEntity> others = claw ? devant(p, 3.2 + first.getBbWidth() * 0.5, 50, x -> x != first && victime(p, x)) : autour(p, first.position(), 2.6 + first.getBbWidth() * 0.5, x -> x != first && victime(p, x));
            for (LivingEntity e : others) {
                if (e.hurt(melee(p), dmg)) {
                    pousser(e, e.position().subtract(first.position()), claw ? 0.2 : 0.45, claw ? 0.05 : 0.2);
                }
            }
        } finally {
            balaie = false;
        }
        if (!claw) {
            montrer(p, CHOC, InteractionHand.MAIN_HAND, List.of(14), List.of(new Vec3(first.getX(), first.getY() + 0.05, first.getZ())));
            p.level().playSound(null, first.blockPosition(), or("creature.korvath.taille", SoundEvents.ANVIL_LAND), SoundSource.PLAYERS, 0.7F, 1.25F);
        } else {
            montrer(p, TOUCHE, InteractionHand.MAIN_HAND, List.of(), List.of());
        }
    }

    // ------------------------------------------------------------------ the bow

    private static Vec3[] departs(Player p) {
        Vec3 look = p.getLookAngle(), side = new Vec3(-look.z, 0, look.x);
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(look).normalize(), eye = p.getEyePosition().add(look.scale(0.7)).add(up.scale(-0.12));
        return new Vec3[]{eye.subtract(up.scale(0.164)), eye, eye.add(up.scale(0.164))};
    }

    private static boolean libre(ServerPlayer p) {
        for (Vec3 v : departs(p)) {
            if (p.level().clip(new ClipContext(p.getEyePosition(), v, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS) {
                return false;
            }
        }
        return true;
    }

    /** Exactly three arrows, in the same tick, two degrees apart, towards the foe nearest to the sight. */
    private static void salve(ServerPlayer p, Acte a) {
        ItemStack s = p.getItemInHand(a.main);
        int power = s.getEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.POWER_ARROWS);
        boolean fire = s.getEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.FLAMING_ARROWS) > 0;
        LivingEntity t = visee(p, 36, 12, e -> hostile(p, e));
        Vec3[] from = departs(p);
        for (int i = 0; i < 3; i++) {
            Trait.fleche(p, from[i], p.getLookAngle().yRot((float) Math.toRadians(2 * (1 - i))), t, FLECHE * (1 + 0.1F * power) * force(p), fire);
        }
        p.level().playSound(null, p.blockPosition(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 0.7F);
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, 0.6F);
    }

    // ------------------------------------------------------------------ the chains

    private static void lier(ServerPlayer p, LivingEntity e) {
        LIENS.removeIf(l -> l.cible == e);
        boolean heavy = lourd(e);
        int time = 60;
        Lien l = new Lien(e, p, e.position(), e.level().getGameTime() + time, new float[]{MAILLON}, heavy);
        var in = e.getAttribute(Attributes.MOVEMENT_SPEED);
        if (in != null) {
            in.removeModifier(POIDS);
            in.addTransientModifier(new AttributeModifier(POIDS, "Shackled", heavy ? -0.35 : -1.0, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        LIENS.add(l);
        montrer(p, LIEN, InteractionHand.MAIN_HAND, List.of(e.getId(), time), List.of());
    }

    private static void delier(Lien l) {
        var in = l.cible.getAttribute(Attributes.MOVEMENT_SPEED);
        if (in != null) {
            in.removeModifier(POIDS);
        }
        if (!l.maitre.hasDisconnected() && l.maitre.level() == l.cible.level()) {
            montrer(l.maitre, RUPTURE, InteractionHand.MAIN_HAND, List.of(l.cible.getId()), List.of());
        }
        l.cible.level().playSound(null, l.cible.blockPosition(), or("creature.ysmera.rupture", SoundEvents.CHAIN_BREAK), SoundSource.PLAYERS, 0.9F, 1.3F);
    }

    @SubscribeEvent
    public static void liens(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || LIENS.isEmpty()) {
            return;
        }
        for (Iterator<Lien> it = LIENS.iterator(); it.hasNext(); ) {
            Lien l = it.next();
            if (!l.cible.isAlive() || l.cible.isRemoved() || l.cible.level().getGameTime() >= l.fin || l.tient[0] <= 0 || !l.maitre.isAlive() || l.maitre.level() != l.cible.level()) {
                it.remove();
                delier(l);
                continue;
            }
            if (!l.lourd) {
                if (l.cible instanceof Mob m) {
                    m.getNavigation().stop();
                }
                Vec3 v = l.cible.getDeltaMovement();
                l.cible.setDeltaMovement(0, Math.min(0, v.y), 0);
                if (l.cible instanceof ServerPlayer) {
                    l.cible.hurtMarked = true;
                }
            }
        }
    }

    // ------------------------------------------------------------------ who may be struck

    /** Someone the wearer's sweeps may touch. */
    public static boolean victime(Player p, Entity x) {
        if (!(x instanceof LivingEntity e) || e == p || !e.isAlive() || e instanceof ArmorStand || e.isInvulnerable() || p.isAlliedTo(e)) {
            return false;
        }
        if (e instanceof Player o) {
            return !o.isSpectator() && !o.isCreative() && p.canHarmPlayer(o);
        }
        if (e instanceof AbstractVillager || e instanceof BehemoonElder || e instanceof VoyageurLibere) {
            return false;
        }
        if (e instanceof OwnableEntity o && o.getOwnerUUID() != null) {
            return !(o.getOwnerUUID().equals(p.getUUID()) || !(o.getOwner() instanceof Player w) || !p.canHarmPlayer(w));
        }
        boolean angry = e instanceof Mob m && m.getTarget() == p || p.getLastHurtMob() == e;
        if (e instanceof BehemoonCreature c && c.baseSpecies().behavior.has("guard") || e instanceof Animal && !(e instanceof Enemy)) {
            return angry;
        }
        return true;
    }

    /** Someone a gesture may choose by itself: a foe, not a passer-by. */
    static boolean hostile(Player p, Entity x) {
        return victime(p, x) && (x instanceof Enemy || x.getType().getCategory() == MobCategory.MONSTER || x instanceof Mob m && m.getTarget() == p || x instanceof Player
                || p.getLastHurtByMob() == x || p.getLastHurtMob() == x);
    }

    private static boolean ami(Player p, Entity x) {
        return x instanceof Player o ? o != p && !o.isSpectator() && o.getLastHurtByMob() != p && p.getLastHurtByMob() != o : x instanceof OwnableEntity w && p.getUUID().equals(w.getOwnerUUID());
    }

    /** A boss, or as heavy as one: slowed where another would be held. */
    static boolean lourd(LivingEntity e) {
        return e instanceof Veilleur || e.getMaxHealth() >= 300 || e.getType().is(net.minecraftforge.common.Tags.EntityTypes.BOSSES) || e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 0.95;
    }

    static boolean voit(LivingEntity p, Entity e) {
        for (double h : new double[]{0.6, 0.95, 0.2}) {
            if (p.level().clip(new ClipContext(p.getEyePosition(), new Vec3(e.getX(), e.getY(h), e.getZ()), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }

    static List<LivingEntity> autour(Player p, Vec3 at, double r, Predicate<Entity> who) {
        List<LivingEntity> l = new ArrayList<>(p.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r + 1.5), e -> ecart(e, at) <= r && who.test(e)));
        l.sort(Comparator.comparingDouble(e -> e.distanceToSqr(at)));
        return l;
    }

    /** How far a body is from a place (its nearest point). */
    private static double ecart(Entity e, Vec3 at) {
        AABB b = e.getBoundingBox();
        double x = Math.max(0, Math.max(b.minX - at.x, at.x - b.maxX)), y = Math.max(0, Math.max(b.minY - at.y, at.y - b.maxY)), z = Math.max(0, Math.max(b.minZ - at.z, at.z - b.maxZ));
        return Math.sqrt(x * x + y * y + z * z);
    }

    private static double angle(Player p, Entity e) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        AABB b = e.getBoundingBox();
        double d = Math.max(0.5, eye.distanceTo(b.getCenter())), best = 180;
        // (the point of its body nearest to the line of sight)
        Vec3 on = eye.add(look.scale(d)), q = new Vec3(Mth.clamp(on.x, b.minX, b.maxX), Mth.clamp(on.y, b.minY, b.maxY), Mth.clamp(on.z, b.minZ, b.maxZ));
        for (Vec3 x : new Vec3[]{q, b.getCenter()}) {
            Vec3 v = x.subtract(eye);
            best = v.lengthSqr() < 0.04 ? 0 : Math.min(best, Math.toDegrees(Math.acos(Mth.clamp(v.normalize().dot(look), -1, 1))));
        }
        return best;
    }

    /** All in the cone before him, in sight, the nearest to the middle first. */
    static List<LivingEntity> devant(Player p, double r, double half, Predicate<Entity> who) {
        List<LivingEntity> l = autour(p, p.getEyePosition(), r, e -> who.test(e) && angle(p, e) <= half && voit(p, e));
        l.sort(Comparator.comparingDouble(e -> angle(p, e)));
        return l;
    }

    static LivingEntity visee(Player p, double r, double half, Predicate<Entity> who) {
        List<LivingEntity> l = devant(p, r, half, who);
        return l.isEmpty() ? null : l.get(0);
    }

    // ------------------------------------------------------------------ a blow

    static DamageSource melee(Player p) {
        return p.damageSources().playerAttack(p);
    }

    /** What multiplies the player's blows (potions' percentages, the pack's bonuses) multiplies his gestures. */
    static float force(Player p) {
        var in = p.getAttribute(Attributes.ATTACK_DAMAGE);
        if (in == null) {
            return 1;
        }
        double sum = in.getBaseValue();
        for (AttributeModifier m : in.getModifiers(AttributeModifier.Operation.ADDITION)) {
            sum += m.getAmount();
        }
        return sum <= 0 ? 1 : (float) Mth.clamp(in.getValue() / sum, 1.0, 5.0);
    }

    private static float tranchant(Player p, InteractionHand hand, LivingEntity e) {
        return EnchantmentHelper.getDamageBonus(p.getItemInHand(hand), e.getMobType());
    }

    /** One blow of a gesture: it is never lost to the instant after another, and pushes only as said. */
    static boolean frapper(Player p, LivingEntity e, DamageSource src, float amount, double push) {
        Vec3 v = e.getDeltaMovement();
        e.invulnerableTime = 0;
        balaie = true;
        boolean ok;
        try {
            ok = e.hurt(src, amount);
        } finally {
            balaie = false;
        }
        if (ok) {
            p.setLastHurtMob(e);
            if (push > 0) {
                pousser(e, e.position().subtract(p.position()), lourd(e) ? push * 0.3 : push, 0.22);
            } else {
                e.setDeltaMovement(v);
            }
        }
        return ok;
    }

    static void pousser(LivingEntity e, Vec3 dir, double k, double up) {
        double r = 1 - 0.9 * Mth.clamp(e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1);
        Vec3 d = new Vec3(dir.x, 0, dir.z);
        d = d.lengthSqr() < 1.0E-4 ? Vec3.ZERO : d.normalize().scale(k * r);
        e.setDeltaMovement(d.x, e.getDeltaMovement().y * 0.3 + up * r, d.z);
        e.hurtMarked = true;
    }

    static void bruler(LivingEntity e, int s) {
        if (!e.fireImmune()) {
            e.setSecondsOnFire(s);
        }
    }

    // ------------------------------------------------------------------ the shield, the parry, the suits

    private static boolean deFace(LivingEntity p, Vec3 from, double half) {
        Vec3 v = from.subtract(p.position()), l = p.getLookAngle();
        v = new Vec3(v.x, 0, v.z);
        l = new Vec3(l.x, 0, l.z);
        return v.lengthSqr() < 0.01 || l.lengthSqr() < 1.0E-4 || Math.toDegrees(Math.acos(Mth.clamp(v.normalize().dot(l.normalize()), -1, 1))) <= half;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void blesse(LivingHurtEvent e) {
        if (e.getEntity().level().isClientSide || e.getAmount() <= 0) {
            return;
        }
        for (Lien l : LIENS) {
            if (l.cible == e.getEntity()) {
                l.tient[0] -= e.getAmount();
            }
        }
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        Acte a = ACTES.get(p.getUUID());
        Vec3 from = e.getSource().getSourcePosition();
        if (a != null && a.geste == Geste.BOUCLIER && !rend && from != null && deFace(p, from, 60)) {
            float k = Math.min(e.getAmount(), GARDE - a.pris);
            a.pris += k;
            e.setAmount(e.getAmount() - k);
            p.level().playSound(null, p.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1, 0.6F);
            if (a.pris >= GARDE) {
                p.stopUsingItem();
                finir(p, a);
            }
            if (e.getAmount() <= 0) {
                e.setCanceled(true);
                return;
            }
        }
        if (a != null && a.geste == Geste.RAYON) {
            e.setAmount(e.getAmount() * 0.85F); // (the fine sphere round the reader)
        }
        Long veil = VOILE.get(p.getUUID());
        if (veil != null && e.getSource().is(DamageTypeTags.WITCH_RESISTANT_TO)) {
            VOILE.remove(p.getUUID());
            if (veil >= p.level().getGameTime()) {
                e.setAmount(e.getAmount() * 0.75F);
                p.level().playSound(null, p.blockPosition(), or("creature.ysmera.bouclier", SoundEvents.SHIELD_BLOCK), SoundSource.PLAYERS, 0.8F, 1.4F);
            }
        }
    }

    /** After the armour: the two last suits turn a part of what is left, and the king's second life. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void reste(LivingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getAmount() <= 0 || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        boolean king = Heritages.complete(p, Tenue.KHAR_ZUUL);
        if (!e.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) {
            if (king) {
                e.setAmount(e.getAmount() * 0.88F);
            } else if (Heritages.complete(p, Tenue.LEGION)) {
                e.setAmount(e.getAmount() * 0.94F);
            }
        }
        if (king && p.getHealth() - e.getAmount() < p.getMaxHealth() * 0.25F && attente(p, "vie") <= 0) {
            noter(p, "vie", 1800);
            e.setAmount(Math.max(0, e.getAmount() - 8));
            p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 120, 1, false, true, true));
            p.displayClientMessage(Component.translatable("behemothmoon.heritage.vie").withStyle(ChatFormatting.DARK_RED), true);
            p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.0F, 0.6F);
            p.serverLevel().sendParticles(ParticleTypes.LAVA, p.getX(), p.getY(0.6), p.getZ(), 16, 0.3, 0.4, 0.3, 0);
        }
    }

    /** The executioner's stance: nothing pushes him back; nor whoever stands behind the black heart's wall. */
    @SubscribeEvent
    public static void recul(LivingKnockBackEvent e) {
        Acte a = e.getEntity() instanceof ServerPlayer s ? ACTES.get(s.getUUID()) : null;
        if (a != null && a.geste == Geste.BOUCLIER || e.getEntity() instanceof Player p && Heritages.complete(p, Tenue.KORVATH)) {
            e.setCanceled(true);
        }
    }

    /** What the black heart took, it gives back. */
    private static void rendre(ServerPlayer p, Acte a) {
        if (a.pris <= 0) {
            return;
        }
        float k = Math.min(RENDU, a.pris * 0.6F);
        rend = true;
        try {
            for (LivingEntity e : autour(p, p.position(), 4, x -> victime(p, x))) {
                frapper(p, e, p.damageSources().indirectMagic(p, p), k, 0.8);
            }
        } finally {
            rend = false;
        }
        montrer(p, RENVOI, a.main, List.of(), List.of(p.position()));
        p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.7F, 1.4F);
    }

    /** The astrolabe's crescent: the first hostile shot from the front dies on it. */
    @SubscribeEvent
    public static void projectile(ProjectileImpactEvent e) {
        if (!(e.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult h) || !(h.getEntity() instanceof ServerPlayer p)) {
            return;
        }
        Acte a = ACTES.get(p.getUUID());
        if (a == null || a.geste != Geste.PARADE || e.getProjectile().getOwner() == p || !deFace(p, e.getProjectile().position().subtract(e.getProjectile().getDeltaMovement()), 50)) {
            return;
        }
        e.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
        e.getProjectile().discard();
        ACTES.remove(p.getUUID(), a);
        montrer(p, PARE, a.main, List.of(), List.of());
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.2F, 0.8F);
        pasDuCroissant(p);
    }

    /** The astrolabe asks for its parry (its own recharge, apart from the road it shows). */
    public static void parade(ServerPlayer p, InteractionHand hand) {
        demander(p, hand, Geste.PARADE);
    }

    private static void pasDuCroissant(ServerPlayer p) {
        if (Heritages.complete(p, Tenue.THALVEN)) {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 1, false, true, true));
        }
    }

    /** The commander's riposte: a crescent that strikes home brings the dragon back three seconds sooner. */
    static void riposte(ServerPlayer p) {
        int left = attente(p, "legion_dragon");
        if (left > 0 && Heritages.complete(p, Tenue.LEGION)) {
            Item d = Heritages.objet("legion_dragon");
            p.getCooldowns().removeCooldown(d);
            if (left > 60) {
                p.getCooldowns().addCooldown(d, left - 60);
            }
            noter(p, "legion_dragon", Math.max(0, left - 60));
        }
    }

    private static void voile(ServerPlayer p) {
        long now = p.level().getGameTime();
        if (Heritages.complete(p, Tenue.YSMERA) && VOILE_REPOS.getOrDefault(p.getUUID(), 0L) <= now) {
            VOILE.put(p.getUUID(), now + 100);
            VOILE_REPOS.put(p.getUUID(), now + 240);
        }
    }

    /** With Ars Nouveau, a spell cast raises Ysmera's veil too (its mana went down at once). */
    private static void mana(ServerPlayer p) {
        if (p.tickCount % 5 != 0 || !Heritages.complete(p, Tenue.YSMERA)) {
            return;
        }
        double m = Heritages.Ars.mana(p);
        Double old = m < 0 ? null : MANA.put(p.getUUID(), m);
        if (old != null && old - m >= 8) {
            voile(p);
        }
    }

    // ------------------------------------------------------------------ recharges, kept through a reconnection

    private static CompoundTag cahier(ServerPlayer p) {
        CompoundTag t = p.getPersistentData();
        if (!t.contains("bm_heritages")) {
            t.put("bm_heritages", new CompoundTag());
        }
        return t.getCompound("bm_heritages");
    }

    static void noter(ServerPlayer p, String k, int ticks) {
        cahier(p).putLong(k, p.server.overworld().getGameTime() + ticks);
    }

    public static int attente(ServerPlayer p, String k) {
        long left = cahier(p).getLong(k) - p.server.overworld().getGameTime();
        return left <= 0 || left > 20 * 60 * 10 ? 0 : (int) left;
    }

    static void recharger(ServerPlayer p, Geste g, int ticks) {
        noter(p, g.objet, ticks);
        p.getCooldowns().addCooldown(Heritages.objet(g.objet), ticks);
    }

    /** The hammer is back in his hand: for two seconds, a right click is the leap of the Verdict. */
    static void rattrape(ServerPlayer p) {
        DEHORS.remove(p.getUUID());
        Acte a = ACTES.get(p.getUUID());
        if (a != null && a.geste == Geste.LANCER) {
            ACTES.remove(p.getUUID()); // (thrown at close range, it is back before the arm has finished its gesture)
        }
        if (!p.getMainHandItem().is(Heritages.objet("korvath_hammer"))) {
            recharger(p, Geste.LANCER, Geste.LANCER.recharge - 20);
            montrer(p, RATTRAPE, InteractionHand.MAIN_HAND, List.of(0), List.of());
            return;
        }
        BONDS.put(p.getUUID(), p.level().getGameTime() + COMBO);
        montrer(p, RATTRAPE, InteractionHand.MAIN_HAND, List.of(COMBO), List.of());
        p.displayClientMessage(Component.translatable("behemothmoon.heritage.bond").withStyle(ChatFormatting.GOLD), true);
        p.level().playSound(null, p.blockPosition(), or("creature.korvath.rappel", SoundEvents.TRIDENT_RETURN), SoundSource.PLAYERS, 0.9F, 1.2F);
    }

    /** The hammer did not come back (its chunk slept, its master died or left): it is in the hand again, and rests. */
    static void perdu(ServerPlayer p) {
        if (DEHORS.remove(p.getUUID()) != null) {
            recharger(p, Geste.LANCER, Geste.LANCER.recharge - 20);
            montrer(p, RATTRAPE, InteractionHand.MAIN_HAND, List.of(0), List.of());
        }
    }

    @SubscribeEvent
    public static void entre(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            for (Geste g : Geste.values()) {
                int left = g == Geste.PARADE ? 0 : attente(p, g.objet);
                if (left > 0) {
                    p.getCooldowns().addCooldown(Heritages.objet(g.objet), left);
                }
            }
        }
    }

    @SubscribeEvent
    public static void sort(PlayerEvent.PlayerLoggedOutEvent e) {
        UUID u = e.getEntity().getUUID();
        ACTES.remove(u);
        DEHORS.remove(u);
        BONDS.remove(u);
        MANA.remove(u);
        VOILE.remove(u);
    }

    @SubscribeEvent
    public static void fin(net.minecraftforge.event.server.ServerStoppedEvent e) {
        ACTES.clear();
        LIENS.clear();
        DEHORS.clear();
        BONDS.clear();
        MANA.clear();
        VOILE.clear();
        VOILE_REPOS.clear();
    }

    // ------------------------------------------------------------------ sounds and messages

    static SoundEvent or(String id, SoundEvent other) {
        SoundEvent s = ForgeRegistries.SOUND_EVENTS.getValue(BehemothMoon.id(id));
        return s == null ? other : s;
    }

    private static void son(ServerPlayer p, String id, float pitch) {
        SoundEvent s = ForgeRegistries.SOUND_EVENTS.getValue(BehemothMoon.id(id));
        if (s != null) {
            p.level().playSound(null, p.getX(), p.getEyeY(), p.getZ(), s, SoundSource.PLAYERS, 0.8F, pitch);
        }
    }

    /** What the others see: who, what, since when, with which hand; whom it touches; where. */
    public record Vue(int who, int kind, long since, boolean off, List<Integer> ids, List<Vec3> at) {
        void encode(FriendlyByteBuf b) {
            b.writeVarInt(who);
            b.writeByte(kind);
            b.writeLong(since);
            b.writeBoolean(off);
            b.writeCollection(ids, FriendlyByteBuf::writeVarInt);
            b.writeCollection(at, (c, v) -> {
                c.writeDouble(v.x);
                c.writeDouble(v.y);
                c.writeDouble(v.z);
            });
        }

        static Vue decode(FriendlyByteBuf b) {
            return new Vue(b.readVarInt(), b.readByte(), b.readLong(), b.readBoolean(), b.readList(FriendlyByteBuf::readVarInt), b.readList(c -> new Vec3(c.readDouble(), c.readDouble(), c.readDouble())));
        }

        static void handle(Vue m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.behemothmoon.client.HeritageClient.recevoir(m)));
            ctx.get().setPacketHandled(true);
        }
    }

    public static void register(SimpleChannel c, int id) {
        c.registerMessage(id, Vue.class, Vue::encode, Vue::decode, Vue::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    static void montrer(ServerPlayer p, int kind, InteractionHand hand, List<Integer> ids, List<Vec3> at) {
        BMNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new Vue(p.getId(), kind, p.level().getGameTime(), hand == InteractionHand.OFF_HAND, ids, at));
    }
}
