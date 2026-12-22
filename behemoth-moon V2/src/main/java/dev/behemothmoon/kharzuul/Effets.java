package dev.behemothmoon.kharzuul;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import dev.behemothmoon.registry.ModParticles;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** What his blows leave in the world for a moment: marks on the ground, waves, fissures, arrows, meteors, bolts, the ray. */
final class Effets {

    // light, not dust: his fight is seen in the dark
    static final ParticleOptions ROUGE = ModParticles.KHAR_ROUGE.get();
    static final ParticleOptions BRAISE = ModParticles.KHAR_BRAISE.get();
    static final ParticleOptions OR = ModParticles.KHAR_OR.get();
    static final ParticleOptions CENDRE = ModParticles.KHAR_CENDRE.get();
    static final DustParticleOptions NOIR = new DustParticleOptions(new Vector3f(0.05F, 0.01F, 0.03F), 2.6F);

    private Effets() {
    }

    interface Effet {
        /** One tick; false when it is over. */
        boolean tick(ServerLevel w, KharZuul roi, int now);
    }

    /** Particles everyone in the fight sees, even far away. */
    static void part(ServerLevel w, ParticleOptions p, double x, double y, double z, int n, double dx, double dy, double dz, double v) {
        for (ServerPlayer s : w.players()) {
            double d = s.getEyePosition().distanceToSqr(x, y, z);
            if (d < 110 * 110) {
                // never a wall of smoke on the eyes: the great clouds stay away from them, the others let them through
                boolean gros = p == ParticleTypes.EXPLOSION_EMITTER || p == ParticleTypes.EXPLOSION || p == NOIR || p == ParticleTypes.LARGE_SMOKE || p == ParticleTypes.CAMPFIRE_COSY_SMOKE;
                if (p == ParticleTypes.EXPLOSION_EMITTER && d < 11 * 11) {
                    w.sendParticles(s, ParticleTypes.LAVA, true, x, y, z, 10, 0.8, 0.2, 0.8, 0);
                } else if (d > (gros ? 6 * 6 : p == ParticleTypes.LAVA || p == ParticleTypes.FLAME ? 2.6 * 2.6 : 1.5 * 1.5)) {
                    w.sendParticles(s, p, true, x, y, z, n, dx, dy, dz, v);
                }
            }
        }
    }

    static void part(ServerLevel w, ParticleOptions p, Vec3 c, int n, double d, double v) {
        part(w, p, c.x, c.y, c.z, n, d, d, d, v);
    }

    /** The ground under (or just above) a point, or its own height when there is none within reach. */
    static double sol(ServerLevel w, double x, double z, double y) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int h = (int) Math.floor(y) + 5; h > y - 14; h--) {
            p.set(Math.floor(x), h, Math.floor(z));
            BlockState s = w.getBlockState(p);
            if (!s.getCollisionShape(w, p).isEmpty()) {
                p.move(0, 1, 0);
                if (w.getBlockState(p).getCollisionShape(w, p).isEmpty()) {
                    return h + Math.max(0.1, s.getCollisionShape(w, p.below()).max(net.minecraft.core.Direction.Axis.Y));
                }
            }
        }
        return y;
    }

    static Vec3 auSol(ServerLevel w, Vec3 v) {
        return new Vec3(v.x, sol(w, v.x, v.z, v.y), v.z);
    }

    static void cercle(ServerLevel w, ParticleOptions p, Vec3 c, double r, int n, double tour) {
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * i / n + tour;
            part(w, p, c.x + Math.cos(a) * r, c.y + 0.12, c.z + Math.sin(a) * r, 1, 0.02, 0.01, 0.02, 0);
        }
    }

    static void ligne(ServerLevel w, ParticleOptions p, Vec3 a, Vec3 b, double pas) {
        double l = a.distanceTo(b);
        for (double s = 0; s <= l; s += pas) {
            Vec3 c = a.lerp(b, l < 1e-6 ? 0 : s / l);
            part(w, p, c.x, c.y, c.z, 1, 0.03, 0.03, 0.03, 0);
        }
    }

    /** Stones thrown up by a blow. */
    static void eclats(ServerLevel w, Vec3 c, double force) {
        BlockState s = w.getBlockState(BlockPos.containing(c.x, c.y - 0.5, c.z));
        if (s.isAir()) {
            s = Blocks.BASALT.defaultBlockState();
        }
        part(w, new BlockParticleOption(ParticleTypes.BLOCK, s), c.x, c.y + 0.3, c.z, (int) (70 * force), 0.9 * force, 0.3, 0.9 * force, 0.35);
        part(w, ParticleTypes.LAVA, c.x, c.y + 0.3, c.z, (int) (14 * force), 0.8 * force, 0.2, 0.8 * force, 0);
        part(w, ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 0.5, c.z, 1, 0, 0, 0, 0);
        part(w, ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y + 0.4, c.z, (int) (12 * force), 1.2 * force, 0.2, 1.2 * force, 0.03);
    }

    /** The mark that says where, and when: the inner ring closes on the instant of the blow. */
    record Marque(Vec3 c, double r, int debut, int coup) implements Effet {
        @Override
        public boolean tick(ServerLevel w, KharZuul roi, int now) {
            if (now >= coup) {
                return false;
            }
            if ((now - debut) % 2 == 0) {
                double u = (now - debut) / (double) Math.max(1, coup - debut);
                boolean presque = coup - now < 7;
                cercle(w, presque ? OR : ROUGE, c, r, (int) (12 + 5 * r), now * 0.03);
                cercle(w, presque ? OR : BRAISE, c, Math.max(0.3, r * (1 - u)), (int) (6 + 3 * r), -now * 0.05);
            }
            return true;
        }
    }

    /** A ring that runs along the ground: jump over it. */
    static final class Onde implements Effet {
        private final Vec3 c;
        private final double vitesse, max, mult, recul;
        private final Attaque a;
        private final int debut;
        private final Set<UUID> pris = new HashSet<>();

        Onde(Vec3 c, double vitesse, double max, double mult, double recul, Attaque a, int now) {
            this.c = c;
            this.vitesse = vitesse;
            this.max = max;
            this.mult = mult;
            this.recul = recul;
            this.a = a;
            debut = now;
        }

        Onde sans(Set<UUID> deja) {
            pris.addAll(deja);
            return this;
        }

        @Override
        public boolean tick(ServerLevel w, KharZuul roi, int now) {
            double r = (now - debut + 1) * vitesse / 20, avant = r - vitesse / 20 - 0.6;
            int n = (int) Math.min(150, 8 + 4.5 * r);
            for (int i = 0; i < n; i++) {
                double t = 2 * Math.PI * i / n;
                double x = c.x + Math.cos(t) * r, z = c.z + Math.sin(t) * r;
                part(w, i % 3 == 0 ? ParticleTypes.FLAME : ROUGE, x, c.y + 0.25, z, 1, 0.05, 0.16, 0.05, 0.01);
            }
            for (ServerPlayer p : roi.combattants()) {
                double d = Math.hypot(p.getX() - c.x, p.getZ() - c.z);
                if (d >= avant && d <= r + 0.5 && Math.abs(p.getY() - c.y) < 1.1 && !pris.contains(p.getUUID())) {
                    pris.add(p.getUUID());
                    roi.frappe(p, a, mult, recul, 0.42, c, true);
                }
            }
            return r < max;
        }
    }

    /** The wave of the hammer: it crosses the whole arena in a second and spares nobody, high or low, near or far. */
    static final class Raz implements Effet {
        private static final double VITESSE = 84, MAX = 96;
        private final Vec3 c;
        private final double part;
        private final int debut;
        private final Set<UUID> pris = new HashSet<>();

        Raz(Vec3 c, double part, int now) {
            this.c = c;
            this.part = part;
            debut = now;
        }

        @Override
        public boolean tick(ServerLevel w, KharZuul roi, int now) {
            double r = 2 + (now - debut + 1) * VITESSE / 20;
            int n = (int) Math.min(120, 10 + 3.2 * r);
            for (int i = 0; i < n; i++) {
                double t = 2 * Math.PI * (i + 0.5 * w.random.nextDouble()) / n, x = c.x + Math.cos(t) * r, z = c.z + Math.sin(t) * r;
                part(w, i % 4 == 0 ? CENDRE : i % 4 == 1 ? OR : i % 4 == 2 ? BRAISE : ParticleTypes.LARGE_SMOKE, x, c.y + 0.4 + 2.2 * w.random.nextDouble(), z, 0, Math.cos(t) * 0.5, 0.45, Math.sin(t) * 0.5, 0.6);
            }
            for (int i = 0; i < 5 && r < 60; i++) {
                double t = 2 * Math.PI * w.random.nextDouble();
                Vec3 q = auSol(w, c.add(Math.cos(t) * r, 0, Math.sin(t) * r));
                eclats(w, q, 0.7);
            }
            boolean fini = r >= MAX;
            for (ServerPlayer p : roi.combattants()) {
                if ((fini || Math.hypot(p.getX() - c.x, p.getZ() - c.z) <= r) && pris.add(p.getUUID())) {
                    roi.marteler(p, part, c);
                }
            }
            return !fini;
        }
    }

    /** Black fire that runs straight through the stone. */
    static final class Veine implements Effet {
        private final Vec3 o, d;
        private final double vitesse, longueur, demi, mult;
        private final int depart, reste;
        private final Attaque a;
        private final Set<UUID> pris = new HashSet<>();

        Veine(Vec3 o, Vec3 d, double vitesse, double longueur, double demi, double mult, int depart, int reste, Attaque a) {
            this.o = o;
            this.d = d;
            this.vitesse = vitesse;
            this.longueur = longueur;
            this.demi = demi;
            this.mult = mult;
            this.depart = depart;
            this.reste = reste;
            this.a = a;
        }

        @Override
        public boolean tick(ServerLevel w, KharZuul roi, int now) {
            if (now < depart) {
                if (now % 3 == 0) {
                    for (double s = 1.5; s < longueur; s += 1.6) {
                        Vec3 q = o.add(d.scale(s));
                        part(w, ROUGE, q.x, o.y + 0.1, q.z, 1, 0.05, 0, 0.05, 0);
                    }
                }
                return true;
            }
            double l = Math.min(longueur, (now - depart) * vitesse / 20);
            for (double s = Math.max(0, l - vitesse / 20 - 0.1); s < l; s += 0.55) {
                Vec3 q = o.add(d.scale(s));
                double y = sol(w, q.x, q.z, o.y);
                part(w, ParticleTypes.FLAME, q.x, y + 0.3, q.z, 5, demi * 0.4, 0.45, demi * 0.4, 0.03);
                part(w, NOIR, q.x, y + 0.7, q.z, 3, demi * 0.4, 0.5, demi * 0.4, 0);
                part(w, ParticleTypes.LAVA, q.x, y + 0.2, q.z, 1, 0.2, 0.1, 0.2, 0);
            }
            if (now % 4 == 0) {
                for (double s = 0.8; s < l; s += 1.4) {
                    Vec3 q = o.add(d.scale(s));
                    part(w, ParticleTypes.SMALL_FLAME, q.x, o.y + 0.15, q.z, 1, demi * 0.4, 0.05, demi * 0.4, 0.005);
                }
            }
            for (ServerPlayer p : roi.combattants()) {
                Vec3 v = p.position().subtract(o);
                double s = v.x * d.x + v.z * d.z, e = Math.abs(v.x * d.z - v.z * d.x);
                if (s > 0 && s < l && e < demi + 0.3 && p.getY() - sol(w, p.getX(), p.getZ(), p.getY()) < 0.9 && pris.add(p.getUUID())) {
                    roi.frappe(p, a, mult, 0.25, 0.15, o.add(d.scale(s - 1)), false);
                    p.setSecondsOnFire(2);
                }
            }
            return now < depart + reste;
        }
    }

    /** One of the Three Arrows: fast, straight, it breaks on the stone. */
    static final class Trait implements Effet {
        private Vec3 p, v;
        private int age;
        private final double mult;

        Trait(Vec3 p, Vec3 v, double mult) {
            this.p = p;
            this.v = v;
            this.mult = mult;
        }

        @Override
        public boolean tick(ServerLevel w, KharZuul roi, int now) {
            if (++age > 45) {
                return false;
            }
            Vec3 q = p.add(v);
            HitResult h = w.clip(new ClipContext(p, q, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, roi));
            Vec3 fin = h.getType() == HitResult.Type.MISS ? q : h.getLocation();
            for (ServerPlayer j : roi.combattants()) {
                if (j.getBoundingBox().inflate(0.45).clip(p, fin).isPresent()) {
                    roi.frappe(j, Attaque.TRAITS, mult, 0.9, 0.2, p, true);
                    fin = j.position().add(0, 1, 0);
                    eclate(w, fin);
                    return false;
                }
            }
            ligne(w, BRAISE, p, fin, 0.35);
            part(w, ParticleTypes.FLAME, fin, 3, 0.05, 0.01);
            if (h.getType() == HitResult.Type.BLOCK) {
                eclate(w, ((BlockHitResult) h).getLocation());
                for (ServerPlayer j : roi.combattants()) {
                    if (j.position().distanceTo(fin) < 2.2) {
                        roi.frappe(j, Attaque.TRAITS, mult * 0.45, 0.5, 0.2, fin, true);
                    }
                }
                return false;
            }
            p = q;
            v = v.add(0, -0.008, 0);
            return true;
        }

        private static void eclate(ServerLevel w, Vec3 c) {
            part(w, ParticleTypes.EXPLOSION, c, 1, 0, 0);
            part(w, ParticleTypes.LAVA, c, 8, 0.3, 0);
        }
    }

    /** Something that falls from the hole in the sky at a given instant: a meteor, or a bolt. */
    record Chute(Vec3 c, double r, double mult, int coup, boolean foudre, Attaque a) implements Effet {
        @Override
        public boolean tick(ServerLevel w, KharZuul roi, int now) {
            int reste = coup - now;
            if (reste > 0) {
                if (!foudre && reste < 16) {
                    Vec3 d = new Vec3(-0.4, 1, -0.5).scale(2.6);
                    Vec3 q = c.add(d.scale(reste));
                    part(w, ParticleTypes.FLAME, q, 14, 0.6, 0.02);
                    part(w, ParticleTypes.LARGE_SMOKE, q.add(d.scale(0.5)), 8, 0.7, 0.01);
                    part(w, ROUGE, q, 8, 0.8, 0);
                }
                return true;
            }
            if (foudre) {
                var b = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(w);
                if (b != null) {
                    b.moveTo(c);
                    b.setVisualOnly(true);
                    w.addFreshEntity(b);
                }
                part(w, ParticleTypes.ELECTRIC_SPARK, c.x, c.y + 0.6, c.z, 26, 0.8, 0.6, 0.8, 0.3);
            } else {
                eclats(w, c, 0.7);
                roi.son("meteore", c, 1.0F);
            }
            for (ServerPlayer p : roi.combattants()) {
                double d = p.position().distanceTo(c);
                if (d <= r + 0.3) {
                    roi.frappe(p, a, mult * (1 - 0.35 * d / r), foudre ? 0.4 : 1.0, foudre ? 0.25 : 0.4, c, !foudre);
                }
            }
            return false;
        }
    }

    /** The Annihilation: what is left of the ground closes in on him. Outside, everything burns. */
    static final class Effondrement implements Effet {
        private final Vec3 c;
        private final int debut, fin;

        Effondrement(Vec3 c, int debut, int fin) {
            this.c = c;
            this.debut = debut;
            this.fin = fin;
        }

        double rayon(int now) {
            double t = Math.max(0, (now - debut) / 20.0);
            return t < 3.7 ? 66 - (66 - 20) * (t / 3.7) : 20;
        }

        @Override
        public boolean tick(ServerLevel w, KharZuul roi, int now) {
            double r = rayon(now);
            if (now % 2 == 0) {
                cercle(w, OR, c, r, 90, now * 0.01);
                for (int i = 0; i < 40; i++) {
                    double a = roi.getRandom().nextDouble() * 2 * Math.PI, d = r + 1 + roi.getRandom().nextDouble() * 22;
                    double x = c.x + Math.cos(a) * d, z = c.z + Math.sin(a) * d;
                    part(w, i % 3 == 0 ? ParticleTypes.LAVA : i % 3 == 1 ? ParticleTypes.FLAME : NOIR, x, c.y + 0.2, z, 2, 0.5, 0.5, 0.5, 0.04);
                }
            }
            if (now % 10 == 0) {
                for (ServerPlayer p : roi.combattants()) {
                    if (Math.hypot(p.getX() - c.x, p.getZ() - c.z) > r + 0.5) {
                        roi.frappe(p, Attaque.ANEANTISSEMENT, 0.38, -0.5, 0.1, c, false);
                    }
                }
            }
            return now < fin;
        }
    }
}
