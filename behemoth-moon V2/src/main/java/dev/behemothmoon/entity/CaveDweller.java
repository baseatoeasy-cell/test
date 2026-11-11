package dev.behemothmoon.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * The Burrowers live in the dark: they never leave the caves.
 * <ul>
 *     <li>Under the open sky by day, they turn to stone and crumble (no loot, no splitting).</li>
 *     <li>At night they refuse the open sky: when their prey goes up to the surface they stop at the cave mouth and
 *     wait; if they end up outside anyway, they head back in, and after a few seconds they dive back underground.</li>
 * </ul>
 */
public interface CaveDweller {

    /** Ticks a cave dweller may stand under the open sky at night before it dives back underground. */
    int EXPOSED_LIMIT = 60;

    static boolean underOpenSky(Level level, BlockPos pos) {
        return level.canSeeSky(pos) || level.canSeeSky(pos.above());
    }

    static boolean preyOutside(Mob mob) {
        LivingEntity target = mob.getTarget();
        return target != null && target.isAlive() && underOpenSky(mob.level(), target.blockPosition());
    }

    /** Daylight on it: it petrifies and crumbles. True if it is gone. */
    static boolean burnsInDaylight(Mob mob) {
        Level level = mob.level();
        if (!(level instanceof ServerLevel server) || !level.isDay() || !level.canSeeSky(BlockPos.containing(mob.getX(), mob.getEyeY(), mob.getZ()))) {
            return false;
        }
        crumble(server, mob, Blocks.DEEPSLATE.defaultBlockState());
        server.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 1.6F, 0.6F);
        server.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1.0F, 0.6F);
        server.sendParticles(ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getY() + mob.getBbHeight() * 0.5, mob.getZ(), 25,
                mob.getBbWidth() * 0.4, mob.getBbHeight() * 0.4, mob.getBbWidth() * 0.4, 0.02);
        mob.discard();
        return true;
    }

    /** Dives back into the ground (night, stuck under the open sky): a spray of earth and it is gone. */
    static void diveAway(Mob mob) {
        if (mob.level() instanceof ServerLevel server) {
            BlockState below = server.getBlockState(mob.blockPosition().below());
            crumble(server, mob, below.isAir() ? Blocks.DIRT.defaultBlockState() : below);
            server.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.4F, 0.6F);
        }
        mob.discard();
    }

    static void crumble(ServerLevel level, Mob mob, BlockState state) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), mob.getX(), mob.getY() + mob.getBbHeight() * 0.4, mob.getZ(),
                60, mob.getBbWidth() * 0.45, mob.getBbHeight() * 0.35, mob.getBbWidth() * 0.45, 0.15);
    }

    /**
     * Keeps a cave dweller in its caves (goal with the MOVE flag, above the attack goals): while its prey is under the
     * open sky it waits in the dark, watching; if it is outside itself, it walks back to the last dark spot it stood on.
     */
    class StayInCaveGoal extends Goal {

        private final Mob mob;
        @Nullable
        private BlockPos lastDark;
        private int exposed;

        public StayInCaveGoal(Mob mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        /** Called every tick by the mob (server): remembers where it is dark, counts the time under the sky. */
        public boolean tickWatch() {
            BlockPos pos = mob.blockPosition();
            if (!underOpenSky(mob.level(), pos)) {
                if (mob.onGround()) {
                    lastDark = pos;
                }
                exposed = 0;
                return false;
            }
            exposed++;
            if (exposed > EXPOSED_LIMIT) {
                diveAway(mob);
                return true;
            }
            return false;
        }

        @Override
        public boolean canUse() {
            return preyOutside(mob) || exposed > 0;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            if (target != null) {
                mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            }
            if (exposed > 0 && lastDark != null) {
                if (mob.getNavigation().isDone()) {
                    mob.getNavigation().moveTo(lastDark.getX() + 0.5, lastDark.getY(), lastDark.getZ() + 0.5, 1.2);
                }
            } else if (target != null) {
                // walks towards its prey through the cave, but stops before the first step under the open sky
                PathNavigation nav = mob.getNavigation();
                if (nav.isDone() && mob.tickCount % 10 == 0) {
                    nav.moveTo(target, 1.0);
                }
                Path path = nav.getPath();
                if (path != null && !path.isDone()) {
                    int next = path.getNextNodeIndex();
                    for (int i = next; i < Math.min(path.getNodeCount(), next + 3); i++) {
                        if (underOpenSky(mob.level(), path.getNodePos(i))) {
                            nav.stop(); // waits at the cave mouth
                            break;
                        }
                    }
                }
            }
        }

        @Override
        public void stop() {
            mob.getNavigation().stop();
        }
    }
}
