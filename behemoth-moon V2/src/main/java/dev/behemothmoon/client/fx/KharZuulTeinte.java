package dev.behemothmoon.client.fx;

import com.mojang.blaze3d.platform.NativeImage;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.kharzuul.KharZuul;
import dev.behemothmoon.kharzuul.Ombre;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * v2.37.0-kharzuul13 (Alexandre, 26/12) - how hard he fights is seen on him. Normal: his own colours. Hard: redder, all of him. Nightmare:
 * dark violet, violet-red, violet fire - his fire, his sky, his eyes, the cracks of his body, his weapons and all he calls. Nothing else
 * changes. The shaders have the same function (teinter); here it is for what is drawn with a texture, coloured once and kept.
 */
public final class KharZuulTeinte {

    /** What the server has said of the place one stands in (he may not be there yet). */
    static int lieu;
    private static float avant, vue;
    /** By what they are made of, then how hard. */
    @SuppressWarnings("unchecked")
    private static final Map<ResourceLocation, ResourceLocation>[] TEXTURES = new Map[Matiere.values().length * 3];

    private KharZuulTeinte() {
    }

    /** 0: his own; 1: hard; 2: the nightmare. */
    public static int niveau() {
        return Mth.clamp(Math.max(KharZuulScene.durete(), lieu) - 1, 0, 2);
    }

    static void tick() {
        avant = vue;
        // (the fire of the night of Vesh: between his red and his violet)
        float but = KharZuulScene.durete() == 0 && lieu == 0 ? VeshCiel.teinte() : niveau();
        float veut = KharZuulScene.force() < 0.02F ? but : vue + Mth.clamp(but - vue, -0.08F, 0.08F);
        vue = veut;
    }

    static void oublier() {
        lieu = 0;
        avant = vue = 0;
    }

    /** For the shaders: it comes and goes, it does not jump. */
    static float de(float partial) {
        return Mth.lerp(partial, avant, vue);
    }

    /** The same function as in the shaders. */
    public static float[] rgb(float r, float g, float b) {
        return rgb(vue, r, g, b);
    }

    private static float[] rgb(float n, float r, float g, float b) {
        float m = Math.max(r, Math.max(g, b));
        if (n < 0.01F || m < 1.0E-5F) {
            return new float[]{r, g, b};
        }
        float w = Mth.clamp((Math.min(r, Math.min(g, b)) / m - 0.30F) / 0.65F, 0, 1);
        w = w * w * (3 - 2 * w);
        float[] s = {Mth.lerp(w, 1.03F * r, r), Mth.lerp(w, 0.46F * g, 0.80F * g), Mth.lerp(w, 0.55F * b + 0.03F * r, 0.78F * b)};
        float q = Mth.clamp(1.9F * g / m, 0, 1);
        float[] v = {Mth.lerp(w, r * (0.47F + 0.46F * q), 0.98F * r), Mth.lerp(w, 0.012F * r + 0.27F * g, 0.80F * g), Mth.lerp(w, r * (0.84F - 0.16F * q) + 0.22F * g, 1.05F * b)};
        float[] de = n < 1 ? new float[]{r, g, b} : s, a = n < 1 ? s : v;
        float u = n < 1 ? n : n - 1;
        return new float[]{Mth.lerp(u, de[0], a[0]), Mth.lerp(u, de[1], a[1]), Mth.lerp(u, de[2], a[2])};
    }

    /** 0xAARRGGBB, in his colours of the moment. */
    public static int argb(int c) {
        float[] f = rgb(niveau(), (c >> 16 & 255) / 255.0F, (c >> 8 & 255) / 255.0F, (c & 255) / 255.0F);
        return c & 0xFF000000 | o(f[0]) << 16 | o(f[1]) << 8 | o(f[2]);
    }

    private static int o(float v) {
        return Mth.clamp(Math.round(255 * v), 0, 255);
    }

    /** Which of the creatures wear his colours: himself, his shadows and doubles, those he raises. */
    public static int pour(BehemoonCreature e) {
        return e instanceof KharZuul k ? Mth.clamp(k.durete().ordinal() - 1, 0, 2) : e instanceof Ombre || (e.state() & KharZuul.CENDRE) != 0 ? niveau() : 0;
    }

    // ------------------------------------------------------------------ textures

    /** What a texture is made of, and so how it changes. */
    public enum Matiere {
        /** His body and what he holds: stone, cloth, gold. */
        CORPS,
        /** What glows. */
        LUEUR,
        /** What he raises: ashes. */
        CENDRE
    }

    public static ResourceLocation de(ResourceLocation t, Matiere m, int niveau) {
        if (niveau <= 0 || t == null) {
            return t;
        }
        int rang = m.ordinal() * 3 + niveau;
        Map<ResourceLocation, ResourceLocation> l = TEXTURES[rang] == null ? TEXTURES[rang] = new HashMap<>() : TEXTURES[rang];
        return l.computeIfAbsent(t, k -> {
            NativeImage i = null;
            try {
                i = lire(t);
                if (i == null) {
                    return t;
                }
                for (int y = 0; y < i.getHeight(); y++) {
                    for (int x = 0; x < i.getWidth(); x++) {
                        int c = i.getPixelRGBA(x, y); // (ABGR)
                        if (c >>> 24 != 0) {
                            float[] f = teindre(m, niveau, (c & 255) / 255.0F, (c >> 8 & 255) / 255.0F, (c >> 16 & 255) / 255.0F);
                            i.setPixelRGBA(x, y, c & 0xFF000000 | o(f[2]) << 16 | o(f[1]) << 8 | o(f[0]));
                        }
                    }
                }
                DynamicTexture d = new DynamicTexture(i);
                d.setFilter(false, false);
                ResourceLocation n = BehemothMoon.id("khar_teinte/" + rang + "/" + Integer.toHexString(t.hashCode()));
                Minecraft.getInstance().getTextureManager().register(n, d);
                return n;
            } catch (Exception x) {
                BehemothMoon.LOGGER.warn("[Behemoon] {} keeps its colours: {}", t, x.toString());
                if (i != null) {
                    i.close();
                }
                return t;
            }
        });
    }

    /** A copy of its pixels, from the memory or from the file. */
    private static NativeImage lire(ResourceLocation t) throws java.io.IOException {
        AbstractTexture a = Minecraft.getInstance().getTextureManager().getTexture(t, null);
        if (a instanceof DynamicTexture d && d.getPixels() != null) {
            NativeImage s = d.getPixels(), i = new NativeImage(s.getWidth(), s.getHeight(), false);
            i.copyFrom(s);
            return i;
        }
        var r = Minecraft.getInstance().getResourceManager().getResource(t);
        if (r.isEmpty()) {
            return null;
        }
        try (InputStream in = r.get().open()) {
            return NativeImage.read(in);
        }
    }

    /** One texel. (Public: the bench outside the game draws with it.) */
    public static float[] teindre(Matiere m, int niveau, float r, float g, float b) {
        if (m == Matiere.LUEUR) {
            return rgb(niveau, r, g, b);
        }
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), sat = max < 1.0E-4F ? 0 : (max - min) / max;
        // red cloth and wounds; gold; stone
        float rouge = max == r && sat > 0 ? doux((sat - 0.34F) / 0.22F) * (1 - doux(((g - b) / Math.max(1.0E-4F, r - Math.min(g, b)) - 0.30F) / 0.22F)) : 0;
        float or = max == r && sat > 0 ? doux((sat - 0.30F) / 0.20F) * (1 - rouge) : 0, pierre = 1 - rouge - or;
        float[] a, c, d;
        if (niveau == 1) {
            a = new float[]{Math.min(1, 1.22F * r), 0.72F * g, 0.62F * b};
            c = new float[]{1.02F * r, 0.80F * g, 0.66F * b};
            d = new float[]{1.06F * r + 0.035F, 0.64F * g, 0.60F * b};
        } else {
            a = new float[]{0.66F * r + 0.2F * g, 0.30F * g, 0.92F * r + 0.2F * b};
            c = new float[]{0.86F * r, 0.72F * g, 0.86F * b + 0.30F * r};
            // (pale stone goes to obsidian; what is dark already only takes the colour)
            float k = Mth.lerp(max, 0.92F, 0.56F);
            d = new float[]{1.04F * k * r + 0.014F, 0.50F * k * g, 1.26F * k * b + 0.030F};
        }
        if (m == Matiere.CENDRE) {
            float k = niveau == 1 ? 1 : 0.92F;
            a[0] *= k;
        }
        return new float[]{rouge * a[0] + or * c[0] + pierre * d[0], rouge * a[1] + or * c[1] + pierre * d[1], rouge * a[2] + or * c[2] + pierre * d[2]};
    }

    private static float doux(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** The resources are read again: so are these. */
    public static void vider() {
        for (int i = 0; i < TEXTURES.length; i++) {
            if (TEXTURES[i] != null) {
                TEXTURES[i].values().forEach(t -> {
                    if (t.getPath().startsWith("khar_teinte/")) {
                        Minecraft.getInstance().getTextureManager().release(t);
                    }
                });
                TEXTURES[i] = null;
            }
        }
    }
}
