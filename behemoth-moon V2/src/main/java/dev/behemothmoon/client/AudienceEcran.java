package dev.behemothmoon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.kharzuul.Audience;
import dev.behemothmoon.kharzuul.KharZuul;
import dev.behemothmoon.kharzuul.Paroles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Face to face with Khar'Zuul: the world stays, two black bands close on it, the eyes go to his face, his words come one
 * letter after the other, then the answers. Nothing is paused.
 */
public final class AudienceEcran extends Screen {

    private static final float LETTRES = 34.0F;

    private final int roi;
    private String noeud = "";
    private String texte = "";
    private List<String> choix = List.of();
    private float dit, bandes, attente;
    private boolean fini;
    private int vise = -1;
    private long avant;
    /** He rises: there is nothing to answer any more, only to look. */
    private boolean leve;
    private float depuis;
    private int lignes;
    private KharZuulCamera.Plan plan;
    private float vie = -1;

    private AudienceEcran(int roi) {
        super(Component.translatable("entity.behemothmoon.khar_zuul"));
        this.roi = roi;
        avant = System.nanoTime();
    }

    public static void recevoir(Audience.Parole m) {
        Minecraft mc = Minecraft.getInstance();
        AudienceEcran e = mc.screen instanceof AudienceEcran x && x.roi == m.roi() ? x : null;
        if (m.genre() == 4) {
            AdieuHud.entendre(m.noeud());
            return;
        }
        if (m.genre() == 2) {
            if (e != null) {
                e.fini = true;
                mc.setScreen(null);
            }
            return;
        }
        if (e == null) {
            if (mc.player == null || !mc.player.isAlive()) {
                return;
            }
            e = new AudienceEcran(m.roi());
            mc.setScreen(e);
        }
        if (m.genre() == 3) {
            e.leve = true;
            e.vie = mcVie();
            e.noeud = "";
            e.choix = List.of();
            return;
        }
        if (m.genre() == 1 && !m.noeud().equals(e.noeud)) {
            e.noeud = m.noeud();
            e.texte = Component.translatable(Paroles.PREFIXE + "trone." + m.noeud()).getString();
            e.choix = m.choix();
            e.dit = 0;
            e.attente = 0;
            e.vise = -1;
            e.depuis = 0;
            e.lignes++;
        }
    }

    private static float mcVie() {
        var p = Minecraft.getInstance().player;
        return p == null ? 0 : p.getHealth();
    }

    private boolean ecrit() {
        return dit >= texte.length();
    }

    // ------------------------------------------------------------------ what is drawn

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        long now = System.nanoTime();
        float dt = Math.min(0.1F, (now - avant) / 1.0E9F);
        avant = now;
        bandes += (1 - bandes) * (1 - (float) Math.exp(-dt * 4.0F));
        if (!noeud.isEmpty()) {
            // he breathes at the end of a sentence
            int i = Mth.clamp((int) dit, 0, Math.max(0, texte.length() - 1));
            char c = texte.isEmpty() || dit < 1 ? 'a' : texte.charAt(Math.max(0, i - 1));
            dit += dt * LETTRES * (".!?…".indexOf(c) >= 0 ? 0.16F : ",;:".indexOf(c) >= 0 ? 0.35F : 1.0F);
            attente += ecrit() ? dt : 0;
        }
        regarder(dt);
        depuis += dt;
        filmer();
        int h = (int) (height * 0.105F * bandes);
        g.fill(0, 0, width, h, 0xFF000000);
        int bas = (int) (height * 0.42F * bandes);
        g.fillGradient(0, height - bas - 24, width, height - h, 0x00000000, 0xC8000000);
        g.fill(0, height - h, width, height, 0xFF000000);
        if (noeud.isEmpty()) {
            return;
        }
        RenderSystem.enableBlend();
        int large = Math.min(width - 60, 380), n = font.split(Component.literal(texte), large).size();
        while (n > 1 && large > 90 && font.split(Component.literal(texte), large - 8).size() == n) {
            large -= 8; // (lines of the same length, no word left alone)
        }
        // the words above the answers, never under them
        int y = Math.min((int) (height * 0.645F), hautDesChoix() - 23 - n * 11);
        String nom = "KHAR'ZUUL";
        int cx = width / 2, ln = font.width(nom) / 2;
        g.drawString(font, nom, cx - ln, y, 0xFFE7A24A, true);
        g.fillGradient(cx - ln - 46, y + 4, cx - ln - 8, y + 5, 0xFF8E1420, 0xFF8E1420);
        g.fillGradient(cx + ln + 8, y + 4, cx + ln + 46, y + 5, 0xFF8E1420, 0xFF8E1420);
        y += 15;
        int reste = (int) dit;
        for (FormattedCharSequence l : font.split(Component.literal(texte), large)) {
            StringBuilder b = new StringBuilder();
            l.accept((p, s, cp) -> {
                b.appendCodePoint(cp);
                return true;
            });
            String s = b.toString();
            if (reste <= 0) {
                break;
            }
            g.drawString(font, s.substring(0, Math.min(s.length(), reste)), cx - font.width(s) / 2, y, 0xFFF3E6D6, true);
            reste -= s.length() + 1;
            y += 11;
        }
        if (!ecrit()) {
            return;
        }
        float a = Mth.clamp(attente * 3.0F, 0, 1);
        int al = Math.max(8, (int) (255 * a)) << 24;
        if (choix.isEmpty()) {
            if ((now / 500_000_000L) % 2 == 0 || attente < 0.5F) {
                g.drawString(font, "▼", cx - font.width("▼") / 2, y + 5, al | 0xB9823E, false);
            }
            return;
        }
        int ligne = ligne(), haut = hautDesChoix();
        for (int i = 0; i < choix.size(); i++) {
            String s = Component.translatable(Paroles.PREFIXE + "trone.choix." + choix.get(i)).getString();
            int w = font.width(s) / 2, yy = haut + i * ligne;
            if (my >= yy - 3 && my < yy + ligne - 3 && Math.abs(mx - cx) < Math.max(w + 24, 110) && (vise != i)) {
                vise = i;
            }
            boolean la = vise == i;
            if (la) {
                g.fillGradient(cx - w - 22, yy - 3, cx + w + 22, yy + 11, 0x60A01822, 0x30400810);
                g.fill(cx - w - 22, yy - 3, cx - w - 21, yy + 11, 0xFFE7A24A);
                g.fill(cx + w + 21, yy - 3, cx + w + 22, yy + 11, 0xFFE7A24A);
            }
            g.drawString(font, s, cx - w, yy, al | (la ? 0xFFE3B0 : 0xBFB2A6), true);
        }
        RenderSystem.disableBlend();
    }

    private KharZuul roi() {
        var l = Minecraft.getInstance().level;
        return l != null && l.getEntity(roi) instanceof KharZuul k ? k : null;
    }

    private static final KharZuulCamera.Plan[] PLANS = {KharZuulCamera.Plan.DRONE, KharZuulCamera.Plan.EPAULE_JOUEUR, KharZuulCamera.Plan.VISAGE, KharZuulCamera.Plan.EPAULE_ROI};

    /** Which way the scene is seen now: a cut at each thing he says, his face when it matters, your eyes when he leans over you. */
    private void filmer() {
        KharZuul k = roi();
        if (k == null || fini) {
            return;
        }
        String c = k.clip().startsWith(KharZuul.PRE) ? k.clip().substring(KharZuul.PRE.length()) : "";
        float t = ((int) k.level().getGameTime() - k.clipStart()) / 20.0F;
        KharZuulCamera.Plan p;
        if (c.startsWith("trone_leve")) {
            boolean vite = c.endsWith("vite");
            float fin = k.species().duration(k.clip());
            p = vite ? t < 1.7F ? KharZuulCamera.Plan.REVEIL : t < 4.7F ? KharZuulCamera.Plan.DEBOUT : t < 6.9F ? KharZuulCamera.Plan.DESCEND : t < fin - 1.1F ? KharZuulCamera.Plan.FACE : KharZuulCamera.Plan.YEUX
                    : t < 2.9F ? KharZuulCamera.Plan.ETOILE : t < 5.3F ? KharZuulCamera.Plan.REVEIL : t < 8.7F ? KharZuulCamera.Plan.DEBOUT : t < 11.0F ? KharZuulCamera.Plan.DESCEND : t < fin - 1.1F ? KharZuulCamera.Plan.FACE : KharZuulCamera.Plan.YEUX;
            var j = Minecraft.getInstance().player;
            if (t >= fin - 0.05F || j != null && vie >= 0 && j.getHealth() < vie - 0.1F) {
                fini = true;
                Minecraft.getInstance().setScreen(null);
                return;
            }
        } else if (leve) {
            var j = Minecraft.getInstance().player;
            // (his answer is on its way; or it is over already)
            if (j == null || !c.startsWith("trone_")) {
                fini = true;
                Minecraft.getInstance().setScreen(null);
            }
            return;
        } else if (c.startsWith("trone_menace")) {
            p = KharZuulCamera.Plan.YEUX;
        } else if (c.equals("trone_geste")) {
            p = KharZuulCamera.Plan.AERIEN;
        } else if (noeud.isEmpty() || c.equals("trone_eveil")) {
            p = KharZuulCamera.Plan.DRONE;
        } else if (c.equals("trone_recule")) {
            p = KharZuulCamera.Plan.EPAULE_JOUEUR;
        } else {
            // a long line is cut in two; what must be answered is seen from the air, where nothing hurries
            int n = lignes - 1 + (depuis > 6.5F ? 1 : 0);
            p = !choix.isEmpty() && depuis > 6.5F ? KharZuulCamera.Plan.DRONE : PLANS[Math.floorMod(n, PLANS.length)];
        }
        if (p != plan) {
            plan = p;
            KharZuulCamera.filmer(roi, p);
        }
    }

    private int ligne() {
        return 15;
    }

    private int hautDesChoix() {
        return height - (int) (height * 0.105F) - 6 - Math.max(choix.size(), 1) * ligne();
    }

    private Vec3 visage() {
        var l = Minecraft.getInstance().level;
        return l != null && l.getEntity(roi) instanceof KharZuul k ? k.visage() : null;
    }

    /** The eyes go to his face, slowly. */
    private void regarder(float dt) {
        var p = Minecraft.getInstance().player;
        Vec3 v = visage();
        if (p == null || v == null) {
            return;
        }
        Vec3 d = v.subtract(p.getEyePosition(1.0F));
        float yaw = (float) Math.toDegrees(Mth.atan2(d.z, d.x)) - 90, pitch = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())) + 9; // (his face above the words)
        float k = 1 - (float) Math.exp(-dt * 3.2F);
        p.setYRot(p.getYRot() + Mth.wrapDegrees(yaw - p.getYRot()) * k);
        p.setXRot(Mth.clamp(p.getXRot() + (pitch - p.getXRot()) * k, -88, 88));
        p.yRotO = p.getYRot();
        p.xRotO = p.getXRot();
        p.yHeadRot = p.getYRot();
    }

    // ------------------------------------------------------------------ what the player does

    private void suite() {
        if (noeud.isEmpty()) {
            return;
        }
        if (!ecrit()) {
            dit = texte.length();
        } else if (choix.isEmpty()) {
            Audience.envoyer(roi, noeud, 0);
        }
    }

    private void prendre(int i) {
        if (!noeud.isEmpty() && ecrit() && attente > 0.12F && i >= 0 && i < choix.size()) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.DEEPSLATE_BRICKS_HIT, 0.7F, 0.9F));
            Audience.envoyer(roi, noeud, i);
        }
    }

    /** Watching him rise is not an obligation. */
    private boolean passer() {
        if (leve && !fini) {
            fini = true;
            Minecraft.getInstance().setScreen(null);
        }
        return leve;
    }

    @Override
    public boolean mouseClicked(double x, double y, int b) {
        if (leve) {
            return true;
        }
        if (b == 0) {
            if (!ecrit() || choix.isEmpty()) {
                suite();
            } else {
                int i = Mth.floor((y - hautDesChoix() + 3) / ligne());
                if (i >= 0 && i < choix.size()) {
                    prendre(i);
                }
            }
            return true;
        }
        return super.mouseClicked(x, y, b);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mod) {
        if (leve) {
            return key != GLFW.GLFW_KEY_SPACE && key != GLFW.GLFW_KEY_ENTER && key != GLFW.GLFW_KEY_ESCAPE || passer();
        }
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_4 && !choix.isEmpty()) {
            if (ecrit()) {
                prendre(key - GLFW.GLFW_KEY_1);
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN) {
            if (!choix.isEmpty()) {
                vise = Math.floorMod((vise < 0 ? key == GLFW.GLFW_KEY_DOWN ? -1 : 0 : vise) + (key == GLFW.GLFW_KEY_DOWN ? 1 : -1), choix.size());
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER) {
            if (!ecrit() || choix.isEmpty()) {
                suite();
            } else {
                prendre(vise);
            }
            return true;
        }
        return super.keyPressed(key, scan, mod);
    }

    /** Whatever closes it but him: the player turns his back. */
    @Override
    public void removed() {
        KharZuulCamera.rendre();
        if (!fini) {
            fini = true;
            if (leve) {
                return;
            }
            Audience.envoyer(roi, noeud, -1);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** For the pictures taken by the build machine. */
    public void toutDire(int choisi) {
        dit = texte.length();
        attente = 1;
        vise = choisi;
        bandes = 1;
    }

    @Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
    public static final class Regard {
        @SubscribeEvent
        public static void champ(ViewportEvent.ComputeFov e) {
            if (Minecraft.getInstance().screen instanceof AudienceEcran a) {
                if (!KharZuulCamera.active()) {
                    e.setFOV(e.getFOV() * (1 - 0.30 * a.bandes));
                }
            }
        }

        @SubscribeEvent
        public static void cacher(RenderGuiOverlayEvent.Pre e) {
            if (Minecraft.getInstance().screen instanceof AudienceEcran) {
                e.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void main(RenderHandEvent e) {
            if (Minecraft.getInstance().screen instanceof AudienceEcran) {
                e.setCanceled(true);
            }
        }
    }
}
