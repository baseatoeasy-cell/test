package dev.behemothmoon.client;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * v2.38.2 - where the bones of a player really are, as he has just been drawn (Alexandre, 26/12: "the effects must be glued to the armours",
 * the flames stayed in the air when he crouched). The armour leaves here the place of each part when it is drawn: by the game, crouching,
 * running, with Better Combat's gestures ({@link HeritageArmorModel}), or by Epic Fight ({@link dev.behemothmoon.client.compat.EpicFightGlow}).
 * The auras then hang on it. Positions are given as in the models: sixteenths of a block, y down from the neck, the back at +z.
 */
public final class Squelette {

    public static final int TETE = 0, CORPS = 1, BRAS_D = 2, BRAS_G = 3, JAMBE_D = 4, JAMBE_G = 5;
    private static final float[][] PIVOTS = {{0, 0, 0}, {0, 0, 0}, {-5, 2, 0}, {5, 2, 0}, {-1.9F, 12, 0}, {1.9F, 12, 0}};
    private static final Map<Integer, Squelette> TOUS = new HashMap<>();
    private static long image = 1;
    /** For the tests: how many auras hung on true bones in the last frame. */
    static int tenus;

    private final Matrix4f[] os = {new Matrix4f(), new Matrix4f(), new Matrix4f(), new Matrix4f(), new Matrix4f(), new Matrix4f()};
    private final long[] vu = new long[6];
    private float cape;
    private Matrix4f monde;
    private Vec3 oeil = Vec3.ZERO;

    private Squelette() {
    }

    static void vider() {
        TOUS.clear();
    }

    /** The next frame begins: what was left for this one is no longer true. */
    static void suivante() {
        image++;
        tenus = 0;
        if (TOUS.size() > 64) {
            TOUS.values().removeIf(s -> image - s.vu[CORPS] > 200);
        }
    }

    private static Squelette de(LivingEntity e) {
        return TOUS.computeIfAbsent(e.getId(), k -> new Squelette());
    }

    static void cape(LivingEntity e, float angle) {
        if (e instanceof Player) {
            de(e).cape = angle;
        }
    }

    /** The game's own way: the part's place, its joint already turned. */
    static void vanilla(LivingEntity e, int part, Matrix4f joint) {
        if (e instanceof Player) {
            Squelette s = de(e);
            s.os[part].set(joint).translate(-PIVOTS[part][0] / 16, -PIVOTS[part][1] / 16, -PIVOTS[part][2] / 16).scale(1 / 16F);
            s.vu[part] = image;
        }
    }

    /** Epic Fight's way: what it does to the skin that hangs on this bone (its body stands on its feet, facing the other way). */
    public static void epicFight(LivingEntity e, int part, Matrix4f skin) {
        if (e instanceof Player) {
            Squelette s = de(e);
            s.os[part].set(skin).translate(0, 1.5F, 0).scale(-1 / 16F, -1 / 16F, 1 / 16F);
            s.vu[part] = image;
        }
    }

    /** His bones in this very frame, or nothing if nobody has drawn him in it. */
    static Squelette lire(Player p, Matrix4f view, Vec3 eye, Vec3 at) {
        Squelette s = TOUS.get(p.getId());
        if (s == null) {
            return null;
        }
        for (int i = TETE; i <= BRAS_G; i++) {
            if (s.vu[i] != image) {
                return null;
            }
        }
        s.monde = new Matrix4f(view).invert();
        s.oeil = eye;
        Vec3 chest = s.point(CORPS, 0, 6, 0);
        if (!(chest.distanceToSqr(at.add(0, 1, 0)) < 3 * 3)) { // (drawn elsewhere: a screen, a shadow)
            return null;
        }
        tenus++;
        return s;
    }

    Vec3 point(int part, double x, double y, double z) {
        Vector3f v = new Vector3f((float) x, (float) y, (float) z);
        os[part].transformPosition(v);
        monde.transformPosition(v);
        return oeil.add(v.x, v.y, v.z);
    }

    float cape() {
        return cape;
    }

    /** A point of the cape (from its own top edge), as it swings: where it is for the body. */
    static double[] surLaCape(float angle, double x, double y, double z) {
        double c = Mth.cos(angle), s = Mth.sin(angle);
        return new double[]{x, 0.42 + y * c - z * s, 2.84 + y * s + z * c};
    }
}
