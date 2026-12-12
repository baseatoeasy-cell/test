package dev.behemothmoon.creature;

import dev.behemothmoon.registry.ModParticles;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** v2.26.0 - Ysmera's blood magic and the shield's sparks, sent from the server (drawn by client/BloodMagic). */
public final class BloodFx {

    private BloodFx() {
    }

    /** One particle carrying its own data in the three speeds. */
    static void one(ServerLevel l, SimpleParticleType t, Vec3 p, double a, double b, double c) {
        l.sendParticles(t, p.x, p.y, p.z, 0, a, b, c, 1.0);
    }

    /** n particles with random speeds around p. */
    static void burst(ServerLevel l, SimpleParticleType t, Vec3 p, int n, double spread, double speed) {
        l.sendParticles(t, p.x, p.y, p.z, n, spread, spread, spread, speed);
    }

    /** The seal drawn on the ground: it bursts in 'ticks'. */
    public static void seal(ServerLevel l, Vec3 at, float radius, int ticks) {
        one(l, ModParticles.SCEAU_SANG.get(), at, radius, ticks, 0);
    }

    /** While it is drawn: runes rise from its edge, embers from its heart. */
    public static void sealDrawing(ServerLevel l, Vec3 at, float radius, RandomSource r) {
        double a = r.nextDouble() * Math.PI * 2;
        Vec3 p = at.add(Math.cos(a) * radius * 0.85, 0.15, Math.sin(a) * radius * 0.85);
        one(l, ModParticles.RUNE_SANG.get(), p, 0, 0.035, 0);
        one(l, ModParticles.LUEUR_SANG.get(), at.add((r.nextDouble() - 0.5) * radius, 0.1, (r.nextDouble() - 0.5) * radius), 0, 0.06, 0);
    }

    /** The seal bursts: a ring runs out, a column of blood-light goes up, sparks fly. */
    public static void sealBurst(ServerLevel l, Vec3 at, float radius) {
        one(l, ModParticles.ANNEAU_SANG.get(), at, radius * 1.6, 12, 0);
        one(l, ModParticles.ANNEAU_SANG.get(), at.add(0, 0.4, 0), radius * 1.1, 9, 0);
        for (int i = 0; i < 18; i++) {
            double a = i / 18.0 * Math.PI * 2;
            one(l, ModParticles.LUEUR_SANG.get(), at.add(Math.cos(a) * radius * 0.6, 0.2, Math.sin(a) * radius * 0.6), Math.cos(a) * 0.04, 0.25 + (i % 3) * 0.08, Math.sin(a) * 0.04);
        }
        burst(l, ModParticles.ECLAT_SANG.get(), at.add(0, 0.6, 0), 30, radius * 0.35, 0.25);
        burst(l, ModParticles.RUNE_SANG.get(), at.add(0, 0.8, 0), 8, radius * 0.4, 0.05);
    }

    /** The beam from the palm (each tick while it lasts): the ribbon, the palm's glow, the splash where it lands. */
    public static void beam(ServerLevel l, Vec3 from, Vec3 to, RandomSource r) {
        one(l, ModParticles.RAYON_SANG.get(), from, to.x - from.x, to.y - from.y, to.z - from.z);
        one(l, ModParticles.LUEUR_SANG.get(), from, 0, 0.01, 0);
        burst(l, ModParticles.ECLAT_SANG.get(), to, 2, 0.15, 0.12);
        if (r.nextInt(3) == 0) {
            Vec3 d = to.subtract(from);
            Vec3 p = from.add(d.scale(r.nextDouble()));
            one(l, ModParticles.LUEUR_SANG.get(), p, (r.nextDouble() - 0.5) * 0.05, 0.03, (r.nextDouble() - 0.5) * 0.05);
        }
    }

    /** The Graveur's reinforcement: runes spiral up around the ally, a ring at its feet. */
    public static void aura(ServerLevel l, LivingEntity e) {
        Vec3 base = e.position();
        float w = e.getBbWidth() * 0.75F + 0.3F;
        for (int i = 0; i < 14; i++) {
            double a = i / 14.0 * Math.PI * 4;
            double h = i / 14.0 * e.getBbHeight();
            one(l, ModParticles.RUNE_SANG.get(), base.add(Math.cos(a) * w, h, Math.sin(a) * w), -Math.sin(a) * 0.03, 0.05, Math.cos(a) * 0.03);
        }
        one(l, ModParticles.ANNEAU_SANG.get(), base, w * 2.2, 14, 0);
        burst(l, ModParticles.LUEUR_SANG.get(), base.add(0, e.getBbHeight() * 0.5, 0), 16, w * 0.6, 0.04);
    }

    /** The Aiguilleur goes: the blood-light falls into it, then it is not there. */
    public static void vanish(ServerLevel l, Vec3 feet, RandomSource r) {
        Vec3 c = feet.add(0, 1.0, 0);
        for (int i = 0; i < 20; i++) {
            double a = r.nextDouble() * Math.PI * 2, b = (r.nextDouble() - 0.5) * Math.PI;
            Vec3 o = new Vec3(Math.cos(a) * Math.cos(b), Math.sin(b), Math.sin(a) * Math.cos(b)).scale(1.4);
            one(l, ModParticles.LUEUR_SANG.get(), c.add(o), -o.x * 0.16, -o.y * 0.16, -o.z * 0.16);
        }
        one(l, ModParticles.ANNEAU_SANG.get(), feet, 1.6, 10, 0);
        burst(l, ModParticles.ECLAT_SANG.get(), c, 16, 0.3, 0.2);
    }

    /** ... and comes back elsewhere: a flash and a ring, runes about it. */
    public static void appear(ServerLevel l, Vec3 feet, RandomSource r) {
        Vec3 c = feet.add(0, 1.0, 0);
        for (int i = 0; i < 20; i++) {
            double a = i / 20.0 * Math.PI * 2;
            one(l, ModParticles.LUEUR_SANG.get(), c, Math.cos(a) * 0.22, (r.nextDouble() - 0.3) * 0.12, Math.sin(a) * 0.22);
        }
        one(l, ModParticles.ANNEAU_SANG.get(), feet, 2.4, 12, 0);
        burst(l, ModParticles.RUNE_SANG.get(), c, 6, 0.5, 0.04);
    }

    /** A blow stopped on the Legionnaire's shield: golden sparks out of the shield, a small ring of light. */
    public static void shield(ServerLevel l, Vec3 at, Vec3 toward) {
        for (int i = 0; i < 14; i++) {
            Vec3 v = toward.scale(0.25 + i % 4 * 0.05).add((Math.random() - 0.5) * 0.35, Math.random() * 0.25, (Math.random() - 0.5) * 0.35);
            one(l, ModParticles.ETINCELLE.get(), at, v.x, v.y, v.z);
        }
        one(l, ModParticles.LUEUR_SANG.get(), at, 0, 0, 0);
        one(l, ModParticles.ANNEAU_OR.get(), at.add(0, -1.1, 0), 1.3, 8, 0);
    }

    static double jitter(RandomSource r, double s) {
        return (r.nextDouble() - 0.5) * s;
    }

    static float wrap(float a) {
        return Mth.wrapDegrees(a);
    }
}
