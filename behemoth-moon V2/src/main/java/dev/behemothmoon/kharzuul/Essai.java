package dev.behemothmoon.kharzuul;

import com.mojang.authlib.GameProfile;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.registry.ModCreatures;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Never runs in a normal game: only when the environment says KHARZUUL_ESSAI (the automatic trial on GitHub). A ring in
 * the sky, the boss, two stand-ins for players who run, circle, shoot, heal, hide, and strike him until both lives are
 * over; everything that happens is written to kharzuul-essai.txt.
 */
@Mod.EventBusSubscriber(modid = "behemothmoon", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Essai {

    private static final boolean OUI = System.getenv("KHARZUUL_ESSAI") != null;
    private static final int Y = 200, R = 62;
    private static final String[] PROFILS = {"melee", "tourneur", "archer", "buveur", "bouclier", "fuyard", "cache", "immobile"};
    private static final List<String> LIGNES = new ArrayList<>();
    private static final Map<String, Integer> COMPTE = new TreeMap<>();
    private static KharZuul roi;
    private static ServerPlayer a, b;
    private static int t = -200, fini = -1, dernier = 0, pire = 0, chute = -1;
    private static double rapide;
    private static String derniereAttaque = "";
    private static int doublons;

    private Essai() {
    }

    private static void ecrire(String s) {
        LIGNES.add(String.format("%7.2f  %s", t / 20.0, s));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (!OUI || e.phase != TickEvent.Phase.END) {
            return;
        }
        ServerLevel w = e.getServer().overworld();
        try {
            t++;
            if (t == -150) {
                for (int x = -5; x <= 5; x++) {
                    for (int z = -5; z <= 5; z++) {
                        w.setChunkForced(x, z, true);
                    }
                }
            } else if (t == -100) {
                ServerLevel m = e.getServer().getLevel(Revanche.MONDE);
                ecrire("memoire de la pierre : " + (m == null ? "ABSENTE" : Revanche.essayer(m)));
            } else if (t == -60) {
                for (BlockPos p : BlockPos.betweenClosed(-R, Y, -R, R, Y, R)) {
                    if (p.getX() * p.getX() + p.getZ() * p.getZ() <= R * R) {
                        w.setBlock(p, Blocks.DEEPSLATE_TILES.defaultBlockState(), 2);
                    }
                }
                w.setDayTime(18000);
                // a wall to hide behind
                for (BlockPos p : BlockPos.betweenClosed(14, Y + 1, 18, 19, Y + 4, 19)) {
                    w.setBlock(p, Blocks.STONE_BRICKS.defaultBlockState(), 2);
                }
            } else if (t == 0) {
                Entity k = ModCreatures.TYPES.get("khar_zuul").get().spawn(w, new BlockPos(0, Y + 1, 0), MobSpawnType.COMMAND);
                roi = (KharZuul) k;
                a = FakePlayerFactory.get(w, new GameProfile(UUID.fromString("11111111-1111-4111-8111-111111111111"), "EssaiA"));
                b = FakePlayerFactory.get(w, new GameProfile(UUID.fromString("22222222-2222-4222-8222-222222222222"), "EssaiB"));
                a.setPos(0, Y + 1, 16);
                b.setPos(6, Y + 1, 18);
                KharZuul.ESSAI.add(a);
                KharZuul.journal = Essai::note;
                ecrire("apparu : " + roi.etat() + ", boite " + roi.getBbWidth() + " x " + roi.getBbHeight());
                roi.setYRot(0);
                roi.sleepAt(new BlockPos(0, Y, 0));
                a.setPos(0, Y + 1, 8);
            } else if (t > 0 && !combattu) {
                trone(w);
            } else if (t > 0 && fini < 0) {
                combat(w);
            } else if (fini >= 0 && t > fini + 100 && t <= fini + 100 + 1500) {
                retour(w, t - fini - 100);
            } else if (fini >= 0 && t > fini + 1600) {
                rapport();
                e.getServer().halt(false);
                fini = Integer.MAX_VALUE - 1000;
            }
        } catch (Throwable x) {
            ecrire("ERREUR " + x);
            for (StackTraceElement s : x.getStackTrace()) {
                if (s.getClassName().contains("behemothmoon")) {
                    ecrire("   " + s);
                }
            }
            BehemothMoon.LOGGER.error("Khar'Zuul trial", x);
            rapport();
            e.getServer().halt(false);
            fini = Integer.MAX_VALUE - 1000;
        }
    }

    private static void note(String s) {
        COMPTE.merge(s.replaceAll(" [0-9.]+ s$", ""), 1, Integer::sum);
        if (s.startsWith("attaque ")) {
            String n = s.substring(8);
            pire = Math.max(pire, t - dernier);
            dernier = t;
            if (n.equals(derniereAttaque)) {
                doublons++;
            }
            if (!n.matches("RELEVE|OMBRES|ONDE|AILES|MARTEAU|ANEANTISSEMENT")) {
                derniereAttaque = n;
            }
            s += String.format("   a %.1f blocs, %s", Math.hypot(a.getX() - roi.getX(), a.getZ() - roi.getZ()), PROFILS[t / 500 % PROFILS.length]);
        }
        if (!s.startsWith("touche")) {
            ecrire(s + "   [" + roi.etat() + "]");
        }
    }

    private static void bouger(ServerPlayer p, String profil, int decale) {
        Vec3 d = p.position().subtract(roi.position()).multiply(1, 0, 1);
        double l = Math.max(0.5, d.length());
        d = d.scale(1 / l);
        Vec3 c = new Vec3(d.z, 0, -d.x);
        double veut = switch (profil) {
            case "melee", "bouclier" -> 4.5;
            case "tourneur" -> 6;
            case "buveur" -> 11;
            case "archer" -> 25;
            case "fuyard" -> 48;
            case "immobile" -> l;
            default -> 16;
        };
        Vec3 m = profil.equals("cache") ? new Vec3(16.5, Y + 1, 21).subtract(p.position()).multiply(1, 0, 1) : l > veut + 1 ? d.scale(-1) : l < veut - 1 ? d : Vec3.ZERO;
        if (profil.equals("tourneur") || (t + decale) % 90 < 30 && !profil.equals("immobile")) {
            m = m.add(c.scale((t + decale) / 170 % 2 == 0 ? 1 : -1));
        }
        boolean boit = profil.equals("buveur") && t % 120 < 34;
        if (m.lengthSqr() > 0.05) {
            m = m.normalize().scale((boit ? 1.4 : 5.2) / 20);
        }
        Vec3 q = p.position().add(m);
        double r = Math.hypot(q.x, q.z);
        if (r > R - 3) {
            q = new Vec3(q.x * (R - 3) / r, q.y, q.z * (R - 3) / r);
        }
        p.setPos(q.x, Y + 1, q.z);
        p.setOnGround(true);
        p.setYRot((float) Math.toDegrees(Math.atan2(-(roi.getX() - q.x), roi.getZ() - q.z)));
        if (boit && !p.isUsingItem()) {
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GOLDEN_APPLE));
            p.startUsingItem(InteractionHand.MAIN_HAND);
        } else if (profil.equals("bouclier") && t % 70 < 50 && !p.isUsingItem()) {
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
            p.startUsingItem(InteractionHand.MAIN_HAND);
        } else if (!boit && !(profil.equals("bouclier") && t % 70 < 50) && p.isUsingItem()) {
            p.stopUsingItem();
        }
    }

    // ------------------------------------------------------------------ the throne: he waits, he speaks, he rises

    private static boolean combattu;
    private static String vu = "";

    private static void dire(String s) {
        if (!s.equals(vu)) {
            vu = s;
            ecrire("  trone : " + s + "   en (" + String.format("%.1f %.1f %.1f", roi.getX(), roi.getY(), roi.getZ()) + ") clip " + roi.clip());
        }
    }

    /** The answers of this pass, in order; -1 when he has nothing to answer, he only listens. */
    private static void trone(ServerLevel w) {
        dire(roi.audience().resume());
        if (t == 30) {
            var solides = w.getEntityCollisions(a, new AABB(-0.3, Y + 1.2, 4.4, 0.3, Y + 2.0, 5.0));
            ecrire("assis : " + roi.assis() + ", marches solides : " + !solides.isEmpty() + ", dossier : " + !w.getEntityCollisions(a, new AABB(-0.3, Y + 7, -3.6, 0.3, Y + 8, -3.2)).isEmpty() + ", regard " + roi.getYRot());
            roi.hurt(w.damageSources().playerAttack(a), 9);
            ecrire("frappe assis : vie " + roi.getHealth());
        }
        String n = roi.audience().noeud();
        if (!n.isEmpty() && t % 70 == 0) {
            roi.audience().repondre(a, n, 0);
        }
        a.setPos(0, Y + 1, roi.getZ() > 1.5 ? roi.getZ() + 6 : 8);
        if (roi.trone() == 2 && !combattu) {
            combattu = true;
            ecrire("le trone tombe, il est debout : " + roi.etat() + " en " + String.format("%.2f %.2f %.2f", roi.getX(), roi.getY(), roi.getZ()));
        }
    }

    /** A second one: the player dies in front of him; he goes back to his throne, and remembers. */
    private static void retour(ServerLevel w, int u) {
        if (u == 1) {
            KharZuul.ESSAI.remove(b);
            roi = (KharZuul) ModCreatures.TYPES.get("khar_zuul").get().spawn(w, new BlockPos(0, Y + 1, 0), MobSpawnType.COMMAND);
            roi.setYRot(0);
            roi.sleepAt(new BlockPos(0, Y, 0));
            a.setPos(0, Y + 1, 9);
            roi.durcir(Durete.CAUCHEMAR);
        } else if (u == 10) {
            roi.provoquer(a);
            ecrire("deuxieme roi, en combat : " + roi.etat() + ", trone " + roi.trone());
        } else if (u == 120) {
            roi.deuil(a);
            KharZuul.ESSAI.remove(a);
            ecrire("le joueur meurt : " + roi.etat() + " en " + String.format("%.1f %.1f", roi.getX(), roi.getZ()));
        } else if (u == 400) {
            ecrire("dix secondes plus tard : assis " + roi.assis() + ", trone " + roi.trone() + ", vie " + roi.getHealth() + "/" + roi.getMaxHealth() + " en " + String.format("%.1f %.1f", roi.getX(), roi.getZ()));
            KharZuul.ESSAI.add(a);
            a.setPos(0, Y + 1, 8);
            net.minecraft.nbt.CompoundTag k = new net.minecraft.nbt.CompoundTag();
            roi.addAdditionalSaveData(k);
            roi.readAdditionalSaveData(k);
            ecrire("sauve et relu : assis " + roi.assis() + ", souvenirs " + k.getList("KzSouvenirs", 10).size());
            roi.audience().ouvrir(a, false);
        } else if (u > 400) {
            dire(roi.audience().resume());
            String n = roi.audience().noeud();
            if (!n.isEmpty() && u % 60 == 0) {
                roi.audience().repondre(a, n, n.startsWith("mort") ? 1 : n.equals("ordre") ? 1 : 0); // he asks why, then goes home
            }
            if (u == 1010) {
                // the Lord of the Legions falls: what he leaves
                LivingEntity chef = (LivingEntity) ModCreatures.TYPES.get("chef_des_legions").get().spawn(w, new BlockPos(30, Y + 1, 0), MobSpawnType.COMMAND);
                chef.hurt(w.damageSources().genericKill(), Float.MAX_VALUE);
                ecrire("le Chef des Legions tombe : vivant " + chef.isAlive());
            }
            if (u == 1130) {
                ecrire("boussoles au sol : " + w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(-R, Y - 5, -R, R, Y + 20, R), x -> x.getItem().is(dev.behemothmoon.boussole.Boussole.OBJET.get())).size());
            }
            if (u == 1300) {
                roi.audience().ouvrir(a, false);
            }
            if (u == 1480) {
                roi.discard();
                try {
                    outils(w);
                } catch (Exception x) {
                    ecrire("ERREUR " + x);
                }
            }
        }
    }

    private static void combat(ServerLevel w) {
        if (chute >= 0) {
            partir(w);
            return;
        }
        String profil = PROFILS[t / 500 % PROFILS.length];
        Vec3 avant = roi.position();
        if (roi.variant() == 2 && !KharZuul.ESSAI.contains(b)) {
            KharZuul.ESSAI.add(b);
            ecrire("un deuxieme joueur entre");
        }
        bouger(a, profil, 0);
        if (KharZuul.ESSAI.contains(b)) {
            bouger(b, PROFILS[(t / 500 + 3) % PROFILS.length], 77);
        }
        String etat = roi.etat();
        // one fist out of two finds nobody: it must stay in the ground, and open his heart
        if (etat.contains("POING") && COMPTE.getOrDefault("attaque POING", 0) % 2 == 0) {
            Vec3 f = Vec3.directionFromRotation(0, roi.getYRot());
            a.setPos(roi.getX() + f.z * 8, Y + 1, roi.getZ() - f.x * 8);
        }
        if (t % 10 == 0) {
            // about eight points of health a second; a burst on one charge out of two
            boolean fort = etat.endsWith("ONDE") && COMPTE.getOrDefault("attaque ONDE", 0) % 2 == 1;
            roi.hurt(w.damageSources().playerAttack(a), fort ? 60 : 9.0F);
        }
        if (t % 45 == 0) {
            for (LivingEntity x : w.getEntitiesOfClass(LivingEntity.class, new AABB(-R, Y - 5, -R, R, Y + 20, R), x -> x.isAlive() && x.getPersistentData().hasUUID(KharZuul.LIEN) && !(x instanceof Ombre) && !(x instanceof fr.behemoon.syrkha.Syrkha && x.tickCount < 620))) {
                x.kill();
                break;
            }
        }
        if (t % 40 == 0) {
            for (var x : w.getEntitiesOfClass(fr.behemoon.syrkha.Syrkha.class, new AABB(-R - 40, Y - 5, -R - 40, R + 40, Y + 60, R + 40), x -> x.isAlive() && x.ash())) {
                if (x.tickCount < 400) {
                    ecrire(String.format("          aile en (%.1f %.1f %.1f) a %.1f blocs de sa proie, %.0f/%.0f pv, %s, age %d", x.getX(), x.getY() - Y, x.getZ(), x.getTarget() == null ? -1 : x.distanceTo(x.getTarget()), x.getHealth(), x.getMaxHealth(), x.doing(), x.tickCount));
                }
                COMPTE.merge("aile " + x.doing(), 1, Integer::sum);
            }
        }
        if (t % 260 == 0 && COMPTE.getOrDefault("attaque OMBRES", 0) % 2 == 1) {
            for (Ombre x : w.getEntitiesOfClass(Ombre.class, new AABB(-R, Y - 5, -R, R, Y + 20, R), x -> x.isAlive() && x.variant() != Ombre.REFLET)) {
                x.kill();
                break;
            }
        }
        rapide = Math.max(rapide, roi.position().distanceTo(avant));
        if (t % 200 == 0) {
            ecrire("          etat " + etat + String.format("  en (%.1f %.1f %.1f)  ", roi.getX(), roi.getY(), roi.getZ()) + "clip " + roi.clip() + "  mspt " + String.format("%.1f", w.getServer().getAverageTickTime()));
        }
        if (roi.getY() < Y - 6) {
            ecrire("ERREUR il est tombe de l'arene");
            fini = t;
        }
        if (!roi.isAlive()) {
            ecrire("il est vaincu en " + String.format("%.1f %.1f %.1f", roi.getX(), roi.getY(), roi.getZ()));
            chute = t;
        }
        if (t > 20 * 60 * 14) {
            ecrire("temps ecoule");
            fini = t;
        }
    }

    /** He is beaten: his last words, the door, and nobody left. */
    private static void partir(ServerLevel w) {
        int u = t - chute;
        if (u % 60 == 2 && !roi.isRemoved()) {
            Vec3 p = roi.porte();
            ecrire(String.format("adieu %.1f s : clip %s, en (%.1f %.1f %.1f), porte (%.1f %.1f %.1f), a %.1f blocs d'elle, tourne vers le joueur a %.0f degres", roi.adieuDepuis(0), roi.clip(), roi.getX(), roi.getY(), roi.getZ(), p.x, p.y, p.z, roi.position().distanceTo(p),
                    Math.abs(net.minecraft.util.Mth.wrapDegrees(roi.yBodyRot - Math.toDegrees(Math.atan2(-(a.getX() - roi.adieuOu().x), a.getZ() - roi.adieuOu().z))))));
        }
        if (u == 200) {
            float v = roi.getHealth();
            boolean touche = roi.hurt(w.damageSources().playerAttack(a), 50);
            ecrire("on le frappe pendant qu'il parle : touche " + touche + ", vie " + v + " -> " + roi.getHealth());
        }
        if (roi.isRemoved() || u > 900) {
            ecrire((roi.isRemoved() ? "il a franchi sa porte" : "ERREUR il est encore la") + " apres " + u / 20.0 + " s, creatures a lui encore la : "
                    + w.getEntitiesOfClass(LivingEntity.class, new AABB(-R, Y - 5, -R, R, Y + 60, R), x -> x.isAlive() && x.getPersistentData().hasUUID(KharZuul.LIEN)).size());
            var objet = dev.behemothmoon.registry.ModItems.STATUE_KHAR_ZUUL.get();
            ecrire("statues laissees au sol : " + w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(-R, Y - 5, -R, R, Y + 20, R), x -> x.getItem().is(objet)).size());
            fini = t;
        }
    }

    private static int statue(ServerLevel w, boolean casser) {
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(-50, Y, -8, -30, Y + 12, 8)) {
            if (w.getBlockState(q).is(dev.behemothmoon.registry.ModBlocks.STATUE_KHAR_ZUUL.get())) {
                n++;
                if (casser) {
                    w.destroyBlock(q.immutable(), true);
                    return statue(w, false);
                }
            }
        }
        return n;
    }

    /** The statue set down and broken in the four directions, and the command that prepares his arena. */
    private static void outils(ServerLevel w) throws Exception {
        for (int k = 0; k < 4; k++) {
            a.setPos(-40, Y + 1, 0);
            a.setYRot(90 * k);
            a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(dev.behemothmoon.registry.ModItems.STATUE_KHAR_ZUUL.get()));
            net.minecraft.core.Direction f = a.getDirection();
            BlockPos sol = new BlockPos(-40, Y, 0).relative(f, 3);
            var r = a.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(a, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atBottomCenterOf(sol.above()), net.minecraft.core.Direction.UP, sol, false)));
            int n = statue(w, false);
            ecrire("statue vers " + f + " : " + r + ", " + n + " blocs, reste en main " + a.getMainHandItem().getCount() + ", cassee il reste " + statue(w, true));
        }
        ecrire("commande arene : " + Commandes.arene(a.createCommandSourceStack().withPermission(4)));
        int n = 0, y = -999;
        for (BlockPos q : BlockPos.betweenClosed(-60, w.getMinBuildHeight(), -60, 60, w.getMaxBuildHeight() - 1, 60)) {
            if (w.getBlockState(q).is(dev.behemothmoon.registry.ModBlocks.VEILLE_KHAR_ZUUL.get())) {
                n++;
                y = q.getY();
            }
        }
        ecrire("pierres du trone : " + n + " a la hauteur " + y);
    }

    private static void rapport() {
        try {
            List<String> l = new ArrayList<>();
            l.add("KHAR'ZUUL, essai automatique sur un vrai serveur Minecraft 1.20.1 / Forge");
            l.add("duree " + t / 20 + " s, meme attaque deux fois de suite : " + doublons + ", plus longue attente entre deux attaques (scenes comprises) : " + String.format("%.1f s", pire / 20.0));
            COMPTE.forEach((k, v) -> l.add(String.format("%5d  %s", v, k)));
            l.add("----");
            l.addAll(LIGNES);
            Files.write(Path.of("kharzuul-essai.txt"), l);
        } catch (Exception x) {
            BehemothMoon.LOGGER.error("Khar'Zuul trial report", x);
        }
    }
}
