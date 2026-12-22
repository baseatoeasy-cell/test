package dev.behemothmoon.croissant;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.glb.Glb;
import dev.behemothmoon.client.glb.GlbCreatureRenderer;
import dev.behemothmoon.client.glb.GlbModels;
import dev.behemothmoon.client.glb.GlbPose;
import dev.behemothmoon.val.ValDisplay;
import dev.behemothmoon.val.ValFamily;
import dev.behemothmoon.val.ValSeat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** v2.36.0 - the Crescent's people drawn from ChatGPT's eleven models, and their stations. */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class EscaleVue {

    private static final class Etat {
        GlbPose pose;
        int head, eyes, hand;
        int[] thighs = {-1, -1}, shins = {-1, -1}, boots = {-1, -1};
        String clip = "", from;
        float time, fromTime;
        double fade = -1;
    }

    private static final Map<Villager, Etat> ETATS = new WeakHashMap<>();
    /** The tools a model holds: hidden while he holds out an item. */
    private static final Set<String> OUTILS = Set.of("plateau", "ballot", "releve");
    private static final float FONDU = 5;

    private EscaleVue() {
    }

    static String modele(Villager v) {
        int n = Escales.variante(v);
        Escales.Metier m = Escales.metier(v);
        return m == null || v.isBaby() ? "croissant_voyageur_" + (n == 2 ? 2 : 1) : m.id() + "_" + n;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void pre(RenderLivingEvent.Pre<?, ?> e) {
        if (!(e.getEntity() instanceof Villager v)) {
            return;
        }
        Escales.Metier job = Escales.metier(v);
        if (Escales.variante(v) == 0 && job == null) {
            return;
        }
        GlbModels.Loaded m = GlbModels.INSTANCE.get(Escales.variante(v) == 0 ? job.id() + "_1" : modele(v));
        if (m == null) {
            return;
        }
        e.setCanceled(true);
        if (v.isInvisible()) {
            return;
        }
        float pt = e.getPartialTick();
        Etat st = ETATS.computeIfAbsent(v, k -> new Etat());
        if (st.pose == null || st.pose.glb() != m.glb) {
            st.pose = new GlbPose(m.glb);
            st.head = node(m.glb, "capuche");
            st.eyes = node(m.glb, "regard");
            st.hand = node(m.glb, "mainD");
            for (int i = 0; i < 2; i++) {
                String s = i == 0 ? "D" : "G";
                st.thighs[i] = node(m.glb, "cuisse" + s);
                st.shins[i] = node(m.glb, "jambe" + s);
                st.boots[i] = node(m.glb, "botte" + s);
            }
        }
        long now = v.level().getGameTime();
        double t = now + pt;
        ValDisplay.Clip act = ValDisplay.geste(v.getId(), now);
        EscaleGestes.Geste g = act == null ? null : EscaleGestes.geste(act.kind());
        float body = Mth.rotLerp(pt, v.yBodyRotO, v.yBodyRot);
        boolean sleeping = v.hasPose(Pose.SLEEPING) && v.getBedOrientation() != null;
        boolean seated = v.getVehicle() instanceof ValSeat && !sleeping;
        String key = "repos";
        float time = (float) ((t + (v.getId() & 63)) / 20.0), walk = 1;
        if (sleeping) {
            key = "dormir";
        } else if (g != null) {
            key = g.clip();
            time = (float) Math.max(0, (t - act.start()) / 20.0);
            if (Float.isFinite(act.yaw())) {
                body = act.yaw();
            }
        } else if (!seated && v.walkAnimation.isMoving()) {
            key = "marche";
            // the clip's own stride: 0.69 block a second for 1.2 s, against the game's walk position (4 a block); wider when he runs
            time = v.walkAnimation.position(pt) / 4.2F * 1.2F;
            walk = Mth.clamp(v.walkAnimation.speed(pt) / 0.3F, 0, 1);
        }
        Glb.Clip clip = m.glb.clips.get(key);
        if (clip == null) {
            clip = m.glb.clips.get(key = "repos");
        }
        if (!key.equals(st.clip)) {
            st.from = st.clip.isEmpty() ? null : st.clip;
            st.fromTime = st.time;
            st.fade = t;
            st.clip = key;
        }
        st.time = time;
        GlbPose pose = st.pose;
        pose.rest();
        Glb.Clip rest = m.glb.clips.get("repos"), from = st.from == null ? null : m.glb.clips.get(st.from);
        float k = st.fade < 0 || sleeping ? 1 : (float) Mth.clamp((t - st.fade) / FONDU, 0, 1);
        k = k * k * (3 - 2 * k);
        if (from != null && k < 1) {
            pose.apply(from, temps(from, st.fromTime, st.from), 1);
        } else if (walk < 1) {
            pose.apply(rest, temps(rest, (float) (t / 20), "repos"), 1);
        }
        pose.apply(clip, temps(clip, time, key), k * walk);
        if (g == null && !sleeping && st.head >= 0) {
            float yaw = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(pt, v.yHeadRotO, v.yHeadRot) - body), -65, 65) * Mth.DEG_TO_RAD;
            float pitch = Mth.clamp(Mth.lerp(pt, v.xRotO, v.getXRot()), -35, 35) * Mth.DEG_TO_RAD;
            tete(pose, st, yaw, pitch);
        }
        float drop = seated ? asseoir(m.glb, pose, st) : 0;
        pose.bake();
        PoseStack ps = e.getPoseStack();
        MultiBufferSource buffers = e.getMultiBufferSource();
        ps.pushPose();
        float scale = v.isBaby() ? 0.56F : 1;
        if (sleeping) {
            // the clip lies along its own length, head behind: in the middle of the bed, head on the pillow
            Direction d = v.getBedOrientation();
            ps.translate(-d.getStepX() * 0.5, -0.19, -d.getStepZ() * 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(-d.getOpposite().toYRot()));
        } else {
            ps.mulPose(Axis.YP.rotationDegrees(-body));
        }
        if (seated) {
            ps.translate(0, (float) ((ValSeat) v.getVehicle()).hauteur() + 0.08F - drop * scale, 0);
        }
        ps.scale(scale, scale, scale);
        ItemStack held = v.getMainHandItem();
        boolean showing = !held.isEmpty() && !sleeping && st.hand >= 0;
        GlbCreatureRenderer.draw(m, pose, ps, buffers, e.getPackedLight(), LivingEntityRenderer.getOverlayCoords(v, 0), showing ? OUTILS : Set.of());
        if (showing) {
            Matrix4f h = pose.world(st.hand);
            ps.pushPose();
            ps.mulPoseMatrix(h);
            ps.translate(0, -0.05F, 0.14F);
            ps.scale(0.42F, 0.42F, 0.42F);
            Minecraft.getInstance().getItemRenderer().renderStatic(v, held, ItemDisplayContext.FIXED, false, ps, buffers, v.level(), e.getPackedLight(), OverlayTexture.NO_OVERLAY, v.getId());
            ps.popPose();
        }
        ps.popPose();
        ValDisplay.name(v, e.getPoseStack(), buffers, e.getPackedLight());
    }

    private static int node(Glb g, String name) {
        for (int i = 0; i < g.nodes.size(); i++) {
            if (name.equals(g.nodes.get(i).name)) {
                return i;
            }
        }
        return -1;
    }

    /** The hood and the look are two bones side by side: the look follows the hood's turn around its middle. */
    private static void tete(GlbPose pose, Etat st, float yaw, float pitch) {
        pose.rotateLocal(st.head, 0, 1, 0, -yaw);
        pose.rotateLocal(st.head, 1, 0, 0, pitch);
        if (st.eyes >= 0) {
            float[] a = pose.glb().nodes.get(st.head).t, b = pose.glb().nodes.get(st.eyes).t;
            org.joml.Vector3f v = new org.joml.Vector3f(b[0] - a[0], b[1] - a[1], b[2] - a[2]), w = new org.joml.Vector3f(v);
            w.rotateX(pitch).rotateY(-yaw);
            pose.offset(st.eyes, w.x - v.x, w.y - v.y, w.z - v.z);
            pose.rotateLocal(st.eyes, 0, 1, 0, -yaw);
            pose.rotateLocal(st.eyes, 1, 0, 0, pitch);
        }
    }

    /** Seated: every bone hangs from the root, so the thighs lie forward and the shins and boots go under the knees. */
    private static float asseoir(Glb g, GlbPose pose, Etat st) {
        float hip = 0.8F;
        for (int i = 0; i < 2; i++) {
            if (st.thighs[i] < 0 || st.shins[i] < 0 || st.boots[i] < 0) {
                continue;
            }
            float[] c = g.nodes.get(st.thighs[i]).t;
            pose.rotateLocal(st.thighs[i], 1, 0, 0, -Mth.HALF_PI);
            pose.offset(st.thighs[i], 0, 0.05F, 0.2F);
            pose.offset(st.shins[i], 0, 0.19F, 0.36F);
            pose.offset(st.boots[i], 0, 0.19F, 0.36F);
            hip = c[1];
        }
        return hip;
    }

    private static float temps(Glb.Clip c, float t, String key) {
        return c.duration <= 0 ? 0 : key.equals("marche") || key.equals("repos") || key.equals("dormir") ? t % c.duration : Math.min(t, c.duration);
    }

    /** The six stations; the fish line has its fish when there are some. */
    public static final class Postes implements BlockEntityRenderer<EscalePostes.Etat> {
        private final Map<String, GlbPose> poses = new HashMap<>();

        public Postes(BlockEntityRendererProvider.Context c) {
        }

        @Override
        public void render(EscalePostes.Etat be, float partial, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            var s = be.getBlockState();
            var key = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(s.getBlock());
            EscalePostes.Fiche f = key == null ? null : EscalePostes.FICHES.get(key.getPath());
            if (f == null || !EscalePostes.premier(s)) {
                return;
            }
            Direction face = s.getValue(HorizontalDirectionalBlock.FACING);
            Vec3 at = f.place(net.minecraft.core.BlockPos.ZERO, face, 0.625);
            ps.pushPose();
            ps.translate(at.x, 0, at.z);
            ps.mulPose(Axis.YP.rotationDegrees(-face.getOpposite().toYRot()));
            dessiner(f.id().equals("etendoir_du_croissant") ? "etendoir_" + be.poissons() : f.id(), ps, buffers, light, overlay);
            ps.popPose();
        }

        private void dessiner(String name, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            GlbModels.Loaded m = GlbModels.INSTANCE.get(name);
            if (m == null) {
                return;
            }
            GlbPose p = poses.get(name);
            if (p == null || p.glb() != m.glb) {
                poses.put(name, p = new GlbPose(m.glb));
                p.rest();
                p.bake();
            }
            GlbCreatureRenderer.draw(m, p, ps, buffers, light, overlay);
        }
    }
}
