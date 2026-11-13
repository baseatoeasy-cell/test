package dev.behemothmoon.entity;

import net.minecraft.util.RandomSource;

/**
 * The skins of the Crescent scouts (v2.6.5), shared by the exiles' explorer and the explorers of the Emissary's escort:
 * 0 violet, 1 night blue, 2 plum, 3 ash (textures/entity/crescent_exile[_n].png, tools/mobs/make_exile_skins.py).
 */
public final class CrescentSkins {

    public static final int COUNT = 4;

    private CrescentSkins() {
    }

    public static int random(RandomSource random) {
        return random.nextInt(COUNT);
    }

    /** Another skin than this one (so that two scouts side by side never look alike). */
    public static int other(int skin, RandomSource random) {
        return Math.floorMod(skin + 1 + random.nextInt(COUNT - 1), COUNT);
    }
}
