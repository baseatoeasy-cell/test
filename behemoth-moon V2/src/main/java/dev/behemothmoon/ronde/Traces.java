package dev.behemothmoon.ronde;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.ronde.PierreDeRonde.Entite;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * v2.41.0 - the way of a round, traced by walking it: from the menu, he goes where the soldiers will go; the stone keeps a point every three or four
 * blocks and at each turn. Crouching on the ground (or clicking the stone again) ends it: back near the start it is a loop, elsewhere they come and
 * go. Whoever holds a round stone in creative sees the ways and the circles of those around him.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Traces {

    static final int MAX = 200;

    static final class Trace {
        final ResourceKey<Level> monde;
        final BlockPos pierre;
        final List<BlockPos> points = new ArrayList<>();
        int accroupi;

        Trace(ResourceKey<Level> monde, BlockPos pierre) {
            this.monde = monde;
            this.pierre = pierre;
        }
    }

    private static final Map<UUID, Trace> EN_COURS = new HashMap<>();
    /** Just out of the menu: its stone is shown for a while. */
    private static final Map<UUID, Long> MONTRE = new HashMap<>();

    private Traces() {
    }

    static void commencer(ServerPlayer p, Entite e) {
        EN_COURS.put(p.getUUID(), new Trace(p.level().dimension(), e.getBlockPos()));
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.8F, 1.0F);
        p.sendSystemMessage(Component.translatable("behemothmoon.ronde.trace.debut").withStyle(ChatFormatting.GOLD));
    }

    static void montrer(ServerPlayer p) {
        MONTRE.put(p.getUUID(), p.level().getGameTime() + 300);
    }

    public static boolean trace(ServerPlayer p) {
        return EN_COURS.containsKey(p.getUUID());
    }

    /** A click on the stone while a way is being traced: it is finished. True if there was one. */
    static boolean finir(ServerPlayer p, BlockPos pierre) {
        Trace t = EN_COURS.get(p.getUUID());
        if (t == null || !t.pierre.equals(pierre) || t.monde != p.level().dimension()) {
            return false;
        }
        terminer(p, t);
        return true;
    }

    private static void terminer(ServerPlayer p, Trace t) {
        EN_COURS.remove(p.getUUID());
        if (!(p.level() instanceof ServerLevel w) || !(w.getBlockEntity(t.pierre) instanceof Entite e)) {
            return;
        }
        if (t.points.size() < 3) {
            p.sendSystemMessage(Component.translatable("behemothmoon.ronde.trace.court").withStyle(ChatFormatting.RED));
            return;
        }
        e.points.clear();
        t.points.forEach(q -> e.points.add(e.ici(q)));
        e.mode = PierreDeRonde.RONDE;
        e.change();
        w.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.6F);
        p.sendSystemMessage(Component.translatable(e.consigne().boucle() ? "behemothmoon.ronde.trace.boucle" : "behemothmoon.ronde.trace.retour", e.consigne().chemin().size()).withStyle(ChatFormatting.GREEN));
        montrer(p);
        RondeReseau.ouvrir(p, e);
    }

    /** Where his feet are, or the ground under him when he flies low; null: too high. */
    @Nullable
    private static BlockPos sol(ServerPlayer p) {
        BlockPos q = BlockPos.containing(p.getX(), p.getY() + 0.2, p.getZ());
        for (int i = 0; i < 7; i++) {
            BlockPos u = q.below(i + 1);
            if (!p.level().getBlockState(u).getCollisionShape(p.level(), u).isEmpty()) {
                return q.below(i);
            }
        }
        return null;
    }

    private static boolean retenir(Trace t, BlockPos q) {
        int n = t.points.size();
        if (n == 0) {
            return true;
        }
        BlockPos a = t.points.get(n - 1);
        double d = Math.sqrt(a.distSqr(q));
        if (d >= 3.6) {
            return true;
        }
        if (d < 1.9 || n < 2) {
            return false;
        }
        Vec3 u = Vec3.atLowerCornerOf(a.subtract(t.points.get(n - 2))).multiply(1, 0, 1).normalize(), v = Vec3.atLowerCornerOf(q.subtract(a)).multiply(1, 0, 1).normalize();
        return u.dot(v) < 0.78 || Math.abs(q.getY() - a.getY()) >= 2;
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || !(ev.player instanceof ServerPlayer p) || !p.isCreative()) {
            return;
        }
        Trace t = EN_COURS.get(p.getUUID());
        if (t != null) {
            tracer(p, t);
        }
        if (p.tickCount % 10 == 0) {
            voir(p, t);
        }
    }

    private static void tracer(ServerPlayer p, Trace t) {
        if (p.level().dimension() != t.monde || p.distanceToSqr(Vec3.atCenterOf(t.pierre)) > 200 * 200) {
            EN_COURS.remove(p.getUUID());
            p.sendSystemMessage(Component.translatable("behemothmoon.ronde.trace.loin").withStyle(ChatFormatting.RED));
            return;
        }
        BlockPos q = sol(p);
        if (q != null && retenir(t, q)) {
            t.points.add(q.immutable());
            p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.5F, 0.8F + t.points.size() % 8 * 0.08F);
        }
        t.accroupi = p.isShiftKeyDown() && p.onGround() && !p.getAbilities().flying ? t.accroupi + 1 : 0;
        if (t.points.size() >= MAX || t.accroupi >= 8 && t.points.size() >= 3) {
            if (q != null && t.points.get(t.points.size() - 1).distSqr(q) >= 2) {
                t.points.add(q.immutable());
            }
            terminer(p, t);
            return;
        }
        if (p.tickCount % 10 == 0) {
            p.displayClientMessage(Component.translatable("behemothmoon.ronde.trace.marche", t.points.size()).withStyle(ChatFormatting.GOLD), true);
        }
    }

    // ------------------------------------------------------------------ to see them

    private static final DustParticleOptions ROUGE = new DustParticleOptions(new Vector3f(1.0F, 0.22F, 0.10F), 1.1F), JADE = new DustParticleOptions(new Vector3f(0.20F, 0.95F, 0.70F), 1.1F),
            BLANC = new DustParticleOptions(new Vector3f(1.0F, 0.92F, 0.6F), 1.7F);

    private static boolean tient(ServerPlayer p) {
        return p.getMainHandItem().getItem() instanceof BlockItem a && a.getBlock() instanceof PierreDeRonde || p.getOffhandItem().getItem() instanceof BlockItem b && b.getBlock() instanceof PierreDeRonde;
    }

    private static void voir(ServerPlayer p, @Nullable Trace t) {
        if (t != null) {
            ligne(p, t.points, false, BLANC);
        }
        if (!tient(p)) {
            Long until = MONTRE.get(p.getUUID());
            if (until == null) {
                return;
            }
            if (p.level().getGameTime() > until) {
                MONTRE.remove(p.getUUID());
                return;
            }
        }
        for (Entite e : List.copyOf(Entite.LA)) {
            if (e.isRemoved() || e.getLevel() != p.level() || e.getBlockPos().distSqr(p.blockPosition()) > 72 * 72 || t != null && t.pierre.equals(e.getBlockPos())) {
                continue;
            }
            DustParticleOptions c = e.camp() == PierreDeRonde.LEGION ? ROUGE : JADE;
            PierreDeRonde.Consigne o = e.consigne();
            Vec3 s = Vec3.atBottomCenterOf(o.pierre().above());
            switch (o.mode()) {
                case PierreDeRonde.RONDE -> ligne(p, o.chemin(), o.boucle(), c);
                case PierreDeRonde.GARDE -> {
                    Vec3 f = Vec3.atLowerCornerOf(o.vers().getNormal());
                    for (int i = 0; i <= 8; i++) {
                        point(p, c, s.add(f.scale(i * 0.4)).add(0, 0.15, 0));
                    }
                    for (int i = 1; i <= 3; i++) {
                        Vec3 r = Vec3.atLowerCornerOf(o.vers().getClockWise().getNormal()).scale(i * 0.3);
                        point(p, c, s.add(f.scale(3.2 - i * 0.3)).add(r).add(0, 0.15, 0));
                        point(p, c, s.add(f.scale(3.2 - i * 0.3)).subtract(r).add(0, 0.15, 0));
                    }
                }
                default -> {
                    int n = o.rayon() * 5;
                    for (int i = 0; i < n; i++) {
                        double a = Math.PI * 2 * i / n;
                        point(p, c, s.add(Math.cos(a) * o.rayon(), 0.3, Math.sin(a) * o.rayon()));
                    }
                }
            }
            for (int i = 0; i < 6; i++) {
                point(p, c, s.add(0, i * 0.35, 0)); // (the stone itself, from afar)
            }
        }
    }

    private static void ligne(ServerPlayer p, List<BlockPos> l, boolean boucle, DustParticleOptions c) {
        for (int i = 0; i < l.size(); i++) {
            Vec3 a = Vec3.atBottomCenterOf(l.get(i)).add(0, 0.35, 0);
            point(p, BLANC, a.add(0, 0.25, 0));
            if (i + 1 < l.size() || boucle) {
                Vec3 b = Vec3.atBottomCenterOf(l.get((i + 1) % l.size())).add(0, 0.35, 0);
                int n = Math.max(1, (int) Math.ceil(a.distanceTo(b)));
                for (int k = 1; k < n; k++) {
                    point(p, c, a.lerp(b, k / (double) n));
                }
            }
        }
    }

    private static void point(ServerPlayer p, DustParticleOptions c, Vec3 v) {
        if (p.distanceToSqr(v) < 44 * 44) {
            p.serverLevel().sendParticles(p, c, true, v.x, v.y, v.z, 1, 0, 0, 0, 0);
        }
    }

    @SubscribeEvent
    public static void parti(PlayerEvent.PlayerLoggedOutEvent ev) {
        EN_COURS.remove(ev.getEntity().getUUID());
        MONTRE.remove(ev.getEntity().getUUID());
    }
}
