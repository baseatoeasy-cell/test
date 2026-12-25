package dev.behemothmoon.client.glb;

import com.mojang.blaze3d.platform.NativeImage;
import dev.behemothmoon.BehemothMoon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * v2.17.0 - the creatures' GLB files (assets/behemothmoon/creatures/&lt;name&gt;.glb), read on demand and kept until the
 * next resource reload, with their textures uploaded as nearest-filtered dynamic textures (behemothmoon:glb/&lt;name&gt;/&lt;i&gt;).
 */
public final class GlbModels implements ResourceManagerReloadListener {

    public static final GlbModels INSTANCE = new GlbModels();

    public static final class Loaded {
        public final Glb glb;
        /** Texture of each glTF texture index (null if the index has no image). */
        public final ResourceLocation[] textures;

        Loaded(Glb glb, ResourceLocation[] textures) {
            this.glb = glb;
            this.textures = textures;
        }
    }

    private final Map<String, Optional<Loaded>> cache = new HashMap<>();

    private GlbModels() {
    }

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        JadeFx.clear();
        dev.behemothmoon.client.fx.KharZuulTeinte.vider();
        dev.behemothmoon.client.HeritageArmorModel.vider(); // v2.37.0
        dev.behemothmoon.client.HeritageRenderer.vider();
        for (Optional<Loaded> loaded : cache.values()) {
            loaded.ifPresent(l -> {
                for (ResourceLocation tex : l.textures) {
                    if (tex != null) {
                        Minecraft.getInstance().getTextureManager().release(tex);
                    }
                }
            });
        }
        cache.clear();
    }

    public Loaded get(String name) {
        Optional<Loaded> l = cache.get(name);
        if (l == null) {
            l = load(name); // (it may load the model it borrows from)
            cache.put(name, l);
        }
        return l.orElse(null);
    }

    private Optional<Loaded> load(String name) {
        ResourceLocation file = BehemothMoon.id("creatures/" + name + ".glb");
        try {
            Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(file);
            if (res.isEmpty()) {
                BehemothMoon.LOGGER.error("Behemoth Moon: creature model {} not found", file);
                return Optional.empty();
            }
            byte[] bytes;
            try (InputStream in = res.get().open()) {
                bytes = in.readAllBytes();
            }
            Glb glb = Glb.read(bytes);
            // v2.35.0 - Korvath's and Ysmera's phases: the same body in other textures, or the same movements
            Loaded wears = glb.base.isEmpty() ? null : get(glb.base);
            Loaded moves = glb.clipsOf.isEmpty() ? null : get(glb.clipsOf);
            if (moves != null) {
                glb.clips.putAll(moves.glb.clips);
            }
            ResourceLocation[] textures = new ResourceLocation[glb.textures.size()];
            for (int i = 0; i < textures.length; i++) {
                byte[] png = glb.textures.get(i);
                if (png == null) {
                    continue;
                }
                NativeImage image = NativeImage.read(new ByteArrayInputStream(png));
                DynamicTexture texture = new DynamicTexture(image);
                texture.setFilter(false, false);
                textures[i] = BehemothMoon.id("glb/" + name + "/" + i);
                Minecraft.getInstance().getTextureManager().register(textures[i], texture);
            }
            BehemothMoon.LOGGER.info("Behemoth Moon: creature model {} read ({} nodes, {} meshes, {} clips)", name, glb.nodes.size(),
                    glb.meshes.size(), glb.clips.size());
            return Optional.of(new Loaded(wears != null ? wears.glb : glb, textures));
        } catch (Exception e) {
            BehemothMoon.LOGGER.error("Behemoth Moon: could not read the creature model {}", file, e);
            return Optional.empty();
        }
    }
}
