package dev.behemothmoon.robot;

import dev.behemothmoon.config.BMConfig;
import dev.behemothmoon.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.ForgeEventFactory;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * v2.52.0 - how the Create robot of AutonomRobotic gets about, where it used to stop dead:
 * <ul>
 * <li>on soul sand, mud and the like, one pixel or two lower than a whole block: the robot waited to be exactly at the height of the next step of its
 * way, which it never was, and stayed there;</li>
 * <li>where there is nothing to stand on: it lays {@link Planches} under its next step, up to an ore high above it, over a hole, or down again.</li>
 * </ul>
 * The mixins of {@code mixin/robot} ask here.
 */
public final class Chantier {

    private Chantier() {
    }

    // ---- standing

    /** The block its feet are in: on soul sand, the one above it and not the sand itself. */
    public static BlockPos pieds(Entity robot, BlockPos at) {
        double y = robot.getY() - Math.floor(robot.getY());
        return robot.onGround() && y >= 0.8D ? at.above() : at;
    }

    /** At this step of its way: in the middle of it, and standing at about its height. */
    public static boolean arrive(Object taches, @Nullable BlockPos pas) {
        Mob robot = robot(taches);
        if (robot == null || pas == null || !robot.onGround()) {
            return false;
        }
        double x = robot.getX() - pas.getX() - 0.5D, y = robot.getY() - pas.getY(), z = robot.getZ() - pas.getZ() - 0.5D;
        return x * x + z * z < 0.01D && y > -0.25D && y < 0.3D;
    }

    /** A block that is nearly whole carries the robot as well as a whole one. */
    public static boolean porte(BlockGetter w, BlockPos at, BlockState s) {
        if (s.isFaceSturdy(w, at, Direction.UP)) {
            return true;
        }
        VoxelShape f = s.getCollisionShape(w, at);
        return !f.isEmpty() && f.max(Direction.Axis.Y) >= 0.8D && f.max(Direction.Axis.Y) <= 1.0D && f.min(Direction.Axis.X) <= 0.0D && f.max(Direction.Axis.X) >= 1.0D
                && f.min(Direction.Axis.Z) <= 0.0D && f.max(Direction.Axis.Z) >= 1.0D;
    }

    // ---- building

    public static boolean planche(BlockState s) {
        return s.is(ModBlocks.PLANCHES.get());
    }

    /** Its own planks, in its way: it may take them off, but not when that would let the lava in. */
    public static boolean enlevable(Level w, BlockPos at) {
        return planche(w.getBlockState(at)) && Planches.avant(w, at).getFluidState().isEmpty();
    }

    /** What it costs the robot to have something to stand on at {@code at}: nothing if there is, a little if it can lay a plank, infinity otherwise. */
    public static double sol(Object chemin, BlockPos at) {
        Mob robot = robot(chemin);
        if (robot == null || !robot.level().isLoaded(at)) {
            return Double.POSITIVE_INFINITY;
        }
        Level w = robot.level();
        BlockState s = w.getBlockState(at);
        if (porte(w, at, s)) {
            return 0.0D;
        }
        if (!libre(w, at, s)) {
            return Double.POSITIVE_INFINITY;
        }
        // (one step up and one plank cost what the robot expects of a step: it goes straight for the ore, without trying everything around)
        return s.isAir() ? 1.75D : s.getFluidState().isEmpty() ? 2.5D : s.getFluidState().is(net.minecraft.tags.FluidTags.LAVA) ? 9.0D : 3.0D;
    }

    private static boolean libre(Level w, BlockPos at, BlockState s) {
        return BMConfig.ROBOT_BUILDS.get() && !w.isOutsideBuildHeight(at) && (s.isAir() || s.canBeReplaced() && !s.hasBlockEntity() && !s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF));
    }

    /** Under its next step: what is there, or a plank. */
    public static boolean pose(Object taches, BlockGetter monde, BlockPos at, BlockState s) {
        if (porte(monde, at, s)) {
            return true;
        }
        Mob robot = robot(taches);
        if (robot == null || !(robot.level() instanceof ServerLevel w) || !libre(w, at, s) || !permis(robot, at)
                || !w.getEntitiesOfClass(LivingEntity.class, new AABB(at), e -> e != robot && e.isAlive()).isEmpty()) {
            return false;
        }
        BlockSnapshot photo = BlockSnapshot.create(w.dimension(), w, at);
        // (flowing water or lava flows back by itself)
        BlockState avant = !s.getFluidState().isEmpty() && !s.getFluidState().isSource() ? Blocks.AIR.defaultBlockState() : s;
        w.setBlock(at, ModBlocks.PLANCHES.get().defaultBlockState(), Block.UPDATE_ALL);
        if (w.getBlockEntity(at) instanceof Planches.Entite e) {
            e.avant(avant);
        }
        FakePlayer acteur = acteur(robot);
        if (acteur != null && ForgeEventFactory.onBlockPlace(acteur, photo, Direction.UP)) {
            photo.restore(true, false);
            return false;
        }
        robot.swing(InteractionHand.MAIN_HAND);
        w.playSound(null, at, SoundType.WOOD.getPlaceSound(), SoundSource.BLOCKS, 0.7F, 0.9F);
        return true;
    }

    /** What burns or stings is not a wall, but not a way either. */
    public static double malsain(Object chemin, BlockPos at) {
        Mob robot = robot(chemin);
        BlockState s = robot == null ? Blocks.AIR.defaultBlockState() : robot.level().getBlockState(at);
        return s.is(BlockTags.FIRE) || s.is(Blocks.SWEET_BERRY_BUSH) || s.is(Blocks.WITHER_ROSE) || s.is(Blocks.POWDER_SNOW) ? 15.0D : 0.0D;
    }

    // ---- into AutonomRobotic

    @Nullable
    private static Field duChemin;
    @Nullable
    private static Field desTaches;
    @Nullable
    private static Method permitted;
    @Nullable
    private static Method actor;

    /** The robot of a path ("robot") or of its tasks ("r"). */
    @Nullable
    static Mob robot(Object de) {
        try {
            boolean chemin = de.getClass().getSimpleName().equals("ExcavationPath");
            Field f = chemin ? duChemin : desTaches;
            if (f == null) {
                f = de.getClass().getDeclaredField(chemin ? "robot" : "r");
                f.setAccessible(true);
                if (chemin) {
                    duChemin = f;
                } else {
                    desTaches = f;
                }
            }
            return f.get(de) instanceof Mob m ? m : null;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private static void lis() throws ReflectiveOperationException {
        if (permitted == null || actor == null) {
            for (Method m : Class.forName("fr.behemoon.robotics.behavior.RobotWork").getMethods()) {
                if (m.getName().equals("permitted") && m.getParameterCount() == 2) {
                    permitted = m;
                } else if (m.getName().equals("actor") && m.getParameterCount() == 1) {
                    actor = m;
                }
            }
        }
    }

    /** A place the robot may touch: its owner's rights, the rules of the world. */
    static boolean permis(Mob robot, BlockPos at) {
        try {
            lis();
            return permitted != null && Boolean.TRUE.equals(permitted.invoke(null, robot, at));
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    @Nullable
    private static FakePlayer acteur(Mob robot) {
        try {
            lis();
            return actor != null && actor.invoke(null, robot) instanceof FakePlayer f ? f : null;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
