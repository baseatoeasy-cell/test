package dev.behemothmoon.cinema;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.world.Behemoon;
import dev.behemothmoon.world.BehemoonData;
import dev.behemothmoon.world.BiomeHeart;
import dev.behemothmoon.world.BifrostTravel;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * v2.38.0 - finds where to shoot the film of the arrival in this world, once: a shore of the Seas of Regolith with an
 * island before it, a coast between the Scarlet Wastes and their sea, a fine cave under the Vale. The search reads the
 * land from its noise alone, off the game's thread; then the few chunks it needs are generated a handful at a time, and
 * the shots are set on the real ground (Tournage). It starts as soon as someone keeps a Selenian altar, long before they go.
 */
public final class Reperage {

    static final String MER = "mer", ECARLATE = "ecarlate", GROTTE = "grotte";
    static final TicketType<ChunkPos> TICKET = TicketType.create("behemothmoon_cinema", Comparator.comparingLong(ChunkPos::toLong));
    /** Chunks asked for at the same time while the places are prepared: the game must stay smooth. */
    private static final int AT_ONCE = Plan.STUDIO ? 60 : 20;
    private static final int STEP = 16, HALF = 16;

    /** A place found from the noise: a point, and the way the camera goes (or, for the coast, the way inland). */
    record Spot(int x, int z, double dx, double dz) {
    }

    private static final class Job {
        final String place;
        CompletableFuture<Spot> search;
        Spot spot;
        ChunkPos centre;
        List<ChunkPos> chunks = List.of();
        int asked;
        long since;

        Job(String place) {
            this.place = place;
        }
    }

    private static Job job;
    private static boolean wanted;
    private static MinecraftServer of;

    private Reperage() {
    }

    /** Someone will need the film: prepare it (nothing to do once it is). */
    public static void want(MinecraftServer server) {
        if (of != server) {
            of = server;
            job = null;
        }
        wanted = true;
    }

    static void forget() {
        wanted = false;
        job = null;
        of = null;
    }

    static boolean busy() {
        return job != null;
    }

    static int radius(MinecraftServer server) {
        return Math.max(5, Math.min(Plan.STUDIO ? 13 : 9, server.getPlayerList().getViewDistance()));
    }

    static List<ChunkPos> around(ChunkPos c, int r) {
        List<ChunkPos> out = new ArrayList<>();
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (x * x + z * z <= (r + 0.5) * (r + 0.5)) {
                    out.add(new ChunkPos(c.x + x, c.z + z));
                }
            }
        }
        out.sort(Comparator.comparingInt(p -> (p.x - c.x) * (p.x - c.x) + (p.z - c.z) * (p.z - c.z)));
        return out;
    }

    static void hold(ServerLevel moon, ChunkPos p, boolean on) {
        if (on) {
            moon.getChunkSource().addRegionTicket(TICKET, p, 0, p);
        } else {
            moon.getChunkSource().removeRegionTicket(TICKET, p, 0, p);
        }
    }

    static void tick(MinecraftServer server) {
        if (!wanted || of != server) {
            return;
        }
        ServerLevel moon = server.getLevel(Behemoon.LEVEL);
        if (moon == null) {
            wanted = false;
            return;
        }
        CinemaData data = CinemaData.get(server);
        BlockPos altar = BifrostTravel.arrival(server);
        if (job == null) {
            String next = !data.places.containsKey(MER) ? MER : !data.places.containsKey(ECARLATE) ? ECARLATE
                    : altar != null && !data.places.containsKey(GROTTE) ? GROTTE : null;
            if (next == null) {
                wanted = altar == null; // the cave waits for the arrival altar to stand
                return;
            }
            Job j = job = new Job(next);
            j.since = System.currentTimeMillis();
            BlockPos from = altar != null ? altar : new BlockPos(0, 80, 0);
            if (next.equals(GROTTE)) {
                j.spot = new Spot(altar.getX(), altar.getZ(), 0, 1);
            } else {
                j.search = CompletableFuture.supplyAsync(() -> next.equals(MER) ? sea(moon, from) : coast(moon, from), Util.backgroundExecutor());
            }
            return;
        }
        Job j = job;
        if (j.spot == null) {
            if (!j.search.isDone()) {
                return;
            }
            try {
                j.spot = j.search.join();
            } catch (RuntimeException e) {
                BehemothMoon.LOGGER.warn("[Cinema] looking for {} failed", j.place, e);
            }
            if (j.spot == null) {
                done(data, j, null);
                return;
            }
            BehemothMoon.LOGGER.info("[Cinema] {} found at {} {} (way {} {}) in {} ms", j.place, j.spot.x, j.spot.z,
                    String.format("%.2f", j.spot.dx), String.format("%.2f", j.spot.dz), System.currentTimeMillis() - j.since);
        }
        if (j.centre == null) {
            double off = j.place.equals(MER) ? -10 : j.place.equals(ECARLATE) ? 35 : 0;
            j.centre = new ChunkPos(new BlockPos((int) (j.spot.x + j.spot.dx * off), 0, (int) (j.spot.z + j.spot.dz * off)));
            j.chunks = around(j.centre, j.place.equals(GROTTE) ? 5 : radius(server));
        }
        // a handful of chunks at a time
        int waiting = 0;
        boolean all = true;
        for (int i = 0; i < j.asked; i++) {
            ChunkPos p = j.chunks.get(i);
            if (moon.getChunkSource().getChunkNow(p.x, p.z) == null) {
                waiting++;
                all = false;
            }
        }
        while (waiting < AT_ONCE && j.asked < j.chunks.size()) {
            hold(moon, j.chunks.get(j.asked++), true);
            waiting++;
            all = false;
        }
        if (!all) {
            return;
        }
        List<Plan> plans = null;
        try {
            Tournage t = new Tournage(moon);
            plans = j.place.equals(MER) ? t.sea(j.spot) : j.place.equals(ECARLATE) ? t.scarlet(j.spot) : t.cave(altar);
        } catch (RuntimeException e) {
            BehemothMoon.LOGGER.error("[Cinema] {} could not be set", j.place, e);
        }
        for (ChunkPos p : j.chunks) {
            hold(moon, p, false);
        }
        done(data, j, plans);
    }

    private static void done(CinemaData data, Job j, List<Plan> plans) {
        CompoundTag t = plans == null || plans.isEmpty() ? new CompoundTag() : Plan.save(plans);
        if (plans == null || plans.isEmpty()) {
            t.putBoolean("none", true);
        } else {
            t.putInt("cx", j.place.equals(GROTTE) ? plans.get(0).origin.getX() >> 4 : j.centre.x);
            t.putInt("cz", j.place.equals(GROTTE) ? plans.get(0).origin.getZ() >> 4 : j.centre.z);
        }
        data.places.put(j.place, t);
        data.setDirty();
        BehemothMoon.LOGGER.info("[Cinema] {} {} ({} ms)", j.place, plans == null || plans.isEmpty() ? "has nothing fitting here" : "is ready: " + plans.size() + " shots",
                System.currentTimeMillis() - j.since);
        job = null;
    }

    // ------------------------------------------------------------------ the search, from the noise alone (any thread)

    /** Heights of the bare land (the sea bed under water) on a grid. */
    private static final class Grid {
        final int x0, z0;
        final int[][] h = new int[2 * HALF + 1][2 * HALF + 1];

        Grid(ServerLevel moon, int cx, int cz) {
            x0 = cx - HALF * STEP;
            z0 = cz - HALF * STEP;
            var gen = moon.getChunkSource().getGenerator();
            var noise = moon.getChunkSource().randomState();
            for (int i = 0; i <= 2 * HALF; i++) {
                for (int k = 0; k <= 2 * HALF; k++) {
                    h[i][k] = gen.getBaseHeight(x0 + i * STEP, z0 + k * STEP, Heightmap.Types.OCEAN_FLOOR_WG, moon, noise);
                }
            }
        }

        /** Height near that point (MIN_VALUE off the grid). */
        int at(double x, double z) {
            int i = (int) Math.round((x - x0) / STEP), k = (int) Math.round((z - z0) / STEP);
            return i < 0 || k < 0 || i > 2 * HALF || k > 2 * HALF ? Integer.MIN_VALUE : h[i][k];
        }
    }

    private static BlockPos closest(ServerLevel moon, ResourceKey<Biome> land, BlockPos from) {
        var found = moon.findClosestBiome3d(h -> h.is(land), from, 6400, 32, 64);
        return found == null ? null : found.getFirst();
    }

    /** Open deep water, islands rising before it: x, z where the camera goes under, and its way. */
    private static Spot sea(ServerLevel moon, BlockPos from) {
        BlockPos near = closest(moon, Behemoon.REGOLITH_SEAS, from);
        if (near == null) {
            return null;
        }
        int sea = moon.getSeaLevel();
        Spot best = null;
        double bestScore = -1.0E9;
        BlockPos heart = BiomeHeart.find(moon, Behemoon.REGOLITH_SEAS, near, 192);
        BlockPos[] tries = {heart, heart.offset(420, 0, 0), heart.offset(0, 0, 420), heart.offset(-420, 0, 0), heart.offset(0, 0, -420)};
        for (BlockPos c : tries) {
            Grid g = new Grid(moon, c.getX(), c.getZ());
            for (int i = 0; i <= 2 * HALF; i++) {
                for (int k = 0; k <= 2 * HALF; k++) {
                    if (g.h[i][k] > sea - 17) {
                        continue;
                    }
                    int x = g.x0 + i * STEP, z = g.z0 + k * STEP;
                    for (int a = 0; a < 16; a++) {
                        double dx = Math.cos(a * Math.PI / 8), dz = Math.sin(a * Math.PI / 8);
                        double score = 0;
                        boolean ok = true;
                        for (int d = -16; d <= 40 && ok; d += 8) {
                            int h = g.at(x + dx * d, z + dz * d);
                            ok = h != Integer.MIN_VALUE && h <= sea - (d < 0 ? 5 : 14);
                            score += Math.min(8, sea - 14 - h) * 0.2;
                        }
                        for (int d = -64; d < -16 && ok; d += 8) {
                            int h = g.at(x + dx * d, z + dz * d);
                            ok = h != Integer.MIN_VALUE && h < sea + 30; // it may fly over an island
                            score += h > sea ? 1.5 : 0;
                        }
                        if (!ok || !Behemoon.REGOLITH_SEAS.equals(biome(moon, x, z))) {
                            continue;
                        }
                        // the islands seen ahead
                        for (int d = 52; d <= 130; d += 13) {
                            for (int s = -3; s <= 3; s++) {
                                double w = s * 0.17 * d;
                                int h = g.at(x + dx * d - dz * w, z + dz * d + dx * w);
                                if (h > sea) {
                                    int up = h - sea; // hills and beaches rather than one great wall
                                    score += (up <= 26 ? up + 3 : Math.max(-26, 29 - (up - 26) * 1.3)) * (1.0 - Math.abs(s) * 0.12) * 0.12;
                                }
                            }
                        }
                        if (score > bestScore) {
                            bestScore = score;
                            best = new Spot(x, z, dx, dz);
                        }
                    }
                }
            }
            if (bestScore > 80) {
                break;
            }
        }
        BehemothMoon.LOGGER.info("[Cinema] the sea: score {}", String.format("%.1f", bestScore));
        return best;
    }

    private static ResourceKey<Biome> biome(ServerLevel moon, int x, int z) {
        return moon.getUncachedNoiseBiome(x >> 2, 20, z >> 2).unwrapKey().orElse(null);
    }

    /** A shore of the Scarlet Sea with the Wastes rising behind it: a point of the shore, and the way inland. */
    private static Spot coast(ServerLevel moon, BlockPos from) {
        BlockPos near = closest(moon, Behemoon.SCARLET_SEA, from);
        if (near == null) {
            return null;
        }
        int sea = moon.getSeaLevel();
        Spot best = null;
        double bestScore = -1.0E9;
        BlockPos heart = BiomeHeart.find(moon, Behemoon.SCARLET_SEA, near, 96);
        BlockPos[] tries = {near, heart, near.offset(400, 0, 0), near.offset(0, 0, 400), near.offset(-400, 0, 0), near.offset(0, 0, -400)};
        for (BlockPos c : tries) {
            Grid g = new Grid(moon, c.getX(), c.getZ());
            for (int i = 0; i <= 2 * HALF; i++) {
                for (int k = 0; k <= 2 * HALF; k++) {
                    int here = g.h[i][k];
                    if (here < sea || here > sea + 12) {
                        continue;
                    }
                    int x = g.x0 + i * STEP, z = g.z0 + k * STEP;
                    for (int a = 0; a < 16; a++) {
                        double dx = Math.cos(a * Math.PI / 8), dz = Math.sin(a * Math.PI / 8);
                        double score = -(here - sea) * 0.4 - Math.max(0, g.at(x + dx * 16, z + dz * 16) - sea - 7) * 0.35; // a strand, not a cliff
                        boolean ok = true;
                        for (int d = 24; d <= 72 && ok; d += 16) { // the open sea
                            for (int s = -32; s <= 32 && ok; s += 16) {
                                int h = g.at(x - dx * d - dz * s, z - dz * d + dx * s);
                                ok = h != Integer.MIN_VALUE && h < sea - 1;
                                int deep = sea - h; // deep enough for the great beasts, not an abyss whose bed cannot be seen
                                score += Math.min(10, deep) * 0.12 - Math.max(0, deep - 24) * 0.1;
                            }
                        }
                        double min = 1.0E9, max = -1.0E9;
                        for (int d = 24; d <= 104 && ok; d += 16) { // the Wastes
                            for (int s = -32; s <= 32 && ok; s += 16) {
                                int h = g.at(x + dx * d - dz * s, z + dz * d + dx * s);
                                ok = h != Integer.MIN_VALUE && h >= sea - 3 && h < sea + 75;
                                min = Math.min(min, h);
                                max = Math.max(max, h);
                            }
                        }
                        if (!ok || !Behemoon.SCARLET_WASTES.equals(biome(moon, (int) (x + dx * 60), (int) (z + dz * 60)))) {
                            continue;
                        }
                        score += Math.min(28, max - min) * 0.35;
                        if (score > bestScore) {
                            bestScore = score;
                            best = new Spot(x, z, dx, dz);
                        }
                    }
                }
            }
            if (bestScore > 45) {
                break;
            }
        }
        BehemothMoon.LOGGER.info("[Cinema] the scarlet coast: score {}", String.format("%.1f", bestScore));
        return best;
    }
}
