package dev.behemothmoon.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import dev.behemothmoon.BehemothMoon;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * The colours of Behemoon's sky (v2.11.0), from the art director's references (tools/art_kit):
 * <ul>
 * <li>for each of the four lands, a day and a night gradient (textures/environment/behemoon/gradients/
 * &lt;land&gt;_day.png and _night.png, 8 x 256, the horizon at the bottom, the zenith at the top), read as colour tables
 * from the horizon (index 0) to the zenith (index 255);</li>
 * <li>the colours of the two suns, and the three stops of each gradient as a fallback (sky/palettes.json).</li>
 * </ul>
 * Read again at each resource reload, so a resource pack can change them.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SkyPalette implements ResourceManagerReloadListener {

    /** The lands, in the order the sky blends them. */
    public static final String[] LANDS = {"selenian_vale", "regolith_seas", "scarlet_wastes", "scarlet_sea"};
    public static final int SIZE = 256;

    /** [land][index from the horizon to the zenith][rgb] */
    static final float[][][] DAY = new float[4][SIZE][3];
    static final float[][][] NIGHT = new float[4][SIZE][3];
    /** [land][rgb]: the first (main) sun and the second one. */
    static final float[][] SUN_MAIN = new float[4][3];
    static final float[][] SUN_SECOND = new float[4][3];

    // the art director's palette (references/palettes_jour_nuit.json), used when nothing can be read
    private static final String[][] DEFAULT_DAY = {
            {"#BCEBDB", "#86C9D8", "#316A9B"}, {"#E3B18E", "#B19EBF", "#6E749E"},
            {"#F6A16E", "#B95348", "#702C3D"}, {"#ED966E", "#9F4D4E", "#54283B"}};
    private static final String[][] DEFAULT_NIGHT = {
            {"#345B65", "#182D48", "#090F24"}, {"#514361", "#29213F", "#100D25"},
            {"#642C35", "#341A2B", "#120D1A"}, {"#572C3B", "#2B192F", "#100D1A"}};
    private static final String[][] DEFAULT_SUNS = {
            {"#FFF1C9", "#A3F6F0"}, {"#FFD29B", "#C2A6F5"}, {"#FF6652", "#FFAA65"}, {"#FF6652", "#FFAA65"}};

    static {
        defaults();
    }

    @SubscribeEvent
    public static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new SkyPalette());
        event.registerReloadListener(dev.behemothmoon.client.glb.GlbModels.INSTANCE); // v2.17.0: the creatures' GLB
    }

    /** The sky's own textured shader (v2.11.0): keeps the faint texels of soft glows (see BehemoonSky#texShader). */
    @SubscribeEvent
    public static void onRegisterShaders(net.minecraftforge.client.event.RegisterShadersEvent event) {
        try {
            event.registerShader(new net.minecraft.client.renderer.ShaderInstance(event.getResourceProvider(), BehemothMoon.id("sky_soft"),
                    com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR), BehemoonSky::setSoftShader);
        } catch (java.io.IOException e) {
            BehemothMoon.LOGGER.warn("[Behemoon] the sky's soft shader could not be loaded, the game's is used: {}", e.toString());
        }
    }

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        defaults();
        readJson(manager);
        for (int land = 0; land < 4; land++) {
            readGradient(manager, LANDS[land] + "_day", DAY[land]);
            readGradient(manager, LANDS[land] + "_night", NIGHT[land]);
        }
    }

    private static void defaults() {
        for (int land = 0; land < 4; land++) {
            stops(DEFAULT_DAY[land], DAY[land]);
            stops(DEFAULT_NIGHT[land], NIGHT[land]);
            SUN_MAIN[land] = hex(DEFAULT_SUNS[land][0]);
            SUN_SECOND[land] = hex(DEFAULT_SUNS[land][1]);
        }
    }

    /** Three stops (horizon, middle, zenith) spread over the table. */
    private static void stops(String[] stops, float[][] into) {
        float[] a = hex(stops[0]), b = hex(stops[1]), c = hex(stops[2]);
        for (int i = 0; i < SIZE; i++) {
            float t = i / (SIZE - 1.0F);
            float[] from = t < 0.5F ? a : b, to = t < 0.5F ? b : c;
            float k = t < 0.5F ? t * 2.0F : (t - 0.5F) * 2.0F;
            for (int ch = 0; ch < 3; ch++) {
                into[i][ch] = from[ch] + (to[ch] - from[ch]) * k;
            }
        }
    }

    private static float[] hex(String hex) {
        int rgb = Integer.parseInt(hex.replace("#", ""), 16);
        return new float[]{(rgb >> 16 & 255) / 255.0F, (rgb >> 8 & 255) / 255.0F, (rgb & 255) / 255.0F};
    }

    private static void readJson(ResourceManager manager) {
        Optional<Resource> resource = manager.getResource(BehemothMoon.id("sky/palettes.json"));
        if (resource.isEmpty()) {
            return;
        }
        try (Reader reader = new InputStreamReader(resource.get().open(), StandardCharsets.UTF_8)) {
            JsonObject biomes = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("biomes");
            for (int land = 0; land < 4; land++) {
                JsonObject b = biomes.getAsJsonObject(LANDS[land]);
                if (b == null) {
                    continue;
                }
                if (b.has("day")) {
                    stops(strings(b.getAsJsonArray("day")), DAY[land]);
                }
                if (b.has("night")) {
                    stops(strings(b.getAsJsonArray("night")), NIGHT[land]);
                }
                if (b.has("suns")) {
                    String[] suns = strings(b.getAsJsonArray("suns"));
                    SUN_MAIN[land] = hex(suns[0]);
                    SUN_SECOND[land] = hex(suns[1]);
                }
            }
        } catch (Exception e) {
            BehemothMoon.LOGGER.warn("[Behemoon] could not read sky/palettes.json, using the built-in palette: {}", e.toString());
        }
    }

    private static String[] strings(JsonArray array) {
        String[] out = new String[array.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = array.get(i).getAsString();
        }
        return out;
    }

    /** A gradient image: the bottom row is the horizon, the top row the zenith. */
    private static void readGradient(ResourceManager manager, String name, float[][] into) {
        ResourceLocation id = BehemothMoon.id("textures/environment/behemoon/gradients/" + name + ".png");
        Optional<Resource> resource = manager.getResource(id);
        if (resource.isEmpty()) {
            return;
        }
        try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
            int h = image.getHeight();
            for (int i = 0; i < SIZE; i++) {
                int row = Math.round((h - 1) * (1.0F - i / (SIZE - 1.0F)));
                int abgr = image.getPixelRGBA(0, row);
                into[i][0] = (abgr & 255) / 255.0F;
                into[i][1] = (abgr >> 8 & 255) / 255.0F;
                into[i][2] = (abgr >> 16 & 255) / 255.0F;
            }
        } catch (Exception e) {
            BehemothMoon.LOGGER.warn("[Behemoon] could not read the sky gradient {}: {}", id, e.toString());
        }
    }
}
