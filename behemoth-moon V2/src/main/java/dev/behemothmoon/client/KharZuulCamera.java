package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.kharzuul.KharZuul;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * The way the meeting with Khar'Zuul is filmed: from the air around the two of them, over a shoulder, close to his face, and through the
 * player's own eyes when he leans over him. The player's own camera is only moved, never replaced: it is put back as it was at the end.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class KharZuulCamera {

    /** One way of looking at the scene. */
    public enum Plan { DRONE, EPAULE_JOUEUR, EPAULE_ROI, VISAGE, AERIEN, YEUX, ETOILE, REVEIL, DEBOUT, DESCEND, FACE }

    private static Method placer;
    private static boolean cherche;

    private static Plan plan;
    private static int roi;
    private static double debut;
    private static int numero;
    /** The camera the player had chosen. */
    private static CameraType avant;
    private static Vec3 ou, vers;
    private static double champ = 1;

    private KharZuulCamera() {
    }

    public static boolean active() {
        return plan != null;
    }

    public static Plan plan() {
        return plan;
    }

    /** For the pictures: where it stands. */
    public static String etat() {
        return plan + " " + (ou == null ? "" : String.format(java.util.Locale.ROOT, "%.1f %.1f %.1f", ou.x, ou.y, ou.z));
    }

    private static double temps() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : (mc.level.getGameTime() + mc.getFrameTime()) / 20.0;
    }

    /** A new shot (nothing happens when it is already the one under way). */
    public static void filmer(int entite, Plan p) {
        if (plan == p && roi == entite || methode() == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (plan == null) {
            avant = mc.options.getCameraType();
        }
        plan = p;
        roi = entite;
        debut = temps();
        numero++;
        ou = null;
        if (p != Plan.YEUX) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    public static void rendre() {
        if (plan != null) {
            Minecraft.getInstance().options.setCameraType(avant == null ? CameraType.FIRST_PERSON : avant);
        }
        plan = null;
        ou = null;
        champ = 1;
    }

    private static Method methode() {
        if (!cherche) {
            cherche = true;
            for (Method m : Camera.class.getDeclaredMethods()) {
                if (m.getReturnType() == void.class && !Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 1 && m.getParameterTypes()[0] == Vec3.class) {
                    m.setAccessible(true);
                    placer = m;
                }
            }
            if (placer == null) {
                BehemothMoon.LOGGER.warn("[Behemoon] the camera cannot be moved here: he is spoken to face to face");
            }
        }
        return placer;
    }

    private static double doux(double x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    private static Vec3 autour(Vec3 c, double cap, double r, double haut) {
        double a = Math.toRadians(cap);
        return c.add(-Math.sin(a) * r, haut, Math.cos(a) * r);
    }

    /** {where the camera is, what it looks at}, or null: the player's own eyes. */
    private static Vec3[] voir(KharZuul k, LocalPlayer p, double t, float partial) {
        Vec3 yeux = p.getEyePosition(partial), siege = k.siege() == null ? k.getPosition(partial) : k.siege(), corps = k.getPosition(partial), tete = tete(k, partial);
        Vec3 pied = p.getPosition(partial);
        float cap = k.siege() == null ? k.yBodyRot : k.siegeCap();
        // from him to the player, on the ground
        Vec3 d = pied.subtract(corps).multiply(1, 0, 1);
        d = d.lengthSqr() < 0.5 ? Vec3.directionFromRotation(0, cap) : d.normalize();
        Vec3 cote = new Vec3(d.z, 0, -d.x);
        double versJoueur = Math.toDegrees(Math.atan2(-d.x, d.z));
        Vec3 milieu = corps.lerp(pied, 0.45);
        int sens = numero % 2 == 0 ? 1 : -1;
        return switch (plan) {
            case DRONE -> {
                // it flies round the two of them, high enough to see the whole arena
                double r = 13.0 - 1.8 * doux(t / 9), h = 6.6 - 1.2 * doux(t / 10);
                yield new Vec3[]{autour(milieu, versJoueur + sens * (62 + 5.6 * t), r, h), corps.lerp(pied, 0.38).add(0, 2.2, 0)};
            }
            case AERIEN -> {
                double u = doux(t / 3.2);
                yield new Vec3[]{autour(milieu, versJoueur + sens * (40 + 14 * t), 12 + 7.5 * u, 5 + 7.5 * u), milieu.add(0, 3.0 - 1.4 * u, 0)};
            }
            case EPAULE_JOUEUR -> new Vec3[]{yeux.add(d.scale(2.7 - 0.05 * t)).add(cote.scale(sens * (1.35 + 0.03 * t))).add(0, 0.55, 0), tete.add(0, -0.6, 0)};
            case EPAULE_ROI -> new Vec3[]{tete.add(d.scale(-3.6)).add(cote.scale(sens * (3.7 - 0.05 * t))).add(0, 1.9, 0), yeux.add(0, -0.3, 0)};
            case VISAGE -> new Vec3[]{tete.add(d.scale(4.4 - 0.10 * Math.min(t, 8))).add(cote.scale(sens * 1.7)).add(0, -0.75, 0), tete.add(0, -0.62, 0)};
            case ETOILE -> {
                // low at the foot of the steps: the star comes down on him, and the eyes come down with it
                double u = doux((t - 0.6) / 1.5);
                Vec3 c = siege.add(Vec3.directionFromRotation(0, cap).scale(12.5)).add(cote.scale(sens * 4.5)).add(0, 1.3, 0);
                yield new Vec3[]{c, siege.add(0, Mth.lerp(u, 21, 5.6), 0)};
            }
            case REVEIL -> new Vec3[]{tete.add(Vec3.directionFromRotation(0, cap).scale(5.6 - 0.45 * Math.min(4, t))).add(cote.scale(sens * 0.9)).add(0, -0.9, 0), tete.add(0, -0.25, 0)};
            case DEBOUT -> {
                // from the ground: he grows
                Vec3 c = siege.add(Vec3.directionFromRotation(0, cap).scale(8.6)).add(cote.scale(-sens * 3.8)).add(0, 0.7 + 0.35 * t, 0);
                yield new Vec3[]{c, tete.add(0, -0.4, 0)};
            }
            case DESCEND -> new Vec3[]{corps.add(cote.scale(sens * 9.5)).add(Vec3.directionFromRotation(0, cap).scale(4.2 - 0.5 * t)).add(0, 2.4, 0), corps.add(0, 4.3, 0)};
            case FACE -> new Vec3[]{yeux.add(d.scale(3.4 - 0.15 * t)).add(cote.scale(sens * 1.5)).add(0, 0.9, 0), tete.add(0, -1.0, 0)};
            case YEUX -> t < 1.15 && ou != null ? new Vec3[]{yeux, tete} : null;
        };
    }

    private static Vec3 tete(KharZuul k, float partial) {
        return k.visage().subtract(k.position()).add(k.getPosition(partial)).add(0, 0.35, 0);
    }

    /** Before everything that shakes it, after everything that sets it. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void angles(ViewportEvent.ComputeCameraAngles e) {
        if (plan == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || !(mc.level.getEntity(roi) instanceof KharZuul k) || !p.isAlive()) {
            rendre();
            return;
        }
        float partial = (float) e.getPartialTick();
        double t = temps() - debut;
        Vec3[] v = voir(k, p, t, partial);
        if (v == null) {
            champ = 0.80;
            if (mc.options.getCameraType() != CameraType.FIRST_PERSON) {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                v = new Vec3[]{p.getEyePosition(partial), tete(k, partial)}; // (this image was prepared for another camera)
            } else {
                return;
            }
        }
        Vec3 c = v[0], but = v[1];
        if (plan == Plan.YEUX) {
            // the eye of the camera flies into the player's
            double u = doux(t / 1.1);
            c = depart.lerp(v[0], u);
            but = departVers.lerp(v[1], doux(t / 0.8));
            champ = Mth.lerp(u, champ, 0.80);
            if (c.distanceTo(v[0]) < 1.6 && mc.options.getCameraType() != CameraType.FIRST_PERSON) {
                mc.options.setCameraType(CameraType.FIRST_PERSON); // (his own head is not drawn any more)
            }
        } else {
            c = degager(mc, p, but, c);
            champ = plan == Plan.VISAGE || plan == Plan.REVEIL ? 0.72 : plan == Plan.EPAULE_JOUEUR || plan == Plan.EPAULE_ROI ? 0.86 : 1.0;
            depart = c;
            departVers = but;
        }
        ou = c;
        vers = but;
        try {
            methode().invoke(e.getCamera(), c);
        } catch (ReflectiveOperationException x) {
            rendre();
            return;
        }
        Vec3 d = but.subtract(c);
        // (a hand holds it: it breathes)
        e.setYaw((float) (Math.toDegrees(Math.atan2(-d.x, d.z)) + 0.35 * Math.sin(t * 0.9)));
        e.setPitch((float) (-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())) + 0.25 * Math.sin(t * 1.3 + 1)));
        e.setRoll((float) (0.3 * Math.sin(t * 0.7)));
    }

    private static Vec3 depart = Vec3.ZERO, departVers = Vec3.ZERO;

    /** Nothing between it and what it looks at. */
    private static Vec3 degager(Minecraft mc, LocalPlayer p, Vec3 but, Vec3 c) {
        HitResult h = mc.level.clip(new ClipContext(but, c, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
        if (h.getType() == HitResult.Type.MISS) {
            return c;
        }
        Vec3 d = c.subtract(but);
        double l = Math.max(1.2, h.getLocation().distanceTo(but) - 0.45);
        return but.add(d.normalize().scale(Math.min(l, d.length())));
    }

    @SubscribeEvent
    public static void champ(ViewportEvent.ComputeFov e) {
        if (plan != null && e.usedConfiguredFov()) {
            e.setFOV(Mth.lerp(0.85, e.getFOV(), 70) * champ);
        }
    }
}
