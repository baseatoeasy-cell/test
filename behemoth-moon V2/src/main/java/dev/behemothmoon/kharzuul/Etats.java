package dev.behemothmoon.kharzuul;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;

/** Block states by their written name ("legion_socle", "legion_brasero[facing=east,lit=true]"), the mod's own unless told otherwise; read once. */
final class Etats {

    private static final Map<String, BlockState> LUS = new HashMap<>();

    private Etats() {
    }

    static BlockState de(String s) {
        return LUS.computeIfAbsent(s, Etats::lire);
    }

    private static BlockState lire(String s) {
        int i = s.indexOf('[');
        String n = i < 0 ? s : s.substring(0, i);
        Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(n.indexOf(':') < 0 ? "behemothmoon:" + n : n));
        if (b == null || b == Blocks.AIR) {
            dev.behemothmoon.BehemothMoon.LOGGER.error("[Behemoon] the memory of the stone: no block {}", s);
            return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        }
        BlockState e = b.defaultBlockState();
        if (i >= 0) {
            for (String p : s.substring(i + 1, s.length() - 1).split(",")) {
                int k = p.indexOf('=');
                Property<?> q = b.getStateDefinition().getProperty(p.substring(0, k));
                e = q == null ? e : avec(e, q, p.substring(k + 1));
            }
        }
        return e;
    }

    private static <T extends Comparable<T>> BlockState avec(BlockState e, Property<T> p, String v) {
        return p.getValue(v).map(x -> e.setValue(p, x)).orElse(e);
    }
}
