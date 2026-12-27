package dev.behemothmoon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.client.HeritageClient.Encre;
import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.heritage.Heritages;
import dev.behemothmoon.heritage.Heritages.Tenue;
import dev.behemothmoon.heritage.Specialites;
import dev.behemothmoon.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * v2.38.0 - what surrounds one who wears a boss's whole suit (Alexandre, 23/12: "when you see a player with these armours, you must
 * understand that he has finished the game, that he is the boss"). Thalven: crystals that turn about him, a moon at his back, stars in his
 * wake. Korvath: the ground cracks and glows under him, his trident of fire stands at his back, embers. Ysmera: her sun at his back, three threads of
 * blood. The Lord of the Legions: fire on his shoulders, down his back and in every step. Khar'Zuul: a black sun behind his head, shards of
 * a lost world, dark ground veined with red. Calm when he stands still, it wakes as he moves. One does not see one's own round one's head
 * in first person: only the ground, and what one leaves behind.
 *
 * <p>v2.38.2 (Alexandre, 26/12): all of it hangs on the bones of the body ({@link Squelette}): crouching, running, striking, a flame stays on
 * its shoulder; the crystals turn at one same pace, whatever he does; the water no longer comes over what is behind him.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class HeritageAura {

    private static final class Etat {
        Tenue tenue;
        double elan, avant, fait;
        boolean gauche;
        long vu;
        final ArrayDeque<Vec3> sillage = new ArrayDeque<>();
    }

    /** A step left on the ground. */
    private record Pas(Vec3 at, double cap, Tenue tenue, long depuis, double pas) {
    }

    private static final Map<Integer, Etat> ETATS = new HashMap<>();
    private static final List<Pas> PAS = new ArrayList<>();
    private static final int DURE = 70, SILLAGE = 7;
    /** Auras drawn in the last frame (the CI reads it). */
    public static int auras, tenues;

    private HeritageAura() {
    }

    @SubscribeEvent
    public static void sort(ClientPlayerNetworkEvent.LoggingOut e) {
        ETATS.clear();
        PAS.clear();
        Squelette.vider();
    }

    private static Vec3 devant(double yaw) {
        double a = Math.toRadians(yaw);
        return new Vec3(-Math.sin(a), 0, Math.cos(a));
    }

    // ------------------------------------------------------------------ what is thrown, tick after tick

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        long now = mc.level.getGameTime();
        PAS.removeIf(p -> now - p.depuis > DURE || now < p.depuis - 40);
        ETATS.values().removeIf(x -> now - x.vu > 20 || now < x.vu - 40);
        if (!BMConfig.HERITAGE_AURAS.get()) {
            ETATS.clear();
            return;
        }
        RandomSource r = mc.level.random;
        double plenty = switch (mc.options.particles().get()) {
            case ALL -> 1.0;
            case DECREASED -> 0.45;
            case MINIMAL -> 0.12;
        };
        for (Player p : mc.level.players()) {
            Tenue t = p.isSpectator() || p.isInvisible() || !p.isAlive() || p.distanceToSqr(mc.player) > 72 * 72 ? null : Specialites.tenue(p);
            if (t == null) {
                continue;
            }
            Etat x = ETATS.computeIfAbsent(p.getId(), k -> new Etat());
            x.tenue = t;
            x.vu = now;
            double dx = p.getX() - p.xo, dz = p.getZ() - p.zo, dy = p.getY() - p.yo, v = Math.sqrt(dx * dx + dz * dz);
            x.avant = x.elan;
            x.elan += (Math.min(1, Math.sqrt(v * v + dy * dy) / 0.24) - x.elan) * 0.16;
            Vec3 at = p.position();
            if (x.sillage.isEmpty() || x.sillage.peekFirst().distanceToSqr(at) < 100) {
                x.sillage.addFirst(at);
            } else {
                x.sillage.clear(); // (he was somewhere else)
            }
            while (x.sillage.size() > SILLAGE) {
                x.sillage.removeLast();
            }
            x.fait += v;
            if (p.onGround() && x.fait > 0.95) {
                x.fait = 0;
                x.gauche = !x.gauche;
                double cap = v > 0.01 ? Math.toDegrees(Math.atan2(-dx, dz)) : p.getYRot();
                Vec3 f = devant(cap), side = new Vec3(-f.z, 0, f.x).scale(x.gauche ? -0.15 : 0.15);
                if (PAS.size() < 500) {
                    PAS.add(new Pas(at.add(side).add(0, 0.03, 0), cap, t, now, r.nextDouble() * 8));
                }
                if (t == Tenue.KORVATH || t == Tenue.LEGION) {
                    for (int i = 0; i < 4 * plenty; i++) {
                        mc.level.addParticle(ModParticles.BRAISE.get(), at.x + side.x, at.y + 0.1, at.z + side.z, r.nextGaussian() * 0.05, 0.08 + r.nextDouble() * 0.08, r.nextGaussian() * 0.05);
                    }
                }
            }
            boolean own = HeritageClient.premiere(p);
            Vec3 b = devant(p.yBodyRot).scale(-1);
            double n = plenty * (0.35 + 0.65 * x.elan) * (own ? 0.35 : 1);
            switch (t) {
                case THALVEN -> {
                    semer(mc, r, p, b, n * 2.2, own, new DustColorTransitionOptions(new Vector3f(0.72F, 0.40F, 1.0F), new Vector3f(0.95F, 0.90F, 1.0F), 0.9F), 0.9, 0.012);
                    semer(mc, r, p, b, n * 0.35, own, ParticleTypes.END_ROD, 0.8, 0.01);
                }
                case KORVATH -> {
                    semer(mc, r, p, b, n * 1.6, own, ModParticles.BRAISE.get(), 0.7, 0.05);
                    semer(mc, r, p, b, n * 0.14, own, ParticleTypes.LARGE_SMOKE, 0.4, 0.02);
                    semer(mc, r, p, b, n * 0.35, own, ModParticles.FORGE_SANGUINITE.get(), 0.5, 0.10);
                }
                case YSMERA -> {
                    semer(mc, r, p, b, n * 1.8, own, new DustColorTransitionOptions(new Vector3f(1.0F, 0.22F, 0.26F), new Vector3f(1.0F, 0.80F, 0.40F), 0.8F), 0.85, 0.02);
                    semer(mc, r, p, b, n * 0.5, own, ModParticles.LUEUR_SANG.get(), 0.7, 0.03);
                }
                case LEGION -> {
                    semer(mc, r, p, b, n * 1.8, own, ParticleTypes.FLAME, 0.55, 0.03);
                    semer(mc, r, p, b, n * 1.4, own, ModParticles.BRAISE.get(), 0.7, 0.07);
                    semer(mc, r, p, b, n * 0.15, own, ParticleTypes.LARGE_SMOKE, 0.4, 0.03);
                }
                case KHAR_ZUUL -> {
                    for (int i = 0; i < n * 2.4 || r.nextDouble() < n * 2.4 - i && i == (int) (n * 2.4); i++) { // (light itself falls into him)
                        double a = r.nextDouble() * Math.PI * 2, d = 1.3 + r.nextDouble() * 0.9, h = r.nextDouble() * (own ? 0.7 : 2.2);
                        Vec3 o = new Vec3(Math.cos(a) * d, h, Math.sin(a) * d), in = new Vec3(0, own ? 0.3 : 1.1, 0).subtract(o).scale(0.13);
                        mc.level.addParticle(ModParticles.ECLAT_SANG.get(), at.x + o.x, at.y + o.y, at.z + o.z, in.x + dx * 0.8, in.y, in.z + dz * 0.8);
                    }
                    semer(mc, r, p, b, n * 1.5, own, new DustColorTransitionOptions(new Vector3f(0.05F, 0.01F, 0.03F), new Vector3f(0.55F, 0.03F, 0.06F), 1.3F), 0.8, 0.02);
                }
            }
        }
    }

    /** About so many of these, round the body; for his own eyes, only behind him and near the ground. */
    private static void semer(Minecraft mc, RandomSource r, Player p, Vec3 back, double n, boolean own, ParticleOptions what, double wide, double up) {
        int k = (int) n + (r.nextDouble() < n - (int) n ? 1 : 0);
        for (int i = 0; i < k; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 0.25 + r.nextDouble() * wide, h = own ? r.nextDouble() * 0.5 : 0.1 + r.nextDouble() * 1.9;
            Vec3 q = p.position().add(Math.cos(a) * d, h, Math.sin(a) * d).add(back.scale(own ? 0.8 : 0.15));
            mc.level.addParticle(what, q.x, q.y, q.z, r.nextGaussian() * 0.01, up * (0.6 + r.nextDouble()), r.nextGaussian() * 0.01);
        }
    }

    // ------------------------------------------------------------------ what is drawn, frame after frame

    @SubscribeEvent
    public static void monde(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        auras = 0;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || ETATS.isEmpty() && PAS.isEmpty()) {
            Squelette.suivante();
            return;
        }
        float partial = e.getPartialTick();
        double now = mc.level.getGameTime() + partial;
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack ps = e.getPoseStack();
        Vec3 cam = e.getCamera().getPosition();
        Encre g = Encre.monde(buffers, ps.last().pose(), cam);
        for (Pas p : PAS) {
            if (p.at.distanceToSqr(cam) < 48 * 48) {
                pas(g, p, now - p.depuis, now);
            }
        }
        for (Map.Entry<Integer, Etat> x : ETATS.entrySet()) {
            if (mc.level.getEntity(x.getKey()) instanceof Player p && !p.isInvisible()) {
                aura(g, p, x.getValue(), partial, now);
                auras++;
            }
        }
        buffers.endBatch(Lumieres.pleine(HeritageClient.BLANC));
        g.finir(buffers, ps.last().pose(), cam, now);
        buffers.endBatch();
        tenues = Squelette.tenus;
        Squelette.suivante();
    }

    /** The body as it is drawn this instant: its axes, and its bones when they are known. */
    private record Corps(Vec3 at, Vec3 f, Vec3 r, Squelette os) {
        /** A point of a part, in the models' own measure: sixteenths, y down from the neck, his left at +x, his back at +z. */
        Vec3 os(int part, double x, double y, double z) {
            if (os != null) {
                return os.point(part, x, y, z);
            }
            double k = 0.9375 / 16;
            return at.add(r.scale(-x * k)).add(0, (24.016 - y) * k, 0).add(f.scale(-z * k));
        }

        /** A point of the cape, from its top edge. */
        Vec3 cape(double x, double y, double z) {
            double[] q = Squelette.surLaCape(os == null ? 0.1F : os.cape(), x, y, z);
            return os(Squelette.CORPS, q[0], q[1], q[2]);
        }

        /** Which way a part has its right, its top or its back. */
        Vec3 sens(int part, double x, double y, double z) {
            return os(part, x, y, z).subtract(os(part, 0, 0, 0)).normalize();
        }

        /** Up along the body, from the ground (0) to the top of the head (1): the waist, the neck, wherever they lean. */
        Vec3 axe(double k) {
            Vec3 waist = os(Squelette.CORPS, 0, 12, 0), neck = os(Squelette.CORPS, 0, 0, 0);
            return k < 0.4 ? at.lerp(waist, k / 0.4) : k < 0.76 ? waist.lerp(neck, (k - 0.4) / 0.36) : neck.lerp(os(Squelette.TETE, 0, -8, 0), (k - 0.76) / 0.24);
        }
    }

    private static void aura(Encre g, Player p, Etat x, float partial, double now) {
        double yaw = Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot), elan = Mth.lerp(partial, x.avant, x.elan), pulse = 0.5 + 0.5 * Math.sin(now * 0.12);
        Vec3 f = devant(yaw), here = p.getPosition(partial);
        boolean own = HeritageClient.premiere(p), swim = p.isFallFlying() || p.isVisuallySwimming() || p.isSleeping() || p.isPassenger();
        Squelette os = own ? null : Squelette.lire(p, g.m, g.cam, here);
        Corps c = new Corps(here.add(0, os == null && p.isCrouching() ? -0.18 : 0, 0), f, new Vec3(-f.z, 0, f.x), os);
        Vec3 ground = here.add(0, 0.025, 0);
        boolean stands = p.onGround() && !p.isInWater();
        Vec3 wind = Vec3.ZERO;
        if (x.sillage.size() > 3 && elan > 0.05) {
            Vec3[] w = x.sillage.toArray(new Vec3[0]);
            wind = w[3].subtract(w[0]);
            wind = wind.lengthSqr() < 1.0E-4 ? Vec3.ZERO : wind.normalize().scale(elan);
        }
        final int dos = Squelette.CORPS, tete = Squelette.TETE;
        if (dev.behemothmoon.fusion.Transcendance.complete(p)) {
            transcendee(g, c, ground, stands, own || swim, now, elan);
        }
        switch (x.tenue) {
            case THALVEN -> {
                sillage(g, c, x, elan, HeritageClient.VIOLET, HeritageClient.LILAS, partial, p, own);
                if (own || swim) {
                    return;
                }
                HeritageClient.croissantDeLune(g, c.os(dos, 0, -0.2, 8.9), c.sens(dos, -1, 0, 0), c.sens(dos, 0, -1, 0), 0.62, 0.75 + 0.25 * elan, now * 0.6);
                Vec3 waist = c.os(dos, 0, 8, 0);
                g.plein = true;
                for (int i = 0; i < 6; i++) {
                    double a = now * 0.05 + i * Math.PI / 3, h = 0.06 + 0.32 * Math.sin(now * 0.07 + i * 2.1);
                    cristal(g, waist.add(Math.cos(a) * 0.98, h, Math.sin(a) * 0.98), 0.065, 0.17, now * 0.08 + i, HeritageClient.VIOLET, 0xF4E8FF);
                }
                g.plein = false;
            }
            case KORVATH -> {
                if (stands) {
                    fissures(g, ground, 10, 0.35, 1.25 + 0.25 * pulse, now, 0.55 + 0.45 * pulse, HeritageClient.FEU, HeritageClient.BRAISE, p.getId());
                }
                if (own || swim) {
                    return;
                }
                Vec3 up = HeritageClient.Y.add(wind.scale(0.9));
                for (int s = -1; s <= 1; s += 2) { // (on the pauldrons, that hang on the arms)
                    int bras = s < 0 ? Squelette.BRAS_D : Squelette.BRAS_G;
                    g.langue(c.os(bras, 5.6 * s, 0.4, 0.6), up, 0.27, 0.36 + 0.30 * elan, Flammes.FEU, s * 2.3, 1);
                    g.langue(c.os(bras, 8.2 * s, 1.2, -0.4), up, 0.21, 0.26 + 0.24 * elan, Flammes.FEU, s * 3.7 + 1, 1);
                }
                // his trident, planted at his back: one of its points is 0.47 of the body's
                double k = 0.47;
                Vec3 foot = c.os(dos, 0, 9.5, 8.6), tx = c.os(dos, -k, 9.5, 8.6).subtract(foot), ty = c.os(dos, 0, 9.5 - k, 8.6).subtract(foot), tz = c.os(dos, 0, 9.5, 8.6 + k).subtract(foot);
                g.tridents.add(new Flammes.Trident(foot, tx, ty, tz, 1));
                Vec3 lick = ty.normalize().add(wind.scale(0.8));
                for (int s = -1; s <= 1; s++) { // (its three points burn)
                    Vec3 tip = foot.add(tx.scale(17.6 * s)).add(ty.scale(s == 0 ? 57.5 : 53));
                    g.langue(tip, lick, 0.20, (s == 0 ? 0.40 : 0.32) + 0.06 * Math.sin(now * 0.21 + s * 2) + 0.22 * elan, Flammes.FEU, s * 2.9 + 5, 1);
                }
                for (int s = -1; s <= 1; s += 2) {
                    g.langue(foot.add(tx.scale(8.5 * s)).add(ty.scale(29)), lick, 0.17, 0.24 + 0.05 * Math.sin(now * 0.17 + s) + 0.14 * elan, Flammes.FEU, s * 1.7 + 9, 1);
                }
            }
            case YSMERA -> {
                sillage(g, c, x, elan, HeritageClient.SANG, HeritageClient.OR, partial, p, own);
                if (own || swim) {
                    return;
                }
                Vec3 o = c.os(dos, 0, -0.7, 8.5), sx = c.sens(dos, -1, 0, 0), sy = c.sens(dos, 0, -1, 0);
                HeritageClient.sceau(g, o, sx, sy, 0.58, now * 0.5, 1);
                for (int i = 0; i < 12; i++) {
                    double a = i * Math.PI / 6 - now * 0.025;
                    Vec3 d = sx.scale(Math.cos(a)).add(sy.scale(Math.sin(a)));
                    g.langue(o.add(d.scale(0.60)), d.add(wind.scale(0.4)), 0.20, 0.26 + 0.06 * Math.sin(now * 0.2 + i * 2) + 0.16 * elan, Flammes.RUBIS, i * 1.7, 0.95);
                }
                for (int j = 0; j < 3; j++) {
                    Vec3 was = null;
                    for (int i = 0; i <= 22; i++) {
                        double s = i / 22.0, a = now * 0.07 + j * 2.094 + s * 4.6, r = 0.62 + 0.10 * Math.sin(now * 0.05 + s * 6 + j);
                        Vec3 q = c.axe(0.05 + 0.95 * s).add(Math.cos(a) * r, 0, Math.sin(a) * r);
                        if (was != null) {
                            double k = Math.sin(Math.PI * s);
                            g.bande(was, q, 0.022 * k + 0.004, 0.022 * k + 0.004, HeritageClient.SANG, 0.9 * k);
                            g.bande(was, q, 0.008, 0.008, HeritageClient.ROSE, k);
                        }
                        was = q;
                    }
                }
            }
            case LEGION -> {
                sillage(g, c, x, elan, HeritageClient.SANG, HeritageClient.FEU, partial, p, own);
                if (own || swim) {
                    return;
                }
                Vec3 up = HeritageClient.Y.add(wind.scale(1.0));
                boolean dragon = !(p.getMainHandItem().is(Heritages.objet("legion_dragon")) || p.getOffhandItem().is(Heritages.objet("legion_dragon")));
                for (int s = -1; s <= 1; s += 2) { // the shoulders: on the pauldron, or on the dragon's head that lies on the left one
                    int bras = s < 0 ? Squelette.BRAS_D : Squelette.BRAS_G;
                    double lift = s > 0 && dragon ? -1.9 : 0;
                    for (int i = 0; i < 3; i++) {
                        g.langue(c.os(bras, (5.0 + 2.0 * i) * s, 0.4 + (lift < 0 ? 0 : 0.35 * i) + lift, i == 1 ? 1.2 : -0.2), up, 0.30 - 0.03 * i, 0.50 - 0.06 * i + 0.34 * elan, Flammes.FEU, i * 2.7 + s, 1);
                    }
                }
                for (int i = 0; i < 7; i++) { // along the hem of the cape, and half-way up it
                    double k = i / 6.0 - 0.5;
                    g.langue(c.cape(k * 8.6, 22.6 + 0.6 * Math.cos(i * 3), 2.6), up, 0.28, 0.42 + 0.12 * Math.sin(i * 5) + 0.30 * elan, Flammes.FEU, i * 1.9, 1);
                    if (i % 2 == 0) {
                        g.langue(c.cape(k * 7.4, 11.5, 1.45), up, 0.24, 0.40 + 0.22 * elan, Flammes.FEU, i * 2.9 + 1, 1);
                    }
                }
                Vec3 crown = c.sens(tete, 0, -1, 0).add(wind);
                for (int i = -1; i <= 1; i++) { // between the horns, out of the helmet itself
                    g.langue(c.os(tete, 2.5 * i, -8.1, 0.3), crown, 0.24, (i == 0 ? 0.52 : 0.38) + 0.22 * elan, Flammes.FEU, i * 2.2 + 3, 1);
                }
            }
            case KHAR_ZUUL -> {
                double beat = Math.pow(Math.max(0, Math.sin(now * Math.PI / 20)), 6);
                if (stands) {
                    for (int i = 0; i < 28; i++) { // (the light goes out under him)
                        double a = i * Math.PI / 14, b = (i + 1) * Math.PI / 14, r = 1.55;
                        g.nappe(ground, ground, ground.add(Math.cos(b) * r, 0, Math.sin(b) * r), ground.add(Math.cos(a) * r, 0, Math.sin(a) * r), HeritageClient.NOIR, 0.85, HeritageClient.NOIR, 0);
                    }
                    fissures(g, ground.add(0, 0.012, 0), 9, 0.2, 1.45 + 0.35 * beat, now, 0.45 + 0.55 * beat, HeritageClient.SANG, HeritageClient.RUBIS, p.getId() + 3);
                }
                sillage(g, c, x, elan, HeritageClient.NOIR, HeritageClient.SANG, partial, p, own);
                if (own || swim) {
                    return;
                }
                // the black sun, behind the ring of his helmet: they turn together
                Vec3 o = c.os(tete, 0, -6.2, 7.9), sx = c.sens(tete, -1, 0, 0), sy = c.sens(tete, 0, -1, 0);
                double r = 0.46 + 0.03 * beat;
                g.plein = true;
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI / 12, b = (i + 1) * Math.PI / 12;
                    Vec3 p1 = o.add(sx.scale(Math.cos(a) * r)).add(sy.scale(Math.sin(a) * r)), p2 = o.add(sx.scale(Math.cos(b) * r)).add(sy.scale(Math.sin(b) * r));
                    g.nappe(o, o, p2, p1, 0x030103, 1, 0x0A0206, 1);
                }
                Vec3 sz = c.sens(tete, 0, 0, 1);
                for (int j = -1; j <= 1; j += 2) { // (one on each face, a hair before the disc)
                    g.anneau(o.add(sz.scale(0.008 * j)), sx, sy, r, 0.034 + 0.022 * beat, 0xFF4A3A, 1);
                }
                for (int i = 0; i < 16; i++) {
                    double a = i * Math.PI / 8 + now * 0.012;
                    Vec3 d = sx.scale(Math.cos(a)).add(sy.scale(Math.sin(a)));
                    g.langue(o.add(d.scale(r - 0.02)), d.add(wind.scale(0.5)), 0.24, 0.30 + 0.10 * Math.sin(now * 0.16 + i * 2.3) + 0.14 * beat + 0.2 * elan, Flammes.NOIR, i * 2.1, 1);
                }
                Vec3 waist = c.os(dos, 0, 8, 0);
                for (int i = 0; i < 7; i++) {
                    double a = -now * 0.035 + i * 0.8976, h = 0.11 + 0.55 * Math.sin(now * 0.045 + i * 1.7), d = 1.12 + 0.12 * Math.sin(i * 4.0);
                    cristal(g, waist.add(Math.cos(a) * d, h, Math.sin(a) * d), 0.09 + 0.03 * (i % 3), 0.15 + 0.04 * (i % 2), now * 0.03 + i * 2, 0x0C0409, 0xD01820);
                }
                g.plein = false;
            }
        }
    }

    /** The five arts, in the order of their bosses: Thalven, Korvath, Ysmera, the Legion, Khar'Zuul. */
    private static final int[] ARTS = {0xB060FF, 0xFFB43C, 0xFF3A4C, 0xFF6A1E, 0x3CE0D0};

    /** v2.44.0 - a transcended suit: a ring of five colours round his feet, and five crystals that turn about him, far out. */
    private static void transcendee(Encre g, Corps c, Vec3 ground, boolean stands, boolean near, double now, double elan) {
        double turn = now * 0.03;
        if (stands) {
            Vec3 o = ground.add(0, 0.02, 0);
            for (int i = 0; i < 5; i++) {
                for (int j = 0; j < 9; j++) {
                    double a = turn + (i + j / 10.0) * Math.PI * 2 / 5, b = turn + (i + (j + 1) / 10.0) * Math.PI * 2 / 5, r = 1.52 + 0.06 * Math.sin(now * 0.08 + i);
                    ruban(g, o, a, b, r, r + 0.07, ARTS[i], 0.9, 0.9);
                    ruban(g, o, a, b, r + 0.07, r + 0.42, ARTS[i], 0.35, 0);
                }
            }
        }
        if (near) {
            return;
        }
        Vec3 heart = c.os(Squelette.CORPS, 0, 3, 0);
        for (int i = 0; i < 5; i++) {
            double a = -turn * 1.6 + i * Math.PI * 2 / 5, r = 1.42 + 0.12 * elan, h = 0.42 * Math.sin(now * 0.05 + i * 1.257);
            Vec3 at = heart.add(Math.cos(a) * r, h, Math.sin(a) * r);
            g.plein = true;
            cristal(g, at, 0.075, 0.20, now * 0.06 + i, ARTS[i], 0xFFFFFF);
            g.plein = false;
            Vec3 was = at;
            for (int j = 1; j <= 6; j++) { // (what it leaves behind it)
                double b = a + j * 0.09, k = 1 - j / 7.0;
                Vec3 q = heart.add(Math.cos(b) * r, 0.42 * Math.sin(now * 0.05 + i * 1.257 - 0.09 * j), Math.sin(b) * r);
                g.bande(was, q, 0.045 * (k + 1 / 7.0), 0.045 * k, ARTS[i], 0.75 * k);
                was = q;
            }
        }
    }

    /** A piece of a ring laid on the ground, seen from above. */
    private static void ruban(Encre g, Vec3 o, double a, double b, double in, double out, int c, double k0, double k1) {
        g.nappe(o.add(Math.cos(b) * in, 0, Math.sin(b) * in), o.add(Math.cos(a) * in, 0, Math.sin(a) * in), o.add(Math.cos(a) * out, 0, Math.sin(a) * out), o.add(Math.cos(b) * out, 0, Math.sin(b) * out), c, k0, c, k1);
    }

    /** Two ribbons behind one who runs. */
    private static void sillage(Encre g, Corps c, Etat x, double elan, int edge, int heart, float partial, Player p, boolean own) {
        if (elan < 0.18 || x.sillage.size() < 3 || own) {
            return;
        }
        double k = Math.min(1, (elan - 0.18) * 1.6);
        for (int s = -1; s <= 1; s += 2) {
            Vec3 was = null;
            int i = 0;
            double before = 0;
            for (Vec3 q : x.sillage) {
                double f = (double) i / (SILLAGE - 1), w = 0.17 * (1 - f) * k;
                Vec3 at = (i == 0 ? p.getPosition(partial) : q).add(c.r.scale(0.36 * s * (1 - 0.3 * f))).add(0, (p.isCrouching() ? 1.10 : 1.30) - 0.35 * f + 0.06 * Math.sin(i * 0.9 + p.tickCount * 0.3 + s), 0).add(c.f.scale(i == 0 ? -0.18 : 0));
                if (was != null) {
                    Vec3 u = new Vec3(0, 1, 0);
                    double k0 = 0.62 * k * Math.pow(1 - before, 1.5), k1 = 0.62 * k * Math.pow(1 - f, 1.5), w0 = 0.17 * (1 - before) * k;
                    g.nappe(was.subtract(u.scale(w0)), was.add(u.scale(w0)), at.add(u.scale(w)), at.subtract(u.scale(w)), edge, k0, edge, k1);
                    g.bande(was, at, 0.03 * (1 - before), 0.03 * (1 - f), heart, k1);
                }
                was = at;
                before = f;
                i++;
            }
        }
    }

    /** Cracks full of fire in the ground, from r0 to r1. */
    private static void fissures(Encre g, Vec3 o, int n, double r0, double r1, double now, double k, int edge, int heart, int seed) {
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + 0.5 * Math.sin(seed * 7 + i * 13), end = r0 + (r1 - r0) * (0.65 + 0.35 * Math.sin(i * 17 + seed));
            Vec3 p = o.add(Math.cos(a) * r0, 0, Math.sin(a) * r0);
            for (int j = 1; j <= 4; j++) {
                double b = a + 0.20 * Math.sin(j * 19 + i * 11 + seed), d = r0 + (end - r0) * j / 4, w = 0.050 * (5 - j) / 4, w0 = 0.050 * (6 - j) / 4;
                Vec3 q = o.add(Math.cos(b) * d, 0, Math.sin(b) * d), s = new Vec3(-Math.sin(b), 0, Math.cos(b));
                g.nappe(p.subtract(s.scale(w0)), p.add(s.scale(w0)), q.add(s.scale(w)), q.subtract(s.scale(w)), edge, 0.95 * k, edge, 0.8 * k);
                Vec3 up = new Vec3(0, 0.006, 0);
                g.nappe(p.subtract(s.scale(w0 * 0.4)).add(up), p.add(s.scale(w0 * 0.4)).add(up), q.add(s.scale(w * 0.4)).add(up), q.subtract(s.scale(w * 0.4)).add(up), heart, k, heart, k);
                p = q;
            }
        }
    }

    /** Eight faces, a point above and one below. */
    private static void cristal(Encre g, Vec3 o, double w, double h, double turn, int edge, int light) {
        Vec3 top = o.add(0, h, 0), low = o.add(0, -h, 0);
        for (int i = 0; i < 4; i++) {
            double a = turn + i * Math.PI / 2, b = a + Math.PI / 2;
            Vec3 p = o.add(Math.cos(a) * w, 0, Math.sin(a) * w), q = o.add(Math.cos(b) * w, 0, Math.sin(b) * w);
            g.nappe(p, q, top, top, edge, 1, i % 2 == 0 ? light : edge, 1);
            g.nappe(q, p, low, low, edge, 1, i % 2 == 0 ? edge : light, 1);
        }
    }

    // ------------------------------------------------------------------ the steps

    private static void pas(Encre g, Pas p, double age, double now) {
        double k = Math.min(1, age / 2) * (1 - Mth.clamp((age - 20) / (DURE - 20), 0, 1));
        if (k <= 0.01) {
            return;
        }
        Vec3 f = devant(p.cap), r = new Vec3(-f.z, 0, f.x);
        switch (p.tenue) {
            case THALVEN -> {
                g.arc(p.at, f, r, 0.24, -2.2, 2.2, 0.12, HeritageClient.VIOLET, 0.7 * k, 0xF0E0FF, 0.95 * k, true);
                Vec3 o = p.at.add(f.scale(0.06));
                g.nappe(o.subtract(r.scale(0.03)), o.subtract(f.scale(0.06)), o.add(r.scale(0.03)), o.add(f.scale(0.06)), HeritageClient.OR, k, HeritageClient.OR, k);
            }
            case KORVATH -> fissures(g, p.at, 6, 0.04, 0.42, now, k, HeritageClient.FEU, HeritageClient.BRAISE, (int) (p.pas * 9));
            case YSMERA -> HeritageClient.sceau(g, p.at, r, f, 0.20, p.pas * 9 + now * 0.4, 0.9 * k);
            case LEGION -> {
                fissures(g, p.at, 4, 0.02, 0.26, now, 0.8 * k, HeritageClient.SANG, HeritageClient.FEU, (int) (p.pas * 9));
                double h = 1 - Mth.clamp(age / 46, 0, 1);
                g.langue(p.at, HeritageClient.Y, 0.34, 0.62 * h, Flammes.FEU, p.pas, Math.min(1, h * 2));
                g.langue(p.at.add(f.scale(0.10)).add(r.scale(0.06)), HeritageClient.Y, 0.24, 0.40 * h, Flammes.FEU, p.pas + 3, Math.min(1, h * 2));
            }
            case KHAR_ZUUL -> {
                g.anneau(p.at, r, f, 0.12, 0.22, HeritageClient.NOIR, 0.8 * k);
                fissures(g, p.at.add(0, 0.008, 0), 7, 0.03, 0.46, now, k, HeritageClient.SANG, HeritageClient.RUBIS, (int) (p.pas * 9));
                double h = 1 - Mth.clamp(age / 34, 0, 1);
                g.langue(p.at, HeritageClient.Y, 0.30, 0.48 * h, Flammes.NOIR, p.pas, Math.min(1, h * 2));
            }
        }
    }
}
