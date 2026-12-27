package dev.behemothmoon.client.fx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.registry.ModSounds;
import dev.behemothmoon.vesh.AncreVesh;
import dev.behemothmoon.vesh.CoeurTombe;
import dev.behemothmoon.vesh.EtatVesh;
import dev.behemothmoon.vesh.PoingDeVesh;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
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
import org.joml.Matrix4f;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The night of Vesh as it is seen: its sky and its moon (shader vesh_ciel), a light as strong as the day's and red-violet (written over the
 * game's own light map), the moon in the water (vesh_eau), the embers that fall, the chains between the moon and its anchors.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class VeshCiel {

    /** Its radius in the sky (radians: seventy times the moon's); how high it hangs. */
    private static final float RAYON = 0.345F, HAUT = 0.41F;
    /** Seconds: its rise, its breaking. */
    private static final float MONTEE = 40, BRISE = 9;

    private static ShaderInstance ciel, eau;
    private static EtatVesh etat = EtatVesh.AUCUN;
    /** What is left of the last one while it fades. */
    private static long lever = -1, brise = -1;
    private static float force, forceO, vie = 1, vieO = 1, phase, phaseO;
    /** How much of the sky the eye stands under. */
    private static float ouvert = 1, ouvertO = 1;
    private static final List<AncreVesh> ANCRES = new ArrayList<>();
    private static final List<PoingDeVesh> POINGS = new ArrayList<>();
    private static final List<CoeurTombe> COEURS = new ArrayList<>();

    private VeshCiel() {
    }

    /** (a name of its own: Forge names an event's handler after its package, the simple name of its class and its method - two "Naissance" here and one of them is never called) */
    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class NaissanceDeVesh {
        @SubscribeEvent
        public static void lumieres(RegisterShadersEvent e) {
            KharZuulScene.Naissance.un(e, "vesh_ciel", DefaultVertexFormat.POSITION, s -> ciel = s);
            KharZuulScene.Naissance.un(e, "vesh_eau", DefaultVertexFormat.POSITION, s -> eau = s);
        }
    }

    // ------------------------------------------------------------------ what the server says, and time

    public static void recevoir(EtatVesh m) {
        etat = m;
        if (m.lever() >= 0) {
            if (m.lever() != lever) {
                vie = vieO = 1;
                phase = phaseO = 0;
            }
            lever = m.lever();
            brise = m.brise();
        }
    }

    /** For the pictures. */
    public static String etat() {
        return String.format(java.util.Locale.ROOT, "vesh force %.2f vie %.2f acte %d ancres %d eau %d lumiere %s", force, vie, etat.acte(), etat.ancres(), Eau.quads, lumiere);
    }

    public static float force() {
        return force;
    }

    /** Seconds since it began to rise on this screen; 0: it is not there. */
    public static float depuis() {
        return etat.lever() < 0 ? 0 : age(0);
    }

    /** There is something of it to draw, besides the sky. */
    static boolean peint() {
        return force > 0.01F || !ANCRES.isEmpty() || !POINGS.isEmpty() || !COEURS.isEmpty();
    }

    /** The colour of the fires of this night, on the scale of {@link KharZuulTeinte} (1 redder, 2 violet). */
    static float teinte() {
        return force > 0.05F ? 1.45F : 0;
    }

    /** Which of his pieces goes with it (KharZuulMusique): the anchors, then the right arm. */
    public static int musique() {
        return etat.acte() == EtatVesh.ANCRES ? 2 : etat.acte() == EtatVesh.BRAS ? 6 : 0;
    }

    @SubscribeEvent
    public static void sortie(ClientPlayerNetworkEvent.LoggingOut e) {
        etat = EtatVesh.AUCUN;
        force = forceO = 0;
        lever = brise = -1;
        ANCRES.clear();
        POINGS.clear();
        COEURS.clear();
        Eau.vider();
    }

    private static float age(float partial) {
        ClientLevel l = Minecraft.getInstance().level;
        return l == null || lever < 0 ? 0 : (l.getGameTime() - lever + partial) / 20.0F;
    }

    private static float eclat(float partial) {
        ClientLevel l = Minecraft.getInstance().level;
        return l == null || brise < 0 ? 0 : Mth.clamp((l.getGameTime() - brise + partial) / 20.0F / BRISE, 0, 1);
    }

    private static float hauteur(float partial) {
        float m = KharZuulScene.doux(age(partial) / MONTEE);
        // (it comes up from behind the ground, and goes back there if it is not broken)
        return Mth.lerp(m, -0.44F, HAUT) - (etat.lever() < 0 && brise < 0 ? 0.6F * (1 - Mth.lerp(partial, forceO, force)) : 0);
    }

    /** Where it is in the sky: it rises in the east. */
    static Vec3 lune(float partial) {
        float h = hauteur(partial);
        return new Vec3(Mth.cos(h), Mth.sin(h), 0);
    }

    /** Each beat of its heart: 0 as it strikes, then to 1. */
    private static float pouls(float partial) {
        float p = Mth.lerp(partial, phaseO, phase);
        return p - Mth.floor(p);
    }

    /** What the beat does to the light: two strokes, as a heart. */
    static float battement(float partial) {
        float s = pouls(partial) * 1.9F;
        return (float) (Math.exp(-s * 3.4) + (s > 0.34F ? 0.55 * Math.exp(-(s - 0.34F) * 4.2) : 0)) * Mth.lerp(partial, vieO, vie);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.isPaused()) {
            return;
        }
        forceO = force;
        vieO = vie;
        phaseO = phase;
        ANCRES.clear();
        POINGS.clear();
        COEURS.clear();
        if (mc.level == null || mc.player == null) {
            force = 0;
            return;
        }
        boolean ici = mc.level.dimension() == Level.OVERWORLD;
        if (!ici) {
            force = forceO = 0;
            return;
        }
        float but = etat.lever() >= 0 ? KharZuulScene.doux(age(0) / 15) : 0;
        force += Mth.clamp(but - force, -1 / 200.0F, age(0) > 20 ? 1 / 40.0F : 1);
        float v = brise >= 0 && mc.level.getGameTime() >= brise ? 0 : new float[]{1, 0.74F, 0.46F, 0.24F}[Mth.clamp(etat.ancres(), 0, 3)];
        vie += Mth.clamp(v - vie, -0.012F, 0.012F);
        if (force <= 0.001F) {
            Eau.vider();
            return;
        }
        for (Entity x : mc.level.entitiesForRendering()) {
            if (x instanceof AncreVesh a) {
                ANCRES.add(a);
            } else if (x instanceof PoingDeVesh a) {
                POINGS.add(a);
            } else if (x instanceof CoeurTombe a) {
                COEURS.add(a);
            }
        }
        ouvertO = ouvert;
        float ciel = mc.level.getBrightness(net.minecraft.world.level.LightLayer.SKY, mc.gameRenderer.getMainCamera().getBlockPosition()) / 15.0F;
        ouvert += Mth.clamp(ciel - ouvert, -0.05F, 0.05F);
        // (the heart hurries as its anchors break)
        phase += 1 / (20 * (etat.acte() == EtatVesh.BRAS ? 1.35F : 1.9F - 0.14F * etat.ancres()));
        if (Mth.floor(phase) != Mth.floor(phaseO)) {
            if (brise < 0 && age(0) > 6 && etat.lever() >= 0) {
                float fort = (age(0) < MONTEE + 20 ? 0.9F : etat.acte() == EtatVesh.RIEN ? 0.30F : 0.5F) * force;
                mc.level.playLocalSound(mc.player.getX() + 12, mc.player.getY() + 8, mc.player.getZ(), ModSounds.VESH_BATTEMENT.get(), net.minecraft.sounds.SoundSource.AMBIENT, fort, 0.72F, false);
            }
            if (phase > 1000) {
                phase -= 1000;
                phaseO -= 1000;
            }
        }
        Eau.tick(mc.level, mc.gameRenderer.getMainCamera().getBlockPosition());
    }

    // ------------------------------------------------------------------ the sky

    @SubscribeEvent
    public static void rendu(RenderLevelStageEvent e) {
        if (SousPack.actif()) {
            return; // (KharZuulScene does it all once the pack has finished)
        }
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            ciel(e);
        } else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            Eau.dessiner(e);
        }
    }

    static void eau(RenderLevelStageEvent e) {
        Eau.dessiner(e);
    }

    /** Under a shader pack: what its sun has lit (it stands where the moon is, see {@link #heure}) goes to blood and violet. */
    static void eclairer(float p) {
        float f = KharZuulScene.doux(Mth.lerp(p, forceO, force)), v = puissance(p);
        SousPack.eclairer(f, new org.joml.Vector3f(1.30F, 0.34F, 1.18F), new org.joml.Vector3f(1.62F, 0.50F, 0.80F), 0.55F + 0.95F * v, 0.42F);
    }

    // ------------------------------------------------------------------ the hour, for the shader packs

    private static long vraieHeure = Long.MIN_VALUE;

    /**
     * A shader pack lights the world from its sun: for the time of the picture, and only on this screen, the sun is where the moon of Vesh
     * is. The shadows fall away from her, the water shines under her, and she gives as much light as the day.
     */
    @SubscribeEvent
    public static void heure(TickEvent.RenderTickEvent e) {
        ClientLevel l = Minecraft.getInstance().level;
        if (e.phase == TickEvent.Phase.END) {
            rendre();
            return;
        }
        if (l == null || !SousPack.actif() || l.dimension() != Level.OVERWORLD || force < 0.12F) {
            return;
        }
        float p = e.renderTickTime, h = hauteur(p);
        // (as she goes, the true hour comes back)
        double vrai = l.dimensionType().timeOfDay(l.getDayTime()), but = 0.75 + h / (2 * Math.PI);
        if (etat.lever() < 0) {
            double q = Mth.clamp((force - 0.12F) / 0.6F, 0, 1), d = vrai - but;
            but += (d - Math.round(d)) * (1 - q);
        }
        vraieHeure = l.getDayTime();
        l.getLevelData().setDayTime(Math.floorDiv(vraieHeure, 24000L) * 24000L + heureDe(but));
    }

    static void rendre() {
        ClientLevel l = Minecraft.getInstance().level;
        if (vraieHeure != Long.MIN_VALUE) {
            if (l != null) {
                l.getLevelData().setDayTime(vraieHeure);
            }
            vraieHeure = Long.MIN_VALUE;
        }
    }

    /** The tick of the day at which the sun is there (0 to 1: a turn, from noon; the inverse of DimensionType.timeOfDay). */
    private static long heureDe(double tour) {
        double t = tour - Math.floor(tour), a = 0, b = 1;
        for (int i = 0; i < 24; i++) {
            double m = (a + b) / 2;
            if ((m * 2 + 0.5 - Math.cos(m * Math.PI) / 2) / 3 < t) {
                a = m;
            } else {
                b = m;
            }
        }
        return Math.floorMod(Math.round((a + 0.25) * 24000), 24000L);
    }

    private static float temps(float partial) {
        ClientLevel l = Minecraft.getInstance().level;
        return l == null ? 0 : (Math.floorMod(l.getGameTime() - Math.max(0, lever), 48000L) + partial) / 20.0F;
    }

    static void ciel(RenderLevelStageEvent e) {
        float p = e.getPartialTick(), f = Mth.lerp(p, forceO, force);
        if (ciel == null || f < 0.004F || e.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        Vec3 l = lune(p);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(() -> ciel);
        SousPack.profondeur(ciel, e.getProjectionMatrix());
        ciel.safeGetUniform("Temps").set(temps(p));
        ciel.safeGetUniform("Force").set(KharZuulScene.doux(f));
        ciel.safeGetUniform("Lune").set((float) l.x, (float) l.y, (float) l.z);
        ciel.safeGetUniform("Rayon").set(RAYON);
        ciel.safeGetUniform("Pouls").set(pouls(p) * 1.7F);
        ciel.safeGetUniform("Vie").set(Mth.lerp(p, vieO, vie));
        ciel.safeGetUniform("Eclat").set(eclat(p));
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

    /** The colour of its horizon where one looks (the same sum as in the shader), for what the distance hides. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void brume(ViewportEvent.ComputeFogColor e) {
        float p = (float) e.getPartialTick(), f = KharZuulScene.doux(Mth.lerp(p, forceO, force));
        if (f < 0.004F || e.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        Vec3 l = lune(p);
        float yaw = e.getCamera().getYRot() * Mth.DEG_TO_RAD;
        double ang = Math.acos(Mth.clamp(-Mth.sin(yaw) * l.x, -1, 1)), ici = KharZuulScene.doux(((float) l.y + 0.16F) / 0.26F), vif = (0.55 + 0.45 * Mth.lerp(p, vieO, vie)) * ici, ec = eclat(p);
        double h = 0.45 + 0.55 * vif, a = vif * 0.78 * Math.exp(-ang * 2.7), b = vif * 0.60 * Math.exp(-Math.max(0, ang - RAYON) * 8) * (1 - ec), q = 1 - 0.58 * KharZuulScene.doux((float) (ec - 0.25) / 0.75F);
        e.setRed(Mth.lerp(f, e.getRed(), ton((0.30 * h + 0.62 * a + 1.5 * b) * q)));
        e.setGreen(Mth.lerp(f, e.getGreen(), ton((0.012 * h + 0.012 * a + 0.09 * b) * q)));
        e.setBlue(Mth.lerp(f, e.getBlue(), ton((0.032 * h + 0.105 * a + 0.14 * b) * q)));
    }

    /**
     * More than the light map can give (it stops at the colour of the things themselves): what is under this sky is lit again, as an eye that
     * opens. The sky itself, where nothing is drawn, is left alone.
     */
    static void exposer(float p) {
        float f = KharZuulScene.doux(Mth.lerp(p, forceO, force)) * KharZuulScene.doux(Mth.lerp(p, ouvertO, ouvert)) * puissance(p);
        if (f < 0.02F) {
            return;
        }
        Matrix4f avant = new Matrix4f(RenderSystem.getProjectionMatrix());
        RenderSystem.setProjectionMatrix(new Matrix4f(), com.mojang.blaze3d.vertex.VertexSorting.DISTANCE_TO_ORIGIN);
        PoseStack s = RenderSystem.getModelViewStack();
        s.pushPose();
        s.setIdentity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_GREATER);
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int c = 0; c < 4; c++) {
            b.vertex(c == 1 || c == 2 ? 1 : -1, c >= 2 ? 1 : -1, 1.0).color(Math.min(1, 0.85F * f), Math.min(1, 0.34F * f), Math.min(1, 0.55F * f), 1.0F).endVertex();
        }
        BufferUploader.drawWithShader(b.end());
        s.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(avant, com.mojang.blaze3d.vertex.VertexSorting.DISTANCE_TO_ORIGIN);
        RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
    }

    /** How strongly it shines: how high it is, how much life it has left, the stroke of its heart; what is left of it once broken. */
    private static float puissance(float p) {
        return KharZuulScene.doux((hauteur(p) + 0.30F) / 0.55F) * (0.70F + 0.30F * Mth.lerp(p, vieO, vie)) * (0.90F + 0.10F * battement(p)) * (1 - 0.55F * KharZuulScene.doux(eclat(p) * 1.6F));
    }

    private static float ton(double s) {
        return (float) Math.pow(Mth.clamp(s * (2.51 * s + 0.03) / (s * (2.43 * s + 0.59) + 0.14), 0, 1), 1 / 2.2);
    }

    /** A little haze far away: the hills go into the red. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void voile(ViewportEvent.RenderFog e) {
        float f = KharZuulScene.doux(force);
        if (f < 0.05F || e.getType() != FogType.NONE || e.getMode() != FogRenderer.FogMode.FOG_TERRAIN) {
            return;
        }
        e.setNearPlaneDistance(Mth.lerp(0.85F * f, e.getNearPlaneDistance(), Math.min(e.getNearPlaneDistance(), e.getFarPlaneDistance() * 0.30F)));
        e.setCanceled(true);
    }

    // ------------------------------------------------------------------ its light

    private static Field texture, pixels;
    private static String lumiere = "-";
    private static final int[] BASE = new int[256], ECRIT = new int[256];

    /**
     * The game has just worked out its light map (or left the last one there): what the sky lights is lit again, as by day, in red and violet.
     * No mixin in this mod: the two fields are found by what they are.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void lumiere(ViewportEvent.ComputeCameraAngles e) {
        float p = (float) e.getPartialTick(), f = Mth.lerp(p, forceO, force);
        if (f < 0.004F || lumiere.equals("non")) {
            return;
        }
        try {
            LightTexture t = Minecraft.getInstance().gameRenderer.lightTexture();
            if (texture == null) {
                for (Field x : LightTexture.class.getDeclaredFields()) {
                    if (x.getType() == DynamicTexture.class && texture == null) {
                        x.setAccessible(true);
                        texture = x;
                    } else if (x.getType() == NativeImage.class && pixels == null) {
                        x.setAccessible(true);
                        pixels = x;
                    }
                }
            }
            if (texture == null || pixels == null) {
                lumiere = "non";
                return;
            }
            NativeImage i = (NativeImage) pixels.get(t);
            boolean neuve = false;
            for (int c = 0; c < 256 && !neuve; c++) {
                neuve = i.getPixelRGBA(c & 15, c >> 4) != ECRIT[c];
            }
            if (neuve) {
                for (int c = 0; c < 256; c++) {
                    BASE[c] = i.getPixelRGBA(c & 15, c >> 4);
                }
            }
            // how high it is, how much life it has left, the stroke of its heart, the flash when it breaks
            float ec = eclat(p);
            float eclair = brise >= 0 && ec > 0 ? (float) (Math.min(1, ec * 40) * Math.exp(-ec * 9)) : 0;
            float l = f * (puissance(p) + 0.5F * eclair);
            float r = 1.02F * l, g = (0.47F + 0.20F * eclair) * l, b = 0.70F * l;
            for (int c = 0; c < 256; c++) {
                float s = (c >> 4) / 15.0F, k = s / (4 - 3 * s) * 0.94F + 0.06F * s;
                int o = BASE[c], n = 0xFF000000 | un(o >> 16 & 255, b * k) << 16 | un(o >> 8 & 255, g * k) << 8 | un(o & 255, r * k);
                ECRIT[c] = n;
                i.setPixelRGBA(c & 15, c >> 4, n);
            }
            ((DynamicTexture) texture.get(t)).upload();
            lumiere = "oui";
        } catch (ReflectiveOperationException | RuntimeException x) {
            lumiere = "non";
            BehemothMoon.LOGGER.warn("[Behemoon] the light of Vesh could not be drawn: {}", x.toString());
        }
    }

    private static int un(int avant, float plus) {
        float a = avant / 255.0F;
        return Math.round(255 * Mth.clamp(a + plus * (1 - a), 0, 1));
    }

    // ------------------------------------------------------------------ the moon in the water

    /** The water one sees around: read a few chunks at a time, laid out in large sheets. */
    private static final class Eau {
        private static final int LOIN = 7;
        private static final Map<Long, float[][]> NAPPES = new HashMap<>();
        private static int tour, quads;

        static void vider() {
            NAPPES.clear();
            quads = 0;
        }

        static void tick(ClientLevel l, BlockPos oeil) {
            int cx = oeil.getX() >> 4, cz = oeil.getZ() >> 4, n = 2 * LOIN + 1;
            for (int k = 0; k < 5; k++) {
                tour = (tour + 1) % (n * n);
                int x = cx + tour % n - LOIN, z = cz + tour / n - LOIN;
                if (l.getChunkSource().hasChunk(x, z)) {
                    float[][] f = lire(l, x, z);
                    if (f.length > 0) {
                        NAPPES.put(ChunkPos.asLong(x, z), f);
                    } else {
                        NAPPES.remove(ChunkPos.asLong(x, z));
                    }
                }
            }
            if (tour < 5) {
                NAPPES.keySet().removeIf(c -> Math.abs(ChunkPos.getX(c) - cx) > LOIN + 1 || Math.abs(ChunkPos.getZ(c) - cz) > LOIN + 1);
            }
        }

        private static float[][] lire(ClientLevel l, int x, int z) {
            var c = l.getChunk(x, z);
            int[] h = new int[256];
            boolean eau = false;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int i = 0; i < 256; i++) {
                int y = c.getHeight(Heightmap.Types.MOTION_BLOCKING, i & 15, i >> 4);
                var s = c.getFluidState(p.set((x << 4) + (i & 15), y, (z << 4) + (i >> 4)));
                h[i] = s.is(FluidTags.WATER) && s.isSource() ? y : Integer.MIN_VALUE;
                eau |= h[i] != Integer.MIN_VALUE;
            }
            if (!eau) {
                return new float[0][];
            }
            List<float[]> out = new ArrayList<>();
            for (int i = 0; i < 256; i++) {
                int y = h[i];
                if (y == Integer.MIN_VALUE) {
                    continue;
                }
                int a = i & 15, b = i >> 4, w = 1, d = 1;
                while (a + w < 16 && h[i + w] == y) {
                    w++;
                }
                boolean suit = true;
                while (b + d < 16 && suit) {
                    for (int k = 0; k < w && suit; k++) {
                        suit = h[i + d * 16 + k] == y;
                    }
                    d += suit ? 1 : 0;
                }
                for (int m = 0; m < d; m++) {
                    for (int k = 0; k < w; k++) {
                        h[i + m * 16 + k] = Integer.MIN_VALUE;
                    }
                }
                out.add(new float[]{(x << 4) + a, (z << 4) + b, (x << 4) + a + w, (z << 4) + b + d, y + 0.8889F});
            }
            return out.toArray(new float[0][]);
        }

        static void dessiner(RenderLevelStageEvent e) {
            float p = e.getPartialTick(), f = KharZuulScene.doux(Mth.lerp(p, forceO, force));
            quads = 0;
            if (eau == null || f < 0.01F || NAPPES.isEmpty() || e.getCamera().getFluidInCamera() != FogType.NONE) {
                return;
            }
            Vec3 o = e.getCamera().getPosition(), l = lune(p);
            if (l.y < -0.1) {
                return;
            }
            BufferBuilder b = Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
            for (float[][] c : NAPPES.values()) {
                for (float[] q : c) {
                    float y = (float) (q[4] - o.y) + (SousPack.actif() ? 0.10F : 0), // (the packs' water has waves)
                            xa = (float) (q[0] - o.x), za = (float) (q[1] - o.z), xb = (float) (q[2] - o.x), zb = (float) (q[3] - o.z);
                    if (y > 0) {
                        continue; // (seen from below)
                    }
                    b.vertex(xa, y, za).endVertex();
                    b.vertex(xa, y, zb).endVertex();
                    b.vertex(xb, y, zb).endVertex();
                    b.vertex(xb, y, za).endVertex();
                    quads++;
                }
            }
            BufferBuilder.RenderedBuffer fini = b.endOrDiscardIfEmpty();
            if (fini == null) {
                return;
            }
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.polygonOffset(-1.0F, -12.0F);
            RenderSystem.enablePolygonOffset();
            RenderSystem.setShader(() -> eau);
            eau.safeGetUniform("Temps").set(temps(p));
            eau.safeGetUniform("Force").set(f * KharZuulScene.doux(((float) l.y + 0.1F) / 0.3F));
            eau.safeGetUniform("Lune").set((float) l.x, (float) l.y, (float) l.z);
            eau.safeGetUniform("Rayon").set(RAYON);
            eau.safeGetUniform("Vie").set(Mth.lerp(p, vieO, vie));
            eau.safeGetUniform("Battement").set(battement(p));
            eau.safeGetUniform("Eclat").set(eclat(p));
            eau.safeGetUniform("Oeil").set((float) (o.x - Math.floor(o.x / 2048) * 2048), (float) o.y, (float) (o.z - Math.floor(o.z / 2048) * 2048));
            eau.safeGetUniform("Loin").set(16.0F * LOIN - 4);
            PoseStack s = RenderSystem.getModelViewStack();
            s.pushPose();
            s.setIdentity();
            s.mulPoseMatrix(e.getPoseStack().last().pose());
            RenderSystem.applyModelViewMatrix();
            BufferUploader.drawWithShader(fini);
            s.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.disablePolygonOffset();
            RenderSystem.polygonOffset(0.0F, 0.0F);
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
    }

    // ------------------------------------------------------------------ what burns in this night

    private static final int LUEUR = 1, FISSURES = 5, TRAINEE = 6, TROU = 8, BRAISE = 10, RAYON_ = 13, ANNEAU = 14;

    /** Called by KharZuulScene with everything else that burns (same shader, same colours). */
    static void peindre(Camera cam, float t, Matrix4f vue, float p) {
        if (!peint()) {
            return;
        }
        float f = KharZuulScene.doux(Mth.lerp(p, forceO, force)), b = battement(p);
        Vec3 l = lune(p);
        KharZuulScene.peindre(cam, t, vue, g -> {
            if (f > 0.02F) {
                braises(g, f);
                etoiles(g, f * KharZuulScene.doux(age(p) / MONTEE), p);
            }
            for (AncreVesh a : ANCRES) {
                if (!a.isRemoved()) {
                    ancre(g, a, l, b, p);
                }
            }
            for (PoingDeVesh a : POINGS) {
                if (!a.isRemoved()) {
                    poing(g, a, p);
                }
            }
            for (CoeurTombe a : COEURS) {
                if (!a.isRemoved()) {
                    Vec3 c = a.getPosition(p);
                    g.sol(c, 4.2, 1, 0.7F, 0, 0.9F, FISSURES, a.getId(), 6);
                    g.lueur(c.add(0, 1.2, 0), 3.4 + 0.8 * b, 1.0F, 0.26F, 0.10F, 0.55F + 0.25F * b, 0.12F);
                    g.ruban(c.add(0, 1.6, 0), c.add(0, 46, 0), 0.32, 0.05, 0, 1, 1.0F, 0.30F, 0.12F, 0.42F + 0.2F * b, LUEUR, 0, 0);
                    KharZuulScene.braises(g, c, 0.42F, 0.9F, 12, a.getId());
                }
            }
        });
    }

    /** Embers coming down everywhere, slowly. */
    private static void braises(KharZuulScene.Pinceau g, float f) {
        int n = 90;
        double c = 34;
        for (int i = 0; i < n; i++) {
            float v = 0.55F + 0.9F * KharZuulScene.alea(i, 301);
            double x = mod(KharZuulScene.alea(i, 302) * c + 0.35 * g.t + 0.8 * Math.sin(g.t * 0.6 + i), g.oeil.x, c), z = mod(KharZuulScene.alea(i, 303) * c + 0.7 * Math.sin(g.t * 0.45 + 2 * i), g.oeil.z, c), y = mod(KharZuulScene.alea(i, 304) * c - v * g.t, g.oeil.y, c);
            Vec3 q = new Vec3(x, y, z);
            double d = q.distanceTo(g.oeil), a = Mth.clamp((d - 1.2) / 2, 0, 1) * Mth.clamp((c / 2 - d) / 5, 0, 1);
            float k = 0.65F + 0.35F * Mth.sin(g.t * (2 + 3 * KharZuulScene.alea(i, 305)) + i);
            double s = 0.028 + 0.035 * KharZuulScene.alea(i, 306);
            g.panneau(q, s, s, 1, 1.0F, 0.40F, 0.12F, (float) (a * k * f), BRAISE, 0, 0);
        }
    }

    /** The place of something that repeats every c blocks, brought round the eye. */
    private static double mod(double v, double oeil, double c) {
        double d = v - oeil;
        return oeil + d - c * Math.floor(d / c + 0.5);
    }

    /** What falls from it: a few, then many when it breaks. */
    private static void etoiles(KharZuulScene.Pinceau g, float f, float p) {
        float e = eclat(p);
        int n = e > 0 && e < 1 ? 26 : 5;
        for (int i = 0; i < n; i++) {
            float per = e > 0 ? 1.6F + 1.2F * KharZuulScene.alea(i, 311) : 3.4F + 3 * KharZuulScene.alea(i, 311), x = g.t / per + KharZuulScene.alea(i, 312), u = x % 1.0F;
            int tour = i * 17 + 91 * (int) x;
            float dure = 0.55F;
            if (u > dure) {
                continue;
            }
            u /= dure;
            double az = (KharZuulScene.alea(tour, 313) - 0.5) * (e > 0 ? 2.6 : 3.6), el = 0.35 + 0.55 * KharZuulScene.alea(tour, 314), r = 150;
            Vec3 a = g.oeil.add(Math.cos(az) * Math.cos(el) * r, Math.sin(el) * r, Math.sin(az) * Math.cos(el) * r), v = new Vec3(-0.35 - 0.3 * KharZuulScene.alea(tour, 315), -1, (KharZuulScene.alea(tour, 316) - 0.5) * 1.3).normalize();
            Vec3 q = a.add(v.scale(95 * u));
            float o = f * Mth.sin(Mth.PI * u) * 0.9F;
            double l = 9 + 16 * KharZuulScene.alea(tour, 317);
            g.ruban(q.subtract(v.scale(l)), q, 0.10, 0.42, 0, 1, 1, 1, 1, o, TRAINEE, tour & 1023, 20);
            g.lueur(q, 1.5, 1.0F, 0.42F, 0.30F, 0.7F * o, 0.1F);
        }
    }

    /** The chain of light between an anchor and the moon, the ground open under it; the seal while its guard stands. */
    private static void ancre(KharZuulScene.Pinceau g, AncreVesh a, Vec3 lune, float b, float p) {
        Vec3 c = a.getPosition(p), h = c.add(0, 6.4, 0);
        float r = a.rompue(p), n = Mth.clamp((a.tickCount + p) / 24, 0, 1) * (1 - KharZuulScene.doux(r * 1.6F));
        if (n > 0.01F) {
            double w = (a.gardee() ? 0.62 : 0.95) * (0.86 + 0.24 * b) * n;
            Vec3 d = new Vec3(lune.x, Math.max(0.30, lune.y), lune.z).normalize();
            g.ruban(h, h.add(d.scale(210)), w, w * 1.6, 0, 210, 1, 1, 1, 0.92F * n, RAYON_, 7 + a.genre(), 0);
            // (seen from afar, over the trees)
            g.ruban(h, h.add(0, 90, 0), 0.9 * n, 0.2, 0, 1, 1.0F, 0.24F, 0.16F, 0.30F * n, LUEUR, 0, 0);
            g.sol(c, 5.5, 1, 1, 0, n, FISSURES, 40 + a.genre(), 7);
            g.lueur(h, 4.6 + 1.1 * b, 1.0F, 0.24F, 0.14F, (0.50F + 0.25F * b) * n, 0.10F);
        }
        if (a.gardee() && n > 0.5F) {
            for (int i = 0; i < 3; i++) {
                float u = (g.t * 0.32F + i / 3.0F) % 1.0F;
                g.sol(c.add(0, 0.25 + 7 * u, 0), 3.1 + 1.4 * Mth.sin(Mth.PI * u), 1.0F, 0.45F, 0, 0.75F * Mth.sin(Mth.PI * u), ANNEAU, i * 7, 40);
            }
        }
        KharZuulScene.braises(g, c, 0.75F, n * 0.9F, a.gardee() ? 9 : 18, a.getId());
        int depuis = a.tickCount - a.touchee;
        if (depuis >= 0 && depuis < 8) {
            g.lueur(h.add(0, -2, 0), 3.4, 1.0F, 0.75F, 0.55F, 1 - depuis / 8.0F, 0.3F);
        }
        if (r > 0) {
            // it lets go: the chain runs up to the moon
            float u = KharZuulScene.doux(r);
            Vec3 d = new Vec3(lune.x, Math.max(0.30, lune.y), lune.z).normalize(), q = h.add(d.scale(210 * u * u));
            g.ruban(q, q.add(d.scale(40)), 1.4 * (1 - r), 2.4 * (1 - r), 0, 40, 1, 1, 1, 1 - r, RAYON_, 3, 0);
            g.lueur(h.add(0, -2.5, 0), 11 * (0.4 + r), 1.0F, 0.55F, 0.40F, (1 - r) * (1 - r), 0.35F);
        }
    }

    /** The door in the sky, on the side one sees it from. */
    private static void poing(KharZuulScene.Pinceau g, PoingDeVesh a, float p) {
        float k = a.porte(p), e = 2.2F, r = 4.4F * k;
        if (r < 0.05F) {
            return;
        }
        Vec3 c = a.getPosition(p).add(0, PoingDeVesh.HAUT + 0.05, 0);
        double w = e * r;
        g.quad(c.add(-w, 0, -w), c.add(w, 0, -w), c.add(w, 0, w), c.add(-w, 0, w), -e, -e, e, e, 1, 1, 0, 1, TROU, 0, 3);
        g.lueur(c.add(0, -1.5, 0), 8.5 * k, 1.0F, 0.36F, 0.16F, 0.60F * k, 0.15F);
    }
}
