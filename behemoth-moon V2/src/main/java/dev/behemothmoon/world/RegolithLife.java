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
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !level.getBiome(player.blockPosition()).is(Behemoon.REGOLITH_SEAS)) {
                continue;
            }
            RandomSource r = level.random;
            thin(level, player);
            // the Behemoth's beasts (sheet 02: the trio at night only on the islands, the burrowers in the caves)
            // v2.22.1: the night's trio and the cave beasts get every other turn (Alexandre: no Stalker seen at night)
            boolean underground = player.getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.getBlockX(), player.getBlockZ()) - 8;
            if ((night(level) || underground) && r.nextBoolean() && level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL) {
                behemoths(level, player, r);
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
        boolean underground = p.getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX(), p.getBlockZ()) - 8;
        if (underground) {
            boolean deep = p.getY() < 0;
            EntityType<?> type = deep ? dev.behemothmoon.registry.ModEntities.BEHEMOTH_DEEP_BURROWER.get() : dev.behemothmoon.registry.ModEntities.BEHEMOTH_BURROWER.get();
            if (aroundType(level, p.blockPosition(), type, 64) >= (deep ? 1 : 3)) {
                return;
            }
            for (int t = 0; t < 96; t++) {
                BlockPos c = column(p, r, 10, 32).atY(p.getBlockY() + r.nextInt(17) - 8);
                if (!seas(level, c) || !level.getBlockState(c).isAir()) {
                    continue;
                }
                BlockPos q = c;
                for (int d = 0; d < 10 && level.getBlockState(q.below()).getCollisionShape(level, q.below()).isEmpty(); d++) {
                    q = q.below();
                }
                if (level.getBrightness(net.minecraft.world.level.LightLayer.SKY, q) > 0 || !level.getBlockState(q.below()).isFaceSturdy(level, q.below(), Direction.UP)
                        || !level.getFluidState(q).isEmpty()) {
                    continue;
                }
                mob(level, type, q, r);
                return;
            }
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
