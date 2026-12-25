package dev.behemothmoon.kharzuul;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import dev.behemothmoon.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * What his blows leave in the world for a moment: marks on the ground, waves, fissures, arrows, balls of fire, meteors, bolts. Here is
 * whom they hit, and when; what they look like is told to the clients once (Sorts), and drawn by them.
 */
final class Effets {

    static final ParticleOptions ROUGE = ModParticles.KHAR_ROUGE.get();
    static final ParticleOptions BRAISE = ModParticles.KHAR_BRAISE.get();
    static final ParticleOptions OR = ModParticles.KHAR_OR.get();
    static final ParticleOptions CENDRE = ModParticles.KHAR_CENDRE.get();

    private static int numero;

    private Effets() {
    }

    interface Effet {
        /** One tick; false when it is over. */
        boolean tick(ServerLevel w, KharZuul roi, int now);
    }

    /** A handful of particles for everyone in the fight, even far away. Never a cloud: those are drawn (Sorts). */
    static void part(ServerLevel w, ParticleOptions p, double x, double y, double z, int n, double dx, double dy, double dz, double v) {
        for (ServerPlayer s : w.players()) {
            double d = s.getEyePosition().distanceToSqr(x, y, z);
            if (d < 90 * 90 && d > 2.2 * 2.2) {
                w.sendParticles(s, p, true, x, y, z, n, dx, dy, dz, v);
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

    /** Stones thrown up by a blow, and the ground that opens. */
    static void eclats(ServerLevel w, Vec3 c, double force) {
        BlockState s = w.getBlockState(BlockPos.containing(c.x, c.y - 0.5, c.z));
        if (s.isAir()) {
            s = Blocks.BASALT.defaultBlockState();
        }
        part(w, new BlockParticleOption(ParticleTypes.BLOCK, s), c.x, c.y + 0.3, c.z, (int) Math.min(46, 30 * force), 0.8 * force, 0.3, 0.8 * force, 0.3);
        Sorts.envoyer(w, c, Sorts.IMPACT, force);
    }

    /** The mark that says where, and when: the inner ring closes on the instant of the blow. */
    record Marque(Vec3 c, double r, int debut, int coup) implements Effet {
        @Override
        public boolean tick(ServerLevel w, KharZuul roi, int now) {
            if (coup - now > 1) {
                Sorts.envoyer(w, c, Sorts.MARQUE, r, coup - now);
            }
            return false;
        }
    }

    /** Something to do at a given instant. */
    static Effet alors(int quand, Runnable quoi) {
        return (w, roi, now) -> {
            if (now < quand) {
                return true;
            }
            quoi.run();
            return false;
        };
    }

    /** A ring that runs along the ground: jump over it. */
    static final class Onde implements Effet {
        private final Vec3 c;
        private final double vitesse, max, mult, recul;
        private final Attaque a;
        private int debut = -1;
        private final Set<UUID> pris = new HashSet<>();

        Onde(Vec3 c, double vitesse, double max, double mult, double recul, Attaque a, int now) {
            this.c = c;
            this.vitesse = vitesse;
            this.max = max;
            this.mult = mult;
            this.recul = recul;
            this.a = a;
        }

        Onde sans(Set<UUID> deja) {
            pris.addAll(deja);
            return this;
        }

        @Override
        public boolean tick(ServerLevel w, KharZuul roi, int now) {
            if (debut < 0) {
                debut = now;
                Sorts.envoyer(w, c, Sorts.ONDE, vitesse, max, mult > 1 ? 2.1 : 1.45);
            }
            double r = (now - debut + 1) * vitesse / 20, avant = r - vitesse / 20 - 0.6;
            // what the players have built on its way does not stop it: it breaks it
            roi.abattre(w, q -> {
                double d = Math.hypot(q.x - c.x, q.z - c.z);
                return d >= avant - 0.6 && d <= r + 0.6 && q.y > c.y - 1 && q.y < c.y + 3.2;
            });
            for (ServerPlayer p : roi.combattants()) {
                double d = Math.hypot(p.getX() - c.x, p.getZ() - c.z);
                if (mult > 0 && d >= avant && d <= r + 0.5 && Math.abs(p.getY() - c.y) < 1.1 && pris.add(p.getUUID())) {
                    roi.frappe(p, a, mult, recul, 0.42, c, true);
                }
            }
            return r < max;
        }
    }

    /** The clap: the very wave one sees (KharZuulScene, CLAQUE) runs ahead of him, wider and wider, and strikes as it goes by. */
    static final class Souffle implements Effet {
        /** Where it is born ahead of him, how far it goes from there, in how long. */
        private static final double NE = 4, COURSE = 27, DUREE = 0.62;
        private final Vec3 o, f;
        private final Attaque a;
        private int debut = -1;
        private double avant;
        private final Set<UUID> pris = new HashSet<>();

        Souffle(Vec3 o, float yaw, Attaque a) {
            this.o = o;
            this.f = Vec3.directionFromRotation(0, yaw);
            this.a = a;
        }

        @Override
        public boolean tick(ServerLevel w, KharZuul roi, int now) {
            if (debut < 0) {
                debut = now;
            }
            double u = Math.min(1, (now - debut + 1) / 20.0 / DUREE), ici = NE + COURSE * u;
            roi.souffler(w, o, f, avant, ici, 0.85 * (2.2 + 13.5 * Math.sqrt(u)), a, pris);
            avant = ici;
            return u < 1;
        }
    }

    /** The wave of the hammer: it crosses the whole arena in a second and spares nobody, high or low, near or far. */
    static final class Raz implements Effet {
        private static final double VITESSE = 84, MAX = 96;
        private final Vec3 c;
        private final double part;
        private int debut = -1;
        private final Set<UUID> pris = new HashSet<>();

        Raz(Vec3 c, double part, int now) {
            this.c = c;
            this.part = part;
        }

        @Override
        public boolean tick(ServerLevel w, KharZuul roi, int now) {
            if (debut < 0) {
                debut = now;
                Sorts.envoyer(w, c, Sorts.RAZ, VITESSE, MAX);
            }
            double r = 2 + (now - debut + 1) * VITESSE / 20;
            roi.abattre(w, q -> Math.hypot(q.x - c.x, q.z - c.z) <= r);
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
        private boolean dit;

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

        /** (what it looks like has been told already) */
        Veine muette() {
            dit = true;
            return this;
        }

        @Override
        public boolean tick(ServerLevel w, KharZuul roi, int now) {
            if (!dit) {
                dit = true;
                Sorts.envoyer(w, o, Sorts.VEINE, Math.toDegrees(Math.atan2(-d.x, d.z)), vitesse, longueur, demi, Math.max(0, depart - now), reste);
            }
            if (now < depart) {
                return true;
            }
            double l = Math.min(longueur, (now - depart) * vitesse / 20), avant = Math.max(0, l - vitesse / 20 - 0.5);
            if (avant < longueur) {
                roi.abattre(w, q -> {
                    double x = q.x - o.x, z = q.z - o.z, s = x * d.x + z * d.z;
                    return s > avant - 0.5 && s < l + 0.5 && Math.abs(x * d.z - z * d.x) < demi + 0.6 && q.y < o.y + 3.2;
                });
            }
            for (ServerPlayer p : roi.combattants()) {
                Vec3 v = p.position().subtract(o);
                double s = v.x * d.x + v.z * d.z, e = Math.abs(v.x * d.z - v.z * d.x);
                if (mult > 0 && s > 0 && s < l && e < demi + 0.3 && p.getY() - sol(w, p.getX(), p.getZ(), p.getY()) < 0.9 && pris.add(p.getUUID())) {
                    roi.frappe(p, a, mult, 0.25, 0.15, o.add(d.scale(s - 1)), false);
                }
            }
            return now < depart + reste;
        }
    }

    /** An arrow of his, or a ball of fire: straight, and it breaks on the stone, or breaks the stone. */
    static final class Trait implements Effet {
        private Vec3 p, v;
        private int age;
        private final double mult, r;
        private final boolean boule;
        private final Attaque a;
        private final int max, id = ++numero;
        private boolean dit;

        Trait(Vec3 p, Vec3 v, double mult) {
            this(p, v, mult, Attaque.TRAITS, false, 1.6, 45);
        }

        Trait(Vec3 p, Vec3 v, double mult, Attaque a, boolean boule, double r, int max) {
            this.p = p;
            this.v = v;
            this.mult = mult;
            this.a = a;
            this.boule = boule;
            this.r = r;
            this.max = max;
        }

        @Override
        public boolean tick(ServerLevel w, KharZuul roi, int now) {
            if (!dit) {
                dit = true;
                Sorts.envoyer(w, p, Sorts.TRAIT, v.x, v.y, v.z, max, id, boule ? 1 : 0);
            }
            if (++age > max) {
                if (boule) {
                    eclate(w, roi, p);
                }
                return false;
            }
            Vec3 q = p.add(v);
            HitResult h = w.clip(new ClipContext(p, q, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, roi));
            Vec3 fin = h.getType() == HitResult.Type.MISS ? q : h.getLocation();
            for (ServerPlayer j : roi.combattants()) {
                if (j.getBoundingBox().inflate(boule ? 0.8 : 0.45).clip(p, fin).isPresent()) {
                    if (boule) {
                        eclate(w, roi, j.position().add(0, 0.3, 0));
                    } else {
                        roi.frappe(j, a, mult, 0.9, 0.2, p, true);
                        finir(w, j.position().add(0, 1, 0), 0.3);
                    }
                    return false;
                }
            }
            if (h.getType() == HitResult.Type.BLOCK) {
                eclate(w, roi, fin);
                return false;
            }
            p = q;
            if (!boule) {
                v = v.add(0, -0.008, 0);
            }
            return true;
        }

        private void finir(ServerLevel w, Vec3 c, double force) {
            Sorts.envoyer(w, c, Sorts.FIN, id);
            Sorts.envoyer(w, c, Sorts.IMPACT, force);
        }

        private void eclate(ServerLevel w, KharZuul roi, Vec3 c) {
            finir(w, c, boule ? 0.8 : 0.32);
            if (boule) {
                roi.son("meteore", c, 1.25F);
            }
            roi.abattre(w, q -> q.distanceTo(c) < r + 0.9);
            for (ServerPlayer j : roi.combattants()) {
                double d = j.position().add(0, 0.6, 0).distanceTo(c);
                if (d < r + 0.6) {
                    roi.frappe(j, a, mult * (boule ? 1 - 0.35 * Math.min(1, d / r) : 0.5), boule ? 0.9 : 0.5, 0.25, c, true);
                }
            }
        }
    }

    /** Something that falls from the sky at a given instant: a meteor, or a bolt. */
    static final class Chute implements Effet {
        private final Vec3 c;
        private final double r, mult;
        private final int coup;
        private final boolean foudre;
        private final Attaque a;
        private boolean dit;

        Chute(Vec3 c, double r, double mult, int coup, boolean foudre, Attaque a) {
            this.c = c;
            this.r = r;
            this.mult = mult;
            this.coup = coup;
            this.foudre = foudre;
            this.a = a;
        }

        @Override
        public boolean tick(ServerLevel w, KharZuul roi, int now) {
            if (!dit) {
                dit = true;
                if (!foudre) {
                    Sorts.envoyer(w, c, Sorts.METEORE, r, Math.max(1, coup - now), (c.x * 13.7 + c.z * 7.3 + 40) % 60 + 200);
                }
            }
            if (now < coup) {
                return true;
            }
            if (foudre) {
                Sorts.envoyer(w, c, Sorts.ECLAIR, mult > 0 ? 1.0 : 1.5);
                roi.tonne(c);
            } else {
                Sorts.envoyer(w, c, Sorts.IMPACT, 0.25 + 0.2 * r);
                roi.son("meteore", c, 1.0F);
            }
            roi.abattre(w, q -> Math.hypot(q.x - c.x, q.z - c.z) < r + 0.4 && Math.abs(q.y - c.y) < 4);
            for (ServerPlayer p : roi.combattants()) {
                double d = p.position().distanceTo(c);
                if (mult > 0 && d <= r + 0.3) {
                    roi.frappe(p, a, mult * (1 - 0.35 * d / r), foudre ? 0.4 : 1.0, foudre ? 0.25 : 0.4, c, !foudre);
                }
            }
            return false;
        }
    }

    /** A column of fire: the ground says where, then it stands up. */
    static final class Colonne implements Effet {
        private final Vec3 c;
        private final double r, haut, mult;
        private final int avant, dure;
        private final Attaque a;
        private int debut = -1;
        private final Set<UUID> pris = new HashSet<>();

        Colonne(Vec3 c, double r, double haut, double mult, int avant, int dure, Attaque a) {
            this.c = c;
            this.r = r;
            this.haut = haut;
            this.mult = mult;
            this.avant = avant;
            this.dure = dure;
            this.a = a;
        }

        @Override
        public boolean tick(ServerLevel w, KharZuul roi, int now) {
            if (debut < 0) {
                debut = now;
                Sorts.envoyer(w, c, Sorts.COLONNE, r, haut, avant, dure);
            }
            int t = now - debut;
            if (t == avant) {
                roi.son("souffle", c, 1.25F);
                roi.abattre(w, q -> Math.hypot(q.x - c.x, q.z - c.z) < r + 0.5 && q.y < c.y + haut);
            }
            if (t >= avant && t < avant + dure * 0.7 && mult > 0) {
                for (ServerPlayer p : roi.combattants()) {
                    if (Math.hypot(p.getX() - c.x, p.getZ() - c.z) < r + 0.2 && p.getY() - c.y < haut && p.getY() > c.y - 2 && pris.add(p.getUUID())) {
                        roi.frappe(p, a, mult, 0.5, 0.6, c, false);
                    }
                }
            }
            return t < avant + dure;
        }
    }

    /** The Annihilation: what is left of the ground closes in on him. Outside, everything burns. */
    static final class Effondrement implements Effet {
        private final Vec3 c;
        private final int debut, fin;
        private boolean dit;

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
            if (!dit) {
                dit = true;
                Sorts.envoyer(w, c, Sorts.EFFONDREMENT, 20, 74, fin - now - 74);
            }
            double r = rayon(now);
            if (now % 10 == 0) {
                roi.abattre(w, q -> Math.hypot(q.x - c.x, q.z - c.z) > r);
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
