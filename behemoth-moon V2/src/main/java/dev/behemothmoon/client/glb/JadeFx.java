package dev.behemothmoon.client.glb;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.behemothmoon.BehemothMoon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * v2.33.0 - the royal guards' jade trails (JFX2 tracks of ChatGPT's lot V5, after its reference reader
 * Integration/JadeFx.java): per frame, triangles in the GLB's own frame (blocks, +Y up, +Z forward), with their colour
 * and alpha. Drawn double-sided, full-bright, straight alpha, tested against the depth of the opaque world without
 * writing it, in the order of the file. Each track is read once (on first use) from assets/behemothmoon/fx/.
 */
public final class JadeFx {

    private static final int TRIANGLE = 22;
    private static final Map<ResourceLocation, Optional<JadeFx>> CACHE = new HashMap<>();

    private final ByteBuffer data;
    private final int rate, frames, start;

    private JadeFx(byte[] source) throws IOException {
        data = ByteBuffer.wrap(source).asReadOnlyBuffer().order(ByteOrder.LITTLE_ENDIAN);
        if (source.length < 20 || data.getInt(0) != 0x3258464a) {
            throw new IOException("not a JFX2 track");
        }
        rate = data.getInt(4);
        frames = data.getInt(8);
        if (rate <= 0 || rate > 240 || frames < 1 || frames > 10000) {
            throw new IOException("bad timeline");
        }
        start = 12 + 4 * (frames + 1);
        if (start > source.length || bound(0) != 0 || start + (long) TRIANGLE * bound(frames) != source.length) {
            throw new IOException("bad size");
        }
    }

    private int bound(int i) {
        return data.getInt(12 + 4 * i);
    }

    static JadeFx get(ResourceLocation id) {
        return CACHE.computeIfAbsent(id, k -> {
            try {
                var res = Minecraft.getInstance().getResourceManager().getResource(k);
                if (res.isEmpty()) {
                    return Optional.empty();
                }
                try (InputStream in = res.get().open()) {
                    return Optional.of(new JadeFx(in.readNBytes(16 * 1024 * 1024)));
                }
            } catch (Exception e) {
                BehemothMoon.LOGGER.warn("Behemoth Moon: could not read the effect track {}", k, e);
                return Optional.empty();
            }
        }).orElse(null);
    }

    /** The resource reload empties the cache (tracks read again on first use). */
    static void clear() {
        CACHE.clear();
    }

    /** The species' track for this clip, if any, at this time of the clip (seconds). */
    static void draw(JsonObject tracks, String clip, float seconds, PoseStack ps, MultiBufferSource buffers) {
        if (tracks == null || clip == null || !tracks.has(clip)) {
            return;
        }
        // v2.34.0 - a track can be read on another time scale: {"track": ..., "map": [[clip s, track s], ...]}
        var entry = tracks.get(clip);
        String track;
        if (entry.isJsonObject()) {
            track = entry.getAsJsonObject().get("track").getAsString();
            var map = entry.getAsJsonObject().getAsJsonArray("map");
            float mapped = -1;
            for (int i = 0; i + 1 < map.size(); i++) {
                float a0 = map.get(i).getAsJsonArray().get(0).getAsFloat(), b0 = map.get(i).getAsJsonArray().get(1).getAsFloat();
                float a1 = map.get(i + 1).getAsJsonArray().get(0).getAsFloat(), b1 = map.get(i + 1).getAsJsonArray().get(1).getAsFloat();
                if (seconds >= a0 && seconds <= a1) {
                    mapped = a1 == a0 ? b0 : b0 + (b1 - b0) * (seconds - a0) / (a1 - a0);
                    break;
                }
            }
            if (mapped < 0) {
                return;
            }
            seconds = mapped;
        } else {
            track = entry.getAsString();
        }
        JadeFx fx = get(new ResourceLocation(track));
        if (fx == null || !(seconds >= 0.0F) || seconds > (fx.frames - 0.5) / fx.rate) {
            return;
        }
        int n = (int) Math.min(fx.frames - 1, Math.round(seconds * fx.rate));
        int from = fx.start + TRIANGLE * fx.bound(n), to = fx.start + TRIANGLE * fx.bound(n + 1);
        if (to <= from) {
            return;
        }
        VertexConsumer vc = buffers.getBuffer(Type.JFX);
        Matrix4f m = ps.last().pose();
        ByteBuffer d = fx.data;
        for (int pos = from; pos < to; pos += TRIANGLE) {
            int r = d.get(pos + 18) & 255, g = d.get(pos + 19) & 255, b = d.get(pos + 20) & 255, a = d.get(pos + 21) & 255;
            for (int p = pos; p < pos + 18; p += 6) {
                vc.vertex(m, d.getShort(p) / 6144.0F, d.getShort(p + 2) / 6144.0F, d.getShort(p + 4) / 6144.0F).color(r, g, b, a).endVertex();
            }
        }
    }

    static final class Type extends RenderType {
        static final RenderType JFX = create("behemothmoon_jade_fx", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLES, 1 << 18, false, false,
                CompositeState.builder()
                        .setShaderState(POSITION_COLOR_SHADER)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));

        private Type(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
            super(name, format, mode, size, crumbling, sort, setup, clear);
        }
    }
}
