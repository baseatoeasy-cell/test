package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.kharzuul.KharZuul;
import dev.behemothmoon.kharzuul.Revanche;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.PrintWriter;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Never runs in a normal game: only for the build machine (behemothmoon.skyshots.banc). A real player in the real arena of the rematch, in
 * each of the three levels: every attack is ordered, one after the other, at someone who stands where it should reach him, and what it takes
 * from him is written down; then he fights freely for a while. An attack that touches nobody is said so.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
final class KharZuulBanc {

    static final boolean OUI = Boolean.getBoolean("behemothmoon.skyshots.banc");

    /** Attack, life, phase it is learnt in, blocks between them, ticks to wait once he is done. */
    private record Epreuve(String nom, int vie, int phase, double loin, int reste) {
    }

    /** (behemothmoon.skyshots.banc.seulement=REPOUSSE+ONDE : only those, and no free fight: a few minutes instead of forty) */
    private static final String SEULEMENT = System.getProperty("behemothmoon.skyshots.banc.seulement", "");
    private static final List<Epreuve> TOUTES = java.util.stream.Stream.of(
            new Epreuve("POING", 1, 1, 4.0, 10), new Epreuve("TAILLE", 1, 1, 6.0, 5), new Epreuve("RUEE", 1, 1, 15, 5), new Epreuve("TRAITS", 1, 1, 18, 20),
            new Epreuve("RAFALE", 1, 1, 18, 20), new Epreuve("BOULES", 1, 1, 18, 30), new Epreuve("BOND", 1, 1, 3.5, 40), new Epreuve("REPOUSSE", 1, 1, 4.5, 5),
            new Epreuve("ECLAIRS", 1, 2, 16, 40), new Epreuve("ESTOC", 1, 2, 9, 5), new Epreuve("SAISIE", 1, 2, 3.5, 15), new Epreuve("VEINES", 1, 3, 12, 70),
            new Epreuve("NUIT", 1, 3, 14, 10), new Epreuve("ONDE", 1, 3, 16, 60),
            new Epreuve("FAILLE", 2, 1, 7, 10), new Epreuve("SAUT", 2, 1, 18, 15), new Epreuve("CLAQUE", 2, 1, 14, 20), new Epreuve("METEORITES", 2, 1, 22, 90),
            new Epreuve("PIQUE", 2, 1, 20, 20), new Epreuve("MARTEAU", 2, 1, 22, 40), new Epreuve("ENVOL", 2, 1, 22, 20), new Epreuve("FOUDRE", 2, 2, 22, 30),
            new Epreuve("PORTAILS", 2, 2, 24, 15), new Epreuve("LAME", 2, 2, 20, 15), new Epreuve("DEDOUBLEMENT", 2, 3, 20, 90), new Epreuve("RAYON", 2, 3, 24, 20),
            new Epreuve("ANEANTISSEMENT", 2, 3, 32, 330)).filter(e -> SEULEMENT.isEmpty() || List.of(SEULEMENT.split("[,+]")).contains(e.nom)).toList();

    private record Coup(String de, float brut, float net) {
    }

    private static final List<Coup> COUPS = new ArrayList<>();
    private static PrintWriter sortie;
    private static String dernier = "", niveau = "";
    private static float brut;
    private static int rang, temps, calme, libre;
    private static Vec3 depart = Vec3.ZERO;
    private static final Map<String, Integer> GESTES = new TreeMap<>();

    private KharZuulBanc() {
    }

    private static synchronized void ecrire(String s) {
        sortie.println(s);
        BehemothMoon.LOGGER.info("[SkyShots] banc: {}", s);
    }

    /** What he says of his own blows, just before they fall. */
    static void entendre(String s) {
        if (s.startsWith("touche ")) {
            dernier = s.substring(7).replaceAll(" .*", "");
        } else if (s.startsWith("aile ") || s.startsWith("ailes ") || s.startsWith("revanche") || s.startsWith("attaque ")) {
            GESTES.merge(s.replaceAll("[0-9/]+ *(pv)?", "").trim(), 1, Integer::sum);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void avant(LivingHurtEvent e) {
        if (OUI && e.getEntity() instanceof ServerPlayer) {
            brut = e.getAmount();
        }
    }

    /** After the armour and the enchantments: written down, and taken back (he must live to the last one). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void apres(LivingDamageEvent e) {
        if (!OUI || !(e.getEntity() instanceof ServerPlayer p) || p.level().dimension() != Revanche.MONDE || e.getSource().is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)) {
            return;
        }
        Entity x = e.getSource().getEntity();
        String de = x instanceof KharZuul ? dernier : x instanceof fr.behemoon.syrkha.Syrkha s ? "wyverne " + s.doing() : x == null ? e.getSource().getMsgId() : x instanceof dev.behemothmoon.creature.BehemoonCreature c ? c.species().id : x.getType().toShortString();
        synchronized (COUPS) {
            COUPS.add(new Coup(de, brut, e.getAmount()));
        }
        dernier = "?";
        e.setAmount(0.001F);
    }

    static void scenario(Minecraft mc) throws Exception {
        sortie = new PrintWriter(Files.newBufferedWriter(mc.gameDirectory.toPath().resolve("screenshots").resolve("banc.txt")), true);
        KharZuulFilm.versStatue(mc);
        if (net.minecraftforge.fml.ModList.get().isLoaded("paliers")) {
            // (as in Alexandre's game: a Legend, whose monsters are of levels 31 to 40)
            KharZuulFilm.moment("palier", 2, false, () -> KharZuulFilm.ordre("paliers set @s 4"), null);
        }
        for (int n = 0; n < 3; n++) {
            int d = n;
            KharZuulFilm.moment("demande " + d, 2, false, () -> KharZuulFilm.toucher(mc), null);
            KharZuulFilm.moment("niveau " + d, 1.5, false, RevancheEcran::montrerNiveaux, null);
            KharZuulFilm.moment("oui " + d, 10, false, () -> {
                RevancheEcran.choisirNiveau(d);
                niveau = new String[]{"NORMAL", "DIFFICILE", "CAUCHEMAR"}[d];
            }, null);
            KharZuulFilm.moment("dedans " + d, 20, false, () -> KharZuulFilm.serveur((p, k) -> {
                p.setHealth(p.getMaxHealth());
                p.connection.teleport(0.5, 65.05, -37.5, 0, 0);
            }), i -> {
                if (i == 1 || i == 60 || i == 110 || i == 160) {
                    ecrire("ecran apres " + i + " ticks : " + (mc.screen == null ? "aucun" : "ERREUR " + mc.screen.getClass().getName()));
                }
                if (i > 60 && i % 20 == 0) {
                    KharZuulFilm.serveur((p, k) -> {
                        if (k != null && k.etat().endsWith("libre") && k.trone() == 0) {
                            KharZuulFilm.passer = true;
                        }
                    });
                }
            });
            KharZuulFilm.moment("banc " + d, 900, false, () -> {
                KharZuulFilm.immobileBanc(); // (he went on walking after the free fight of the level before: blows missed him)
                ecrire("menu des Paliers refuse : " + QuietArrival.refuses + " fois");
                rang = -1;
                libre = 0;
                KharZuulFilm.serveur((p, k) -> ecrire("== " + niveau + " " + (k == null ? "ABSENT" : k.durete() + ", " + k.etat() + ", attaque " + force(k) + ", vie max " + k.getMaxHealth()) + ", monde " + p.level().getDifficulty() + ", armure " + p.getArmorValue()));
            }, i -> KharZuulFilm.serveur(KharZuulBanc::avancer));
            KharZuulFilm.moment("sortir " + d, 9, false, () -> KharZuulFilm.serveur((p, k) -> {
                if (p.level().dimension() == Revanche.MONDE) {
                    p.hurt(p.damageSources().genericKill(), Float.MAX_VALUE);
                }
            }), i -> {
                if (i == 150) {
                    KharZuulFilm.serveur((p, k) -> ecrire("rendu : " + p.level().dimension().location() + ", vie " + p.getHealth() + ", epee " + p.getInventory().getItem(0)));
                }
            });
        }
        KharZuulFilm.moment("fin", 1, false, () -> ecrire("== FINI"), null);
    }

    private static void avancer(ServerPlayer p, KharZuul k) {
        if (k == null || p.level().dimension() != Revanche.MONDE) {
            ecrire("ERREUR : " + (k == null ? "il n'est plus la" : "le joueur n'y est plus") + " (epreuve " + rang + ")");
            KharZuulFilm.passer = true;
            return;
        }
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        if (rang < 0 || rang < TOUTES.size() && fini(p, k)) {
            rang++;
            if (rang < TOUTES.size()) {
                Epreuve e = TOUTES.get(rang);
                k.sage = true;
                k.sauter(e.vie, e.phase);
                k.moveTo(k.siege().x, k.siege().y, k.siege().z, 180, 0);
                k.yBodyRot = k.yHeadRot = 180;
                p.removeAllEffects();
                for (var i : p.getInventory().armor) {
                    i.setDamageValue(0); // (his blows wear it out: a helmet lasts thirty of them)
                }
                p.setDeltaMovement(Vec3.ZERO);
                p.connection.teleport(k.siege().x, k.siege().y + 0.02, k.siege().z - e.loin, 0, 0);
                depart = new Vec3(k.siege().x, k.siege().y, k.siege().z - e.loin);
                temps = calme = 0;
                synchronized (COUPS) {
                    COUPS.clear();
                }
            }
            return;
        }
        if (rang < TOUTES.size()) {
            temps++;
            if (temps == 6) {
                k.ordonner(TOUTES.get(rang).nom);
            }
            return;
        }
        if (!SEULEMENT.isEmpty()) {
            KharZuulFilm.passer = true;
            return;
        }
        combat(p, k);
    }

    /** What his attribute says: his own figure, and what Paliers adds to it. */
    private static String force(KharZuul k) {
        var a = k.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        return String.format(Locale.ROOT, "%.1f x %.3f", a.getBaseValue(), a.getValue() / a.getBaseValue());
    }

    private static boolean fini(ServerPlayer p, KharZuul k) {
        Epreuve e = TOUTES.get(rang);
        calme = temps > 12 && k.etat().endsWith("libre") && !k.isInvisible() ? calme + 1 : 0;
        if (calme <= e.reste && temps < 20 * 40) {
            return false;
        }
        List<Coup> l;
        synchronized (COUPS) {
            l = new ArrayList<>(COUPS);
        }
        StringBuilder b = new StringBuilder();
        int n = 0;
        float s = 0, t = 0;
        for (Coup c : l) {
            boolean lui = c.de.equals(e.nom) || c.de.equals("?");
            b.append(String.format(Locale.ROOT, " %s%.1f>%.1f", lui ? "" : c.de + ":", c.brut, c.net));
            if (lui) {
                n++;
                s += c.brut;
                t += c.net;
            }
        }
        ecrire(String.format(Locale.ROOT, "%s | %s | vie %d phase %d | %s | %d coups | brut %.1f | net %.1f | recul %.1f | attaque %s |%s", n > 0 ? "ok" : e.nom.equals("BOND") ? "esquive" : "RATE", e.nom, e.vie, e.phase, niveau, n, s, t, p.position().distanceTo(depart), force(k), b));
        return true;
    }

    /** Then he does as he pleases, one minute in the last phase of each life, against someone who moves. */
    private static void combat(ServerPlayer p, KharZuul k) {
        if (libre == 0 || libre == 1300) {
            k.sage = false;
            k.sauter(libre == 0 ? 1 : 2, 3);
            GESTES.clear();
            synchronized (COUPS) {
                COUPS.clear();
            }
            p.connection.teleport(k.siege().x, k.siege().y + 0.02, k.siege().z - 16, 0, 0);
        }
        libre++;
        if (libre % 100 == 0) {
            for (var i : p.getInventory().armor) {
                i.setDamageValue(0);
            }
        }
        Minecraft.getInstance().execute(() -> KharZuulFilm.bougerBanc(libre % 400 < 130));
        if (libre % 20 == 0) {
            for (var x : p.serverLevel().getEntitiesOfClass(fr.behemoon.syrkha.Syrkha.class, new AABB(k.blockPosition()).inflate(90), LivingEntity::isAlive)) {
                GESTES.merge("wyverne " + x.doing(), 1, Integer::sum);
            }
        }
        if (k.getY() < k.siege().y - 4 || p.getY() < k.siege().y - 4) {
            ecrire("ERREUR : tombe de l'arene, lui " + k.position() + ", joueur " + p.position());
            p.connection.teleport(k.siege().x, k.siege().y + 0.02, k.siege().z - 16, 0, 0);
        }
        if (libre == 1299 || libre == 3000) {
            Map<String, int[]> m = new TreeMap<>();
            synchronized (COUPS) {
                for (Coup c : COUPS) {
                    int[] v = m.computeIfAbsent(c.de, x -> new int[2]);
                    v[0]++;
                    v[1] = Math.max(v[1], Math.round(c.brut * 10));
                }
            }
            StringBuilder b = new StringBuilder("combat libre " + niveau + " " + k.etat() + " | touche :");
            m.forEach((x, v) -> b.append(String.format(Locale.ROOT, " %s x%d (max %.1f),", x, v[0], v[1] / 10.0)));
            ecrire(b.toString());
            ecrire("   gestes : " + GESTES);
        }
        if (libre >= 3000) {
            for (Entity x : p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(k.blockPosition()).inflate(120), x -> x.getPersistentData().hasUUID(KharZuul.LIEN))) {
                x.discard();
            }
            KharZuulFilm.passer = true;
        }
    }
}
