package dev.behemothmoon.kharzuul;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.block.StatueBlock;
import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.registry.ModCreatures;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.level.PistonEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * v2.37.0-kharzuul12 (Alexandre, 23/12) - his statue remembers him. Touched, it asks whether one wants to fight him again, and how
 * hard; those who stand near are asked too. They wake in the memory of the stone, a world made for that alone: a small room, a long
 * corridor, an arena that closes behind them and that nothing breaks. Whoever falls comes back beside the statue with all he had, but
 * his experience. Whoever wins is paid for it: the harder, the more.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Revanche extends SavedData {

    public static final ResourceKey<Level> MONDE = ResourceKey.create(Registries.DIMENSION, BehemothMoon.id("memoire"));
    /** From one arena to the next; the height of the floor. */
    private static final int ECART = 2048, SOL = 64;
    private static final double PRES = 16;
    private static final TicketType<Integer> VEILLE = TicketType.create("behemothmoon_memoire", Integer::compare);

    // ------------------------------------------------------------------ where each one came from (saved)

    private record Retour(ResourceLocation monde, double x, double y, double z, float yaw) {
    }

    private final Map<UUID, Retour> retours = new HashMap<>();

    /** v2.42.0 - what did not fit in someone's bag: it waits for him at the foot of the statue he left from. */
    private record Reste(ResourceLocation monde, BlockPos statue, List<net.minecraft.world.item.ItemStack> quoi) {
    }

    private final Map<UUID, Reste> restes = new HashMap<>();

    private static Revanche livre(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(Revanche::lire, Revanche::new, "behemothmoon_memoire");
    }

    private static Revanche lire(CompoundTag t) {
        Revanche r = new Revanche();
        for (Tag u : t.getList("Retours", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) u;
            r.retours.put(c.getUUID("Qui"), new Retour(new ResourceLocation(c.getString("Monde")), c.getDouble("X"), c.getDouble("Y"), c.getDouble("Z"), c.getFloat("Cap")));
        }
        for (Tag u : t.getList("Restes", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) u;
            List<net.minecraft.world.item.ItemStack> q = new ArrayList<>();
            c.getList("Quoi", Tag.TAG_COMPOUND).forEach(i -> q.add(net.minecraft.world.item.ItemStack.of((CompoundTag) i)));
            r.restes.put(c.getUUID("Qui"), new Reste(new ResourceLocation(c.getString("Monde")), BlockPos.of(c.getLong("Statue")), q));
        }
        return r;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        ListTag d = new ListTag();
        restes.forEach((k, v) -> {
            CompoundTag c = new CompoundTag();
            c.putUUID("Qui", k);
            c.putString("Monde", v.monde.toString());
            c.putLong("Statue", v.statue.asLong());
            ListTag q = new ListTag();
            v.quoi.forEach(i -> q.add(i.save(new CompoundTag())));
            c.put("Quoi", q);
            d.add(c);
        });
        t.put("Restes", d);
        ListTag l = new ListTag();
        retours.forEach((k, v) -> {
            CompoundTag c = new CompoundTag();
            c.putUUID("Qui", k);
            c.putString("Monde", v.monde.toString());
            c.putDouble("X", v.x);
            c.putDouble("Y", v.y);
            c.putDouble("Z", v.z);
            c.putFloat("Cap", v.yaw);
            l.add(c);
        });
        t.put("Retours", l);
        return t;
    }

    // ------------------------------------------------------------------ one fight

    private enum Etat { APPEL, COULOIR, ATTENTE, PORTE, COMBAT, FIN }

    private static final List<Combat> COMBATS = new ArrayList<>();
    /** Those to be sent back on the next tick, and why. */
    private static final Map<UUID, String> RENVOIS = new LinkedHashMap<>();
    /** He goes through because the stone wills it. */
    private static boolean passe;

    /** From the asking to the return. */
    static final class Combat {
        final int rang;
        final BlockPos centre;
        final Durete durete;
        final ServerLevel dehors;
        final BlockPos statue;
        /** Asked, not answered yet; those who said yes; those who are in there and still stand. */
        final Set<UUID> demandes = new HashSet<>(), partants = new HashSet<>(), dedans = new HashSet<>();
        /** What the players have set down: the only blocks that can be broken. */
        final Set<BlockPos> poses = new HashSet<>();
        final Lieu.Chantier chantier = new Lieu.Chantier();
        private final boolean[] vu = new boolean[3];
        Etat etat = Etat.APPEL;
        boolean bati;
        int t, premier = -1;
        KharZuul roi;
        /** v2.44.0 - not him, but the boss of another world a shard remembers (his name), and that boss once he is there. */
        String souvenir = "";
        net.minecraft.world.entity.Mob ombre;
        int calme;
        private int allumes;

        Combat(int rang, Durete durete, ServerLevel dehors, BlockPos statue) {
            this.rang = rang;
            this.centre = new BlockPos(rang * ECART, SOL, 0);
            this.durete = durete;
            this.dehors = dehors;
            this.statue = statue;
        }

        /** Whoever is to be fought is there. */
        boolean la() {
            return souvenir.isEmpty() ? roi != null && !roi.isRemoved() : ombre != null && !ombre.isRemoved();
        }

        Vec3 en(double x, double y, double z) {
            return new Vec3(centre.getX() + 0.5 + x, centre.getY() + 1 + y, centre.getZ() + 0.5 + z);
        }

        /** He has gone through his door. */
        void vaincu() {
            if (durete == Durete.CAUCHEMAR && roi != null && !roi.isAlive()) {
                MinecraftServer s = dehors.getServer();
                var a = s.getAdvancements().getAdvancement(BehemothMoon.id("kharzuul_cauchemar"));
                for (UUID u : dedans) {
                    ServerPlayer p = s.getPlayerList().getPlayer(u);
                    if (a != null && p != null) {
                        for (String k : p.getAdvancements().getOrStartProgress(a).getRemainingCriteria()) {
                            p.getAdvancements().award(a, k);
                        }
                    }
                }
            }
            etat = Etat.FIN;
            t = 0;
        }

        private List<ServerPlayer> presents(MinecraftServer s, ServerLevel w) {
            List<ServerPlayer> l = new ArrayList<>();
            for (UUID u : dedans) {
                ServerPlayer p = s.getPlayerList().getPlayer(u);
                if (p != null && p.level() == w && p.isAlive()) {
                    l.add(p);
                }
            }
            return l;
        }
    }

    static Combat de(Player p) {
        for (Combat c : COMBATS) {
            if (c.dedans.contains(p.getUUID())) {
                return c;
            }
        }
        return null;
    }

    private static Combat ici(Level l, BlockPos p) {
        if (l.dimension() != MONDE) {
            return null;
        }
        for (Combat c : COMBATS) {
            if (Math.abs(p.getX() - c.centre.getX()) < ECART / 2) {
                return c;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ the statue asks

    /** Someone has touched a statue. */
    public static void demander(ServerPlayer p, BlockPos statue) {
        if (p.level().dimension() == MONDE) {
            Combat c = de(p);
            if (c == null || (c.etat == Etat.COULOIR || c.etat == Etat.ATTENTE) || p.isCreative()) {
                page(p, new Page(Page.RENTRER, statue, "", (byte) 1, 0));
            }
            return;
        }
        for (Combat c : COMBATS) {
            if (c.etat == Etat.APPEL && c.demandes.contains(p.getUUID())) {
                return;
            }
        }
        p.level().playSound(null, statue, son("pierre"), SoundSource.BLOCKS, 1.0F, 0.7F);
        page(p, new Page(Page.DEMANDE, statue, "", (byte) 1, 0, dev.behemothmoon.fusion.Souvenirs.enMain(p)));
    }

    /** What a player has answered on his screen. */
    private static void repondre(ServerPlayer p, Choix m) {
        switch (m.quoi) {
            case Choix.PARTIR -> partir(p, m.statue, Durete.de(Mth.clamp(m.durete, 1, 3)));
            case Choix.OUI, Choix.NON -> {
                for (Combat c : COMBATS) {
                    if (c.etat == Etat.APPEL && c.demandes.remove(p.getUUID()) && m.quoi == Choix.OUI) {
                        c.partants.add(p.getUUID());
                        page(p, new Page(Page.DEPART, c.statue, "", (byte) c.durete.ordinal(), 0));
                    }
                }
            }
            case Choix.RENTRER -> {
                Combat c = de(p);
                if (p.level().dimension() == MONDE && (c == null || (c.etat == Etat.COULOIR || c.etat == Etat.ATTENTE) || p.isCreative())) {
                    RENVOIS.put(p.getUUID(), "rentre");
                }
            }
            default -> {
            }
        }
    }

    private static void partir(ServerPlayer p, BlockPos statue, Durete d) {
        MinecraftServer s = p.server;
        ServerLevel w = s.getLevel(MONDE);
        if (w == null || !p.isAlive() || p.isSpectator() || p.level().dimension() == MONDE || p.distanceToSqr(statue.getCenter()) > 12 * 12 || !(p.level().getBlockState(statue).getBlock() instanceof StatueBlock)) {
            return;
        }
        for (Combat c : COMBATS) {
            if (c.partants.contains(p.getUUID()) || c.dedans.contains(p.getUUID())) {
                return;
            }
        }
        String souvenir = dev.behemothmoon.fusion.Souvenirs.enMain(p);
        if (!souvenir.isEmpty() && !p.getAbilities().instabuild) { // (a heliorite wakes it)
            int at = p.getInventory().findSlotMatchingItem(new net.minecraft.world.item.ItemStack(dev.behemothmoon.fusion.Fusions.objet("heliorite")));
            if (at < 0) {
                p.displayClientMessage(Component.translatable("behemothmoon.fusion.eclat.prix").withStyle(ChatFormatting.RED), false);
                return;
            }
            p.getInventory().getItem(at).shrink(1);
        }
        int rang = 0;
        for (boolean pris = true; pris; ) {
            pris = false;
            for (Combat c : COMBATS) {
                if (c.rang == rang) {
                    pris = true;
                    rang++;
                    break;
                }
            }
        }
        Combat c = new Combat(rang, d, p.serverLevel(), statue);
        c.souvenir = souvenir;
        c.partants.add(p.getUUID());
        COMBATS.add(c);
        page(p, new Page(Page.DEPART, statue, "", (byte) d.ordinal(), 0));
        for (ServerPlayer q : p.serverLevel().players()) {
            if (q != p && q.isAlive() && !q.isSpectator() && q.distanceToSqr(statue.getCenter()) < PRES * PRES && de(q) == null) {
                c.demandes.add(q.getUUID());
                page(q, new Page(Page.INVITE, statue, p.getGameProfile().getName(), (byte) d.ordinal(), 260, souvenir));
            }
        }
        KharZuul.note("revanche " + d.nom + ", demandes " + c.demandes.size());
    }

    // ------------------------------------------------------------------ tick by tick

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer s = e.getServer();
        payer(s);
        if (!RENVOIS.isEmpty()) {
            Map<UUID, String> l = new LinkedHashMap<>(RENVOIS);
            RENVOIS.clear();
            l.forEach((u, quoi) -> {
                ServerPlayer p = s.getPlayerList().getPlayer(u);
                if (p != null) {
                    rendre(p, quoi);
                }
            });
        }
        ServerLevel w = s.getLevel(MONDE);
        if (w == null) {
            return;
        }
        for (Combat c : new ArrayList<>(COMBATS)) {
            c.t++;
            try {
                vivre(s, w, c);
            } catch (RuntimeException x) {
                BehemothMoon.LOGGER.error("[Behemoon] the memory of the stone", x);
                finir(s, w, c, "rentre");
            }
        }
    }

    private static void vivre(MinecraftServer s, ServerLevel w, Combat c) {
        if (c.etat == Etat.APPEL) {
            if (!c.bati) {
                c.bati = c.chantier.avancer(w, c.centre, 14_000_000L);
                if (c.bati) {
                    KharZuul.note("revanche batie, " + c.chantier.poses + " blocs, " + c.t + " ticks");
                }
            }
            if (c.t > 270) {
                c.demandes.clear();
            }
            if (c.bati && c.demandes.isEmpty() && c.t > 34) {
                entrer(s, w, c);
            }
            return;
        }
        List<ServerPlayer> l = c.presents(s, w);
        for (UUID u : new ArrayList<>(c.dedans)) {
            ServerPlayer p = s.getPlayerList().getPlayer(u);
            if (p == null || p.level() != w && !RENVOIS.containsKey(u)) {
                c.dedans.remove(u); // (gone: his way back is kept if he only left the game)
                if (p != null) {
                    livre(s).retours.remove(u);
                    livre(s).setDirty();
                }
            }
        }
        if (l.isEmpty()) {
            finir(s, w, c, "rentre");
            return;
        }
        switch (c.etat) {
            case COULOIR -> couloir(w, c, l);
            case ATTENTE -> attente(w, c, l);
            case PORTE -> porte(w, c, l);
            case COMBAT -> {
                if (!c.souvenir.isEmpty()) {
                    ombre(w, c, l);
                } else if (!c.la()) {
                    c.vaincu(); // (taken away by a command: they go home)
                }
            }
            case FIN -> {
                if (c.t == 170) {
                    for (ServerPlayer p : l) {
                        page(p, new Page(Page.DEPART, c.statue, "", (byte) 0, 0));
                    }
                }
                if (c.t > 200) {
                    finir(s, w, c, "victoire");
                    return;
                }
            }
            default -> {
            }
        }
        if (c.t % 20 == 1) {
            dire(w, c);
        }
        if (c.t % 5 == 0) {
            retenir(c, l);
        }
    }

    /** All those who said yes, in the small room. */
    private static void entrer(MinecraftServer s, ServerLevel w, Combat c) {
        List<ServerPlayer> l = new ArrayList<>();
        for (UUID u : c.partants) {
            ServerPlayer p = s.getPlayerList().getPlayer(u);
            if (p != null && p.isAlive() && p.level().dimension() != MONDE) {
                l.add(p);
            }
        }
        if (l.isEmpty()) {
            COMBATS.remove(c);
            return;
        }
        Revanche r = livre(s);
        int i = 0;
        for (ServerPlayer p : l) {
            r.retours.put(p.getUUID(), new Retour(p.level().dimension().location(), p.getX(), p.getY(), p.getZ(), p.getYRot()));
            c.dedans.add(p.getUUID());
            Vec3 o = c.en(l.size() == 1 ? 0 : 1.6 * (i % 4) - 2.4, 0, Lieu.SALLE + 1.5 * (i / 4));
            i++;
            aller(p, w, o, 0, 0);
            p.fallDistance = 0;
            titre(p, 12, 60, 20, (c.souvenir.isEmpty() ? Component.translatable("behemothmoon.revanche.titre") : nom(c.souvenir)).withStyle(x -> x.withColor(c.durete.nomEn())), Component.translatable("behemothmoon.revanche.dur." + c.durete.nom).withStyle(x -> x.withColor(c.durete.motEn())));
            p.playNotifySound(son("porte_ferme"), SoundSource.HOSTILE, 0.8F, 0.7F);
        }
        r.setDirty();
        // (the middle of the arena stays awake as long as the fight lasts, however far from it one stands)
        w.getChunkSource().addRegionTicket(VEILLE, new ChunkPos(c.centre), 4, c.rang);
        c.etat = Etat.COULOIR;
        c.t = 0;
        dire(w, c);
        KharZuul.note("revanche " + c.durete.nom + ", dans la salle : " + l.size());
    }

    /** What they see takes the colour of the fight they have asked for, before he is even there. */
    private static void dire(ServerLevel w, Combat c) {
        Sorts.envoyer(w, c.en(0, 0, -60), Sorts.NIVEAU, c.durete.ordinal());
    }

    /** He waits on his throne, at the other end. */
    private static void asseoir(ServerLevel w, Combat c) {
        if (!c.souvenir.isEmpty()) {
            var t = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(c.souvenir));
            if (t != null && t.create(w) instanceof net.minecraft.world.entity.Mob m) {
                m.moveTo(c.centre.getX() + 0.5, c.centre.getY() + 1, c.centre.getZ() + 0.5, 180, 0);
                m.finalizeSpawn(w, w.getCurrentDifficultyAt(c.centre), MobSpawnType.EVENT, null, null);
                m.setYRot(180);
                m.yBodyRot = m.yHeadRot = 180;
                m.setPersistenceRequired();
                m.setNoAi(true); // (he waits, as the king does, until someone touches him)
                m.setInvulnerable(true);
                if (w.addFreshEntity(m)) {
                    c.ombre = m;
                    KharZuul.note("souvenir : " + c.souvenir + " est la, vie " + m.getMaxHealth());
                }
            } else {
                c.vaincu();
            }
            return;
        }
        var type = ModCreatures.TYPES.get("khar_zuul");
        if (type != null && type.get().create(w) instanceof KharZuul k) {
            k.combat = c;
            k.moveTo(c.centre.getX() + 0.5, c.centre.getY() + 1, c.centre.getZ() + 0.5, 180, 0);
            k.finalizeSpawn(w, w.getCurrentDifficultyAt(c.centre), MobSpawnType.EVENT, null, null);
            k.setYRot(180);
            k.yBodyRot = k.yHeadRot = 180;
            k.durcir(c.durete);
            k.sleepAt(c.centre);
            if (w.addFreshEntity(k)) {
                c.roi = k;
                KharZuul.note("il est la, " + k.etat() + ", " + c.t + " ticks");
            }
        }
    }

    /** The braziers light up as they walk; his voice comes with them. */
    private static void couloir(ServerLevel w, Combat c, List<ServerPlayer> l) {
        if (!c.la() && c.t % 5 == 0 && w.isPositionEntityTicking(c.centre)) {
            asseoir(w, c);
        }
        double loin = -1000;
        int dans = 0;
        for (ServerPlayer p : l) {
            double z = p.getZ() - c.centre.getZ() - 0.5;
            loin = Math.max(loin, z);
            dans += z > -41 ? 1 : 0;
        }
        List<Lieu.Eveil> feux = Lieu.nef(c.durete == Durete.CAUCHEMAR);
        while (c.allumes < feux.size() && feux.get(c.allumes).z() < loin + 9) {
            eveiller(w, c, feux.get(c.allumes), 0.5, 4.4, 18);
            for (BlockPos q : feux.get(c.allumes).feux()) {
                w.playSound(null, c.centre.offset(q), SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.8F, 0.6F + 0.03F * c.allumes);
            }
            c.allumes++;
        }
        double[] seuils = {Lieu.FOND + 8, Lieu.FOND + 32, -50};
        for (int i = 0; i < 3; i++) {
            if (!c.vu[i] && loin > seuils[i]) {
                c.vu[i] = true;
                if (i < 2 && c.souvenir.isEmpty()) {
                    parole(l, "revanche_couloir_" + (i + 1)); // (words only: Alexandre, 26/12, no voice)
                }
            }
        }
        if (dans > 0 && c.premier < 0) {
            c.premier = c.t;
        }
        if (c.la() && dans > 0) {
            c.etat = Etat.ATTENTE;
            c.t = 0;
        }
    }

    /**
     * v2.42.0 (Alexandre, 27/12: "on peut pas trop explorer ... faut qu'on interagisse avec lui"): the arena lights up, he stays on his throne and
     * the way back stays open. Nothing begins before one of them goes and touches him.
     */
    private static void attente(ServerLevel w, Combat c, List<ServerPlayer> l) {
        if (c.t >= 4 && c.t < 4 + 9 * 6 && (c.t - 4) % 9 == 0) {
            foyers(w, c, (c.t - 4) / 9);
        }
        if (c.t == 70 && c.souvenir.isEmpty()) {
            parole(l, "revanche_" + c.durete.nom);
        }
        if (c.t > 150 && c.t % 40 == 0) {
            for (ServerPlayer p : l) {
                p.displayClientMessage((c.souvenir.isEmpty() ? Component.translatable("behemothmoon.revanche.attente") : Component.translatable("behemothmoon.fusion.eclat.attente", nom(c.souvenir))).withStyle(x -> x.withColor(c.durete.motEn())), true);
            }
        }
        if (!c.la()) {
            c.vaincu();
        }
    }

    static net.minecraft.network.chat.MutableComponent nom(String souvenir) {
        var t = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(souvenir));
        return t == null ? Component.literal(souvenir) : t.getDescription().copy();
    }

    // ------------------------------------------------------------------ v2.44.0: the boss of another world

    /** The fight goes on: he stays in the arena; it is over when no boss has stood in it for two seconds. */
    private static void ombre(ServerLevel w, Combat c, List<ServerPlayer> l) {
        if (c.la() && c.ombre.isAlive()) {
            c.calme = 0;
            double x = c.ombre.getX() - c.centre.getX() - 0.5, y = c.ombre.getY() - c.centre.getY(), z = c.ombre.getZ() - c.centre.getZ() - 0.5;
            if (c.t % 5 == 0 && (y < -2 || y > Lieu.HAUT + 24 || x * x + z * z > 46 * 46)) {
                c.ombre.teleportTo(c.centre.getX() + 0.5, c.centre.getY() + 1.2, c.centre.getZ() + 0.5);
                c.ombre.setDeltaMovement(Vec3.ZERO);
            }
            if (c.t % 20 == 0 && c.ombre.getTarget() == null) {
                l.stream().filter(KharZuul::combattant).min(java.util.Comparator.comparingDouble(p -> p.distanceToSqr(c.ombre))).ifPresent(c.ombre::setTarget);
            }
            return;
        }
        if (++c.calme % 10 == 0) { // (some die to come back under another shape)
            for (var m : w.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(c.centre).inflate(60, 60, 60), m -> m != c.ombre && m.isAlive() && dev.behemothmoon.fusion.Souvenirs.boss(m))) {
                c.ombre = m;
                c.calme = 0;
                return;
            }
        }
        if (c.calme < 40) {
            return;
        }
        for (ServerPlayer p : l) {
            // (by his life, and never a way to get rich: 1500, 3000 or 6000 points for the Wither)
            DUS.add(new Du(p.getUUID(), (int) Math.min(30_000, (c.ombre == null ? 100 : c.ombre.getMaxHealth()) * (c.durete == Durete.CAUCHEMAR ? 20 : c.durete == Durete.DIFFICILE ? 10 : 5)), 0));
            titre(p, 8, 70, 20, nom(c.souvenir).withStyle(x -> x.withColor(c.durete.nomEn())), Component.translatable("behemothmoon.fusion.eclat.vaincu").withStyle(x -> x.withColor(c.durete.motEn())));
            dev.behemothmoon.advancement.ModTriggers.award(p, "souvenir");
        }
        KharZuul.note("souvenir vaincu : " + c.souvenir + " en " + c.t + " ticks");
        c.vaincu();
    }

    /** What he has left on the ground when the place closes: to the one who held the shard; what does not fit, by the statue. */
    private static void ramasser(MinecraftServer s, ServerLevel w, Combat c, AABB la) {
        ServerPlayer p = null;
        for (UUID u : c.partants) {
            ServerPlayer x = s.getPlayerList().getPlayer(u);
            p = p == null && x != null && c.dedans.contains(u) ? x : p;
        }
        if (p == null) {
            return;
        }
        List<net.minecraft.world.item.ItemStack> trop = new ArrayList<>();
        for (var i : w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, la)) {
            net.minecraft.world.item.ItemStack reste = net.minecraftforge.items.ItemHandlerHelper.insertItemStacked(new net.minecraftforge.items.wrapper.PlayerMainInvWrapper(p.getInventory()), i.getItem().copy(), false);
            if (!reste.isEmpty()) {
                trop.add(reste);
            }
            i.discard();
        }
        if (!trop.isEmpty()) {
            p.sendSystemMessage(Component.translatable("behemothmoon.kharzuul.butin.plein").withStyle(ChatFormatting.GOLD));
            garder(s, p.getUUID(), c, trop);
        }
    }

    private static void garder(MinecraftServer s, UUID u, Combat c, List<net.minecraft.world.item.ItemStack> trop) {
        livre(s).restes.merge(u, new Reste(c.dehors.dimension().location(), c.statue, trop), (a, b) -> {
            List<net.minecraft.world.item.ItemStack> l = new ArrayList<>(a.quoi);
            l.addAll(b.quoi);
            return new Reste(b.monde, b.statue, l);
        });
        livre(s).setDirty();
    }

    private static Combat souvenir(Entity e) {
        Combat c = e.level().isClientSide ? null : ici(e.level(), e.blockPosition());
        return c == null || c.souvenir.isEmpty() ? null : c;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void parler(PlayerInteractEvent.EntityInteract e) {
        reveiller(e.getEntity(), e.getTarget());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void frapper(net.minecraftforge.event.entity.player.AttackEntityEvent e) {
        reveiller(e.getEntity(), e.getTarget());
    }

    private static void reveiller(Player j, Entity x) {
        Combat c = x.level().dimension() == MONDE && j instanceof ServerPlayer ? souvenir(x) : null;
        if (c == null) {
            return;
        }
        if (x instanceof net.minecraftforge.entity.PartEntity<?> q) {
            x = q.getParent();
        }
        if (x == c.ombre && c.etat == Etat.ATTENTE && c.dedans.contains(j.getUUID()) && c.t >= 20) {
            fermer(c, (ServerPlayer) j);
        }
    }

    /** As hard as was asked: his blows, and what is left of theirs. Nothing hurts before he is woken. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void peser(net.minecraftforge.event.entity.living.LivingHurtEvent e) {
        Combat c = e.getEntity().level().dimension() == MONDE ? souvenir(e.getEntity()) : null;
        if (c == null) {
            return;
        }
        Entity par = e.getSource().getEntity();
        if (e.getEntity() instanceof Player) {
            if (par != null && !(par instanceof Player)) {
                if (c.etat != Etat.COMBAT) {
                    e.setCanceled(true);
                } else {
                    e.setAmount((float) (e.getAmount() * c.durete.degats));
                }
            }
        } else if (e.getEntity() == c.ombre && par instanceof Player) {
            e.setAmount((float) (e.getAmount() * c.durete.subi));
        }
    }

    /** What he leaves: as in his own world; half as much again when hard, twice in the nightmare. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void leguer(net.minecraftforge.event.entity.living.LivingDropsEvent e) {
        Combat c = e.getEntity().level().dimension() == MONDE ? souvenir(e.getEntity()) : null;
        if (c == null || e.getEntity() != c.ombre) {
            return;
        }
        float k = c.durete == Durete.CAUCHEMAR ? 1 : c.durete == Durete.DIFFICILE ? 0.5F : 0;
        List<net.minecraft.world.entity.item.ItemEntity> plus = new ArrayList<>();
        for (var i : e.getDrops()) {
            i.setUnlimitedLifetime();
            if (e.getEntity().getRandom().nextFloat() < k) {
                var j = new net.minecraft.world.entity.item.ItemEntity(i.level(), i.getX(), i.getY(), i.getZ(), i.getItem().copy());
                j.setUnlimitedLifetime();
                plus.add(j);
            }
        }
        e.getDrops().addAll(plus);
        KharZuul.note("souvenir, butin : " + e.getDrops().stream().map(i -> i.getItem().toString()).toList());
    }

    /** The stone does not break for him either. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void ronger(net.minecraftforge.event.entity.living.LivingDestroyBlockEvent e) {
        if (e.getEntity().level().dimension() == MONDE && souvenir(e.getEntity()) != null && !pose(e.getEntity().level(), e.getPos())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void ravager(net.minecraftforge.event.entity.EntityMobGriefingEvent e) {
        if (e.getEntity() != null && e.getEntity().level().dimension() == MONDE && souvenir(e.getEntity()) != null) {
            e.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
        }
    }

    /** Someone has touched him, in the memory of the stone: the way closes, and he rises. */
    static boolean toucher(KharZuul k, ServerPlayer p) {
        Combat c = k.combat;
        if (c == null || c.etat != Etat.ATTENTE || !c.dedans.contains(p.getUUID()) || c.t < 20) {
            return false;
        }
        fermer(c, p);
        return true;
    }

    private static void fermer(Combat c, ServerPlayer p) {
        MinecraftServer s = p.server;
        for (ServerPlayer x : c.presents(s, p.serverLevel())) {
            if (x.getZ() - c.centre.getZ() - 0.5 <= -41) {
                aller(x, p.serverLevel(), c.en(0, 0, -38), 0, 0); // (he was still in the corridor)
            }
        }
        c.etat = Etat.PORTE;
        c.t = 0;
        KharZuul.note("revanche : " + p.getGameProfile().getName() + " l'a touche");
    }

    private static void foyers(ServerLevel w, Combat c, int i) {
        Lieu.Eveil e = Lieu.arene(c.durete == Durete.CAUCHEMAR).get(i);
        eveiller(w, c, e, 1.5, 11, 26);
        for (BlockPos q : e.feux()) {
            w.playSound(null, c.centre.offset(q), SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 4.0F, 0.5F + 0.04F * i);
        }
    }

    /** A pair of fires wakes: a jet of his own fire, and what it leaves burning. */
    private static void eveiller(ServerLevel w, Combat c, Lieu.Eveil e, double rayon, double haut, int duree) {
        e.blocs().forEach((p, s) -> w.setBlock(c.centre.offset(p), s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS));
        for (BlockPos p : e.feux()) {
            Sorts.envoyer(w, Vec3.atBottomCenterOf(c.centre.offset(p)).add(0, 0.35, 0), Sorts.COLONNE, rayon, haut, 0, duree);
        }
    }

    /** Whether the fire that burns there is one of the arena's (for what is drawn over it). */
    public static List<BlockPos> foyers(double x) {
        BlockPos c = new BlockPos((int) Math.round(x / ECART) * ECART, SOL, 0);
        List<BlockPos> l = new ArrayList<>();
        for (BlockPos p : FOYERS) {
            l.add(c.offset(p));
        }
        return l;
    }

    private static final List<BlockPos> FOYERS = Lieu.foyers();

    /** The way closes from the top down; the fires of the arena wake one after the other, round to him; he speaks; he rises. */
    private static void porte(ServerLevel w, Combat c, List<ServerPlayer> l) {
        if (c.t <= 27 && c.t % 3 == 0) {
            int y = 10 - c.t / 3;
            for (BlockPos p : Lieu.rangee(y)) {
                w.setBlock(c.centre.offset(p), Lieu.porte(p), Block.UPDATE_ALL);
            }
            w.playSound(null, c.centre.offset(0, y, Lieu.PORTE), SoundEvents.DEEPSLATE_BRICKS_PLACE, SoundSource.BLOCKS, 3.0F, 0.5F);
        }
        if (c.t == 28) {
            w.playSound(null, c.centre.offset(0, 2, Lieu.PORTE), son("poing"), SoundSource.HOSTILE, 3.0F, 0.7F);
        }
        if (c.t == 50) {
            if (!c.la()) {
                c.vaincu();
                return;
            }
            if (!c.souvenir.isEmpty()) {
                c.ombre.setNoAi(false);
                c.ombre.setInvulnerable(false);
                c.ombre.invulnerableTime = 0;
                c.etat = Etat.COMBAT;
                c.t = 0;
                w.playSound(null, c.centre, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 2.0F, 0.7F);
                return;
            }
            ServerPlayer p = null;
            for (ServerPlayer x : l) {
                p = p == null || KharZuul.combattant(x) && !KharZuul.combattant(p) || x.distanceToSqr(c.roi) < p.distanceToSqr(c.roi) && KharZuul.combattant(x) ? x : p;
            }
            c.roi.audience().leverPour(p, true);
            for (ServerPlayer x : l) {
                if (x != p) {
                    Audience.envoyer(x, new Audience.Parole(c.roi.getId(), "", List.of(), (byte) 3));
                }
            }
            c.etat = Etat.COMBAT;
            c.t = 0;
        }
    }

    /** Nobody leaves the place on his own legs, wings or pearls. */
    private static void retenir(Combat c, List<ServerPlayer> l) {
        for (ServerPlayer p : l) {
            if (p.isCreative() || p.isSpectator()) {
                continue;
            }
            double x = p.getX() - c.centre.getX() - 0.5, y = p.getY() - c.centre.getY(), z = p.getZ() - c.centre.getZ() - 0.5;
            if ((c.etat == Etat.COULOIR || c.etat == Etat.ATTENTE)) {
                if (y < -3 || !Lieu.dedans(Mth.floor(x + 0.5), Mth.floor(z + 0.5))) {
                    aller(p, p.serverLevel(), c.en(0, 0, Lieu.SALLE), 0, 0);
                    p.fallDistance = 0;
                }
            } else if (y < -1 || y > Lieu.HAUT + 24 || x * x + z * z > 47.6 * 47.6) {
                double r = Math.max(1, Math.sqrt(x * x + z * z));
                aller(p, p.serverLevel(), c.en(x / r * 40, 0, z / r * 40), p.getYRot(), p.getXRot());
                p.setDeltaMovement(Vec3.ZERO);
                p.fallDistance = 0;
            }
        }
    }

    /** It is over: everyone goes home, and the place is as it was (the next pass puts its stones back). */
    private static void finir(MinecraftServer s, ServerLevel w, Combat c, String quoi) {
        COMBATS.remove(c);
        w.getChunkSource().removeRegionTicket(VEILLE, new ChunkPos(c.centre), 4, c.rang);
        for (UUID u : c.dedans) {
            RENVOIS.put(u, quoi);
        }
        AABB la = new AABB(c.centre).inflate(200, 120, 200);
        if (c.roi != null && !c.roi.isRemoved()) {
            c.roi.congedier();
            c.roi.discard();
        }
        if (!c.souvenir.isEmpty() && quoi.equals("victoire")) {
            ramasser(s, w, c, la);
        }
        for (Entity x : w.getEntities((Entity) null, la, x -> !(x instanceof Player))) {
            x.discard();
        }
        KharZuul.note("revanche finie : " + quoi);
    }

    // ------------------------------------------------------------------ the way back

    private static void aller(ServerPlayer p, ServerLevel w, Vec3 o, float yaw, float pitch) {
        passe = true;
        try {
            p.stopRiding();
            boolean ailleurs = p.level() != w;
            // (v2.42.0: from a statue that stands on Behemoon, and back to it, the guard of the moon must know that this way is ours)
            dev.behemothmoon.world.BifrostTravel.carry(p, w, o, yaw, pitch);
            if (ailleurs) {
                // (what the game forgets to tell the player's screen when he changes worlds this way)
                p.giveExperiencePoints(0);
                p.onUpdateAbilities();
                for (var x : p.getActiveEffects()) {
                    p.connection.send(new net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket(p.getId(), x));
                }
            }
        } finally {
            passe = false;
        }
    }

    private static void rendre(ServerPlayer p, String quoi) {
        if (p.level().dimension() != MONDE) {
            return;
        }
        Revanche r = livre(p.server);
        Retour v = r.retours.remove(p.getUUID());
        r.setDirty();
        for (Combat c : COMBATS) {
            c.dedans.remove(p.getUUID());
        }
        ServerLevel w = v == null ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, v.monde));
        if (w == null) {
            w = p.server.overworld();
            BlockPos q = w.getSharedSpawnPos();
            v = new Retour(w.dimension().location(), q.getX() + 0.5, w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, q.getX(), q.getZ()), q.getZ() + 0.5, 0);
        }
        aller(p, w, new Vec3(v.x, v.y, v.z), v.yaw, 0);
        p.fallDistance = 0;
        p.clearFire();
        Reste q = r.restes.remove(p.getUUID());
        if (q != null) {
            ServerLevel la = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, q.monde));
            Vec3 pied = Vec3.atBottomCenterOf(q.statue);
            // (before the statue, on the side he comes back to)
            Vec3 vers = la == w ? p.position().subtract(pied).multiply(1, 0, 1) : Vec3.ZERO;
            deposer(la == null ? w : la, la == null ? p.position() : pied.add(vers.length() < 0.1 ? Vec3.ZERO : vers.normalize().scale(Math.min(4, vers.length()))).add(0, 0.6, 0), p, q.quoi);
            r.setDirty();
        }
        if (quoi.startsWith("mort")) {
            titre(p, 6, 60, 24, (quoi.length() > 5 ? Component.translatable("behemothmoon.fusion.eclat.mort", nom(quoi.substring(5))) : Component.translatable("behemothmoon.revanche.mort")).withStyle(ChatFormatting.DARK_RED), Component.translatable("behemothmoon.revanche.mort.2").withStyle(ChatFormatting.GRAY));
        }
        KharZuul.note("revanche, retour : " + quoi);
    }

    private static void titre(ServerPlayer p, int a, int b, int c, Component t, Component s) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(a, b, c));
        p.connection.send(new ClientboundSetSubtitleTextPacket(s));
        p.connection.send(new ClientboundSetTitleTextPacket(t));
    }

    private static void parole(List<ServerPlayer> l, String cle) {
        KharZuul.note("dit " + cle);
        for (ServerPlayer p : l) {
            Audience.envoyer(p, new Audience.Parole(0, cle, List.of(), (byte) 4));
        }
    }

    private static SoundEvent son(String nom) {
        SoundEvent s = net.minecraftforge.registries.ForgeRegistries.SOUND_EVENTS.getValue(BehemothMoon.id("creature.khar_zuul." + nom));
        return s == null ? SoundEvents.DEEPSLATE_BREAK : s;
    }

    // ------------------------------------------------------------------ what he is worth

    /** What is left to give: to whom, points, levels, over how long. */
    private static final class Du {
        final UUID qui;
        int points, niveaux, reste = 100;

        Du(UUID qui, int points, int niveaux) {
            this.qui = qui;
            this.points = points;
            this.niveaux = niveaux;
        }
    }

    private static final List<Du> DUS = new ArrayList<>();

    /** Each of those who beat him receives the whole of it: it falls from where his door was, and goes to them for five seconds. */
    static void recompenser(ServerLevel w, List<UUID> qui, Durete d, Vec3 ou, @org.jetbrains.annotations.Nullable Combat c, Vec3 statue) {
        int n = 0;
        for (UUID u : qui) {
            if (w.getServer().getPlayerList().getPlayer(u) != null) {
                DUS.add(new Du(u, d.points, d.niveaux));
                ServerPlayer p = w.getServer().getPlayerList().getPlayer(u);
                List<net.minecraft.world.item.ItemStack> trop = new ArrayList<>();
                laisser(w, p, d, trop);
                if (!trop.isEmpty()) {
                    p.sendSystemMessage(Component.translatable("behemothmoon.kharzuul.butin.plein").withStyle(ChatFormatting.GOLD));
                    if (c != null) {
                        garder(w.getServer(), u, c, trop);
                    } else {
                        deposer(w, statue.add(0, 0.6, 0), p, trop);
                    }
                }
                n++;
            }
        }
        KharZuul.note("experience " + d.nom + " : " + (d.niveaux > 0 ? d.niveaux + " niveaux" : d.points + " points") + " a " + n + " joueurs");
        for (int i = 0; i < 70 && n > 0; i++) {
            ExperienceOrb o = new ExperienceOrb(w, ou.x + (w.random.nextDouble() - 0.5) * 5, ou.y + w.random.nextDouble() * 9, ou.z + (w.random.nextDouble() - 0.5) * 5, 10 + w.random.nextInt(80));
            o.setDeltaMovement((w.random.nextDouble() - 0.5) * 0.7, 0.25 + 0.4 * w.random.nextDouble(), (w.random.nextDouble() - 0.5) * 0.7);
            w.addFreshEntity(o);
        }
    }

    private static final String DEJA = "behemothmoon_khar_zuul_butin";

    /**
     * v2.40.0 - what he leaves to this one: a table for the first victory, then one for each difficulty (loot_tables/butin/khar_zuul*). Rare,
     * and less so the harder he fights (Alexandre, 27/12). Given in hand: the place is closed a few seconds later.
     */
    public static List<net.minecraft.world.item.ItemStack> laisser(ServerLevel w, ServerPlayer p, Durete d, List<net.minecraft.world.item.ItemStack> trop) {
        net.minecraft.nbt.CompoundTag all = p.getPersistentData(), keep = all.getCompound(Player.PERSISTED_NBT_TAG);
        boolean first = d == Durete.PREMIERE && !keep.getBoolean(DEJA);
        if (first) {
            keep.putBoolean(DEJA, true);
            all.put(Player.PERSISTED_NBT_TAG, keep);
        }
        String table = "butin/khar_zuul" + (first ? "" : "_" + (d == Durete.PREMIERE ? Durete.NORMAL : d).nom);
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(w)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, p.position())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, p)
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        List<net.minecraft.world.item.ItemStack> l = new ArrayList<>();
        // (raw: what empties the other worlds' chests of Behemoon's things must not touch his)
        w.getServer().getLootData().getLootTable(BehemothMoon.id(table)).getRandomItemsRaw(new net.minecraft.world.level.storage.loot.LootContext.Builder(params).create(null), l::add);
        net.minecraft.network.chat.MutableComponent names = Component.empty();
        for (net.minecraft.world.item.ItemStack i : l) {
            names.append(names.getSiblings().isEmpty() ? "" : ", ").append(i.getDisplayName());
            // (into his bag; what does not fit is laid by the statue, never on the ground of a place that is about to close)
            net.minecraft.world.item.ItemStack reste = net.minecraftforge.items.ItemHandlerHelper.insertItemStacked(new net.minecraftforge.items.wrapper.PlayerMainInvWrapper(p.getInventory()), i.copy(), false);
            if (!reste.isEmpty()) {
                trop.add(reste);
            }
        }
        p.sendSystemMessage((l.isEmpty() ? Component.translatable("behemothmoon.kharzuul.butin.rien") : Component.translatable("behemothmoon.kharzuul.butin", names)).withStyle(x -> x.withColor(l.isEmpty() ? 0x9A8C8C : 0xFF6A5A)));
        KharZuul.note("butin " + table + " : " + l);
        return l;
    }

    /** By the statue, for him alone; it shines, and does not fade. */
    private static void deposer(ServerLevel w, Vec3 ou, ServerPlayer p, List<net.minecraft.world.item.ItemStack> l) {
        for (net.minecraft.world.item.ItemStack i : l) {
            net.minecraft.world.entity.item.ItemEntity e = new net.minecraft.world.entity.item.ItemEntity(w, ou.x, ou.y, ou.z, i.copy(), (w.random.nextDouble() - 0.5) * 0.1, 0.15, (w.random.nextDouble() - 0.5) * 0.1);
            e.setTarget(p.getUUID());
            e.setUnlimitedLifetime();
            e.setGlowingTag(true);
            e.setInvulnerable(true);
            e.setDefaultPickUpDelay();
            w.addFreshEntity(e);
        }
        KharZuul.note("butin pose : " + l + " en " + BlockPos.containing(ou).toShortString());
    }

    /** Points of experience for one player, over five seconds. */
    public static void donner(ServerPlayer p, int points) {
        DUS.add(new Du(p.getUUID(), points, 0));
    }

    private static void payer(MinecraftServer s) {
        for (int i = DUS.size() - 1; i >= 0; i--) {
            Du d = DUS.get(i);
            ServerPlayer p = s.getPlayerList().getPlayer(d.qui);
            if (p == null || d.reste <= 0) {
                DUS.remove(i);
                continue;
            }
            verser(p, d, 1);
            if (d.reste % 4 == 0) {
                p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.35F, 0.6F + 0.9F * (100 - d.reste) / 100.0F);
            }
        }
    }

    private static void verser(ServerPlayer p, Du d, int ticks) {
        int a = (int) Math.ceil((double) d.points * ticks / d.reste), b = (int) Math.ceil((double) d.niveaux * ticks / d.reste);
        d.points -= a;
        d.niveaux -= b;
        d.reste -= ticks;
        if (a > 0) {
            p.giveExperiencePoints(a);
        }
        if (b > 0) {
            p.giveExperienceLevels(b);
        }
    }

    // ------------------------------------------------------------------ the laws of the place

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void mort(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.level().dimension() != MONDE || KharZuul.ESSAI.contains(p)) {
            return;
        }
        // he does not die in there: he wakes beside the statue, with all he had but his experience
        e.setCanceled(true);
        Combat c = de(p);
        if (c != null && c.roi != null && !c.roi.isRemoved()) {
            c.roi.deuil(p);
        }
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(Math.max(14, p.getFoodData().getFoodLevel()));
        p.clearFire();
        p.invulnerableTime = 80;
        p.setExperienceLevels(0);
        p.setExperiencePoints(0);
        p.totalExperience = 0;
        RENVOIS.put(p.getUUID(), c == null || c.souvenir.isEmpty() ? "mort" : "mort " + c.souvenir);
    }

    @SubscribeEvent
    public static void revenir(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && p.level().dimension() == MONDE && de(p) == null) {
            RENVOIS.put(p.getUUID(), "rentre");
        }
    }

    @SubscribeEvent
    public static void quitter(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            for (int i = DUS.size() - 1; i >= 0; i--) {
                if (DUS.get(i).qui.equals(p.getUUID())) {
                    Du d = DUS.remove(i);
                    verser(p, d, Math.max(1, d.reste));
                }
            }
        }
    }

    @SubscribeEvent
    public static void arreter(ServerStoppedEvent e) {
        COMBATS.clear();
        RENVOIS.clear();
        DUS.clear();
    }

    /** No other way out than winning, or falling. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void voyage(EntityTravelToDimensionEvent e) {
        if (!passe && e.getEntity() instanceof ServerPlayer p && p.level().dimension() == MONDE && !p.isCreative() && !p.isSpectator() && de(p) != null) {
            e.setCanceled(true);
        }
    }

    /** He belongs to a fight, or he is only what an interrupted one has left. */
    @SubscribeEvent
    public static void paraitre(EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide && e.getLevel().dimension() == MONDE && e.getEntity() instanceof KharZuul k && k.combat == null) {
            e.setCanceled(true);
        } else if (!e.getLevel().isClientSide && e.getLevel().dimension() == MONDE && e.loadedFromDisk() && e.getEntity() instanceof net.minecraft.world.entity.Mob m && ici(e.getLevel(), m.blockPosition()) == null) {
            e.setCanceled(true); // (the same, for a boss of another world)
        }
    }

    @SubscribeEvent
    public static void naitre(MobSpawnEvent.FinalizeSpawn e) {
        if (e.getLevel().getLevel().dimension() == MONDE && (e.getSpawnType() == MobSpawnType.NATURAL || e.getSpawnType() == MobSpawnType.PATROL || e.getSpawnType() == MobSpawnType.REINFORCEMENT || e.getSpawnType() == MobSpawnType.CHUNK_GENERATION)) {
            e.setSpawnCancelled(true);
        }
    }

    private static boolean pose(Level l, BlockPos p) {
        Combat c = ici(l, p);
        return c != null && c.poses.contains(p);
    }

    /** Only what the players have set down can be taken away. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void casser(BlockEvent.BreakEvent e) {
        if (e.getLevel() instanceof ServerLevel w && w.dimension() == MONDE && !pose(w, e.getPos())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void poser(BlockEvent.EntityPlaceEvent e) {
        if (!(e.getLevel() instanceof ServerLevel w) || w.dimension() != MONDE) {
            return;
        }
        BlockPos p = e.getPos();
        Combat c = ici(w, p);
        if (c == null) {
            e.setCanceled(true);
            return;
        }
        int x = p.getX() - c.centre.getX(), y = p.getY() - c.centre.getY(), z = p.getZ() - c.centre.getZ();
        var id = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(e.getPlacedBlock().getBlock());
        if (id != null && KharZuul.TOURELLES.contains(id.getNamespace())) {
            if (e.getEntity() instanceof Player j) {
                j.displayClientMessage(Component.translatable("behemothmoon.trone.tourelle").withStyle(ChatFormatting.RED), true);
            }
            e.setCanceled(true);
        } else if (x * x + z * z > 45 * 45 || y < 1 || y > 50) {
            e.setCanceled(true);
        } else {
            c.poses.add(p.immutable());
        }
    }

    @SubscribeEvent
    public static void eclater(ExplosionEvent.Detonate e) {
        if (e.getLevel().dimension() == MONDE) {
            e.getAffectedBlocks().removeIf(p -> !pose(e.getLevel(), p));
        }
    }

    @SubscribeEvent
    public static void pousser(PistonEvent.Pre e) {
        if (e.getLevel() instanceof Level l && l.dimension() == MONDE) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void outil(BlockEvent.BlockToolModificationEvent e) {
        if (e.getLevel() instanceof Level l && l.dimension() == MONDE && !pose(l, e.getPos())) {
            e.setCanceled(true);
        }
    }

    /** No bed, no anchor set there; and nothing of the place itself answers to a hand (fires, seals, seats, gate), but his statue. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void toucher(PlayerInteractEvent.RightClickBlock e) {
        Level l = e.getLevel();
        if (l.dimension() != MONDE) {
            return;
        }
        Block b = l.getBlockState(e.getPos()).getBlock();
        if (b instanceof net.minecraft.world.level.block.BedBlock || b instanceof net.minecraft.world.level.block.RespawnAnchorBlock) {
            e.setCanceled(true);
        } else if (!l.isClientSide && !(b instanceof StatueBlock) && !pose(l, e.getPos())) {
            e.setUseBlock(net.minecraftforge.eventbus.api.Event.Result.DENY);
        }
    }

    /** For the trial on a real server: built whole, put back whole, closed, and one can walk from the room to him. */
    static String essayer(ServerLevel w) {
        BlockPos c = new BlockPos(60 * ECART, SOL, 0);
        long t = System.nanoTime();
        Lieu.Chantier a = new Lieu.Chantier(), b = new Lieu.Chantier();
        int n = 0;
        while (!a.avancer(w, c, 14_000_000L)) {
            n++;
        }
        long bati = (System.nanoTime() - t) / 1_000_000;
        for (int i = 0; i < 30; i++) {
            w.setBlock(c.offset(i - 15, 1 + i % 4, 12), net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState(), 3);
        }
        for (int y = 1; y < 10; y++) {
            for (BlockPos p : Lieu.rangee(y)) {
                w.setBlock(c.offset(p), Lieu.porte(p), 3);
            }
        }
        // closed: from the middle, through all that is empty, one never gets out
        String fuite = inonde(w, c, new BlockPos(0, 1, 5), true);
        t = System.nanoTime();
        while (!b.avancer(w, c, 1_000_000_000L)) {
        }
        String chemin = inonde(w, c, new BlockPos(0, 1, Lieu.SALLE), false);
        return "bati " + a.poses + " blocs en " + bati + " ms (" + n + " ticks) ; remis en place " + b.poses + " blocs en " + (System.nanoTime() - t) / 1_000_000 + " ms ; fermee : " + fuite + " ; chemin : " + chemin;
    }

    private static String inonde(ServerLevel w, BlockPos c, BlockPos de, boolean ferme) {
        Set<BlockPos> vus = new HashSet<>();
        java.util.ArrayDeque<BlockPos> l = new java.util.ArrayDeque<>(List.of(de));
        vus.add(de);
        while (!l.isEmpty() && vus.size() < 900_000) {
            BlockPos p = l.poll();
            int r = p.getX() * p.getX() + p.getZ() * p.getZ();
            if (ferme && (r > 50 * 50 || p.getZ() < Lieu.PORTE)) {
                return "NON, on sort en " + p.toShortString();
            }
            if (!ferme && r < 9) {
                return "oui, " + vus.size() + " cases";
            }
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                BlockPos q = p.relative(d);
                if (q.getY() < 1 || q.getY() >= (ferme ? Lieu.HAUT : 3) || vus.contains(q)) {
                    continue;
                }
                boolean libre = w.getBlockState(c.offset(q)).getCollisionShape(w, c.offset(q)).isEmpty() && (ferme || w.getBlockState(c.offset(q).above()).getCollisionShape(w, c.offset(q).above()).isEmpty());
                if (libre) {
                    vus.add(q);
                    l.add(q);
                }
            }
        }
        return ferme ? "oui" : "NON, " + vus.size() + " cases";
    }

    // ------------------------------------------------------------------ between the server and the screen

    public static void register(SimpleChannel c, int id) {
        c.registerMessage(id, Page.class, Page::encode, Page::decode, Page::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        c.registerMessage(id + 1, Choix.class, Choix::encode, Choix::decode, Choix::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    private static void page(ServerPlayer p, Page m) {
        BMNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), m);
    }

    public static void envoyer(byte quoi, BlockPos statue, int durete) {
        BMNetwork.CHANNEL.sendToServer(new Choix(quoi, statue, (byte) durete));
    }

    /** What the statue shows. qui: who invites; ticks: how long to answer. */
    public record Page(byte genre, BlockPos statue, String qui, byte durete, int ticks, String boss) {
        public static final byte DEMANDE = 0, INVITE = 1, DEPART = 2, RENTRER = 3;

        public Page(byte genre, BlockPos statue, String qui, byte durete, int ticks) {
            this(genre, statue, qui, durete, ticks, "");
        }

        void encode(FriendlyByteBuf b) {
            b.writeByte(genre);
            b.writeBlockPos(statue);
            b.writeUtf(qui, 64);
            b.writeByte(durete);
            b.writeVarInt(ticks);
            b.writeUtf(boss, 256);
        }

        static Page decode(FriendlyByteBuf b) {
            return new Page(b.readByte(), b.readBlockPos(), b.readUtf(64), b.readByte(), b.readVarInt(), b.readUtf(256));
        }

        static void handle(Page m, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.behemothmoon.client.RevancheEcran.recevoir(m)));
            ctx.get().setPacketHandled(true);
        }
    }

    public record Choix(byte quoi, BlockPos statue, byte durete) {
        public static final byte PARTIR = 0, OUI = 1, NON = 2, RENTRER = 3;

        void encode(FriendlyByteBuf b) {
            b.writeByte(quoi);
            b.writeBlockPos(statue);
            b.writeByte(durete);
        }

        static Choix decode(FriendlyByteBuf b) {
            return new Choix(b.readByte(), b.readBlockPos(), b.readByte());
        }

        static void handle(Choix m, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer p = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (p != null) {
                    repondre(p, m);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }
}
