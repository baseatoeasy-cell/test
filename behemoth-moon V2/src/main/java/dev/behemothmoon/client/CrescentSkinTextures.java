package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.entity.CrescentSkins;
import net.minecraft.resources.ResourceLocation;

/** The textures of the Crescent scouts' skins (same UV layout for the travellers' explorer and the Emissary's escort). */
final class CrescentSkinTextures {

    private static final ResourceLocation[] TEXTURES = new ResourceLocation[CrescentSkins.COUNT];
    private static final ResourceLocation[] GLOWS = new ResourceLocation[CrescentSkins.COUNT];

    static {
        for (int i = 0; i < CrescentSkins.COUNT; i++) {
            String name = i == 0 ? "crescent_traveller" : "crescent_traveller_" + i;
            TEXTURES[i] = BehemothMoon.id("textures/entity/" + name + ".png");
            GLOWS[i] = BehemothMoon.id("textures/entity/" + name + "_glow.png");
        }
    }

    private CrescentSkinTextures() {
    }

    static ResourceLocation texture(int skin) {
        return TEXTURES[Math.floorMod(skin, CrescentSkins.COUNT)];
    }

    static ResourceLocation glow(int skin) {
        return GLOWS[Math.floorMod(skin, CrescentSkins.COUNT)];
    }
}
