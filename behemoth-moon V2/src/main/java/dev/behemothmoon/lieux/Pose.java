package dev.behemothmoon.lieux;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.ronde.PierreDeRonde;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/** v2.51.0 - the last step of each chunk of Béhémoon: it draws the part of every place that stands in it, and nothing outside of itself. */
public final class Pose extends Feature<NoneFeatureConfiguration> {
    /** (The CI plays a land made before the places.) */
    public static boolean ancien;

    public Pose() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        if (ancien) {
            return false;
        }
        WorldGenLevel l = c.level();
        int x0 = c.origin().getX() >> 4 << 4, z0 = c.origin().getZ() >> 4 << 4;
        Lieux.Monde w = new Lieux.Monde(c.chunkGenerator(), l.getLevel().getChunkSource().randomState(), l.getSeed(), l);
        List<Lieu> ici = Lieux.sur(w, x0, z0, x0 + 15, z0 + 15, null);
        for (Lieu q : ici) {
            try {
                new Pose.Coup(l, q, x0, z0).tout();
            } catch (RuntimeException e) {
                BehemothMoon.LOGGER.error("[Behemoon] {} at {} {} {}: its part in the chunk {} {} failed", q.nom(), q.x, q.y, q.z, x0 >> 4, z0 >> 4, e);
            }
        }
        return !ici.isEmpty();
    }

    /** In a land already made (all of its chunks awake): the whole place at once. */
    public static void tard(net.minecraft.server.level.ServerLevel l, Lieu q) {
        for (int cx = q.zone[0] >> 4; cx <= q.zone[2] >> 4; cx++) {
            for (int cz = q.zone[1] >> 4; cz <= q.zone[3] >> 4; cz++) {
                new Coup(l, q, cx << 4, cz << 4).tout();
            }
        }
    }

    // ------------------------------------------------------------------ states

    private static final Map<String, BlockState[]> ETATS = new ConcurrentHashMap<>();

    /** The states of a building's palette, turned; null where the mod has no such block. */
    static BlockState[] etats(Plan p, int k) {
        return ETATS.computeIfAbsent(p.nom + "|" + (k & 3), q -> {
            BlockState[] out = new BlockState[p.palette.length];
            for (int i = 0; i < out.length; i++) {
                out[i] = lire(Plan.tourner(p.palette[i], k), p.nom);
            }
            return out;
        });
    }

    private static BlockState lire(String s, String ou) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), s, false).blockState();
        } catch (CommandSyntaxException e) {
            BehemothMoon.LOGGER.error("[Behemoon] {}: {} ({})", ou, s, e.getMessage());
            return null;
        }
    }

    private static final Map<String, BlockState> UN = new ConcurrentHashMap<>();

    static BlockState b(String id) {
        return UN.computeIfAbsent(id, k -> {
            BlockState s = lire("behemothmoon:" + k, "lieux");
            return s == null ? Blocks.STONE.defaultBlockState() : s;
        });
    }

    /** The Vale's, the Legion's and the Crescent's ground: its top, what is under it, its rock. */
    private static BlockState[] sols(Genre.Pays p) {
        return switch (p) {
            case VAL -> new BlockState[]{b("selenian_grass_block"), b("selenian_soil"), b("lunar_stone")};
            case LEGION -> new BlockState[]{b("scarlet_ash"), b("scorched_rock"), b("scorched_rock")};
            default -> new BlockState[]{b("regolith"), b("regolith"), b("lunar_stone")};
        };
    }

    /** Ground, as opposed to what grows or flows on it. */
    private static boolean terre(BlockState s) {
        return !s.isAir() && s.getFluidState().isEmpty() && !s.canBeReplaced() && !s.is(BlockTags.LOGS) && !s.is(BlockTags.LEAVES) && !s.is(BlockTags.FLOWERS) && !s.is(BlockTags.SAPLINGS)
                && s.blocksMotion();
    }

    private static double lisse(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    // ------------------------------------------------------------------ one place in one chunk

    private static final class Coup {
        final WorldGenLevel l;
        final Lieu q;
        final int x0, z0;
        final BlockState[] sol;
        final BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        final BlockState air = Blocks.AIR.defaultBlockState(), eau = Blocks.WATER.defaultBlockState();

        Coup(WorldGenLevel l, Lieu q, int x0, int z0) {
            this.l = l;
            this.q = q;
            this.x0 = x0;
            this.z0 = z0;
            sol = sols(q.genre.pays);
        }

        void tout() {
            if (q.village != null) {
                village();
            } else if (q.genre.sol != Genre.Sol.LARGE) {
                terrain();
            }
            boolean monde = false;
            for (Lieu.Corps c : q.corps()) {
                if (c.touche(x0, z0, x0 + 15, z0 + 15)) {
                    batir(c);
                }
                monde |= marquer(c);
            }
            if (q.village != null) {
                bords();
                arbres();
                for (Village.Hote h : q.village.hotes) {
                    monde |= hote(h);
                }
            }
            if (monde) {
                Peuplement.attendre(x0 >> 4, z0 >> 4);
            }
        }

        boolean ici(int x, int z) {
            return x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16;
        }

        void met(int x, int y, int z, BlockState s) {
            if (s != null && ici(x, z) && y > l.getMinBuildHeight() && y < l.getMaxBuildHeight()) {
                l.setBlock(m.set(x, y, z), s, 2);
            }
        }

        /** The ground's top block, under trees, plants and water. */
        int sommet(int x, int z) {
            int y = l.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
            y = Math.max(y, l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1);
            while (y > l.getMinBuildHeight() + 1 && !terre(l.getBlockState(m.set(x, y, z)))) {
                y--;
            }
            return y;
        }

        /** Brings a column's ground to this height, and clears what stands on it. */
        void niveler(int x, int z, int t) {
            int haut = Math.max(l.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z), l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z)), n = sommet(x, z);
            for (int y = Math.max(haut, n); y > t; y--) {
                BlockState s = l.getBlockState(m.set(x, y, z));
                if (y <= Lieux.EAU && t < Lieux.EAU) {
                    if (!s.getFluidState().is(Fluids.WATER) || !s.is(Blocks.WATER)) {
                        met(x, y, z, eau);
                    }
                } else if (!s.isAir()) {
                    met(x, y, z, air);
                }
            }
            for (int y = Math.min(n + 1, t - 2); y <= t; y++) {
                met(x, y, z, y == t && t >= Lieux.EAU ? sol[0] : y > t - 4 ? sol[1] : sol[2]);
            }
            for (int y = Math.max(haut, t) + 1; y <= Lieux.EAU && t < Lieux.EAU; y++) {
                met(x, y, z, eau);
            }
        }

        void terrain() {
            Plan p = q.plan;
            int[] a = p.parcelle;
            int marge = q.genre.marge;
            for (int x = x0; x < x0 + 16; x++) {
                for (int z = z0; z < z0 + 16; z++) {
                    int u = Plan.tx(x - q.x, z - q.z, 4 - q.k), v = Plan.tz(x - q.x, z - q.z, 4 - q.k);
                    double d = Math.hypot(Math.max(Math.max(a[0] - u, 0), u - a[2]), Math.max(Math.max(a[1] - v, 0), v - a[3]));
                    if (d > marge) {
                        continue;
                    }
                    int n = sommet(x, z), f = p.fond(u, v), but = q.y + (f == Integer.MIN_VALUE ? 0 : f);
                    int t = (int) Math.round(but + (n - but) * lisse(d / marge));
                    if (t != n || d <= 2) {
                        niveler(x, z, t);
                    }
                }
            }
        }

        void batir(Lieu.Corps c) {
            BlockState[] e = etats(c.plan(), c.k());
            boolean flotte = q.genre == Genre.RADEAU;
            for (int x = x0; x < x0 + 16; x++) {
                for (int z = z0; z < z0 + 16; z++) {
                    int X = x, Z = z, u = Plan.tx(x - c.x(), z - c.z(), 4 - c.k()), v = Plan.tz(x - c.x(), z - c.z(), 4 - c.k());
                    c.plan().colonne(u, v, (y, n, i) -> {
                        BlockState s = e[i];
                        if (s == null) {
                            return;
                        }
                        boolean mouille = s.hasProperty(BlockStateProperties.WATERLOGGED);
                        if (flotte && y == c.plan().y0) { // (the pole that holds the raft goes down to the bed)
                            for (int Y = c.y() + y - 1; Y > c.y() - 40 && !terre(l.getBlockState(m.set(X, Y, Z))); Y--) {
                                met(X, Y, Z, mouille ? s.setValue(BlockStateProperties.WATERLOGGED, true) : s);
                            }
                        }
                        for (int k = 0; k < n; k++) {
                            int Y = c.y() + y + k;
                            met(X, Y, Z, mouille && Y <= Lieux.EAU && l.getFluidState(m.set(X, Y, Z)).is(Fluids.WATER) && !cale(c.plan(), u, y + k, v) ? s.setValue(BlockStateProperties.WATERLOGGED, true) : s);
                        }
                        int Y = c.y() + y + n; // (no weed on a floor)
                        if (!s.isAir() && !c.plan().dit(u, y + n, v) && ici(X, Z) && l.getBlockState(m.set(X, Y, Z)).getBlock() instanceof net.minecraft.world.level.block.BushBlock && !l.getBlockState(m).canSurvive(l, m)) {
                            met(X, Y, Z, air);
                        }
                    });
                }
            }
        }

        /** In a hold, below the water but dry: what stands there brings no water in. */
        private boolean cale(Plan p, int u, int y, int v) {
            return p.creux(u + 1, y, v) || p.creux(u - 1, y, v) || p.creux(u, y, v + 1) || p.creux(u, y, v - 1) || p.creux(u, y + 1, v);
        }

        /** The loot of its chests, the troops of its braziers, the posts of its soldiers; is there someone else to bring here? */
        boolean marquer(Lieu.Corps c) {
            for (Plan.Marque b : c.plan().butins) {
                int x = c.wx(b.x(), b.z()), z = c.wz(b.x(), b.z());
                if (ici(x, z) && l.getBlockEntity(m.set(x, c.y() + b.y(), z).immutable()) instanceof RandomizableContainerBlockEntity r) {
                    r.setLootTable(new ResourceLocation(b.quoi()), l.getRandom().nextLong());
                }
            }
            for (Plan.Marque b : c.plan().levees) {
                int x = c.wx(b.x(), b.z()), z = c.wz(b.x(), b.z());
                if (ici(x, z) && l.getBlockEntity(m.set(x, c.y() + b.y(), z).immutable()) instanceof dev.behemothmoon.batir.Levee.Entite r) {
                    r.troupe(b.quoi());
                }
            }
            boolean monde = false;
            for (Plan.Habitant h : c.plan().habitants) {
                int x = c.wx(h.x(), h.z()), z = c.wz(h.x(), h.z());
                if (ici(x, z)) {
                    monde |= !poster(c.plan().nom.startsWith("legion/"), h.y() >= 6, x, c.y() + h.y(), z, h.qui(), h.geste(), h.yaw() + 90 * c.k());
                }
            }
            return monde;
        }

        /** A soldier gets his unseen post; false: this one is no soldier. */
        boolean poster(boolean legion, boolean haut, int x, int y, int z, String qui, String geste, int yaw) {
            if (qui.equals("crescent_cart")) {
                BlockPos p = new BlockPos(x, y, z);
                if (l.getBlockState(p).canBeReplaced()) {
                    l.setBlock(p, b("croissant_brouette").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.fromYRot(yaw)), 2);
                }
                return true;
            }
            String[] s = Peuplement.soldat(legion, qui);
            if (s == null) {
                return Peuplement.personne(qui);
            }
            Block b = ForgeRegistries.BLOCKS.getValue(BehemothMoon.id(s[0].equals("val") ? "poste_du_val" : "poste_de_la_legion"));
            BlockPos p = new BlockPos(x, y, z);
            if (!(b instanceof PierreDeRonde) || !l.getBlockState(p).canBeReplaced()) {
                return true;
            }
            l.setBlock(p, b.defaultBlockState().setValue(PierreDeRonde.FACING, Direction.fromYRot(yaw)), 2);
            if (l.getBlockEntity(p) instanceof PierreDeRonde.Entite e) {
                boolean marche = geste.startsWith("marche");
                e.ordonner(s[1], marche ? PierreDeRonde.RODE : PierreDeRonde.GARDE, s[0].equals("val") ? 2 : 0, haut);
            }
            return true;
        }

        // -------------------------------------------------- a village

        /** The same number for the same column, whatever the chunk that asks. */
        double hasard(int x, int z, int sel) {
            long h = (x * 341873128712L ^ z * 132897987541L ^ q.village.graine * 31 + sel) * 0x9E3779B97F4A7C15L;
            h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
            h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
            return (h >>> 11) * 0x1.0p-53;
        }

        void village() {
            Village v = q.village;
            for (int x = x0; x < x0 + 16; x++) {
                for (int z = z0; z < z0 + 16; z++) {
                    int a = x - q.x, b = z - q.z;
                    if (Math.max(Math.abs(a), Math.abs(b)) > v.rayon) {
                        continue;
                    }
                    int i = Village.c(a, b);
                    if (v.terre.eau(a, b)) {
                        for (Village.Piece p : v.pieces) { // (the bed under the ferryman's and the fisherman's floors)
                            if (p.n.equals("passeur") || p.n.equals("pecheur")) {
                                int u = Plan.tx(a - p.ox, b - p.oz, 4 - p.k), w = Plan.tz(a - p.ox, b - p.oz, 4 - p.k), f = p.plan.fond(u, w);
                                int[] c = p.plan.boite;
                                if (f != Integer.MIN_VALUE && u <= c[2] + 1 && w >= c[1] - 1 && w <= c[3] + 1) {
                                    niveler(x, z, q.y + p.y + f);
                                }
                            }
                        }
                        continue;
                    }
                    boolean rue = v.route[i] != 0;
                    if (v.garde[i] && !v.fixe[i] && !rue) {
                        continue;
                    }
                    int t = q.y + v.sol[i];
                    niveler(x, z, t);
                    double r = hasard(a, b, 1);
                    if (rue) {
                        boolean net = v.net(i);
                        double d = r * .5 + v.milieu(a, b) * 1.1;
                        met(x, t, z, v.parvis(i) || net && d < .52 || v.seuil(i) && d < .45 ? b("val_pave") : d < (net ? .74 : .45) ? b("cobbled_lunar_stone") : b("selenian_path"));
                        if (v.dalle[i]) {
                            met(x, t + 1, z, hasard(a, b, 2) < .75 ? b("val_pierre_dalle") : b("val_brique_dalle"));
                        }
                    } else if (r < .20) {
                        met(x, t + 1, z, r < .17 ? b("selenian_grass") : b(new String[]{"starpetal", "jade_fern", "moonbloom", "starlace"}[(int) (hasard(a, b, 3) * 4)]));
                    }
                }
            }
        }

        void bords() {
            Village v = q.village;
            v.bords.forEach((k, n) -> {
                int a = (int) (k >> 32), b = (int) (long) k, x = q.x + a, z = q.z + b;
                if (!ici(x, z) || n.equals("pnj") || !Village.dans(a, b) || v.fixe[Village.c(a, b)]) {
                    return;
                }
                int y = v.garde[Village.c(a, b)] ? sommet(x, z) : q.y + v.sol[Village.c(a, b)];
                if (terre(l.getBlockState(m.set(x, y + 1, z)))) {
                    return;
                }
                if (n.equals("lampadaire")) {
                    met(x, y + 1, z, b("val_socle"));
                    met(x, y + 2, z, b("jade_fence"));
                    met(x, y + 3, z, b("jade_fence"));
                    met(x, y + 4, z, b("val_lampe_miel"));
                } else {
                    met(x, y + 1, z, b("val_appareil"));
                    met(x, y + 2, z, b("val_appareil"));
                    met(x, y + 3, z, b("val_liseret_jade"));
                    met(x, y + 4, z, b("val_brasero"));
                }
            });
            for (int[] r : v.rochers) {
                for (int[] d : new int[][]{{0, 0}, {1, 0}, {0, 1}, {-1, 0}}) {
                    int x = q.x + r[0] + d[0], z = q.z + r[1] + d[1];
                    if (ici(x, z)) {
                        met(x, sommet(q.x + r[0], q.z + r[1]) + 1, z, d[0] == 0 && d[1] == 0 ? b("cobbled_lunar_stone") : b("lunar_stone"));
                    }
                }
            }
        }

        int auSol(int a, int b) {
            int i = Village.c(a, b);
            return q.village.garde[i] ? sommet(q.x + a, q.z + b) : q.y + q.village.sol[i];
        }

        /** The jades of the village: each chunk grows the same tree, and keeps its own part of it. */
        void arbres() {
            for (int[] t : q.village.arbres) {
                int x = q.x + t[0], z = q.z + t[1], h = t[2];
                if (x < x0 - 8 || x > x0 + 23 || z < z0 - 8 || z > z0 + 23) {
                    continue;
                }
                Random r = new Random(x * 131L + z);
                int y = auSol(t[0], t[1]) + 1;
                BlockState tronc = b("jade_log"), fe = b("jade_leaves");
                if (fe.hasProperty(BlockStateProperties.DISTANCE)) {
                    fe = fe.setValue(BlockStateProperties.DISTANCE, 1);
                }
                for (int i = 0; i < h; i++) {
                    met(x, y + i, z, tronc);
                }
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}}) {
                    int n = 2 + r.nextInt(2);
                    for (int i = 1; i <= n; i++) {
                        met(x + d[0] * i, y + h - 2 + (i == n ? 1 : 0), z + d[1] * i, tronc.setValue(BlockStateProperties.AXIS, d[0] != 0 ? Direction.Axis.X : Direction.Axis.Z));
                    }
                    boule(x + d[0] * n, y + h, z + d[1] * n, r, fe);
                }
                boule(x, y + h + 1, z, r, fe);
            }
        }

        void boule(int x, int y, int z, Random r, BlockState fe) {
            for (int j = -1; j < 3; j++) {
                double d = 3 - (j == 2 ? 1 : 0) - (j == -1 ? .3 : 0);
                for (int a = -3; a <= 3; a++) {
                    for (int b = -3; b <= 3; b++) {
                        double k = Math.hypot(a, b);
                        if (k <= d && !(k > d - .8 && r.nextDouble() < .3) && ici(x + a, z + b) && l.getBlockState(m.set(x + a, y + j, z + b)).isAir()) {
                            met(x + a, y + j, z + b, fe);
                        }
                    }
                }
            }
        }

        boolean hote(Village.Hote h) {
            int x = q.x + h.x(), z = q.z + h.z();
            if (!ici(x, z)) {
                return false;
            }
            return !poster(false, false, x, auSol(h.x(), h.z()) + h.y() - q.village.sol[Village.c(h.x(), h.z())], z, h.qui(), h.qui().contains("lancier") ? "garde" : "marche", h.yaw());
        }
    }
}
