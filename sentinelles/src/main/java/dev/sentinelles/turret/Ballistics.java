package dev.sentinelles.turret;

import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Trajectories of arrows and mortar shells, simulated tick by tick exactly like Minecraft moves them:
 * position += velocity, then velocity *= 0.99, then velocity.y -= gravity.
 */
public final class Ballistics {

    public static final double DRAG = 0.99;
    public static final double ARROW_GRAVITY = 0.05;
    public static final double SHELL_GRAVITY = 0.05;
    private static final int MAX_TICKS = 400;

    private Ballistics() {
    }

    // =================================================================== fixed speed (arrows): find the pitch

    /** Low-arc velocity of the given speed that passes through {@code target}, or null if out of reach. */
    @Nullable
    public static Vec3 solveFixedSpeed(Vec3 from, Vec3 target, double speed, double gravity) {
        double dx = target.x - from.x;
        double dz = target.z - from.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        double dy = target.y - from.y;
        if (horizontal < 0.3) {
            return new Vec3(0, Math.signum(dy) * speed, 0);
        }
        double low = Math.toRadians(-80);
        double high = Math.toRadians(42);
        if (heightAt(horizontal, speed, high, gravity) < dy) {
            return null;
        }
        if (heightAt(horizontal, speed, low, gravity) > dy) {
            return null;
        }
        for (int i = 0; i < 32; i++) {
            double mid = (low + high) / 2.0;
            if (heightAt(horizontal, speed, mid, gravity) < dy) {
                low = mid;
            } else {
                high = mid;
            }
        }
        double pitch = (low + high) / 2.0;
        double h = speed * Math.cos(pitch);
        return new Vec3(dx / horizontal * h, speed * Math.sin(pitch), dz / horizontal * h);
    }

    /** Height reached when the projectile has covered {@code horizontal} blocks (-inf if it never does). */
    private static double heightAt(double horizontal, double speed, double pitch, double gravity) {
        double vx = speed * Math.cos(pitch);
        double vy = speed * Math.sin(pitch);
        double x = 0;
        double y = 0;
        for (int t = 0; t < MAX_TICKS; t++) {
            double nx = x + vx;
            double ny = y + vy;
            if (nx >= horizontal) {
                double f = (horizontal - x) / Math.max(1.0E-9, nx - x);
                return y + (ny - y) * f;
            }
            vx *= DRAG;
            vy = vy * DRAG - gravity;
            x = nx;
            y = ny;
        }
        return Double.NEGATIVE_INFINITY;
    }

    // =================================================================== fixed angle (mortar): find the speed

    /** Velocity launched at {@code angle} (radians above horizontal) that comes down on {@code target}. */
    @Nullable
    public static Vec3 solveFixedAngle(Vec3 from, Vec3 target, double angle, double gravity, double maxSpeed) {
        double dx = target.x - from.x;
        double dz = target.z - from.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        if (horizontal < 0.5) {
            return null;
        }
        double dy = target.y - from.y;
        double low = 0.05;
        double high = maxSpeed;
        if (reach(high, angle, dy, gravity) < horizontal) {
            return null;
        }
        if (reach(low, angle, dy, gravity) > horizontal) {
            return null;
        }
        for (int i = 0; i < 32; i++) {
            double mid = (low + high) / 2.0;
            if (reach(mid, angle, dy, gravity) < horizontal) {
                low = mid;
            } else {
                high = mid;
            }
        }
        double speed = (low + high) / 2.0;
        double h = speed * Math.cos(angle);
        return new Vec3(dx / horizontal * h, speed * Math.sin(angle), dz / horizontal * h);
    }

    /** Horizontal distance covered when the projectile comes back down to {@code dy} (-1 if it never rises to it). */
    private static double reach(double speed, double angle, double dy, double gravity) {
        double vx = speed * Math.cos(angle);
        double vy = speed * Math.sin(angle);
        double x = 0;
        double y = 0;
        for (int t = 0; t < MAX_TICKS; t++) {
            double nx = x + vx;
            double ny = y + vy;
            vx *= DRAG;
            vy = vy * DRAG - gravity;
            if (vy < 0 && ny <= dy && y >= dy) {
                double f = (y - dy) / Math.max(1.0E-9, y - ny);
                return x + (nx - x) * f;
            }
            if (vy < 0 && ny < dy && y < dy) {
                return -1; // the apex is below the target: unreachable at this speed
            }
            x = nx;
            y = ny;
        }
        return x;
    }

    // =================================================================== path

    /**
     * The points the projectile goes through, from {@code from}, until it comes down below {@code stopY} or has
     * travelled {@code maxHorizontal} blocks horizontally.
     */
    public static List<Vec3> path(Vec3 from, Vec3 velocity, double gravity, double stopY, double maxHorizontal) {
        List<Vec3> points = new ArrayList<>();
        Vec3 p = from;
        Vec3 v = velocity;
        points.add(p);
        for (int t = 0; t < MAX_TICKS; t++) {
            p = p.add(v);
            points.add(p);
            v = new Vec3(v.x * DRAG, v.y * DRAG - gravity, v.z * DRAG);
            double hx = p.x - from.x;
            double hz = p.z - from.z;
            if ((v.y < 0 && p.y < stopY - 2.0) || hx * hx + hz * hz > maxHorizontal * maxHorizontal) {
                break;
            }
        }
        return points;
    }
}
