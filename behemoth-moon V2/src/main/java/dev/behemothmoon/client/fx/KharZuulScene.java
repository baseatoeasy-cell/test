package dev.behemothmoon.client.fx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.ScreenShake;
import dev.behemothmoon.kharzuul.KharZuul;
import dev.behemothmoon.kharzuul.Ombre;
import dev.behemothmoon.kharzuul.Sorts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The fight as it is seen: the sky that answers him, the light of the world that goes down, his aura, the hole above him, what his
 * blows leave. One shader for all of it (khar_feu), one buffer, one call; colours cover what is behind them, so that fire stays fire in
 * the middle of the day.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class KharZuulScene {

    private static final int FLAMME = 0, LUEUR = 1, MARQUE = 2, MUR = 3, ECLAIR = 4, FISSURES = 5, TRAINEE = 6, FUMEE = 7, TROU = 8, BRULE = 9, BRAISE = 10, NOIRE = 11, ROCHE = 12, RAYON = 13, ANNEAU = 14, RIDE = 15, BANDE = 16, BOUFFEE = 17;
    private static final double LOIN = 176;

    private static ShaderInstance feu, ciel;
    private static final List<Sorts> SORTS = new ArrayList<>();
    private static final List<KharZuul> ROIS = new ArrayList<>();
    private static final List<Ombre> OMBRES = new ArrayList<>();
    /** The wyverns of ash. */
    private static final List<fr.behemoon.syrkha.Syrkha> AILES = new ArrayList<>();
    private static float force, forceO, rage, rageO, oeil, oeilO, eclair, eclairO;
    private static Vec3 foudre = new Vec3(0, 1, 0), trou = new Vec3(0, 1, 0);
    private static int quads;

    private KharZuulScene() {
    }

    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Naissance {
        @SubscribeEvent
        public static void shaders(RegisterShadersEvent e) {
            un(e, "khar_feu", DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, s -> feu = s);
            un(e, "khar_ciel", DefaultVertexFormat.POSITION, s -> ciel = s);
            un(e, "khar_aura", DefaultVertexFormat.POSITION, s -> KharZuulAura.aura = s);
            un(e, "khar_masque", DefaultVertexFormat.POSITION, s -> KharZuulAura.masque = s);
        }

        /** One that fails does not take the others with it. */
        static void un(RegisterShadersEvent e, String nom, VertexFormat format, java.util.function.Consumer<ShaderInstance> quoi) {
            try {
                e.registerShader(new ShaderInstance(e.getResourceProvider(), BehemothMoon.id(nom), format), quoi);
            } catch (java.io.IOException | RuntimeException x) {
                BehemothMoon.LOGGER.error("[Behemoon] Khar'Zuul's light {} could not be loaded", nom, x);
            }
        }
    }

    /** For the pictures: how strong the sky is, how many quads the last image took. */
    public static String etat() {
        return String.format(java.util.Locale.ROOT, "ciel %.2f rage %.2f oeil %.2f sorts %d quads %d", force, rage, oeil, SORTS.size(), quads);
    }

    /** How hard the one who is here fights (0: the true one). */
    public static int durete() {
        int d = 0;
        for (KharZuul k : ROIS) {
            d = Math.max(d, k.durete().ordinal());
        }
        return d;
    }

    public static float force() {
        return force;
    }

    // ------------------------------------------------------------------ what the server says, and time

    public static void recevoir(Sorts m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (m.genre() == Sorts.FIN) {
            SORTS.removeIf(s -> s.genre() == Sorts.TRAIT && (int) s.v(4) == (int) m.v(0));
            return;
        }
        if (m.genre() == Sorts.NIVEAU) {
            KharZuulTeinte.lieu = (int) m.v(0);
            return;
        }
        if (m.genre() == Sorts.LIENS) {
            SORTS.removeIf(s -> s.genre() == Sorts.LIENS);
        }
        if (SORTS.size() > 320) {
            SORTS.remove(0);
        }
        SORTS.add(m);
        Vec3 o = mc.gameRenderer.getMainCamera().getPosition(), d = m.lieu().subtract(o);
        if (m.genre() == Sorts.ECLAIR || m.genre() == Sorts.ECLAT) {
            eclair = Math.max(eclair, m.genre() == Sorts.ECLAT ? 1.0F : 0.85F);
            foudre = d.add(0, 30, 0).normalize();
        }
        double l = d.length();
        float s = m.genre() == Sorts.IMPACT ? 0.55F * m.v(0) : m.genre() == Sorts.ECLAT ? 0.9F * m.v(0) : m.genre() == Sorts.ECLAIR ? 0.35F : 0;
        s *= (float) Mth.clamp(1.25 - l / 46, 0, 1);
        if (s > 0.12F) {
            ScreenShake.start(Math.min(2.2F, s), m.genre() == Sorts.ECLAT ? 22 : 9);
        }
    }

    @SubscribeEvent
    public static void sortie(ClientPlayerNetworkEvent.LoggingOut e) {
        SORTS.clear();
        ROIS.clear();
        OMBRES.clear();
        AILES.clear();
        KharZuulTeinte.oublier();
        force = forceO = rage = oeil = eclair = 0;
        if (cielDe != null) {
            ecrireNuages(cielDe, nuagesAvant);
            cielDe = null;
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.isPaused()) {
            return;
        }
        forceO = force;
        rageO = rage;
        oeilO = oeil;
        eclairO = eclair;
        ROIS.clear();
        OMBRES.clear();
        AILES.clear();
        if (mc.level == null) {
            SORTS.clear();
            force = 0;
            return;
        }
        Vec3 o = mc.gameRenderer.getMainCamera().getPosition();
        KharZuul roi = null;
        for (Entity x : mc.level.entitiesForRendering()) {
            if (x instanceof KharZuul k && k.distanceToSqr(o) < LOIN * LOIN) {
                ROIS.add(k);
                roi = roi == null || k.distanceToSqr(o) < roi.distanceToSqr(o) ? k : roi;
            } else if (x instanceof Ombre z && z.isAlive()) {
                OMBRES.add(z);
            } else if (x instanceof fr.behemoon.syrkha.Syrkha z && z.ash() && z.isAlive()) {
                AILES.add(z);
            }
        }
        long t = mc.level.getGameTime();
        SORTS.removeIf(s -> t - s.debut() > vie(s) || t < s.debut() - 100);
        float vf = 0, vr = 0, vo = 0;
        if (roi != null && roi.position().distanceToSqr(o) < 110 * 110) {
            String c = roi.clip().startsWith(KharZuul.PRE) ? roi.clip().substring(KharZuul.PRE.length()) : "";
            int m = roi.musique();
            if (m >= 1 && m <= 6) {
                vf = 1;
                vr = new float[]{0.10F, 0.38F, 0.66F, 0.62F, 0.82F, 1.0F}[m - 1];
                // (the day dies little by little: some of it is left while he is only the King)
                vf = new float[]{0.70F, 0.86F, 1.0F, 1.0F, 1.0F, 1.0F}[m - 1];
            } else if (m == 8) {
                vf = 1;
                vr = c.equals("chute") && depuis(roi, 0) < 6 ? 0.15F : 0.95F;
            } else if (roi.adieu()) {
                vf = roi.adieuDepuis(0) < KharZuul.FERME + 0.5 ? 0.95F : 0;
                vr = roi.adieuDepuis(0) > KharZuul.SORT - 1 && roi.adieuDepuis(0) < KharZuul.SORT + 2.5 ? 1 : 0.35F;
            } else if (c.startsWith("trone_leve")) {
                vf = 1;
            } else if (c.startsWith("trone_menace")) {
                vf = 0.72F;
            } else if (roi.auraVue() > 0.2F) {
                vf = 1;
                vr = roi.variant() == 2 ? 0.8F : 0.4F;
            }
            if (roi.trouVue() > 0.4F && !roi.adieu()) {
                vo = Mth.clamp(roi.trouVue() / 4.0F, 0, 1);
                trou = roi.trouLieu(1).subtract(o).normalize();
            }
            if (m == 8) {
                KharZuulTransformation.tick(roi);
            }
        }
        if (mc.level.dimension() == dev.behemothmoon.kharzuul.Revanche.MONDE) {
            // (in the memory of the stone the sky has never been anything else)
            vf = Math.max(vf, 0.80F);
            vr = Math.max(vr, 0.22F);
            force = Math.max(force, 0.80F);
        } else {
            KharZuulTeinte.lieu = 0;
        }
        KharZuulTeinte.tick();
        force += Mth.clamp(vf - force, -0.022F, 0.040F);
        rage += Mth.clamp(vr - rage, -0.02F, 0.03F);
        oeil += (vo - oeil) * 0.05F;
        eclair *= 0.74F;
        nuages(mc.level.effects());
    }

    /** The world inside his statue: no sun, no cloud, his red all around. */
    public static final class Memoire extends net.minecraft.client.renderer.DimensionSpecialEffects {
        public Memoire() {
            super(Float.NaN, false, SkyType.NONE, false, false);
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 c, float l) {
            return c;
        }

        @Override
        public boolean isFoggyAt(int x, int z) {
            return false;
        }
    }

    private static java.lang.reflect.Field hauteurNuages;
    private static net.minecraft.client.renderer.DimensionSpecialEffects cielDe;
    private static float nuagesAvant;

    /** The white clouds of the day have nothing to do in this sky: they rise and are gone, and come back with the light. */
    private static void nuages(net.minecraft.client.renderer.DimensionSpecialEffects ciel) {
        float force = Math.max(KharZuulScene.force, VeshCiel.force()); // (nor in the night of Vesh)
        if (cielDe != null && (cielDe != ciel || force < 0.01F)) {
            ecrireNuages(cielDe, nuagesAvant);
            cielDe = null;
        }
        if (force < 0.01F) {
            return;
        }
        if (cielDe == null) {
            nuagesAvant = ciel.getCloudHeight();
            if (Float.isNaN(nuagesAvant)) {
                return;
            }
            cielDe = ciel;
        }
        ecrireNuages(ciel, force > 0.55F ? Float.NaN : nuagesAvant + 420 * force * force);
    }

    private static void ecrireNuages(net.minecraft.client.renderer.DimensionSpecialEffects ciel, float h) {
        try {
            if (hauteurNuages == null) {
                for (java.lang.reflect.Field f : net.minecraft.client.renderer.DimensionSpecialEffects.class.getDeclaredFields()) {
                    if (f.getType() == float.class && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                        f.setAccessible(true);
                        hauteurNuages = f;
                        break;
                    }
                }
            }
            if (hauteurNuages != null) {
                hauteurNuages.setFloat(ciel, h);
            }
        } catch (ReflectiveOperationException | RuntimeException x) {
            cielDe = null; // (they stay: nothing else depends on it)
        }
    }

    static void tonnerre(float f, Vec3 d) {
        eclair = Math.max(eclair, f);
        foudre = d;
    }

    /** The doors his arms are going through on this image. */
    public static List<Sorts> passages(KharZuul k) {
        List<Sorts> l = null;
        long t = k.level().getGameTime();
        for (Sorts s : SORTS) {
            if (s.genre() == Sorts.PASSAGE && (int) s.v(4) == k.getId() && t >= s.debut() && t - s.debut() <= s.v(3)) {
                l = l == null ? new ArrayList<>() : l;
                l.add(s);
            }
        }
        return l == null ? List.of() : l;
    }

    private static int vie(Sorts s) {
        return switch (s.genre()) {
            case Sorts.MARQUE -> (int) s.v(1);
            case Sorts.ONDE, Sorts.RAZ -> (int) (20 * s.v(1) / Math.max(1, s.v(0))) + 2;
            case Sorts.VEINE -> (int) (s.v(4) + s.v(5));
            case Sorts.TRAIT -> (int) s.v(3);
            case Sorts.METEORE -> (int) s.v(1);
            case Sorts.ECLAIR -> 34;
            case Sorts.IMPACT -> 52;
            case Sorts.EFFONDREMENT -> (int) (s.v(1) + s.v(2));
            case Sorts.COLONNE -> (int) (s.v(2) + s.v(3));
            case Sorts.CLAQUE -> 18;
            case Sorts.LAME -> (int) (s.v(3) + s.v(4));
            case Sorts.PORTE -> (int) s.v(4);
            case Sorts.PASSAGE -> (int) s.v(3);
            case Sorts.LIENS -> 14;
            case Sorts.COUPE -> 7;
            default -> 44;
        };
    }

    static float depuis(KharZuul k, float partial) {
        return (k.level().getGameTime() - k.clipStart() + partial) / 20.0F * k.clipRate();
    }

    static float alea(int i, int graine) {
        return KharZuulFx.alea(i, graine);
    }

    static float doux(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    // ------------------------------------------------------------------ the sky, the light

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void rendu(RenderLevelStageEvent e) {
        if (SousPack.actif()) {
            if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
                dessus(e);
            }
        } else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            ciel(e);
        } else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            feux(e);
        }
    }

    /** Under a shader pack: everything at once, over its finished picture. The light first, then the skies, then what burns. */
    private static void dessus(RenderLevelStageEvent e) {
        float p = e.getPartialTick(), f = Mth.lerp(p, forceO, force);
        if (Minecraft.getInstance().level == null) {
            return;
        }
        SousPack.placer(e);
        try {
            if ((f >= 0.004F || VeshCiel.force() >= 0.004F) && SousPack.ouvrir()) {
                try {
                    VeshCiel.eclairer(p);
                    VeshCiel.ciel(e);
                    eclairer(f, p);
                    ciel(e);
                } finally {
                    SousPack.fermer();
                }
            }
            VeshCiel.eau(e);
            feux(e);
            if (KharZuulFilmEssai.OUI) {
                peindre(e.getCamera(), 1, new Matrix4f(e.getPoseStack().last().pose()), g -> {
                    for (int i = 0; i < 4; i++) {
                        double l = 6 << i;
                        g.panneau(g.oeil.add(g.devant.scale(l)).add(g.droite.scale((i - 1.5) * 0.22 * l)).add(g.haut.scale(0.3 * l)), 0.08 * l, 0.08 * l, 1, 1, 1, 0, 1, LUEUR, 0, 0.9F);
                    }
                });
            }
        } finally {
            SousPack.deplacer();
        }
    }

    private static final class KharZuulFilmEssai {
        static final boolean OUI = Boolean.getBoolean("behemothmoon.skyshots.film.essai");
    }

    /** What {@link #penombre} does to the plain game, on a picture that has its own suns and shadows. */
    private static void eclairer(float f, float p) {
        float n = KharZuulTeinte.de(p), dur = Mth.clamp(n, 0, 1), nuit = Mth.clamp(n - 1, 0, 1), ec = Mth.lerp(p, eclairO, eclair);
        Vector3f sombre = new Vector3f(1.35F, 0.42F, 0.46F).lerp(new Vector3f(1.40F, 0.30F, 0.36F), dur).lerp(new Vector3f(0.85F, 0.34F, 1.45F), nuit);
        Vector3f clair = new Vector3f(1.30F, 0.80F, 0.66F).lerp(new Vector3f(1.42F, 0.68F, 0.54F), dur).lerp(new Vector3f(1.05F, 0.70F, 1.42F), nuit);
        SousPack.eclairer(doux(f), sombre, clair, Mth.lerp(Mth.lerp(p, rageO, rage), 0.62F, 0.44F) * (1 + 1.1F * ec), 0.62F);
    }

    private static float temps(float partial) {
        var l = Minecraft.getInstance().level;
        return l == null ? 0 : ((l.getGameTime() % 48000L) + partial) / 20.0F;
    }

    private static void ciel(RenderLevelStageEvent e) {
        float p = e.getPartialTick(), f = Mth.lerp(p, forceO, force);
        if (ciel == null || f < 0.004F || e.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(() -> ciel);
        SousPack.profondeur(ciel, e.getProjectionMatrix());
        ciel.safeGetUniform("Temps").set(temps(p));
        ciel.safeGetUniform("Teinte").set(KharZuulTeinte.de(p));
        ciel.safeGetUniform("Force").set(doux(f));
        ciel.safeGetUniform("Rage").set(Mth.lerp(p, rageO, rage));
        ciel.safeGetUniform("Trou").set((float) trou.x, (float) trou.y, (float) trou.z);
        ciel.safeGetUniform("Oeil").set(Mth.lerp(p, oeilO, oeil));
        ciel.safeGetUniform("Eclair").set(Mth.lerp(p, eclairO, eclair));
        ciel.safeGetUniform("Foudre").set((float) foudre.x, (float) foudre.y, (float) foudre.z);
        PoseStack s = RenderSystem.getModelViewStack();
        s.pushPose();
        s.mulPoseMatrix(e.getPoseStack().last().pose());
        RenderSystem.applyModelViewMatrix();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        float r = 60;
        for (int a = 0; a < 3; a++) {
            for (int g = -1; g <= 1; g += 2) {
                for (int c = 0; c < 4; c++) {
                    float u = c == 1 || c == 2 ? r : -r, v = c >= 2 ? r : -r, w = g * r;
                    b.vertex(a == 0 ? w : a == 1 ? u : v, a == 0 ? u : a == 1 ? w : u, a == 0 ? v : a == 1 ? v : w).endVertex();
                }
            }
        }
        BufferUploader.drawWithShader(b.end());
        s.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.defaultBlendFunc();
        if (!SousPack.peint()) {
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
        }
    }

    private static float brule;
    private static long bruleA;

    /** Burning in the middle of all this must not hide what one has to see: his own fire, low along the bottom of the screen, higher in the corners. */
    @SubscribeEvent
    public static void flammes(net.minecraftforge.client.event.RenderBlockScreenEffectEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (force < 0.5F || feu == null || mc.level == null || e.getOverlayType() != net.minecraftforge.client.event.RenderBlockScreenEffectEvent.OverlayType.FIRE) {
            return;
        }
        e.setCanceled(true);
        long ms = net.minecraft.Util.getMillis(), ecart = ms - bruleA;
        bruleA = ms;
        brule = ecart > 400 ? 0 : Math.min(1, brule + ecart / 350.0F);
        // (ten blocks away, as wide as the view is there)
        double z = 10, l = z / RenderSystem.getProjectionMatrix().m00(), h = z / RenderSystem.getProjectionMatrix().m11();
        float t = ((mc.level.getGameTime() % 4800L) + mc.getFrameTime()) / 20.0F;
        RenderSystem.depthMask(false);
        RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_ALWAYS);
        peindre(mc.gameRenderer.getMainCamera(), t, new Matrix4f(RenderSystem.getModelViewMatrix()).mul(e.getPoseStack().last().pose()), g -> {
            int k = 16;
            for (int i = 0; i < k; i++) {
                double a = 2.0 * i / k - 1, b = 2.0 * (i + 1) / k - 1;
                double ha = h * (0.14 + 0.44 * a * a) * brule, hb = h * (0.14 + 0.44 * b * b) * brule;
                g.quad(g.oeil.add(a * l, -1.02 * h, -z), g.oeil.add(b * l, -1.02 * h, -z), g.oeil.add(b * l, hb - 1.02 * h, -z), g.oeil.add(a * l, ha - 1.02 * h, -z), (float) (a * l), 0, (float) (b * l), 1, 1, 1, 1, 0.92F, MUR, 5, 14);
            }
        });
        RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
        RenderSystem.depthMask(true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void brume(ViewportEvent.ComputeFogColor e) {
        float f = doux(Mth.lerp((float) e.getPartialTick(), forceO, force)) * 0.94F;
        if (f > 0.004F && e.getCamera().getFluidInCamera() == FogType.NONE) {
            float l = 0.25F * eclair;
            float[] c = KharZuulTeinte.rgb(Mth.lerp(rage, 0.33F, 0.50F) + l, Mth.lerp(rage, 0.047F, 0.070F) + 0.5F * l, Mth.lerp(rage, 0.026F, 0.022F) + 0.4F * l);
            e.setRed(Mth.lerp(f, e.getRed(), c[0]));
            e.setGreen(Mth.lerp(f, e.getGreen(), c[1]));
            e.setBlue(Mth.lerp(f, e.getBlue(), c[2]));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void voile(ViewportEvent.RenderFog e) {
        float f = doux(force);
        if (f < 0.05F || e.getType() != FogType.NONE || e.getMode() != FogRenderer.FogMode.FOG_TERRAIN) {
            return;
        }
        float loin = Mth.lerp(0.8F * f, e.getFarPlaneDistance(), Math.min(e.getFarPlaneDistance(), 170));
        e.setNearPlaneDistance(Mth.lerp(0.8F * f, e.getNearPlaneDistance(), Math.min(e.getNearPlaneDistance(), loin * 0.30F)));
        e.setFarPlaneDistance(loin);
        e.setCanceled(true);
    }

    /** The light of the world goes down, and to red: less at night, when there is not much left to take. */
    private static void penombre(RenderLevelStageEvent e, float f) {
        var l = Minecraft.getInstance().level;
        if (l == null || f < 0.01F) {
            return;
        }
        float jour = Mth.clamp((l.getSkyDarken(e.getPartialTick()) - 0.2F) / 0.8F, 0, 1), k = doux(f) * (0.25F + 0.75F * jour), ec = Mth.lerp(e.getPartialTick(), eclairO, eclair) * 0.5F;
        // (hard: redder still; the nightmare: a violet night)
        float n = KharZuulTeinte.de(e.getPartialTick()), dur = Mth.clamp(n, 0, 1), nuit = Mth.clamp(n - 1, 0, 1);
        float r = 1 - k * (0.17F + 0.05F * rage + 0.07F * nuit) * (1 - ec), g = 1 - k * (0.37F + 0.06F * rage + 0.07F * dur + 0.04F * nuit) * (1 - ec), b = 1 - k * (0.40F + 0.06F * rage + 0.04F * dur - 0.28F * nuit) * (1 - ec);
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO, GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        PoseStack s = RenderSystem.getModelViewStack();
        s.pushPose();
        s.setIdentity();
        RenderSystem.applyModelViewMatrix();
        BufferBuilder t = Tesselator.getInstance().getBuilder();
        t.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int c = 0; c < 4; c++) {
            t.vertex(c == 1 || c == 2 ? 4 : -4, c >= 2 ? 4 : -4, -0.4).color(r, g, b, 1.0F).endVertex();
        }
        BufferUploader.drawWithShader(t.end());
        s.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableDepthTest();
    }

    // ------------------------------------------------------------------ the brush

    static final class Pinceau {
        final BufferBuilder b;
        final Matrix4f m;
        /** Where the eye is, in the world; everything given in the world. */
        final Vec3 oeil;
        final Vec3 droite, haut, devant;
        final float t;
        int n;

        Pinceau(BufferBuilder b, Matrix4f m, net.minecraft.client.Camera cam, float t) {
            this.b = b;
            this.m = m;
            this.t = t;
            oeil = cam.getPosition();
            Vector3f d = new Vector3f(1, 0, 0).rotate(cam.rotation()), h = new Vector3f(0, 1, 0).rotate(cam.rotation());
            droite = new Vec3(d.x, d.y, d.z);
            haut = new Vec3(h.x, h.y, h.z);
            devant = new Vec3(cam.getLookVector().x, cam.getLookVector().y, cam.getLookVector().z);
        }

        private static int c(float v) {
            return (int) (255 * Mth.clamp(v, 0, 1));
        }

        private void s(Vec3 p, float u, float v, int r, int g, int bl, int a, int l0, int l1) {
            b.vertex(m, (float) (p.x - oeil.x), (float) (p.y - oeil.y), (float) (p.z - oeil.z)).color(r, g, bl, a).uv(u, v).uv2(l0, l1).endVertex();
        }

        void quad(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, float u0, float v0, float u1, float v1, float r, float g, float bl, float a, int genre, int graine, float param) {
            if (a <= 0.004F) {
                return;
            }
            int l0 = genre | (graine & 1023) << 5, l1 = (int) Math.min(32700, param * 64), cr = c(r), cg = c(g), cb = c(bl), ca = c(a);
            s(p0, u0, v0, cr, cg, cb, ca, l0, l1);
            s(p1, u1, v0, cr, cg, cb, ca, l0, l1);
            s(p2, u1, v1, cr, cg, cb, ca, l0, l1);
            s(p3, u0, v1, cr, cg, cb, ca, l0, l1);
            n++;
        }

        /** Facing the eye. */
        void panneau(Vec3 c, double w, double h, float uv, float r, float g, float bl, float a, int genre, int graine, float param) {
            Vec3 x = droite.scale(w), y = haut.scale(h);
            quad(c.subtract(x).subtract(y), c.add(x).subtract(y), c.add(x).add(y), c.subtract(x).add(y), -uv, -uv, uv, uv, r, g, bl, a, genre, graine, param);
        }

        void lueur(Vec3 c, double rayon, float r, float g, float bl, float a, float couvre) {
            // (from inside a light one would see nothing else)
            a *= (float) Mth.clamp((c.distanceTo(oeil) / Math.max(0.1, rayon) - 0.45) / 1.1, 0.10, 1);
            panneau(c, rayon, rayon, 1, r, g, bl, a, LUEUR, 0, couvre);
        }

        /** A tongue of fire standing at a point. */
        void flamme(Vec3 pied, double w, double h, float a, int genre, int graine) {
            if (h < 0.05 || a < 0.01F) {
                return;
            }
            Vec3 v = pied.subtract(oeil), x = new Vec3(-v.z, 0, v.x);
            // (at one's own feet the fire stays low: it burns there, it does not blind)
            double pres = Mth.clamp((x.length() - 1.2) / 4.0, 0.14, 1);
            h *= pres;
            w *= 0.5 + 0.5 * pres;
            x = x.lengthSqr() < 1.0E-6 ? droite : x.normalize();
            Vec3 y = new Vec3(0, 1, 0).scale(0.8).add(haut.scale(0.2)).normalize().scale(h);
            x = x.scale(w);
            quad(pied.subtract(x), pied.add(x), pied.add(x).add(y), pied.subtract(x).add(y), -1, 0, 1, 1, 1, 1, 1, a, genre, graine, (float) Mth.clamp(h * 6.5, 9, 26));
        }

        /** Lying on the ground: on each block of it when it is not flat. */
        void sol(Vec3 c, double rayon, float r, float g, float bl, float a, int genre, int graine, float param) {
            if (a <= 0.004F || rayon < 0.05) {
                return;
            }
            double y = c.y + 0.05 + 0.004 * (n % 8);
            float[] h = rayon > 9 ? null : Relief.de(c, rayon);
            if (h != null) {
                int k = Relief.taille(rayon), x0 = Mth.floor(c.x) - k, z0 = Mth.floor(c.z) - k, l = 2 * k + 1;
                for (int i = 0; i < l; i++) {
                    for (int j = 0; j < l; j++) {
                        double xa = Math.max(x0 + i, c.x - rayon), xb = Math.min(x0 + i + 1, c.x + rayon), za = Math.max(z0 + j, c.z - rayon), zb = Math.min(z0 + j + 1, c.z + rayon);
                        float e = h[i * l + j];
                        if (xb > xa && zb > za && !Float.isNaN(e)) {
                            double q = e + 0.05 + 0.004 * (graine % 8);
                            quad(new Vec3(xa, q, za), new Vec3(xb, q, za), new Vec3(xb, q, zb), new Vec3(xa, q, zb), (float) ((xa - c.x) / rayon), (float) ((za - c.z) / rayon), (float) ((xb - c.x) / rayon), (float) ((zb - c.z) / rayon), r, g, bl, a, genre, graine, param);
                        }
                    }
                }
                return;
            }
            quad(new Vec3(c.x - rayon, y, c.z - rayon), new Vec3(c.x + rayon, y, c.z - rayon), new Vec3(c.x + rayon, y, c.z + rayon), new Vec3(c.x - rayon, y, c.z + rayon), -1, -1, 1, 1, r, g, bl, a, genre, graine, param);
        }

        /** Between two points, its width always shown to the eye. */
        void ruban(Vec3 p, Vec3 q, double wp, double wq, float v0, float v1, float r, float g, float bl, float a, int genre, int graine, float param) {
            Vec3 l = q.subtract(p).cross(oeil.subtract(p.add(q).scale(0.5)));
            if (l.lengthSqr() < 1.0E-8) {
                return;
            }
            l = l.normalize();
            Vec3 x = l.scale(wp), y = l.scale(wq);
            quad(p.subtract(x), p.add(x), q.add(y), q.subtract(y), -1, v0, 1, v1, r, g, bl, a, genre, graine, param);
        }

        /** A ring of fire standing on the ground. */
        void muraille(Vec3 c, double rayon, double h, float a, int graine) {
            if (rayon < 0.2 || a < 0.01F) {
                return;
            }
            int k = (int) Mth.clamp(rayon * 1.5, 10, 72);
            float u = 0, du = (float) (2 * Math.PI * rayon / k);
            for (int i = 0; i < k; i++) {
                double x = 2 * Math.PI * i / k, y = 2 * Math.PI * (i + 1) / k;
                Vec3 p = c.add(Math.cos(x) * rayon, 0.02, Math.sin(x) * rayon), q = c.add(Math.cos(y) * rayon, 0.02, Math.sin(y) * rayon);
                quad(p, q, q.add(0, h, 0), p.add(0, h, 0), u, 0, u + du, 1, 1, 1, 1, a, MUR, graine, (float) Mth.clamp(h * 6.5, 7, 26));
                u += du;
            }
        }

        private static final float[][] FACES = {{0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};

        /** A stone, hot at heart. */
        void roche(Vec3 c, double taille, float tour, float a, float chaud, int graine) {
            Matrix3f r = new Matrix3f().rotateXYZ(1.7F * tour + graine, 2.3F * tour + 2 * graine, 1.1F * tour);
            float s = (float) (taille / 2);
            for (float[] f : FACES) {
                Vector3f nn = r.transform(new Vector3f(f[0], f[1], f[2])), u = r.transform(new Vector3f(f[1], f[2], f[0])), v = r.transform(new Vector3f(f[2], f[0], f[1]));
                Vec3 o = c.add(nn.x * s, nn.y * s, nn.z * s), x = new Vec3(u.x, u.y, u.z).scale(s), y = new Vec3(v.x, v.y, v.z).scale(s);
                if (nn.x * (o.x - oeil.x) + nn.y * (o.y - oeil.y) + nn.z * (o.z - oeil.z) > 0) {
                    continue; // (turned away)
                }
                float l = 0.75F + 0.25F * nn.y;
                quad(o.subtract(x).subtract(y), o.add(x).subtract(y), o.add(x).add(y), o.subtract(x).add(y), 0, 0, 1, 1, l, l, l, chaud, ROCHE, graine, (float) Mth.clamp(taille * 7, 4, 14));
            }
        }

        /** Something that burns as it falls: its trail, its light, its stone. */
        void meteore(Vec3 tete, Vec3 vitesse, double taille, double queue, float a, int graine, boolean pierre) {
            Vec3 d = vitesse.normalize();
            ruban(tete.subtract(d.scale(queue)), tete.add(d.scale(taille * 0.55)), taille * 0.95, taille * 1.05, 0, 1, 1, 1, 1, a, TRAINEE, graine, (float) Mth.clamp(queue * 2.5, 12, 40));
            lueur(tete, taille * 2.6, 1.0F, 0.34F, 0.08F, 0.55F * a, 0.30F);
            if (pierre) {
                roche(tete, taille, t * 1.6F, a, 1.0F, graine);
            }
        }

        /** A red thread that hangs and shivers between two points. */
        void fil(Vec3 p, Vec3 q, double w, int graine) {
            Vec3 av = p, d = q.subtract(p), x = d.cross(new Vec3(0, 1, 0)).normalize();
            double pend = Math.min(2.2, d.length() * 0.10);
            for (int i = 1; i <= 9; i++) {
                float u = i / 9.0F, k = Mth.sin(Mth.PI * u);
                Vec3 z = p.add(d.scale(u)).add(0, -pend * k, 0).add(x.scale(0.28 * k * Mth.sin(t * 5 + u * 9 + graine)));
                ruban(av, z, w * 2.4, w * 2.4, 0, 1, 0.90F, 0.05F, 0.03F, 0.80F, ECLAIR, graine, 1);
                av = z;
            }
        }

        /** A bolt from one point to another, broken in the same way for a few images. */
        void foudre(Vec3 p, Vec3 q, double w, double casse, int parts, float r, float g, float bl, float a, int graine) {
            Vec3 d = q.subtract(p), x = d.cross(new Vec3(0.31, 0.2, 0.93)).normalize(), y = d.cross(x).normalize(), av = p;
            for (int i = 1; i <= parts; i++) {
                float u = i / (float) parts, k = i == parts ? 0 : 1;
                Vec3 z = p.add(d.scale(u)).add(x.scale(k * casse * (alea(graine * 31 + i, 71) - 0.5) * 2)).add(y.scale(k * casse * (alea(graine * 31 + i, 72) - 0.5) * 2));
                Vec3 over = z.subtract(av).normalize().scale(w * 0.25);
                ruban(av.subtract(over), z.add(over), w, w, 0, 1, r, g, bl, a, ECLAIR, graine, 0);
                if (casse > 1.2 && i > 2 && i < parts - 1 && alea(graine * 17 + i, 73) < 0.32F) {
                    Vec3 b2 = z.add(x.scale((alea(graine + i, 74) - 0.5) * 9)).add(y.scale((alea(graine + i, 75) - 0.5) * 9)).add(d.scale(0.16));
                    foudre(z, b2, w * 0.5, casse * 0.45, 4, r, g, bl, a * 0.8F, graine * 7 + i);
                }
                av = z;
            }
        }
    }

    /** The heights of the ground round a mark, read once and kept for a while; null where it is flat. */
    private static final class Relief {
        private record Morceau(long lu, float[] h) {
        }

        private static final java.util.Map<Long, Morceau> LUS = new java.util.HashMap<>();

        static int taille(double rayon) {
            return Mth.ceil(rayon);
        }

        static float[] de(Vec3 c, double rayon) {
            var l = Minecraft.getInstance().level;
            if (l == null) {
                return null;
            }
            int k = taille(rayon), cx = Mth.floor(c.x), cz = Mth.floor(c.z), cy = Mth.floor(c.y + 0.01);
            long cle = net.minecraft.core.BlockPos.asLong(cx, cy, cz) * 31 + k, t = l.getGameTime();
            Morceau m = LUS.get(cle);
            if (m == null || t - m.lu > 30 || t < m.lu) {
                if (LUS.size() > 700) {
                    LUS.clear();
                }
                float[] h = new float[(2 * k + 1) * (2 * k + 1)];
                boolean plat = true;
                var p = new net.minecraft.core.BlockPos.MutableBlockPos();
                for (int i = -k; i <= k; i++) {
                    for (int j = -k; j <= k; j++) {
                        float e = Float.NaN;
                        for (int y = cy + 2; y >= cy - 4; y--) {
                            p.set(cx + i, y, cz + j);
                            var f = l.getBlockState(p).getCollisionShape(l, p);
                            if (!f.isEmpty()) {
                                e = y == cy + 2 ? Float.NaN : (float) (y + f.max(net.minecraft.core.Direction.Axis.Y));
                                break;
                            }
                        }
                        h[(i + k) * (2 * k + 1) + j + k] = e;
                        plat &= !Float.isNaN(e) && Math.abs(e - c.y) < 0.02;
                    }
                }
                m = new Morceau(t, plat ? null : h);
                LUS.put(cle, m);
            }
            return m.h;
        }
    }

    // ------------------------------------------------------------------ the frame

    private static void feux(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        float p = e.getPartialTick(), f = Mth.lerp(p, forceO, force);
        quads = 0;
        if (mc.level == null || feu == null || f < 0.004F && !VeshCiel.peint() && ROIS.isEmpty() && OMBRES.isEmpty() && AILES.isEmpty() && SORTS.isEmpty()) {
            return;
        }
        RenderSystem.depthMask(false);
        if (!SousPack.actif()) {
            VeshCiel.exposer(p);
            penombre(e, f);
        }
        // (four minutes, then again: everything in the shader comes back to the same place by then)
        float t = ((mc.level.getGameTime() % 4800L) + p) / 20.0F;
        long now = mc.level.getGameTime();
        Vec3 oeil = e.getCamera().getPosition();
        Matrix4f vue = new Matrix4f(e.getPoseStack().last().pose());
        // those who burn, and their shapes on this image
        List<KharZuulAura.Feu> l = new ArrayList<>();
        for (KharZuul k : ROIS) {
            if (!k.isRemoved() && !k.isInvisible() && k.deathTime == 0) {
                float s = k.variant() == 2 ? 1.92F : 1.0F;
                l.add(new KharZuulAura.Feu(k, pied(k, p).add(0, 4.4 * s, 0), s, k.auraVue(), k.variant() == 2 ? 0.16F : 0.30F, true));
            }
        }
        for (Ombre o : OMBRES) {
            if (!o.isRemoved()) {
                boolean grand = o.reflet();
                float s = grand ? 1.9F : 0.52F;
                l.add(new KharZuulAura.Feu(o, o.getPosition(p).add(0, 4.4 * s, 0), s, grand ? 0.85F : 0.75F, 0.30F, false));
            }
        }
        l = KharZuulAura.formes(l);
        List<net.minecraft.core.BlockPos> foyers = mc.level.dimension() == dev.behemothmoon.kharzuul.Revanche.MONDE ? dev.behemothmoon.kharzuul.Revanche.foyers(oeil.x) : List.of();
        // behind him and under him, then his fire, then what he throws
        peindre(e.getCamera(), t, vue, g -> {
            for (KharZuul k : ROIS) {
                if (!k.isRemoved()) {
                    trou(g, k, p);
                }
            }
            for (net.minecraft.core.BlockPos q : foyers) {
                foyer(g, q);
            }
            for (Sorts s : SORTS) {
                if (sousPieds(s)) {
                    sort(g, s, now - s.debut() + p, p);
                }
            }
        });
        KharZuulAura.dessiner(l, vue, oeil, t);
        RenderSystem.depthMask(false);
        peindre(e.getCamera(), t, vue, g -> {
            for (KharZuul k : ROIS) {
                if (!k.isRemoved()) {
                    roi(g, k, p);
                }
            }
            for (Ombre o : OMBRES) {
                if (!o.isRemoved()) {
                    braises(g, o.getPosition(p), o.reflet() ? 1.9F : 0.52F, 0.8F, o.reflet() ? 14 : 5, o.getId());
                }
            }
            for (fr.behemoon.syrkha.Syrkha a : AILES) {
                if (!a.isRemoved()) {
                    souffle(g, a.breath(p), a.getId());
                }
            }
            for (Sorts s : SORTS) {
                if (!sousPieds(s)) {
                    sort(g, s, now - s.debut() + p, p);
                }
            }
        });
        VeshCiel.peindre(e.getCamera(), t, vue, p);
        RenderSystem.depthMask(true);
    }

    /** One buffer, one shader, one call. (The way the camera is turned is put in the model view matrix, once: what the game leaves there differs from a stage to another.) */
    static void peindre(net.minecraft.client.Camera oeil, float t, Matrix4f vue, java.util.function.Consumer<Pinceau> quoi) {
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP);
        Pinceau g = new Pinceau(b, new Matrix4f(), oeil, t);
        BufferBuilder.RenderedBuffer fini;
        try {
            quoi.accept(g);
        } finally {
            fini = b.endOrDiscardIfEmpty();
        }
        quads += g.n;
        if (fini == null) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.enableDepthTest();
        if (KharZuulFilmEssai.OUI) {
            RenderSystem.depthFunc(SousPack.essai == 2 ? org.lwjgl.opengl.GL11.GL_ALWAYS : org.lwjgl.opengl.GL11.GL_LEQUAL);
        }
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> feu);
        RenderSystem.setShaderTexture(0, KharZuulAura.bruit());
        feu.safeGetUniform("Temps").set(t);
        feu.safeGetUniform("Teinte").set(KharZuulTeinte.de(Minecraft.getInstance().getFrameTime()));
        PoseStack s = RenderSystem.getModelViewStack();
        s.pushPose();
        s.setIdentity();
        s.mulPoseMatrix(vue);
        RenderSystem.applyModelViewMatrix();
        BufferUploader.drawWithShader(fini);
        s.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    /** One of the twelve great fires, when it burns: the stones hold a small one, he makes it as high as three men. */
    private static void foyer(Pinceau g, net.minecraft.core.BlockPos q) {
        Vec3 c = Vec3.atBottomCenterOf(q);
        if (c.distanceToSqr(g.oeil) > 118 * 118) {
            return;
        }
        var s = Minecraft.getInstance().level.getBlockState(q);
        if (!s.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) || !s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)) {
            return;
        }
        int gr = (q.getX() * 7 + q.getZ() * 13) & 255;
        g.lueur(c.add(0, 2.2, 0), 6.2, 1.0F, 0.34F, 0.08F, 0.50F + 0.06F * Mth.sin(g.t * 7 + gr), 0.18F);
        for (int i = 0; i < 4; i++) {
            double an = 1.571 * i + 0.4, d = i == 0 ? 0 : 0.42, h = (i == 0 ? 5.6 : 3.2) + 0.7 * Mth.sin(g.t * (3.1F + i) + gr + i * 2);
            g.flamme(c.add(Math.cos(an) * d, 0.15, Math.sin(an) * d), i == 0 ? 1.25 : 0.85, h, 1, FLAMME, gr + i * 11);
        }
    }

    /** What lies on the ground is drawn first. */
    private static boolean sousPieds(Sorts s) {
        return s.genre() == Sorts.MARQUE || s.genre() == Sorts.LAME || s.genre() == Sorts.VEINE || s.genre() == Sorts.EFFONDREMENT;
    }

    // ------------------------------------------------------------------ him

    /** Embers that leave him and turn as they rise, all round him. (His fire: KharZuulAura.) */
    static void braises(Pinceau g, Vec3 o, float s, float f, int n, int graine) {
        for (int i = 0; i < n; i++) {
            float periode = 1.3F + 1.2F * alea(i + graine, 21), x = g.t / periode + alea(i + graine, 22), u = x % 1.0F;
            int tour = i + 61 * (int) x;
            float an = Mth.TWO_PI * alea(tour, 23) + 1.4F * u;
            double d = (1.8 + 1.6 * alea(tour, 24) + 0.8 * u) * s;
            Vec3 p = o.add(Math.cos(an) * d, (0.6 + 6.5 * alea(tour, 25) + 4.2 * u) * s, Math.sin(an) * d);
            double c = (0.07 + 0.08 * alea(tour, 26)) * Math.sqrt(s) * (1 - u * 0.7);
            g.ruban(p.subtract(0, c * 2.4, 0), p.add(0, c * 2.4, 0), c, c, -1, 1, 1.0F, u < 0.4F ? 0.62F : 0.26F, u < 0.4F ? 0.16F : 0.04F, Math.min(1, f) * Math.min(1, 6 * (1 - u)), BRAISE, 0, 0);
        }
    }

    /** Under his heart, wherever his gesture takes him (he leaps, he flies, he falls). */
    private static Vec3 pied(KharZuul k, float partial) {
        float c = depuis(k, partial), s = k.variant() == 2 ? 1.92F : 1.0F;
        Vec3 o = k.getPosition(partial), coeur = main(k, "@coeur", k.clipLoops() ? 0 : c, partial);
        double monte = coeur == null ? 0 : Math.max(0, coeur.y - o.y - 5.54 * s - 0.7);
        return coeur == null ? o : new Vec3(Mth.lerp(0.7, o.x, coeur.x), o.y + monte, Mth.lerp(0.7, o.z, coeur.z));
    }

    private static Vec3 main(KharZuul k, String piste, float c, float partial) {
        float[] m = k.species().fxAt(k.clip() + piste, c);
        return m == null ? null : k.fxWorld(m, Mth.rotLerp(partial, k.yBodyRotO, k.yBodyRot))[0].subtract(k.position()).add(k.getPosition(partial));
    }

    private static void trou(Pinceau g, KharZuul k, float partial) {
        float r = k.trouVue();
        if (r < 0.08F || k.deathTime > 0 || k.adieu()) {
            return;
        }
        Vec3 c = k.trouLieu(partial), d = c.subtract(g.oeil);
        double l = d.length();
        if (l < 2) {
            return;
        }
        Vec3 v = d.scale(1 / l), x = v.cross(new Vec3(0, 1, 0));
        x = x.lengthSqr() < 1.0E-5 ? g.droite : x.normalize();
        Vec3 y = x.cross(v).normalize();
        float e = 4.4F, bat = r * (1 + 0.015F * Mth.sin(g.t * 2.1F));
        x = x.scale(e * bat);
        y = y.scale(e * bat);
        float leve = (float) v.y;
        g.quad(c.subtract(x).subtract(y), c.add(x).subtract(y), c.add(x).add(y), c.subtract(x).add(y), -e, -e, e, e, leve * 0.5F + 0.5F, Math.min(1, 0.4F + 0.6F * rage), 0, Math.min(1, r / 1.5F), TROU, 0, 0);
    }

    private static void roi(Pinceau g, KharZuul k, float partial) {
        String clip = k.clip().startsWith(KharZuul.PRE) ? k.clip().substring(KharZuul.PRE.length()) : "";
        float c = depuis(k, partial), s = k.variant() == 2 ? 1.92F : 1.0F;
        Vec3 o = k.getPosition(partial);
        if (k.isInvisible() || k.deathTime > 0) {
            return;
        }
        if (clip.equals("chute") || clip.startsWith("renaissance")) {
            KharZuulTransformation.dessiner(g, k, clip, c, partial);
        }
        Vec3 pied = pied(k, partial);
        float a = k.auraVue();
        braises(g, pied, s, a, (int) (Math.min(1.3F, a) * 26), 0);
        switch (clip) {
            case "boules", "vol_jette", "eclairs", "vol_leve", "foudre", "meteorites" -> mains(g, k, clip, c, s, partial);
            case "vol_balaie", "rayon" -> rayon(g, k, clip, c, s, partial);
            case "appel" -> {
                // a double thread of fire climbs from each open palm into the hole
                float f = Mth.clamp((c - 0.6F) / 0.9F, 0, 1) * Mth.clamp((3.7F - c) / 0.5F, 0, 1);
                Vec3 trou = k.trouLieu(partial);
                for (String m : new String[]{"@main_g", "@main_d"}) {
                    Vec3 p = f < 0.02F ? null : main(k, m, c, partial);
                    for (int b = 0; b < 3 && p != null; b++) {
                        Vec3 av = null;
                        for (int i = 0; i <= 14; i++) {
                            float x = i / 14.0F, an = 6.5F * x + 2.6F * g.t + 2.094F * b, l = 1.5F * Mth.sin(Mth.PI * x);
                            Vec3 q = p.add(0, 0.9, 0).lerp(trou, x).add(Mth.cos(an) * l, 0, Mth.sin(an) * l);
                            if (av != null) {
                                g.ruban(av, q, 0.40 * (1.25 - x), 0.40 * (1.25 - x), x * 9 - g.t * 6, x * 9 - g.t * 6 + 0.64F, 1, 1, 1, f, RAYON, b, 0);
                            }
                            av = q;
                        }
                    }
                    if (p != null) {
                        g.lueur(p.add(0, 0.8, 0), 3.2 * f, 1.0F, 0.40F, 0.10F, f, 0.35F);
                    }
                }
            }
            case "marteau" -> {
                // everything on the ground runs to him, faster and faster
                if (c > 2.2F && c < 4.45F) {
                    float u = (c - 2.2F) / 2.25F;
                    for (int i = 0; i < 4; i++) {
                        float x = (u * u * 5 + i / 4.0F) % 1.0F;
                        double r = 4 + 40 * (1 - x);
                        g.sol(o, r * 1.12, 0.89F, 0.5F + 0.5F * u, 0, Math.min(1, 3 * x) * Math.min(1, 4 * (1 - x)) * (0.45F + 0.5F * u), RIDE, i, (float) Math.min(90, r * 3.2));
                    }
                }
            }
            case "aneantissement" -> {
                if (c < 3.0F) {
                    for (int i = 0; i < 3; i++) {
                        float x = (c * 0.8F + i / 3.0F) % 1.0F;
                        g.sol(o, 24 * (1 - x) + 2, 0.89F, 0.8F, 0, 0.7F * Math.min(1, 4 * x), RIDE, i + 5, 60);
                    }
                }
            }
            default -> {
            }
        }
        if (clip.startsWith("vol") || clip.equals("envol") && c > 0.5F || clip.equals("rayon") && c > 0.6F && c < 6.6F) {
            // what holds him up: a jet of fire from under each of his soles, that thins out as it goes down
            float monte = clip.equals("envol") ? doux((c - 0.5F) / 0.5F) : clip.equals("rayon") ? doux((c - 0.6F) / 0.5F) * doux((6.6F - c) / 0.5F) : 1;
            for (int i = 0; i < 2; i++) {
                Vec3 p = main(k, i == 0 ? "@pied_g" : "@pied_d", c, partial);
                if (p == null) {
                    continue;
                }
                double l = (7.5 + 1.6 * Mth.sin(g.t * 6 + i * 2.3F)) * monte;
                Vec3 q = p.add(0.9 * Mth.sin(g.t * 2.1F + i * 3), -l, 0.9 * Mth.cos(g.t * 1.7F + i * 3)), h = p.add(0, 0.75, 0);
                g.ruban(q, h, 1.15, 1.35, 0, 1, 1, 1, 1, monte, TRAINEE, 11 + i * 17, 26);
                g.ruban(p.add(0, -l * 0.55, 0), h, 0.55, 0.62, 0, 1, 1, 1, 1, 0.9F * monte, TRAINEE, 5 + i * 13, 20);
                g.lueur(p.add(0, -0.4, 0), 2.6 * monte, 1.0F, 0.46F, 0.12F, 0.7F * monte, 0.25F);
            }
        }
    }

    /** What he holds before he throws it. */
    private static void mains(Pinceau g, KharZuul k, String clip, float c, float s, float partial) {
        float[][] d = switch (clip) { // hand (0 right, 1 left), from, to
            case "boules" -> new float[][]{{0, 0.10F, 0.60F}, {1, 0.66F, 1.10F}, {0, 1.14F, 1.60F}};
            case "vol_jette" -> new float[][]{{0, 0.05F, 0.54F}};
            case "eclairs" -> new float[][]{{0, 0.30F, 1.04F}};
            case "vol_leve" -> new float[][]{{0, 0.25F, 1.17F}, {1, 0.25F, 1.17F}};
            default -> new float[][]{{0, 0.2F, 1.3F}, {1, 0.2F, 1.3F}};
        };
        boolean ec = clip.equals("eclairs") || clip.equals("foudre");
        for (float[] q : d) {
            if (c < q[1] || c > q[2]) {
                continue;
            }
            Vec3 m = main(k, q[0] == 0 ? "@main_d" : "@main_g", c, partial);
            if (m == null) {
                continue;
            }
            m = m.add(0, -0.35 * s, 0);
            float u = doux((c - q[1]) / (q[2] - q[1]) * 1.4F);
            if (ec) {
                g.lueur(m, 2.6 * s * u, 1.0F, 0.30F, 0.20F, 0.9F, 0.35F);
                for (int i = 0; i < 5; i++) {
                    int gr = (int) (g.t * 18) * 5 + i;
                    Vec3 z = m.add((alea(gr, 91) - 0.5) * 6 * s * u, (alea(gr, 92) - 0.3) * 5 * s * u, (alea(gr, 93) - 0.5) * 6 * s * u);
                    g.foudre(m, z, 0.11 * s, 0.45 * s, 4, 1, 0.28F, 0.20F, 1, gr);
                }
            } else {
                g.lueur(m, 2.4 * s * u, 1.0F, 0.36F, 0.08F, 0.9F, 0.35F);
                g.roche(m, 0.95 * s * u, g.t * 5, 1, 1, 3);
                for (int i = 0; i < 4; i++) {
                    g.flamme(m.add(Math.cos(i * 1.57 + g.t * 4) * 0.35 * s * u, -0.35 * s * u, Math.sin(i * 1.57 + g.t * 4) * 0.35 * s * u), 0.55 * s * u, 1.7 * s * u, 1, FLAMME, i * 9 + 1);
                }
            }
        }
    }

    /** His fire can be drawn on this machine. */
    public static boolean pret() {
        return feu != null;
    }

    private record Bouffee(double loin, Vec3 c, float x, int n) {
    }

    /** What the wyverns of ash breathe: puffs of his fire that roll towards their prey. They thin out before the eyes, so that who is under it still sees where it comes from. */
    private static void souffle(Pinceau g, fr.behemoon.syrkha.Syrkha.Breath b, int graine) {
        if (b == null) {
            return;
        }
        Vec3 m = b.from(), d = b.to().subtract(m);
        double l = d.length();
        if (l < 0.6 || l > 60) {
            return;
        }
        float f = b.force();
        Vec3 r = d.cross(new Vec3(0, 1, 0));
        r = r.lengthSqr() < 1.0E-5 ? new Vec3(1, 0, 0) : r.normalize();
        Vec3 u = r.cross(d).normalize();
        g.lueur(m, 2.3 * f, 1, 0.62F, 0.25F, 0.9F * f, 0.4F);
        // the heart of it, near the mouth
        for (int i = 0; i < 7; i++) {
            float x = i / 8.0F, y = (i + 1) / 8.0F;
            Vec3 p = m.add(d.scale(x)), q = m.add(d.scale(y));
            float a = 0.9F * f * Mth.clamp((0.78F - x) / 0.45F, 0, 1) * (float) Mth.clamp((q.distanceTo(g.oeil) - 4) / 8, 0, 1);
            g.ruban(p, q, 0.55 * large(x) * f, 0.55 * large(y) * f, (float) (x * l * 0.8), (float) (y * l * 0.8), 1, 1, 1, a, RAYON, 12 + graine % 50, 0);
        }
        int n = 28;
        List<Bouffee> t = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            float y = i / (float) n + (g.t + 0.37F * (graine % 7)) * 1.7F, x = y - Mth.floor(y);
            int k = i + n * Mth.floor(y) + 131 * graine;
            Vec3 c = m.add(d.scale(Math.pow(x, 0.92))).add(r.scale((alea(k, 81) - 0.5) * large(x))).add(u.scale((alea(k, 82) - 0.5) * large(x)));
            t.add(new Bouffee(c.distanceTo(g.oeil), c, x, k));
        }
        t.sort(java.util.Comparator.comparingDouble(q -> -q.loin()));
        for (Bouffee q : t) {
            double w = (0.55 + 2.0 * Math.pow(q.x(), 0.85)) * f * (0.85 + 0.4 * alea(q.n(), 83));
            float a = 0.90F * f * Math.min(1, 9 * q.x()) * Math.min(1, 4.5F * (1 - q.x())) * (float) Math.pow(Mth.clamp((q.loin() - 3) / 9, 0, 1), 1.3);
            g.panneau(q.c(), w, w, 1, q.x(), 1, 1, a, BOUFFEE, q.n(), 0);
        }
        // where it ends, on the ground or against a wall
        g.lueur(b.to().add(0, 0.6, 0), 4.2 * f, 1, 0.40F, 0.10F, 0.6F * f, 0.25F);
        if (l < 35.5) {
            for (int i = 0; i < 6; i++) {
                float an = Mth.TWO_PI * i / 6 + g.t;
                g.flamme(b.to().add(Math.cos(an) * 1.3, 0, Math.sin(an) * 1.3), 0.6, 1.5 + 0.7 * Mth.sin(g.t * 11 + i * 2), 0.9F * f, FLAMME, i * 5 + graine % 40);
            }
        }
    }

    private static double large(float x) {
        return 0.30 + 2.15 * Math.pow(x, 0.8);
    }

    private static void rayon(Pinceau g, KharZuul k, String clip, float c, float s, float partial) {
        boolean r = clip.equals("rayon");
        float a = r ? 3.2F : 1.12F, b = r ? 6.25F : 2.42F;
        Vec3 md = main(k, "@main_d", c, partial), mg = main(k, "@main_g", c, partial);
        if (md == null || mg == null) {
            return;
        }
        Vec3 o = r ? md.add(mg).scale(0.5) : md;
        if (c < a) {
            float u = doux((c - (r ? 0.9F : 0.25F)) / (a - (r ? 0.9F : 0.25F)));
            Vec3 m = r ? o : md.add(mg).scale(0.5);
            g.lueur(m, (r ? 6 : 4) * u, 1.0F, 0.34F, 0.08F, u, 0.35F);
            g.lueur(m, 1.6 * u * (r ? 1.4 : 1), 1.0F, 0.92F, 0.70F, u, 0.9F);
            for (int i = 0; i < 16; i++) {
                float x = (g.t * 1.6F + alea(i, 40)) % 1.0F;
                int tour = i + 53 * (int) (g.t * 1.6F + alea(i, 40));
                Vec3 v = new Vec3(alea(tour, 41) - 0.5, alea(tour, 42) - 0.5, alea(tour, 43) - 0.5).normalize();
                g.ruban(m.add(v.scale(9 * (1 - x * x) + 0.6)), m.add(v.scale(6.4 * (1 - x * x))), 0.05, 0.12, 0, 1, 1, 0.5F, 0.15F, u * x, BRAISE, 0, 0);
            }
            return;
        }
        if (c > b) {
            return;
        }
        Vec3 fin = k.viseeVue(partial), d = fin.subtract(o);
        double l = d.length();
        if (l < 1 || l > 150) {
            return;
        }
        float e = Mth.clamp((c - a) / 0.10F, 0, 1) * Mth.clamp((b - c) / 0.16F, 0, 1);
        double w = (r ? 1.5 : 1.15) * e * (1 + 0.08 * Mth.sin(47 * g.t));
        g.ruban(o, fin, w, w * 0.95, 0, (float) l, 1, 1, 1, 1, RAYON, 3, 0);
        g.lueur(o, 3.6 * e, 1.0F, 0.80F, 0.45F, 0.9F, 0.4F);
        g.lueur(fin.add(0, 0.8, 0), 6.5 * e, 1.0F, 0.42F, 0.10F, 0.95F, 0.35F);
        g.sol(fin, 5.4, 1, 1, 0, e, FISSURES, (int) (g.t * 6), 6);
        for (int i = 0; i < 9; i++) {
            float an = Mth.TWO_PI * i / 9 + g.t;
            g.flamme(fin.add(Math.cos(an) * 1.7, 0, Math.sin(an) * 1.7), 0.8, 2.4 + 1.4 * Mth.sin(g.t * 11 + i * 2), e, FLAMME, i * 5);
        }
    }

    // ------------------------------------------------------------------ his blows

    private static void sort(Pinceau g, Sorts s, float age, float partial) {
        if (age < 0) {
            return;
        }
        Vec3 c = s.lieu();
        float t = age / 20.0F;
        int gr = (int) (s.debut() * 31 + (long) (s.x() * 7) + (long) (s.z() * 13)) & 1023;
        switch (s.genre()) {
            case Sorts.MARQUE -> {
                float u = age / Math.max(1, s.v(1));
                if (u < 1) {
                    g.sol(c, s.v(0), Math.min(1, u), s.v(1) - age < 6 ? 1 : 0, 0, Math.min(1, age / 3), MARQUE, 0, s.v(0));
                }
            }
            case Sorts.ONDE -> {
                float r = age * s.v(0) / 20, u = r / s.v(1), a = 1 - doux((u - 0.78F) / 0.22F);
                if (u < 1) {
                    g.sol(c, r * 1.12 + 0.2, 0.89F, 0.7F, 0, a, RIDE, gr, Mth.clamp(r * 3, 14, 90));
                    g.muraille(c, r, s.v(2) * (0.75F + 0.35F * (1 - u)), a, gr);
                }
            }
            case Sorts.RAZ -> {
                float r = 2 + age * s.v(0) / 20, u = r / s.v(1), a = 1 - doux((u - 0.7F) / 0.3F);
                if (u < 1.02F) {
                    g.muraille(c, r, 8.5, a, gr);
                    g.muraille(c, Math.max(0.3, r - 3.5), 5.0, a, gr + 5);
                    g.muraille(c, Math.max(0.3, r - 7), 2.6, a * 0.9F, gr + 9);
                    g.sol(c, r * 1.12, 0.89F, 1, 0, a, RIDE, gr, 90);
                }
            }
            case Sorts.VEINE -> veine(g, s, age, gr);
            case Sorts.TRAIT -> {
                Vec3 v = new Vec3(s.v(0), s.v(1), s.v(2));
                boolean boule = s.v(5) > 0.5F;
                Vec3 p = c.add(v.scale(age)).add(0, boule ? 0 : -0.004 * age * age, 0);
                if (boule) {
                    g.meteore(p, v, 1.25, Math.min(7, v.length() * age), 1, gr, true);
                    for (int i = 0; i < 3; i++) {
                        g.flamme(p.add(0, -0.5, 0), 0.9, 1.9, 1, FLAMME, gr + i * 7);
                    }
                } else {
                    Vec3 d = v.normalize();
                    g.ruban(p.subtract(d.scale(Math.min(6.5, v.length() * age))), p.add(d.scale(0.7)), 0.30, 0.42, 0, 1, 1, 1, 1, 1, TRAINEE, gr, 24);
                    g.ruban(p.subtract(d.scale(1.6)), p.add(d.scale(0.8)), 0.07, 0.07, 0, 1, 1, 0.95F, 0.8F, 1, BRAISE, 0, 0);
                    g.lueur(p, 1.1, 1.0F, 0.42F, 0.10F, 0.8F, 0.3F);
                }
            }
            case Sorts.METEORE -> {
                float reste = s.v(1) - age;
                // (where it falls, a second before it does)
                float av = Math.min(26, s.v(1));
                if (reste < av) {
                    g.sol(c, s.v(0), 1 - reste / av, reste < 6 ? 1 : 0, 0, Math.min(1, (av - reste) / 4), MARQUE, 0, s.v(0));
                }
                if (reste < 24) {
                    float an = s.v(2) * Mth.DEG_TO_RAD;
                    Vec3 d = new Vec3(Math.cos(an) * 0.66, 1, Math.sin(an) * 0.66).normalize();
                    g.meteore(c.add(d.scale(reste * 2.9)), d.scale(-1), Math.max(1.1, s.v(0) * 0.62), 13, Math.min(1, (24 - reste) / 3), gr, true);
                }
            }
            case Sorts.ECLAIR -> {
                float[] f = {1, 0.55F, 1, 0.9F, 0.55F, 0.8F, 0.4F, 0.2F, 0.1F, 0};
                float a = age < 9 ? f[(int) age] : 0, w = Math.max(0.6F, s.v(0));
                if (a > 0) {
                    Vec3 h = c.add((alea(gr, 81) - 0.5) * 22, 62, (alea(gr, 82) - 0.5) * 22);
                    g.foudre(h, c, 0.30 * w * (0.7 + 0.3 * a), 2.6, 15, 1.0F, 0.26F, 0.18F, a, gr + (int) (age / 3));
                    g.lueur(c.add(0, 1.0, 0), 5.5 * w * a, 1.0F, 0.45F, 0.30F, a, 0.35F);
                    g.sol(c, 3.2 * w * Math.min(1, age / 5 + 0.2F), 0.85F, 1, 0, a, RIDE, gr, 26);
                }
                g.sol(c, 2.3 * w, 1, Math.max(0.02F, 1 - age / 22), 0, Mth.clamp((34 - age) / 12, 0, 1), FISSURES, gr, 3);
            }
            case Sorts.IMPACT -> impact(g, c, s.v(0), t, gr);
            case Sorts.EFFONDREMENT -> {
                float r = age < s.v(1) ? Mth.lerp(age / s.v(1), 66, s.v(0)) : s.v(0), a = Mth.clamp((s.v(1) + s.v(2) - age) / 16, 0, 1) * Math.min(1, age / 8);
                g.muraille(c, r, 5.4, a, 3);
                g.muraille(c, r + 1.6, 7.6, a * 0.9F, 8);
                int k = 40;
                for (int i = 0; i < k; i++) {
                    double x = 2 * Math.PI * i / k, y = 2 * Math.PI * (i + 1) / k, r1 = r, r2 = r + 30;
                    Vec3 p0 = c.add(Math.cos(x) * r1, 0.07, Math.sin(x) * r1), p1 = c.add(Math.cos(y) * r1, 0.07, Math.sin(y) * r1), p2 = c.add(Math.cos(y) * r2, 0.07, Math.sin(y) * r2), p3 = c.add(Math.cos(x) * r2, 0.07, Math.sin(x) * r2);
                    float u = (float) (2 * Math.PI * (r1 + r2) / 2 / k);
                    g.quad(p0, p1, p2, p3, u * i, 0, u * (i + 1), 30, 1, 1, 1, a, BRULE, 0, 0);
                }
                for (int i = 0; i < 40; i++) {
                    float per = 0.9F + 0.6F * alea(i, 101), x = g.t / per + alea(i, 102);
                    int tour = i + 71 * (int) x;
                    double an = 2 * Math.PI * alea(tour, 103), d = r + 3 + 22 * alea(tour, 104), h = (3 + 4 * alea(tour, 105)) * Mth.sin(Mth.PI * (x % 1.0F));
                    g.flamme(c.add(Math.cos(an) * d, 0, Math.sin(an) * d), h * 0.36, h, a, i % 5 == 0 ? NOIRE : FLAMME, tour);
                }
            }
            case Sorts.COLONNE -> {
                float av = s.v(2), u = (age - av) / s.v(3);
                if (u < 0) {
                    g.sol(c, s.v(0), Math.max(0, age / av), av - age < 6 ? 1 : 0, 0, Math.min(1, age / 3), MARQUE, 0, s.v(0));
                } else {
                    float h = s.v(1) * doux(Math.min(1, u * 7)) * (1 - doux((u - 0.72F) / 0.28F)), r = s.v(0);
                    g.sol(c, r * 1.5, 1, 1 - 0.5F * u, 0, 1 - doux((u - 0.75F) / 0.25F), FISSURES, gr, r * 1.5F);
                    g.lueur(c.add(0, h * 0.4, 0), h * 0.7 + r, 1.0F, 0.30F, 0.06F, 0.55F * (1 - u * 0.6F), 0.3F);
                    for (int i = 0; i < 5; i++) {
                        double an = i * 1.257 + gr, d = i == 0 ? 0 : r * 0.45;
                        g.flamme(c.add(Math.cos(an) * d, 0, Math.sin(an) * d), r * (i == 0 ? 0.95 : 0.6), h * (i == 0 ? 1 : 0.62), 1, i == 3 ? NOIRE : FLAMME, gr + i * 13);
                    }
                }
            }
            case Sorts.CLAQUE -> {
                float r = s.v(0) * Mth.DEG_TO_RAD, ech = s.v(1) <= 0 ? 1 : s.v(1);
                Vec3 av = new Vec3(-Mth.sin(r), 0, Mth.cos(r)), x = new Vec3(av.z, 0, -av.x);
                for (int j = 0; j < 4; j++) {
                    float u = (t - 0.055F * j) / 0.62F;
                    if (u > 0 && u < 1) {
                        double R = (2.2 + 13.5 * Math.sqrt(u)) * ech;
                        Vec3 o = c.add(av.scale(27 * u * ech)), a = x.scale(R), h = new Vec3(0, R, 0);
                        g.quad(o.subtract(a).subtract(h), o.add(a).subtract(h), o.add(a).add(h), o.subtract(a).add(h), -1, -1, 1, 1, 0.86F, 1 - 0.2F * j, 0, (1 - u) * (1 - 0.12F * j), ANNEAU, j * 3 + gr, 44);
                    }
                }
                if (t < 0.25F) {
                    g.lueur(c, 13 * ech * (0.4 + 3 * t), 1.0F, 0.80F, 0.52F, 1 - t / 0.25F, 0.4F);
                }
            }
            case Sorts.LAME -> lame(g, s, age, gr);
            case Sorts.PORTE -> {
                Vec3 n = new Vec3(s.v(0), s.v(1), s.v(2)).normalize(), x = Math.abs(n.y) > 0.9 ? new Vec3(1, 0, 0) : n.cross(new Vec3(0, 1, 0)).normalize(), y = n.cross(x);
                float k = doux(age / 5) * doux((s.v(4) - age) / 5), e = 4.4F, r = s.v(3) * 0.62F * k;
                if (r > 0.05F) {
                    x = x.scale(e * r);
                    y = y.scale(e * r);
                    g.quad(c.subtract(x).subtract(y), c.add(x).subtract(y), c.add(x).add(y), c.subtract(x).add(y), -e, -e, e, e, 1, 1, 0, 1, TROU, 0, 0);
                }
            }
            case Sorts.PASSAGE -> {
                Vec3 n = new Vec3(s.v(0), s.v(1), s.v(2)).normalize(), x = new Vec3(0, 1, 0).cross(n).normalize(), y = n.cross(x);
                float k = doux(age / 5) * doux((s.v(3) - age) / 5), e = 2.2F, r = s.v(9) * 0.62F * k;
                if (r > 0.05F) {
                    Vec3 a = x.scale(e * r), b = y.scale(e * r);
                    g.quad(c.subtract(a).subtract(b), c.add(a).subtract(b), c.add(a).add(b), c.subtract(a).add(b), -e, -e, e, e, 1, 1, 0, 1, TROU, 0, 3);
                    g.lueur(c.add(n.scale(1.2)), 4.6 * k, 1.0F, 0.50F, 0.18F, 0.55F * k, 0.3F);
                }
            }
            case Sorts.LIENS -> {
                var l = Minecraft.getInstance().level;
                if (l != null && l.getEntity((int) s.v(0)) instanceof KharZuul k) {
                    Vec3 h = main(k, "@coeur", k.clipLoops() ? 0 : depuis(k, partial), partial);
                    for (int i = 1; i < s.v().length && h != null; i++) {
                        Entity x = l.getEntity((int) s.v(i));
                        if (x != null && x.isAlive()) {
                            Vec3 p = x.getPosition(partial).add(0, x.getBbHeight() * 0.7, 0);
                            g.fil(p, h, 0.085 + 0.03 * Mth.sin(g.t * 9 + i), i);
                        }
                    }
                }
            }
            case Sorts.ECLAT -> eclat(g, c, s.v(0), t, gr);
            case Sorts.COUPE -> {
                // the wake of the blade
                float u = t / 0.33F, r = s.v(0), larg = s.v(1), sens = Math.signum(s.v(4) == 0 ? 1 : s.v(4)), a = 1 - doux((u - 0.35F) / 0.65F);
                int k = 18;
                float vu = doux(Math.min(1, u * 2.4F));
                for (int i = 0; i < k; i++) {
                    float x = i / (float) k, y = (i + 1) / (float) k;
                    if (x > vu) {
                        break;
                    }
                    float a0 = (s.v(2) + sens * larg * (x - 0.5F)) * Mth.DEG_TO_RAD, a1 = (s.v(2) + sens * larg * (y - 0.5F)) * Mth.DEG_TO_RAD, ep = 0.30F + 0.70F * Mth.sin(Mth.PI * x), eq = 0.30F + 0.70F * Mth.sin(Mth.PI * y);
                    Vec3 d0 = new Vec3(-Mth.sin(a0), 0, Mth.cos(a0)), d1 = new Vec3(-Mth.sin(a1), 0, Mth.cos(a1));
                    double h0 = s.v(3) + 1.3 * (0.5 - x) * sens, h1 = s.v(3) + 1.3 * (0.5 - y) * sens;
                    g.quad(c.add(d0.scale(r - 2.6 * ep)).add(0, h0, 0), c.add(d0.scale(r)).add(0, h0, 0), c.add(d1.scale(r)).add(0, h1, 0), c.add(d1.scale(r - 2.6 * eq)).add(0, h1, 0), -1, i * 0.9F, 1, i * 0.9F + 0.9F, 1, 1, 1, a * (0.35F + 0.65F * x / Math.max(0.05F, vu)), RAYON, gr, 0);
                }
            }
            default -> {
            }
        }
    }

    private static void impact(Pinceau g, Vec3 c, float f, float t, int gr) {
        g.sol(c, 4.2 * f, doux(t / 0.14F), Math.max(0.02F, 1 - t / 1.9F), 0, Mth.clamp((2.55F - t) / 0.7F, 0, 1), FISSURES, gr, 4.2F * f);
        if (t < 0.24F) {
            g.lueur(c.add(0, 1.2 * f, 0), 6.5 * f * (0.5 + 2.4 * t), 1.0F, 0.72F, 0.36F, 1 - t / 0.24F, 0.35F);
        }
        if (t < 0.5F) {
            float u = t / 0.5F, r = 1 - (1 - u) * (1 - u);
            g.sol(c, 7.5 * f, Math.max(0.05F, 0.92F * r), 1 - u * 0.6F, 0, 1 - u, RIDE, gr, 34);
        }
        if (t < 0.75F) {
            float u = t / 0.75F, v = Mth.sin(Mth.PI * Math.min(1, u * 1.3F + 0.12F));
            for (int i = 0; i < 9; i++) {
                double an = 2 * Math.PI * (i + 0.6 * alea(gr + i, 31)) / 9, d = (1.2 + 1.7 * u) * f, h = (2.4 + 2.2 * alea(gr + i, 32)) * f * Math.max(0, v);
                g.flamme(c.add(Math.cos(an) * d, 0, Math.sin(an) * d), h * 0.36, h, 1, FLAMME, gr + i * 7);
            }
        }
        if (t < 1.1F) {
            for (int i = 0; i < 10; i++) {
                double an = 2 * Math.PI * alea(gr + i, 33), v = (4 + 8 * alea(gr + i, 34)) * f;
                double y = (8 + 8 * alea(gr + i, 35)) * Math.sqrt(f) * t - 14 * t * t;
                if (y > -0.4) {
                    g.roche(c.add(Math.cos(an) * v * t, 0.4 + y, Math.sin(an) * v * t), (0.35 + 0.45 * alea(gr + i, 36)) * Math.sqrt(f), t * 6 + i, 1, 1 - 0.6F * t, gr + i);
                }
            }
            for (int i = 0; i < 7; i++) {
                double an = 2 * Math.PI * i / 7 + gr, d = (1.0 + 3.4 * Math.sqrt(t)) * f;
                g.panneau(c.add(Math.cos(an) * d, (0.5 + 1.8 * t) * f, Math.sin(an) * d), (0.8 + 1.1 * t) * f, (0.7 + 0.9 * t) * f, 1, 0.11F, 0.075F, 0.075F, 0.55F * (1 - t / 1.1F), FUMEE, gr + i, 0);
            }
        }
    }

    private static void eclat(Pinceau g, Vec3 c, float f, float t, int gr) {
        if (t < 0.35F) {
            g.lueur(c, 13 * f * (0.45 + 2 * t), 1.0F, 0.62F, 0.26F, 1 - t / 0.35F, 0.4F);
        }
        for (int j = 0; j < 3; j++) {
            float u = (t - 0.10F * j) / 0.85F;
            if (u > 0 && u < 1) {
                g.panneau(c, 17 * f, 17 * f, 1, Math.max(0.04F, 0.90F * (float) Math.sqrt(u)), 1 - 0.3F * j, 0, (1 - u) * 0.95F, ANNEAU, gr + j, 46);
            }
        }
        Vec3 sol = c.add(0, -5.2 * f, 0);
        if (t < 1.4F) {
            float u = t / 1.4F, v = Mth.sin(Mth.PI * Math.min(1, u * 1.25F + 0.08F));
            for (int i = 0; i < 18; i++) {
                double an = 2 * Math.PI * (i + 0.5 * alea(gr + i, 51)) / 18, d = (2.0 + 8.0 * Math.sqrt(u)) * f, h = (3.6 + 3.4 * alea(gr + i, 52)) * f * Math.max(0, v);
                g.flamme(sol.add(Math.cos(an) * d, 0, Math.sin(an) * d), h * 0.34, h, 1, i % 4 == 0 ? NOIRE : FLAMME, gr + i * 5);
            }
            for (int i = 0; i < 16; i++) {
                double an = 2 * Math.PI * alea(gr + i, 53), v2 = (7 + 13 * alea(gr + i, 54)) * f, y = (6 + 13 * alea(gr + i, 55)) * t - 13 * t * t;
                if (y > -5.0 * f) {
                    g.roche(c.add(Math.cos(an) * v2 * t, y, Math.sin(an) * v2 * t), 0.4 + 0.6 * alea(gr + i, 56), t * 7 + i, 1, 1, gr + i);
                }
            }
        }
    }

    private static void veine(Pinceau g, Sorts s, float age, int gr) {
        float r = s.v(0) * Mth.DEG_TO_RAD, av = s.v(4), w = s.v(3);
        Vec3 c = s.lieu(), d = new Vec3(-Mth.sin(r), 0, Mth.cos(r)), x = new Vec3(d.z, 0, -d.x).scale(w), y = new Vec3(0, 0.06 + 0.004 * (gr % 7), 0);
        if (age < av) {
            Vec3 f = c.add(d.scale(s.v(2)));
            g.quad(c.subtract(x).add(y), c.add(x).add(y), f.add(x).add(y), f.subtract(x).add(y), -1, 0, 1, s.v(2), age / av, av - age < 6 ? 1 : 0, 0, Math.min(1, age / 3), BANDE, gr, w);
            return;
        }
        float l = Math.min(s.v(2), (age - av) * s.v(1) / 20), a = Mth.clamp((av + s.v(5) - age) / 14, 0, 1);
        Vec3 f = c.add(d.scale(l));
        g.quad(c.subtract(x).add(y), c.add(x).add(y), f.add(x).add(y), f.subtract(x).add(y), 0, 0, 2 * w, l, 1, 1, 1, a, BRULE, Math.min(1023, (int) (l * 8)), 2 * w);
        int k = (int) Math.min(34, l / 1.05);
        for (int i = 0; i < k; i++) {
            double z = (i + 0.5) * l / k, vieux = Mth.clamp(((age - av) * s.v(1) / 20 - z) / 5, 0, 1);
            double h = (1.5 + 1.3 * alea(gr + i, 61) + 0.5 * Mth.sin(g.t * 8 + i * 2)) * vieux * a * (0.8 + 0.4 * w) * (i > k - 4 && l < s.v(2) ? 1.7 : 1);
            g.flamme(c.add(d.scale(z)).add(x.scale((alea(gr + i, 62) - 0.5) * 1.1)), h * 0.40, h, 1, i % 2 == 0 ? NOIRE : FLAMME, gr + i * 3);
        }
    }

    private static void lame(Pinceau g, Sorts s, float age, int gr) {
        float r = s.v(0) * Mth.DEG_TO_RAD, av = s.v(3), w = s.v(2), l = s.v(1);
        Vec3 d = new Vec3(-Mth.sin(r), 0, Mth.cos(r)), c = s.lieu().add(d.scale(3)), x = new Vec3(d.z, 0, -d.x).scale(w), y = new Vec3(0, 0.07, 0);
        if (age < av) {
            Vec3 f = c.add(d.scale(l));
            g.quad(c.subtract(x).add(y), c.add(x).add(y), f.add(x).add(y), f.subtract(x).add(y), -1, 0, 1, l, age / av, av - age < 7 ? 1 : 0, 0, Math.min(1, age / 4), BANDE, gr, w);
            return;
        }
        float t = (age - av) / 20, loin = l * Math.min(1, t / 0.18F), a = Mth.clamp((av + s.v(4) - age) / 18, 0, 1);
        Vec3 f = c.add(d.scale(loin)), z = x.scale(0.62);
        g.quad(c.subtract(z).add(y), c.add(z).add(y), f.add(z).add(y), f.subtract(z).add(y), 0, 0, w, loin, 1, 1, 1, a, BRULE, Math.min(1023, (int) (loin * 8)), w);
        double h = (t < 0.5F ? 9.5 * Mth.sin(Mth.PI * Math.min(1, t / 0.55F + 0.1F)) : 0) + 1.6 * a;
        for (int i = -1; i <= 1; i += 2) {
            Vec3 e = x.scale(0.62 * i);
            g.quad(c.add(e), f.add(e), f.add(e).add(0, h, 0), c.add(e).add(0, h, 0), 0, 0, loin, 1, 1, 1, 1, a, MUR, gr + i, (float) Mth.clamp(h * 5, 7, 26));
        }
        if (t < 0.3F) {
            for (int i = 0; i < 7; i++) {
                g.lueur(c.add(d.scale(loin * (i + 0.5) / 7)).add(0, 2, 0), 8, 1.0F, 0.66F, 0.28F, 1 - t / 0.3F, 0.3F);
            }
        }
    }
}
