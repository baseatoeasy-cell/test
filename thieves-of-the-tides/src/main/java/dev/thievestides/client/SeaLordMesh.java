package dev.thievestides.client;

import dev.thievestides.ThievesTides;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * The Lord of the Seas' polygonal mesh, as tools/blender/sealord_export.py writes it (models/entity/sea_lord.slm):
 * the bones of his skeleton (their heads, in sixteenths of a block, Minecraft's model axes), the vertices with up to
 * four bones each, the triangles with their texture coordinates. Read once; SeaLordModel poses and draws it.
 */
public final class SeaLordMesh {
    public static final ResourceLocation FILE = ThievesTides.id("models/entity/sea_lord.slm");

    public final String[] boneNames;
    public final int[] parents;
    /** Head of each bone (pixels). */
    public final float[] heads;
    /** Vertex positions (pixels), then per vertex four bones and four weights. */
    public final float[] pos;
    public final short[] vBones;
    public final float[] vWeights;
    /** Triangles: three vertices; six texture coordinates; the bone that shows or hides it (-1 none); may it glow. */
    public final short[] tris;
    public final float[] uvs;
    public final short[] vis;
    public final boolean[] glow;
    private final Map<String, Integer> index = new HashMap<>();
    /** Vertices along Brise-Horizon's blade, from the guard to the point (for its spray). */
    public final int[] bladeLine;

    private SeaLordMesh(DataInputStream in) throws IOException {
        if (in.readInt() != 0x534C4D33) throw new IOException("not a Lord of the Seas mesh");
        in.readInt();
        int nb = in.readInt();
        boneNames = new String[nb];
        parents = new int[nb];
        heads = new float[nb * 3];
        for (int i = 0; i < nb; i++) {
            boneNames[i] = in.readUTF();
            parents[i] = in.readInt();
            heads[i * 3] = in.readFloat();
            heads[i * 3 + 1] = in.readFloat();
            heads[i * 3 + 2] = in.readFloat();
            index.put(boneNames[i], i);
        }
        int nv = in.readInt();
        pos = new float[nv * 3];
        vBones = new short[nv * 4];
        vWeights = new float[nv * 4];
        for (int i = 0; i < nv; i++) {
            pos[i * 3] = in.readFloat();
            pos[i * 3 + 1] = in.readFloat();
            pos[i * 3 + 2] = in.readFloat();
            for (int k = 0; k < 4; k++) {
                vBones[i * 4 + k] = in.readShort();
                vWeights[i * 4 + k] = in.readFloat();
            }
        }
        int nt = in.readInt();
        tris = new short[nt * 3];
        uvs = new float[nt * 6];
        vis = new short[nt];
        glow = new boolean[nt];
        for (int i = 0; i < nt; i++) {
            for (int k = 0; k < 3; k++) tris[i * 3 + k] = in.readShort();
            for (int k = 0; k < 6; k++) uvs[i * 6 + k] = in.readFloat();
            vis[i] = in.readShort();
            glow[i] = in.readByte() != 0;
        }
        // the blade: glowing triangles carried by the sabre, its vertices ordered by distance from the hand
        int sabre = bone("sabre");
        List<Integer> blade = new ArrayList<>();
        for (int t = 0; t < nt; t++) {
            if (sabre >= 0 && vis[t] == sabre && glow[t]) for (int k = 0; k < 3; k++) if (!blade.contains((int) tris[t * 3 + k])) blade.add((int) tris[t * 3 + k]);
        }
        float hx = sabre >= 0 ? heads[sabre * 3] : 0, hy = sabre >= 0 ? heads[sabre * 3 + 1] : 0, hz = sabre >= 0 ? heads[sabre * 3 + 2] : 0;
        blade.sort((a, b) -> Float.compare(dist2(a, hx, hy, hz), dist2(b, hx, hy, hz)));
        int n = Math.min(8, blade.size());
        bladeLine = new int[n];
        for (int i = 0; i < n; i++) bladeLine[i] = blade.get((int) ((blade.size() - 1) * (i / (float) Math.max(1, n - 1))));
    }

    private float dist2(int v, float x, float y, float z) {
        float dx = pos[v * 3] - x, dy = pos[v * 3 + 1] - y, dz = pos[v * 3 + 2] - z;
        return dx * dx + dy * dy + dz * dz;
    }

    public int bone(String name) {
        Integer i = index.get(name);
        return i == null ? -1 : i;
    }

    public int bones() {
        return boneNames.length;
    }

    public int vertices() {
        return pos.length / 3;
    }

    public int triangles() {
        return vis.length;
    }

    public static SeaLordMesh load() {
        return load(FILE);
    }

    /** Another mesh of the same format (the Admiral's, tools/blender/admiral_export.py). */
    public static SeaLordMesh load(ResourceLocation file) {
        try (InputStream raw = Minecraft.getInstance().getResourceManager().open(file);
             DataInputStream in = new DataInputStream(new GZIPInputStream(raw))) {
            return new SeaLordMesh(in);
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + file, e);
        }
    }
}
