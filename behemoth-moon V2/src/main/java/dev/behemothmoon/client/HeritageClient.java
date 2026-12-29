package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.glb.GlbCreatureRenderer;
import dev.behemothmoon.client.glb.GlbModels;
import dev.behemothmoon.client.glb.GlbPose;
import dev.behemothmoon.heritage.Heritages;
import dev.behemothmoon.heritage.Pouvoirs;
import dev.behemothmoon.heritage.Trait;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * v2.37.0 - the heritages' gestures as they are seen: what the server said of each (Pouvoirs.Vue), drawn in the world with the bosses'
 * own colours - violet and pale gold for Thalven, brass and fire for Korvath, ruby and gold for Ysmera, orange and blood for the Lord
 * of the Legions, black and red for Khar'Zuul.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class HeritageClient {

    /** A gesture in progress: which, since when, with the left hand or not, when it was let go (0: not yet), whom it aims at. */
    public record Vu(Pouvoirs.Geste geste, long since, boolean off, long fini, List<Integer> ids) {
    }

    private record Lien(int who, int cible, long since, long until) {
    }

    private record Eclat(int kind, int who, long since, Vec3 at, float size) {
    }

    private static final Map<Integer, Vu> GESTES = new HashMap<>();
    private static final List<Lien> LIENS = new ArrayList<>();
    private static final List<Eclat> ECLATS = new ArrayList<>();
    private static final Map<Integer, Integer> MARTEAUX = new HashMap<>();
    private static LivingEntity courant;
    /** Pieces of light drawn in the last frame (the CI reads it). */
    public static int traits;

    private HeritageClient() {
    }

    public static void recevoir(Pouvoirs.Vue m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity who = mc.level.getEntity(m.who());
        int k = m.kind();
        if (k < Pouvoirs.Geste.values().length) {
            Pouvoirs.Geste g = Pouvoirs.Geste.values()[k];
            GESTES.put(m.who(), new Vu(g, m.since(), m.off(), 0, m.ids()));
            if (g == Pouvoirs.Geste.LANCER) {
                MARTEAUX.put(m.who(), m.ids().get(0));
            }
            if (who instanceof Player p) {
                Pouvoirs.surClient(p.getUUID(), k, g == Pouvoirs.Geste.LANCER ? m.ids().get(0) : 0, 0);
            }
            return;
        }
        switch (k) {
            case Pouvoirs.FIN -> GESTES.computeIfPresent(m.who(), (i, v) -> v.fini > 0 ? v : new Vu(v.geste, v.since, v.off, m.since(), v.ids));
            case Pouvoirs.LIEN -> {
                LIENS.removeIf(l -> l.cible == m.ids().get(0));
                LIENS.add(new Lien(m.who(), m.ids().get(0), m.since(), m.since() + m.ids().get(1)));
                if (mc.level.getEntity(m.ids().get(0)) instanceof LivingEntity prey) {
                    dev.behemothmoon.client.fx.YsmeraMagic.enchainer(prey, m.since());
                }
            }
            case Pouvoirs.SERRER -> dev.behemothmoon.client.fx.YsmeraMagic.serrer(m.ids().get(0), m.since());
            case Pouvoirs.RUPTURE -> {
                dev.behemothmoon.client.fx.YsmeraMagic.liberer(m.ids().get(0), m.since());
                LIENS.removeIf(l -> l.cible == m.ids().get(0));
                Entity e = mc.level.getEntity(m.ids().get(0));
                if (e != null) {
                    for (int i = 0; i < 14; i++) {
                        mc.level.addParticle(ParticleTypes.CRIMSON_SPORE, e.getRandomX(0.8), e.getRandomY(), e.getRandomZ(0.8), 0, 0.05, 0);
                    }
                }
            }
            case Pouvoirs.RATTRAPE -> {
                MARTEAUX.remove(m.who());
                if (who instanceof Player p) {
                    Pouvoirs.surClient(p.getUUID(), k, 0, m.since() + m.ids().get(0));
                }
            }
            default -> {
                if (k == Pouvoirs.MARQUE) {
                    ECLATS.removeIf(e -> e.kind == Pouvoirs.MARQUE && e.who == m.who());
                }
                if (k == Pouvoirs.OUVRE) {
                    ECLATS.add(new Eclat(k, m.who(), m.since(), m.at().get(0), 0));
                    return;
                }
                if (m.at().isEmpty()) {
                    ECLATS.add(new Eclat(k, m.who(), m.since(), null, 0));
                }
                for (Vec3 v : m.at()) {
                    ECLATS.add(new Eclat(k, m.who(), m.since(), v, (k == Pouvoirs.CHOC || k == Pouvoirs.ECLIPSE || k == Pouvoirs.LUNE || k == Pouvoirs.SOLEIL || k == Pouvoirs.VERDICT) && !m.ids().isEmpty() ? m.ids().get(0) / 10.0F : 0));
                }
            }
        }
    }

    /** What this one is doing with this thing, or null. */
    static Vu geste(LivingEntity e, ItemStack stack) {
        Vu v = GESTES.get(e.getId());
        if (v == null || !stack.is(Heritages.objet(v.geste.objet))) {
            return null;
        }
        long now = e.level().getGameTime();
        return now - v.since > v.geste.duree + 2 || v.fini > 0 && now - v.fini > (v.geste == Pouvoirs.Geste.SOUFFLE ? 8 : 0) ? null : v;
    }

    static boolean marteauDehors(LivingEntity e) {
        Integer id = MARTEAUX.get(e.getId());
        return id != null && e.level().getEntity(id) instanceof Trait t && t.isAlive();
    }

    /** Whose hand is this thing drawn in? The one being drawn, else the player himself. */
    static LivingEntity porteur(ItemStack s) {
        if (courant != null && (courant.getMainHandItem() == s || courant.getOffhandItem() == s)) {
            return courant;
        }
        LivingEntity p = Minecraft.getInstance().player;
        return p != null && (p.getMainHandItem() == s || p.getOffhandItem() == s) ? p : null;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void dessine(RenderLivingEvent.Pre<?, ?> e) {
        courant = e.getEntity();
    }

    @SubscribeEvent
    public static void sort(ClientPlayerNetworkEvent.LoggingOut e) {
        GESTES.clear();
        LIENS.clear();
        ECLATS.clear();
        MARTEAUX.clear();
        courant = null;
    }

    // ------------------------------------------------------------------ the pen

    static final ResourceLocation BLANC = new ResourceLocation("textures/misc/white.png");
    static final int VIOLET = 0xB060FF, LILAS = 0xE4C8FF, OR = 0xFFC95A, LAITON = 0xE8A33C, FEU = 0xFF7A1E, BRAISE = 0xFFD27A, SANG = 0xE01A24, RUBIS = 0xFF3A4C, ROSE = 0xFFB4A8, NOIR = 0x12060C;

    static final class Encre {
        final VertexConsumer v;
        final Matrix4f m;
        final Vec3 cam;
        /** The tongues of fire that go with the light (drawn after it, with their own texture). */
        final List<Flammes.Langue> feux = new ArrayList<>();
        /** Under a shader pack, what is dark is drawn apart, as a solid thing: light alone cannot be black. */
        private final List<Object[]> noirs = new ArrayList<>();
        private final boolean ombrages = BehemoonSky.shaders();
        /** Korvath's tridents, drawn with the fire. */
        final List<Flammes.Trident> tridents = new ArrayList<>();
        /** v2.38.2: what shines without being solid waits until the water and the clouds are drawn; else they would come over it. */
        private final boolean attend;
        /** What is drawn now is a solid thing: at once, and it hides what is behind it. */
        boolean plein;

        private static boolean sombre(int c) {
            return (c >> 16 & 255) < 0x30 && (c >> 8 & 255) < 0x30 && (c & 255) < 0x30;
        }

        /** After the light: the dark, then the fire. */
        void finir(MultiBufferSource buffers, Matrix4f m, Vec3 eye, double now) {
            if (!noirs.isEmpty()) {
                VertexConsumer b = buffers.getBuffer(RenderType.entityTranslucent(BLANC, false));
                for (Object[] q : noirs) {
                    for (int i = 0; i < 4; i++) {
                        Vec3 p = (Vec3) q[i];
                        int c = (int) q[i < 2 ? 4 : 6];
                        b.vertex(m, (float) (p.x - eye.x), (float) (p.y - eye.y), (float) (p.z - eye.z)).color(c >> 16 & 255, c >> 8 & 255, c & 255, (int) (255 * Mth.clamp((double) q[i < 2 ? 5 : 7], 0, 1)))
                                .uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
                    }
                }
            }
            Flammes.dessiner(feux, buffers, m, eye, now);
            Flammes.tridents(tridents, buffers, m, eye, now);
        }

        void langue(Vec3 pied, Vec3 haut, double w, double h, int feu, double pas, double k) {
            if (k > 0.02 && h > 0.02) {
                feux.add(new Flammes.Langue(pied, haut, w, h, feu, pas, k));
            }
        }

        Encre(VertexConsumer v, Matrix4f m, Vec3 cam) {
            this(v, m, cam, false);
        }

        private Encre(VertexConsumer v, Matrix4f m, Vec3 cam, boolean attend) {
            this.v = v;
            this.m = m;
            this.cam = cam;
            this.attend = attend;
        }

        /** For the world's own frame: the solid now, the light when {@link #lumieres} comes. */
        static Encre monde(MultiBufferSource buffers, Matrix4f m, Vec3 cam) {
            return new Encre(buffers.getBuffer(Lumieres.pleine(BLANC)), m, cam, true);
        }

        private void attendre(Vec3 p, int c, double a) {
            if (nTampon == teintes.length) {
                teintes = java.util.Arrays.copyOf(teintes, nTampon * 2);
                tampon = java.util.Arrays.copyOf(tampon, nTampon * 6);
            }
            float x = (float) (p.x - cam.x), y = (float) (p.y - cam.y), z = (float) (p.z - cam.z);
            tampon[nTampon * 3] = m.m00() * x + m.m10() * y + m.m20() * z + m.m30();
            tampon[nTampon * 3 + 1] = m.m01() * x + m.m11() * y + m.m21() * z + m.m31();
            tampon[nTampon * 3 + 2] = m.m02() * x + m.m12() * y + m.m22() * z + m.m32();
            teintes[nTampon++] = (int) (255 * Mth.clamp(a, 0, 1)) << 24 | c & 0xFFFFFF;
        }

        void point(Vec3 p, int c, double a) {
            v.vertex(m, (float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z)).color(c >> 16 & 255, c >> 8 & 255, c & 255, (int) (255 * Mth.clamp(a, 0, 1)))
                    .uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
        }

        /** A sheet: a and b with the first colour, c and d with the second. */
        void nappe(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int c1, double a1, int c2, double a2) {
            traits++;
            if (ombrages && (plein || sombre(c1) || sombre(c2))) {
                noirs.add(new Object[]{a, b, c, d, c1, a1, c2, a2});
                return;
            }
            if (attend && !plein) {
                attendre(a, c1, a1);
                attendre(b, c1, a1);
                attendre(c, c2, a2);
                attendre(d, c2, a2);
                return;
            }
            point(a, c1, a1);
            point(b, c1, a1);
            point(c, c2, a2);
            point(d, c2, a2);
        }

        /** A band of light from a to b, seen from any side (two crossed sheets). */
        void bande(Vec3 a, Vec3 b, double wa, double wb, int c, double k) {
            Vec3 d = b.subtract(a);
            if (d.lengthSqr() < 1.0E-7) {
                return;
            }
            d = d.normalize();
            Vec3 s = Math.abs(d.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(-d.z, 0, d.x).normalize(), u = s.cross(d);
            for (Vec3 n : new Vec3[]{s, u}) {
                nappe(a.subtract(n.scale(wa)), a.add(n.scale(wa)), b.add(n.scale(wb)), b.subtract(n.scale(wb)), c, k, c, k);
            }
        }

        /** An arc in the plane of x and y about o: from angle a0 to a1, its width w, thin at both ends when pointed. */
        void arc(Vec3 o, Vec3 x, Vec3 y, double r, double a0, double a1, double w, int in, double ki, int out, double ko, boolean pointed) {
            int n = Math.max(8, (int) (Math.abs(a1 - a0) * 7));
            Vec3 p = null, q = null;
            for (int i = 0; i <= n; i++) {
                double f = (double) i / n, a = a0 + (a1 - a0) * f, e = pointed ? Math.sin(Math.PI * f) * w : w;
                Vec3 dir = x.scale(Math.cos(a)).add(y.scale(Math.sin(a))), b = o.add(dir.scale(r - e)), c = o.add(dir.scale(r));
                if (p != null) {
                    nappe(p, b, c, q, in, ki, out, ko);
                }
                p = b;
                q = c;
            }
        }

        /** The same arc as a ribbon laid across its plane: what one sees of a cut from behind the blade. */
        void ruban(Vec3 o, Vec3 x, Vec3 y, double r, double a0, double a1, double w, int c0, double k0, int c1, double k1) {
            Vec3 side = x.cross(y).normalize();
            int n = Math.max(8, (int) (Math.abs(a1 - a0) * 9));
            Vec3 p = null, q = null, m = null;
            for (int i = 0; i <= n; i++) {
                double f = (double) i / n, a = a0 + (a1 - a0) * f, e = Math.sin(Math.PI * Math.pow(f, 1.6)) * w;
                Vec3 c = o.add(x.scale(Math.cos(a) * r)).add(y.scale(Math.sin(a) * r)), b = c.subtract(side.scale(e)), d = c.add(side.scale(e));
                if (p != null) {
                    nappe(m, c, b, p, c1, k1 * f, c0, k0 * f);
                    nappe(m, c, d, q, c1, k1 * f, c0, k0 * f);
                }
                p = b;
                q = d;
                m = c;
            }
        }

        void anneau(Vec3 o, Vec3 x, Vec3 y, double r, double w, int c, double k) {
            arc(o, x, y, r + w * 0.5, 0, Math.PI * 2, w, c, k, c, k, false);
        }
    }

    static final Vec3 X = new Vec3(1, 0, 0), Y = new Vec3(0, 1, 0), Z = new Vec3(0, 0, 1);

    static double doux(double a, double b, double t) {
        double u = Mth.clamp((t - a) / (b - a), 0, 1);
        return u * u * (3 - 2 * u);
    }

    static double fenetre(double t, double a, double b, double c, double d) {
        return doux(a, b, t) * (1 - doux(c, d, t));
    }

    static RenderType lumiere() {
        return RenderType.entityTranslucentEmissive(BLANC, false);
    }

    /** The light that waits for the water: x, y, z as the eye sees them; its alpha and colour. */
    private static float[] tampon = new float[4096 * 3];
    private static int[] teintes = new int[4096];
    private static int nTampon;
    /** Its own buffer: Oculus keeps what is given to the game's one for later, and later is the next frame, before the water. */
    private static final MultiBufferSource.BufferSource PROPRE = MultiBufferSource.immediate(new com.mojang.blaze3d.vertex.BufferBuilder(1 << 16));

    /** v2.38.2: the light of the heritages comes last, over the water, the glass and the clouds that are behind it. */
    @SubscribeEvent
    public static void lumieres(RenderLevelStageEvent e) {
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            nTampon = 0;
        }
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || nTampon == 0) {
            return;
        }
        PoseStack view = com.mojang.blaze3d.systems.RenderSystem.getModelViewStack();
        view.pushPose();
        view.setIdentity();
        com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
        VertexConsumer v = PROPRE.getBuffer(lumiere());
        for (int i = 0; i < nTampon; i++) {
            int c = teintes[i];
            v.vertex(tampon[i * 3], tampon[i * 3 + 1], tampon[i * 3 + 2]).color(c >> 16 & 255, c >> 8 & 255, c & 255, c >>> 24)
                    .uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(0, 1, 0).endVertex();
        }
        PROPRE.endBatch();
        view.popPose();
        com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
        nTampon = 0;
    }

    // ------------------------------------------------------------------ the frame

    @SubscribeEvent
    public static void monde(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        courant = null;
        Minecraft mc = Minecraft.getInstance();
        traits = 0;
        if (mc.level == null || GESTES.isEmpty() && LIENS.isEmpty() && ECLATS.isEmpty()) {
            return;
        }
        float partial = e.getPartialTick();
        double now = mc.level.getGameTime() + partial;
        GESTES.values().removeIf(v -> now - v.since > v.geste.duree + 12 || now < v.since - 40);
        LIENS.removeIf(l -> now > l.until + 5 || now < l.since - 40);
        ECLATS.removeIf(x -> now - x.since > 30 || now < x.since - 40);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Encre g = Encre.monde(buffers, e.getPoseStack().last().pose(), e.getCamera().getPosition());
        for (Map.Entry<Integer, Vu> x : GESTES.entrySet()) {
            if (mc.level.getEntity(x.getKey()) instanceof LivingEntity who && who.isAlive()) {
                geste(g, who, x.getValue(), now, partial);
            }
        }
        for (Lien l : LIENS) {
            if (mc.level.getEntity(l.who) instanceof LivingEntity a && mc.level.getEntity(l.cible) instanceof LivingEntity b) {
                chaine(g, a, b, now - l.since, l.until - now, partial, now);
            }
        }
        for (Eclat x : ECLATS) {
            eclat(g, x, now - x.since, mc.level.getEntity(x.who), partial);
        }
        buffers.endBatch(Lumieres.pleine(BLANC));
        g.finir(buffers, e.getPoseStack().last().pose(), e.getCamera().getPosition(), now);
        buffers.endBatch();
    }

    /** The dragon's fire itself: billows thrown along the look, tick after tick. */
    @SubscribeEvent
    public static void cracher(net.minecraftforge.event.TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != net.minecraftforge.event.TickEvent.Phase.END || mc.level == null || mc.isPaused()) {
            return;
        }
        var rnd = mc.level.random;
        for (Map.Entry<Integer, Vu> x : GESTES.entrySet()) {
            Vu v = x.getValue();
            double t = mc.level.getGameTime() - v.since;
            if (v.geste != Pouvoirs.Geste.SOUFFLE || v.fini > 0 || t < 6 || t > Pouvoirs.SOUFFLER || !(mc.level.getEntity(x.getKey()) instanceof LivingEntity who)) {
                continue;
            }
            Repere r = repere(who, v.off, 1);
            Vec3 from = r.main.add(r.f.scale(premiere(who) ? 1.0 : 0.45)), to = r.eye.add(r.f.scale(Pouvoirs.SOUFFLE_LOIN)), d = to.subtract(from).normalize();
            for (int i = 0; i < 13; i++) {
                double k = 1.25 + rnd.nextDouble() * 0.25, w = 0.16;
                Vec3 p = from.add(d.scale(rnd.nextDouble() * 1.3));
                mc.level.addParticle(dev.behemothmoon.registry.ModParticles.BRASIER.get(), true, p.x, p.y, p.z, d.x * k + rnd.nextGaussian() * w, d.y * k + rnd.nextGaussian() * w, d.z * k + rnd.nextGaussian() * w);
            }
            for (int i = 0; i < 5; i++) {
                Vec3 p = from.add(d.scale(rnd.nextDouble() * 9));
                mc.level.addParticle(dev.behemothmoon.registry.ModParticles.BRAISE.get(), p.x, p.y, p.z, d.x * 0.7 + rnd.nextGaussian() * 0.12, d.y * 0.7 + 0.06 + rnd.nextGaussian() * 0.12, d.z * 0.7 + rnd.nextGaussian() * 0.12);
            }
            if (rnd.nextInt(3) == 0) {
                Vec3 p = from.add(d.scale(5 + rnd.nextDouble() * 10));
                mc.level.addParticle(ParticleTypes.LARGE_SMOKE, p.x, p.y + 0.6, p.z, d.x * 0.1, 0.06, d.z * 0.1);
            }
        }
    }

    /** The eye, the look, its side and its up; and where the hand of the gesture is. */
    private record Repere(Vec3 eye, Vec3 f, Vec3 s, Vec3 u, Vec3 main) {
    }

    /** Is this the player seeing his own gesture through his own eyes? */
    static boolean premiere(LivingEntity e) {
        Minecraft mc = Minecraft.getInstance();
        return e == mc.player && mc.getCameraEntity() == e && mc.options.getCameraType().isFirstPerson();
    }

    private static Repere repere(LivingEntity e, boolean off, float partial) {
        Vec3 eye = e.getEyePosition(partial), f = e.getViewVector(partial);
        Vec3 s = new Vec3(-f.z, 0, f.x);
        s = s.lengthSqr() < 1.0E-4 ? X : s.normalize(); // (his right)
        Vec3 u = s.cross(f).normalize();
        double side = (e.getMainArm() == HumanoidArm.RIGHT) != off ? 1 : -1;
        return new Repere(eye, f, s, u, eye.add(f.scale(0.85)).add(s.scale(0.34 * side)).add(u.scale(-0.30)));
    }

    private static void geste(Encre g, LivingEntity e, Vu v, double now, float partial) {
        double t = now - v.since;
        Repere r = repere(e, v.off, partial);
        Vec3 body = e.getPosition(partial).add(0, e.getBbHeight() * 0.55, 0);
        switch (v.geste) {
            case ASCENSION -> {
                double head = -1.1 + 2.7 * doux(5, 9, t), k = fenetre(t, 5, 6, 10, 15);
                if (k > 0) {
                    for (int j = -1; j <= 1; j++) {
                        Vec3 o = r.eye.add(r.u.scale(-0.35)).add(r.s.scale(j * 0.34 + 0.12)).add(r.f.scale(0.25));
                        g.arc(o, r.f, r.u, 2.5 - 0.12 * Math.abs(j), head - 1.5, head, 0.26, VIOLET, 0, LILAS, 0.95 * k, true);
                        g.arc(o, r.f, r.u, 2.56 - 0.12 * Math.abs(j), head - 1.1, head, 0.05, LILAS, k, 0xFFFFFF, k, true);
                        g.ruban(o, r.f, r.u, 2.5 - 0.12 * Math.abs(j), head - 1.5, head, 0.13, VIOLET, 0.15 * k, 0xF6E9FF, k);
                    }
                }
            }
            case CROISSANT -> {
                double head = 1.75 - 2.4 * doux(8, 12, t), k = fenetre(t, 7, 8, 12, 17);
                if (k > 0) {
                    Vec3 o = r.eye.add(r.u.scale(-0.3));
                    g.arc(o, r.f, r.u, 2.9, head, head + 1.7, 0.75, SANG, 0, FEU, 0.85 * k, true);
                    g.arc(o, r.f, r.u, 3.0, head, head + 1.3, 0.12, BRAISE, k, 0xFFF3D0, k, true);
                    g.ruban(o, r.f, r.u, 2.9, head + 1.7, head, 0.24, SANG, 0.1 * k, FEU, 0.85 * k);
                    g.ruban(o, r.f, r.u, 2.95, head + 1.3, head, 0.07, BRAISE, 0.6 * k, 0xFFF3D0, k);
                }
            }
            case APPEL -> {
                for (int j = 0; j < 3; j++) {
                    double q = (t - 10 - j * 3) / 11;
                    if (q > 0 && q < 1) {
                        double ray = 8 * (1 - Math.pow(1 - q, 2)), k = 1 - q;
                        Vec3 o = body.add(0, 0.2 - 0.3 * j, 0);
                        g.anneau(o, X, Z, ray, 0.30 * k, j == 1 ? LAITON : OR, 0.85 * k);
                        for (int i = 0; i < 24; i++) {
                            double a = i * Math.PI / 12 + j;
                            Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
                            g.bande(o.add(d.scale(ray)), o.add(d.scale(ray + 0.5 * k)).add(0, 0.5 * k, 0), 0.03, 0.005, BRAISE, 0.7 * k);
                        }
                    }
                }
            }
            case RAYON -> rayon(g, e, v, r, body, t, now, partial);
            case ECLAIRS -> {
                sceau(g, r.main.add(r.f.scale(premiere(e) ? 0.9 : 0.25)), r.s, r.u, (premiere(e) ? 0.24 : 0.5) * doux(0, 8, t), now, fenetre(t, 0, 6, 18, 24));
            }
            case ENTRAVE -> {
                double k = fenetre(t, 0, 5, 12, 20);
                g.anneau(r.main, r.s, r.u, 0.26 + 0.05 * Math.sin(now), 0.05, RUBIS, k);
                g.anneau(r.main, r.s, r.u, 0.38 + 0.5 * doux(6, 12, t), 0.03, OR, k * (1 - doux(8, 13, t)));
            }
            case SOUFFLE -> souffle(g, e, v, r, t, now);
            case BOUCLIER -> coeur(g, e, t, v.fini > 0 ? now - v.fini : 0, now, partial);
            case PARADE -> {
                double k = fenetre(t, 0, 3, 24, 30) * (v.fini > 0 ? 1 - doux(0, 3, now - v.fini) : 1);
                croissantDeLune(g, r.eye.add(r.f.scale(1.15)).add(r.u.scale(-0.45)), r.s, r.u, 0.85, k, now);
            }
            default -> {
            }
        }
    }

    /** The sun drawn on the air: two rings, eight rays, a ruby in the middle. */
    static void sceau(Encre g, Vec3 o, Vec3 x, Vec3 y, double r, double now, double k) {
        if (k <= 0.01 || r <= 0.02) {
            return;
        }
        g.anneau(o, x, y, r, 0.05 * r + 0.01, OR, k);
        g.anneau(o, x, y, r * 0.72, 0.03 * r + 0.008, RUBIS, 0.9 * k);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + now * 0.05, b = a + 0.11;
            Vec3 d = x.scale(Math.cos(a)).add(y.scale(Math.sin(a))), n = x.scale(Math.cos(b)).add(y.scale(Math.sin(b))), m = x.scale(Math.cos(a - 0.11)).add(y.scale(Math.sin(a - 0.11)));
            g.nappe(o.add(n.scale(r * 1.03)), o.add(m.scale(r * 1.03)), o.add(d.scale(r * 1.38)), o.add(d.scale(r * 1.38)), OR, k, BRAISE, 0.8 * k);
        }
        Vec3 a = x.scale(r * 0.22), b = y.scale(r * 0.30);
        g.nappe(o.subtract(a), o.subtract(b), o.add(a), o.add(b), RUBIS, k, ROSE, k);
    }

    private static void rayon(Encre g, LivingEntity e, Vu v, Repere r, Vec3 body, double t, double now, float partial) {
        boolean own = premiere(e); // (seen by the reader himself, the seal is small and a little further)
        Vec3 from = r.main.add(r.f.scale(own ? 0.9 : 0.25)).add(0, 0.12, 0);
        double open = fenetre(t, 0, 9, 31, 36);
        sceau(g, from, r.s, r.u, (own ? 0.20 : 0.42) * open, now, open);
        // the sphere round the reader
        double dome = 0.32 * fenetre(t, 2, 9, 29, 35);
        for (int i = 0; i < 6 && !own; i++) {
            double a = i * Math.PI / 6 + now * 0.02;
            g.anneau(body, new Vec3(Math.cos(a), 0, Math.sin(a)), Y, 1.25, 0.03, i % 2 == 0 ? OR : RUBIS, dome);
        }
        Entity cible = v.ids.isEmpty() ? null : e.level().getEntity(v.ids.get(0));
        double k = fenetre(t, 9, 10.5, 30, 34);
        if (cible == null || k <= 0) {
            return;
        }
        Vec3 to = cible.getPosition(partial).add(0, cible.getBbHeight() * 0.6, 0);
        var hit = e.level().clip(new ClipContext(e.getEyePosition(partial), to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
        to = hit.getType() == HitResult.Type.MISS ? to : hit.getLocation();
        to = from.lerp(to, doux(9, 11, t) * (1 - doux(31, 34, t)));
        double beat = 0.85 + 0.15 * Math.sin(now * 1.9);
        g.bande(from, to, 0.05, 0.20 * beat, SANG, 0.35 * k);
        g.bande(from, to, 0.04, 0.12 * beat, FEU, 0.65 * k);
        g.bande(from, to, 0.02, 0.055, 0xFFF0C4, k);
        Vec3 d = to.subtract(from);
        double len = d.length();
        if (len < 0.2) {
            return;
        }
        d = d.normalize();
        Vec3 s = new Vec3(-d.z, 0, d.x);
        s = s.lengthSqr() < 1.0E-4 ? X : s.normalize();
        Vec3 u = s.cross(d);
        int n = (int) Math.min(60, len * 5);
        for (int w = 0; w < 2; w++) {
            Vec3 p = null;
            for (int i = 0; i <= n; i++) {
                double f = (double) i / n, a = f * len * 2.2 - now * 0.9 + w * Math.PI, ray = 0.10 + 0.13 * f;
                Vec3 q = from.add(d.scale(len * f)).add(s.scale(Math.cos(a) * ray)).add(u.scale(Math.sin(a) * ray));
                if (p != null) {
                    g.bande(p, q, 0.012, 0.012, OR, 0.8 * k);
                }
                p = q;
            }
        }
        sceau(g, to.subtract(d.scale(0.1)), s, u, 0.55 * beat, -now, k);
    }

    /** v2.38.0 - the breath: tongues that rush along it, a white heart, and the billows of cracher(). */
    private static void souffle(Encre g, LivingEntity e, Vu v, Repere r, double t, double now) {
        double end = v.fini > 0 ? 1 - doux(0, 5, now - v.fini) : 1, op = doux(5.5, 8, t) * end;
        boolean own = premiere(e);
        Vec3 from = r.main.add(r.f.scale(own ? 0.75 : 0.35));
        double charge = fenetre(t, 0, 5, 7, 10);
        for (int i = 0; i < 9 && charge > 0; i++) { // (the fire is drawn in first)
            double a = i * 2.4 + now * 0.5, d = 0.9 * (1 - (t * 0.16 + i * 0.11) % 1);
            Vec3 n = r.s.scale(Math.cos(a) * d).add(r.u.scale(Math.sin(a) * d));
            g.langue(from.add(n), n.scale(-1).add(r.f.scale(0.05)), 0.16, 0.30, Flammes.FEU, i * 1.3, charge);
        }
        if (op <= 0.01) {
            return;
        }
        double far = Pouvoirs.SOUFFLE_LOIN * doux(6, 15, t);
        Vec3 to = r.eye.add(r.f.scale(Pouvoirs.SOUFFLE_LOIN));
        var hit = e.level().clip(new ClipContext(r.eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
        boolean stopped = hit.getType() != HitResult.Type.MISS;
        double wall = stopped ? Math.max(1, r.eye.distanceTo(hit.getLocation())) : Pouvoirs.SOUFFLE_LOIN, len = Math.min(far, wall);
        Vec3 d = to.subtract(from).normalize(), s = new Vec3(-d.z, 0, d.x);
        s = s.lengthSqr() < 1.0E-4 ? X : s.normalize();
        Vec3 u = s.cross(d);
        // the white heart of the jet
        g.bande(from, from.add(d.scale(len * 0.45)), 0.05, 0.16, 0xFFF6D0, 0.95 * op);
        g.bande(from, from.add(d.scale(len * 0.7)), 0.10, 0.34, 0xFFC23A, 0.55 * op);
        // the tongues, one behind the other, wider as they go
        for (int j = 0; j < 30; j++) {
            double x = (j * 0.61 + now * 1.15) % Math.max(1, len), ray = 0.04 + 0.13 * x, a = j * 2.4 + now * 0.13;
            Vec3 at = from.add(d.scale(x)).add(s.scale(Math.cos(a) * ray)).add(u.scale(Math.sin(a) * ray));
            double h = Math.min(1.0 + 0.16 * x, len - x + 0.6);
            g.langue(at, d.add(s.scale(Math.cos(a) * 0.12)).add(u.scale(Math.sin(a) * 0.12 + 0.05)), 0.30 + 0.17 * x, h, Flammes.FEU, j * 1.7, op * (own && x < 1.2 ? 0.55 : 1));
        }
        // round the jaw
        for (int j = 0; j < 7; j++) {
            double a = j * 0.9 + now * 0.35;
            Vec3 n = s.scale(Math.cos(a)).add(u.scale(Math.sin(a)));
            g.langue(from.add(n.scale(0.08)), d.add(n.scale(0.7)), 0.22, own ? 0.35 : 0.62, Flammes.FEU, j * 2.1, op * (own ? 0.7 : 1));
        }
        if (stopped && far >= wall) { // the wall it licks
            Vec3 at = hit.getLocation().subtract(d.scale(0.12));
            for (int i = 0; i < 12; i++) {
                double a = i * 0.5236 + now * 0.05, ray = 0.35 + 0.3 * Math.sin(i * 5);
                Vec3 n = s.scale(Math.cos(a)).add(u.scale(Math.sin(a)));
                g.langue(at.add(n.scale(ray)), n.add(Y.scale(0.5)), 0.9, 1.4 + 0.5 * Math.sin(now * 0.7 + i * 5), Flammes.FEU, i * 1.9, op);
            }
        }
    }

    /** The black heart's shield: a wall of dark plates before him, their cracks red. */
    private static void coeur(Encre g, LivingEntity e, double t, double fini, double now, float partial) {
        double k = doux(0, 4, t) * (1 - doux(Pouvoirs.Geste.BOUCLIER.duree - 4, Pouvoirs.Geste.BOUCLIER.duree, t)) * (fini > 0 ? 1 - doux(0, 4, fini) : 1);
        if (k <= 0.01) {
            return;
        }
        double yaw = Math.toRadians(e.getViewYRot(partial)), pulse = 0.5 + 0.5 * Math.pow(Math.sin(now * Math.PI / 20), 8);
        Vec3 o = e.getPosition(partial);
        double own = premiere(e) ? 0.45 : 1; // (one must see through one's own shield)
        int nx = 16, ny = 5;
        for (int i = 0; i < nx; i++) {
            for (int j = 0; j < ny; j++) {
                double born = doux(0, 1, k * 1.8 - Math.abs(i - 7.5) * 0.09);
                if (born <= 0) {
                    continue;
                }
                double a0 = yaw + Math.toRadians(-100 + 200.0 * i / nx), a1 = yaw + Math.toRadians(-100 + 200.0 * (i + 1) / nx), y0 = 0.05 + 2.1 * j / ny, y1 = 0.05 + 2.1 * (j + 1) / ny;
                double r = 1.45 + 0.10 * Math.sin(Math.PI * (j + 0.5) / ny), in = 0.02;
                Vec3 p = new Vec3(-Math.sin(a0 + in) * r, y0 + in, Math.cos(a0 + in) * r), q = new Vec3(-Math.sin(a1 - in) * r, y0 + in, Math.cos(a1 - in) * r);
                Vec3 h = new Vec3(0, (y1 - y0 - 2 * in) * born, 0), pp = o.add(p), qq = o.add(q);
                g.nappe(pp, qq, qq.add(h), pp.add(h), NOIR, 0.55 * k * own, 0x2A0610, 0.45 * k * own);
                // its red edge, and a crack across one plate in three
                g.nappe(pp, qq, qq.add(0, 0.03, 0), pp.add(0, 0.03, 0), SANG, (0.55 + 0.4 * pulse) * k, SANG, (0.55 + 0.4 * pulse) * k);
                g.nappe(pp, pp.add(h), pp.add(h).lerp(qq.add(h), 0.10), pp.lerp(qq, 0.10), SANG, (0.4 + 0.4 * pulse) * k * own, SANG, 0);
                if ((i * 7 + j * 3) % 3 == 0) {
                    // (a crack drawn on the plate itself)
                    Vec3 across = qq.subtract(pp).normalize(), a = pp.lerp(qq, 0.25), m = pp.lerp(qq.add(h), 0.5).add(across.scale(0.04)), b = qq.add(h).lerp(pp.add(h), 0.35);
                    double c = (0.6 + 0.4 * pulse) * k * (own < 1 ? 0.7 : 1);
                    g.nappe(a.subtract(across.scale(0.006)), a.add(across.scale(0.006)), m.add(across.scale(0.018)), m.subtract(across.scale(0.018)), RUBIS, c, RUBIS, c);
                    g.nappe(m.subtract(across.scale(0.018)), m.add(across.scale(0.018)), b.add(across.scale(0.004)), b.subtract(across.scale(0.004)), RUBIS, c, RUBIS, c);
                }
            }
        }
    }

    static void croissantDeLune(Encre g, Vec3 o, Vec3 x, Vec3 y, double r, double k, double now) {
        if (k <= 0.01) {
            return;
        }
        double a0 = 0.62, a1 = Math.PI * 2 - 0.62;
        Vec3 p = null, q = null;
        for (int i = 0; i <= 36; i++) {
            double f = i / 36.0, a = a0 + (a1 - a0) * f, w = Math.sin(Math.PI * f) * r * 0.42;
            Vec3 d = x.scale(Math.cos(a)).add(y.scale(Math.sin(a))), b = o.add(d.scale(r - w)), c = o.add(d.scale(r));
            if (p != null) {
                g.nappe(p, b, c, q, VIOLET, 0.35 * k, LILAS, 0.85 * k);
            }
            p = b;
            q = c;
        }
        g.arc(o, x, y, r * 1.12, now * 0.08, now * 0.08 + 5.4, 0.03, OR, 0.8 * k, OR, 0.8 * k, true);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 - now * 0.05;
            Vec3 s = o.add(x.scale(Math.cos(a) * r * 1.3)).add(y.scale(Math.sin(a) * r * 1.3)), u = x.scale(0.05), v = y.scale(0.09);
            g.nappe(s.subtract(u), s.subtract(v), s.add(u), s.add(v), OR, 0.9 * k, 0xFFF3CC, 0.9 * k);
        }
    }

    /** Links of gold from the wrist to the prey, turning about a loose line, and two rings that close on it. */
    private static void chaine(Encre g, LivingEntity a, LivingEntity b, double t, double left, float partial, double now) {
        double k = doux(0, 3, t) * doux(0, 4, left + 4);
        Vec3 from = repere(a, !a.getMainHandItem().is(Heritages.objet("ysmera_bracelet")), partial).main, to = b.getPosition(partial).add(0, b.getBbHeight() * 0.55, 0);
        Vec3 d = to.subtract(from);
        double len = d.length(), reach = doux(0, 5, t);
        if (len > 0.3) {
            d = d.normalize();
            Vec3 s = new Vec3(-d.z, 0, d.x);
            s = s.lengthSqr() < 1.0E-4 ? X : s.normalize();
            Vec3 u = s.cross(d);
            int n = (int) Mth.clamp(len * 3.4, 4, 60);
            Vec3 p = null;
            for (int i = 0; i <= n * reach; i++) {
                double f = (double) i / n, sag = -0.55 * Math.sin(Math.PI * f) * Math.min(1, len / 8), an = f * 9 - now * 0.12, ray = 0.12 * Math.sin(Math.PI * f);
                Vec3 q = from.add(d.scale(len * f)).add(0, sag, 0).add(s.scale(Math.cos(an) * ray)).add(u.scale(Math.sin(an) * ray));
                if (p != null) {
                    maillon(g, p, q, i % 2 == 0, k);
                }
                p = q;
            }
        }
        // (what closes round the prey is Ysmera's own coil: fx/YsmeraMagic.enchainer. A shader pack does not let her magic through:
        //  there it is drawn here, link by link)
        if (BehemoonSky.shaders()) {
            entraves(g, b, t, partial, k, now);
        }
    }

    /** Ysmera's binding in plain light: six anchors, their chains, the coil round the prey, the seals under it. */
    private static void entraves(Encre g, LivingEntity b, double t, float partial, double k, double now) {
        double wide = Mth.clamp(b.getBbWidth() / 0.75, 0.8, 5), high = Mth.clamp(b.getBbHeight() / 1.9, 0.7, 4), grow = doux(0, 6, t), far = wide > 1 ? 0.5 + 0.5 * wide : wide;
        Vec3 p = b.getPosition(partial);
        sceau(g, p.add(0, 0.06, 0), X, Z, 1.25 * far * grow, now, 0.9 * k);
        for (int j = 0; j < 6; j++) {
            double a = j * Math.PI / 3 + 0.271 + b.getId() % 7 * 0.745;
            Vec3 e = new Vec3(Math.sin(a), 0, Math.cos(a)), ground = p.add(e.scale((2.03 + 0.33 * (j % 2)) * far)).add(0, 0.05, 0), anchor = j % 2 == 0 ? ground : ground.add(0, 2.9 * high, 0), dest = p.add(e.scale(0.2 * wide)).add(0, (1.337 - 0.212 * (j % 3)) * high, 0);
            if (j % 2 == 0) {
                sceau(g, ground, X, Z, 0.34 * grow, -now, 0.9 * k);
            } else {
                g.anneau(anchor, X, Y, 0.10, 0.05, BRAISE, k);
                g.anneau(anchor, Z, Y, 0.10, 0.05, BRAISE, k);
            }
            int n = (int) Mth.clamp(anchor.distanceTo(dest) / 0.2, 4, 60);
            Vec3 was = anchor;
            for (int i = 1; i <= n * grow; i++) {
                double f = (double) i / n;
                Vec3 q = anchor.lerp(dest, f).add(0, -0.10 * Math.sin(Math.PI * f), 0);
                maillon(g, was, q, i % 2 == 0, k, 1.5, SANG, FEU);
                was = q;
            }
        }
        Vec3 was = null;
        for (int i = 0; i <= 40 * doux(4, 10, t); i++) {
            double f = i / 40.0, a = 1.6 + f * Math.PI * 4.7;
            Vec3 q = p.add(Math.sin(a) * 0.49 * wide, (0.38 + 1.014 * f) * high, Math.cos(a) * 0.49 * wide);
            if (was != null) {
                maillon(g, was, q, i % 2 == 0, k, 1.5, SANG, FEU);
            }
            was = q;
        }
    }

    /** One link: a flat ring of four sides, every other one turned a quarter. */
    private static void maillon(Encre g, Vec3 a, Vec3 b, boolean flat, double k) {
        maillon(g, a, b, flat, k, 1, LAITON, OR);
    }

    private static void maillon(Encre g, Vec3 a, Vec3 b, boolean flat, double k, double size, int edge, int heart) {
        Vec3 d = b.subtract(a);
        if (d.lengthSqr() < 1.0E-6) {
            return;
        }
        Vec3 n = d.normalize(), s = Math.abs(n.y) > 0.95 ? X : new Vec3(-n.z, 0, n.x).normalize(), u = s.cross(n), w = (flat ? s : u).scale(0.055 * size), th = (flat ? u : s).scale(0.02 * size);
        Vec3 a2 = a.subtract(d.scale(0.12)), b2 = b.add(d.scale(0.12));
        for (int z = -1; z <= 1; z += 2) {
            Vec3 o = w.scale(z);
            g.nappe(a2.add(o).subtract(th), a2.add(o).add(th), b2.add(o).add(th), b2.add(o).subtract(th), edge, k, heart, k);
            g.nappe(a2.add(o), a2.add(o.scale(0.45)), b2.add(o.scale(0.45)), b2.add(o), edge, k, BRAISE, k);
        }
        g.nappe(a2.subtract(w), a2.add(w), a2.add(w).add(d.scale(0.14)), a2.subtract(w).add(d.scale(0.14)), heart, k, heart, k);
        g.nappe(b2.subtract(w), b2.add(w), b2.add(w).subtract(d.scale(0.14)), b2.subtract(w).subtract(d.scale(0.14)), heart, k, heart, k);
    }

    private static void eclat(Encre g, Eclat x, double t, Entity who, float partial) {
        switch (x.kind) {
            case Pouvoirs.CHOC -> choc(g, x.at.add(0, 0.06, 0), t, x.size, FEU, SANG);
            case Pouvoirs.MARQUE -> {
                double k = fenetre(t, 0, 3, 16, 20);
                sceau(g, x.at.add(0, 0.07, 0), X, Z, 1.55 * doux(0, 5, t), t * 1.5, k);
            }
            case Pouvoirs.FOUDRE -> {
                double k = 1 - doux(3, 11, t);
                if (k > 0) {
                    Vec3 a = x.at.add(0, 14, 0);
                    for (int i = 1; i <= 9; i++) {
                        double s = 0.45 * (1 - i / 9.0) + 0.05;
                        Vec3 b = i == 9 ? x.at : x.at.add(Math.sin(i * 7.3 + x.since) * s, 14 - 14 * i / 9.0, Math.cos(i * 5.1 + x.since) * s);
                        g.bande(a, b, 0.30 * k, 0.30 * k, SANG, 0.4 * k);
                        g.bande(a, b, 0.13 * k, 0.13 * k, FEU, 0.8 * k);
                        g.bande(a, b, 0.05, 0.05, 0xFFF3D0, k);
                        a = b;
                    }
                }
                choc(g, x.at.add(0, 0.06, 0), t, 1.9, RUBIS, OR);
            }
            case Pouvoirs.RENVOI, Pouvoirs.VIE, Pouvoirs.ECLIPSE -> {
                double wide = x.kind == Pouvoirs.ECLIPSE ? x.size : Pouvoirs.COEUR_LOIN;
                double k = 1 - doux(5, 18, t), r = wide * (1 - Math.pow(1 - Mth.clamp(t / 9, 0, 1), 2));
                Vec3 o = x.at.add(0, 0.9, 0);
                g.anneau(o, X, Z, r, 0.35 * k, SANG, 0.9 * k);
                g.anneau(o, X, Z, r * 0.8, 0.8 * k, NOIR, 0.6 * k);
                for (int i = 0; i < 18; i++) {
                    double a = i * 0.349 + 0.2;
                    Vec3 d = new Vec3(Math.cos(a), 0.12 * Math.sin(i * 5), Math.sin(a));
                    g.bande(o.add(d.scale(r * 0.35)), o.add(d.scale(r * 1.05)), 0.09 * k, 0.01, i % 2 == 0 ? RUBIS : NOIR, 0.9 * k);
                    d = new Vec3(d.x, 0, d.z);
                    g.langue(x.at.add(d.scale(r * 0.96)), Y.add(d.scale(0.45)), 1.1, 1.9 * k, Flammes.NOIR, i * 1.7, k);
                }
                if (x.kind == Pouvoirs.VIE) { // (the king stands up in a pillar of his own fire)
                    for (int i = 0; i < 26; i++) {
                        double a = i * 2.4 + t * 0.2, d = 0.35 + 0.05 * i;
                        g.langue(x.at.add(Math.cos(a) * d, 0.1 * (i % 5), Math.sin(a) * d), Y, 0.9, (3.4 - 0.08 * i) * k, Flammes.NOIR, i * 1.3, k);
                    }
                }
            }
            case Pouvoirs.LUNE -> { // v2.46.0: Thalven's moon rises over a place, hangs there, and comes down on it
                double monte = doux(0, 9, t), tombe = doux(11, 16, t), k = monte * (1 - doux(15, 18, t)), r = Math.max(1.4, x.size * 0.55);
                Vec3 f = who == null ? X : x.at.subtract(who.getPosition(partial));
                f = new Vec3(f.x, 0, f.z);
                f = f.lengthSqr() < 1.0E-3 ? X : f.normalize();
                Vec3 s = new Vec3(-f.z, 0, f.x);
                croissantDeLune(g, x.at.add(0, r + 0.4 + 3.2 * monte * (1 - tombe), 0), s, Y, r * (0.6 + 0.4 * monte), k, x.since + t);
                double cercle = doux(0, 6, t) * (1 - doux(16, 20, t));
                g.anneau(x.at.add(0, 0.06, 0), X, Z, x.size, 0.07, LILAS, 0.8 * cercle);
                g.anneau(x.at.add(0, 0.05, 0), X, Z, x.size * 0.82, 0.5, VIOLET, 0.25 * cercle);
                if (t > 15) {
                    double u = 1 - doux(17, 28, t);
                    g.anneau(x.at.add(0, 0.08, 0), X, Z, x.size * 1.15 * doux(15, 22, t), 0.45 * u, VIOLET, 0.9 * u);
                    for (int i = 0; i < 16; i++) {
                        double a = i * Math.PI / 8;
                        Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
                        g.bande(x.at.add(d.scale(x.size * 0.25)).add(0, 0.1, 0), x.at.add(d.scale(x.size * doux(15, 21, t))).add(0, 0.1 + 1.6 * u * (i % 3) / 3.0, 0), 0.10 * u, 0.01, i % 3 == 0 ? OR : LILAS, 0.95 * u);
                    }
                }
            }
            case Pouvoirs.SOLEIL -> { // v2.46.0: a black sun stands over a place and drinks all that is about it, then closes
                double k = doux(0, 4, t) * (1 - doux(17, 19, t)), r = Math.max(1.1, x.size * 0.24) * (0.3 + 0.7 * doux(0, 6, t)) * (1 - 0.75 * doux(14, 18, t));
                if (k > 0.01) {
                    Vec3 o = x.at.add(0, 1.6 + x.size * 0.24, 0), f = who == null ? X : o.subtract(who.getEyePosition(partial));
                    f = f.lengthSqr() < 1.0E-3 ? X : f.normalize();
                    Vec3 s = new Vec3(-f.z, 0, f.x);
                    s = s.lengthSqr() < 1.0E-4 ? X : s.normalize();
                    Vec3 u = s.cross(f).normalize();
                    for (int i = 0; i < 14; i++) { // (rays that breathe)
                        double a = i * Math.PI / 7 + t * 0.03, l = r * (1.45 + 0.35 * Math.sin(i * 2.1 + t * 0.5));
                        Vec3 d = s.scale(Math.cos(a)).add(u.scale(Math.sin(a)));
                        g.bande(o.add(d.scale(r * 0.95)), o.add(d.scale(l)), 0.16 * r, 0.01, i % 2 == 0 ? FEU : SANG, 0.9 * k);
                        g.langue(o.add(d.scale(r * 0.9)), d, 0.5 * r, 0.9 * r * k, Flammes.NOIR, i * 1.9, k);
                    }
                    g.anneau(o, s, u, r * 0.92, 0.30 * r, SANG, 0.8 * k);
                    g.anneau(o, s, u, r * 0.94, 0.14 * r, OR, k);
                    g.anneau(o.subtract(f.scale(0.03)), s, u, r * 0.49, r * 0.98, NOIR, k);
                    for (int i = 0; i < 20; i++) { // (what it drinks, from the ground up to it)
                        double a = i * 0.94 + t * 0.10, q = Mth.frac(t * 0.09 + i * 0.37), d = x.size * 1.3 * (1 - q);
                        Vec3 b = x.at.add(Math.cos(a) * d, 0.1, Math.sin(a) * d).lerp(o, q * q), c = x.at.add(Math.cos(a - 0.12) * (d + 0.9), 0.1, Math.sin(a - 0.12) * (d + 0.9)).lerp(o, q * q * 0.8);
                        g.bande(c, b, 0.01, 0.09, i % 3 == 0 ? OR : RUBIS, 0.85 * k * Math.sin(Math.PI * q));
                    }
                    g.anneau(x.at.add(0, 0.06, 0), X, Z, x.size, 0.08, RUBIS, 0.8 * k);
                    g.anneau(x.at.add(0, 0.05, 0), X, Z, x.size * (1 - Mth.frac(t * 0.12)), 0.25, SANG, 0.45 * k);
                }
            }
            case Pouvoirs.VERDICT -> { // v2.46.0: Korvath's hammer, of fire, comes down from above
                double h = 9 * (1 - Math.pow(Mth.clamp((t - 1) / 6, 0, 1), 2)), k = doux(0, 2, t) * (1 - doux(9, 14, t)), q = 0.9 + 0.08 * x.size;
                Vec3 f = who == null ? X : x.at.subtract(who.getPosition(partial));
                f = new Vec3(f.x, 0, f.z);
                f = f.lengthSqr() < 1.0E-3 ? X : f.normalize();
                Vec3 s = new Vec3(-f.z, 0, f.x), o = x.at.add(0, h, 0);
                double mx = 1.15 * q, my = 1.25 * q;
                g.nappe(o.add(s.scale(-mx)), o.add(s.scale(-mx)).add(0, my, 0), o.add(s.scale(mx)).add(0, my, 0), o.add(s.scale(mx)), LAITON, 0.95 * k, FEU, 0.95 * k); // (its head)
                g.nappe(o.add(s.scale(-mx * 0.78)).add(0, my * 0.2, 0), o.add(s.scale(-mx * 0.78)).add(0, my * 0.8, 0), o.add(s.scale(mx * 0.78)).add(0, my * 0.8, 0), o.add(s.scale(mx * 0.78)).add(0, my * 0.2, 0), BRAISE, k, OR, k);
                g.bande(o.add(s.scale(-mx * 1.12)).add(0, my * 0.5, 0), o.add(s.scale(-mx * 0.9)).add(0, my * 0.5, 0), my * 1.15, my * 1.15, OR, k);
                g.bande(o.add(s.scale(mx * 0.9)).add(0, my * 0.5, 0), o.add(s.scale(mx * 1.12)).add(0, my * 0.5, 0), my * 1.15, my * 1.15, OR, k);
                g.bande(o.add(0, my, 0), o.add(0, my + 3.0 * q, 0), 0.26 * q, 0.20 * q, LAITON, k);
                g.bande(o.add(0, my, 0), o.add(0, my + 3.0 * q, 0), 0.09 * q, 0.07 * q, 0xFFF3D0, k);
                for (int i = -2; i <= 2 && t < 8; i++) { // (its wake)
                    g.bande(o.add(s.scale(i * 0.45 * q)).add(0, my, 0), o.add(s.scale(i * 0.45 * q)).add(0, my + 3.5 + Math.abs(i), 0), 0.22, 0.01, i % 2 == 0 ? FEU : SANG, 0.6 * k);
                }
                g.anneau(x.at.add(0, 0.06, 0), X, Z, x.size, 0.08, OR, 0.8 * doux(0, 3, t) * (1 - doux(8, 12, t)));
            }
            case Pouvoirs.OUVRE -> { // the great arrow opens
                double k = 1 - doux(1, 8, t);
                Vec3 v = who == null ? Y : who.getViewVector(partial), s = new Vec3(-v.z, 0, v.x);
                s = s.lengthSqr() < 1.0E-4 ? X : s.normalize();
                Vec3 u = s.cross(v);
                g.anneau(x.at, s, u, 0.2 + 1.5 * doux(0, 6, t), 0.12 * k, RUBIS, k);
                g.anneau(x.at, s, u, 0.1 + 0.9 * doux(0, 6, t), 0.22 * k, NOIR, 0.8 * k);
                for (int i = 0; i < 9; i++) {
                    double a = i * 0.698;
                    Vec3 n = s.scale(Math.cos(a)).add(u.scale(Math.sin(a)));
                    g.langue(x.at.add(n.scale(0.15)), n.add(v.scale(0.8)), 0.30, 0.9 * k, Flammes.NOIR, i * 2.3, k);
                }
            }
            case Pouvoirs.PARE -> {
                if (who instanceof LivingEntity e) {
                    Repere r = repere(e, false, partial);
                    double k = 1 - doux(0, 9, t);
                    Vec3 o = r.eye.add(r.f.scale(1.15)).add(r.u.scale(-0.45));
                    g.anneau(o, r.s, r.u, 0.4 + 1.4 * doux(0, 7, t), 0.10 * k, LILAS, k);
                    for (int i = 0; i < 12; i++) {
                        double a = i * 0.5236, d = 0.4 + 1.3 * doux(0, 7, t);
                        Vec3 n = r.s.scale(Math.cos(a)).add(r.u.scale(Math.sin(a)));
                        g.bande(o.add(n.scale(d)), o.add(n.scale(d + 0.35 * k)), 0.05 * k, 0.005, i % 3 == 0 ? OR : VIOLET, k);
                    }
                }
            }
            case Pouvoirs.TOUCHE -> {
                if (who instanceof LivingEntity e) {
                    Repere r = repere(e, false, partial);
                    double k = 1 - doux(1, 6, t), head = -0.9 + 1.9 * doux(0, 3, t);
                    for (int j = -1; j <= 1; j++) {
                        Vec3 o = r.eye.add(r.u.scale(-0.45 + j * 0.24));
                        g.arc(o, r.f, r.s.scale(-1), 2.7, head - 1.2, head, 0.16, VIOLET, 0, LILAS, 0.8 * k, true);
                        g.ruban(o, r.f, r.s.scale(-1), 2.7, head - 1.2, head, 0.05, VIOLET, 0.2 * k, 0xF6E9FF, 0.9 * k);
                    }
                }
            }
            default -> {
            }
        }
    }

    /** The ground answers: a ring, cracks full of fire, tongues that rise from them. */
    private static void choc(Encre g, Vec3 o, double t, double size, int c, int edge) {
        double k = 1 - doux(9, 24, t), r = size * doux(0, 6, t);
        if (k <= 0) {
            return;
        }
        if (t < 11) {
            g.anneau(o, X, Z, size * 1.15 * doux(0, 10, t), 0.32 * (1 - t / 11), BRAISE, 1 - t / 11);
        }
        for (int i = 0; i < 11; i++) {
            double a = 2.399 * i, len = r * (0.75 + 0.25 * Math.sin(i * 17));
            Vec3 p = o;
            for (int j = 1; j <= 5; j++) {
                double b = a + 0.16 * Math.sin(j * 19 + i * 11), d = len * j / 5;
                Vec3 q = o.add(Math.cos(b) * d, 0.005 * j, Math.sin(b) * d), w = new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(0.024 * size * (6 - j) / 5), w2 = w.scale(0.75);
                g.nappe(p.subtract(w), p.add(w), q.add(w2), q.subtract(w2), c, 0.95 * k, edge, 0.85 * k);
                if (j % 2 == 1) {
                    double h = fenetre(t - j * 0.5, 0, 3, 5, 14) * size * (0.22 + 0.10 * Math.sin(i * 12.0 + j * 8));
                    if (h > 0.02) {
                        Vec3 e = new Vec3(Math.cos(a * 1.7), 0, Math.sin(a * 1.7)).scale(0.10 * size * 0.5);
                        g.nappe(q.subtract(e), q.add(e), q.add(e.scale(0.2)).add(0, h, 0), q.add(0, h, 0), c, 0.8 * k, BRAISE, 0);
                    }
                }
                p = q;
            }
        }
    }

    // ------------------------------------------------------------------ what flies

    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Enregistrer {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(Heritages.TRAIT.get(), Vol::new);
        }
    }

    public static final class Vol extends EntityRenderer<Trait> {
        private GlbPose pose;

        public Vol(EntityRendererProvider.Context c) {
            super(c);
        }

        @Override
        public ResourceLocation getTextureLocation(Trait t) {
            return BLANC;
        }

        @Override
        public void render(Trait x, float yaw, float partial, PoseStack ps, MultiBufferSource buffers, int light) {
            double t = x.tickCount + partial;
            Vec3 v = x.getDeltaMovement();
            v = v.lengthSqr() < 1.0E-6 ? Z : v.normalize();
            Vec3 s = new Vec3(-v.z, 0, v.x);
            s = s.lengthSqr() < 1.0E-4 ? X : s.normalize();
            Vec3 u = s.cross(v);
            ps.pushPose();
            ps.translate(0, 0.3, 0);
            if (x.sorte() == Trait.MARTEAU) {
                GlbModels.Loaded m = GlbModels.INSTANCE.get("butin_korvath_hammer");
                if (m != null) {
                    if (pose == null || pose.glb() != m.glb) {
                        pose = new GlbPose(m.glb);
                        pose.rest();
                        pose.bake();
                    }
                    ps.pushPose();
                    ps.mulPose(Axis.YP.rotation((float) Mth.atan2(v.x, v.z)));
                    ps.mulPose(Axis.XP.rotationDegrees((float) (t * (x.revient() ? -38 : 38))));
                    ps.mulPose(Axis.YP.rotationDegrees(90)); // (its wide head in the plane it turns in)
                    ps.scale(0.9F, 0.9F, 0.9F);
                    ps.translate(0, -0.72, 0);
                    GlbCreatureRenderer.draw(m, pose, ps, buffers, light, OverlayTexture.NO_OVERLAY);
                    ps.popPose();
                }
            }
            Encre g = new Encre(buffers.getBuffer(lumiere()), ps.last().pose(), Vec3.ZERO);
            switch (x.sorte()) {
                case Trait.MARTEAU -> {
                    for (int j = 0; j < 3; j++) {
                        double a = j * Math.PI * 2 / 3 + t * 0.66;
                        Vec3 n = u.scale(Math.cos(a) * 0.55).add(v.scale(Math.sin(a) * 0.55));
                        g.bande(n, n.subtract(v.scale(1.5)), 0.05, 0.004, j == 0 ? BRAISE : FEU, 0.7);
                    }
                }
                case Trait.CROISSANT -> {
                    double k = Math.min(1, t / 2) * (1 - doux(15, 19, t));
                    ps.scale(1.45F, 1.45F, 1.45F);
                    Vec3 o = v.scale(-0.75);
                    g.arc(o, v, Y, 1.25, -1.35, 1.35, 0.60, SANG, 0.15 * k, FEU, 0.9 * k, true);
                    g.arc(o, v, Y, 1.31, -1.25, 1.25, 0.12, BRAISE, k, 0xFFF3D0, k, true);
                    g.arc(o.add(s.scale(0.05)), v, Y, 1.20, -1.2, 1.2, 0.34, NOIR, 0.5 * k, SANG, 0.6 * k, true);
                    for (int z = -1; z <= 1; z += 2) { // (from behind it must be seen too: two flanks, thin at both ends)
                        g.arc(o, v.add(s.scale(0.34 * z)).normalize(), Y, 1.28, -1.3, 1.3, 0.34, SANG, 0.1 * k, FEU, 0.8 * k, true);
                        g.arc(o, v.add(s.scale(0.16 * z)).normalize(), Y, 1.30, -1.2, 1.2, 0.10, BRAISE, 0.8 * k, 0xFFF3D0, k, true);
                    }
                    for (int i = 0; i < 9; i++) {
                        double a = -1.1 + 2.2 * i / 8;
                        Vec3 p = o.add(v.scale(Math.cos(a) * 1.0)).add(Y.scale(Math.sin(a) * 1.0));
                        g.bande(p, p.subtract(v.scale(0.9 + 0.35 * Math.sin(t * 1.4 + i * 4))), 0.10, 0.01, i % 2 == 0 ? FEU : SANG, 0.65 * k);
                    }
                }
                case Trait.GRANDE -> { // a black bolt as long as a man, its head red, its fletching of fire
                    double tail = Math.min(3.4, t * 1.6);
                    Vec3 tip = v.scale(1.15), neck = v.scale(0.62), foot = v.scale(-0.95);
                    g.bande(neck, foot, 0.055, 0.045, 0x2A1210, 1);
                    g.bande(neck, foot, 0.075, 0.02, SANG, 0.45);
                    for (Vec3 n : new Vec3[]{s, u, s.add(u).normalize(), s.subtract(u).normalize()}) {
                        g.nappe(neck.subtract(n.scale(0.24)), neck.add(n.scale(0.24)), tip, tip, NOIR, 1, 0xFF5A48, 1);
                        g.nappe(neck.subtract(n.scale(0.13)), neck.add(n.scale(0.13)), tip, tip, RUBIS, 1, 0xFFE8D8, 1);
                        g.langue(foot.add(v.scale(0.35)), v.scale(-1).add(n.scale(0.35)), 0.34, 0.85, Flammes.NOIR, n.y * 5 + 2, 1);
                        g.langue(foot.add(v.scale(0.35)), v.scale(-1).subtract(n.scale(0.35)), 0.34, 0.85, Flammes.NOIR, n.x * 5 + 4, 1);
                    }
                    g.bande(foot, foot.subtract(v.scale(tail)), 0.12, 0.004, SANG, 0.7);
                    g.bande(foot, foot.subtract(v.scale(tail * 0.7)), 0.05, 0.002, 0xFFD0B8, 1);
                }
                default -> {
                    double tail = Math.min(2.6, t * 1.4);
                    g.bande(v.scale(0.35), v.scale(-tail), 0.05, 0.002, SANG, 0.75);
                    g.bande(v.scale(0.35), v.scale(-tail * 0.55), 0.022, 0.002, 0xFFD0B8, 1);
                    Vec3 tip = v.scale(0.62), b = v.scale(0.28);
                    for (Vec3 n : new Vec3[]{s, u}) {
                        g.nappe(b.subtract(n.scale(0.13)), b.add(n.scale(0.13)), tip, tip, RUBIS, 1, 0xFFF0E0, 1);
                    }
                }
            }
            // (the world's axes, the arrow at the middle: the eye is where the camera is from it)
            Vec3 eye = Minecraft.getInstance().getEntityRenderDispatcher().camera.getPosition().subtract(x.getPosition(partial)).subtract(0, 0.3, 0);
            org.joml.Matrix4f m4 = new org.joml.Matrix4f(ps.last().pose()).translate((float) eye.x, (float) eye.y, (float) eye.z);
            g.finir(buffers, m4, eye, t + x.getId() * 3);
            ps.popPose();
        }
    }
}
