package dev.behemothmoon.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.glb.Glb;
import dev.behemothmoon.client.glb.GlbCreatureRenderer;
import dev.behemothmoon.client.glb.GlbModels;
import dev.behemothmoon.client.glb.GlbPose;
import dev.behemothmoon.heritage.Heritages;
import dev.behemothmoon.heritage.Pouvoirs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * v2.37.0 - the heritages in the hand, on the ground and in a frame: their GLB, placed by tools/v237/mains.py (heritages/mains.json: a
 * matrix for each thing and each view), playing its clip while its power is at work; the arms that go with the gesture.
 */
public final class HeritageRenderer extends BlockEntityWithoutLevelRenderer {

    private static HeritageRenderer un;
    private static final Map<String, Map<String, Matrix4f>> PLACES = new HashMap<>();
    private static final Map<String, GlbPose> POSES = new HashMap<>();
    private static final HumanoidModel.ArmPose GESTE = HumanoidModel.ArmPose.create("BEHEMOON_HERITAGE", false, HeritageRenderer::bras);
    /** Things drawn since the start (the CI reads it). */
    public static int dessines;

    private HeritageRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static void vider() {
        PLACES.clear();
        POSES.clear();
    }

    private static Map<String, Matrix4f> places(String id) {
        if (PLACES.isEmpty()) {
            try (Reader r = new InputStreamReader(Minecraft.getInstance().getResourceManager().open(BehemothMoon.id("heritages/mains.json")), StandardCharsets.UTF_8)) {
                for (Map.Entry<String, JsonElement> e : JsonParser.parseReader(r).getAsJsonObject().entrySet()) {
                    Map<String, Matrix4f> views = new HashMap<>();
                    for (Map.Entry<String, JsonElement> v : e.getValue().getAsJsonObject().entrySet()) {
                        float[] m = new float[16];
                        for (int i = 0; i < 16; i++) {
                            m[i] = v.getValue().getAsJsonArray().get(i).getAsFloat();
                        }
                        views.put(v.getKey(), new Matrix4f().set(m));
                    }
                    PLACES.put(e.getKey(), views);
                }
            } catch (java.io.IOException | RuntimeException e) {
                BehemothMoon.LOGGER.error("[Behemoon] the heritages' places in the hand cannot be read: {}", e.toString());
                PLACES.put("", Map.of());
            }
        }
        return PLACES.getOrDefault(id, Map.of());
    }

    // ------------------------------------------------------------------ the thing itself

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
        if (!(stack.getItem() instanceof Heritages.Relief r)) {
            return;
        }
        GlbModels.Loaded m = GlbModels.INSTANCE.get(r.modele());
        if (m == null) {
            return;
        }
        String id = r.modele().substring(6);
        boolean porte = SurLeCorps.porte(stack, ctx);
        if (porte) {
            SurLeCorps.noter(id, ctx, ps);
        }
        boolean hand = !porte && (ctx.firstPerson() || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
        LivingEntity who = hand ? HeritageClient.porteur(stack) : null;
        if (who != null && id.equals("korvath_hammer") && HeritageClient.marteauDehors(who)) {
            return; // (it is flying)
        }
        boolean using = who != null && who.isUsingItem() && who.getUseItem() == stack;
        String view = switch (ctx) {
            case THIRD_PERSON_RIGHT_HAND -> "tp";
            case THIRD_PERSON_LEFT_HAND -> "tp_g";
            case FIRST_PERSON_RIGHT_HAND -> "fp";
            case FIRST_PERSON_LEFT_HAND -> "fp_g";
            case GROUND -> "ground";
            default -> "fixed";
        };
        Map<String, Matrix4f> views = places(id);
        if (using && hand) {
            String u = view.startsWith("tp") ? "tp_use" : "fp_use";
            u += view.endsWith("_g") ? "_g" : "";
            view = views.containsKey(u) ? u : view;
        }
        // (carried on the body: at its own place on the back, if one knows where the back is; else as a sword lies in a frame)
        Matrix4f dos = porte ? views.get("dos") : null;
        Matrix4f at = views.get(porte && views.containsKey("plat") ? "plat" : view);
        if (at == null) {
            return;
        }
        GlbPose pose = POSES.get(id);
        if (pose == null || pose.glb() != m.glb) {
            POSES.put(id, pose = new GlbPose(m.glb));
        }
        pose.rest();
        clip(pose, m.glb, id, who, stack, using);
        pose.bake();
        ps.pushPose();
        if (dos == null || !SurLeCorps.poser(ps, dos)) {
            ps.translate(0.5F, 0.5F, 0.5F);
            ps.last().pose().mul(at);
            ps.last().normal().mul(new Matrix3f(at).scale(1 / new org.joml.Vector3f(at.m00(), at.m01(), at.m02()).length()));
        }
        GlbCreatureRenderer.draw(m, pose, ps, buffers, light, overlay);
        if (hand && who != null && id.equals("legion_dragon")) {
            braises(ps, buffers, ctx.firstPerson(), HeritageClient.geste(who, stack));
        }
        ps.popPose();
        dessines++;
    }

    /** v2.38.0 - the dragon burns in the hand: fire in its jaws and along its crest, more of it while it breathes. */
    private static final float[][] FOYERS = {{0, 1.6F, 11.0F, 5.2F, 7.5F}, {-1.8F, 1.0F, 9.6F, 3.8F, 5.0F}, {1.8F, 1.0F, 9.6F, 3.8F, 5.0F}, {0, 6.6F, 2.6F, 3.8F, 6.0F}, {-1.6F, 6.0F, -0.6F, 3.6F, 6.8F}, {1.6F, 6.0F, -0.6F, 3.6F, 6.8F}, {0, 5.6F, -3.8F, 3.6F, 5.4F}};

    private static void braises(PoseStack ps, MultiBufferSource buffers, boolean first, HeritageClient.Vu act) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !first && mc.screen != null) {
            return; // (the little figure of the inventory stands in another space)
        }
        boolean blows = act != null && act.geste() == Pouvoirs.Geste.SOUFFLE && act.fini() == 0;
        Matrix4f m = ps.last().pose();
        org.joml.Vector3f up = new org.joml.Vector3f(0, 1, 0), p = new org.joml.Vector3f();
        if (!first) {
            float pitch = mc.gameRenderer.getMainCamera().getXRot() * Mth.DEG_TO_RAD; // (the sky, as the eye has it)
            up.set(0, Mth.cos(pitch), Mth.sin(pitch));
        }
        float size = new org.joml.Vector3f(m.m00(), m.m01(), m.m02()).length() / 16;
        java.util.List<Flammes.Langue> l = new java.util.ArrayList<>();
        for (int i = 0; i < FOYERS.length; i++) {
            float[] f = FOYERS[i];
            m.transformPosition(p.set(f[0] / 16, f[1] / 16, f[2] / 16));
            float k = (blows ? i < 3 ? 1.5F : 1.15F : 1) * (first ? 0.62F : 1); // (before one's own eyes, it must not hide the foe)
            l.add(new Flammes.Langue(new net.minecraft.world.phys.Vec3(p.x, p.y, p.z), new net.minecraft.world.phys.Vec3(up.x, up.y, up.z), f[3] * size * k, f[4] * size * k, Flammes.FEU, i * 2.3, 1));
        }
        Flammes.dessiner(l, buffers, new Matrix4f(), net.minecraft.world.phys.Vec3.ZERO, mc.level.getGameTime() + mc.getFrameTime());
    }

    private static void clip(GlbPose pose, Glb glb, String id, LivingEntity who, ItemStack stack, boolean using) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        float partial = mc.getFrameTime();
        double now = mc.level.getGameTime() + partial;
        String k = null;
        float t = 0;
        boolean loop = false;
        HeritageClient.Vu act = who == null ? null : HeritageClient.geste(who, stack);
        if (id.equals("khar_zuul_bow") || id.equals("peuples_arc")) {
            if (using) {
                float s = (stack.getUseDuration() - who.getUseItemRemainingTicks() + partial) / 20.0F;
                k = s < 1 ? "tension" : "maintien";
                t = s < 1 ? s : s - 1;
                loop = s >= 1;
            } else if (act != null) {
                k = "tension";
                t = 1.0F + (float) (now - act.since()) / 20.0F;
            } else {
                k = "repos";
                t = (float) (now / 20.0 % 1.0);
                loop = true;
            }
        } else if (act != null) {
            k = act.geste().clip;
            t = (float) (now - act.since()) / 20.0F;
            if (id.equals("legion_dragon") && act.fini() > 0) {
                t = 2.0F + (float) (now - act.fini()) / 20.0F; // (the jet is cut, the jaw closes)
            } else if (id.equals("legion_dragon")) {
                t = Math.min(t, 1.98F);
            }
            loop = id.equals("khar_zuul_heart");
        } else if (id.equals("khar_zuul_heart") || glb.clips.containsKey("reliquaire")) {
            k = id.equals("khar_zuul_heart") ? "pulsation" : "reliquaire";
            t = (float) (now / (id.equals("khar_zuul_heart") ? 40.0 : 20.0));
            loop = true;
        }
        Glb.Clip c = k == null ? null : glb.clips.get(k);
        if (c != null) {
            pose.apply(c, c.duration <= 0 ? 0 : loop ? t % c.duration : Mth.clamp(t, 0, c.duration), 1.0F);
        }
    }

    // ------------------------------------------------------------------ the arms

    public static IClientItemExtensions extension() {
        return new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (un == null) {
                    un = new HeritageRenderer();
                }
                return un;
            }

            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity e, InteractionHand hand, ItemStack stack) {
                HeritageClient.Vu a = HeritageClient.geste(e, stack);
                return a != null && a.geste() != Pouvoirs.Geste.SALVE && a.geste() != Pouvoirs.Geste.APPEL && a.off() == (hand == InteractionHand.OFF_HAND) ? GESTE : null;
            }

            @Override
            public boolean applyForgeHandTransform(PoseStack ps, LocalPlayer p, HumanoidArm arm, ItemStack stack, float partial, float equip, float swing) {
                HeritageClient.Vu a = HeritageClient.geste(p, stack);
                if (a == null || stack.getItem() instanceof net.minecraft.world.item.BowItem) {
                    return false; // (the bow is held and drawn exactly as the game's own: v2.38.0)
                }
                int side = arm == HumanoidArm.RIGHT ? 1 : -1;
                ps.translate(side * 0.56F, -0.52F, -0.72F);
                premier(ps, a, (float) (p.level().getGameTime() + partial - a.since()), side);
                return true;
            }
        };
    }

    private static float doux(float a, float b, float t) {
        float u = Mth.clamp((t - a) / (b - a), 0, 1);
        return u * u * (3 - 2 * u);
    }

    /** The gesture seen by the one who makes it. */
    private static void premier(PoseStack ps, HeritageClient.Vu a, float t, int side) {
        switch (a.geste()) {
            case ASCENSION -> {
                float down = doux(0, 5, t) * (1 - doux(6, 9, t)), up = doux(6, 9, t) * (1 - doux(13, 20, t));
                ps.translate(-side * 0.18F * up, -0.35F * down + 0.42F * up, -0.12F * up);
                ps.mulPose(Axis.XP.rotationDegrees(-30 * down + 62 * up));
            }
            case CROISSANT -> {
                float up = doux(0, 7, t) * (1 - doux(9, 12, t)), down = doux(9, 12, t) * (1 - doux(16, 21, t));
                ps.translate(-side * 0.30F * (up + down), 0.38F * up - 0.10F * down, -0.10F * down);
                ps.mulPose(Axis.XP.rotationDegrees(48 * up - 88 * down));
            }
            case BOND -> {
                float up = doux(0, 5, t);
                ps.translate(-side * 0.25F * up, 0.35F * up, 0);
                ps.mulPose(Axis.XP.rotationDegrees(46 * up));
            }
            case LANCER -> {
                float k = doux(0, 3, t) * (1 - doux(6, 12, t));
                ps.translate(0, 0, -0.3F * k);
            }
            default -> {
                float k = doux(0, 5, t) * (1 - doux(a.geste().duree - 5, a.geste().duree, t));
                ps.translate(-side * 0.22F * k, 0.12F * k, -0.10F * k);
            }
        }
    }

    /** The gesture seen by the others (the game's own body; Epic Fight has its own). */
    private static void bras(HumanoidModel<?> m, LivingEntity e, HumanoidArm arm) {
        boolean main = arm == e.getMainArm();
        HeritageClient.Vu a = HeritageClient.geste(e, main ? e.getMainHandItem() : e.getOffhandItem());
        if (a == null) {
            return;
        }
        float t = (float) (e.level().getGameTime() + Minecraft.getInstance().getFrameTime() - a.since());
        ModelPart b = arm == HumanoidArm.RIGHT ? m.rightArm : m.leftArm, o = arm == HumanoidArm.RIGHT ? m.leftArm : m.rightArm;
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        switch (a.geste()) {
            case ASCENSION -> {
                float down = doux(0, 5, t), up = doux(6, 9, t), end = 1 - doux(14, 20, t);
                b.xRot = (0.55F * down * (1 - up) - 2.7F * up) * end;
                b.yRot = -side * 0.25F * up * end;
                b.zRot = side * 0.12F * down * end;
            }
            case CROISSANT -> {
                float up = doux(0, 7, t), cut = doux(9, 12, t), end = 1 - doux(16, 21, t);
                b.xRot = (-2.9F * up + 2.15F * cut) * end;
                b.yRot = -side * 0.25F * up * end;
                if (e.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND).isEmpty()) {
                    o.xRot = b.xRot;
                    o.yRot = side * 0.45F * up * end;
                }
            }
            case BOND -> {
                float up = doux(0, 4, t);
                b.xRot = o.xRot = -2.8F * up;
                b.yRot = -side * 0.22F;
                o.yRot = side * 0.30F;
            }
            case LANCER -> {
                float k = 1 - doux(6, 12, t);
                b.xRot = -1.5F * k + m.head.xRot * k;
                b.yRot = m.head.yRot * k;
            }
            case RAYON, ECLAIRS -> {
                float k = doux(0, 6, t) * (1 - doux(31, 36, t));
                b.xRot = Mth.lerp(k, b.xRot, -1.15F + m.head.xRot * 0.6F);
                b.yRot = Mth.lerp(k, b.yRot, m.head.yRot - side * 0.25F);
                o.xRot = Mth.lerp(k, o.xRot, -1.75F + m.head.xRot * 0.6F);
                o.yRot = Mth.lerp(k, o.yRot, m.head.yRot + side * 0.35F);
            }
            default -> {
                float last = a.fini() > 0 ? 1 - doux(0, 6, (float) (e.level().getGameTime() + Minecraft.getInstance().getFrameTime() - a.fini())) : 1 - doux(a.geste().duree - 4, a.geste().duree, t);
                float k = doux(0, 5, t) * last;
                b.xRot = Mth.lerp(k, b.xRot, -Mth.HALF_PI + m.head.xRot);
                b.yRot = Mth.lerp(k, b.yRot, m.head.yRot - side * 0.08F);
                b.zRot = Mth.lerp(k, b.zRot, 0);
            }
        }
    }
}
