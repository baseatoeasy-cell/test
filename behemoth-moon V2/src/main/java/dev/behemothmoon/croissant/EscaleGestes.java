package dev.behemothmoon.croissant;

import dev.behemothmoon.network.BMNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.TradeWithVillagerEvent;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * v2.36.0 - what the Crescent's people do with their hands: at their posts (the map drawn, the pot stirred, the canvas sewn),
 * at the fish line and the winch when there is one near, over a bundle; a wave to whoever comes, the goods held out after a
 * trade. One gesture at a time, one sound on its beat; the clips are the models' own.
 */
public final class EscaleGestes {

    /** A clip, how long, the tick its sound and effect fall on; the packet's kind is 40 + its place here. */
    public record Geste(String clip, int ticks, int beat, String son) {
    }

    public static final List<Geste> TOUS = List.of(
            new Geste("saluer", 36, 8, null), new Geste("donner", 32, 10, "echange"), new Geste("charger", 52, 12, null),
            new Geste("sangler", 48, 16, "cordage"), new Geste("tracer", 60, 12, "plume"), new Geste("observer", 60, 10, "carte"),
            new Geste("viser", 60, 12, null), new Geste("suspendre", 52, 26, "cordage"), new Geste("mijoter", 60, 12, "marmite"),
            new Geste("servir", 52, 12, null), new Geste("coudre", 60, 16, "cordage"), new Geste("hisser", 60, 12, "bois"), new Geste("guider", 60, 14, null));

    private static final class Cours {
        Geste geste;
        BlockPos poste;
        String id;
        Vec3 place;
        float yaw;
        long debut, fait = -1;
        int regle;
    }

    private static final Map<Villager, Cours> COURS = new WeakHashMap<>();
    private static final Map<Villager, Long> VU = new WeakHashMap<>(), SALUT = new WeakHashMap<>(), LIBRE = new WeakHashMap<>();
    /** Every other round at the second station. */
    private static final Map<Villager, Integer> TOUR = new WeakHashMap<>();

    private EscaleGestes() {
    }

    static void installer() {
        MinecraftForge.EVENT_BUS.addListener(EscaleGestes::echange);
    }

    public static boolean occupe(Villager v) {
        return COURS.containsKey(v);
    }

    public static Geste geste(int kind) {
        return kind < 40 || kind >= 40 + TOUS.size() ? null : TOUS.get(kind - 40);
    }

    private static Geste nomme(String clip) {
        for (Geste g : TOUS) {
            if (g.clip.equals(clip)) {
                return g;
            }
        }
        throw new IllegalArgumentException(clip);
    }

    private static void echange(TradeWithVillagerEvent e) {
        if (e.getAbstractVillager() instanceof Villager v && Escales.variante(v) > 0 && !occupe(v) && v.level() instanceof ServerLevel) {
            debut(v, "donner", null, null, null, yaw(v, e.getEntity().position()));
        }
    }

    /** A wave to this player, there and then. */
    static void saluer(Villager v, Player p) {
        if (!v.isSleeping()) {
            fin(v);
            debut(v, "saluer", null, null, null, yaw(v, p.position()));
        }
    }

    /** (The CI and the services ask for one.) */
    public static void jouer(Villager v, String clip) {
        fin(v);
        debut(v, clip, null, null, null, v.yBodyRot);
    }

    private static float yaw(Villager v, Vec3 to) {
        return (float) (Mth.atan2(to.z - v.getZ(), to.x - v.getX()) * Mth.RAD_TO_DEG) - 90;
    }

    private static void debut(Villager v, String clip, String id, BlockPos poste, Vec3 place, float yaw) {
        Cours c = new Cours();
        c.geste = nomme(clip);
        c.id = id;
        c.poste = poste;
        c.place = place;
        c.yaw = yaw;
        c.debut = v.level().getGameTime();
        COURS.put(v, c);
        if (v.isPassenger()) {
            v.stopRiding();
        }
        if (place == null) {
            commence(v, c, c.debut);
        } else {
            v.getNavigation().moveTo(place.x, place.y, place.z, 0.55);
        }
    }

    private static void commence(Villager v, Cours c, long now) {
        c.fait = now;
        v.getNavigation().stop();
        BMNetwork.valGesture(v, 40 + TOUS.indexOf(c.geste), now, c.geste.ticks, c.yaw);
    }

    private static void fin(Villager v) {
        Cours c = COURS.remove(v);
        if (c != null && c.fait >= 0) {
            BMNetwork.valGesture(v, 0, 0, 0, 0);
        }
    }

    static void tick(Villager v, ServerLevel level) {
        long now = level.getGameTime();
        Brain<Villager> b = v.getBrain();
        Cours c = COURS.get(v);
        if (c != null) {
            suivre(v, level, b, c, now);
            return;
        }
        if (v.isSleeping() || v.isTrading() || v.hurtTime > 0 || b.isActive(Activity.PANIC) || v.isPassenger()) {
            return;
        }
        Escales.Metier m = Escales.metier(v);
        // the game's own round at the post, every 15 s or so of the working hours
        if (m != null) {
            Long last = b.getMemory(MemoryModuleType.LAST_WORKED_AT_POI).orElse(null);
            if (last != null && !last.equals(VU.put(v, last)) && now - last <= 2) {
                travail(v, level, m);
                return;
            }
        }
        if ((v.tickCount + v.getId()) % 10 != 3) {
            return;
        }
        if (now - SALUT.getOrDefault(v, -99999L) > 6000) {
            Player p = level.getNearestPlayer(v, 5.5);
            if (p != null && !p.isInvisible() && v.hasLineOfSight(p)) {
                SALUT.put(v, now);
                saluer(v, p);
                return;
            }
        }
        // free time: a look through the spyglass, a dish offered around, a bundle to strap, the star of the travellers at dusk
        if (now < LIBRE.computeIfAbsent(v, k -> now + 1200 + v.getRandom().nextInt(2400))) {
            return;
        }
        LIBRE.put(v, now + 2400 + v.getRandom().nextInt(3600));
        if (b.isActive(Activity.REST) || b.isActive(Activity.WORK) && m != null) {
            return;
        }
        BlockPos t = v.getRandom().nextBoolean() ? EscalePostes.pres(level, v.blockPosition(), "table_des_ballots", 12) : null;
        if (t != null && poste(v, level, "sangler", "table_des_ballots", t)) {
            return;
        }
        long day = Math.floorMod(level.getDayTime(), 24000L);
        debut(v, m == Escales.Metier.CARTOGRAPHE ? "viser" : m == Escales.Metier.INTENDANTE ? "servir" : m == null && day > 11000 ? "guider" : "charger", null, null, null, v.yBodyRot);
    }

    private static void travail(Villager v, ServerLevel level, Escales.Metier m) {
        BlockPos site = v.getBrain().getMemory(MemoryModuleType.JOB_SITE).map(g -> g.pos()).orElse(null);
        if (site == null || !level.getBlockState(site).is(EscalePostes.bloc(m.poste))) {
            return;
        }
        int turn = TOUR.merge(v, 1, Integer::sum);
        String second = m == Escales.Metier.INTENDANTE ? "etendoir_du_croissant" : m == Escales.Metier.VOILIER ? "treuil_du_croissant" : null;
        if (second != null && turn % 2 == 0) {
            BlockPos s = EscalePostes.pres(level, site, second, 10);
            if (s != null && poste(v, level, m == Escales.Metier.INTENDANTE ? "suspendre" : "hisser", second, s)) {
                return;
            }
        }
        poste(v, level, m == Escales.Metier.CARTOGRAPHE ? turn % 3 == 0 ? "observer" : "tracer" : m == Escales.Metier.INTENDANTE ? "mijoter" : "coudre", m.poste, site);
    }

    /** To the station's place and its gesture; false when nobody can stand there. */
    private static boolean poste(Villager v, ServerLevel level, String clip, String id, BlockPos at) {
        BlockState s = level.getBlockState(at);
        Direction face = s.getValue(HorizontalDirectionalBlock.FACING);
        Vec3 to = EscalePostes.FICHES.get(id).place(at, face, 0.68);
        BlockPos feet = BlockPos.containing(to.x + face.getStepX() * 0.2, to.y + 0.01, to.z + face.getStepZ() * 0.2);
        if (!level.getBlockState(feet).getCollisionShape(level, feet).isEmpty() || !level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()
                || level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty()) {
            return false;
        }
        debut(v, clip, id, at, to, face.getOpposite().toYRot());
        return true;
    }

    private static void suivre(Villager v, ServerLevel level, Brain<Villager> b, Cours c, long now) {
        boolean lost = c.poste != null && (!level.isLoaded(c.poste) || !level.getBlockState(c.poste).is(EscalePostes.bloc(c.id)));
        if (lost || v.isSleeping() || v.hurtTime > 0 || !v.isAlive() || b.isActive(Activity.PANIC) || c.poste != null && v.isTrading() || now - c.debut > 340) {
            fin(v);
            return;
        }
        b.eraseMemory(MemoryModuleType.WALK_TARGET);
        if (c.poste != null) {
            b.setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(c.poste));
        } else if (v.getTradingPlayer() != null) {
            b.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(v.getTradingPlayer(), true));
        }
        if (c.fait < 0) {
            Vec3 at = v.position();
            double dx = c.place.x - at.x, dz = c.place.z - at.z, d = Math.sqrt(dx * dx + dz * dz);
            if (c.regle > 0 || d <= 0.8 && Math.abs(c.place.y - at.y) < 0.6) {
                // the last step: into his place, turned to the work
                v.getNavigation().stop();
                v.setPos(at.x + dx * 0.4, at.y, at.z + dz * 0.4);
                tourner(v, c.yaw);
                if (d < 0.03 || ++c.regle >= 8) {
                    commence(v, c, now);
                }
            } else if (now - c.debut > 200) {
                fin(v);
            } else if (v.getNavigation().isDone()) {
                v.getNavigation().moveTo(c.place.x, c.place.y, c.place.z, 0.55);
            }
            return;
        }
        v.getNavigation().stop();
        v.setDeltaMovement(0, v.getDeltaMovement().y, 0);
        tourner(v, c.yaw);
        long t = now - c.fait;
        if (t == c.geste.beat) {
            temps(v, level, c);
        }
        if (t >= c.geste.ticks) {
            COURS.remove(v);
        }
    }

    private static void tourner(Villager v, float yaw) {
        v.setYRot(yaw);
        v.setYBodyRot(yaw);
        v.setYHeadRot(yaw);
    }

    /** The beat: its sound, and what it does. */
    private static void temps(Villager v, ServerLevel level, Cours c) {
        var r = v.getRandom();
        if (c.geste.son != null && !v.isSilent()) {
            level.playSound(null, v.getX(), v.getY() + 1, v.getZ(), Escales.son(c.geste.son), SoundSource.NEUTRAL, 0.5F, 0.95F + r.nextFloat() * 0.1F);
        }
        double a = Math.toRadians(c.yaw), x = v.getX() - Math.sin(a) * 0.7, z = v.getZ() + Math.cos(a) * 0.7;
        switch (c.geste.clip) {
            case "suspendre" -> {
                if (c.poste != null && level.getBlockEntity(c.poste) instanceof EscalePostes.Etat e) {
                    e.poissons(e.poissons() + 1);
                }
            }
            case "mijoter" -> level.sendParticles(ParticleTypes.POOF, x, v.getY() + 1.0, z, 4, 0.12, 0.05, 0.12, 0.01);
            case "guider" -> level.sendParticles(ParticleTypes.END_ROD, x, v.getY() + 1.4, z, 10, 0.25, 0.4, 0.25, 0.02);
            case "donner" -> level.sendParticles(ParticleTypes.WAX_ON, x, v.getY() + 1.1, z, 5, 0.15, 0.1, 0.15, 0.03);
            case "tracer", "observer" -> level.sendParticles(ParticleTypes.ENCHANT, x, v.getY() + 1.2, z, 6, 0.2, 0.1, 0.2, 0.3);
            default -> {
            }
        }
    }

    /** (For the CI.) */
    public static String etat(Villager v) {
        Cours c = COURS.get(v);
        return c == null ? "none" : c.geste.clip + (c.fait < 0 ? " (on his way)" : "");
    }

    static boolean near(ServerPlayer p, Villager v) {
        return p.distanceToSqr(v) < 64;
    }
}
