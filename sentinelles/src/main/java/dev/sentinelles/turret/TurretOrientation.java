package dev.sentinelles.turret;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Turrets stick to the face they were placed on: floor, ceiling or any wall. The model is built standing on the
 * floor (local +Y = up); {@code facing} is where local +Y points in the world. The rotation is exactly the one the
 * blockstate applies to the model (x then y, like a lightning rod), so the base, the head and the server's aim
 * all agree.
 */
public final class TurretOrientation {

    private TurretOrientation() {
    }

    /** Blockstate rotation {x, y} in degrees for each facing (same table as vanilla lightning rods). */
    public static int[] angles(Direction facing) {
        return switch (facing) {
            case UP -> new int[]{0, 0};
            case DOWN -> new int[]{180, 0};
            case NORTH -> new int[]{90, 0};
            case SOUTH -> new int[]{90, 180};
            case EAST -> new int[]{90, 90};
            case WEST -> new int[]{90, 270};
        };
    }

    /** Local (model) to world rotation, around the block center. */
    public static Quaternionf rotation(Direction facing) {
        int[] a = angles(facing);
        return new Quaternionf().rotateY((float) Math.toRadians(-a[1])).rotateX((float) Math.toRadians(-a[0]));
    }

    /** A point given in block-local model coordinates (0..1) to its offset inside the block (0..1), rotated. */
    public static Vec3 localToBlock(Direction facing, double x, double y, double z) {
        Vector3f v = new Vector3f((float) (x - 0.5), (float) (y - 0.5), (float) (z - 0.5));
        rotation(facing).transform(v);
        return new Vec3(v.x() + 0.5, v.y() + 0.5, v.z() + 0.5);
    }

    /** A world direction expressed in the turret's local frame (where its base is "down"). */
    public static Vec3 worldToLocalDir(Direction facing, Vec3 dir) {
        Vector3f v = new Vector3f((float) dir.x, (float) dir.y, (float) dir.z);
        rotation(facing).conjugate().transform(v);
        return new Vec3(v.x(), v.y(), v.z());
    }

    /** The turret's unit "up" vector in the world (out of the face it is attached to). */
    public static Vec3 up(Direction facing) {
        return new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ());
    }

    /** Rotates boxes given in model pixels (0..16) to this facing. */
    public static VoxelShape shape(Direction facing, double[][] boxes) {
        VoxelShape shape = Shapes.empty();
        for (double[] b : boxes) {
            Vec3 c1 = localToBlock(facing, b[0] / 16.0, b[1] / 16.0, b[2] / 16.0);
            Vec3 c2 = localToBlock(facing, b[3] / 16.0, b[4] / 16.0, b[5] / 16.0);
            AABB box = new AABB(round(c1.x), round(c1.y), round(c1.z), round(c2.x), round(c2.y), round(c2.z));
            shape = Shapes.or(shape, Shapes.create(box));
        }
        return shape.optimize();
    }

    /** Removes float noise from the rotation (shapes must sit exactly on pixel boundaries). */
    private static double round(double value) {
        return Math.round(value * 16.0 * 1000.0) / 1000.0 / 16.0;
    }
}
