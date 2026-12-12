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
            LivingEntity foe = m.getTarget();
            if (foe != null && (!foe.isAlive() || foe instanceof net.minecraft.world.entity.player.Player p && (p.isCreative() || p.isSpectator())
                    || foe.distanceToSqr(m) > 64 * 64)) {
                m.setTarget(null);
                foe = null;
            }
            if (act != null) {
                runAct(level, now, foe);
                return;
            }
            switch (mode) {
                case 0 -> ground(level, now, foe);
                case 1 -> {
                    // the take-off: wings open, the body leaves the ground at about 40 % of "decollage"
                    float k = t2(now) / m.species().duration("vesh.decollage");
                    if (k > 0.4F) {
                        air(true);
                        m.setDeltaMovement(m.getDeltaMovement().add(0, 0.12, 0));
                    }
                    if (k >= 1.0F) {
                        mode = 2;
                        modeAt = now;
                    }
                }
                case 2 -> fly(level, now, foe);
                case 3 -> {
                    if (m.onGround() || t2(now) > 6.0F) {
                        air(false);
                        mode = 0;
                        modeAt = now;
                    } else {
                        m.setDeltaMovement(m.getDeltaMovement().multiply(0.8, 1, 0.8).add(0, -0.04, 0));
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
                if (now >= nextRound) {
                    // its round over the nest, now and then
                    nextRound = now + 1600 + m.getRandom().nextInt(1600);
                    if (m.tickCount > 100) {
                        takeOff(now);
                    }
                } else if (!m.busy() && m.getRandom().nextInt(400) == 0) {
                    m.perform(0, m.getYRot(), "vesh.braises");
                    m.playKind("growl");
                }
                return;
            }
            double d = m.distanceTo(foe);
            m.faceYaw(m.yawTo(foe.position()), 6.0F);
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
            if (foe != null) {
                centre = foe.position();
                radius = 13.0;
                alt = 10.0;
            } else {
                centre = Vec3.atBottomCenterOf(m.home);
                radius = 22.0;
                alt = 18.0;
            }
            angle += 0.03;
            Vec3 to = centre.add(Math.cos(angle) * radius, alt, Math.sin(angle) * radius);
            float before = m.getYRot();
            m.steer(to, 16.0, 5.0F);
            float turn = Mth.wrapDegrees(m.getYRot() - before);
            boolean climbing = m.getDeltaMovement().y > 0.04;
            m.motion = climbing ? "vesh.battement" : Math.abs(turn) > 2.5F ? (turn > 0 ? "vesh.virage_d" : "vesh.virage_g") : "vesh.plane";
            if (climbing && now % 36 == 0) {
                m.playKind("wings");
            }
            if (foe == null) {
                if (t2(now) > 30.0F) {
                    land(level, now, Vec3.atBottomCenterOf(m.home));
                }
                return;
            }
            double d = m.distanceTo(foe);
            boolean sees = m.getSensing().hasLineOfSight(foe);
            if (now >= nextAct && sees) {
                int roll = m.getRandom().nextInt(10);
                if (d < 7.0) {
                    start("vesh.combat.morsure_air", now, foe, 30);
                } else if (roll < 3 && foe.onGround() && d < 26.0) {
                    start("vesh.combat.chasse", now, foe, 120);
                } else if (roll < 6 && d < 20.0) {
                    start("vesh.combat.souffle_air", now, foe, 70);
                } else if (d < 32.0) {
                    start("vesh.combat.boule", now, foe, 60);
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
            if (m.position().distanceTo(landAt) > 3.0) {
                m.steer(landAt.add(0, 1.0, 0), 12.0, 8.0F);
                m.motion = "vesh.plane";
                if (m.position().distanceTo(landAt) > 4.0) {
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
            if (flying && !act.equals("vesh.combat.chasse")) {
                // it holds in the air while it strikes
                m.setDeltaMovement(m.getDeltaMovement().scale(0.85));
                if (foe != null) {
                    actYaw = Mth.approachDegrees(actYaw, m.yawTo(foe.position()), 4.0F);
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
                        Vec3 dir = foe.position().add(0, foe.getBbHeight() * 0.5, 0).subtract(mouth).normalize();
                        var ball = new dev.behemothmoon.entity.DrakeFireball(dev.behemothmoon.registry.ModEntities.DRAKE_FIREBALL.get(), level);
                        ball.setOwner(m);
                        ball.setPos(mouth.x, mouth.y, mouth.z);
                        ball.xPower = dir.x * 0.12;
                        ball.yPower = dir.y * 0.12;
                        ball.zPower = dir.z * 0.12;
                        ball.setDeltaMovement(dir.scale(1.2));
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
            if (new Vec3(dir.x, 0, dir.z).normalize().dot(ahead) < Math.cos(Math.toRadians(45))) {
                dir = new Vec3(ahead.x, -0.35, ahead.z).normalize();
            }
            double len = 18.0;
            var hit = level.clip(new ClipContext(mouth, mouth.add(dir.scale(len)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, m));
            double reach = hit.getType() == HitResult.Type.MISS ? len : hit.getLocation().distanceTo(mouth);
            for (double k = 0.5; k < reach; k += 0.6) {
                Vec3 p = mouth.add(dir.scale(k));
                double spread = 0.15 + k * 0.12;
                level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 2, spread * 0.5, spread * 0.5, spread * 0.5, 0.03);
                if (k > 6 && m.getRandom().nextInt(4) == 0) {
                    level.sendParticles(ParticleTypes.LAVA, p.x, p.y, p.z, 1, spread * 0.3, spread * 0.3, spread * 0.3, 0.0);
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
