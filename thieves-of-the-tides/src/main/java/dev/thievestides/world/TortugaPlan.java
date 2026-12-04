package dev.thievestides.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.thievestides.ThievesTides;
import dev.thievestides.fort.FortPlans;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Tortuga as tools/make_tortuga.py drew it: columns of runs of blocks (plan space, y = 0 the first layer above the
 * sea), sorted into 16x16 buckets so each chunk only looks at its own columns.
 */
public final class TortugaPlan {
    /** One column: x, z, the fill under it (palette index or -1), then runs of [y0, palette index, length]. */
    public record Column(int x, int z, int base, int[] runs) {}

    public final List<BlockState> palette = new ArrayList<>();
    public final Map<Long, List<Column>> buckets = new HashMap<>();
    public final List<FortPlans.Marker> markers = new ArrayList<>();
    public final Map<Long, List<FortPlans.Marker>> markerBuckets = new HashMap<>();
    public int minX, minY, minZ, maxX, top, maxZ;

    private static TortugaPlan plan, navyBase;

    public static synchronized TortugaPlan get() {
        if (plan == null) plan = load("/data/" + ThievesTides.MODID + "/islands/tortuga.json.gz");
        return plan;
    }

    /** The Admiral's base (tools/make_navy_base.py): the same format, its runs differing from the sea (see NavyBasePiece). */
    public static synchronized TortugaPlan navyBase() {
        if (navyBase == null) navyBase = load("/data/" + ThievesTides.MODID + "/islands/navy_base.json.gz");
        return navyBase;
    }

    public static long bucket(int x, int z) {
        return ((long) (x >> 4) << 32) | ((z >> 4) & 0xFFFFFFFFL);
    }

    private static TortugaPlan load(String path) {
        try (InputStream raw = TortugaPlan.class.getResourceAsStream(path)) {
            if (raw == null) throw new IllegalStateException("missing " + path);
            JsonObject o = JsonParser.parseReader(new InputStreamReader(new GZIPInputStream(raw), StandardCharsets.UTF_8)).getAsJsonObject();
            TortugaPlan p = new TortugaPlan();
            for (JsonElement e : o.getAsJsonArray("palette")) p.palette.add(FortPlans.parse(e.getAsString()));
            for (JsonElement e : o.getAsJsonArray("cols")) {
                JsonArray a = e.getAsJsonArray();
                int[] runs = new int[a.size() - 3];
                for (int i = 0; i < runs.length; i++) runs[i] = a.get(i + 3).getAsInt();
                Column c = new Column(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), runs);
                p.buckets.computeIfAbsent(bucket(c.x, c.z), k -> new ArrayList<>()).add(c);
            }
            for (JsonElement e : o.getAsJsonArray("markers")) {
                JsonArray a = e.getAsJsonArray();
                String m = a.get(3).getAsString().substring(1);
                String kind = m, arg = "";
                int i = m.indexOf('[');
                if (i >= 0) {
                    kind = m.substring(0, i);
                    arg = m.substring(i + 1, m.length() - 1);
                }
                FortPlans.Marker mk = new FortPlans.Marker(new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()), kind, arg);
                p.markers.add(mk);
                p.markerBuckets.computeIfAbsent(bucket(mk.pos().getX(), mk.pos().getZ()), k -> new ArrayList<>()).add(mk);
            }
            JsonArray b = o.getAsJsonArray("bounds");
            p.minX = b.get(0).getAsInt();
            p.minY = b.get(1).getAsInt();
            p.minZ = b.get(2).getAsInt();
            p.maxX = b.get(3).getAsInt();
            p.top = b.get(4).getAsInt();
            p.maxZ = b.get(5).getAsInt();
            return p;
        } catch (Exception e) {
            throw new IllegalStateException("Thieves of the Tides: cannot read the plan " + path, e);
        }
    }
}
