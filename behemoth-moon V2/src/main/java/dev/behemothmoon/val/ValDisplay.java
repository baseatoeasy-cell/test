package dev.behemothmoon.val;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.client.glb.Glb;
import dev.behemothmoon.client.glb.GlbCreatureRenderer;
import dev.behemothmoon.client.glb.GlbModels;
import dev.behemothmoon.client.glb.GlbPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * v2.32.0 - the Séléniens drawn with their GLB (ChatGPT's 120 models: 108 at work, 9 without a trade, 3 children):
 * walking in step with their stride, idle, the trade's gesture sent by the server, lying in bed, the head turning to
 * what they look at, the red flash when hurt, and the name tag. Only the Séléniens' types: every other villager keeps
 * the game's renderer, and so does any Sélénien whose model is missing.
 */
@Mod.EventBusSubscriber(modid = "behemothmoon", value = Dist.CLIENT)
public final class ValDisplay {

    public record Clip(int kind, long start, int ticks, float yaw) {
    }

    private static final class State {
        GlbPose pose;
        int head = -2;
        int tool = -1;
        /** v2.34.0 - thighs and boots (or whole legs) for the seated pose. */
        int[] thighs = new int[0];
        int[] boots = new int[0];
        String clip = "";
        float time;
        String fromClip;
        float fromTime;
        double fadeStart = -1;
    }

    private static final Map<Integer, Clip> GESTURES = new HashMap<>();
    private static final Map<Villager, State> STATES = new WeakHashMap<>();
    private static final float FADE_TICKS = 5.0F;
    /** v2.33.0 - the Séléniens stand as tall as a Crescent explorer (2 blocks; the GLBs were 1.79). */
    public static final float SCALE = 1.15F;

    /** From the server: a gesture starts (kind 1 "travail"), or stops (ticks 0). */
    public static void gesture(int entity, int kind, long start, int ticks, float yaw) {
        if (ticks <= 0) {
            GESTURES.remove(entity);
        } else {
            GESTURES.put(entity, new Clip(kind, start, ticks, yaw));
        }
    }

    /** v2.36.0 - the gesture under way for a villager, or null (the Crescent's people share the list). */
    public static Clip geste(int entity, long now) {
        Clip c = GESTURES.get(entity);
        if (c != null && (now - c.start >= c.ticks || now < c.start - 3)) {
            GESTURES.remove(entity);
            return null;
        }
        return c;
    }

    /** v2.33.0 - the clip of a gesture kind: the trades' work (1, 2), the innkeeper's (10+), the musicians' (20+). */
    static String clipOf(int kind) {
        var g = dev.behemothmoon.croissant.EscaleGestes.geste(kind);
        if (g != null) {
            return g.clip();
        }
        if (kind >= 10 && kind < 10 + ValInn.ALL.size()) {
            return ValInn.ALL.get(kind - 10).clip();
        }
        return switch (kind) {
            case 2 -> "peche";
            case ValMusic.ACCORD -> "accord";
            case ValMusic.PREPARER -> "preparer";
            case ValMusic.JOUER -> "jouer";
            case ValMusic.SALUER -> "saluer";
            default -> "travail";
        };
    }

    /** The clips that loop while the gesture lasts (tuning, playing). */
    private static boolean loops(String key) {
        return "jouer".equals(key) || "accord".equals(key);
    }

    /** v2.33.0 - the innkeepers' and musicians' models are already their full height (2 blocks). */
    static float scale(ValBrain.Job job) {
        return job == ValBrain.Job.AUBERGISTE || job == ValBrain.Job.MUSICIEN ? 1.0F : SCALE;
    }

    /** The music of the gesture being played (client): each musician's part, from the first note, each round. */
    public static void music(net.minecraft.client.multiplayer.ClientLevel level) {
        long now = level.getGameTime();
        for (var e : GESTURES.entrySet()) {
            Clip c = e.getValue();
            if (c.kind != ValMusic.JOUER || now < c.start || now >= c.start + c.ticks) {
                continue;
            }
            long into = (now - c.start) % ValMusic.PLAY;
            if (into != 0 || !(level.getEntity(e.getKey()) instanceof Villager v) || ValCitizens.look(v) == null) {
                continue;
            }
            String part = ValMusic.part(ValCitizens.look(v)).id();
            Minecraft.getInstance().getSoundManager().play(new net.minecraft.client.resources.sounds.SimpleSoundInstance(
                    dev.behemothmoon.BehemothMoon.id("val.musique." + part), net.minecraft.sounds.SoundSource.RECORDS, 1.0F, 1.0F,
                    net.minecraft.util.RandomSource.create(), false, 0, net.minecraft.client.resources.sounds.SoundInstance.Attenuation.LINEAR,
                    v.getX(), v.getY() + 1.0, v.getZ(), false));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void pre(RenderLivingEvent.Pre<?, ?> event) {
        if (!(event.getEntity() instanceof Villager v)) {
            return;
        }
        ValLife.Look look = ValCitizens.look(v);
        String model = look == null ? dev.behemothmoon.croissant.EscaleVue.modele(v) : null; // v2.36.1 - the Crescent's people, on the same body
        if (look == null && model == null) {
            if (ValCitizens.job(v) == null) {
                return;
            }
            look = new ValLife.Look(0, 0); // v2.33.0 - a villager of another type with a Val trade (JEI addons' displays)
        }
        GlbModels.Loaded m = GlbModels.INSTANCE.get(model != null ? model : look.model(ValCitizens.job(v), v.isBaby()));
        if (m == null) {
            return;
        }
        event.setCanceled(true);
        if (v.isInvisible()) {
            return;
        }
        float pt = event.getPartialTick();
        State st = STATES.computeIfAbsent(v, k -> new State());
        if (st.pose == null || st.pose.glb() != m.glb) {
            st.pose = new GlbPose(m.glb);
            st.head = -2;
        }
        if (st.head == -2) {
            st.head = -1;
            st.tool = -1;
            java.util.List<Integer> th = new java.util.ArrayList<>(), bo = new java.util.ArrayList<>();
            for (String side : new String[]{"D", "G"}) {
                int c = -1, b = -1;
                for (int i = 0; i < m.glb.nodes.size(); i++) {
                    String n = m.glb.nodes.get(i).name;
                    if (("cuisse_" + side).equals(n) || ("jambe_" + side.toLowerCase(java.util.Locale.ROOT)).equals(n)) {
                        c = i;
                    } else if (("botte_" + side).equals(n)) {
                        b = i;
                    }
                }
                if (c >= 0) {
                    th.add(c);
                    bo.add(b);
                }
            }
            st.thighs = th.stream().mapToInt(Integer::intValue).toArray();
            st.boots = bo.stream().mapToInt(Integer::intValue).toArray();
            for (int i = 0; i < m.glb.nodes.size(); i++) {
                if ("tete".equals(m.glb.nodes.get(i).name)) {
                    st.head = i;
                } else if ("outil".equals(m.glb.nodes.get(i).name)) {
                    st.tool = i;
                }
            }
            // v2.33.0 - the innkeeper offers from his right hand (his models have no tool)
            if (st.tool < 0 && ValCitizens.job(v) == ValBrain.Job.AUBERGISTE) {
                for (int i = 0; i < m.glb.nodes.size(); i++) {
                    if ("main_D".equals(m.glb.nodes.get(i).name)) {
                        st.tool = i;
                    }
                }
            }
        }
        long now = v.level().getGameTime();
        double t = now + pt;
        Clip action = GESTURES.get(v.getId());
        if (action != null && (now - action.start >= action.ticks || now < action.start - 3)) {
            GESTURES.remove(v.getId());
            action = null;
        }
        float bodyYaw = Mth.rotLerp(pt, v.yBodyRotO, v.yBodyRot);
        String key;
        float time;
        float walkW = 1.0F;
        boolean sleeping = v.hasPose(Pose.SLEEPING) && v.getBedOrientation() != null;
        boolean seated = v.getVehicle() instanceof ValSeat && !sleeping;
        if (action != null && !sleeping) {
            key = clipOf(action.kind);
            time = (float) Math.max(0, (t - action.start) / 20.0);
            if (Float.isFinite(action.yaw)) {
                bodyYaw = action.yaw;
            }
        } else if (!sleeping && !seated && v.walkAnimation.isMoving()) {
            key = "marche";
            Glb.Clip walk = m.glb.clips.get(key);
            // one stride of the game's humanoid legs is 2π / 0.6662 of walk position
            float cycle = 9.43F;
            if (ValCitizens.job(v) == ValBrain.Job.AUBERGISTE) {
                // v2.34.0 - the innkeeper's own stride (1.78 blocks a cycle: walk position grows 4 per block), his swing
                // as wide as his pace (Alexandre, 19/12: "les mouvements de bras sont bizarres")
                cycle = 7.12F;
                walkW = Mth.clamp(v.walkAnimation.speed(pt) / 0.35F, 0.0F, 1.0F);
            }
            time = walk == null ? 0 : v.walkAnimation.position(pt) / cycle * walk.duration;
        } else {
            key = "repos";
            time = (float) ((t + (v.getId() & 63)) / 20.0);
        }
        Glb.Clip clip = m.glb.clips.get(key);
        if (clip == null) {
            key = "repos";
            clip = m.glb.clips.get(key);
        }
        if (!key.equals(st.clip)) {
            st.fromClip = st.clip;
            st.fromTime = st.time;
            st.fadeStart = t;
            st.clip = key;
        }
        st.time = time;
        GlbPose pose = st.pose;
        pose.rest();
        Glb.Clip from = st.fromClip == null ? null : m.glb.clips.get(st.fromClip);
        float k = st.fadeStart < 0 ? 1.0F : (float) Mth.clamp((t - st.fadeStart) / FADE_TICKS, 0.0, 1.0);
        k = k * k * (3.0F - 2.0F * k);
        Glb.Clip idle = walkW < 1.0F ? m.glb.clips.get("repos") : null;
        if (from != null && k < 1.0F) {
            pose.apply(from, wrap(from, st.fromTime, st.fromClip), 1.0F);
        } else if (idle != null) {
            pose.apply(idle, wrap(idle, (float) ((t + (v.getId() & 63)) / 20.0), "repos"), 1.0F);
        }
        if (clip != null) {
            pose.apply(clip, wrap(clip, time, key), (from != null && k < 1.0F ? k : 1.0F) * walkW);
        }
        if (action == null && !sleeping && st.head >= 0) {
            float yaw = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(pt, v.yHeadRotO, v.yHeadRot) - bodyYaw), -70.0F, 70.0F);
            float pitch = Mth.clamp(Mth.lerp(pt, v.xRotO, v.getXRot()), -40.0F, 40.0F);
            pose.rotateLocal(st.head, 0, 1, 0, -yaw * Mth.DEG_TO_RAD);
            pose.rotateLocal(st.head, 1, 0, 0, pitch * Mth.DEG_TO_RAD);
        }
        float drop = 0.0F;
        if (seated && action == null) {
            drop = sit(m.glb, pose, st);
        }
        pose.bake();
        PoseStack ps = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int light = event.getPackedLight();
        ps.pushPose();
        if (sleeping) {
            // as the game lays a villager: feet toward the bed's foot, the head on the pillow, face up
            Direction dir = v.getBedOrientation();
            float back = (v.getEyeHeight(Pose.STANDING) - 0.1F) * 1.12F * scale(ValCitizens.job(v)) / SCALE;
            ps.translate(-dir.getStepX() * back, 0.1F, -dir.getStepZ() * back);
            ps.mulPose(Axis.YP.rotationDegrees(180.0F - dir.toYRot()));
            ps.mulPose(Axis.XP.rotationDegrees(-90.0F));
        } else {
            ps.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
        }
        float scale = scale(ValCitizens.job(v));
        if (seated) {
            // the thighs on the stool's seat (the villager stands on the stool's block)
            ps.translate(0.0F, (float) ((ValSeat) v.getVehicle()).top() + 0.07F - drop * scale, 0.0F);
        }
        ps.scale(scale, scale, scale);
        ItemStack held = v.getMainHandItem();
        boolean showing = !held.isEmpty() && !sleeping && st.tool >= 0;
        GlbCreatureRenderer.draw(m, pose, ps, buffers, light, LivingEntityRenderer.getOverlayCoords(v, 0.0F), showing ? dev.behemothmoon.croissant.EscaleVue.OUTILS : java.util.Collections.emptySet());
        if (showing) {
            // what he offers for what the player holds (the game's "show trades"), in his hand in place of his tool
            Matrix4f hand = pose.world(st.tool);
            ps.pushPose();
            ps.mulPoseMatrix(hand);
            ps.translate(0.0F, -0.02F, 0.06F);
            ps.scale(0.42F, 0.42F, 0.42F);
            Minecraft.getInstance().getItemRenderer().renderStatic(v, held, net.minecraft.world.item.ItemDisplayContext.FIXED, false, ps, buffers, v.level(), light,
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, v.getId());
            ps.popPose();
        }
        ps.popPose();
        name(v, ps, buffers, light);
    }

    /**
     * v2.34.0 - seated: the thighs forward, the boots hung under the knees (models with thighs and boots), or the whole
     * legs forward (the Séléniens' one-piece legs). Returns the hip's height in the model.
     */
    private static float sit(Glb glb, GlbPose pose, State st) {
        float hip = 0.0F;
        for (int k = 0; k < st.thighs.length; k++) {
            int c = st.thighs[k], b = st.boots[k];
            float[] ct = glb.nodes.get(c).t;
            hip = Math.max(hip, ct[1]);
            if (b >= 0) {
                float len = ct[1] - glb.nodes.get(b).t[1];
                pose.rotateLocal(c, 1, 0, 0, -90.0F * Mth.DEG_TO_RAD);
                pose.offset(b, 0.0F, len, len);
            } else {
                pose.rotateLocal(c, 1, 0, 0, -86.0F * Mth.DEG_TO_RAD);
            }
        }
        return hip > 0 ? hip : 0.6F;
    }

    private static float wrap(Glb.Clip clip, float time, String key) {
        if (clip.duration <= 0) {
            return 0;
        }
        return loops(key) || "marche".equals(key) || "repos".equals(key) ? time % clip.duration : Math.min(time, clip.duration);
    }

    /** The name tag the game would have drawn (a named Sélénien, looked at or always shown). */
    public static void name(Villager v, PoseStack ps, MultiBufferSource buffers, int light) {
        Minecraft mc = Minecraft.getInstance();
        if (!v.hasCustomName() || ValFamily.autoName(v.getCustomName()) || !Minecraft.renderNames() || !(v.isCustomNameVisible() || v == mc.crosshairPickEntity)
                || mc.getEntityRenderDispatcher().distanceToSqr(v) > 4096.0) {
            return;
        }
        Component text = v.getDisplayName();
        ps.pushPose();
        ps.translate(0.0F, v.getNameTagOffsetY(), 0.0F);
        ps.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        ps.scale(-0.025F, -0.025F, 0.025F);
        Matrix4f m = ps.last().pose();
        Font font = mc.font;
        float x = -font.width(text) / 2.0F;
        int bg = (int) (mc.options.getBackgroundOpacity(0.25F) * 255.0F) << 24;
        boolean seeThrough = !v.isDiscrete();
        font.drawInBatch(text, x, 0, 0x20FFFFFF, false, m, buffers, seeThrough ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL, bg, light);
        if (seeThrough) {
            font.drawInBatch(text, x, 0, -1, false, m, buffers, Font.DisplayMode.NORMAL, 0, light);
        }
        ps.popPose();
    }

    private ValDisplay() {
    }
}
