package dev.behemothmoon.cinema;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * v2.38.0 - one shot of a film: where the camera goes (keys: time, place, yaw, pitch, field of view), the hour of the
 * day it is seen at, the creatures that act in it and the blocks only the film shows (lights in a cave, ores).
 * Everything is stored relative to an origin block, so floats keep their precision far from the centre of the world.
 */
public final class Plan {

    /** time, x, y, z, yaw, pitch, fov. */
    public static final int CAMERA = 7;
    /** time, x, y, z, yaw (NaN: along the way it goes). */
    public static final int ACTOR = 5;

    /** The number of the shot in the script (1 to 10). */
    public int number;
    public float seconds;
    /** Day time at the start of the shot and how fast it runs (ticks a second); -1: the hour goes on from the shot before; -2: the real hour. */
    public int hour = -1;
    public float hourSpeed = 20.0F;
    /** The camera turns to the most beautiful part of the night sky (found by the client, which knows the moons). */
    public boolean sky;
    /** The hour is that of a dusk when Vesh, the red moon, hangs low in the frame (found by the client). */
    public boolean redMoon;

    /** Set only on the machine that shoots the film: which shots ("4+5"), of the world of which seed. */
    public static final boolean STUDIO = Boolean.getBoolean("behemothmoon.studio");
    public BlockPos origin = BlockPos.ZERO;
    public final List<float[]> camera = new ArrayList<>();
    public final List<Actor> actors = new ArrayList<>();
    public final List<Prop> props = new ArrayList<>();

    public record Prop(BlockPos at, String block) {
    }

    public static final class Actor {
        public String species = "";
        public int variant;
        public float scale = 1.0F;
        public final List<float[]> way = new ArrayList<>();
        /** "time|clip|loop". */
        public final List<String> clips = new ArrayList<>();
        /** "time|kind". */
        public final List<String> sounds = new ArrayList<>();
    }

    public Plan(int number, float seconds, BlockPos origin) {
        this.number = number;
        this.seconds = seconds;
        this.origin = origin;
    }

    public Plan hour(int hour, float speed) {
        this.hour = hour;
        this.hourSpeed = speed;
        return this;
    }

    public void cam(double t, Vec3 at, double yaw, double pitch, double fov) {
        camera.add(new float[]{(float) t, (float) (at.x - origin.getX()), (float) (at.y - origin.getY()), (float) (at.z - origin.getZ()),
                (float) yaw, (float) pitch, (float) fov});
    }

    /** A key of the camera looking at a point. */
    public void look(double t, Vec3 at, Vec3 target, double fov) {
        Vec3 d = target.subtract(at);
        cam(t, at, yaw(d), -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))), fov);
    }

    public static double yaw(Vec3 d) {
        return Math.toDegrees(Math.atan2(-d.x, d.z));
    }

    public Actor actor(String species) {
        Actor a = new Actor();
        a.species = species;
        actors.add(a);
        return a;
    }

    public void step(Actor a, double t, Vec3 at, double yaw) {
        a.way.add(new float[]{(float) t, (float) (at.x - origin.getX()), (float) (at.y - origin.getY()), (float) (at.z - origin.getZ()), (float) yaw});
    }

    public void step(Actor a, double t, Vec3 at) {
        step(a, t, at, Float.NaN);
    }

    /** Smooth way through the keys (Hermite with the slopes of the neighbours): value of column c at that time. */
    public static float at(List<float[]> keys, float t, int c, boolean angle) {
        int n = keys.size();
        if (n == 1 || t <= keys.get(0)[0]) {
            return keys.get(0)[c];
        }
        if (t >= keys.get(n - 1)[0]) {
            return keys.get(n - 1)[c];
        }
        int i = 0;
        while (i < n - 2 && t >= keys.get(i + 1)[0]) {
            i++;
        }
        float[] a = keys.get(i), b = keys.get(i + 1);
        float h = Math.max(1.0E-4F, b[0] - a[0]);
        float va = a[c], vb = va + delta(va, b[c], angle);
        float ma = (vb - va) / h, mb = ma;
        if (i > 0) {
            float[] p = keys.get(i - 1);
            ma = (vb - (va - delta(p[c], va, angle))) / Math.max(1.0E-4F, b[0] - p[0]);
        }
        if (i < n - 2) {
            float[] q = keys.get(i + 2);
            mb = (vb + delta(b[c], q[c], angle) - va) / Math.max(1.0E-4F, q[0] - a[0]);
        }
        float s = (t - a[0]) / h, s2 = s * s, s3 = s2 * s;
        return (2 * s3 - 3 * s2 + 1) * va + (s3 - 2 * s2 + s) * h * ma + (-2 * s3 + 3 * s2) * vb + (s3 - s2) * h * mb;
    }

    private static float delta(float from, float to, boolean angle) {
        return angle ? Mth.wrapDegrees(to - from) : to - from;
    }

    public Vec3 cameraAt(float t) {
        return new Vec3(origin.getX() + at(camera, t, 1, false), origin.getY() + at(camera, t, 2, false), origin.getZ() + at(camera, t, 3, false));
    }

    public Vec3 actorAt(Actor a, float t) {
        return new Vec3(origin.getX() + at(a.way, t, 1, false), origin.getY() + at(a.way, t, 2, false), origin.getZ() + at(a.way, t, 3, false));
    }

    // ------------------------------------------------------------------ saved and sent

    private static int[] pack(List<float[]> keys, int width) {
        int[] out = new int[keys.size() * width];
        for (int i = 0; i < keys.size(); i++) {
            for (int c = 0; c < width; c++) {
                out[i * width + c] = Float.floatToRawIntBits(keys.get(i)[c]);
            }
        }
        return out;
    }

    private static void unpack(int[] in, int width, List<float[]> keys) {
        for (int i = 0; i + width <= in.length; i += width) {
            float[] k = new float[width];
            for (int c = 0; c < width; c++) {
                k[c] = Float.intBitsToFloat(in[i + c]);
            }
            keys.add(k);
        }
    }

    private static ListTag strings(List<String> list) {
        ListTag out = new ListTag();
        list.forEach(s -> out.add(StringTag.valueOf(s)));
        return out;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("n", number);
        t.putFloat("s", seconds);
        t.putInt("h", hour);
        t.putFloat("hs", hourSpeed);
        t.putBoolean("sky", sky);
        t.putBoolean("moon", redMoon);
        t.putLong("o", origin.asLong());
        t.putIntArray("c", pack(camera, CAMERA));
        ListTag as = new ListTag();
        for (Actor a : actors) {
            CompoundTag x = new CompoundTag();
            x.putString("e", a.species);
            x.putInt("v", a.variant);
            x.putFloat("k", a.scale);
            x.putIntArray("w", pack(a.way, ACTOR));
            x.put("c", strings(a.clips));
            x.put("s", strings(a.sounds));
            as.add(x);
        }
        t.put("a", as);
        ListTag ps = new ListTag();
        for (Prop p : props) {
            CompoundTag x = new CompoundTag();
            x.putLong("p", p.at().asLong());
            x.putString("b", p.block());
            ps.add(x);
        }
        t.put("p", ps);
        return t;
    }

    public static Plan load(CompoundTag t) {
        Plan p = new Plan(t.getInt("n"), t.getFloat("s"), BlockPos.of(t.getLong("o")));
        p.hour = t.getInt("h");
        p.hourSpeed = t.getFloat("hs");
        p.sky = t.getBoolean("sky");
        p.redMoon = t.getBoolean("moon");
        unpack(t.getIntArray("c"), CAMERA, p.camera);
        for (Tag x : t.getList("a", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            Actor a = p.actor(c.getString("e"));
            a.variant = c.getInt("v");
            a.scale = c.getFloat("k");
            unpack(c.getIntArray("w"), ACTOR, a.way);
            c.getList("c", Tag.TAG_STRING).forEach(s -> a.clips.add(s.getAsString()));
            c.getList("s", Tag.TAG_STRING).forEach(s -> a.sounds.add(s.getAsString()));
        }
        for (Tag x : t.getList("p", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            p.props.add(new Prop(BlockPos.of(c.getLong("p")), c.getString("b")));
        }
        return p;
    }

    public static CompoundTag save(List<Plan> plans) {
        CompoundTag t = new CompoundTag();
        ListTag l = new ListTag();
        plans.forEach(p -> l.add(p.save()));
        t.put("plans", l);
        return t;
    }

    public static List<Plan> loadAll(CompoundTag t) {
        List<Plan> out = new ArrayList<>();
        t.getList("plans", Tag.TAG_COMPOUND).forEach(x -> out.add(load((CompoundTag) x)));
        return out;
    }
}
