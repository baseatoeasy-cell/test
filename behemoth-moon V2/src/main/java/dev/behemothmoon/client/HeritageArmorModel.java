package dev.behemothmoon.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.model.MoonArmorModel;
import dev.behemothmoon.heritage.Heritages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * v2.37.0 - a heritage suit worn: ChatGPT's own geometry (tools/v237/heritages_modeles.py: every face by the part of the body it hangs
 * on), one model for each of the four pieces. It draws its faces itself (each has its own place in the atlas and its own slope, which
 * the game's boxes cannot say), and keeps the same faces in the game's parts for the mods that read those: Epic Fight bends the
 * armour from them. The cape, the plume, the halo and the shoulder's dragon move a little.
 */
public final class HeritageArmorModel extends MoonArmorModel {

    private static final Map<String, HeritageArmorModel> MODELES = new HashMap<>();
    private static final Map<String, JsonObject> FICHIERS = new HashMap<>();
    private static final float[][] PIVOTS = {{0, 0, 0}, {0, 0, 0}, {-5, 2, 0}, {5, 2, 0}, {-1.9F, 12, 0}, {1.9F, 12, 0}};
    private static final String[] CORPS = {"head", "body", "right_arm", "left_arm", "right_leg", "left_leg"};

    /** Faces: x, y, z, u, v four times, then the normal. */
    private record Bout(String nom, String corps, Vector3f pivot, float[][] faces) {
    }

    private final Map<String, List<Bout>> bouts = new HashMap<>();
    /** How the hanging things are leaning, for the one being drawn. */
    private float cape, plume, halo;
    private boolean dragon = true;
    /** Who wears the piece being drawn. */
    private LivingEntity porteur;

    private HeritageArmorModel(ModelPart root, Map<String, List<Bout>> b) {
        super(root);
        bouts.putAll(b);
    }

    public static void vider() {
        MODELES.clear();
        FICHIERS.clear();
    }

    public static HeritageArmorModel forSlot(String suit, EquipmentSlot slot) {
        return MODELES.computeIfAbsent(suit + "/" + slot.getName(), k -> lire(suit, slot));
    }

    private static HeritageArmorModel lire(String suit, EquipmentSlot slot) {
        Map<String, List<Bout>> all = new HashMap<>();
        for (String c : CORPS) {
            all.put(c, new ArrayList<>());
        }
        JsonObject f = FICHIERS.computeIfAbsent(suit, k -> {
            try (Reader r = new InputStreamReader(Minecraft.getInstance().getResourceManager().open(BehemothMoon.id("heritages/" + k + ".json")), StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(r).getAsJsonObject();
            } catch (java.io.IOException | RuntimeException e) {
                BehemothMoon.LOGGER.error("[Behemoon] the suit {} cannot be drawn: {}", k, e.toString());
                return new JsonObject();
            }
        });
        String piece = switch (slot) {
            case HEAD -> "helmet";
            case CHEST -> "chestplate";
            case LEGS -> "leggings";
            default -> "boots";
        };
        if (f.has(piece)) {
            for (Map.Entry<String, JsonElement> e : f.getAsJsonObject(piece).entrySet()) {
                JsonObject o = e.getValue().getAsJsonObject();
                JsonArray p = o.getAsJsonArray("pivot"), q = o.getAsJsonArray("quads");
                float[][] faces = new float[q.size()][23];
                for (int i = 0; i < faces.length; i++) {
                    JsonArray a = q.get(i).getAsJsonArray();
                    for (int j = 0; j < 23; j++) {
                        faces[i][j] = a.get(j).getAsFloat();
                    }
                }
                String part = o.get("part").getAsString();
                all.get(part).add(new Bout(e.getKey(), part, new Vector3f(p.get(0).getAsFloat(), p.get(1).getAsFloat(), p.get(2).getAsFloat()), faces));
            }
        }
        Map<String, ModelPart> parts = new HashMap<>();
        for (int i = 0; i < CORPS.length; i++) {
            Map<String, ModelPart> children = new HashMap<>();
            List<ModelPart.Cube> own = new ArrayList<>();
            for (Bout b : all.get(CORPS[i])) {
                if (b.nom.equals(CORPS[i])) {
                    own.addAll(Cubes.de(b.faces, i, 0, 0));
                } else {
                    children.put(b.nom, part(Cubes.de(b.faces, i, b.pivot.x, b.pivot.y), Map.of(), b.pivot.x, b.pivot.y, b.pivot.z));
                }
            }
            parts.put(CORPS[i], part(own, children, PIVOTS[i][0], PIVOTS[i][1], PIVOTS[i][2]));
        }
        parts.put("hat", part(List.of(), Map.of(), 0, 0, 0));
        return new HeritageArmorModel(part(List.of(), parts, 0, 0, 0), all);
    }

    private static ModelPart part(List<ModelPart.Cube> cubes, Map<String, ModelPart> children, float x, float y, float z) {
        ModelPart p = new ModelPart(cubes, children);
        PartPose at = PartPose.offset(x, y, z);
        p.setInitialPose(at);
        p.loadPose(at);
        return p;
    }

    /** What hangs follows the wearer's pace; the dragon has left the shoulder when it is on the hand. */
    public void porter(LivingEntity e, float partial) {
        float t = e.tickCount + partial, pace = Math.min(1, e.walkAnimation.speed(partial)), wind = (float) Mth.clamp(e.getDeltaMovement().y, -0.8, 0.4);
        cape = 0.035F + 0.02F * Mth.sin(t * 0.13F) + pace * (0.42F + 0.05F * Mth.sin(t * 0.7F)) + (e.onGround() ? 0 : Math.max(0, -wind) * 1.1F);
        if (e.isCrouching()) {
            cape += 0.12F;
        }
        plume = 0.03F * Mth.sin(t * 0.13F) + pace * 0.16F;
        halo = 0.05F * Mth.sin(t * 0.09F);
        dragon = !(e.getMainHandItem().is(Heritages.objet("legion_dragon")) || e.getOffhandItem().is(Heritages.objet("legion_dragon")));
        porteur = e;
        if (!bouts.get("body").isEmpty()) {
            Squelette.cape(e, cape); // (v2.38.2: the flames of the cape swing with it)
        }
        // v2.38.1: the same for whoever draws the game's parts instead (Epic Fight in its battle mode)
        if (body.hasChild("cape")) {
            body.getChild("cape").xRot = cape;
        }
        if (head.hasChild("plume")) {
            head.getChild("plume").xRot = plume;
        }
        if (head.hasChild("aureole")) {
            head.getChild("aureole").zRot = halo;
        }
        if (leftArm.hasChild("tete_epaule")) {
            ModelPart d = leftArm.getChild("tete_epaule");
            d.xScale = d.yScale = d.zScale = dragon ? 1 : 0.001F;
        }
    }

    private ModelPart membre(String c) {
        return switch (c) {
            case "head" -> head;
            case "body" -> body;
            case "right_arm" -> rightArm;
            case "left_arm" -> leftArm;
            case "right_leg" -> rightLeg;
            default -> leftLeg;
        };
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        for (String c : CORPS) {
            ModelPart m = membre(c);
            List<Bout> l = bouts.get(c);
            if (!m.visible || l.isEmpty()) {
                continue;
            }
            ps.pushPose();
            if (young) { // (as the game draws the young: half the body, a larger head)
                if (c.equals("head")) {
                    ps.scale(0.75F, 0.75F, 0.75F);
                    ps.translate(0, 1, 0);
                } else {
                    ps.scale(0.5F, 0.5F, 0.5F);
                    ps.translate(0, 1.5F, 0);
                }
            }
            m.translateAndRotate(ps);
            if (porteur != null && !young) {
                Squelette.vanilla(porteur, java.util.Arrays.asList(CORPS).indexOf(c), ps.last().pose());
            }
            for (Bout x : l) {
                if (x.nom.equals("tete_epaule") && !dragon) {
                    continue;
                }
                ps.pushPose();
                if (!x.nom.equals(c)) {
                    ps.translate(x.pivot.x / 16, x.pivot.y / 16, x.pivot.z / 16);
                    switch (x.nom) {
                        case "cape" -> ps.mulPose(com.mojang.math.Axis.XP.rotation(cape));
                        case "plume" -> ps.mulPose(com.mojang.math.Axis.XP.rotation(plume));
                        case "aureole" -> ps.mulPose(com.mojang.math.Axis.ZP.rotation(halo));
                        default -> {
                        }
                    }
                }
                dessiner(x.faces, ps.last().pose(), ps.last().normal(), vc, light, overlay, r, g, b, a);
                ps.popPose();
            }
            ps.popPose();
        }
    }

    private static void dessiner(float[][] faces, Matrix4f m, Matrix3f n, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        Vector4f p = new Vector4f();
        Vector3f k = new Vector3f();
        for (float[] f : faces) {
            n.transform(k.set(f[20], f[21], f[22]));
            for (int i = 0; i < 4; i++) {
                int j = i * 5;
                m.transform(p.set(f[j] / 16, f[j + 1] / 16, f[j + 2] / 16, 1));
                vc.vertex(p.x, p.y, p.z, r, g, b, a, f[j + 3], f[j + 4], overlay, light, k.x, k.y, k.z);
            }
        }
    }

    /**
     * The same faces in the game's own boxes, six by six; if they cannot be made, Epic Fight shows none and the rest goes on.
     *
     * <p>v2.38.1: Epic Fight (up to 20.14.17 at least) reads the body and the limbs as if every face were square to the axes: a face that
     * leans has no direction for it and the game stops ("directionIn is null"). So these copies are given the nearest direction, their
     * corners in the order it expects (top edge first), and the faces it would cut askew at the waist, the elbow or the knee come cut
     * already. The head only follows its bone: it keeps its true slopes.
     */
    static final class Cubes {
        private static Constructor<?> polygone, sommet;
        private static Field faces, normale;
        private static boolean perdu;
        /** Where Epic Fight bends the body, the arms and the legs, in the model's own height. */
        private static final float[] TAILLE = {1.6667F, 3.8334F, 6, 8.1667F, 10.3334F}, COUDE = {5}, GENOU = {18};
        private static final float EPS = 0.002F;
        /** For the tests: faces given, faces cut beforehand, faces left without a direction. */
        static int donnees, coupees, sansDirection;

        private static void ouvrir() throws ReflectiveOperationException {
            Class<?> poly = null, vert = null;
            for (Class<?> c : ModelPart.class.getDeclaredClasses()) {
                if (c.getSimpleName().equals("Polygon")) {
                    poly = c;
                } else if (c.getSimpleName().equals("Vertex")) {
                    vert = c;
                }
            }
            if (poly == null || vert == null) {
                throw new ReflectiveOperationException("the game's boxes are not as they were");
            }
            sommet = vert.getDeclaredConstructor(float.class, float.class, float.class, float.class, float.class);
            polygone = poly.getDeclaredConstructor(vert.arrayType(), float.class, float.class, float.class, float.class, float.class, float.class, boolean.class, Direction.class);
            for (Field f : ModelPart.Cube.class.getDeclaredFields()) {
                if (f.getType() == poly.arrayType()) {
                    faces = f;
                }
            }
            for (Field f : poly.getDeclaredFields()) {
                if (f.getType() == Vector3f.class) {
                    normale = f;
                }
            }
            sommet.setAccessible(true);
            polygone.setAccessible(true);
            faces.setAccessible(true);
            normale.setAccessible(true);
        }

        /** @param corps the place in {@link #CORPS}; dx, dy: where the piece hangs from it */
        static List<ModelPart.Cube> de(float[][] quads, int corps, float dx, float dy) {
            List<ModelPart.Cube> out = new ArrayList<>();
            if (perdu) {
                return out;
            }
            try {
                if (polygone == null) {
                    ouvrir();
                }
                Class<?> coin = sommet.getDeclaringClass();
                float[] plans = corps == 0 ? null : corps == 1 ? TAILLE.clone() : corps < 4 ? COUDE.clone() : GENOU.clone();
                for (int i = 0; plans != null && i < plans.length; i++) {
                    plans[i] -= PIVOTS[corps][1] + dy;
                }
                for (int i = 0; i < quads.length; i += 6) {
                    List<float[]> l = new ArrayList<>();
                    for (int j = i; j < Math.min(i + 6, quads.length); j++) {
                        if (plans == null) {
                            l.add(quads[j]);
                        } else {
                            preparer(quads[j], plans, corps == 1 ? -PIVOTS[corps][0] - dx : Float.NaN, l);
                        }
                    }
                    ModelPart.Cube c = new ModelPart.Cube(0, 0, 0, 0, 0, 1, 1, 1, 0, 0, 0, false, 512, 512, EnumSet.of(Direction.UP));
                    Object sides = java.lang.reflect.Array.newInstance(polygone.getDeclaringClass(), l.size());
                    for (int j = 0; j < l.size(); j++) {
                        float[] f = l.get(j);
                        Direction d = Direction.getNearest(f[20], f[21], f[22]);
                        Object v = java.lang.reflect.Array.newInstance(coin, 4);
                        for (int k = 0; k < 4; k++) {
                            java.lang.reflect.Array.set(v, k, sommet.newInstance(f[k * 5], f[k * 5 + 1], f[k * 5 + 2], 0F, 0F));
                        }
                        // (it gives the corners its own places in the picture: ours are put back after)
                        Object p = polygone.newInstance(v, f[8] * 512, f[9] * 512, f[3] * 512, f[14] * 512, 512F, 512F, false, d);
                        for (int k = 0; k < 4; k++) {
                            java.lang.reflect.Array.set(v, k, sommet.newInstance(f[k * 5], f[k * 5 + 1], f[k * 5 + 2], f[k * 5 + 3], f[k * 5 + 4]));
                        }
                        Vector3f n = (Vector3f) normale.get(p);
                        if (plans == null) {
                            n.set(f[20], f[21], f[22]);
                        } else if (!n.equals(d.step())) {
                            sansDirection++;
                        }
                        donnees++;
                        java.lang.reflect.Array.set(sides, j, p);
                    }
                    faces.set(c, sides);
                    out.add(c);
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                perdu = true;
                BehemothMoon.LOGGER.warn("[Behemoon] the heritage suits have no boxes for other mods (Epic Fight): {}", e.toString());
                return new ArrayList<>();
            }
            return out;
        }

        /** The face with its corners in the best order, or cut at the joints when no order does. */
        private static void preparer(float[] f, float[] plans, float milieu, List<float[]> out) {
            float[] best = null;
            int least = Integer.MAX_VALUE;
            for (int r = 0; r < 4 && least > 0; r++) {
                float[] g = f.clone();
                for (int k = 0; k < 20; k++) {
                    g[k] = f[(k + r * 5) % 20];
                }
                int c = defaut(g, plans, milieu);
                if (c < least) {
                    least = c;
                    best = g;
                }
            }
            if (least < 10) {
                out.add(best);
                return;
            }
            coupees++;
            List<List<float[]>> bits = new ArrayList<>();
            List<float[]> whole = new ArrayList<>();
            for (int k = 0; k < 4; k++) {
                whole.add(java.util.Arrays.copyOfRange(f, k * 5, k * 5 + 5));
            }
            bits.add(whole);
            if (!Float.isNaN(milieu)) {
                bits = trancher(bits, 0, milieu);
            }
            for (float y : plans) {
                bits = trancher(bits, 1, y);
            }
            for (List<float[]> b : bits) {
                for (int k = 1; k + 1 < b.size(); k += 2) {
                    float[][] four = {b.get(0), b.get(k), b.get(k + 1), b.get(Math.min(k + 2, b.size() - 1))};
                    float[] g = f.clone();
                    for (int q = 0; q < 4; q++) {
                        System.arraycopy(four[q], 0, g, q * 5, 5);
                    }
                    out.add(g);
                }
            }
        }

        /** What Epic Fight would do wrong with this face: 0 nothing, 1 a bend it does not follow, more: a face drawn askew. */
        private static int defaut(float[] f, float[] plans, float milieu) {
            int c = 0;
            if (!Float.isNaN(milieu) && f[5] < milieu != f[10] < milieu) {
                c = 20;
            }
            float low = Math.min(Math.min(f[1], f[6]), Math.min(f[11], f[16])), high = Math.max(Math.max(f[1], f[6]), Math.max(f[11], f[16]));
            for (float y : plans) {
                if (f[6] < y != f[11] < y) {
                    float t = (y - f[1]) / (f[16] - f[1]);
                    if (!(t > -0.02F && t < 1.02F)) {
                        c = Math.max(c, 50);
                    }
                    if (Math.abs(f[8] - f[13]) > 1.0E-5F || Math.abs(f[3] - f[18]) > 1.0E-5F || Math.abs(f[4] - f[9]) > 1.0E-5F || Math.abs(f[14] - f[19]) > 1.0E-5F) {
                        c = Math.max(c, 30); // (the picture lies on its side there)
                    }
                } else if (low + 0.001F < y && y < high - 0.001F) {
                    c = Math.max(c, Float.isNaN(milieu) ? 10 : 1);
                }
            }
            return c;
        }

        private static List<List<float[]>> trancher(List<List<float[]>> bits, int axe, float ou) {
            List<List<float[]>> out = new ArrayList<>();
            for (List<float[]> b : bits) {
                for (int side = -1; side <= 1; side += 2) {
                    List<float[]> l = new ArrayList<>();
                    boolean through = false;
                    for (int k = 0; k < b.size(); k++) {
                        float[] p = b.get(k), q = b.get((k + 1) % b.size());
                        float dp = (p[axe] - ou) * side, dq = (q[axe] - ou) * side;
                        if (dp >= 0) {
                            l.add(p.clone());
                            through |= dp > EPS * 2;
                        }
                        if (dp > 0 && dq < 0 || dp < 0 && dq > 0) {
                            float t = dp / (dp - dq);
                            float[] m = new float[5];
                            for (int z = 0; z < 5; z++) {
                                m[z] = p[z] + (q[z] - p[z]) * t;
                            }
                            m[axe] = ou;
                            l.add(m);
                        }
                    }
                    if (l.size() < 3 || !through) {
                        continue;
                    }
                    for (float[] p : l) { // (a hair inside, so that it is not cut again)
                        if ((p[axe] - ou) * side < EPS) {
                            p[axe] = ou + side * EPS;
                        }
                    }
                    out.add(l);
                }
            }
            return out;
        }
    }
}
