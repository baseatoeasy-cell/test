package dev.behemothmoon.client.glb;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * v2.17.0 - a glTF 2.0 binary (.glb) read as it is, for the creatures of Behemoon: the DA's models are skinned
 * triangle meshes (weights on several bones) that GeckoLib's cube models cannot hold, so the mod reads the GLB itself
 * and keeps everything: hierarchy and pivots (node TRS), skins (inverse bind matrices, 4 weights per vertex), rigid
 * meshes on animated nodes, morph targets, materials (opaque / blend, colour and emissive textures) and every clip by its
 * exact name (LINEAR and STEP keys on translation, rotation, scale and morph weights).
 * <p>Pure data, no Minecraft class: the textures are kept as PNG bytes for the client to upload.
 */
public final class Glb {

    public final List<Node> nodes = new ArrayList<>();
    public final List<Mesh> meshes = new ArrayList<>();
    public final List<Skin> skins = new ArrayList<>();
    public final List<Material> materials = new ArrayList<>();
    /** PNG bytes of each glTF texture (by texture index). */
    public final List<byte[]> textures = new ArrayList<>();
    public final Map<String, Clip> clips = new HashMap<>();
    public final List<Integer> roots = new ArrayList<>();
    /** v2.35.0 - another model of the mod this one wears (its own textures only), or whose clips it plays (same skeleton). */
    public String base = "";
    public String clipsOf = "";

    public static final class Node {
        public String name = "";
        public final float[] t = {0, 0, 0};
        public final float[] r = {0, 0, 0, 1};
        public final float[] s = {1, 1, 1};
        /** A full matrix instead of TRS (rare): column-major, or null. */
        public float[] matrix;
        public int[] children = new int[0];
        public int mesh = -1;
        public int skin = -1;
        public float[] weights = new float[0];
        public int parent = -1;
    }

    public static final class Primitive {
        public float[] positions;
        public float[] normals;
        public float[] uvs;
        /** 4 joint indices per vertex (indices into the skin's joint list), or null. */
        public int[] joints;
        public float[] weights;
        public int[] indices;
        public int material = -1;
        /** Morph targets: position deltas (3 per vertex) for each target. */
        public final List<float[]> targets = new ArrayList<>();

        public int vertexCount() {
            return positions.length / 3;
        }
    }

    public static final class Mesh {
        public String name = "";
        public final List<Primitive> primitives = new ArrayList<>();
        public float[] weights = new float[0];
    }

    public static final class Skin {
        public int[] joints;
        /** One column-major 4x4 per joint. */
        public float[][] inverseBind;
    }

    public static final class Material {
        public String name = "";
        public boolean blend;
        public boolean doubleSided;
        public int colorTexture = -1;
        public int emissiveTexture = -1;
        public final float[] colorFactor = {1, 1, 1, 1};
        public final float[] emissiveFactor = {0, 0, 0};
    }

    public enum Path { TRANSLATION, ROTATION, SCALE, WEIGHTS }

    public static final class Channel {
        public int node;
        public Path path;
        public boolean step;
        public float[] times;
        /** components per key: 3, 4, or the number of morph targets. */
        public int width;
        public float[] values;
    }

    public static final class Clip {
        public String name;
        public float duration;
        public final List<Channel> channels = new ArrayList<>();
    }

    // ------------------------------------------------------------------ reading

    public static Glb read(byte[] file) throws IOException {
        ByteBuffer in = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN);
        if (file.length < 20 || in.getInt(0) != 0x46546C67) {
            throw new IOException("not a GLB file");
        }
        int offset = 12;
        JsonObject json = null;
        ByteBuffer bin = null;
        while (offset + 8 <= file.length) {
            int length = in.getInt(offset);
            int type = in.getInt(offset + 4);
            if (type == 0x4E4F534A) {
                json = JsonParser.parseString(new String(file, offset + 8, length, StandardCharsets.UTF_8)).getAsJsonObject();
            } else if (type == 0x004E4942) {
                bin = ByteBuffer.wrap(file, offset + 8, length).slice().order(ByteOrder.LITTLE_ENDIAN);
            }
            offset += 8 + length;
        }
        if (json == null || bin == null) {
            throw new IOException("GLB without JSON or binary chunk");
        }
        return new Reader(json, bin).read();
    }

    private static final class Reader {
        private final JsonObject json;
        private final ByteBuffer bin;
        private final Glb glb = new Glb();

        Reader(JsonObject json, ByteBuffer bin) {
            this.json = json;
            this.bin = bin;
        }

        Glb read() {
            if (json.has("asset") && json.getAsJsonObject("asset").has("extras")) {
                JsonObject x = json.getAsJsonObject("asset").getAsJsonObject("extras");
                glb.base = str(x, "base");
                glb.clipsOf = str(x, "clips");
            }
            for (JsonElement e : arr("nodes")) {
                JsonObject o = e.getAsJsonObject();
                Node n = new Node();
                n.name = str(o, "name");
                floats(o, "translation", n.t);
                floats(o, "rotation", n.r);
                floats(o, "scale", n.s);
                if (o.has("matrix")) {
                    n.matrix = new float[16];
                    floats(o, "matrix", n.matrix);
                }
                if (o.has("children")) {
                    n.children = ints(o.getAsJsonArray("children"));
                }
                n.mesh = o.has("mesh") ? o.get("mesh").getAsInt() : -1;
                n.skin = o.has("skin") ? o.get("skin").getAsInt() : -1;
                if (o.has("weights")) {
                    n.weights = floatArray(o.getAsJsonArray("weights"));
                }
                glb.nodes.add(n);
            }
            for (int i = 0; i < glb.nodes.size(); i++) {
                for (int c : glb.nodes.get(i).children) {
                    glb.nodes.get(c).parent = i;
                }
            }
            JsonArray scenes = arr("scenes");
            if (scenes.size() > 0) {
                int scene = json.has("scene") ? json.get("scene").getAsInt() : 0;
                for (int root : ints(scenes.get(scene).getAsJsonObject().getAsJsonArray("nodes"))) {
                    glb.roots.add(root);
                }
            } else {
                for (int i = 0; i < glb.nodes.size(); i++) {
                    if (glb.nodes.get(i).parent < 0) {
                        glb.roots.add(i);
                    }
                }
            }
            for (JsonElement e : arr("meshes")) {
                JsonObject o = e.getAsJsonObject();
                Mesh m = new Mesh();
                m.name = str(o, "name");
                if (o.has("weights")) {
                    m.weights = floatArray(o.getAsJsonArray("weights"));
                }
                for (JsonElement pe : o.getAsJsonArray("primitives")) {
                    JsonObject po = pe.getAsJsonObject();
                    int mode = po.has("mode") ? po.get("mode").getAsInt() : 4;
                    if (mode != 4) {
                        continue; // only triangle lists
                    }
                    JsonObject at = po.getAsJsonObject("attributes");
                    Primitive p = new Primitive();
                    p.positions = accessorFloats(at.get("POSITION").getAsInt());
                    p.normals = at.has("NORMAL") ? accessorFloats(at.get("NORMAL").getAsInt()) : null;
                    p.uvs = at.has("TEXCOORD_0") ? accessorFloats(at.get("TEXCOORD_0").getAsInt()) : new float[p.vertexCount() * 2];
                    if (at.has("JOINTS_0") && at.has("WEIGHTS_0")) {
                        p.joints = accessorInts(at.get("JOINTS_0").getAsInt());
                        p.weights = accessorFloats(at.get("WEIGHTS_0").getAsInt());
                    }
                    if (po.has("indices")) {
                        p.indices = accessorInts(po.get("indices").getAsInt());
                    } else {
                        p.indices = new int[p.vertexCount()];
                        for (int i = 0; i < p.indices.length; i++) {
                            p.indices[i] = i;
                        }
                    }
                    p.material = po.has("material") ? po.get("material").getAsInt() : -1;
                    if (po.has("targets")) {
                        for (JsonElement te : po.getAsJsonArray("targets")) {
                            JsonObject to = te.getAsJsonObject();
                            p.targets.add(to.has("POSITION") ? accessorFloats(to.get("POSITION").getAsInt()) : new float[p.positions.length]);
                        }
                    }
                    m.primitives.add(p);
                }
                glb.meshes.add(m);
            }
            for (JsonElement e : arr("skins")) {
                JsonObject o = e.getAsJsonObject();
                Skin s = new Skin();
                s.joints = ints(o.getAsJsonArray("joints"));
                s.inverseBind = new float[s.joints.length][];
                float[] all = o.has("inverseBindMatrices") ? accessorFloats(o.get("inverseBindMatrices").getAsInt()) : null;
                for (int j = 0; j < s.joints.length; j++) {
                    float[] m = new float[16];
                    if (all != null) {
                        System.arraycopy(all, j * 16, m, 0, 16);
                    } else {
                        m[0] = m[5] = m[10] = m[15] = 1;
                    }
                    s.inverseBind[j] = m;
                }
                glb.skins.add(s);
            }
            JsonArray texArr = arr("textures");
            JsonArray images = arr("images");
            for (JsonElement e : texArr) {
                JsonObject o = e.getAsJsonObject();
                int source = o.has("source") ? o.get("source").getAsInt() : -1;
                byte[] png = null;
                if (source >= 0 && source < images.size()) {
                    JsonObject img = images.get(source).getAsJsonObject();
                    if (img.has("bufferView")) {
                        ByteBuffer view = view(img.get("bufferView").getAsInt());
                        png = new byte[view.remaining()];
                        view.get(png);
                    }
                }
                glb.textures.add(png);
            }
            for (JsonElement e : arr("materials")) {
                JsonObject o = e.getAsJsonObject();
                Material m = new Material();
                m.name = str(o, "name");
                m.blend = "BLEND".equals(str(o, "alphaMode"));
                m.doubleSided = o.has("doubleSided") && o.get("doubleSided").getAsBoolean();
                if (o.has("pbrMetallicRoughness")) {
                    JsonObject pbr = o.getAsJsonObject("pbrMetallicRoughness");
                    if (pbr.has("baseColorTexture")) {
                        m.colorTexture = pbr.getAsJsonObject("baseColorTexture").get("index").getAsInt();
                    }
                    floats(pbr, "baseColorFactor", m.colorFactor);
                }
                if (o.has("emissiveTexture")) {
                    m.emissiveTexture = o.getAsJsonObject("emissiveTexture").get("index").getAsInt();
                }
                floats(o, "emissiveFactor", m.emissiveFactor);
                glb.materials.add(m);
            }
            for (JsonElement e : arr("animations")) {
                JsonObject o = e.getAsJsonObject();
                Clip clip = new Clip();
                clip.name = str(o, "name");
                JsonArray samplers = o.getAsJsonArray("samplers");
                for (JsonElement ce : o.getAsJsonArray("channels")) {
                    JsonObject co = ce.getAsJsonObject();
                    JsonObject target = co.getAsJsonObject("target");
                    if (!target.has("node")) {
                        continue;
                    }
                    JsonObject so = samplers.get(co.get("sampler").getAsInt()).getAsJsonObject();
                    Channel ch = new Channel();
                    ch.node = target.get("node").getAsInt();
                    ch.path = switch (str(target, "path")) {
                        case "translation" -> Path.TRANSLATION;
                        case "rotation" -> Path.ROTATION;
                        case "scale" -> Path.SCALE;
                        case "weights" -> Path.WEIGHTS;
                        default -> null;
                    };
                    if (ch.path == null) {
                        continue;
                    }
                    String interpolation = str(so, "interpolation");
                    ch.step = "STEP".equals(interpolation);
                    ch.times = accessorFloats(so.get("input").getAsInt());
                    float[] values = accessorFloats(so.get("output").getAsInt());
                    int keys = Math.max(1, ch.times.length);
                    if ("CUBICSPLINE".equals(interpolation)) {
                        // keep the values only (in-tangent, value, out-tangent per key): played as LINEAR
                        int w = values.length / (keys * 3);
                        float[] only = new float[keys * w];
                        for (int k = 0; k < keys; k++) {
                            System.arraycopy(values, (k * 3 + 1) * w, only, k * w, w);
                        }
                        values = only;
                    }
                    ch.values = values;
                    ch.width = values.length / keys;
                    clip.channels.add(ch);
                    if (ch.times.length > 0) {
                        clip.duration = Math.max(clip.duration, ch.times[ch.times.length - 1]);
                    }
                }
                glb.clips.put(clip.name, clip);
            }
            return glb;
        }

        // ---------------------------------------------------------------- accessors

        private ByteBuffer view(int index) {
            JsonObject v = arr("bufferViews").get(index).getAsJsonObject();
            int offset = v.has("byteOffset") ? v.get("byteOffset").getAsInt() : 0;
            int length = v.get("byteLength").getAsInt();
            ByteBuffer b = bin.duplicate().order(ByteOrder.LITTLE_ENDIAN);
            b.position(offset);
            b.limit(offset + length);
            return b.slice().order(ByteOrder.LITTLE_ENDIAN);
        }

        private static int components(String type) {
            return switch (type) {
                case "SCALAR" -> 1;
                case "VEC2" -> 2;
                case "VEC3" -> 3;
                case "VEC4", "MAT2" -> 4;
                case "MAT3" -> 9;
                case "MAT4" -> 16;
                default -> 1;
            };
        }

        private static int size(int componentType) {
            return switch (componentType) {
                case 5120, 5121 -> 1;
                case 5122, 5123 -> 2;
                default -> 4;
            };
        }

        /** Reads an accessor as floats (normalized integers become 0..1 / -1..1). */
        private float[] accessorFloats(int index) {
            JsonObject a = arr("accessors").get(index).getAsJsonObject();
            int count = a.get("count").getAsInt();
            int comps = components(str(a, "type"));
            int ct = a.get("componentType").getAsInt();
            boolean normalized = a.has("normalized") && a.get("normalized").getAsBoolean();
            float[] out = new float[count * comps];
            if (!a.has("bufferView")) {
                return out;
            }
            ByteBuffer v = view(a.get("bufferView").getAsInt());
            JsonObject bv = arr("bufferViews").get(a.get("bufferView").getAsInt()).getAsJsonObject();
            int base = a.has("byteOffset") ? a.get("byteOffset").getAsInt() : 0;
            int stride = bv.has("byteStride") ? bv.get("byteStride").getAsInt() : comps * size(ct);
            for (int i = 0; i < count; i++) {
                for (int c = 0; c < comps; c++) {
                    int at = base + i * stride + c * size(ct);
                    out[i * comps + c] = switch (ct) {
                        case 5126 -> v.getFloat(at);
                        case 5121 -> normalized ? (v.get(at) & 0xFF) / 255.0F : v.get(at) & 0xFF;
                        case 5120 -> normalized ? Math.max(v.get(at) / 127.0F, -1.0F) : v.get(at);
                        case 5123 -> normalized ? (v.getShort(at) & 0xFFFF) / 65535.0F : v.getShort(at) & 0xFFFF;
                        case 5122 -> normalized ? Math.max(v.getShort(at) / 32767.0F, -1.0F) : v.getShort(at);
                        default -> (float) (v.getInt(at) & 0xFFFFFFFFL);
                    };
                }
            }
            return out;
        }

        private int[] accessorInts(int index) {
            JsonObject a = arr("accessors").get(index).getAsJsonObject();
            int count = a.get("count").getAsInt();
            int comps = components(str(a, "type"));
            int ct = a.get("componentType").getAsInt();
            int[] out = new int[count * comps];
            if (!a.has("bufferView")) {
                return out;
            }
            ByteBuffer v = view(a.get("bufferView").getAsInt());
            JsonObject bv = arr("bufferViews").get(a.get("bufferView").getAsInt()).getAsJsonObject();
            int base = a.has("byteOffset") ? a.get("byteOffset").getAsInt() : 0;
            int stride = bv.has("byteStride") ? bv.get("byteStride").getAsInt() : comps * size(ct);
            for (int i = 0; i < count; i++) {
                for (int c = 0; c < comps; c++) {
                    int at = base + i * stride + c * size(ct);
                    out[i * comps + c] = switch (ct) {
                        case 5121 -> v.get(at) & 0xFF;
                        case 5120 -> v.get(at);
                        case 5123 -> v.getShort(at) & 0xFFFF;
                        case 5122 -> v.getShort(at);
                        case 5126 -> (int) v.getFloat(at);
                        default -> v.getInt(at);
                    };
                }
            }
            return out;
        }

        // ---------------------------------------------------------------- json helpers

        private JsonArray arr(String key) {
            return json.has(key) ? json.getAsJsonArray(key) : new JsonArray();
        }

        private static String str(JsonObject o, String key) {
            return o.has(key) ? o.get(key).getAsString() : "";
        }

        private static void floats(JsonObject o, String key, float[] into) {
            if (o.has(key)) {
                JsonArray a = o.getAsJsonArray(key);
                for (int i = 0; i < Math.min(a.size(), into.length); i++) {
                    into[i] = a.get(i).getAsFloat();
                }
            }
        }

        private static float[] floatArray(JsonArray a) {
            float[] out = new float[a.size()];
            for (int i = 0; i < out.length; i++) {
                out[i] = a.get(i).getAsFloat();
            }
            return out;
        }

        private static int[] ints(JsonArray a) {
            int[] out = new int[a.size()];
            for (int i = 0; i < out.length; i++) {
                out[i] = a.get(i).getAsInt();
            }
            return out;
        }
    }
}
