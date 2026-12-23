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
import java.util.Set;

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
                    own.addAll(Cubes.de(b.faces));
                } else {
                    children.put(b.nom, part(Cubes.de(b.faces), Map.of(), b.pivot.x, b.pivot.y, b.pivot.z));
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

    /** The same faces in the game's own boxes, six by six; if they cannot be made, Epic Fight shows none and the rest goes on. */
    private static final class Cubes {
        private static Constructor<?> polygone, sommet;
        private static Field faces, normale;
        private static boolean perdu;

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

        static List<ModelPart.Cube> de(float[][] quads) {
            List<ModelPart.Cube> out = new ArrayList<>();
            if (perdu) {
                return out;
            }
            try {
                if (polygone == null) {
                    ouvrir();
                }
                Direction[] dirs = Direction.values();
                for (int i = 0; i < quads.length; i += 6) {
                    int n = Math.min(6, quads.length - i);
                    Set<Direction> seen = EnumSet.noneOf(Direction.class);
                    seen.addAll(List.of(dirs).subList(0, n));
                    ModelPart.Cube c = new ModelPart.Cube(0, 0, 0, 0, 0, 1, 1, 1, 0, 0, 0, false, 512, 512, seen);
                    Object sides = faces.get(c);
                    for (int j = 0; j < n; j++) {
                        float[] f = quads[i + j];
                        Object v = java.lang.reflect.Array.newInstance(sommet.getDeclaringClass(), 4);
                        for (int k = 0; k < 4; k++) {
                            java.lang.reflect.Array.set(v, k, sommet.newInstance(f[k * 5], f[k * 5 + 1], f[k * 5 + 2], 0F, 0F));
                        }
                        // (the game's order: right-top, left-top, left-bottom, right-bottom; its first corner has the second u)
                        Object p = polygone.newInstance(v, f[8] * 512, f[9] * 512, f[3] * 512, f[14] * 512, 512F, 512F, false, dirs[j]);
                        for (int k = 0; k < 4; k++) {
                            java.lang.reflect.Array.set(v, k, sommet.newInstance(f[k * 5], f[k * 5 + 1], f[k * 5 + 2], f[k * 5 + 3], f[k * 5 + 4]));
                        }
                        ((Vector3f) normale.get(p)).set(f[20], f[21], f[22]);
                        java.lang.reflect.Array.set(sides, j, p);
                    }
                    out.add(c);
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                perdu = true;
                BehemothMoon.LOGGER.warn("[Behemoon] the heritage suits have no boxes for other mods (Epic Fight): {}", e.toString());
                return new ArrayList<>();
            }
            return out;
        }
    }
}
