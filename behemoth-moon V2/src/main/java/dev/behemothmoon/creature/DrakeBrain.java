package dev.behemothmoon.creature;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * v2.25.1 - the Drake de Vesh (Drake/Integration-Claude.md, V03): the great flyer of the scarlet lands, one by nest (its
 * egg for now: Alexandre's structures will bring its peak). It rests at its nest, flies its round over it, and fights on
 * the ground (bite, tail sweep on the side and behind, breath) or in the air (breath, fireball that leaves real lava
 * where the world rules allow, bite, and the Chasse: a dive onto its prey with a shock wave). Its clips carry no travel:
 * the flight is the server's.
 */
public final class DrakeBrain {

    private DrakeBrain() {
    }

    static void install(BehemoonCreature m, GoalSelector goals, GoalSelector targets) {
        goals.addGoal(1, new DrakeGoal(m));
        targets.addGoal(1, new LegionBrain.StruckGoal(m));
        targets.addGoal(2, new LegionBrain.SightGoal(m));
    }

    static final class DrakeGoal extends Goal {
        private final BehemoonCreature m;
        private int mode; // 0 ground, 1 taking off, 2 flying, 3 landing
        private long modeAt;
        private String act;
        private long actAt;
        private float actYaw;
        private Vec3 actTo;
        private final Set<Integer> done = new HashSet<>();
        private final Map<Integer, Long> passes = new HashMap<>();
        private long nextAct;
        private long nextRound;
        private double angle;
        private Vec3 landAt;
        // v2.27.0 - its territory: rounds over its valleys, a halt on a height to watch, back to its nest
        private long roundUntil;
        private Vec3 waypoint;
        private boolean perch;
        private long perchUntil;
        // v2.28.0 - its flight's start (speed builds up), its sleep, its retreat to heal
        private long flightAt;
        private boolean asleep;
        private long sleepUntil, wakeAt = -1, retreatUntil, nextRetreat, nextNap;

        DrakeGoal(BehemoonCreature m) {
            this.m = m;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return true;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private void air(boolean on) {
            m.setAirborne(on);
            m.flying = on;
            m.setNoGravity(on);
        }

        private float t(long now) {
            return (now - actAt) / 20.0F;
        }

        @Override
        public void tick() {
            ServerLevel level = (ServerLevel) m.level();
            long now = level.getGameTime();
            if (m.home == null) {
                m.home = m.blockPosition();
            }
            // v2.28.0 - asleep: a player who comes within 10 blocks on foot (16 running), or a blow, wakes it; one who
            // creeps up crouching can get by it (its chest...)
            if (asleep) {
                m.asleep = true;
                net.minecraft.world.entity.player.Player near = level.getNearestPlayer(m.getX(), m.getY(), m.getZ(), 16.0,
                        e -> e instanceof net.minecraft.world.entity.player.Player pl && !pl.isCreative() && !pl.isSpectator()
                                // v2.29.0: a Lynx-fur lining muffles the steps and the running
                                && (pl.isSprinting() && pl.distanceTo(m) < 16.0F * dev.behemothmoon.camp.Loom.hearing(pl)
                                || !pl.isShiftKeyDown() && pl.distanceTo(m) < 10.0F * dev.behemothmoon.camp.Loom.hearing(pl)));
                if (near != null || m.getTarget() != null || now >= sleepUntil || m.hurtTime > 0) {
                    wake(now, near != null ? near : m.getTarget());
                } else {
                    m.motion = "vesh.sommeil";
                    if (now % 20 == 0 && m.getHealth() < m.getMaxHealth()) {
                        m.heal(2.0F); // it mends while it sleeps
                    }
                    return;
                }
            }
            if (wakeAt >= 0) {
                if (now - wakeAt < 32) {
                    return; // it rises (vesh.reveil)
                }
                wakeAt = -1;
            }
            // v2.27.0 - who comes up to its nest is an intruder, seen or not (sheet: defence of the nest)
            if (m.getTarget() == null && now % 20 == 0) {
                for (net.minecraft.world.entity.player.Player p : level.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class,
                        new AABB(m.home).inflate(20.0, 12.0, 20.0), p -> !p.isCreative() && !p.isSpectator() && p.isAlive())) {
                    m.setTarget(p);
                    m.perform(0, m.yawTo(p.position()), "vesh.braises");
                    m.playKind("growl");
                    break;
                }
            }
            // v2.28.0 - badly hurt (under 30 %), it breaks off and flies back to its nest to mend, and fights again
            // only if its foe follows it there
            if (m.getHealth() < m.getMaxHealth() * 0.3F && now >= nextRetreat && retreatUntil == 0L && m.getTarget() != null) {
                retreatUntil = now + 900;
                nextRetreat = now + 3600;
                roundUntil = 0;
                m.playKind("growl");
            }
            if (retreatUntil != 0L && (now > retreatUntil || m.getHealth() >= m.getMaxHealth() * 0.6F)) {
                retreatUntil = 0L;
            }
            LivingEntity foe = m.getTarget();
            if (retreatUntil != 0L && foe != null && foe.distanceTo(m) > 10.0F) {
                foe = null; // it ignores it while it mends, unless it comes close
                if (mode == 0 && m.home != null && m.blockPosition().closerThan(m.home, 6.0) && now % 20 == 0) {
                    m.heal(3.0F);
                }
            }
            if (foe != null && (!foe.isAlive() || foe instanceof net.minecraft.world.entity.player.Player p && (p.isCreative() || p.isSpectator())
                    || foe.distanceToSqr(m) > 64 * 64)) {
                m.setTarget(null);
                foe = null;
            }
            m.asleep = false;
            if (act != null) {
                runAct(level, now, foe);
                return;
            }
            switch (mode) {
                case 0 -> ground(level, now, foe);
                case 1 -> {
                    // the take-off (v2.28.0, Alexandre: it shot up as in creative): it crouches, springs at about 35 % of
                    // "decollage", then climbs with heavy beats, slowly at first, gathering speed forward
                    float k = t2(now) / m.species().duration("vesh.decollage");
                    if (k > 0.35F) {
                        air(true);
                        float e = Math.min(1.0F, (k - 0.35F) / 0.65F);
                        Vec3 fwd = LegionBrain.forward(m.getYRot());
                        Vec3 want = new Vec3(fwd.x * 0.1 * e, 0.06 + 0.16 * e, fwd.z * 0.1 * e);
                        m.setDeltaMovement(m.getDeltaMovement().lerp(want, 0.2));
                    }
                    if (k >= 1.0F) {
                        mode = 2;
                        modeAt = now;
                        flightAt = now;
                    }
                }
                case 2 -> fly(level, now, foe);
                case 3 -> {
                    if (m.onGround() || t2(now) > 6.0F) {
                        air(false);
                        mode = 0;
                        modeAt = now;
                        m.setDeltaMovement(Vec3.ZERO);
                    } else {
                        // v2.28.0 - it brakes with its wings and settles, no faster than 3 blocks/s down
                        Vec3 to = landAt != null ? landAt.subtract(m.position()) : Vec3.ZERO;
                        Vec3 want = new Vec3(to.x * 0.04, Math.max(-0.15, Math.min(0.0, to.y * 0.08)), to.z * 0.04);
                        m.setDeltaMovement(m.getDeltaMovement().lerp(want, 0.15));
                    }
                }
                default -> {
                }
            }
        }

        private float t2(long now) {
            return (now - modeAt) / 20.0F;
        }

        private void ground(ServerLevel level, long now, LivingEntity foe) {
            air(false);
            m.getNavigation().stop();
            if (foe == null) {
                // v2.28.0 (Alexandre: an animation where it lies down and sleeps) - at night on its nest it sleeps; by
                // day now and then a nap there between two rounds
                boolean onNest = m.home != null && m.blockPosition().closerThan(m.home, 7.0);
                long day = level.getDayTime() % 24000L;
                boolean night = day > 13000L && day < 23000L;
                if (onNest && !perch && !m.busy() && (night || now >= nextNap && m.getRandom().nextInt(600) == 0)) {
                    asleep = true;
                    sleepUntil = night ? now + (23000L - day) : now + 1200 + m.getRandom().nextInt(1200);
                    nextNap = now + 6000 + m.getRandom().nextInt(6000);
                    m.perform(0, m.getYRot(), "vesh.coucher");
                    return;
                }
                if (nextRound == 0L) {
                    nextRound = now + 200 + m.getRandom().nextInt(400);
                }
                if (perch && now >= perchUntil || !perch && now >= nextRound) {
                    perch = false;
                    if (now >= nextRound) {
                        roundUntil = now + 1200 + m.getRandom().nextInt(1200);
                        nextRound = now + 2400 + m.getRandom().nextInt(1800);
                    }
                    waypoint = null;
                    takeOff(now);
                } else if (!m.busy() && m.getRandom().nextInt(perch ? 120 : 400) == 0) {
                    // it watches its lands, growls
                    m.perform(0, m.getYRot() + (m.getRandom().nextFloat() - 0.5F) * 120.0F, m.getRandom().nextBoolean() ? "vesh.braises" : "vesh.repos");
                    if (m.getRandom().nextInt(3) == 0) {
                        m.playKind("growl");
                    }
                }
                return;
            }
            double d = m.distanceTo(foe);
            m.faceYaw(m.yawTo(foe.position()), 12.0F);
            if (d > 12.0 || foe.getY() > m.getY() + 3.0) {
                takeOff(now);
                return;
            }
            if (now < nextAct || m.busy()) {
                return;
            }
            float side = Math.abs(Mth.wrapDegrees(m.yawTo(foe.position()) - m.yBodyRot));
            if (d < 8.0 && side > 55.0F) {
                start("vesh.combat.queue", now, foe, 50);
            } else if (d < 7.0 + m.getBbWidth() * 0.5) {
                start(m.getRandom().nextInt(3) == 0 ? "vesh.combat.souffle_sol" : "vesh.combat.morsure_sol", now, foe, 30);
            } else {
                start("vesh.combat.souffle_sol", now, foe, 60);
            }
        }

        private void wake(long now, LivingEntity by) {
            asleep = false;
            m.asleep = false;
            m.motion = null;
            wakeAt = now;
            m.perform(0, by != null ? m.yawTo(by.position()) : m.getYRot(), "vesh.reveil");
            m.playKind("growl");
            if (by != null && m.getTarget() == null) {
                m.setTarget(by);
            }
        }

        private void takeOff(long now) {
            mode = 1;
            modeAt = now;
            m.perform(0, m.getYRot(), "vesh.decollage");
            m.playKind("wings");
        }

        private void fly(ServerLevel level, long now, LivingEntity foe) {
            Vec3 centre;
            double radius;
            double alt;
            Vec3 to;
            double speed = 16.0;
            if (foe != null) {
                // it wheels about its prey, keeping it on its inner side, close enough to strike
                centre = foe.position();
                radius = 15.0;
                alt = 9.0;
                angle += 0.045;
                to = centre.add(Math.cos(angle) * radius, alt, Math.sin(angle) * radius);
            } else if (now < roundUntil && retreatUntil == 0L) {
                // its round: from height to height over its territory (48 to 80 blocks from its nest)
                if (waypoint == null || waypoint.distanceTo(m.position()) < 8.0) {
                    if (waypoint != null && m.getRandom().nextInt(4) == 0) {
                        // a halt on a height to watch
                        land(level, now, waypoint.add(0, -20, 0));
                        perch = true;
                        perchUntil = now + 300 + m.getRandom().nextInt(300);
                        waypoint = null;
                        return;
                    }
                    double a = m.getRandom().nextDouble() * Math.PI * 2, r = 48 + m.getRandom().nextDouble() * 32;
                    int x = Mth.floor(m.home.getX() + Math.cos(a) * r), z = Mth.floor(m.home.getZ() + Math.sin(a) * r);
                    int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    waypoint = new Vec3(x + 0.5, Math.max(y, m.home.getY()) + 20 + m.getRandom().nextInt(10), z + 0.5);
                }
                to = waypoint;
                speed = 14.0;
            } else {
                // back to its nest
                centre = Vec3.atBottomCenterOf(m.home);
                if (centre.distanceTo(m.position()) < 30.0) {
                    land(level, now, centre);
                    return;
                }
                to = centre.add(0, 16, 0);
            }
            // v2.28.0 - its speed builds up after the take-off (4 blocks/s, then 4 more each second)
            speed = Math.min(speed, 4.0 + (now - flightAt) / 20.0 * 4.0);
            float before = m.getYRot();
            m.steer(to, speed, 5.0F);
            float turn = Mth.wrapDegrees(m.getYRot() - before);
            boolean climbing = m.getDeltaMovement().y > 0.04 || now - flightAt < 80;
            // between glides, a bout of wing beats now and then (it does not glide for ever)
            boolean beat = (now + m.getId() * 37L) % 240L < 40L;
            m.motion = climbing || beat ? "vesh.battement" : Math.abs(turn) > 2.5F ? (turn > 0 ? "vesh.virage_d" : "vesh.virage_g") : "vesh.plane";
            if (climbing && now % 36 == 0) {
                m.playKind("wings");
            }
            if (foe == null) {
                return;
            }
            double d = m.distanceTo(foe);
            boolean sees = m.getSensing().hasLineOfSight(foe);
            float facing = Math.abs(Mth.wrapDegrees(m.yawTo(foe.position()) - m.getYRot()));
            if (now >= nextAct && sees) {
                // v2.27.0 - each attack where it serves: the bite up close, the jet when its prey is before it and near,
                // the dive on a prey standing in the open, the fireball from afar
                int roll = m.getRandom().nextInt(10);
                if (d < 6.0 + m.getBbWidth() * 0.5) {
                    start("vesh.combat.morsure_air", now, foe, 25);
                } else if (roll < 3 && foe.onGround() && d < 28.0 && d > 9.0) {
                    start("vesh.combat.chasse", now, foe, 100);
                } else if (d < 20.0 && facing < 70.0F) {
                    start("vesh.combat.souffle_air", now, foe, 50);
                } else if (d < 40.0) {
                    start("vesh.combat.boule", now, foe, 45);
                }
                return;
            }
            // a long time in the air with its prey on the ground close by: it comes down to fight
            if (t2(now) > 25.0F && foe.onGround() && d < 14.0) {
                land(level, now, foe.position().add(foe.position().subtract(m.position()).multiply(1, 0, 1).normalize().scale(-6.0)));
            }
        }

        private void land(ServerLevel level, long now, Vec3 at) {
            BlockPos g = BlockPos.containing(at.x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z)), at.z);
            landAt = Vec3.atBottomCenterOf(g);
            double dist = m.position().distanceTo(landAt);
            if (dist > 3.0) {
                // v2.28.0 - it comes down a glide slope, slowing as it nears, its wings beating to brake at the end
                double flat = Math.sqrt(m.position().subtract(landAt).horizontalDistanceSqr());
                m.steer(landAt.add(0, 1.0 + flat * 0.35, 0), Math.max(3.0, Math.min(12.0, dist * 0.6)), 8.0F);
                m.motion = dist < 10.0 ? "vesh.battement" : "vesh.plane";
                if (dist > 4.0) {
                    return;
                }
            }
            mode = 3;
            modeAt = now;
            m.motion = null;
            m.perform(0, m.getYRot(), "vesh.atterrissage");
        }

        private void start(String clip, long now, LivingEntity foe, int cooldown) {
            act = clip;
            actAt = now;
            actYaw = m.yawTo(foe.position());
            actTo = foe.position();
            done.clear();
            passes.clear();
            nextAct = now + (long) (m.species().duration(clip) * 20.0F) + cooldown;
            m.motion = null;
            m.perform(0, actYaw, clip);
            if (clip.equals("vesh.combat.chasse")) {
                m.playKind("dive");
            }
        }

        private void runAct(ServerLevel level, long now, LivingEntity foe) {
            float time = t(now);
            float dur = m.species().duration(act);
            boolean flying = m.airborne();
            if (!flying && foe != null && !act.equals("vesh.combat.queue") && time < 1.6F) {
                // v2.27.0 - on the ground too it turns to its prey while it strikes (it aimed badly)
                actYaw = Mth.approachDegrees(actYaw, m.yawTo(foe.position()), 6.0F);
                m.setLockedYaw(actYaw);
            }
            if (flying && !act.equals("vesh.combat.chasse")) {
                // it holds in the air while it strikes
                m.setDeltaMovement(m.getDeltaMovement().scale(0.85));
                if (foe != null) {
                    actYaw = Mth.approachDegrees(actYaw, m.yawTo(foe.position()), 8.0F);
                    m.setLockedYaw(actYaw);
                }
            }
            switch (act) {
                case "vesh.combat.morsure_sol", "vesh.combat.morsure_air" -> {
                    if (time >= 0.79F && done.add(1)) {
                        Vec3 mouth = m.position().add(LegionBrain.forward(actYaw).scale(m.getBbWidth() * 0.5 + 2.2)).add(0, flying ? 0.5 : 1.6, 0);
                        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(mouth, mouth).inflate(3.0), e -> e != m && foe(e))) {
                            LegionBrain.hurt(m, e, LegionBrain.attack(m), 0.8);
                        }
                        m.playKind("bite");
                    }
                }
                case "vesh.combat.queue" -> {
                    if (time >= 0.70F && time <= 1.10F) {
                        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(8.0, 2.0, 8.0), e -> e != m && foe(e))) {
                            float side = Math.abs(Mth.wrapDegrees(m.yawTo(e.position()) - actYaw));
                            if (side > 50.0F && e.distanceTo(m) < 8.0F + e.getBbWidth() && done.add(1000 + e.getId())) {
                                LegionBrain.hurt(m, e, LegionBrain.attack(m) * 0.8F, 1.8);
                                m.playKind("tail_hit");
                            }
                        }
                    }
                    if (time >= 0.55F && done.add(2)) {
                        m.playKind("tail");
                    }
                }
                case "vesh.combat.souffle_sol", "vesh.combat.souffle_air" -> breath(level, now, time, foe, flying);
                case "vesh.combat.boule" -> {
                    if (time >= 0.80F && done.add(1) && foe != null) {
                        Vec3 mouth = mouth(time, flying);
                        // v2.27.0 - aimed where its prey will be (its speed over the flight)
                        Vec3 aim = foe.position().add(0, foe.getBbHeight() * 0.5, 0);
                        double flight = aim.distanceTo(mouth) / 1.6;
                        aim = aim.add(foe.getDeltaMovement().multiply(1, 0, 1).scale(flight));
                        Vec3 dir = aim.subtract(mouth).normalize();
                        var ball = new dev.behemothmoon.entity.DrakeFireball(dev.behemothmoon.registry.ModEntities.DRAKE_FIREBALL.get(), level);
                        ball.setOwner(m);
                        ball.setPos(mouth.x, mouth.y, mouth.z);
                        ball.xPower = dir.x * 0.12;
                        ball.yPower = dir.y * 0.12;
                        ball.zPower = dir.z * 0.12;
                        ball.setDeltaMovement(dir.scale(1.6));
                        ball.damage = LegionBrain.attack(m) * 0.9F;
                        level.addFreshEntity(ball);
                        m.playKind("fireball");
                    }
                }
                case "vesh.combat.chasse" -> chasse(level, now, time, foe);
                default -> {
                }
            }
            if (time >= dur) {
                m.stopActions();
                act = null;
                if (!m.airborne() && mode == 2) {
                    mode = 0;
                    modeAt = now;
                }
            }
        }

        private boolean foe(LivingEntity e) {
            if (e instanceof net.minecraft.world.entity.player.Player p) {
                return !p.isCreative() && !p.isSpectator();
            }
            return e == m.getTarget() || e.getLastHurtByMob() == m;
        }

        private Vec3 mouth(float time, boolean flying) {
            String key = act + "@gueule";
            float[] local = m.species().fxAt(key, time);
            if (local != null) {
                Vec3[] w = m.fxWorld(local, actYaw);
                return w[0].add(w[1].scale(1.2));
            }
            return m.position().add(LegionBrain.forward(actYaw).scale(m.getBbWidth() * 0.5 + 2.5)).add(0, flying ? 0.5 : 2.0, 0);
        }

        /** The great jet from the mouth (0.56 to 1.61 s), stopped by the first solid block; one pass a victim each 0.25 s. */
        private void breath(ServerLevel level, long now, float time, LivingEntity foe, boolean flying) {
            if (time >= 0.5F && done.add(9)) {
                m.playKind("breath");
            }
            if (time >= 1.74F && time < 2.2F && now % 3 == 0) {
                Vec3 p = mouth(time, flying);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, p.x, p.y, p.z, 4, 0.3, 0.3, 0.3, 0.02);
                if (done.add(8)) {
                    m.playKind("breath_end");
                }
            }
            if (time < 0.56F || time > 1.61F) {
                return;
            }
            Vec3 mouth = mouth(time, flying);
            Vec3 dir = foe != null ? foe.position().add(0, foe.getBbHeight() * 0.5, 0).subtract(mouth).normalize() : LegionBrain.forward(actYaw);
            Vec3 ahead = LegionBrain.forward(actYaw);
            if (new Vec3(dir.x, 0, dir.z).normalize().dot(ahead) < Math.cos(Math.toRadians(70))) {
                dir = new Vec3(ahead.x, -0.35, ahead.z).normalize();
            }
            double len = 20.0;
            var hit = level.clip(new ClipContext(mouth, mouth.add(dir.scale(len)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, m));
            double reach = hit.getType() == HitResult.Type.MISS ? len : hit.getLocation().distanceTo(mouth);
            // v2.27.0 - a roaring jet of fire drawn as light: puffs leave the mouth along the jet, swell and redden as they go
            for (int i = 0; i < 8; i++) {
                double sp = 1.4 + m.getRandom().nextDouble() * 0.5;
                Vec3 v = dir.scale(sp).add((m.getRandom().nextDouble() - 0.5) * 0.12, (m.getRandom().nextDouble() - 0.5) * 0.12, (m.getRandom().nextDouble() - 0.5) * 0.12);
                Vec3 p = mouth.add(dir.scale(m.getRandom().nextDouble() * 1.2));
                level.sendParticles(dev.behemothmoon.registry.ModParticles.FLAMME_DRAKE.get(), p.x, p.y, p.z, 0, v.x, v.y, v.z, 1.0);
            }
            level.sendParticles(dev.behemothmoon.registry.ModParticles.BRAISE.get(), mouth.x, mouth.y, mouth.z, 3, 0.3, 0.3, 0.3, 0.25);
            if (hit.getType() != HitResult.Type.MISS) {
                Vec3 p = hit.getLocation();
                level.sendParticles(dev.behemothmoon.registry.ModParticles.FLAMME_DRAKE.get(), p.x, p.y + 0.3, p.z, 3, 0.6, 0.2, 0.6, 0.05);
                if (now % 6 == 0 && net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(level, m)) {
                    BlockPos f = BlockPos.containing(p).relative(((net.minecraft.world.phys.BlockHitResult) hit).getDirection());
                    if (level.isEmptyBlock(f) && net.minecraft.world.level.block.BaseFireBlock.canBePlacedAt(level, f, net.minecraft.core.Direction.UP)) {
                        level.setBlockAndUpdate(f, net.minecraft.world.level.block.BaseFireBlock.getState(level, f));
                    }
                }
            }
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(mouth, mouth.add(dir.scale(reach))).inflate(2.5), e -> e != m && foe(e))) {
                Vec3 rel = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(mouth);
                double along = rel.dot(dir);
                if (along < 0 || along > reach + 1.0 || rel.subtract(dir.scale(along)).length() > 1.0 + along * 0.12 + e.getBbWidth() * 0.5) {
                    continue;
                }
                Long last = passes.get(e.getId());
                if (last == null || now - last >= 5) {
                    passes.put(e.getId(), now);
                    LegionBrain.hurt(m, e, LegionBrain.attack(m) * 0.3F, 0.0);
                    e.setSecondsOnFire(4);
                }
            }
        }

        /** The Chasse: the dive onto the place its prey stood; the shock when the feet touch the ground (1.542 s). */
        private void chasse(ServerLevel level, long now, float time, LivingEntity foe) {
            if (time < 1.542F) {
                Vec3 to = actTo.add(m.position().subtract(actTo).multiply(1, 0, 1).normalize().scale(2.0));
                double d = to.distanceTo(m.position());
                double left = Math.max(0.05, 1.542 - time);
                Vec3 v = to.subtract(m.position()).scale(Math.min(1.0, 1.0 / (left * 20.0)));
                m.setDeltaMovement(v.length() > 2.2 ? v.normalize().scale(2.2) : v);
                m.setLockedYaw(m.yawTo(actTo));
                if (d < 1.0 || m.onGround() && time > 0.8F) {
                    actAt = now - 31; // the ground is there: the impact now
                }
                return;
            }
            if (!done.add(1)) {
                return;
            }
            air(false);
            mode = 0;
            modeAt = now;
            Vec3 c = m.position();
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(6.0, 2.5, 6.0), e -> e != m && foe(e))) {
                double d = e.distanceTo(m) - m.getBbWidth() * 0.5;
                if (d < 6.0 && LegionBrain.clear(level, c.add(0, 1.0, 0), e.position().add(0, e.getBbHeight() * 0.5, 0), m)) {
                    LegionBrain.hurt(m, e, LegionBrain.attack(m) * (d < 2.5 ? 1.2F : 0.8F), 1.6);
                    e.push(0, 0.5, 0);
                }
            }
            var under = level.getBlockState(m.blockPosition().below());
            level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, under.isAir() ? net.minecraft.world.level.block.Blocks.BASALT.defaultBlockState() : under),
                    c.x, c.y + 0.3, c.z, 120, 3.5, 0.3, 3.5, 0.2);
            level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 0.5, c.z, 6, 2.5, 0.3, 2.5, 0.0);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y + 0.3, c.z, 30, 4.0, 0.2, 4.0, 0.02);
            m.playKind("dive_hit");
        }

        @Override
        public void stop() {
            air(false);
        }
    }
}
