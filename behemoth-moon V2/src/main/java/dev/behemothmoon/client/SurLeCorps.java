package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.behemothmoon.BehemothMoon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderItemInFrameEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * v2.38.0 - the heritages carried on the body (Alexandre, 23/12: his pack has Enhanced Equipment Display, which hangs the hotbar's
 * weapons on the player). Such a mod places a flat sword; ours are great 3D things with a grip of their own. When one of them is
 * asked for while a player is being drawn, and he does not hold it, it is hung at a place made for it, whatever mod asks: the first
 * layer of the player's renderer writes down where his body is.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class SurLeCorps {

    private static LivingEntity courant;
    private static Matrix4f corps;
    private static Matrix3f normales;
    /** For the tests: what was asked, once for each way of asking. */
    public static final Set<String> DEMANDES = new HashSet<>();
    public static boolean sonde;
    /** For the tests: plays the part of a display mod (it asks for every weapon of the hotbar, laid flat, wherever it likes). */
    public static boolean essai;
    /** Someone draws a thing held or worn at its own place (the bracelet at the wrist): it is not hung on the back. */
    static boolean tenu;

    private SurLeCorps() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void avant(RenderLivingEvent.Pre<?, ?> e) {
        courant = e.getEntity();
        corps = null;
    }

    @SubscribeEvent
    public static void apres(RenderLivingEvent.Post<?, ?> e) {
        oublier();
    }

    @SubscribeEvent
    public static void cadre(RenderItemInFrameEvent e) {
        oublier();
    }

    static void oublier() {
        courant = null;
        corps = null;
    }

    /** Is this thing being drawn on the body of someone who carries it without holding it? */
    static boolean porte(ItemStack s, ItemDisplayContext ctx) {
        return !tenu && courant instanceof Player p && !ctx.firstPerson() && ctx != ItemDisplayContext.GUI && ctx != ItemDisplayContext.GROUND && !tient(p.getMainHandItem(), s, ctx) && !tient(p.getOffhandItem(), s, ctx);
    }

    /** The very thing in his hand, or its double (a mod may draw a copy of it, as held). */
    private static boolean tient(ItemStack held, ItemStack s, ItemDisplayContext ctx) {
        return held == s || (ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) && ItemStack.matches(held, s);
    }

    static void noter(String id, ItemDisplayContext ctx, PoseStack ps) {
        if (!sonde || !DEMANDES.add(id + ctx + (corps != null))) {
            return;
        }
        Matrix4f m = new Matrix4f(ps.last().pose());
        if (corps != null) {
            m = new Matrix4f(corps).invert().mul(m);
        }
        BehemothMoon.LOGGER.info("[SkyShots] worn {} asked as {}, body {}: {}", id, ctx, corps != null ? "known" : "unknown", String.format("%.3f %.3f %.3f %.3f | %.3f %.3f %.3f %.3f | %.3f %.3f %.3f %.3f", m.m00(), m.m10(), m.m20(), m.m30(), m.m01(), m.m11(), m.m21(), m.m31(), m.m02(), m.m12(), m.m22(), m.m32()));
        if (corps == null) {
            StringBuilder b = new StringBuilder();
            for (StackTraceElement x : new Throwable().getStackTrace()) {
                b.append(x.getClassName().replaceAll(".*\\.", "")).append('.').append(x.getMethodName()).append(' ');
            }
            BehemothMoon.LOGGER.info("[SkyShots] worn through {}", b.substring(0, Math.min(1500, b.length())));
        }
    }

    /** Lays the drawing on the body itself; false when nobody said where it is. */
    static boolean poser(PoseStack ps, Matrix4f at) {
        if (corps == null) {
            return false;
        }
        ps.last().pose().set(corps).mul(at);
        ps.last().normal().set(normales).mul(new Matrix3f(at).scale(1 / new org.joml.Vector3f(at.m00(), at.m01(), at.m02()).length()));
        return true;
    }

    /** The first layer of a player: it draws nothing, it remembers his body. */
    private static final class Repere<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
        Repere(LivingEntityRenderer<T, M> r) {
            super(r);
        }

        @Override
        public void render(PoseStack ps, MultiBufferSource b, int light, T e, float a, float c, float partial, float d, float yaw, float pitch) {
            ps.pushPose();
            ModelPart body = getParentModel().body;
            body.translateAndRotate(ps);
            corps = new Matrix4f(ps.last().pose());
            normales = new Matrix3f(ps.last().normal());
            ps.popPose();
            if (essai && e instanceof Player p) {
                for (int i = 0; i < 9; i++) {
                    if (i != p.getInventory().selected && !p.getInventory().getItem(i).isEmpty()) {
                        ps.pushPose();
                        ps.translate(0.3 - 0.1 * i, 0.4, 0.3);
                        Minecraft.getInstance().getItemRenderer().renderStatic(p.getInventory().getItem(i), ItemDisplayContext.FIXED, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, ps, b, p.level(), p.getId());
                        ps.popPose();
                    }
                }
            }
        }
    }

    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Couches {
        @SubscribeEvent(priority = EventPriority.LOWEST)
        @SuppressWarnings({"unchecked", "rawtypes"})
        public static void layers(EntityRenderersEvent.AddLayers e) {
            for (String skin : e.getSkins()) {
                LivingEntityRenderer r = e.getSkin(skin);
                if (r != null) {
                    try {
                        List<RenderLayer> l = ObfuscationReflectionHelper.getPrivateValue(LivingEntityRenderer.class, r, "f_115291_");
                        l.add(0, new Repere(r));
                    } catch (RuntimeException x) {
                        BehemothMoon.LOGGER.warn("[Behemoon] the heritages cannot be hung on the body: {}", x.toString());
                    }
                }
            }
        }
    }
}
