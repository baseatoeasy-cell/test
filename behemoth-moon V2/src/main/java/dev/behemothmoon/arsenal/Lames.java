package dev.behemothmoon.arsenal;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.fusion.Greffes;
import dev.behemothmoon.heritage.Pouvoirs;
import dev.behemothmoon.network.BMNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * v2.48.0 - what the arsenal's blades do: the gesture of each on the right click (told and shown with the heritages' own means), and what their
 * ordinary blows carry. The figures are hit points before the armour, multiplied like the heritages' by what strengthens the player.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Lames {

    public static final float CHARGE = 300, SEISME = 380, ECLIPSE = 420, SOUFFLE = 70;
    static final int VAGUES = 6;
    /** The katana: what a prey nearly dead takes more; what each kill adds, how many times, how long. */
    static final float ACHEVER = 1.4F, SOLEIL = 0.06F;
    static final int SOLEILS = 5, BRULE = 200;
    public static final TagKey<EntityType<?>> DRAGONS = TagKey.create(Registries.ENTITY_TYPE, BehemothMoon.id("dragons"));

    private static final Map<UUID, int[]> SANGS = new HashMap<>(); // {which blood comes next, the tick of the last blow}
    private static final Map<UUID, long[]> SOLEILS_DE = new HashMap<>(); // {how many, until when}

    private Lames() {
    }

    private static void repos(ServerPlayer p, String id, int ticks) {
        p.getCooldowns().addCooldown(Arsenal.objet(id), ticks);
    }

    private static void poudre(ServerLevel w, Vec3 at, float r, float g, float b, int n, double spread) {
        w.sendParticles(new DustParticleOptions(new Vector3f(r, g, b), 1.4F), at.x, at.y, at.z, n, spread, spread, spread, 0.01);
    }

    static void geste(ServerPlayer p, String id) {
        ServerLevel w = p.serverLevel();
        switch (id) {
            case "peuples_lame" -> { // the Val: through them, and out on the other side
                repos(p, id, 160);
                Vec3 look = p.getLookAngle(), d = new Vec3(look.x, 0, look.z);
                Vec3 dir = d.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, p.getYRot()) : d.normalize();
                p.setDeltaMovement(dir.x * 1.55, 0.12, dir.z * 1.55);
                p.hurtMarked = true;
                w.playSound(null, p.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_1, SoundSource.PLAYERS, 0.8F, 1.5F);
                Set<Integer> deja = new HashSet<>();
                float k = CHARGE * Pouvoirs.force(p);
                for (int i = 0; i < 8; i++) {
                    Greffes.plusTard(p, i, () -> {
                        Vec3 at = p.position().add(0, 1, 0);
                        poudre(w, at, 0.35F, 0.95F, 0.8F, 10, 0.3);
                        for (LivingEntity e : Pouvoirs.autour(p, at, 1.7, x -> Pouvoirs.passant(p, x))) {
                            if (deja.add(e.getId())) {
                                Pouvoirs.frapper(p, e, Pouvoirs.melee(p), k, 0);
                                w.sendParticles(ParticleTypes.SWEEP_ATTACK, e.getX(), e.getY(0.6), e.getZ(), 1, 0, 0, 0, 0);
                            }
                        }
                    });
                }
            }
            case "peuples_marteau" -> { // the Legion: the ground answers
                repos(p, id, 220);
                Vec3 look = p.getLookAngle(), at = p.position().add(look.x * 2.2, 0.05, look.z * 2.2);
                float k = SEISME * Pouvoirs.force(p);
                Greffes.plusTard(p, 4, () -> {
                    Pouvoirs.montrer(p, Pouvoirs.CHOC, InteractionHand.MAIN_HAND, List.of(50), List.of(at));
                    w.playSound(null, p.blockPosition(), Pouvoirs.or("creature.korvath.fracas", SoundEvents.ANVIL_LAND), SoundSource.PLAYERS, 1.1F, 1.0F);
                    BMNetwork.shake(w, at, 14, 0.9F, 10);
                    w.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.3, at.z, 22, 1.6, 0.1, 1.6, 0);
                    for (LivingEntity e : Pouvoirs.autour(p, at, 5, x -> Pouvoirs.passant(p, x))) {
                        if (Pouvoirs.frapper(p, e, Pouvoirs.melee(p), k, 0)) {
                            Pouvoirs.pousser(e, e.position().subtract(at), Pouvoirs.lourd(e) ? 0.1 : 0.3, Pouvoirs.lourd(e) ? 0.1 : 0.7);
                            Pouvoirs.bruler(e, 5);
                        }
                    }
                });
            }
            case "lame_des_dragons" -> { // the three breaths, one after the other
                repos(p, id, 300);
                w.playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 0.7F, 1.5F);
                float k = SOUFFLE * Pouvoirs.force(p);
                for (int i = 0; i < VAGUES * 5; i++) {
                    final int t = i;
                    Greffes.plusTard(p, i, () -> souffle(p, w, t, k));
                }
            }
            case "katana_khar_zuul" -> eclipse(p, w);
            case "soif_ysmera" -> nova(p, w);
            default -> {
            }
        }
    }

    /** v2.49.0 - Ysmera's Thirst: what it has drunk, all around at once; each one struck gives life back. */
    public static final float NOVA = 360;

    private static void nova(ServerPlayer p, ServerLevel w) {
        ItemStack s = p.getMainHandItem();
        int a = dev.behemothmoon.alliances.SangYsmera.contient(s);
        if (a < dev.behemothmoon.alliances.SangYsmera.NOVA) {
            p.displayClientMessage(Component.translatable("behemothmoon.alliances.soif.vide", String.format("%,d", a), String.format("%,d", dev.behemothmoon.alliances.SangYsmera.NOVA)).withStyle(ChatFormatting.RED), true);
            return;
        }
        dev.behemothmoon.alliances.SangYsmera.met(s, a - dev.behemothmoon.alliances.SangYsmera.NOVA, dev.behemothmoon.alliances.SangYsmera.LAME);
        repos(p, "soif_ysmera", 160);
        Vec3 c = p.position().add(0, 0.9, 0);
        float k = NOVA * Pouvoirs.force(p);
        for (int r = 1; r <= 6; r++) {
            final int d = r;
            Greffes.plusTard(p, r, () -> {
                for (int i = 0; i < d * 12; i++) {
                    double t = i * Math.PI * 2 / (d * 12);
                    poudre(w, c.add(Math.cos(t) * d, 0, Math.sin(t) * d), 0.8F, 0.04F, 0.12F, 2, 0.12);
                }
            });
        }
        w.playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.0F, 1.2F);
        w.playSound(null, p.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.5F, 1.8F);
        Greffes.plusTard(p, 3, () -> {
            int n = 0;
            for (LivingEntity e : Pouvoirs.autour(p, c, 6, x -> Pouvoirs.passant(p, x))) {
                if (Pouvoirs.frapper(p, e, w.damageSources().indirectMagic(p, p), k, 0)) {
                    n++;
                    Pouvoirs.pousser(e, e.position().subtract(c), Pouvoirs.lourd(e) ? 0.1 : 0.6, Pouvoirs.lourd(e) ? 0 : 0.3);
                }
            }
            p.heal(Math.min(20, n * 4));
            if (n >= 3) {
                ModTriggers.award(p, "soif_etanchee");
            }
        });
    }

    private static void souffle(ServerPlayer p, ServerLevel w, int t, float k) {
        int sang = t / 5 % 3;
        Vec3 look = p.getLookAngle(), from = p.getEyePosition().add(look.scale(0.9)).add(0, -0.25, 0);
        ParticleOptions what = sang == 0 ? ParticleTypes.FLAME : sang == 1 ? ParticleTypes.SNOWFLAKE : ParticleTypes.ELECTRIC_SPARK;
        for (int i = 0; i < 16; i++) {
            Vec3 d = look.add((w.random.nextDouble() - 0.5) * 0.55, (w.random.nextDouble() - 0.5) * 0.45, (w.random.nextDouble() - 0.5) * 0.55).normalize();
            double v = sang == 2 ? 1.7 : 0.75;
            w.sendParticles(what, from.x, from.y, from.z, 0, d.x, d.y, d.z, v);
        }
        if (t % 5 != 0) {
            return;
        }
        w.playSound(null, p.blockPosition(), sang == 0 ? SoundEvents.BLAZE_SHOOT : sang == 1 ? SoundEvents.PLAYER_HURT_FREEZE : SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.8F, sang == 2 ? 1.6F : 0.9F);
        for (LivingEntity e : Pouvoirs.devant(p, 12, 27, x -> Pouvoirs.passant(p, x))) {
            if (Pouvoirs.frapper(p, e, w.damageSources().indirectMagic(p, p), k * contre(e), 0)) {
                sang(p, e, sang);
            }
        }
    }

    /** Dragons take half as much again. */
    static float contre(LivingEntity e) {
        // (every creature of Saint's Dragons is one)
        return e.getType().is(DRAGONS) || net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(e.getType()).getNamespace().equals("saintsdragons") ? 1.5F : 1;
    }

    /** The mark of one of the three bloods. */
    private static void sang(ServerPlayer p, LivingEntity e, int sang) {
        if (sang == 0) {
            Pouvoirs.bruler(e, 5);
        } else if (sang == 1) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, Pouvoirs.lourd(e) ? 0 : 3), p);
            e.setTicksFrozen(Math.max(e.getTicksFrozen(), 140));
        }
    }

    /** Drawn, one step, sheathed: he is ten blocks further, and it opens behind him. */
    private static void eclipse(ServerPlayer p, ServerLevel w) {
        repos(p, "katana_khar_zuul", 200);
        Vec3 look = p.getLookAngle(), from = p.position();
        Vec3 dir = new Vec3(look.x, 0, look.z);
        dir = dir.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, p.getYRot()) : dir.normalize();
        AABB corps = p.getBoundingBox();
        Vec3 to = from;
        double haut = 0;
        for (int i = 1; i <= 20; i++) { // (half a block at a time; one block up or down on the way)
            Vec3 pas = dir.scale(i * 0.5);
            double h = Double.NaN;
            for (double y : new double[]{haut, haut + 0.5, haut + 1.0}) {
                if (w.noCollision(p, corps.move(pas.x, y, pas.z)) && w.isLoaded(net.minecraft.core.BlockPos.containing(from.add(pas)))) {
                    h = y;
                    break;
                }
            }
            if (Double.isNaN(h)) {
                break;
            }
            haut = h;
            for (int j = 0; j < 2 && w.noCollision(p, corps.move(pas.x, haut - 0.5, pas.z)) && haut > -3; j++) {
                haut -= 0.5;
            }
            to = from.add(pas.x, haut, pas.z);
        }
        final Vec3 fin = to;
        p.teleportTo(fin.x, fin.y, fin.z);
        p.resetFallDistance();
        w.playSound(null, fin.x, fin.y, fin.z, SoundEvents.TRIDENT_RIPTIDE_2, SoundSource.PLAYERS, 0.7F, 1.7F);
        int n = (int) Math.ceil(from.distanceTo(fin) * 3);
        for (int i = 0; i <= n; i++) {
            Vec3 q = from.lerp(fin, n == 0 ? 0 : (double) i / n).add(0, 1, 0);
            poudre(w, q, 1.0F, 0.45F, 0.08F, 3, 0.06);
            w.sendParticles(ParticleTypes.SMOKE, q.x, q.y, q.z, 2, 0.08, 0.2, 0.08, 0.01);
        }
        List<LivingEntity> touches = Pouvoirs.autour(p, from.add(fin).scale(0.5).add(0, 1, 0), from.distanceTo(fin) / 2 + 2.5, x -> Pouvoirs.passant(p, x) && pres(x.getBoundingBox(), from.add(0, 1, 0), fin.add(0, 1, 0)));
        float k = ECLIPSE * Pouvoirs.force(p);
        Greffes.plusTard(p, 7, () -> {
            boolean tue = false;
            int i = 0;
            for (LivingEntity e : touches) {
                if (!Pouvoirs.victime(p, e)) {
                    continue;
                }
                if (i++ < 4) {
                    Pouvoirs.montrer(p, Pouvoirs.ECLIPSE, InteractionHand.MAIN_HAND, List.of(18), List.of(e.position()));
                }
                Pouvoirs.frapper(p, e, Pouvoirs.melee(p), k, 0);
                w.sendParticles(ParticleTypes.SWEEP_ATTACK, e.getX(), e.getY(0.6), e.getZ(), 3, 0.3, 0.3, 0.3, 0);
                tue |= !e.isAlive();
            }
            if (i > 0) {
                w.playSound(null, fin.x, fin.y, fin.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.45F, 1.7F);
            }
            if (tue) { // (it thirsts: a kill gives it back at once)
                p.getCooldowns().removeCooldown(Arsenal.objet("katana_khar_zuul"));
                repos(p, "katana_khar_zuul", 30);
            }
        });
    }

    /** Does this body stand within reach of the cut? */
    private static boolean pres(AABB b, Vec3 a, Vec3 c) {
        AABB g = b.inflate(1.3, 1.0, 1.3);
        return g.contains(a) || g.contains(c) || g.clip(a, c).isPresent();
    }

    // ------------------------------------------------------------------ the ordinary blows

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void coup(LivingHurtEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || e.getSource().getDirectEntity() != p || e.getEntity() == p || e.getAmount() <= 0 || Pouvoirs.enGeste()
                || !(p.getMainHandItem().getItem() instanceof Lame l)) {
            return;
        }
        LivingEntity v = e.getEntity();
        int now = (int) p.level().getGameTime();
        if (l.id.equals("lame_des_dragons")) {
            e.setAmount(e.getAmount() * contre(v));
            int[] s = SANGS.computeIfAbsent(p.getUUID(), k -> new int[]{0, -1});
            boolean premier = s[1] != now; // (one swing, however many it touches)
            if (premier) {
                s[0] = (s[0] + 1) % 3;
                s[1] = now;
            }
            sang(p, v, s[0]);
            ServerLevel w = p.serverLevel();
            w.sendParticles(s[0] == 0 ? ParticleTypes.FLAME : s[0] == 1 ? ParticleTypes.SNOWFLAKE : ParticleTypes.ELECTRIC_SPARK, v.getX(), v.getY(0.6), v.getZ(), 14, 0.3, 0.4, 0.3, 0.06);
            if (s[0] == 2 && premier) { // (the lightning leaps to two others)
                float k = e.getAmount() * 0.5F;
                Greffes.plusTard(p, 1, () -> {
                    int n = 0;
                    for (LivingEntity o : Pouvoirs.autour(p, v.position(), 5, x -> x != v && Pouvoirs.passant(p, x))) {
                        if (n++ >= 2) {
                            break;
                        }
                        Pouvoirs.frapper(p, o, w.damageSources().indirectMagic(p, p), k, 0);
                        Vec3 a = v.position().add(0, v.getBbHeight() * 0.6, 0), b = o.position().add(0, o.getBbHeight() * 0.6, 0);
                        for (int i = 0; i <= 12; i++) {
                            Vec3 q = a.lerp(b, i / 12.0);
                            w.sendParticles(ParticleTypes.ELECTRIC_SPARK, q.x, q.y, q.z, 1, 0.05, 0.05, 0.05, 0.01);
                        }
                    }
                });
            }
        } else if (l.id.equals("katana_khar_zuul")) {
            float k = v.getHealth() < v.getMaxHealth() * 0.3F ? ACHEVER : 1;
            e.setAmount(e.getAmount() * k * (1 + SOLEIL * soleils(p)));
        }
    }

    public static int soleils(ServerPlayer p) {
        long[] s = SOLEILS_DE.get(p.getUUID());
        return s == null || s[1] < p.level().getGameTime() ? 0 : (int) s[0];
    }

    @SubscribeEvent
    public static void mort(LivingDeathEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() != p && p.getMainHandItem().is(Arsenal.objet("katana_khar_zuul"))) {
            int n = Math.min(SOLEILS, soleils(p) + 1);
            SOLEILS_DE.put(p.getUUID(), new long[]{n, p.level().getGameTime() + BRULE});
            p.displayClientMessage(Component.translatable("behemothmoon.arsenal.katana.soleil", n, SOLEILS, Math.round(n * SOLEIL * 100)).withStyle(ChatFormatting.GOLD), true);
            if (n == SOLEILS) {
                ModTriggers.award(p, "cinq_soleils");
            }
        }
        if (e.getSource().getEntity() instanceof ServerPlayer p && contre(e.getEntity()) > 1 && p.getMainHandItem().is(Arsenal.objet("lame_des_dragons"))) {
            ModTriggers.award(p, "tueur_de_dragons");
        }
    }

    @SubscribeEvent
    public static void sort(PlayerEvent.PlayerLoggedOutEvent e) {
        SANGS.remove(e.getEntity().getUUID());
        SOLEILS_DE.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void fin(ServerStoppedEvent e) {
        SANGS.clear();
        SOLEILS_DE.clear();
    }
}
