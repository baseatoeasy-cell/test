package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.registry.BehemoonBlocks;
import dev.behemothmoon.registry.ModCreatures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * v2.22.0 - the life of the Mers de Regolithe that the biome's spawn lists cannot place (they place the Sautefailles
 * and the Loups on the islands, the Meduses, Voiliers and Fusants in the sea): the Picore-lunes on the crescent trees,
 * the Retourne-galets on the shores, the Rosaces on the underwater cliffs, the Fendecume at its rock pool, the Kraken
 * in the deep water and the Pelerin in the open sea - the last three rare. Every 5 s, around each player in the
 * biome, one kind is tried; each keeps a local ceiling (sheets 02-IA-SPAWNS-ET-INTERACTIONS and the species').
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class RegolithLife {

    private RegolithLife() {
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || !level.dimension().equals(Behemoon.LEVEL)
                || level.getGameTime() % 100 != 61 || !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        dawn(level);
        caveCleanup(level);
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !level.getBiome(player.blockPosition()).is(Behemoon.REGOLITH_SEAS)) {
                continue;
            }
            RandomSource r = level.random;
            thin(level, player);
            // the Behemoth's beasts (sheet 02: the trio at night only on the islands, the burrowers in the caves)
            // v2.22.1: the night's trio and the cave beasts get every other turn (Alexandre: no Stalker seen at night)
            boolean underground = inCave(level, player);
            if ((underground || night(level) && r.nextBoolean()) && level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL) {
                behemoths(level, player, r);
                continue;
            }
            if (night(level) && r.nextInt(3) == 0) {
                nightJellies(level, player, r); // v2.24.0: the luminous night
                continue;
            }
            switch (r.nextInt(10)) {
                case 0, 1 -> picores(level, player, r);
                case 2, 3 -> retournes(level, player, r);
                case 4 -> rosaces(level, player, r);
                case 5 -> fendecume(level, player, r);
                case 6 -> kraken(level, player, r);
                case 7 -> pelerin(level, player, r);
                default -> herds(level, player, r);
            }
        }
    }

    private static EntityType<BehemoonCreature> type(String id) {
        return ModCreatures.TYPES.get(id).get();
    }

    static int around(ServerLevel level, BlockPos at, String id, double r) {
        return level.getEntities(type(id), new net.minecraft.world.phys.AABB(at).inflate(r), e -> true).size();
    }

    private static BehemoonCreature spawn(ServerLevel level, String id, double x, double y, double z, float yaw, boolean check) {
        BehemoonCreature c = type(id).create(level);
        if (c == null) {
            return null;
        }
        c.moveTo(x, y, z, yaw, 0.0F);
        if (check && !level.noCollision(c)) {
            return null;
        }
        c.finalizeSpawn(level, level.getCurrentDifficultyAt(c.blockPosition()), MobSpawnType.NATURAL, null, null);
        c.setYRot(yaw);
        c.yBodyRot = yaw;
        c.yHeadRot = yaw;
        level.addFreshEntity(c);
        return c;
    }

    private static BlockPos column(ServerPlayer p, RandomSource r, int min, int max) {
        double a = r.nextDouble() * Math.PI * 2.0;
        double d = min + r.nextDouble() * (max - min);
        return BlockPos.containing(p.getX() + Math.cos(a) * d, p.getY(), p.getZ() + Math.sin(a) * d);
    }

    private static boolean seas(ServerLevel level, BlockPos p) {
        return level.isLoaded(p) && level.getBiome(p).is(Behemoon.REGOLITH_SEAS);
    }

    private static boolean water(ServerLevel level, BlockPos p) {
        return level.getFluidState(p).is(FluidTags.WATER);
    }

    /** The surface of the sea at this column (the top water block), or null if it is land. */
    private static BlockPos seaTop(ServerLevel level, int x, int z) {
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        BlockPos p = new BlockPos(x, top, z);
        return water(level, p) ? p : null;
    }

    private static int depth(ServerLevel level, BlockPos top) {
        int d = 0;
        while (d < 48 && water(level, top.below(d + 1))) {
            d++;
        }
        return d + 1;
    }

    private static boolean rocky(BlockState st) {
        return st.is(dev.behemothmoon.registry.ModBlocks.REGOLITH.get()) || st.is(dev.behemothmoon.registry.ModBlocks.LUNAR_STONE.get())
                || st.is(BehemoonBlocks.PALE_SAND.get()) || st.is(BlockTags.SAND) || st.is(BlockTags.BASE_STONE_OVERWORLD);
    }

    /**
     * The islands are small and far apart: packs of 2 or 3 Loups des iles (at most 3 within 96 blocks) on an island's
     * firm ground under the sky, 24 to 48 blocks away; Sautefailles only to bring back a herd where the wolves have eaten
     * them all (2 or 3, none within 64 blocks). v2.22.1 (Alexandre: far too many Sautefailles).
     */
    private static void herds(ServerLevel level, ServerPlayer p, RandomSource r) {
        boolean wolves = r.nextInt(3) != 0;
        String id = wolves ? "loup_des_iles" : "sautefaille_du_croissant";
        if (around(level, p.blockPosition(), id, wolves ? 96 : 64) >= (wolves ? 3 : 1)) {
            return;
        }
        // v2.23.0 (CI: 0 or 1 Stalker in 90 s by night - spawned 24 to 48 blocks off, most of them on the water or gone
        // before they found anyone): 20 to 40 blocks off, 32 tries, and the pack tracks the player it came for
        for (int t = 0; t < 32; t++) {
            BlockPos c = column(p, r, 20, 40);
            if (!seas(level, c)) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
            BlockPos at = new BlockPos(c.getX(), y, c.getZ());
            if (!level.getFluidState(at).isEmpty() || !level.getFluidState(at.below()).isEmpty() || level.getBlockState(at.below()).is(BlockTags.LEAVES)
                    || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP) || !level.canSeeSky(at)) {
                continue;
            }
            int n = 2 + r.nextInt(2);
            for (int i = 0; i < n * 3 && n > 0; i++) {
                int x = at.getX() + r.nextInt(7) - 3, z = at.getZ() + r.nextInt(7) - 3;
                int yy = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos q = new BlockPos(x, yy, z);
                if (level.getFluidState(q).isEmpty() && level.getFluidState(q.below()).isEmpty() && !level.getBlockState(q.below()).is(BlockTags.LEAVES)
                        && spawn(level, id, x + 0.5, yy, z + 0.5, r.nextFloat() * 360.0F, true) != null) {
                    n--;
                }
            }
            return;
        }
    }

    /**
     * v2.22.1 (Alexandre: an island covered with Sautefailles) - at most 8 Sautefailles and 6 Loups des iles within 64
     * blocks of a player: the extra wild ones, out of sight (more than 24 blocks from every player), unnamed, never fed,
     * bred nor tamed, are taken away. It also clears the herds that the 2.22.0 had piled up in existing worlds.
     */
    private static void thin(ServerLevel level, ServerPlayer p) {
        for (String id : new String[]{"sautefaille_du_croissant", "loup_des_iles"}) {
            int max = id.equals("loup_des_iles") ? 6 : 8; // v2.23.0: 8 (10 before; Alexandre: still too many)
            var list = level.getEntities(type(id), new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(64), e -> e.isAlive());
            if (list.size() <= max) {
                continue;
            }
            list.sort(java.util.Comparator.comparingDouble(e -> -e.distanceToSqr(p)));
            int extra = list.size() - max;
            for (BehemoonCreature c : list) {
                if (extra <= 0) {
                    break;
                }
                if (c.hasCustomName() || c.isPersistenceRequired() || c.isLeashed() || c.owner != null) {
                    continue;
                }
                boolean seen = false;
                for (ServerPlayer o : level.players()) {
                    if (o.distanceToSqr(c) < 24 * 24) {
                        seen = true;
                        break;
                    }
                }
                if (!seen) {
                    c.discard();
                    extra--;
                }
            }
        }
    }

    /** v2.22.1 - night by the day clock (as the creatures' brains read it). */
    /**
     * v2.25.1 (Alexandre: nothing in the caves by day, only at night) - in a cave: under a roof with little sky light,
     * not only 8 blocks below the surface. A shallow cave counted as the surface: by day nothing came, and at night
     * only the surface's Trackers, who went down after the player.
     */
    public static boolean inCave(ServerLevel level, net.minecraft.world.entity.player.Player p) {
        BlockPos eye = BlockPos.containing(p.getX(), p.getEyeY(), p.getZ());
        if (p.getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX(), p.getBlockZ()) - 8) {
            return true;
        }
        return !level.canSeeSky(eye) && level.getBrightness(net.minecraft.world.level.LightLayer.SKY, eye) <= 7
                && !level.getBlockState(eye.above()).isAir() || !level.canSeeSky(eye) && level.getBrightness(net.minecraft.world.level.LightLayer.SKY, eye) <= 3;
    }

    static boolean night(ServerLevel level) {
        long t = Math.floorMod(level.getDayTime(), 24000L);
        return t > 13000 && t < 23000;
    }

    /**
     * The columns of a ring around the player (every 2 blocks, 8 to {@code max} blocks), in a random order: the
     * spawners look over the whole ring instead of a few random columns (v2.22.1: the Picore-lunes and Retourne-galets
     * were never found, their places are narrow - a tree top, a strip of shore).
     */
    private static java.util.List<int[]> ring(ServerPlayer p, RandomSource r, int min, int max) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        for (int dx = -max; dx <= max; dx += 2) {
            for (int dz = -max; dz <= max; dz += 2) {
                int d2 = dx * dx + dz * dz;
                if (d2 >= min * min && d2 <= max * max) {
                    out.add(new int[]{p.getBlockX() + dx + r.nextInt(2), p.getBlockZ() + dz + r.nextInt(2)});
                }
            }
        }
        java.util.Collections.shuffle(out, new java.util.Random(r.nextLong()));
        return out;
    }

    /** Picore-lunes: 1 to 3 on the top of a tree's leaves of the islands, 12-40 blocks away; at most 8 around. */
    private static void picores(ServerLevel level, ServerPlayer p, RandomSource r) {
        feeders(level, p, r);
        if (around(level, p.blockPosition(), "picore_lune", 48) >= 8) {
            return;
        }
        for (int[] c : ring(p, r, 12, 40)) {
            BlockPos col = new BlockPos(c[0], 0, c[1]);
            if (!level.isLoaded(col)) {
                continue;
            }
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, c[0], c[1]);
            BlockPos at = new BlockPos(c[0], top, c[1]);
            if (!level.getBlockState(at.below()).is(BlockTags.LEAVES) || !level.getBlockState(at).isAir() || !seas(level, at)) {
                continue;
            }
            int n = 1 + (r.nextInt(3) == 0 ? 1 + r.nextInt(2) : 0);
            for (int i = 0; i < n * 4 && n > 0; i++) {
                int x = c[0] + r.nextInt(5) - 2, z = c[1] + r.nextInt(5) - 2;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                BlockPos q = new BlockPos(x, y, z);
                if (level.getBlockState(q.below()).is(BlockTags.LEAVES) && level.getBlockState(q).isAir()
                        && spawn(level, "picore_lune", x + 0.5, y, z + 0.5, r.nextFloat() * 360.0F, true) != null) {
                    n--;
                }
            }
            return;
        }
    }

    /**
     * v2.24.0 (Alexandre: a filled feeder, and no bird came) - a filled Mangeoire within 48 blocks of a player, with no
     * Picore-lune within 24 blocks of it, draws one or two from the trees around: they appear out of the players' sight
     * (more than 16 blocks from everyone), on leaves - or on the ground if there is no tree - within 24 blocks of it, and
     * fly to it.
     */
    private static void feeders(ServerLevel level, ServerPlayer p, RandomSource r) {
        var found = level.getPoiManager().findAll(h -> h.is(dev.behemothmoon.registry.RegolithFarm.MANGEOIRE_POI_KEY), q -> true,
                p.blockPosition(), 48, net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY).toList();
        for (BlockPos feeder : found) {
            if (around(level, feeder, "picore_lune", 24) > 0) {
                continue;
            }
            int n = 1 + r.nextInt(2);
            for (int t = 0; t < 40 && n > 0; t++) {
                int x = feeder.getX() + r.nextInt(41) - 20, z = feeder.getZ() + r.nextInt(41) - 20;
                if (!level.isLoaded(new BlockPos(x, 0, z))) {
                    continue;
                }
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                BlockPos q = new BlockPos(x, y, z);
                BlockState under = level.getBlockState(q.below());
                boolean leaves = under.is(BlockTags.LEAVES);
                if (!level.getBlockState(q).isAir() || !level.getFluidState(q.below()).isEmpty() || !(leaves || t >= 24 && under.isFaceSturdy(level, q.below(), net.minecraft.core.Direction.UP))
                        || Math.abs(y - feeder.getY()) > 16 || !seas(level, q)) {
                    continue;
                }
                boolean seen = false;
                for (ServerPlayer o : level.players()) {
                    if (o.distanceToSqr(x + 0.5, y, z + 0.5) < 16 * 16) {
                        seen = true;
                        break;
                    }
                }
                if (!seen && spawn(level, "picore_lune", x + 0.5, y, z + 0.5, r.nextFloat() * 360.0F, true) != null) {
                    n--;
                }
            }
            return; // one feeder a round
        }
    }

    /** Retourne-galets: 1 to 3 on mineral ground at the water's edge, under the sky, 10-36 blocks away; at most 6 around. */
    private static void retournes(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (around(level, p.blockPosition(), "retourne_galet", 40) >= 6) {
            return;
        }
        for (int[] c : ring(p, r, 10, 36)) {
            BlockPos col = new BlockPos(c[0], 0, c[1]);
            if (!level.isLoaded(col)) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c[0], c[1]);
            BlockPos at = new BlockPos(c[0], y, c[1]);
            BlockState under = level.getBlockState(at.below());
            if (!level.getFluidState(at).isEmpty() || !level.getFluidState(at.below()).isEmpty() || under.is(BlockTags.LEAVES)
                    || !under.isFaceSturdy(level, at.below(), Direction.UP) || !level.canSeeSky(at) || !seas(level, at)) {
                continue;
            }
            boolean shore = false;
            for (BlockPos q : BlockPos.betweenClosed(at.offset(-2, -2, -2), at.offset(2, 0, 2))) {
                if (water(level, q)) {
                    shore = true;
                    break;
                }
            }
            if (!shore) {
                continue;
            }
            int n = 1 + r.nextInt(3);
            for (int i = 0; i < n * 3 && n > 0; i++) {
                int x = c[0] + r.nextInt(3) - 1, z = c[1] + r.nextInt(3) - 1;
                int yy = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos q = new BlockPos(x, yy, z);
                if (level.getFluidState(q).isEmpty() && level.getFluidState(q.below()).isEmpty()
                        && spawn(level, "retourne_galet", x + 0.5, yy, z + 0.5, r.nextFloat() * 360.0F, true) != null) {
                    n--;
                }
            }
            return;
        }
    }

    /**
     * Rosaces des tombants: 1 to 3 on the faces of an underwater cliff (solid rock behind and above, 2 blocks of water in
     * front, 3 or more under the surface), their back to the rock; at most 8 around, never two within 3 blocks.
     * v2.22.1: any solid rock (only a few stones before) and the whole ring looked over (Alexandre found none).
     */
    private static void rosaces(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (around(level, p.blockPosition(), "rosace_des_tombants", 40) >= 8) {
            return;
        }
        int placed = 0, want = 1 + r.nextInt(3);
        for (int[] c : ring(p, r, 6, 36)) {
            BlockPos col = new BlockPos(c[0], 0, c[1]);
            if (!level.isLoaded(col)) {
                continue;
            }
            BlockPos top = seaTop(level, c[0], c[1]);
            if (top == null || !seas(level, top)) {
                continue;
            }
            int d = depth(level, top);
            if (d < 5) {
                continue;
            }
            for (int k = 3; k < d - 1 && placed < want; k++) {
                BlockPos w = top.below(k);
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockPos rock = w.relative(dir);
                    if (!level.getBlockState(rock).isSolidRender(level, rock) || !level.getBlockState(rock.above()).isSolidRender(level, rock.above())
                            || !level.getBlockState(rock.below()).isSolidRender(level, rock.below())
                            || !water(level, w.above()) || !water(level, w.below()) || !water(level, w.relative(dir.getOpposite()))
                            || !water(level, w.relative(dir.getOpposite(), 2))) {
                        continue;
                    }
                    if (around(level, w, "rosace_des_tombants", 3) > 0) {
                        break;
                    }
                    double x = w.getX() + 0.5 - dir.getStepX() * 0.35, z = w.getZ() + 0.5 - dir.getStepZ() * 0.35;
                    if (spawn(level, "rosace_des_tombants", x, w.getY() - 0.2, z, dir.getOpposite().toYRot(), false) != null) {
                        placed++;
                        k += 3;
                    }
                    break;
                }
            }
            if (placed >= want) {
                return;
            }
        }
    }

    /**
     * The Fendecume: one at its refuge, a rock pool or shallow water against a rocky shore (1-2 blocks deep), 20-48
     * blocks away; at most one within 48 blocks.
     */
    private static void fendecume(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (around(level, p.blockPosition(), "fendecume", 48) >= 1 || r.nextInt(3) != 0) {
            return;
        }
        for (int t = 0; t < 20; t++) {
            BlockPos c = column(p, r, 20, 48);
            if (!seas(level, c)) {
                continue;
            }
            BlockPos top = seaTop(level, c.getX(), c.getZ());
            if (top == null || depth(level, top) > 2 || !rocky(level.getBlockState(top.below(depth(level, top))))) {
                continue;
            }
            int rock = 0;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                for (int k = 1; k <= 3; k++) {
                    BlockPos q = top.relative(dir, k);
                    if (!water(level, q) && rocky(level.getBlockState(q.below())) || rocky(level.getBlockState(q)) && !water(level, q)) {
                        rock++;
                        break;
                    }
                }
            }
            if (rock < 2) {
                continue;
            }
            BlockPos at = top.below(depth(level, top) - 1);
            if (dev.behemothmoon.camp.Lighthouse.suppressed(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5)) {
                return; // v2.29.0: a mist lighthouse keeps four in five away
            }
            BehemoonCreature f = spawn(level, "fendecume", at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360.0F, true);
            if (f != null) {
                f.home = at;
            }
            return;
        }
    }

    /** The Kraken: rare and alone, 12 blocks of water or more with room for its arms; out of sight; one within 96 blocks. */
    private static void kraken(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (around(level, p.blockPosition(), "kraken_des_profondeurs", 96) >= 1 || r.nextInt(4) != 0
                || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            return;
        }
        for (int t = 0; t < 12; t++) {
            BlockPos c = column(p, r, 28, 56);
            if (!seas(level, c)) {
                continue;
            }
            BlockPos top = seaTop(level, c.getX(), c.getZ());
            if (top == null || depth(level, top) < 12) {
                continue;
            }
            BlockPos at = top.below(depth(level, top) - 5);
            boolean room = true;
            for (BlockPos q : BlockPos.betweenClosed(at.offset(-3, 0, -3), at.offset(3, 4, 3))) {
                if (!water(level, q)) {
                    room = false;
                    break;
                }
            }
            if (room) {
                spawn(level, "kraken_des_profondeurs", at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360.0F, true);
                return;
            }
        }
    }

    /** The Pelerin: rare and alone in the open sea (10 blocks of water, room for its size), 40-80 blocks away; one within 160. */
    private static void pelerin(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (around(level, p.blockPosition(), "pelerin_du_croissant", 160) >= 1 || r.nextInt(4) != 0) {
            return;
        }
        for (int t = 0; t < 12; t++) {
            BlockPos c = column(p, r, 40, 80);
            if (!seas(level, c)) {
                continue;
            }
            BlockPos top = seaTop(level, c.getX(), c.getZ());
            if (top == null || depth(level, top) < 10) {
                continue;
            }
            BlockPos at = top.below(5);
            boolean room = true;
            for (BlockPos q : BlockPos.betweenClosed(at.offset(-4, -2, -6), at.offset(4, 3, 6))) {
                if (!water(level, q)) {
                    room = false;
                    break;
                }
            }
            if (room) {
                spawn(level, "pelerin_du_croissant", at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360.0F, true);
                return;
            }
        }
    }

    /**
     * v2.24.0 - the luminous night (Alexandre liked the idea): by night, a swarm of 4 to 7 Meduses-lanternes rises in
     * open water (6 blocks deep or more) 16 to 40 blocks from a player at sea or on the shore, up to 12 within 48 blocks.
     */
    private static void nightJellies(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (around(level, p.blockPosition(), "meduse_lanterne", 48) >= 12) {
            return;
        }
        for (int t = 0; t < 16; t++) {
            BlockPos c = column(p, r, 16, 40);
            if (!level.isLoaded(c) || !seas(level, c)) {
                continue;
            }
            BlockPos top = seaTop(level, c.getX(), c.getZ());
            if (top == null || depth(level, top) < 6) {
                continue;
            }
            int n = 4 + r.nextInt(4);
            for (int i = 0; i < n; i++) {
                BlockPos q = top.offset(r.nextInt(7) - 3, -2 - r.nextInt(3), r.nextInt(7) - 3);
                if (water(level, q) && water(level, q.above())) {
                    spawn(level, "meduse_lanterne", q.getX() + 0.5, q.getY(), q.getZ() + 0.5, r.nextFloat() * 360.0F, false);
                }
            }
            return;
        }
    }

    private static int aroundType(ServerLevel level, BlockPos at, EntityType<?> type, double r) {
        return level.getEntities(type, new net.minecraft.world.phys.AABB(at).inflate(r), e -> true).size();
    }

    /**
     * The six beasts of the Behemoth already in the mod, where sheet 02 puts them in the Mers de Regolithe: Stalkers
     * (2-3) and, rarely, a Ravager (it breaks into its minions when it dies) on the islands' firm ground at night only;
     * a Burrower in the islands' caves; a Deep Burrower in the deep caves (its fragments come from it). Not in the
     * Overworld, no change to the Behemoth Moon's own spawns.
     */
    private static void behemoths(ServerLevel level, ServerPlayer p, RandomSource r) {
        boolean underground = inCave(level, p);
        if (underground) {
            caves(level, p, r);
            return;
        }
        if (!night(level)) {
            return;
        }
        boolean ravager = r.nextInt(6) == 0;
        EntityType<?> type = ravager ? dev.behemothmoon.registry.ModEntities.BEHEMOTH_RAVAGER.get() : dev.behemothmoon.registry.ModEntities.BEHEMOTH_STALKER.get();
        if (aroundType(level, p.blockPosition(), type, ravager ? 128 : 64) >= (ravager ? 1 : 4)) {
            return;
        }
        for (int t = 0; t < 16; t++) {
            BlockPos c = column(p, r, 24, 48);
            if (!seas(level, c)) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
            BlockPos at = new BlockPos(c.getX(), y, c.getZ());
            if (!level.getFluidState(at).isEmpty() || !level.getFluidState(at.below()).isEmpty() || level.getBlockState(at.below()).is(BlockTags.LEAVES)
                    || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)) {
                continue;
            }
            int n = ravager ? 1 : 2 + r.nextInt(2);
            for (int i = 0; i < n; i++) {
                BlockPos q = i == 0 ? at : new BlockPos(at.getX() + r.nextInt(5) - 2, 0, at.getZ() + r.nextInt(5) - 2);
                if (i > 0) {
                    q = q.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, q.getX(), q.getZ()));
                    if (!level.getFluidState(q).isEmpty() || !level.getFluidState(q.below()).isEmpty()) {
                        continue;
                    }
                }
                var mob = mob(level, type, q, r);
                if (mob != null) {
                    // the night's beasts track the player they came for, and leave at dawn (dusk())
                    mob.getPersistentData().putBoolean(NIGHT_TAG, true);
                    mob.setPersistenceRequired();
                    if (!p.isCreative() && !p.isSpectator()) {
                        mob.setTarget(p);
                    }
                }
            }
            return;
        }
    }

    static final String CAVE_TAG = "behemothmoon_regolith_cave";

    /**
     * v2.24.0 (Alexandre: still nothing in the caves, by day or by night; all the Behemoth's beasts, without exception,
     * must be there - since Thalven fell before the Chief of the Legions, the caves have become dangerous): by day and by
     * night, in the caves of the Mers de Regolithe, every Behemoth beast of the mod comes - a pack of 2-3 Trackers, 1-2
     * Burrowers, 2-4 burrower fragments, 2-3 Ravager minions, a Deep Burrower (more often below y 0), or rarely a
     * Ravager with two minions. They appear 12 to 30 blocks off, on a cave floor (no sky light) that the player's own
     * cave reaches (a search through the open air from the player: no more beasts lost in sealed pockets of rock), and
     * come for the player. At most 8 around a player (one Ravager, one Deep Burrower); gone when no one is within 64.
     */
    private static void caves(ServerLevel level, ServerPlayer p, RandomSource r) {
        java.util.List<net.minecraft.world.entity.Mob> near = level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(56),
                e -> e.isAlive() && e.getPersistentData().getBoolean(CAVE_TAG));
        if (near.size() >= CAVE_MAX) {
            return;
        }
        java.util.List<BlockPos> spots = caveFloors(level, p, 12, 40);
        if (spots.isEmpty()) {
            return;
        }
        // v2.24.1 (Alexandre: only fragments seen, and above all the Burrower, the Abyssal Burrower and the Ravager are
        // wanted): two groups a round while there is room
        for (int g = 0; g < 2 && near.size() < CAVE_MAX; g++) {
            caveGroup(level, p, r, near, spots);
            near = level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(56),
                    e -> e.isAlive() && e.getPersistentData().getBoolean(CAVE_TAG));
        }
    }

    /** At most 12 cave beasts around a player; 2 Ravagers, 2 Abyssal Burrowers. */
    static final int CAVE_MAX = 12;

    private static void caveGroup(ServerLevel level, ServerPlayer p, RandomSource r, java.util.List<net.minecraft.world.entity.Mob> near, java.util.List<BlockPos> spots) {
        boolean deep = p.getY() < 0;
        int roll = r.nextInt(100);
        EntityType<?> type;
        int n;
        // Burrowers 28, Abyssal Burrower 18 (28 below y 0), Ravager 16 (+2 minions), Trackers 18, minions 10, fragments rest
        if (roll < 28) {
            type = dev.behemothmoon.registry.ModEntities.BEHEMOTH_BURROWER.get();
            n = 1 + r.nextInt(2);
        } else if (roll < (deep ? 56 : 46)) {
            type = dev.behemothmoon.registry.ModEntities.BEHEMOTH_DEEP_BURROWER.get();
            n = 1;
        } else if (roll < (deep ? 72 : 62)) {
            type = dev.behemothmoon.registry.ModEntities.BEHEMOTH_RAVAGER.get();
            n = 1;
        } else if (roll < (deep ? 86 : 80)) {
            type = dev.behemothmoon.registry.ModEntities.BEHEMOTH_STALKER.get();
            n = 2 + r.nextInt(2);
        } else if (roll < (deep ? 94 : 90)) {
            type = dev.behemothmoon.registry.ModEntities.BEHEMOTH_RAVAGER_MINION.get();
            n = 2 + r.nextInt(2);
        } else {
            type = dev.behemothmoon.registry.ModEntities.BEHEMOTH_BURROWER_FRAGMENT.get();
            n = 2 + r.nextInt(2);
        }
        EntityType<?> chosen = type;
        boolean big = type == dev.behemothmoon.registry.ModEntities.BEHEMOTH_RAVAGER.get() || type == dev.behemothmoon.registry.ModEntities.BEHEMOTH_DEEP_BURROWER.get();
        if (big && near.stream().filter(e -> e.getType() == chosen).count() >= 2) {
            type = dev.behemothmoon.registry.ModEntities.BEHEMOTH_BURROWER.get();
            n = 1 + r.nextInt(2);
        }
        BlockPos at = spots.get(r.nextInt(spots.size()));
        if (type == dev.behemothmoon.registry.ModEntities.BEHEMOTH_RAVAGER.get() || type == dev.behemothmoon.registry.ModEntities.BEHEMOTH_DEEP_BURROWER.get()) {
            // v2.24.1 (CI: the Ravager, 3.5 blocks tall, never fitted and only its minions came) - a floor of the cave
            // where its whole body fits, else Burrowers in its place
            at = null;
            for (int k = 0; k < 240 && at == null; k++) {
                BlockPos o = spots.get(r.nextInt(spots.size()));
                if (level.noCollision(type.getAABB(o.getX() + 0.5, o.getY(), o.getZ() + 0.5)) && !level.containsAnyLiquid(type.getAABB(o.getX() + 0.5, o.getY(), o.getZ() + 0.5))) {
                    at = o;
                }
            }
            if (at == null) {
                at = spots.get(r.nextInt(spots.size()));
                type = dev.behemothmoon.registry.ModEntities.BEHEMOTH_BURROWER.get();
                n = 2;
            }
        }
        n = Math.min(n, CAVE_MAX - near.size());
        for (int i = 0; i < n; i++) {
            BlockPos q = at;
            if (i > 0) {
                // the pack keeps together: a floor near the first one
                BlockPos best = null;
                double bd = Double.MAX_VALUE;
                for (int k = 0; k < 16; k++) {
                    BlockPos o = spots.get(r.nextInt(spots.size()));
                    double d = o.distSqr(at);
                    if (d < bd && d > 0) {
                        bd = d;
                        best = o;
                    }
                }
                q = best != null && bd <= 64 ? best : at;
            }
            cave(level, p, type, q, r, spots);
        }
        if (type == dev.behemothmoon.registry.ModEntities.BEHEMOTH_RAVAGER.get()) {
            for (int i = 0; i < 2; i++) {
                cave(level, p, dev.behemothmoon.registry.ModEntities.BEHEMOTH_RAVAGER_MINION.get(), at, r, spots);
            }
        }
    }

    /** One beast on the floor q - or, if its body does not fit there (CI: packs came short), on another floor nearby. */
    private static void cave(ServerLevel level, ServerPlayer p, EntityType<?> type, BlockPos q, RandomSource r, java.util.List<BlockPos> spots) {
        net.minecraft.world.entity.Mob mob = null;
        for (int t = 0; t < 6 && mob == null; t++) {
            BlockPos at = q;
            if (t > 0) {
                BlockPos best = null;
                double bd = Double.MAX_VALUE;
                for (int k = 0; k < 10; k++) {
                    BlockPos o = spots.get(r.nextInt(spots.size()));
                    double d = o.distSqr(q);
                    if (d < bd) {
                        bd = d;
                        best = o;
                    }
                }
                at = best;
            }
            mob = mob(level, type, at, r);
        }
        if (mob != null) {
            mob.getPersistentData().putBoolean(CAVE_TAG, true);
            mob.setPersistenceRequired();
            if (!p.isCreative() && !p.isSpectator()) {
                mob.setTarget(p);
            }
        }
    }

    /**
     * The cave floors the player's own cave reaches: a search through the open, dry air from the player's feet (at most
     * 6 000 blocks, 32 around), keeping the dark floors (no sky light, a sturdy block below, 3 blocks of air above)
     * between min and max blocks from the player.
     */
    static java.util.List<BlockPos> caveFloors(ServerLevel level, ServerPlayer p, int min, int max) {
        // v2.24.1 (CI and Alexandre: nothing in a great cavern) - the search walks the cave's floor, not its air: in a
        // great cavern the air within 12 blocks alone was more than the search could hold, and no floor far enough was
        // ever reached. From the floor under the player (up to 40 blocks below, for one flying), floor to floor (a step
        // of up to 3 blocks up or down), at most 12 000 floors within max blocks.
        BlockPos start = floorUnder(level, p.blockPosition(), 40);
        return start == null ? new java.util.ArrayList<>() : floorsFrom(level, start, min, max);
    }

    static java.util.List<BlockPos> floorsFrom(ServerLevel level, BlockPos start, int min, int max) {
        java.util.List<BlockPos> out = new java.util.ArrayList<>();
        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        java.util.Set<Long> seen = new java.util.HashSet<>();
        queue.add(start);
        seen.add(start.asLong());
        while (!queue.isEmpty() && seen.size() < 12000) {
            BlockPos c = queue.poll();
            double d2 = c.distSqr(start);
            if (d2 >= min * min && d2 <= max * max && open(level, c.above(2)) && level.getBrightness(net.minecraft.world.level.LightLayer.SKY, c) <= 4 && !level.canSeeSky(c)) {
                out.add(c);
            }
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos side = c.relative(dir);
                if (Math.abs(side.getX() - start.getX()) > max || Math.abs(side.getZ() - start.getZ()) > max || !level.isLoaded(side)) {
                    continue;
                }
                // a step up (with room over its head), else level or down a drop of up to 3 blocks
                BlockPos up = side.above();
                if (open(level, c.above(2)) && isFloor(level, up)) {
                    if (seen.add(up.asLong())) {
                        queue.add(up);
                    }
                    continue;
                }
                for (int dy = 0; dy >= -3; dy--) {
                    BlockPos o = side.above(dy);
                    if (isFloor(level, o)) {
                        if (seen.add(o.asLong())) {
                            queue.add(o);
                        }
                        break;
                    }
                    if (!open(level, o)) {
                        break;
                    }
                }
            }
        }
        return out;
    }

    /** A place to stand: open, with open above it, on a sturdy block, out of the fluids. */
    private static boolean isFloor(ServerLevel level, BlockPos q) {
        return open(level, q) && open(level, q.above()) && level.getBlockState(q.below()).isFaceSturdy(level, q.below(), Direction.UP);
    }

    private static BlockPos floorUnder(ServerLevel level, BlockPos from, int depth) {
        BlockPos q = from;
        for (int i = 0; i <= depth; i++) {
            if (isFloor(level, q)) {
                return q;
            }
            if (!open(level, q)) {
                return null;
            }
            q = q.below();
        }
        return null;
    }

    /** For the CI: how many cave floors a player's cave reaches, 12 to 30 blocks off. */
    /** For the CI: how many cave floors 12-40 blocks around a place (as for a player standing there). */
    public static int caveFloorsCountAt(ServerLevel level, BlockPos at) {
        BlockPos start = floorUnder(level, at, 4);
        return start == null ? 0 : floorsFrom(level, start, 12, 40).size();
    }

    public static int caveFloorsCount(ServerLevel level, ServerPlayer p) {
        return caveFloors(level, p, 12, 40).size();
    }

    private static boolean open(ServerLevel level, BlockPos q) {
        return level.getBlockState(q).getCollisionShape(level, q).isEmpty() && level.getFluidState(q).isEmpty();
    }

    /** v2.24.0 - the cave beasts no player is within 64 blocks of are gone. */
    private static void caveCleanup(ServerLevel level) {
        for (ServerPlayer p : level.players()) {
            for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(160), e -> e.getPersistentData().getBoolean(CAVE_TAG))) {
                boolean near = false;
                for (ServerPlayer o : level.players()) {
                    if (o.distanceToSqr(e) < 72 * 72) {
                        near = true;
                        break;
                    }
                }
                if (!near) {
                    e.discard();
                }
            }
        }
    }

    static final String NIGHT_TAG = "behemothmoon_regolith_night";

    /** v2.23.0 - by day, the night's Stalkers and Ravagers out of everyone's sight are gone (they came for the night). */
    private static void dawn(ServerLevel level) {
        if (night(level)) {
            return;
        }
        for (ServerPlayer p : level.players()) {
            for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(160), e -> e.getPersistentData().getBoolean(NIGHT_TAG))) {
                boolean seen = false;
                for (ServerPlayer o : level.players()) {
                    if (o.distanceToSqr(e) < 32 * 32) {
                        seen = true;
                        break;
                    }
                }
                if (!seen) {
                    e.discard();
                }
            }
        }
    }

    private static net.minecraft.world.entity.Mob mob(ServerLevel level, EntityType<?> type, BlockPos at, RandomSource r) {
        var e = type.create(level);
        if (!(e instanceof net.minecraft.world.entity.Mob mob)) {
            if (e != null) {
                e.discard();
            }
            return null;
        }
        mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360.0F, 0.0F);
        if (!level.noCollision(mob)) {
            mob.discard();
            return null;
        }
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null, null);
        level.addFreshEntity(mob);
        return mob;
    }
}
