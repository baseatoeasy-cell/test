package dev.behemothmoon.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.fx.KharZuulScene;
import dev.behemothmoon.block.StatueBlock;
import dev.behemothmoon.registry.ModBlocks;
import dev.behemothmoon.kharzuul.Audience;
import dev.behemothmoon.kharzuul.KharZuul;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Timer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

import java.io.OutputStream;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.WritableByteChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Semaphore;
import java.util.function.IntConsumer;

/**
 * Never runs in a normal game: only for the build machine (behemothmoon.skyshots.film). The fight as a player sees it, filmed in the real
 * game, in the Overworld, in the middle of the day: every image is one twenty-fourth of a second of game time, however long the machine
 * takes to draw it, and the server walks in step. The sounds the game plays are written down, to be laid on the film afterwards.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class KharZuulFilm {

    static final boolean OUI = Boolean.getBoolean("behemothmoon.skyshots.film");

    /** One moment of the film. */
    private record Moment(String nom, int ticks, boolean filme, Runnable debut, IntConsumer chaque) {
    }

    private enum Jeu { RIEN, TOURNE, COURT, MELEE, RECULE, AVANCE, DROIT, COTE }

    private static final List<Moment> MOMENTS = new ArrayList<>();
    private static final Semaphore PAS = new Semaphore(0);
    private static volatile boolean marche, fini;
    private static boolean filme;
    private static int moment = -1, tick, images;
    private static volatile double t;
    private static Process ffmpeg;
    private static WritableByteChannel sortie;
    private static ByteBuffer image;
    private static PrintWriter sons;
    private static Timer timer;
    private static Field dernier, duree;
    private static long mur;
    private static Jeu jeu = Jeu.RIEN;
    private static boolean arc;
    private static double regardHaut = 0.62;
    private static float[] fixe;
    private static int sens = 1, reponse;
    private static double ecartMax;
    private static int ecartLong;

    private KharZuulFilm() {
    }

    private static void log(String s) {
        BehemothMoon.LOGGER.info("[SkyShots] film: {}", s);
    }

    /** Eyes on a direction, or free again (null). */
    static void fixer(float... f) {
        fixe = f == null || f.length < 2 ? null : f;
    }

    /** Called until it says it is over. */
    static boolean tourner(Minecraft mc) {
        if (!marche && !fini) {
            try {
                preparer(mc);
            } catch (Exception x) {
                BehemothMoon.LOGGER.error("[SkyShots] film", x);
                fini = true;
            }
        }
        return !fini;
    }

    private static void preparer(Minecraft mc) throws Exception {
        for (Field f : Minecraft.class.getDeclaredFields()) {
            if (f.getType() == Timer.class) {
                f.setAccessible(true);
                timer = (Timer) f.get(mc);
            }
        }
        for (Field f : Timer.class.getDeclaredFields()) {
            f.setAccessible(true);
            if (f.getType() == long.class) {
                dernier = f;
            } else if (f.getType() == float.class && Math.abs(f.getFloat(timer) - 50.0F) < 0.01F) {
                duree = f;
            }
        }
        RenderTarget r = mc.getMainRenderTarget();
        Path d = mc.gameDirectory.toPath().resolve("screenshots");
        Files.createDirectories(d);
        sons = new PrintWriter(Files.newBufferedWriter(d.resolve("film-sons.txt")), true);
        ffmpeg = new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", r.width + "x" + r.height, "-r", "24", "-i", "-", "-vf", "vflip",
                "-c:v", "libx264", "-preset", "veryfast", "-crf", "22", "-maxrate", "9M", "-bufsize", "18M", "-pix_fmt", "yuv420p", d.resolve("film-muet.mp4").toString()).redirectErrorStream(true).redirectOutput(d.resolve("film-ffmpeg.txt").toFile()).start();
        OutputStream o = ffmpeg.getOutputStream();
        sortie = Channels.newChannel(o);
        image = MemoryUtil.memAlloc(r.width * r.height * 4);
        KharZuul.ecouter(s -> {
            if (KharZuulBanc.OUI) {
                KharZuulBanc.entendre(s);
            }
            sons.println(String.format(Locale.ROOT, "N %.4f %s", t, s));
            log(String.format(Locale.ROOT, "%.2f %s", t, s));
        });
        if (KharZuulBanc.OUI) {
            mc.noRender = true; // (nothing to see: the ticks go as fast as they can)
            KharZuulBanc.scenario(mc);
        } else if (Boolean.getBoolean("behemothmoon.skyshots.film.vesh")) {
            VeshFilm.scenario(mc);
            if (PACK && !Boolean.getBoolean("behemothmoon.skyshots.film.essai")) {
                scenarioDuCombat(mc);
                finDuPack();
            }
        } else {
            scenario(mc);
        }
        mc.noRender |= PACK; // (high up, before the land is there, a pack's clouds never end on a processor)
        mur = System.currentTimeMillis();
        marche = true;
        log("on tourne en " + r.width + "x" + r.height + ", " + MOMENTS.size() + " moments, horloge " + (dernier != null && duree != null));
    }

    // ------------------------------------------------------------------ time

    /** The server waits for the client's tick (and goes on with its errands meanwhile). */
    @SubscribeEvent
    public static void serveur(TickEvent.ServerTickEvent e) {
        if (OUI && marche && !fini && e.phase == TickEvent.Phase.START && e.getServer() instanceof IntegratedServer) {
            long fin = System.currentTimeMillis() + 60_000;
            e.getServer().managedBlock(() -> PAS.tryAcquire() || fini || System.currentTimeMillis() > fin);
        }
    }

    @SubscribeEvent
    public static void client(TickEvent.ClientTickEvent e) {
        if (!OUI || !marche || fini || e.phase != TickEvent.Phase.START) {
            return;
        }
        PAS.release();
        // (never more than one tick ahead of the server)
        for (int i = 0; i < 4000 && PAS.availablePermits() > 1; i++) {
            try {
                Thread.sleep(1);
            } catch (InterruptedException x) {
                return;
            }
        }
        avancer(Minecraft.getInstance());
    }

    @SubscribeEvent
    public static void rendu(TickEvent.RenderTickEvent e) {
        if (!OUI || !marche || fini) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (e.phase == TickEvent.Phase.START) {
            regarder(mc);
            return;
        }
        try {
            if (filme && mc.level != null) {
                RenderTarget r = mc.getMainRenderTarget();
                r.bindRead();
                image.clear();
                GlStateManager._pixelStore(GL11.GL_PACK_ALIGNMENT, 1);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, r.getColorTextureId());
                GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, image);
                while (image.hasRemaining()) {
                    sortie.write(image);
                }
                var c = mc.gameRenderer.getMainCamera();
                sons.println(String.format(Locale.ROOT, "L %.4f %.2f %.2f %.2f %.1f", images / 24.0, c.getPosition().x, c.getPosition().y, c.getPosition().z, c.getYRot()));
                images++;
                t = images / 24.0;
                if (PACK && !TOURNE && images % POSE == 0) {
                    log("photo " + images / POSE + " : " + MOMENTS.get(moment).nom + ", " + dev.behemothmoon.client.fx.SousPack.sonde() + ", " + KharZuulScene.etat() + ", " + dev.behemothmoon.client.fx.VeshCiel.etat());
                }
                if (images % 120 == 0) {
                    log(String.format(Locale.ROOT, "%d images (%.0f s), %.1f par seconde, moment %s, %s", images, t, 1000.0 * images / Math.max(1, System.currentTimeMillis() - mur), MOMENTS.get(moment).nom, KharZuulScene.etat() + ", " + dev.behemothmoon.client.fx.VeshCiel.etat()));
                }
            }
            // the next image is a twenty-fourth of a second later, whatever the clock on the wall says
            dernier.setLong(timer, Util.getMillis() - 1_000_000_000L);
            duree.setFloat(timer, 1.0E9F / (PACK && !TOURNE ? 1 : 20.0F / 24.0F));
            if (PACK) {
                long ms = System.currentTimeMillis();
                if (ms - vuA > 4000) {
                    log("image en " + (ms - vuA) + " ms, " + (moment < 0 ? "" : MOMENTS.get(moment).nom) + " " + tick);
                }
                vuA = ms;
            }
        } catch (Exception x) {
            BehemothMoon.LOGGER.error("[SkyShots] film", x);
            finir(mc);
        }
    }

    private static void finir(Minecraft mc) {
        if (fini) {
            return;
        }
        fini = true;
        mc.noRender = false;
        PAS.release(1000);
        lacher(mc);
        try {
            dernier.setLong(timer, Util.getMillis());
            duree.setFloat(timer, 50.0F);
            sortie.close();
            ffmpeg.waitFor();
        } catch (Exception x) {
            BehemothMoon.LOGGER.error("[SkyShots] film", x);
        }
        sons.close();
        log(String.format(Locale.ROOT, "ecart le plus grand entre l'ecran et le serveur : %.1f blocs", ecartMax));
        log("fini: " + images + " images");
    }

    // ------------------------------------------------------------------ sounds

    private static synchronized void entendre(SoundInstance s, boolean flux) {
        if (!marche || fini || !filme || s.getSound() == null) {
            return;
        }
        var f = s.getSound();
        sons.println(String.format(Locale.ROOT, "S %.4f %s %.2f %.2f %.2f %.3f %.3f %d %d %d", t, f.getPath(), s.getX(), s.getY(), s.getZ(), s.getVolume(), s.getPitch(), s.isRelative() ? 1 : 0, s.getAttenuation() == SoundInstance.Attenuation.NONE ? 0 : f.getAttenuationDistance(), flux ? 1 : 0));
    }

    @SubscribeEvent
    public static void son(PlaySoundSourceEvent e) {
        if (OUI) {
            entendre(e.getSound(), false);
        }
    }

    // ------------------------------------------------------------------ the scenario

    /** The moment that runs is over before its time. */
    static volatile boolean passer;

    /** Pictures only, for the shader packs (too slow here for a film): a few images at these instants, the last of them is the one to look at. */
    static final boolean PACK = Boolean.getBoolean("behemothmoon.skyshots.film.pack");
    private static final int POSE = 5;
    private static long vuA;
    private static final java.util.Map<String, double[]> PHOTOS = new java.util.HashMap<>();

    static {
        photo("elle se leve", 5);
        if (Boolean.getBoolean("behemothmoon.skyshots.film.essai")) {
            photo("elle est la", 1, 2, 3, 4, 5, 6);
        } else {
            photo("elle est la", 1, 6);
        }
        photo("la terre", 2, 4.5);
        photo("une ancre tombe", 1.3, 2.5, 4);
        photo("sa garde", 4);
        photo("le poing", 1.6, 2.4, 3.2);
        photo("le bras droit", 8.4, 11);
        photo("contre lui", 2, 5);
        photo("la lune se brise", 3, 5.5, 13);
        photo("le coeur", 1.5);
        photo("le jour se leve", 1.5, 3.5, 7);
        photo("la Main", 2.0, 2.6);
        photo("approche", 1.5);
        photo("dit menace_1", 2.5);
        photo("il se leve", 2.3, 4.2, 8, 12);
        photo("phase 1, a l'arc", 5, 12);
        photo("les morts", 9);
        photo("les ombres", 8);
        photo("la nuit", 5);
        photo("chute", 8);
        photo("renaissance", 2, 7, 12);
        photo("meteorites", 4);
        photo("vol", 8, 16);
        photo("foudre", 3);
        photo("wyvernes", 6);
        photo("rayon", 4.6);
        photo("aneantissement", 5.5);
        photo("marteau", 3.6, 4.6);
        photo("ses poings", 2.2, 2.8);
        photo("son depart", 14, 24);
    }

    private static void photo(String nom, double... quand) {
        PHOTOS.put(nom, quand);
    }

    /** With a pack and all the time in the world: these stretches filmed whole. */
    private static final boolean TOURNE = Boolean.getBoolean("behemothmoon.skyshots.film.tourne");
    private static final java.util.Map<String, double[]> PLANS = new java.util.HashMap<>();

    static {
        PLANS.put("elle se leve", new double[]{3, 7});
        PLANS.put("elle est la", new double[]{1, 5.5});
        PLANS.put("la terre", new double[]{1, 5});
        PLANS.put("une ancre tombe", new double[]{0.8, 5});
        PLANS.put("sa garde", new double[]{3, 7});
        PLANS.put("le poing", new double[]{0.6, 5});
        PLANS.put("le bras droit", new double[]{7, 12});
        PLANS.put("la lune se brise", new double[]{0.5, 7.5});
        PLANS.put("on l'ouvre", new double[]{0.4, 3.5});
        PLANS.put("le jour se leve", new double[]{0, 7.5});
        PLANS.put("il se leve", new double[]{1.5, 6});
        PLANS.put("renaissance", new double[]{4, 11});
        PLANS.put("meteorites", new double[]{2, 5});
        PLANS.put("rayon", new double[]{2.5, 6.5});
        PLANS.put("marteau", new double[]{2.2, 5.6});
        PLANS.put("ses poings", new double[]{0.8, 3.8});
    }

    static void moment(String nom, double secondes, boolean f, Runnable debut, IntConsumer chaque) {
        if (PACK && f && TOURNE) {
            double[] q = PLANS.get(nom);
            int fin = (int) Math.round(secondes * 20), a = q == null ? fin : (int) Math.round(q[0] * 20), b = q == null ? fin : Math.min(fin, (int) Math.round(q[1] * 20));
            morceau(nom, Math.max(1, a), false, debut, chaque, 0);
            if (b > a) {
                morceau(nom, b - a, true, null, chaque, a);
            }
            if (fin > b) {
                morceau(nom, fin - b, false, null, chaque, b);
            }
            return;
        }
        if (PACK && f) {
            int de = 0, fin = (int) Math.round(secondes * 20);
            for (double q : PHOTOS.getOrDefault(nom, new double[0])) {
                int a = Math.max(de + 1, (int) Math.round(q * 20) - 6);
                morceau(nom, a - de, false, de == 0 ? debut : null, chaque, de);
                morceau(nom, POSE, true, null, chaque, a);
                de = a + POSE;
            }
            morceau(nom, Math.max(1, fin - de), false, de == 0 ? debut : null, chaque, de);
            return;
        }
        morceau(nom, (int) Math.round(secondes * 20), f, debut, chaque, 0);
    }

    private static void morceau(String nom, int ticks, boolean f, Runnable debut, IntConsumer suite, int de) {
        IntConsumer chaque = suite == null || de == 0 ? suite : i -> suite.accept(i + de);
        MOMENTS.add(new Moment(nom, ticks, f, debut == null ? () -> {
        } : debut, chaque == null ? i -> {
        } : chaque));
    }

    private static IntegratedServer srv() {
        return Minecraft.getInstance().getSingleplayerServer();
    }

    static void serveur(java.util.function.BiConsumer<ServerPlayer, KharZuul> quoi) {
        IntegratedServer s = srv();
        s.execute(() -> {
            ServerPlayer p = s.getPlayerList().getPlayers().get(0);
            ServerLevel w = p.serverLevel();
            KharZuul k = w.getEntitiesOfClass(KharZuul.class, new AABB(p.blockPosition()).inflate(120)).stream().filter(LivingEntity::isAlive).findFirst().orElse(null);
            try {
                quoi.accept(p, k);
            } catch (Exception x) {
                BehemothMoon.LOGGER.error("[SkyShots] film", x);
            }
        });
    }

    static void ordre(String s) {
        serveur((p, k) -> srv().getCommands().performPrefixedCommand(srv().createCommandSourceStack().withPermission(4).withEntity(p).withPosition(p.position()).withLevel(p.serverLevel()), s));
    }

    /** The player set down somewhere from the middle of the arena, looking at him. */
    private static void placer(double x, double z) {
        serveur((p, k) -> {
            if (k == null) {
                return;
            }
            Vec3 c = k.siege() == null ? k.position() : k.siege();
            float y = (float) Math.toDegrees(Math.atan2(-(k.getX() - c.x - x), k.getZ() - c.z - z));
            p.connection.teleport(c.x + x, c.y + 0.05, c.z + z, y, -8);
        });
    }

    static void equiper(ServerPlayer p) {
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            p.getItemBySlot(s).enchant(Enchantments.ALL_DAMAGE_PROTECTION, 4);
        }
        ItemStack arc = new ItemStack(Items.BOW), epee = new ItemStack(Items.NETHERITE_SWORD);
        arc.enchant(Enchantments.INFINITY_ARROWS, 1);
        p.getInventory().setItem(0, epee);
        p.getInventory().setItem(1, arc);
        p.getInventory().setItem(2, new ItemStack(Items.COBBLESTONE, 64));
        p.getInventory().setItem(9, new ItemStack(Items.ARROW, 64));
        soigner(p);
    }

    /** No potion: his blows are seen in the hearts. (What would kill leaves one of them: the film goes on.) */
    private static boolean pourDeVrai = true;

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void survivre(net.minecraftforge.event.entity.living.LivingDamageEvent e) {
        if (OUI && !KharZuulBanc.OUI && marche && e.getEntity() instanceof ServerPlayer p && !e.getSource().is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)) {
            log(String.format(Locale.ROOT, "%.2f coup de %.1f sur %.1f, de %s", t, e.getAmount(), p.getHealth(), e.getSource().getEntity() == null ? e.getSource().getMsgId() : e.getSource().getEntity().getType().toShortString()));
            e.setAmount(Math.min(e.getAmount(), Math.max(0.01F, p.getHealth() - 2)));
        }
    }

    private static void soigner(ServerPlayer p) {
        if (!pourDeVrai) {
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, -1, 3, false, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, -1, 3, false, false, false));
        }
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
    }

    /** (the tester has killed some of them) */
    private static void tuer(int n) {
        serveur((p, k) -> p.serverLevel().getEntitiesOfClass(dev.behemothmoon.creature.BehemoonCreature.class, new AABB(p.blockPosition()).inflate(70), x -> !(x instanceof KharZuul) && !(x instanceof dev.behemothmoon.kharzuul.Ombre) && x.isAlive())
                .stream().limit(n).forEach(LivingEntity::kill));
    }

    private static void vie(double part) {
        serveur((p, k) -> {
            if (k != null) {
                k.setHealth((float) (k.getMaxHealth() * part));
            }
        });
    }

    private static void attaque(String a) {
        serveur((p, k) -> {
            if (k != null) {
                k.ordonner(a);
            }
        });
    }

    private static void phase(int vie, int phase) {
        serveur((p, k) -> {
            if (k != null) {
                k.sauter(vie, phase);
                soigner(p);
            }
        });
    }

    private static void joue(Jeu j, boolean a) {
        jeu = j;
        arc = a;
        fixe = null;
        int voulu = a ? 1 : 0;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null) {
            p.getInventory().selected = voulu;
        }
    }

    private static KharZuul roi() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            for (var e : mc.level.entitiesForRendering()) {
                if (e instanceof KharZuul k) {
                    return k;
                }
            }
        }
        return null;
    }

    private static void repondre(String noeud, int choix) {
        KharZuul k = roi();
        if (k != null) {
            Audience.envoyer(k.getId(), noeud, choix);
        }
    }

    /** v2.37.0-kharzuul14 (Alexandre, 26/12, afternoon): the wyverns that did not attack in the rematch, the fists that came out of nowhere. */
    private static void scenario(Minecraft mc) {
        moment("voyage", 14, false, () -> {
            mc.options.hideGui = false;
            mc.options.bobView().set(true);
            mc.options.renderDistance().set(9);
        }, null);
        versStatue(mc, () -> {
            moment("avant ses poings", 7, false, () -> {
                ordre("behemothmoon kharzuul phase 4");
                placer(0.5, -24);
            }, i -> {
                if (i == 100) {
                    phase(2, 2);
                }
                sansAiles(i > 90 && i % 10 == 0);
            });
            moment("ses poings", 4.2, true, () -> {
                regardHaut = 0.58;
                joue(Jeu.RIEN, false);
                revenir(22);
                attaque("PORTAILS");
            }, KharZuulFilm::panser);
            moment("ses poings, en courant", 4.2, true, () -> {
                joue(Jeu.TOURNE, false);
                revenir(26);
                attaque("PORTAILS");
            }, KharZuulFilm::panser);
        });
        moment("elle demande", 2, false, () -> {
            joue(Jeu.RIEN, false);
            fixe = new float[]{0, -24};
            toucher(mc);
        }, null);
        moment("a quel point", 1.5, false, RevancheEcran::montrerNiveaux, null);
        moment("oui", 10, false, () -> RevancheEcran.choisirNiveau(2), null);
        moment("tout droit", 18, false, () -> serveur((p, k) -> p.connection.teleport(0.5, 65.05, -37.5, 0, 0)), null);
        moment("cauchemar, avant", 2, false, () -> {
            fixe = null;
            phase(2, 2);
        }, null);
        moment("cauchemar, ses poings", 4, true, () -> {
            joue(Jeu.TOURNE, false);
            revenir(23);
            attaque("PORTAILS");
        }, KharZuulFilm::panser);
        moment("cauchemar, ses ailes", 6, true, () -> {
            regardHaut = 0.85;
            revenir(26);
            attaque("AILES");
        }, KharZuulFilm::panser);
        moment("cauchemar, elles attaquent", 26, true, () -> {
            regardHaut = 0.7;
            regardeAiles = true;
        }, KharZuulFilm::panser);
        moment("cauchemar, tout ensemble", 10, true, () -> {
            regardeAiles = false;
            joue(Jeu.COURT, false);
        }, KharZuulFilm::panser);
        moment("fin", 1, false, null, null);
    }

    private static boolean regardeAiles;

    /** His hearts are given back now and then, never at once: one sees what was taken. */
    private static void panser(int i) {
        if (i % 36 == 35) {
            serveur((p, k) -> p.setHealth(p.getMaxHealth()));
        }
    }

    /** v2.37.0-kharzuul13: what Alexandre asked for on the 26th - his thumbs, the clap that throws, his flight, the memory in the Legion's stones, the violet of the nightmare. */
    private static void scenarioDeLaLegion(Minecraft mc) {
        pourDeVrai = false;
        moment("voyage", 14, false, () -> {
            mc.options.hideGui = false;
            mc.options.bobView().set(true);
            mc.options.renderDistance().set(9);
            for (String o : new String[]{"gamemode creative @s", "execute in minecraft:overworld run tp @s 0 160 0", "time set 4000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule sendCommandFeedback false", "gamerule announceAdvancements false", "difficulty hard"}) {
                ordre(o);
            }
        }, null);
        moment("arene", 9, false, () -> ordre("behemothmoon kharzuul arene"), null);
        moment("equipement", 2, false, () -> {
            serveur((p, k) -> equiper(p));
            // (the Great Guardian comes to see: not in this film)
            serveur((p, k) -> p.serverLevel().getEntitiesOfClass(dev.behemothmoon.val.GrandGardien.class, new AABB(p.blockPosition()).inflate(90)).forEach(net.minecraft.world.entity.Entity::discard));
            serveur((p, k) -> k.poser(0, "garde"));
            placer(0.9, -3.5);
            regardHaut = 0.62;
        }, null);
        moment("sa main", 2.6, true, null, i -> fixe = new float[]{-26 - 0.06F * i, -22});
        moment("sa main, dernière forme, avant", 1, false, () -> {
            serveur((p, k) -> k.poser(2, "garde"));
            placer(2.2, -7.2);
        }, null);
        moment("sa main, dernière forme", 2.6, true, null, i -> fixe = new float[]{-20 - 0.06F * i, -31});
        moment("reveil", 2.5, false, () -> {
            fixe = null;
            placer(0.5, -20);
            ordre("behemothmoon kharzuul phase 4");
        }, null);
        // the clap: from near, then from where it did not reach before
        claque("la claque, de pres", 11);
        claque("la claque, de loin", 26);
        moment("avant le vol", 8, false, () -> {
            phase(2, 3);
            serveur((p, k) -> k.moveTo(k.siege().x, k.siege().y, k.siege().z, 180, 0));
            placer(0.5, -24);
        }, i -> sansAiles(i == 4));
        moment("en vol", 7.5, true, () -> {
            regardHaut = 0.60;
            joue(Jeu.TOURNE, false);
            revenir(24);
            attaque("ENVOL");
        }, null);
        moment("avant le rayon", 12, false, () -> {
            joue(Jeu.RIEN, false);
            phase(2, 3);
            serveur((p, k) -> k.moveTo(k.siege().x, k.siege().y, k.siege().z, 180, 0));
            placer(0.5, -24);
        }, i -> {
            tenir(i);
            sansAiles(i % 10 == 4 && i < 130);
        });
        moment("le rayon", 7, true, () -> {
            joue(Jeu.TOURNE, false);
            revenir(24);
            attaque("RAYON");
        }, null);
        // the statue
        moment("la statue", 2, false, () -> serveur((p, k) -> {
            var w = p.serverLevel();
            Vec3 c = k == null || k.siege() == null ? p.position() : k.siege().add(0, 0.05, -28);
            if (k != null) {
                k.discard();
            }
            sansAiles(true);
            statue = net.minecraft.core.BlockPos.containing(c).offset(-2, 0, 7);
            StatueBlock.entiere(ModBlocks.STATUE_KHAR_ZUUL.get(), net.minecraft.core.Direction.NORTH).forEach((q, b) -> w.setBlock(statue.offset(q), b, 3));
            p.connection.teleport(statue.getX() + 2, c.y, statue.getZ() - 4.4, 0, -22);
            p.setExperienceLevels(12);
        }), null);
        moment("elle demande, sans film", 3, false, () -> {
            joue(Jeu.RIEN, false);
            fixe = new float[]{0, -24};
            toucher(mc);
        }, null);
        moment("a quel point", 3.6, true, RevancheEcran::montrerNiveaux, i -> RevancheEcran.viser(i < 14 ? -1 : i < 32 ? 0 : i < 50 ? 1 : 2));
        moment("oui", 1.6, true, () -> RevancheEcran.choisirNiveau(2), null);
        moment("batir", 9, false, null, i -> {
            if (i % 20 == 0) {
                log("monde " + mc.level.dimension().location() + " en " + mc.player.position() + " ecran " + mc.screen);
            }
        });
        moment("la salle", 5.6, true, null, i -> fixe = new float[]{i < 22 ? 180 : i < 60 ? 180 - (i - 22) * 2.4F : Math.max(0, 89 - (i - 60) * 4.4F), i < 22 ? -9 : -5});
        moment("la nef", 16.6, true, () -> joue(Jeu.DROIT, false), i -> {
            if (i % 60 == 30) {
                serveur((p, k) -> log("nef : " + p.position()));
            }
        });
        // the gate comes down behind, the fires go round to him
        moment("l'arene", 9.6, true, () -> joue(Jeu.RIEN, false), i -> fixe = i < 14 ? new float[]{0, -8} : i < 26 ? new float[]{(i - 14) * 15, -8} : i < 58 ? new float[]{180, -10} : i < 128 ? new float[]{180 - (i - 58) * 2.6F, -14} : new float[]{0, -10});
        moment("il se leve", 11, true, () -> {
            fixe = null;
            regardHaut = 0.66;
        }, null);
        moment("cauchemar, le roi", 9, true, () -> {
            joue(Jeu.TOURNE, false);
            serveur((p, k) -> soigner(p));
            attaque("RAFALE");
        }, i -> {
            tenir(i);
            if (i == 70) {
                attaque("ECLAIRS");
            }
            if (i == 128) {
                attaque("RUEE");
            }
            if (i == 100) {
                // (what one sets down there, one may take back; the rest does not break)
                serveur((p, k) -> {
                    var sol = p.blockPosition().below();
                    log("casser l'arene : " + p.gameMode.destroyBlock(sol) + ", reste " + p.serverLevel().getBlockState(sol));
                });
            }
        });
        moment("avant ses ombres", 2, false, () -> phase(1, 3), null);
        moment("cauchemar, ses ombres", 6, true, () -> attaque("OMBRES"), KharZuulFilm::tenir);
        moment("avant le Primordial", 4, false, () -> {
            serveur((p, k) -> p.serverLevel().getEntitiesOfClass(dev.behemothmoon.kharzuul.Ombre.class, new AABB(k.blockPosition()).inflate(80)).forEach(net.minecraft.world.entity.Entity::kill));
            phase(2, 2);
            serveur((p, k) -> {
                k.moveTo(k.siege().x, k.siege().y, k.siege().z, 180, 0);
                p.setInvulnerable(true); // (thrown about, never killed: the film goes on)
            });
        }, i -> {
            tenir(i);
            sansAiles(i == 6);
        });
        moment("cauchemar, le Primordial", 13, true, () -> {
            joue(Jeu.TOURNE, false);
            attaque("METEORITES");
        }, i -> {
            tenir(i);
            if (i == 80) {
                attaque("CLAQUE");
            }
            if (i == 130) {
                attaque("AILES");
            }
        });
        moment("cauchemar, ses ailes", 6, true, null, KharZuulFilm::tenir);
        // not filmed: he falls there, comes back with what he had, and asks for the middle one
        moment("tomber", 9, false, () -> serveur((p, k) -> {
            p.setInvulnerable(false);
            if (p.level().dimension() == dev.behemothmoon.kharzuul.Revanche.MONDE) {
                p.hurt(p.damageSources().genericKill(), Float.MAX_VALUE);
            }
        }), null);
        moment("rendu", 2, false, () -> {
            joue(Jeu.RIEN, false);
            serveur((p, k) -> log("mort et rendu : " + p.level().dimension().location() + " en " + p.position() + ", vie " + p.getHealth() + ", niveaux " + p.experienceLevel + ", epee " + p.getInventory().getItem(0)));
            log("ecran " + mc.screen);
            toucher(mc);
        }, null);
        moment("encore, niveau", 1.5, false, RevancheEcran::montrerNiveaux, null);
        moment("encore, oui", 10, false, () -> RevancheEcran.choisirNiveau(1), null);
        moment("tout droit", 18, false, () -> serveur((p, k) -> {
            soigner(p);
            p.connection.teleport(0.5, 65.05, -37.5, 0, 0);
        }), null);
        moment("difficile, avant", 2, false, () -> {
            phase(1, 3);
            serveur((p, k) -> log("la-bas : " + (k == null ? "absent" : k.etat() + ", " + k.durete())));
        }, null);
        moment("difficile", 7.5, true, () -> {
            joue(Jeu.TOURNE, false);
            attaque("BOULES");
        }, i -> {
            tenir(i);
            if (i == 60) {
                attaque("TRAITS");
            }
        });
        moment("fin", 1, false, null, null);
    }

    /** To his arena in the first world, the armour, then a statue set down beside it. */
    static void versStatue(Minecraft mc) {
        versStatue(mc, null);
    }

    /** (and what is filmed there before he is taken away) */
    private static void versStatue(Minecraft mc, Runnable avant) {
        moment("voyage", 14, false, () -> {
            for (String o : new String[]{"gamemode creative @s", "execute in minecraft:overworld run tp @s 0 160 0", "time set 4000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule sendCommandFeedback false", "gamerule announceAdvancements false", "difficulty normal"}) {
                ordre(o);
            }
        }, null);
        moment("arene", 9, false, () -> ordre("behemothmoon kharzuul arene"), null);
        moment("equipement", 2, false, () -> {
            serveur((p, k) -> equiper(p));
            serveur((p, k) -> p.serverLevel().getEntitiesOfClass(dev.behemothmoon.val.GrandGardien.class, new AABB(p.blockPosition()).inflate(90)).forEach(net.minecraft.world.entity.Entity::discard));
        }, null);
        if (avant != null) {
            avant.run();
        }
        poserStatue(mc);
    }

    private static void poserStatue(Minecraft mc) {
        moment("la statue", 2, false, () -> serveur((p, k) -> {
            var w = p.serverLevel();
            Vec3 c = k == null || k.siege() == null ? p.position() : k.siege().add(0, 0.05, -28);
            if (k != null) {
                k.discard();
            }
            sansAiles(true);
            statue = net.minecraft.core.BlockPos.containing(c).offset(-2, 0, 7);
            StatueBlock.entiere(ModBlocks.STATUE_KHAR_ZUUL.get(), net.minecraft.core.Direction.NORTH).forEach((q, b) -> w.setBlock(statue.offset(q), b, 3));
            p.connection.teleport(statue.getX() + 2, c.y, statue.getZ() - 4.4, 0, -22);
            p.setExperienceLevels(12);
        }), null);
    }

    /** (the bench: someone who runs round him, or who comes to strike) */
    static void immobileBanc() {
        joue(Jeu.RIEN, false);
    }

    static void bougerBanc(boolean melee) {
        jeu = melee ? Jeu.MELEE : Jeu.TOURNE;
        arc = false;
    }

    /** He claps; where one stood, where one lands. */
    private static void claque(String nom, double loin) {
        moment(nom + ", avant", 2, false, () -> {
            joue(Jeu.RIEN, false);
            phase(2, 1);
            regardHaut = loin > 20 ? 0.62 : 0.80;
        }, null);
        moment(nom, 4.4, true, () -> {
            revenir(loin);
            serveur((p, k) -> log("claque, avant : a " + String.format(Locale.ROOT, "%.1f", p.distanceTo(k)) + " de lui, vie " + p.getHealth()));
            attaque("CLAQUE");
        }, i -> {
            if (i == 46) {
                serveur((p, k) -> log("claque, apres : a " + String.format(Locale.ROOT, "%.1f", p.distanceTo(k)) + " de lui, vie " + p.getHealth()));
            }
        });
    }

    /** Both where they were, face to face, at once. */
    private static void revenir(double loin) {
        serveur((p, k) -> {
            k.moveTo(k.siege().x, k.siege().y, k.siege().z, 180, 0);
            k.yBodyRot = k.yHeadRot = 180;
            p.setDeltaMovement(Vec3.ZERO);
            soigner(p);
        });
        placer(0.5, -loin);
    }

    /** (nobody could stand there and be filmed for long) */
    private static void tenir(int i) {
        if (i % 4 == 0) {
            serveur((p, k) -> soigner(p));
        }
    }

    private static void sansAiles(boolean oui) {
        if (oui) {
            serveur((p, k) -> p.serverLevel().getEntitiesOfClass(fr.behemoon.syrkha.Syrkha.class, new AABB(p.blockPosition()).inflate(120)).forEach(net.minecraft.world.entity.Entity::discard));
        }
    }

    static void toucher(Minecraft mc) {
        var q = statue.offset(1, 1, 0);
        mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(q.getCenter(), net.minecraft.core.Direction.NORTH, q, false));
    }

    private static net.minecraft.core.BlockPos statue = net.minecraft.core.BlockPos.ZERO;

    private static void finDuPack() {
        moment("ses poings, avant", 3, false, () -> {
            joue(Jeu.RIEN, false);
            phase(2, 3);
            serveur((p, k) -> soigner(p));
        }, i -> sansAiles(i % 10 == 4));
        moment("ses poings", 4.2, true, () -> {
            regardHaut = 0.58;
            revenir(22);
            attaque("PORTAILS");
        }, KharZuulFilm::panser);
        moment("son depart", 34, true, () -> {
            regardHaut = 0.8;
            ordre("behemothmoon kharzuul vaincre");
        }, null);
        moment("fin de tout", 1, false, null, null);
    }

    /** The film of the 23rd of December, kept: the whole fight, from his throne to the hammer. */
    private static void scenarioDuCombat(Minecraft mc) {
        pourDeVrai = false;
        // the place: the grass and the sky of the first world, at ten in the morning
        moment("voyage", 14, false, () -> {
            mc.options.hideGui = false;
            mc.options.bobView().set(true);
            mc.options.renderDistance().set(PACK ? 6 : 8);
            ordre("gamemode creative @s");
            ordre("execute in minecraft:overworld run tp @s 0 160 0");
            ordre("time set 4000");
            ordre("gamerule doDaylightCycle false");
            ordre("gamerule doMobSpawning false");
            ordre("gamerule keepInventory true");
            ordre("gamerule sendCommandFeedback false");
            ordre("gamerule announceAdvancements false");
            ordre("difficulty hard");
        }, null);
        moment("arene", 9, false, () -> ordre("behemothmoon kharzuul arene"), null);
        moment("equipement", 3, false, () -> {
            serveur((p, k) -> equiper(p));
            placer(0.5, -24);
            regardHaut = 0.8;
        }, null);

        // the meeting
        moment("approche", 3.6, true, () -> joue(Jeu.AVANCE, false), null);
        moment("il s'eveille", 4.4, true, () -> {
            joue(Jeu.RIEN, false);
            KharZuul k = roi();
            if (k != null) {
                Audience.demander(k);
            }
        }, null);
        String[][] dits = {{"ouvre", "2", "4.6"}, {"r_silence", "0", "3.6"}, {"monde_1", "0", "6.0"}, {"monde_2", "1", "7.2"}, {"r_coeur", "0", "5.2"}, {"offre_1", "0", "5.0"}, {"offre_2", "0", "4.6"}, {"menace_1", "0", "4.6"}, {"menace_2", "0", "6.4"}, {"debout", "0", "3.4"}};
        for (String[] d : dits) {
            moment("dit " + d[0], Double.parseDouble(d[2]), true, null, i -> {
                if (i == (int) Math.round(Double.parseDouble(d[2]) * 20) - 1) {
                    repondre(d[0], Integer.parseInt(d[1]));
                }
            });
        }
        moment("il se leve", 13.4, true, null, null);

        // first phase: someone who keeps away and shoots, then someone who strikes
        moment("phase 1, a l'arc", 21, true, () -> {
            regardHaut = 0.62;
            joue(Jeu.TOURNE, true);
        }, null);
        moment("phase 1, a l'epee", 8, true, () -> joue(Jeu.MELEE, false), null);
        moment("abri", 2.5, false, () -> {
            joue(Jeu.RIEN, false);
            serveur((p, k) -> {
                if (k != null) {
                    k.moveTo(k.siege().x, k.siege().y, k.siege().z, 180, 0);
                    p.connection.teleport(k.getX(), k.siege().y + 0.05, k.getZ() - 14, 0, -5);
                    soigner(p);
                }
            });
        }, i -> {
            if (i == 20) {
                // a wall of cobblestone, set down by hand as anyone would
                serveur((p, k) -> {
                    var o = p.blockPosition();
                    for (int x = -1; x <= 1; x++) {
                        for (int y = 0; y < 3; y++) {
                            for (int z = -1; z <= 1; z++) {
                                if ((x != 0 || z != 0) && !(y == 1 && z == 1 && x == 0)) {
                                    var q = o.offset(x, y, z);
                                    p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(Items.COBBLESTONE, 64));
                                    p.serverLevel().setBlockAndUpdate(q, net.minecraft.world.level.block.Blocks.COBBLESTONE.defaultBlockState());
                                    net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent(net.minecraftforge.common.util.BlockSnapshot.create(p.level().dimension(), p.level(), q), p.serverLevel().getBlockState(q.below()), p));
                                }
                            }
                        }
                    }
                    p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ItemStack.EMPTY);
                });
            }
        });
        moment("il brise l'abri", 7, true, null, null);

        // second phase
        moment("eveil 1", 6.4, true, () -> {
            joue(Jeu.RECULE, false);
            vie(0.70);
        }, i -> {
            if (i == 40) {
                joue(Jeu.RIEN, false);
            }
        });
        moment("les morts", 17, true, () -> joue(Jeu.TOURNE, true), i -> {
            if (i > 110 && i % 24 == 0) {
                tuer(1);
            }
            if (i == 150) {
                attaque("BOULES");
            } else if (i == 230) {
                attaque("ECLAIRS");
            }
        });

        // third
        moment("eveil 2", 7.6, true, () -> {
            joue(Jeu.RECULE, false);
            serveur((p, k) -> soigner(p));
            vie(0.35);
        }, i -> {
            if (i == 50) {
                joue(Jeu.RIEN, false);
            }
        });
        moment("les ombres", 12, true, () -> {
            tuer(40);
            joue(Jeu.TOURNE, true);
        }, null);
        moment("la nuit", 8, true, () -> {
            joue(Jeu.COURT, false);
            serveur((p, k) -> {
                soigner(p);
                if (k != null) {
                    p.serverLevel().getEntitiesOfClass(dev.behemothmoon.kharzuul.Ombre.class, new AABB(k.blockPosition()).inflate(80)).forEach(net.minecraft.world.entity.Entity::kill);
                    k.ordonner("NUIT");
                }
            });
        }, null);

        // he falls, and becomes something else
        moment("chute, avant", 2.4, false, () -> {
            joue(Jeu.RIEN, false);
            serveur((p, k) -> {
                soigner(p);
                if (k != null) {
                    k.moveTo(k.siege().x, k.siege().y, k.siege().z, 180, 0);
                    p.connection.teleport(k.getX() + 3, k.siege().y + 0.05, k.getZ() - 27, 0, -12);
                    k.sauter(1, 3);
                }
            });
            regardHaut = 1.05;
        }, i -> {
            if (i == 10) {
                vie(0.0003);
            }
        });
        moment("chute", 9.6, true, () -> regardHaut = 0.9, i -> regardHaut = i > 90 ? Math.min(1.45, regardHaut + 0.02) : regardHaut);
        moment("renaissance", 13.6, true, null, i -> regardHaut = i < 140 ? 1.05 : 0.85);

        // the Primordial
        moment("meteorites", 7, true, () -> {
            regardHaut = 0.80;
            joue(Jeu.COURT, false);
            serveur((p, k) -> soigner(p));
            attaque("METEORITES");
        }, null);
        moment("vol", 27, true, () -> {
            joue(Jeu.TOURNE, false);
            regardHaut = 0.66;
            attaque("ENVOL");
        }, i -> {
            if (i > 150 && i % 45 == 0) {
                serveur((p, k) -> soigner(p));
                tuer(1);
            }
        });
        moment("eveil 5", 6.6, true, () -> {
            joue(Jeu.RECULE, false);
            serveur((p, k) -> {
                soigner(p);
                if (k != null) {
                    k.sauter(2, 1);
                    k.setHealth(k.getMaxHealth() * 0.70F);
                }
            });
        }, i -> {
            if (i == 60) {
                joue(Jeu.RIEN, false);
            }
        });
        moment("foudre", 5, true, () -> {
            phase(2, 2);
            joue(Jeu.COURT, false);
            attaque("FOUDRE");
        }, null);
        moment("wyvernes", 13, true, () -> {
            joue(Jeu.TOURNE, false);
            regardHaut = 1.1;
            attaque("AILES");
        }, null);
        moment("eveil 6", 8, true, () -> {
            regardHaut = 0.85;
            joue(Jeu.RECULE, false);
            serveur((p, k) -> {
                soigner(p);
                p.serverLevel().getEntitiesOfClass(fr.behemoon.syrkha.Syrkha.class, new AABB(p.blockPosition()).inflate(120)).forEach(net.minecraft.world.entity.Entity::discard);
                if (k != null) {
                    k.sauter(2, 2);
                    k.setHealth(k.getMaxHealth() * 0.35F);
                }
            });
        }, i -> {
            if (i == 60) {
                joue(Jeu.RIEN, false);
            }
        });
        moment("rayon", 7.2, true, () -> {
            phase(2, 3);
            joue(Jeu.COURT, false);
            attaque("RAYON");
        }, null);
        moment("aneantissement", 7.5, true, () -> {
            joue(Jeu.TOURNE, false);
            attaque("ANEANTISSEMENT");
        }, null);
        moment("marteau", 7.4, true, () -> {
            joue(Jeu.RIEN, false);
            serveur((p, k) -> soigner(p));
            attaque("MARTEAU");
        }, null);
        moment("fin", 1, false, null, null);
    }

    private static void avancer(Minecraft mc) {
        avancerDUnPas(mc);
        if (PACK && !fini) {
            mc.noRender = !filme; // (without a picture there is no render event either: the clock is wound from here)
        }
    }

    private static void avancerDUnPas(Minecraft mc) {
        if (KharZuulBanc.OUI || PACK) {
            try {
                dernier.setLong(timer, Util.getMillis() - 1_000_000_000L);
                duree.setFloat(timer, 1.0E9F);
            } catch (IllegalAccessException x) {
                finir(mc);
                return;
            }
        }
        if (moment < 0 || passer || tick >= MOMENTS.get(moment).ticks) {
            passer = false;
            moment++;
            tick = 0;
            if (moment >= MOMENTS.size()) {
                finir(mc);
                return;
            }
            Moment m = MOMENTS.get(moment);
            KharZuul k = roi();
            log("moment " + m.nom + " a " + String.format(Locale.ROOT, "%.1f", t) + " s, " + (k == null ? "sans lui" : k.clip() + " " + Math.round(100 * k.getHealth() / k.getMaxHealth()) + " %") + ", ecran " + (mc.screen == null ? "aucun" : mc.screen.getClass().getSimpleName()) + ", camera " + KharZuulCamera.etat());
            sons.println(String.format(Locale.ROOT, "P %.4f %s", t, m.nom));
            m.debut.run();
        }
        Moment m = MOMENTS.get(moment);
        if (tick % 10 == 0 && moment > 3) {
            // (whoever falls comes back up: a film of a forest is of no use to anyone)
            serveur((p, k) -> {
                if (k != null && k.siege() != null && p.getY() < k.siege().y - 5) {
                    log("le joueur est tombe");
                    p.connection.teleport(k.siege().x, k.siege().y + 0.2, k.siege().z - 14, 0, 0);
                }
            });
        }
        filme = m.filme;
        mc.getToasts().clear();
        // where he is drawn, against where he is: a blow must come from what one sees
        KharZuul vu = roi();
        if (vu != null && filme) {
            Vec3 ici = vu.position();
            serveur((p, k) -> {
                double d = k == null ? 0 : k.position().distanceTo(ici);
                ecartMax = Math.max(ecartMax, d);
                ecartLong = d > 1.2 ? ecartLong + 1 : 0;
                if (ecartLong == 6) {
                    log(String.format(Locale.ROOT, "ECART de %.1f blocs entre l'ecran et le serveur, %s", d, k.clip()));
                }
            });
        }
        m.chaque.accept(tick);
        tick++;
        if (filme) {
            for (var q : KharZuulMusique.volumes().entrySet()) {
                sons.println(String.format(Locale.ROOT, "M %.4f %s %.3f", t, q.getKey(), q.getValue()));
            }
        }
        bouger(mc);
    }

    // ------------------------------------------------------------------ the hands and the eyes of the player

    private static void touche(KeyMapping k, boolean b) {
        k.setDown(b);
    }

    private static void lacher(Minecraft mc) {
        for (KeyMapping k : new KeyMapping[]{mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keyUse, mc.options.keySprint, mc.options.keyJump}) {
            touche(k, false);
        }
    }

    private static void bouger(Minecraft mc) {
        LocalPlayer p = mc.player;
        KharZuul k = roi();
        lacher(mc);
        if (jeu == Jeu.DROIT && p != null && mc.screen == null) {
            touche(mc.options.keyUp, true);
            touche(mc.options.keySprint, tick > 30);
            return;
        }
        if (p == null || k == null || mc.screen != null || jeu == Jeu.RIEN) {
            return;
        }
        Vec3 c = k.siege() == null ? k.position() : k.siege(), d = p.position().subtract(k.position()).multiply(1, 0, 1), centre = p.position().subtract(c).multiply(1, 0, 1);
        double l = Math.max(0.1, d.length());
        d = d.scale(1 / l);
        Vec3 cote = new Vec3(d.z, 0, -d.x).scale(sens), v = Vec3.ZERO;
        if (tick % 110 == 109 && jeu != Jeu.COTE) {
            sens = -sens;
        }
        double veut = k.variant() == 2 ? 24 : 17;
        switch (jeu) {
            case TOURNE -> v = cote.add(d.scale(l < veut - 2 ? 0.7 : l > veut + 5 ? -0.7 : 0));
            case COURT -> v = cote.scale(1.0).add(d.scale(l < veut ? 0.5 : -0.4));
            case MELEE -> {
                v = l > 4.2 ? d.scale(-1) : cote.scale(0.4);
                if (l < 5.6 && tick % 9 == 0 && mc.gameMode != null) {
                    mc.gameMode.attack(p, k);
                    p.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                }
            }
            case RECULE -> v = l < 27 ? d : Vec3.ZERO;
            case AVANCE -> v = d.scale(-1);
            case COTE -> v = cote.add(d.scale(l < 22 ? 0.4 : 0));
            default -> {
            }
        }
        if (centre.length() > 29) {
            v = v.scale(0.6).add(centre.normalize().scale(-1.5));
        }
        if (v.lengthSqr() > 0.01) {
            v = v.normalize();
            float y = p.getYRot() * Mth.DEG_TO_RAD;
            double av = -v.x * Mth.sin(y) + v.z * Mth.cos(y), ga = v.x * Mth.cos(y) + v.z * Mth.sin(y);
            touche(mc.options.keyUp, av > 0.38);
            touche(mc.options.keyDown, av < -0.38);
            touche(mc.options.keyLeft, ga > 0.38);
            touche(mc.options.keyRight, ga < -0.38);
            touche(mc.options.keySprint, jeu == Jeu.COURT || jeu == Jeu.MELEE);
        }
        if (arc) {
            touche(mc.options.keyUse, tick % 30 < 23);
        }
        touche(mc.options.keyJump, jeu == Jeu.COURT && tick % 37 == 5);
    }

    /** His eyes go to him, image after image, as a hand moves a mouse: not at once. */
    private static void regarder(Minecraft mc) {
        LocalPlayer p = mc.player;
        KharZuul k = roi();
        if (p != null && mc.screen == null && (fixe != null || jeu == Jeu.DROIT)) {
            float a = fixe == null ? 0 : fixe[0], b = fixe == null ? 1 : fixe[1];
            p.setYRot(p.getYRot() + Mth.clamp(Mth.wrapDegrees(a - p.getYRot()) * 0.13F, -14, 14));
            p.setXRot(p.getXRot() + Mth.clamp((b - p.getXRot()) * 0.11F, -8, 8));
            p.yRotO = p.getYRot();
            p.xRotO = p.getXRot();
            return;
        }
        if (p == null || k == null && VeshFilm.vise() == null || mc.screen != null) {
            return;
        }
        float partial = mc.getFrameTime();
        Vec3 but = k == null ? VeshFilm.vise() : k.getPosition(partial).add(0, k.getBbHeight() * regardHaut, 0);
        if (regardeAiles) {
            // one of the wyverns comes: he looks at her
            fr.behemoon.syrkha.Syrkha s = null;
            for (var x : mc.level.entitiesForRendering()) {
                if (x instanceof fr.behemoon.syrkha.Syrkha q && q.isAlive() && (q.doing().startsWith("HOVER") || q.doing().startsWith("SWOOP")) && (s == null || q.distanceToSqr(p) < s.distanceToSqr(p))) {
                    s = q;
                }
            }
            if (s != null) {
                but = s.getPosition(partial).add(0, 2.2, 0);
            }
        }
        Vec3 d = but.subtract(p.getEyePosition(partial));
        float y = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), x = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
        if (jeu == Jeu.COURT) {
            // someone who runs does not look straight at him
            y += 16 * sens;
        }
        float dy = Mth.wrapDegrees(y - p.getYRot());
        p.setYRot(p.getYRot() + Mth.clamp(dy * 0.13F, -14, 14));
        p.setXRot(Mth.clamp(p.getXRot() + Mth.clamp((x - p.getXRot()) * 0.11F, -8, 8), -88, 88));
        p.yRotO = p.getYRot();
        p.xRotO = p.getXRot();
    }
}
