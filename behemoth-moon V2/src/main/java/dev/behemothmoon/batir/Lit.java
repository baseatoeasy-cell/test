package dev.behemothmoon.batir;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Map;

/** v2.50.0 - a bed of Béhémoon: the game's bed in everything (one sleeps in it, its villagers too), drawn by its own model. */
public final class Lit extends BedBlock {
    public Lit(Properties p) {
        super(DyeColor.WHITE, p);
    }

    @Override
    public RenderShape getRenderShape(BlockState s) {
        return RenderShape.MODEL;
    }

    /** (The game's own entity would draw a white bed over it.) */
    @Override
    public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
        return new Entite(p, s);
    }

    public static final class Entite extends BlockEntity {
        public Entite(BlockPos p, BlockState s) {
            super(BatirRegistre.LIT.get(), p, s);
        }
    }

    /** Their pillows are homes, as those of the game's beds: a villager only sleeps in a bed that is a "home" for the world. */
    public static void maisons() {
        BlockState rouge = Blocks.RED_BED.defaultBlockState().setValue(PART, BedPart.HEAD);
        List<BlockState> tetes = BatirRegistre.lits().stream().flatMap(b -> b.getStateDefinition().getPossibleStates().stream()).filter(s -> s.getValue(PART) == BedPart.HEAD).toList();
        int n = 0;
        for (Class<?> c : new Class<?>[]{PoiTypes.class, net.minecraftforge.registries.GameData.class}) {
            for (var f : c.getDeclaredFields()) {
                try {
                    if (!Modifier.isStatic(f.getModifiers()) || !Map.class.isAssignableFrom(f.getType())) {
                        continue;
                    }
                    f.setAccessible(true);
                    n += ajouter((Map<?, ?>) f.get(null), rouge, tetes);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    BehemothMoon.LOGGER.debug("[Behemoon] beds: {} {}", f.getName(), e.toString());
                }
            }
        }
        boolean ok = tetes.stream().allMatch(s -> PoiTypes.forState(s).map(h -> h.is(PoiTypes.HOME)).orElse(false));
        BehemothMoon.LOGGER.info("[Behemoon] beds of Béhémoon as homes: {} ({} states, {} maps)", ok, tetes.size(), n);
    }

    @SuppressWarnings("unchecked")
    private static int ajouter(Map<?, ?> m, BlockState rouge, List<BlockState> tetes) {
        Object v = m == null ? null : m.get(rouge);
        if (v == null) {
            return 0;
        }
        for (BlockState s : tetes) {
            ((Map<Object, Object>) m).put(s, v);
        }
        return 1;
    }
}
