package dev.behemothmoon.vesh;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.creature.DragonFire;
import dev.behemothmoon.creature.Duel;
import dev.behemothmoon.creature.KorvathTitan;
import dev.behemothmoon.kharzuul.Sorts;
import dev.behemothmoon.network.BMNetwork;
import dev.behemothmoon.registry.ModCreatures;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A night of Vesh for one group: whoever has beaten Khar'Zuul, and those around him. Three anchors fall and hold the moon to the ground,
 * each with its own guard; the Legion comes in waves; Khar'Zuul's fist strikes from the sky. The three broken, one of his right arms comes
 * down; beaten, the moon breaks and its heart falls. The dawn before that: nothing. Only the Titans and the dragons break blocks.
 */
public final class Siege {

    static final int RAYON = 112;
    private static final int VAGUE = 1300, CHUTE = 46;
    /** What his fist does in the middle, before the armour (three times the first version). */
    static final float POING = 240;
    /** Those of this night, against the same ones met elsewhere. */
    private static final double VIE = 0.25, FORCE = 0.20;
    /** What the last act needs at least (ticks). */
    private static final long FIN = 8400;

    /** An anchor, where it fell, its guard. */
    static final class Poste {
        final int genre;
        Vec3 lieu;
        UUID ancre;
        final Set<UUID> garde = new HashSet<>();
        /** 0: to come, 1: falling, 2: there, 3: broken. */
        int etat;
        long quand;
        int vide;

        Poste(int genre) {
            this.genre = genre;
        }
    }

    private final long numero;
    private final UUID chef;
    private final Set<UUID> membres = new HashSet<>();
    private final Set<UUID> tous = new HashSet<>();
    private final Set<UUID> vagues = new HashSet<>();
    private final Set<UUID> drakes = new HashSet<>();
    private final List<Poste> postes = new ArrayList<>();
    private final ServerBossEvent barre = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    private final RandomSource r = RandomSource.create();
    private Vec3 centre;
    private int acte = EtatVesh.ANCRES, brisees;
    private long ne = -1, brise = -1, prochaineVague, prochainPoing, total = 1;
    // the right arm
    private String bras = "";
    private long arrive = -1;
    private Vec3 descente;
    private UUID brasId;
    private int perdu;
    private boolean coeur;

    Siege(ServerPlayer p, long numero, int avancee) {
        this.numero = numero;
        chef = p.getUUID();
        centre = p.position();
        membres.add(chef);
        brisees = Mth.clamp(avancee, 0, 3);
        acte = avancee == VeshDonnees.VAINCU ? EtatVesh.GAGNE : EtatVesh.ANCRES; // (closed between the victory and the heart's fall)
        for (int i = 0; i < 3; i++) {
            Poste q = new Poste(i);
            q.etat = i < brisees ? 3 : 0;
            postes.add(q);
        }
    }

    int acte() {
        return acte;
    }

    long brise() {
        return brise;
    }

    int brisees() {
        return brisees;
    }

    boolean membre(ServerPlayer p) {
        return membres.contains(p.getUUID());
    }

    boolean concerne(ServerPlayer p) {
        return membre(p) || p.position().distanceToSqr(centre) < RAYON * RAYON;
    }

    boolean a(Entity e) {
        return tous.contains(e.getUUID());
    }

    /** For the reports. */
    public String etat() {
        return "acte " + acte + ", ancres " + brisees + "/3, siens " + tous.size() + ", vagues " + vagues.size() + ", bras " + (bras.isEmpty() ? "-" : bras) + (brasId == null ? "" : " la");
    }

    // ------------------------------------------------------------------ who is there

    private List<ServerPlayer> presents(ServerLevel w) {
        List<ServerPlayer> l = new ArrayList<>();
        for (UUID u : membres) {
            if (w.getPlayerByUUID(u) instanceof ServerPlayer p && p.isAlive() && !p.isSpectator()) {
                l.add(p);
            }
        }
        return l;
    }

    private ServerPlayer un(ServerLevel w) {
        List<ServerPlayer> l = presents(w);
        return l.isEmpty() ? null : l.get(r.nextInt(l.size()));
    }

    /** How much more there is to fight when they are several. */
    private double foule() {
        return 1 + 0.5 * (Math.max(1, membres.size()) - 1);
    }

    private void dire(ServerLevel w, Component titre, Component sous) {
        for (ServerPlayer p : presents(w)) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
            p.connection.send(new ClientboundSetSubtitleTextPacket(sous));
            p.connection.send(new ClientboundSetTitleTextPacket(titre));
        }
    }

    private void message(ServerLevel w, String cle, Object... quoi) {
        for (UUID u : membres) {
            ServerPlayer p = w.getServer().getPlayerList().getPlayer(u);
            if (p != null) {
                p.sendSystemMessage(Component.translatable("behemothmoon.vesh." + cle, quoi).withStyle(s -> s.withColor(0xE0355F).withItalic(true)));
            }
        }
    }

    static void son(ServerLevel w, Vec3 c, String quoi, float fort, float haut) {
        w.playSound(null, c.x, c.y, c.z, SoundEvent.createVariableRangeEvent(BehemothMoon.id(quoi)), SoundSource.HOSTILE, fort, haut);
    }

    static void cendres(ServerLevel w, Entity e) {
        w.sendParticles(ParticleTypes.LARGE_SMOKE, e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), 18, e.getBbWidth() / 2, e.getBbHeight() / 3, e.getBbWidth() / 2, 0.02);
        w.sendParticles(ParticleTypes.CRIMSON_SPORE, e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), 24, e.getBbWidth() / 2, e.getBbHeight() / 3, e.getBbWidth() / 2, 0.02);
    }

    // ------------------------------------------------------------------ the night, tick by tick

    void tick(ServerLevel w) {
        long t = w.getGameTime();
        if (ne < 0) {
            ne = t;
            total = Math.max(1, LuneVesh.reste(w));
            prochaineVague = t + 620;
            prochainPoing = t + 900;
            if (acte == EtatVesh.GAGNE) {
                brise = t + 50;
                VeshDonnees.de(w).avancee.forEach((u, n) -> {
                    if (n == VeshDonnees.VAINCU) {
                        membres.add(u);
                    }
                });
            } else {
                commencer(w);
            }
        }
        if ((t + numero) % 20 == 0) {
            compter(w);
        }
        for (Poste q : postes) {
            poste(w, q, t);
        }
        if (acte == EtatVesh.ANCRES || acte == EtatVesh.BRAS) {
            if (t >= prochaineVague) {
                vague(w);
                prochaineVague = t + (acte == EtatVesh.BRAS ? VAGUE * 3 / 2 : VAGUE - 150 * brisees);
            }
            if (t >= prochainPoing) {
                poing(w);
                prochainPoing = t + (acte == EtatVesh.BRAS ? 760 : 620 - 70 * brisees) + r.nextInt(260);
            }
            if (t % 4 == 0) {
                passer(w);
            }
        }
        if (acte == EtatVesh.BRAS) {
            bras(w, t);
        }
        if (acte == EtatVesh.GAGNE) {
            chute(w, t);
        }
    }

    private void commencer(ServerLevel w) {
        for (ServerPlayer p : w.players()) {
            if (!p.isSpectator() && p.position().distanceToSqr(centre) < RAYON * RAYON) {
                membres.add(p.getUUID());
            }
        }
        if (acte == EtatVesh.ANCRES && brisees < 3) {
            dire(w, Component.translatable("behemothmoon.vesh.titre").withStyle(s -> s.withColor(0xC2185B).withBold(true)), Component.translatable("behemothmoon.vesh.sous_titre").withStyle(s -> s.withColor(0xFF9BB5)));
            message(w, "ancres");
            long t = w.getGameTime();
            for (Poste q : postes) {
                q.quand = t + 80 + 55L * q.genre;
            }
        } else {
            appeler(w, w.getGameTime());
        }
        for (ServerPlayer p : presents(w)) {
            son(w, p.position(), "creature.khar_zuul.phase", 1.2F, 0.6F);
        }
    }

    /** Every second: who is here, what is left of each guard, the bar. */
    private void compter(ServerLevel w) {
        for (ServerPlayer p : w.players()) {
            if (!p.isSpectator() && !membres.contains(p.getUUID()) && p.position().distanceToSqr(centre) < RAYON * RAYON && LuneVesh.siege(p) == null) {
                membres.add(p.getUUID());
            }
        }
        for (ServerPlayer p : new ArrayList<>(barre.getPlayers())) {
            if (!membres.contains(p.getUUID()) || p.level() != w || acte >= EtatVesh.GAGNE) {
                barre.removePlayer(p);
            }
        }
        if (acte < EtatVesh.GAGNE) {
            presents(w).forEach(barre::addPlayer);
        }
        long reste = LuneVesh.reste(w);
        // v2.42.0 - her life: a quarter in each anchor, the last one in the right arm (the night that is left goes with the name: client/VeshBarre)
        float vie = 1;
        for (Poste q : postes) {
            vie -= 0.25F * (q.etat == 3 ? 1 : q.etat == 2 && q.ancre != null && w.getEntity(q.ancre) instanceof AncreVesh x ? 1 - x.vie() : 0);
        }
        if (acte == EtatVesh.BRAS) {
            vie = 0.25F * (brasId != null && w.getEntity(brasId) instanceof LivingEntity x ? Mth.clamp(x.getHealth() / x.getMaxHealth(), 0, 1) : 1);
        }
        barre.setProgress(Mth.clamp(vie, 0, 1));
        int nuit = (int) Math.round(100 * Mth.clamp(reste / (double) total, 0, 1));
        String h = String.format("%d:%02d", reste / 1200, reste / 20 % 60);
        barre.setName(acte == EtatVesh.BRAS ? Component.translatable("behemothmoon.vesh.barre.bras", brasNom(), h, nuit) : Component.translatable("behemothmoon.vesh.barre.ancres", brisees, h, nuit));
        // those the ground has swallowed count as gone
        vagues.removeIf(u -> !(w.getEntity(u) instanceof LivingEntity e) || !e.isAlive());
        for (UUID u : vagues) {
            if (w.getEntity(u) instanceof Mob m && (m.getTarget() == null || !m.getTarget().isAlive())) {
                ServerPlayer p = proche(w, m.position(), 72);
                if (p != null) {
                    m.setTarget(p.isCreative() ? null : p);
                    if (m instanceof BehemoonCreature c) {
                        c.home = p.blockPosition();
                    }
                }
            }
        }
    }

    private ServerPlayer proche(ServerLevel w, Vec3 o, double d) {
        ServerPlayer q = null;
        for (ServerPlayer p : presents(w)) {
            double l = p.position().distanceTo(o);
            if (l < d) {
                d = l;
                q = p;
            }
        }
        return q;
    }

    // ------------------------------------------------------------------ the anchors

    private void poste(ServerLevel w, Poste q, long t) {
        if (q.etat == 0 && acte == EtatVesh.ANCRES && ne >= 0 && t >= q.quand) {
            q.lieu = lieu(w, q.genre);
            if (q.lieu == null) {
                q.quand = t + 60; // (the ground there is not loaded, or it is all water: a little later)
                if (++q.vide < 12) {
                    return;
                }
                q.lieu = centre.add(r.nextInt(21) - 10, 0, r.nextInt(21) - 10);
                q.lieu = new Vec3(q.lieu.x, w.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(q.lieu.x), Mth.floor(q.lieu.z)), q.lieu.z);
            }
            q.vide = 0;
            q.etat = 1;
            q.quand = t + CHUTE;
            Sorts.envoyer(w, q.lieu, Sorts.METEORE, 3.6, CHUTE, r.nextInt(360));
            son(w, q.lieu, "creature.khar_zuul.meteore", 6.0F, 0.7F);
        } else if (q.etat == 1 && t >= q.quand) {
            q.etat = 2;
            AncreVesh a = new AncreVesh(VeshRegistre.ANCRE.get(), w);
            a.poser(q.genre, membres.size());
            a.moveTo(q.lieu.x, q.lieu.y, q.lieu.z, r.nextFloat() * 360, 0);
            marquer(a);
            w.addFreshEntity(a);
            q.ancre = a.getUUID();
            impact(w, q.lieu, 1.7);
            garde(w, q);
        } else if (q.etat == 2 && t % 20 == q.genre) {
            q.garde.removeIf(u -> w.getEntity(u) instanceof LivingEntity e && !e.isAlive());
            if (!w.isPositionEntityTicking(BlockPos.containing(q.lieu))) {
                return; // (asleep, all of them: they are still there)
            }
            q.garde.removeIf(u -> w.getEntity(u) == null);
            if (w.getEntity(q.ancre) instanceof AncreVesh a) {
                a.garder(!q.garde.isEmpty());
            } else {
                // (removed by a command, or by another mod)
                q.vide++;
                if (q.vide > 5) {
                    briser(w, q);
                }
            }
        }
    }

    private void garde(ServerLevel w, Poste q) {
        int plus = (int) Math.round(2 * (foule() - 1));
        List<String> l = new ArrayList<>();
        switch (q.genre) {
            case 0 -> {
                l.addAll(List.of("briseur_ecarlate", "legionnaire_de_ligne", "legionnaire_de_ligne", "legionnaire_de_ligne", "aiguilleur_de_sang", "briseur_ecarlate", "legionnaire_de_ligne"));
                for (int i = 0; i < plus; i++) {
                    l.add(i % 2 == 0 ? "cavalier_de_bronze" : "legionnaire_de_ligne");
                }
            }
            case 1 -> {
                l.addAll(List.of("titan_de_korvath", "molosse_de_garde_de_korvath", "molosse_de_garde_de_korvath", "cavalier_de_bronze"));
                for (int i = 0; i < plus; i++) {
                    l.add(i % 3 == 2 ? "titan_de_korvath" : "molosse_de_garde_de_korvath");
                }
            }
            default -> {
                l.addAll(List.of("graveur_des_sceaux", "legionnaire_de_ligne", "graveur_des_sceaux"));
                for (int i = 0; i < plus; i++) {
                    l.add(i % 2 == 0 ? "graveur_des_sceaux" : "aiguilleur_de_sang");
                }
                drake(w, q.lieu.add(5, 0, 5), q.garde, 1);
            }
        }
        // (Alexandre, 27/12: not enough dragons - one over each anchor, two over the last)
        drake(w, q.lieu.add(-6, 0, 0), q.garde, q.genre == 2 ? 1 : 0.6);
        for (int i = 0; i < l.size(); i++) {
            Mob m = lever(w, l.get(i), q.lieu, 3.5 + 0.35 * i, 9, 6.283 * i / l.size());
            if (m != null) {
                q.garde.add(m.getUUID());
            }
        }
    }

    /** A Drake of Vesh, after whoever is nearest. */
    private Mob drake(ServerLevel w, Vec3 c, Set<UUID> dans, double part) {
        var d = fr.behemoon.syrkha.SyrkhaModule.DRAGON.get().create(w);
        if (d == null) {
            return null;
        }
        d.moveTo(c.x, w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(c.x), Mth.floor(c.z)), c.z, r.nextFloat() * 360, 0);
        if (part < 1) {
            d.getAttribute(Attributes.MAX_HEALTH).addPermanentModifier(new AttributeModifier(UUID.fromString("5e54a1c0-0000-4e55-8000-0000000000b2"), "vesh drake", part - 1, AttributeModifier.Operation.MULTIPLY_TOTAL));
            d.setHealth(d.getMaxHealth());
        }
        if (!ajouter(w, d, dans)) {
            return null;
        }
        drakes.add(d.getUUID());
        ServerPlayer p = proche(w, c, 110);
        if (p != null && !p.isCreative()) {
            d.setTarget(p);
        }
        return d;
    }

    /** Broken by whoever struck it. */
    void brisee(ServerLevel w, AncreVesh a) {
        for (Poste q : postes) {
            if (a.getUUID().equals(q.ancre) && q.etat == 2) {
                briser(w, q);
            }
        }
    }

    private void briser(ServerLevel w, Poste q) {
        q.etat = 3;
        brisees = (int) postes.stream().filter(x -> x.etat == 3).count();
        noter(w, brisees);
        for (ServerPlayer p : presents(w)) {
            ModTriggers.award(p, "vesh_anchor");
        }
        if (brisees < 3) {
            message(w, "ancre_brisee", brisees);
        } else {
            appeler(w, w.getGameTime());
        }
    }

    private void noter(ServerLevel w, int n) {
        VeshDonnees d = VeshDonnees.de(w);
        membres.forEach(u -> d.avancee.put(u, n));
        d.setDirty();
    }

    /** A piece of open ground, flat enough, that nobody has built on, a good run from the middle. */
    private Vec3 lieu(ServerLevel w, int i) {
        double depart = (numero * 1.7 + chef.hashCode() % 628 / 100.0) + i * 2.0944;
        for (int k = 0; k < 90; k++) {
            double an = depart + (r.nextDouble() - 0.5) * (k < 45 ? 0.9 : 6.28), d = k < 60 ? 42 + r.nextDouble() * 26 : 18 + r.nextDouble() * 30;
            int x = Mth.floor(centre.x + Math.cos(an) * d), z = Mth.floor(centre.z + Math.sin(an) * d);
            if (!w.hasChunkAt(new BlockPos(x, 64, z))) {
                continue;
            }
            int y = w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            boolean bon = naturel(w.getBlockState(new BlockPos(x, y - 1, z)));
            int bas = y, haut = y;
            for (int a = -2; a <= 2 && bon; a += 2) {
                for (int b = -2; b <= 2 && bon; b += 2) {
                    int h = w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + a, z + b);
                    bas = Math.min(bas, h);
                    haut = Math.max(haut, h);
                    BlockState s = w.getBlockState(new BlockPos(x + a, h - 1, z + b));
                    bon = s.getFluidState().isEmpty() && (k > 45 || naturel(s));
                }
            }
            if (!bon || haut - bas > (k < 30 ? 2 : 4)) {
                continue;
            }
            boolean loin = true;
            Vec3 v = new Vec3(x + 0.5, y, z + 0.5);
            for (Poste q : postes) {
                loin &= q.lieu == null || q.lieu.distanceToSqr(v) > 28 * 28;
            }
            if (loin || k > 75) {
                return v;
            }
        }
        return null;
    }

    private static boolean naturel(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.SNOW) || s.is(BlockTags.ICE) || s.is(BlockTags.TERRACOTTA)
                || s.is(net.minecraft.world.level.block.Blocks.GRAVEL) || s.is(net.minecraft.world.level.block.Blocks.CLAY) || s.is(net.minecraft.world.level.block.Blocks.MOSS_BLOCK);
    }

    // ------------------------------------------------------------------ those who come

    private void marquer(Entity e) {
        e.getPersistentData().putLong(LuneVesh.MARQUE, numero);
        tous.add(e.getUUID());
    }

    /** Someone of the Legion has just come: beside the right arm, he is one of this night's. */
    void suite(Entity e) {
        if (acte == EtatVesh.BRAS && brasId != null && descente != null && !e.getUUID().equals(brasId) && e.position().distanceToSqr(descente) < 72 * 72) {
            marquer(e);
        }
    }

    private boolean ajouter(ServerLevel w, Mob m, Set<UUID> dans) {
        marquer(m);
        m.finalizeSpawn(w, w.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
        m.setPersistenceRequired();
        if (dans != null) {
            plus(m, Attributes.MAX_HEALTH, "5e54a1c0-0000-4e55-8000-0000000000b3", VIE);
            plus(m, Attributes.ATTACK_DAMAGE, "5e54a1c0-0000-4e55-8000-0000000000b4", FORCE);
            m.setHealth(m.getMaxHealth());
        }
        if (m instanceof BehemoonCreature c) {
            c.home = m.blockPosition();
        }
        if (!w.addFreshEntity(m)) {
            tous.remove(m.getUUID());
            return false;
        }
        if (dans != null) {
            dans.add(m.getUUID());
        }
        return true;
    }

    private static void plus(Mob m, net.minecraft.world.entity.ai.attributes.Attribute a, String id, double k) {
        var i = m.getAttribute(a);
        if (i != null && i.getModifier(UUID.fromString(id)) == null) {
            i.addPermanentModifier(new AttributeModifier(UUID.fromString(id), "vesh night", k, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    /** One of the Legion comes out of the ground in a column of fire, somewhere round a point. */
    private Mob lever(ServerLevel w, String id, Vec3 c, double pres, double loin, double an) {
        var type = ModCreatures.TYPES.get(id);
        BehemoonCreature m = type == null || !type.isPresent() ? null : type.get().create(w);
        if (m == null) {
            return null;
        }
        for (int k = 0; k < 30; k++) {
            double x = an + (r.nextDouble() - 0.5) * (0.4 + 0.2 * k), d = pres + r.nextDouble() * (loin - pres);
            double px = c.x + Math.cos(x) * d, pz = c.z + Math.sin(x) * d;
            if (!w.hasChunkAt(BlockPos.containing(px, 64, pz))) {
                continue;
            }
            Double y = sol(w, px, pz, c.y);
            if (y == null) {
                continue;
            }
            m.moveTo(px, y, pz, r.nextFloat() * 360, 0);
            if (!w.noCollision(m)) {
                continue;
            }
            if (ajouter(w, m, new HashSet<>())) {
                Sorts.envoyer(w, m.position(), Sorts.COLONNE, 0.7 + m.getBbWidth() * 0.45, 2.6 + m.getBbHeight(), 0, 18);
                return m;
            }
            return null;
        }
        return null;
    }

    /** The ground near a height, under the sky or not; null where there is none, or water. */
    private static Double sol(ServerLevel w, double x, double z, double y) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int bx = Mth.floor(x), bz = Mth.floor(z), by = Mth.floor(y);
        for (int k = 0; k <= 14; k++) {
            for (int s = 0; s < 2; s++) {
                int h = by + (s == 0 ? k : -k);
                p.set(bx, h - 1, bz);
                BlockState b = w.getBlockState(p);
                if (b.getFluidState().isEmpty() && b.isFaceSturdy(w, p, Direction.UP)) {
                    p.set(bx, h, bz);
                    if (w.getFluidState(p).isEmpty() && w.getBlockState(p).getCollisionShape(w, p).isEmpty()) {
                        return (double) h;
                    }
                }
            }
        }
        return null;
    }

    private void vague(ServerLevel w) {
        ServerPlayer p = un(w);
        if (p == null || LuneVesh.reste(w) < 500) {
            return;
        }
        int plafond = (int) Math.round(18 * foule());
        List<String> l = new ArrayList<>(acte == EtatVesh.BRAS ? List.of("legionnaire_de_ligne", "legionnaire_de_ligne", "legionnaire_de_ligne") : List.of("legionnaire_de_ligne", "briseur_ecarlate", "legionnaire_de_ligne", "legionnaire_de_ligne"));
        if (acte == EtatVesh.ANCRES && brisees > 0) {
            l.addAll(List.of("cavalier_de_bronze", "aiguilleur_de_sang"));
        }
        if (acte == EtatVesh.ANCRES && brisees > 1) {
            l.addAll(List.of("molosse_de_garde_de_korvath", "graveur_des_sceaux"));
        }
        int n = (int) Math.round(l.size() * foule()), venus = 0;
        double an = r.nextDouble() * 6.283;
        for (int i = 0; i < n && vagues.size() < plafond; i++) {
            Mob m = lever(w, l.get(i % l.size()), p.position(), 15, 26, an + 6.283 * i / n);
            if (m != null) {
                vagues.add(m.getUUID());
                venus++;
                if (!p.isCreative()) {
                    m.setTarget(p);
                }
            }
        }
        // from the first broken anchor on, the waves have wings; beside the right arm too
        drakes.removeIf(u -> !(w.getEntity(u) instanceof LivingEntity e) || !e.isAlive());
        if ((brisees > 0 || acte == EtatVesh.BRAS) && drakes.size() < 2 + (int) Math.round(foule() - 1)) {
            Vec3 c = p.position().add(Math.cos(an) * 34, 0, Math.sin(an) * 34);
            if (w.hasChunkAt(BlockPos.containing(c)) && drake(w, c, vagues, 0.6) != null) {
                venus++;
            }
        }
        if (venus > 0) {
            son(w, p.position(), "creature.khar_zuul.releve", 3.0F, 0.8F);
        }
        trace("vague : " + venus);
    }

    /** The Titans go through what stands in their way (Alexandre: they and the dragons, nobody else). */
    private void passer(ServerLevel w) {
        for (UUID u : tous) {
            if (w.getEntity(u) instanceof KorvathTitan m && m.isAlive() && m.getTarget() != null && (m.horizontalCollision || !m.hasLineOfSight(m.getTarget()) && m.distanceToSqr(m.getTarget()) < 24 * 24)) {
                Vec3 d = m.getTarget().position().subtract(m.position()).multiply(1, 0, 1);
                if (d.lengthSqr() > 1) {
                    d = d.normalize().scale(1.3);
                    var b = m.getBoundingBox().move(d.x, 0, d.z);
                    int n = DragonFire.plough(w, new net.minecraft.world.phys.AABB(b.minX, m.getY() + 0.05, b.minZ, b.maxX, b.maxY, b.maxZ), m, 14);
                    if (n > 0) {
                        w.playSound(null, m.blockPosition(), net.minecraft.sounds.SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 1.4F, 0.5F);
                    }
                }
            }
        }
    }

    private void poing(ServerLevel w) {
        ServerPlayer p = un(w);
        if (p == null || !w.canSeeSky(p.blockPosition().above())) {
            return;
        }
        Vec3 v = p.position().add(p.getDeltaMovement().multiply(6, 0, 6));
        Double y = sol(w, v.x, v.z, p.getY());
        if (y != null) {
            PoingDeVesh.tomber(w, new Vec3(v.x, y, v.z), null, POING);
        }
    }

    static void impact(ServerLevel w, Vec3 c, double force) {
        Sorts.envoyer(w, c, Sorts.IMPACT, force);
        BMNetwork.shake(w, c, 40, (float) (0.9 * force), 14);
        son(w, c, "creature.khar_zuul.poing", 4.0F, 0.75F);
    }

    // ------------------------------------------------------------------ the right arm

    private Component brasNom() {
        return bras.isEmpty() ? Component.literal("...") : Component.translatable("entity.behemothmoon." + bras);
    }

    private void appeler(ServerLevel w, long t) {
        acte = EtatVesh.BRAS;
        int d = r.nextInt(100);
        bras = d < 45 ? "korvath" : d < 90 ? "ysmera" : "chef_des_legions";
        String force = System.getProperty("behemothmoon.vesh.bras", "");
        bras = ModCreatures.TYPES.containsKey(force) ? force : bras;
        arrive = t + 160;
        prochaineVague = t + VAGUE;
        prochainPoing = t + 700;
        // the night does not end before the last act
        long manque = FIN - LuneVesh.reste(w);
        if (manque > 0) {
            w.setDayTime(w.getDayTime() - manque / 2);
            total = Math.max(total, FIN);
        }
        message(w, "trois_ancres");
        dire(w, Component.translatable("behemothmoon.vesh.bras").withStyle(s -> s.withColor(0xC2185B).withBold(true)), brasNom().copy().withStyle(s -> s.withColor(0xFF9BB5)));
        ServerPlayer p = un(w);
        if (p != null) {
            son(w, p.position(), "creature.khar_zuul.nuit", 4.0F, 0.6F);
        }
    }

    private void bras(ServerLevel w, long t) {
        if (brasId == null && t >= arrive) {
            ServerPlayer p = un(w);
            if (p == null) {
                arrive = t + 40;
                return;
            }
            if (descente == null) {
                for (int k = 0; k < 40 && descente == null; k++) {
                    double an = r.nextDouble() * 6.283, d = 11 + r.nextDouble() * 8;
                    double x = p.getX() + Math.cos(an) * d, z = p.getZ() + Math.sin(an) * d;
                    Double y = sol(w, x, z, p.getY());
                    if (y != null && w.noCollision(new net.minecraft.world.phys.AABB(x - 1, y, z - 1, x + 1, y + 4.2, z + 1))) {
                        descente = new Vec3(x, y, z);
                    }
                }
                if (descente == null) {
                    arrive = t + 40;
                    return;
                }
                arrive = t + CHUTE;
                Sorts.envoyer(w, descente, Sorts.METEORE, 4.2, CHUTE, r.nextInt(360));
                son(w, descente, "creature.khar_zuul.meteore", 6.0F, 0.6F);
                return;
            }
            var type = ModCreatures.TYPES.get(bras);
            BehemoonCreature m = type == null ? null : type.get().create(w);
            if (m == null) {
                vaincre(w);
                return;
            }
            m.moveTo(descente.x, descente.y, descente.z, m.yawTo(p.position()), 0);
            if (!ajouter(w, m, null)) { // (he is what he is: only his company is stronger)
                arrive = t + 60;
                descente = null;
                return;
            }
            var vie = m.getAttribute(Attributes.MAX_HEALTH);
            if (vie != null && membres.size() > 1) {
                vie.addPermanentModifier(new AttributeModifier(UUID.fromString("5e54a1c0-0000-4e55-8000-0000000000b1"), "vesh group", 0.6 * (membres.size() - 1), AttributeModifier.Operation.MULTIPLY_TOTAL));
                m.setHealth(m.getMaxHealth());
            }
            brasId = m.getUUID();
            impact(w, descente, 2.2);
            Sorts.envoyer(w, descente, Sorts.ECLAT, 0.9);
            defier(m, p);
            trace("bras droit : " + bras);
            return;
        }
        if (brasId != null && t % 20 == 9) {
            Entity e = w.getEntity(brasId);
            if (e == null) {
                if (presents(w).isEmpty() || descente != null && !w.isPositionEntityTicking(BlockPos.containing(descente))) {
                    return;
                }
                if (++perdu > 8) { // (fallen out of the world: he comes back)
                    perdu = 0;
                    brasId = null;
                    descente = null;
                    arrive = t + 60;
                }
                return;
            }
            perdu = 0;
            descente = e.position();
            if (e instanceof BehemoonCreature m && m.isAlive()) {
                ServerPlayer p = proche(w, m.position(), 44);
                if (p != null && !p.isCreative() && (m.getTarget() == null || m instanceof Duel d && d.mode() != Duel.FIGHT)) {
                    defier(m, p);
                } else if (p == null && !presents(w).isEmpty() && t % 200 == 9) {
                    // (they have run: he comes to them)
                    ServerPlayer q = un(w);
                    Double y = q == null ? null : sol(w, q.getX() + 9, q.getZ(), q.getY());
                    if (y != null) {
                        m.moveTo(q.getX() + 9, y, q.getZ(), 0, 0);
                        impact(w, m.position(), 1.4);
                    }
                }
            }
        }
    }

    private static void defier(BehemoonCreature m, ServerPlayer p) {
        if (m instanceof Duel d) {
            d.challenge(p);
        } else if (m instanceof dev.behemothmoon.ysmera.Ysmera y) {
            y.appelee(p);
        }
        m.setTarget(p.isCreative() ? null : p);
    }

    void mort(ServerLevel w, LivingEntity e) {
        tous.remove(e.getUUID());
        vagues.remove(e.getUUID());
        for (Poste q : postes) {
            if (q.garde.remove(e.getUUID()) && q.garde.isEmpty() && q.etat == 2) {
                if (w.getEntity(q.ancre) instanceof AncreVesh a) {
                    a.garder(false);
                }
                message(w, "garde_tombee");
            }
        }
        if (e.getUUID().equals(brasId) && acte == EtatVesh.BRAS) {
            vaincre(w);
        }
    }

    // ------------------------------------------------------------------ the end

    private void vaincre(ServerLevel w) {
        long t = w.getGameTime();
        acte = EtatVesh.GAGNE;
        brise = t + 50;
        noter(w, VeshDonnees.VAINCU);
        barre.removeAllPlayers();
        for (UUID u : new ArrayList<>(tous)) {
            Entity e = w.getEntity(u);
            if (e != null && !u.equals(brasId)) {
                cendres(w, e);
                e.discard();
            }
        }
        tous.clear();
        vagues.clear();
        VeshDonnees d = VeshDonnees.de(w);
        d.brisee = true;
        for (ServerPlayer p : presents(w)) {
            ModTriggers.award(p, "vesh_moon_won");
            p.playNotifySound(SoundEvent.createVariableRangeEvent(BehemothMoon.id("vesh_brise")), SoundSource.AMBIENT, 1.0F, 1.0F);
        }
        d.setDirty();
        trace("gagne");
    }

    /** The moon has broken: its heart falls. */
    private void chute(ServerLevel w, long t) {
        if (t == brise + 20) {
            dire(w, Component.translatable("behemothmoon.vesh.gagne").withStyle(s -> s.withColor(0xFF5C8A).withBold(true)), Component.translatable("behemothmoon.vesh.gagne_sous").withStyle(s -> s.withColor(0xFFC2D4)));
        }
        if (coeur || t < brise + 90) {
            return;
        }
        if (arrive < brise) {
            ServerPlayer p = proche(w, centre, 1.0E6);
            Vec3 o = p == null ? centre : p.position();
            descente = null;
            for (int k = 0; k < 60 && descente == null; k++) {
                double an = r.nextDouble() * 6.283, d = 9 + r.nextDouble() * 9;
                Double y = sol(w, o.x + Math.cos(an) * d, o.z + Math.sin(an) * d, o.y);
                if (y != null) {
                    descente = new Vec3(o.x + Math.cos(an) * d, y, o.z + Math.sin(an) * d);
                }
            }
            descente = descente == null ? o : descente;
            arrive = t + 60;
            Sorts.envoyer(w, descente, Sorts.METEORE, 4.6, 60, r.nextInt(360));
            son(w, descente, "creature.khar_zuul.etoile", 6.0F, 0.7F);
            return;
        }
        if (t >= arrive) {
            coeur = true;
            CoeurTombe c = new CoeurTombe(VeshRegistre.COEUR_TOMBE.get(), w);
            c.moveTo(descente.x, descente.y, descente.z, r.nextFloat() * 360, 0);
            c.pour(membres, bras.equals("chef_des_legions"));
            c.getPersistentData().putLong(LuneVesh.MARQUE, numero);
            w.addFreshEntity(c);
            noter(w, VeshDonnees.RENDU);
            impact(w, descente, 2.0);
            message(w, "coeur");
        }
    }

    /** The moon goes down. */
    void finir(ServerLevel w, boolean aube) {
        barre.removeAllPlayers();
        if (acte == EtatVesh.ANCRES || acte == EtatVesh.BRAS) {
            if (aube) {
                message(w, "perdu");
            }
            acte = EtatVesh.PERDU;
        } else if (acte == EtatVesh.GAGNE && !coeur) {
            // (won with the dawn: the heart falls all the same)
            CoeurTombe c = new CoeurTombe(VeshRegistre.COEUR_TOMBE.get(), w);
            ServerPlayer p = proche(w, centre, 1.0E6);
            Vec3 o = p == null ? centre : p.position().add(3, 0, 0);
            Double y = sol(w, o.x, o.z, o.y);
            c.moveTo(o.x, y == null ? o.y : y, o.z, 0, 0);
            c.pour(membres, bras.equals("chef_des_legions"));
            c.getPersistentData().putLong(LuneVesh.MARQUE, numero);
            w.addFreshEntity(c);
            coeur = true;
            noter(w, VeshDonnees.RENDU);
        }
    }

    // ------------------------------------------------------------------ to try it (commands, automatic trials)

    /** What bars the way falls: the guards, then the anchors, then the arm. */
    int avancer(ServerLevel w) {
        if (acte == EtatVesh.ANCRES) {
            for (Poste q : postes) {
                if (q.etat == 2) {
                    for (UUID u : new ArrayList<>(q.garde)) {
                        if (w.getEntity(u) instanceof LivingEntity e) {
                            tous.remove(u);
                            e.discard();
                        }
                    }
                    q.garde.clear();
                    if (w.getEntity(q.ancre) instanceof AncreVesh a) {
                        a.garder(false);
                        a.rompre();
                    } else {
                        briser(w, q);
                    }
                    return 1;
                }
            }
            return 0;
        }
        if (acte == EtatVesh.BRAS && brasId != null && w.getEntity(brasId) instanceof LivingEntity e) {
            e.kill();
            if (e.isAlive()) {
                e.discard();
                vaincre(w);
            }
            return 2;
        }
        return 0;
    }

    static void trace(String s) {
        dev.behemothmoon.creature.LegionBrain.trace("vesh " + s);
    }

    /** (for the film) his fist waits for two minutes. */
    public void sansPoing(ServerLevel w) {
        prochainPoing = w.getGameTime() + 2400;
    }

    /** (for the film) the guards leave their anchors. */
    public void sansGarde(ServerLevel w) {
        for (Poste q : postes) {
            for (UUID u : new ArrayList<>(q.garde)) {
                if (w.getEntity(u) instanceof LivingEntity e) {
                    tous.remove(u);
                    e.discard();
                }
            }
            q.garde.clear();
            if (q.ancre != null && w.getEntity(q.ancre) instanceof AncreVesh a) {
                a.garder(false);
            }
        }
    }

    /** Where the anchors that are falling, or have fallen, strike. */
    public List<Vec3> chutes() {
        List<Vec3> l = new ArrayList<>();
        for (Poste q : postes) {
            if (q.etat == 1) {
                l.add(q.lieu);
            }
        }
        return l;
    }

    public Vec3 descente() {
        return acte == EtatVesh.BRAS ? descente : null;
    }

    public List<Vec3> ancres() {
        List<Vec3> l = new ArrayList<>();
        for (Poste q : postes) {
            if (q.etat == 2) {
                l.add(q.lieu);
            }
        }
        return l;
    }

    public Vec3 lieuBras() {
        return acte == EtatVesh.BRAS && brasId != null ? descente : null;
    }

    MutableComponent resume() {
        return Component.literal(etat());
    }
}
