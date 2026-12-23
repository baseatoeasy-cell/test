package dev.behemothmoon.thalven;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.worldgen.PontDuVal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v2.36.1 (Alexandre, 23/12: "je suis allé sur la croix et j'ai rien trouvé") - in lands made before it existed, a sanctuary is dug as
 * a player draws near; so the cross of a chart is always true.
 * v2.36.0 - where Thalven's sanctuaries are: one at most in each square of the world 48 chunks wide, under an isle of the
 * Crescent. Worked out from the seed alone, so that a chart can point to one that nobody has seen yet.
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class Sanctuaires {
    private static final int PAS = 48;
    private static final Map<Long, BlockPos> CONNUS = new ConcurrentHashMap<>();
    private static final BlockPos AUCUN = new BlockPos(0, -999, 0);
    private static long graine;

    private Sanctuaires() {
    }

    /** The surface over the sanctuary of this square (y of the first free block, by the relief's curve), or null. */
    public static BlockPos dans(ChunkGenerator gen, RandomState state, long seed, int gx, int gz) {
        if (seed != graine) {
            CONNUS.clear();
            graine = seed;
        }
        BlockPos p = CONNUS.computeIfAbsent((long) gx << 32 ^ gz & 0xFFFFFFFFL, k -> chercher(gen, state, seed, gx, gz));
        return p == AUCUN ? null : p;
    }

    private static BlockPos chercher(ChunkGenerator gen, RandomState state, long seed, int gx, int gz) {
        RandomSource r = RandomSource.create(seed ^ gx * 341873128712L ^ gz * 132897987541L ^ 0x7A1FE2L);
        PontDuVal.Ground g = PontDuVal.curve(state);
        for (int i = 0; i < 40; i++) {
            int x = ((gx * PAS + 3 + r.nextInt(PAS - 6)) << 4) + 8, z = ((gz * PAS + 3 + r.nextInt(PAS - 6)) << 4) + 8;
            int h = g.at(x, z);
            // (firm ground for the way down, and an isle's thickness around)
            if (h < 67 || h > 96 || g.at(x + 14, z) < 60 || g.at(x - 14, z) < 60 || g.at(x, z + 14) < 60 || g.at(x, z - 14) < 60) {
                continue;
            }
            boolean ok = true;
            for (int[] d : new int[][]{{0, 0}, {28, 0}, {-28, 0}, {0, 28}, {0, -28}}) {
                ok &= gen.getBiomeSource().getNoiseBiome(x + d[0] >> 2, 16, z + d[1] >> 2, state.sampler()).is(BehemothMoon.id("regolith_seas"));
            }
            if (ok) {
                return new BlockPos(x, h, z);
            }
        }
        return AUCUN;
    }

    public static BlockPos pres(ServerLevel l, BlockPos from, int r) {
        var gen = l.getChunkSource().getGenerator();
        var state = l.getChunkSource().randomState();
        int w = PAS * 16, gx = Math.floorDiv(from.getX(), w), gz = Math.floorDiv(from.getZ(), w), rings = r / w + 1;
        BlockPos best = null;
        double bd = (double) r * r;
        for (int k = 0; k <= rings; k++) {
            if (best != null && bd < Math.pow((k - 1) * (double) w, 2)) {
                break;
            }
            for (int i = -k; i <= k; i++) {
                for (int j = -k; j <= k; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != k) {
                        continue;
                    }
                    BlockPos p = dans(gen, state, l.getSeed(), gx + i, gz + j);
                    double dx = p == null ? 0 : p.getX() - from.getX(), dz = p == null ? 0 : p.getZ() - from.getZ();
                    if (p != null && dx * dx + dz * dz < bd) {
                        bd = dx * dx + dz * dz;
                        best = p;
                    }
                }
            }
        }
        return best;
    }

    /** The sanctuary whose room is cut in this chunk, or null. */
    public static BlockPos ici(ChunkGenerator gen, RandomState state, long seed, int cx, int cz) {
        BlockPos p = dans(gen, state, seed, Math.floorDiv(cx, PAS), Math.floorDiv(cz, PAS));
        return p != null && p.getX() >> 4 == cx && p.getZ() >> 4 == cz ? p : null;
    }

    /** The stone he sleeps on, thirty blocks under the isle. */
    public static BlockPos pied(BlockPos surface) {
        return new BlockPos(surface.getX(), net.minecraft.util.Mth.clamp(surface.getY() - 30, 0, 36), surface.getZ());
    }

    /** Where the stair opens, among four broken pillars. */
    public static BlockPos entree(BlockPos surface) {
        return surface.offset(0, 0, 19);
    }

    /** Those that stand (or were left aside), so that nothing is ever dug twice. */
    private static final class Faits extends net.minecraft.world.level.saveddata.SavedData {
        final java.util.Set<Long> vus = new java.util.HashSet<>();

        static Faits of(ServerLevel l) {
            return l.getDataStorage().computeIfAbsent(t -> {
                Faits f = new Faits();
                for (long k : t.getLongArray("Vus")) {
                    f.vus.add(k);
                }
                return f;
            }, Faits::new, "behemothmoon_sanctuaires");
        }

        void vu(BlockPos p) {
            vus.add(p.asLong());
            setDirty();
        }

        @Override
        public net.minecraft.nbt.CompoundTag save(net.minecraft.nbt.CompoundTag t) {
            t.putLongArray("Vus", vus.stream().mapToLong(Long::longValue).toArray());
            return t;
        }
    }

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void tick(net.minecraftforge.event.TickEvent.LevelTickEvent e) {
        if (e.phase != net.minecraftforge.event.TickEvent.Phase.END || !(e.level instanceof ServerLevel l) || l.getGameTime() % 40 != 11 || l.players().isEmpty()
                || !l.dimension().equals(dev.behemothmoon.world.Behemoon.LEVEL)) {
            return;
        }
        for (var p : l.players()) {
            BlockPos at = pres(l, p.blockPosition(), 150);
            if (at == null || Faits.of(l).vus.contains(at.asLong())) {
                continue;
            }
            if (creuser(l, at)) {
                return;
            }
        }
    }

    /** Digs it if it is not there; true when it did. */
    private static boolean creuser(ServerLevel l, BlockPos at) {
        int cx = at.getX() >> 4, cz = at.getZ() >> 4;
        for (int i = -1; i <= 1; i++) {
            for (int k = -1; k <= 1; k++) {
                if (!l.hasChunk(cx + i, cz + k)) {
                    return false;
                }
            }
        }
        BlockPos f = pied(at);
        if (l.getBlockState(f).is(dev.behemothmoon.registry.ModBlocks.VEILLE_THALVEN.get())) {
            Faits.of(l).vu(at);
            return false;
        }
        var hall = new net.minecraft.world.phys.AABB(f.offset(-20, -3, -20), f.offset(20, 60, 26));
        for (var p : l.players()) {
            if (!p.isSpectator() && hall.contains(p.position())) {
                return false; // (he would be walled in: later, once he has moved)
            }
        }
        for (int i = -1; i <= 1; i++) {
            for (int k = -1; k <= 1; k++) {
                for (var q : l.getChunk(cx + i, cz + k).getBlockEntities().values()) {
                    if (hall.contains(net.minecraft.world.phys.Vec3.atCenterOf(q.getBlockPos()))) {
                        BehemothMoon.LOGGER.info("[Behemoon] no sanctuary at {}: someone has built there ({})", at, q.getBlockState());
                        Faits.of(l).vu(at);
                        return false;
                    }
                }
            }
        }
        long t0 = System.nanoTime();
        dev.behemothmoon.worldgen.SanctuaireTrait.batir(l, f, RandomSource.create(at.asLong()));
        Faits.of(l).vu(at);
        BehemothMoon.LOGGER.info("[Behemoon] Thalven's sanctuary dug at {} in a land already made, {} ms", at, (System.nanoTime() - t0) / 1000000);
        return true;
    }
}
