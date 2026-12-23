package dev.behemothmoon.worldgen;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.block.VeilleBlock;
import dev.behemothmoon.registry.ModBlocks;
import dev.behemothmoon.thalven.Sanctuaires;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * v2.36.0 - Thalven's sanctuary (Alexandre, 22/12: "sanctuaire dans les grottes"): under an isle of the Crescent, a round hall
 * of his people's stone, broken pillars, the amethyst that closed over him, and his vigil stone in the middle. A few pillars
 * at the surface mark the way down, a winding stair.
 */
public final class SanctuaireTrait extends Feature<NoneFeatureConfiguration> {
    private static final int R = 15;
    /** (The CI plays a land made before the sanctuaries.) */
    public static boolean ancien;

    public SanctuaireTrait() {
        super(NoneFeatureConfiguration.CODEC);
    }

    private static BlockState b(String id) {
        Block x = ForgeRegistries.BLOCKS.getValue(BehemothMoon.id(id));
        return x == null || x == Blocks.AIR ? Blocks.AMETHYST_BLOCK.defaultBlockState() : x.defaultBlockState();
    }

    private static BlockState face(BlockState s, Direction d) {
        return s.hasProperty(HorizontalDirectionalBlock.FACING) ? s.setValue(HorizontalDirectionalBlock.FACING, d) : s;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        WorldGenLevel l = c.level();
        int cx = c.origin().getX() >> 4, cz = c.origin().getZ() >> 4;
        if (ancien) {
            return false;
        }
        BlockPos p = Sanctuaires.ici(c.chunkGenerator(), l.getLevel().getChunkSource().randomState(), l.getSeed(), cx, cz);
        if (p == null) {
            return false;
        }
        batir(l, Sanctuaires.pied(p), c.random());
        return true;
    }

    /** What the shell around him is made of. */
    public static boolean gangue(BlockState s) {
        ResourceLocation k = ForgeRegistries.BLOCKS.getKey(s.getBlock());
        return k != null && k.getNamespace().equals(BehemothMoon.MOD_ID) && (k.getPath().equals("crescent_crystal") || k.getPath().equals("crescent_geode") || k.getPath().equals("crescent_spike"));
    }

    /** The hall, its floor's blocks at f.y, and its stair to the open air. */
    public static void batir(net.minecraft.world.level.LevelAccessor l, BlockPos f, RandomSource r) {
        BlockState air = Blocks.CAVE_AIR.defaultBlockState(), gres = b("croissant_gres"), ruine = b("croissant_ruines"), fissure = b("croissant_fissure"), frise = b("croissant_frise"), roche = b("deep_lunar_stone"),
                cristal = b("crescent_crystal"), geode = b("crescent_geode"), pique = b("crescent_spike"), base = b("croissant_base"), fut = b("croissant_colonne"), bris = b("croissant_bris"), lune = b("moon_lantern"), rose = b("croissant_rose_vents");
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        // the hall and its shell (nothing of the sea may come in)
        for (int x = -R - 3; x <= R + 3; x++) {
            for (int z = -R - 3; z <= R + 3; z++) {
                double d = Math.sqrt(x * x + z * z) + 0.7 * Math.sin(Math.atan2(z, x) * 5 + f.getX());
                if (d > R + 2.6) {
                    continue;
                }
                double roof = d >= R ? 0 : 4 + 8 * Math.sqrt(Math.max(0, 1 - Math.pow(d / (R + 0.5), 2))) + 0.8 * Math.sin(x * 0.7) * Math.cos(z * 0.6);
                for (int y = -2; y <= 15; y++) {
                    q.set(f.getX() + x, f.getY() + y, f.getZ() + z);
                    if (y >= 1 && y <= roof) {
                        l.setBlock(q, air, 2);
                    } else if (y <= roof + 2.6) {
                        boolean wall = y >= 1 && y <= 4 && d < R + 1.4;
                        l.setBlock(q, wall ? r.nextInt(5) == 0 ? fissure : ruine : roche, 2);
                    }
                }
                if (d < R) {
                    double a = Math.toDegrees(Math.atan2(x, z));
                    boolean ray = Math.abs(Mth.positiveModulo(a, 45) - 22.5) > 20.5 && d > 2.5;
                    q.set(f.getX() + x, f.getY(), f.getZ() + z);
                    l.setBlock(q, d >= 4.5 && d < 5.6 || d >= 11 && d < 12 ? frise : ray ? gres : r.nextInt(6) == 0 ? fissure : r.nextInt(9) == 0 ? roche : d < 4.5 ? gres : ruine, 2);
                }
            }
        }
        // eight pillars, some of them broken
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * (i + 0.5) / 8;
            int x = (int) Math.round(Math.sin(a) * 11.6), z = (int) Math.round(Math.cos(a) * 11.6), h = i % 3 == 1 ? 2 + r.nextInt(3) : 9;
            for (int y = 1; y <= h; y++) {
                q.set(f.getX() + x, f.getY() + y, f.getZ() + z);
                if (y > 1 && !l.getBlockState(q).isAir()) {
                    break;
                }
                l.setBlock(q, y == 1 ? base : y == h && h < 9 ? face(bris, Direction.Plane.HORIZONTAL.getRandomDirection(r)) : y == 4 && h == 9 ? lune : fut, 2);
            }
            if (h < 9) {     // (a broken one keeps its lantern on what is left of it)
                q.set(f.getX() + x, f.getY() + h + 1, f.getZ() + z);
                l.setBlock(q, lune, 2);
            }
        }
        // the amethyst that closed over him: a broken shell behind his place, and what grew along the walls
        for (int i = 0; i < 26; i++) {
            double a = Math.PI + (i / 25.0 - 0.5) * 3.6, d = 3.7 + r.nextDouble() * 1.1;
            int x = (int) Math.round(Math.sin(a) * d), z = (int) Math.round(Math.cos(a) * d), h = 1 + (int) (3.6 * Math.cos((i / 25.0 - 0.5) * 2.6) * (0.6 + 0.5 * r.nextDouble()));
            for (int y = 1; y <= h; y++) {
                l.setBlock(q.set(f.getX() + x, f.getY() + y, f.getZ() + z), r.nextInt(3) == 0 ? cristal : geode, 2);
            }
            q.set(f.getX() + x, f.getY() + h + 1, f.getZ() + z);
            if (r.nextInt(3) != 0 && pique.canSurvive(l, q)) {
                l.setBlock(q, pique, 2);
            }
        }
        for (int i = 0; i < 46; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 12.6 + r.nextDouble() * 1.9;
            int x = (int) Math.round(Math.sin(a) * d), z = (int) Math.round(Math.cos(a) * d);
            q.set(f.getX() + x, f.getY() + 1, f.getZ() + z);
            if (Math.abs(x) < 3 && z > 0 || !l.getBlockState(q).isAir()) {
                continue;
            }
            if (i % 4 == 0) {
                l.setBlock(q, cristal, 2);
                q.move(Direction.UP);
            }
            if (l.getBlockState(q).isAir() && pique.canSurvive(l, q)) {
                l.setBlock(q, pique, 2);
            }
        }
        // the moonlight the stones kept: one can see whom one fights
        BlockState lueur = Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 13);
        for (int x = -12; x <= 12; x += 6) {
            for (int z = -12; z <= 12; z += 6) {
                if (x * x + z * z < 13.5 * 13.5 && l.getBlockState(q.set(f.getX() + x, f.getY() + 4, f.getZ() + z)).isAir()) {
                    l.setBlock(q, lueur, 2);
                }
            }
        }
        // his stone: he faces whoever comes down
        l.setBlock(f, ModBlocks.VEILLE_THALVEN.get().defaultBlockState().setValue(VeilleBlock.FACING, Direction.SOUTH), 2);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            l.setBlock(f.relative(d, 2), face(rose, d), 2);
        }
        // what his people left at the foot of the stair, and never came back for
        coffre(l, f.offset(5, 1, 12), Direction.WEST, r);
        coffre(l, f.offset(-5, 1, 12), Direction.EAST, r);
        l.setBlock(f.offset(-4, 1, 13), face(b("croissant_atlas"), Direction.NORTH), 2);
        l.setBlock(f.offset(4, 1, 13), face(b("croissant_fardeaux"), Direction.NORTH), 2);
        escalier(l, f, r, air, gres, ruine, fissure, fut, base, bris, lune);
    }

    private static void coffre(net.minecraft.world.level.LevelAccessor l, BlockPos p, Direction d, RandomSource r) {
        l.setBlock(p, face(b("crescent_chest"), d), 2);
        if (l.getBlockEntity(p) instanceof RandomizableContainerBlockEntity e) {
            e.setLootTable(BehemothMoon.id("chests/sanctuaire"), r.nextLong());
        }
    }

    /** A well five wide, half a block up at each step around its post, from the hall's door to the ground above. */
    private static void escalier(net.minecraft.world.level.LevelAccessor l, BlockPos f, RandomSource r, BlockState air, BlockState gres, BlockState ruine, BlockState fissure, BlockState fut, BlockState base, BlockState bris, BlockState lune) {
        int x0 = f.getX(), z0 = f.getZ() + 19, top = l.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x0, z0);
        for (int[] d : new int[][]{{2, 0}, {-2, 0}, {0, 2}, {0, -2}}) {
            top = Math.max(top, l.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x0 + d[0], z0 + d[1]));
        }
        top = Mth.clamp(top, f.getY() + 14, f.getY() + 90);
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        int[][] ring = {{0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}};
        BlockState slab = b("croissant_gres_dalle");
        for (int y = f.getY(); y <= top + 4; y++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    q.set(x0 + x, y, z0 + z);
                    boolean edge = Math.max(Math.abs(x), Math.abs(z)) == 2, post = x == 0 && z == 0;
                    if (y >= top) {
                        if (!edge || y > top) {
                            l.setBlock(q, air, 2);
                        }
                        continue;
                    }
                    l.setBlock(q, y == f.getY() ? gres : edge ? r.nextInt(6) == 0 ? fissure : ruine : post ? (y - f.getY()) % 6 == 4 ? lune : fut : air, 2);
                }
            }
        }
        for (int i = 0; ; i++) {
            double s = f.getY() + 1 + i * 0.5; // the top of this step
            if (s > top + 0.01) {
                break;
            }
            int[] at = ring[i % 8];
            int y = (int) Math.floor(s);
            if (i % 2 == 0) {
                if (i > 0) {
                    l.setBlock(q.set(x0 + at[0], y - 1, z0 + at[1]), gres, 2);
                }
            } else if (slab.hasProperty(BlockStateProperties.SLAB_TYPE)) {
                l.setBlock(q.set(x0 + at[0], y, z0 + at[1]), slab.setValue(BlockStateProperties.SLAB_TYPE, SlabType.BOTTOM), 2);
            }
        }
        // its door on the hall
        for (int z = f.getZ() + R - 2; z <= z0 - 2; z++) {
            for (int x = -2; x <= 2; x++) {
                for (int y = 0; y <= 4; y++) {
                    q.set(x0 + x, f.getY() + y, z);
                    if (Math.abs(x) < 2 && y >= 1 && y <= 3) {
                        l.setBlock(q, air, 2);
                    } else if (z > f.getZ() + R - 1 || y == 0) {
                        l.setBlock(q, y == 0 ? gres : ruine, 2);
                    }
                }
            }
        }
        // and what shows above: a broken ring of pillars on a paved floor
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                int d = Math.max(Math.abs(x), Math.abs(z));
                if (d < 2 || x * x + z * z > 19 || r.nextInt(7) == 0) {
                    continue;
                }
                q.set(x0 + x, top - 1, z0 + z);
                for (int y = top; y <= top + 4; y++) {
                    BlockState o = l.getBlockState(q.setY(y));
                    if (!o.isAir()) {
                        l.setBlock(q, air, 2);
                    }
                }
                l.setBlock(q.setY(top - 1), r.nextInt(4) == 0 ? fissure : r.nextBoolean() ? gres : ruine, 2);
                for (int y = top - 2; y > top - 7 && !l.getBlockState(q.setY(y)).isSolidRender(l, q); y--) {
                    l.setBlock(q, ruine, 2);
                }
            }
        }
        for (int i = 0; i < 4; i++) {
            int x = i % 2 == 0 ? 3 : -3, z = i < 2 ? 3 : -3, h = 1 + r.nextInt(4);
            l.setBlock(q.set(x0 + x, top - 1, z0 + z), ruine, 2);
            for (int y = 0; y <= h; y++) {
                l.setBlock(q.set(x0 + x, top + y, z0 + z), y == 0 ? base : y == h ? i == 0 ? lune : face(bris, Direction.Plane.HORIZONTAL.getRandomDirection(r)) : fut, 2);
            }
        }
    }
}
