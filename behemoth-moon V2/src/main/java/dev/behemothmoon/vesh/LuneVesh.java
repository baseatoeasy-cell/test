package dev.behemothmoon.vesh;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.compat.ECBridge;
import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.registry.ModSounds;
import dev.behemothmoon.world.MoonScheduler;
import dev.behemothmoon.world.MoonTracker;
import dev.behemothmoon.world.TimeUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * The Moon of Vesh (Alexandre, 26/12): the last and the rarest, in the Overworld, once Khar'Zuul has fallen. In the lore he drags his prey's
 * moons to him; this one was his hold on this world, and it comes without him. The night lasts twice as long. Whoever has beaten him is
 * besieged by what is left of his Legion ({@link Siege}); the others only have the sky to look at.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class LuneVesh {

    public static final ResourceLocation ID = BehemothMoon.id("vesh_moon");
    /** On whatever the siege has brought: the number of the moon it came with. */
    public static final String MARQUE = "BehemothMoonVesh";
    /** Ticks between the moonrise and the first blow (the time it takes to come up). */
    public static final int MONTEE = 800;

    private static final List<Siege> SIEGES = new ArrayList<>();
    private static final Map<UUID, EtatVesh> VUS = new HashMap<>();
    private static final List<Entity> CHASSES = new ArrayList<>();
    private static long lever = -1;
    /** (the automatic film: the sky first, the siege when it is asked for) */
    public static boolean retenue;

    private LuneVesh() {
    }

    // ------------------------------------------------------------------ when it comes

    /** Khar'Zuul has fallen: these have beaten him. The first time in a world, his moon rises the next night. */
    public static void vaincu(ServerLevel w, List<ServerPlayer> qui) {
        VeshDonnees d = VeshDonnees.de(w);
        for (ServerPlayer p : qui) {
            if (d.vainqueurs.add(p.getUUID())) {
                d.setDirty();
            }
        }
        qui.forEach(p -> ouvrir(w, p));
    }

    /** The first one who is ready: his moon rises the next night. */
    private static void ouvrir(ServerLevel w, ServerPlayer p) {
        VeshDonnees d = VeshDonnees.de(w);
        if (d.ouverte || !BMConfig.getB(BMConfig.VESH_ENABLED) || !vainqueur(p) || !dev.behemothmoon.world.EmissaryEvents.astralHero(p.server, p.getUUID())) {
            return;
        }
        d.ouverte = true;
        d.setDirty();
        if (MoonScheduler.imposer(w.getServer().overworld(), ID)) {
            w.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("behemothmoon.vesh.annonce").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC), false);
        }
    }

    /** Has this player beaten Khar'Zuul? (Those who had done it before this moon existed have the advancement.) */
    private static boolean vainqueur(ServerPlayer p) {
        VeshDonnees d = VeshDonnees.de(p.serverLevel());
        if (d.vainqueurs.contains(p.getUUID())) {
            return true;
        }
        var a = p.server.getAdvancements().getAdvancement(BehemothMoon.id("kharzuul_first_victory"));
        if (a != null && p.getAdvancements().getOrStartProgress(a).isDone()) {
            d.vainqueurs.add(p.getUUID());
            d.setDirty();
            return true;
        }
        return false;
    }

    /** Does the moon answer this one? He has beaten Khar'Zuul and is an Astral Hero (Paliers); or a command says so for tonight. */
    public static boolean pret(ServerPlayer p) {
        return VeshDonnees.de(p.serverLevel()).essais.contains(p.getUUID()) || vainqueur(p) && dev.behemothmoon.world.EmissaryEvents.astralHero(p.server, p.getUUID());
    }

    /** Its own draw, apart from the others' weights: the rarest of all. */
    public static boolean tiree(ServerLevel monde, long jour) {
        return BMConfig.getB(BMConfig.VESH_ENABLED) && VeshDonnees.de(monde).ouverte
                && new Random(monde.getSeed() * 131L + jour * 0x9E3779B97F4A7C15L + 0x5E5AL).nextDouble() < BMConfig.getD(BMConfig.VESH_CHANCE);
    }

    public static double chance(ServerLevel monde) {
        return BMConfig.getB(BMConfig.VESH_ENABLED) && VeshDonnees.de(monde).ouverte ? BMConfig.getD(BMConfig.VESH_CHANCE) : 0;
    }

    /** It is up in this level. */
    public static boolean levee(Level l) {
        return l instanceof ServerLevel w && lever >= 0 && MoonTracker.isOverworld(w);
    }

    /** Real ticks until the dawn: this night goes at half speed. */
    public static long reste(ServerLevel w) {
        return TimeUtil.ticksUntilDay(w) * (ralentie(w) ? 2 : 1);
    }

    private static boolean ralentie(ServerLevel w) {
        return lever >= 0 && SIEGES.stream().noneMatch(s -> s.acte() == EtatVesh.GAGNE) && !VeshDonnees.de(w).avancee.containsValue(VeshDonnees.RENDU) && BMConfig.getB(BMConfig.VESH_LONGUE);
    }

    // ------------------------------------------------------------------ the night

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.side != LogicalSide.SERVER || !(e.level instanceof ServerLevel w) || !MoonTracker.isOverworld(w)) {
            return;
        }
        for (Entity x : CHASSES) {
            if (!x.isRemoved()) {
                x.discard();
            }
        }
        CHASSES.clear();
        long t = w.getGameTime();
        if (t % 20 == 7) {
            suivre(w, t);
        }
        if (t % 100 == 31) {
            for (ServerPlayer p : w.getServer().getPlayerList().getPlayers()) {
                ouvrir(w, p);
            }
        }
        if (aube > 0) {
            avancerLeJour(w);
        }
        if (lever >= 0) {
            if (aube == 0 && ralentie(w) && (t & 1) == 0 && w.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DAYLIGHT)) {
                w.setDayTime(w.getDayTime() - 1);
            }
            for (Iterator<Siege> i = SIEGES.iterator(); i.hasNext(); ) {
                Siege s = i.next();
                try {
                    s.tick(w);
                } catch (RuntimeException x) {
                    BehemothMoon.LOGGER.error("Behemoth Moon: the siege of Vesh stopped", x);
                    s.finir(w, false);
                    i.remove();
                }
            }
        }
        if (t % 10 == 3) {
            montrer(w);
        }
    }

    // ------------------------------------------------------------------ the day it gives back

    private static final int LEVER_DU_JOUR = 110;
    /** Ticks left of the sunrise that is hurried on; where it started, where it ends. */
    private static int aube;
    private static long aubeDe, aubeA;

    /** Its heart has been taken: the night has nothing left to hold on to (Alexandre, 27/12). */
    static void vaincue(ServerLevel w, ServerPlayer qui) {
        if (lever < 0 || aube > 0 || w.isDay()) {
            return;
        }
        VeshDonnees d = VeshDonnees.de(w);
        d.brisee = true;
        d.setDirty();
        for (ServerPlayer p : w.getServer().getPlayerList().getPlayers()) {
            if (p.level() == w) {
                p.sendSystemMessage(Component.translatable("behemothmoon.vesh.vaincue").withStyle(s -> s.withColor(0xFF9BB5).withItalic(true)));
            }
        }
        aube = LEVER_DU_JOUR;
        aubeDe = w.getDayTime();
        aubeA = (Math.floorDiv(aubeDe, 24000L) + 1) * 24000L + 700; // (the sun low in the east, where the moon was)
    }

    private static void avancerLeJour(ServerLevel w) {
        aube--;
        double k = 1 - aube / (double) LEVER_DU_JOUR;
        k = k * k * (3 - 2 * k);
        w.setDayTime(aubeDe + Math.round((aubeA - aubeDe) * k));
        var m = new net.minecraft.network.protocol.game.ClientboundSetTimePacket(w.getGameTime(), w.getDayTime(), w.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DAYLIGHT));
        for (ServerPlayer p : w.players()) {
            p.connection.send(m);
        }
    }

    private static void suivre(ServerLevel w, long t) {
        VeshDonnees d = VeshDonnees.de(w);
        boolean la = !w.isDay() && ECBridge.available(w) && ID.equals(ECBridge.currentEvent(w));
        if (la && lever < 0) {
            long jour = MoonTracker.dayIndex(w);
            if (!d.levee || d.jour != jour) {
                d.numero++;
                d.avancee.clear();
                d.brisee = false;
                d.jour = jour;
                lever = t;
            } else {
                lever = t - MONTEE; // (the world has been closed and opened again: it is already up there)
            }
            d.levee = true;
            d.setDirty();
            for (ServerPlayer p : w.players()) {
                p.playNotifySound(ModSounds.VESH_LEVER.get(), SoundSource.AMBIENT, 1.0F, 1.0F);
                ModTriggers.award(p, "vesh_moon_seen");
            }
        } else if (!la && lever >= 0) {
            boolean jour = w.isDay();
            for (Siege s : SIEGES) {
                s.finir(w, jour);
            }
            SIEGES.clear();
            lever = -1;
            d.levee = false;
            d.essais.clear();
            boolean gloire = d.brisee && jour;
            d.brisee = false;
            d.setDirty();
            balayer(w);
            if (gloire) {
                dev.behemothmoon.world.MoonTracker.gloire(w);
            }
        }
        if (lever < 0) {
            return;
        }
        // whoever has beaten him and stands under the sky is found
        if (!retenue && t - lever >= MONTEE && BMConfig.getB(BMConfig.VESH_SIEGE) && w.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL) {
            for (ServerPlayer p : w.players()) {
                int n = d.avancee.getOrDefault(p.getUUID(), 0);
                if (SIEGES.size() >= 4 || !p.isAlive() || p.isSpectator() || SIEGES.stream().anyMatch(s -> s.concerne(p)) || !pret(p) || n >= VeshDonnees.RENDU || n < VeshDonnees.VAINCU && reste(w) <= 1200) {
                    continue;
                }
                if (n < VeshDonnees.VAINCU && w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX(), p.getBlockZ()) > p.getY() + 12) {
                    continue; // (deep underground: it waits for him)
                }
                SIEGES.add(new Siege(p, d.numero, n));
            }
        }
    }

    /** What each player sees of it: sent when it changes. */
    private static void montrer(ServerLevel w) {
        for (ServerPlayer p : w.getServer().getPlayerList().getPlayers()) {
            EtatVesh e = EtatVesh.AUCUN;
            if (lever >= 0 && p.level() == w) {
                Siege s = siege(p);
                e = s == null ? VeshDonnees.de(w).avancee.getOrDefault(p.getUUID(), 0) == VeshDonnees.RENDU ? new EtatVesh(lever, Math.max(0, lever), 3, EtatVesh.GAGNE) : new EtatVesh(lever, -1, 0, EtatVesh.RIEN) : new EtatVesh(lever, s.brise(), s.brisees(), s.acte());
            }
            if (!e.equals(VUS.getOrDefault(p.getUUID(), EtatVesh.AUCUN))) {
                VUS.put(p.getUUID(), e);
                e.envoyer(p);
            }
        }
    }

    static Siege siege(ServerPlayer p) {
        for (Siege s : SIEGES) {
            if (s.membre(p)) {
                return s;
            }
        }
        return null;
    }

    public static List<Siege> sieges() {
        return SIEGES;
    }

    static Siege siege(Entity e) {
        if (!tient(e)) {
            return null;
        }
        for (Siege s : SIEGES) {
            if (s.a(e)) {
                return s;
            }
        }
        return null;
    }

    /** Is this one of the siege's? */
    public static boolean tient(Entity e) {
        return e != null && e.getPersistentData().contains(MARQUE);
    }

    private static int balayer(ServerLevel w) {
        List<Entity> l = new ArrayList<>();
        for (Entity e : w.getAllEntities()) {
            if (tient(e) && !(e instanceof CoeurTombe)) {
                l.add(e);
            }
        }
        for (Entity e : l) {
            Siege.cendres(w, e);
            e.discard();
        }
        return l.size();
    }

    // ------------------------------------------------------------------ what it changes around it

    /** While it is up nothing comes but what it brings. */
    @SubscribeEvent
    public static void apparition(MobSpawnEvent.FinalizeSpawn e) {
        if (e.getSpawnType() == MobSpawnType.NATURAL && e.getEntity().getType().getCategory() == MobCategory.MONSTER && levee(e.getLevel().getLevel())) {
            e.setSpawnCancelled(true);
        }
    }

    /** What a siege had left in a sleeping corner of the world goes when that corner wakes. */
    @SubscribeEvent
    public static void retour(EntityJoinLevelEvent e) {
        if (!e.loadedFromDisk() && !SIEGES.isEmpty() && e.getLevel() instanceof ServerLevel && !tient(e.getEntity()) && (dev.behemothmoon.creature.LegionBrain.legion(e.getEntity()) || e.getEntity() instanceof dev.behemothmoon.ysmera.SpectreInfernal)) {
            for (Siege s : SIEGES) {
                s.suite(e.getEntity()); // (whom the right arm calls to his side goes with him)
            }
        }
        if (e.loadedFromDisk() && e.getLevel() instanceof ServerLevel w && tient(e.getEntity()) && !(e.getEntity() instanceof CoeurTombe)) {
            Siege s = siege(e.getEntity());
            if (s == null) {
                CHASSES.add(e.getEntity());
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void mort(LivingDeathEvent e) {
        if (e.getEntity().level() instanceof ServerLevel w && tient(e.getEntity())) {
            Siege s = siege(e.getEntity());
            if (s != null) {
                s.mort(w, e.getEntity());
            }
        }
    }

    @SubscribeEvent
    public static void entree(PlayerEvent.PlayerLoggedInEvent e) {
        VUS.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void sortie(PlayerEvent.PlayerLoggedOutEvent e) {
        VUS.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void arret(ServerStoppedEvent e) {
        aube = 0;
        SIEGES.clear();
        VUS.clear();
        CHASSES.clear();
        lever = -1;
    }
}
