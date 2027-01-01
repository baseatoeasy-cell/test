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

    private Sanctuaires() {
    }

    /** The surface over the sanctuary of this square (y of the first free block), or null. v2.51.0: his new cave, one of the places of Béhémoon (lieux/Lieux). */
    public static BlockPos dans(ChunkGenerator gen, RandomState state, long seed, int gx, int gz) {
        var l = dev.behemothmoon.lieux.Lieux.dans(new dev.behemothmoon.lieux.Lieux.Monde(gen, state, seed, MONDE), dev.behemothmoon.lieux.Genre.THALVEN, gx, gz);
        return l == null ? null : new BlockPos(l.x, l.y + 1, l.z);
    }

    private static final net.minecraft.world.level.LevelHeightAccessor MONDE = net.minecraft.world.level.LevelHeightAccessor.create(-64, 384);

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

    /** The stone he sleeps on, thirty-eight blocks under the isle. */
    public static BlockPos pied(BlockPos surface) {
        return surface.below(39);
    }

    /** Where the stair opens, among four broken pillars. */
    public static BlockPos entree(BlockPos surface) {
        return surface.offset(12, 0, 45);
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
        BlockPos f = pied(at);
        if (!l.hasChunkAt(f)) {
            return false;
        }
        if (l.getBlockState(f).is(dev.behemothmoon.registry.ModBlocks.VEILLE_THALVEN.get())) {
            Faits.of(l).vu(at);
            return false;
        }
        var q = dev.behemothmoon.lieux.Lieux.dans(dev.behemothmoon.lieux.Lieux.Monde.de(l), dev.behemothmoon.lieux.Genre.THALVEN, Math.floorDiv(at.getX() >> 4, PAS), Math.floorDiv(at.getZ() >> 4, PAS));
        if (q == null) {
            return false;
        }
        var hall = new net.minecraft.world.phys.AABB(q.zone[0], f.getY() - 3, q.zone[1], q.zone[2], at.getY() + 12, q.zone[3]);
        for (var p : l.players()) {
            if (!p.isSpectator() && hall.contains(p.position())) {
                return false; // (he would be walled in: later, once he has moved)
            }
        }
        for (int cx = q.zone[0] >> 4; cx <= q.zone[2] >> 4; cx++) {
            for (int cz = q.zone[1] >> 4; cz <= q.zone[3] >> 4; cz++) {
                if (!l.hasChunk(cx, cz)) {
                    return false;
                }
                for (var b : l.getChunk(cx, cz).getBlockEntities().values()) {
                    if (hall.contains(net.minecraft.world.phys.Vec3.atCenterOf(b.getBlockPos()))) {
                        BehemothMoon.LOGGER.info("[Behemoon] no sanctuary at {}: someone has built there ({})", at, b.getBlockState());
                        Faits.of(l).vu(at);
                        return false;
                    }
                }
            }
        }
        long t0 = System.nanoTime();
        dev.behemothmoon.lieux.Pose.tard(l, q);
        Faits.of(l).vu(at);
        BehemothMoon.LOGGER.info("[Behemoon] Thalven's sanctuary dug at {} in a land already made, {} ms", at, (System.nanoTime() - t0) / 1000000);
        return true;
    }
}
