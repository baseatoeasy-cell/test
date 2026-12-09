package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.registry.BehemoonBlocks;
import dev.behemothmoon.registry.ModCreatures;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;

/**
 * v2.18.0 - the life of the Selenian Vale that the biome's spawn lists cannot place: the Plieurs on the jade canopies,
 * the Oriflammes 6 to 15 blocks above the open meadows, the Sonde-roches in the stone galleries under the Vale, and
 * the Dragon de jade - one adult per territory, at the foot of a giant jade (02-IA-SPAWNS-ET-INTERACTIONS,
 * 05-Reglages-initiaux.json). Every 5 seconds, around each player standing in the Vale, one try; each kind keeps a
 * local ceiling. Territories are cells of 256 blocks: each is decided once (one in three has a dragon) and remembered.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class ValLife {

    private ValLife() {
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || !level.dimension().equals(Behemoon.LEVEL)
                || level.getGameTime() % 100 != 37 || !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !level.getBiome(player.blockPosition()).is(Behemoon.SELENIAN_VALE)) {
                continue;
            }
            RandomSource r = level.random;
            // v2.21.0: under the surface (a cave of the Vale), the cave dwellers; on it, the others
            int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.getBlockX(), player.getBlockZ());
            if (player.getY() < surface - 6) {
                // v2.21.1 (Alexandre: too few, always two by two): both every time, mostly alone
                papillons(level, player, r);
                mousselets(level, player, r);
                continue;
            }
            switch (r.nextInt(5)) {
                case 0, 1 -> plieurs(level, player, r);
                case 2, 3 -> oriflammes(level, player, r);
                default -> sondes(level, player, r);
            }
        }
    }

    private static EntityType<BehemoonCreature> type(String id) {
        return ModCreatures.TYPES.get(id).get();
    }

    private static int around(ServerLevel level, BlockPos at, String id, double r) {
        EntityType<BehemoonCreature> t = type(id);
        return level.getEntities(t, new net.minecraft.world.phys.AABB(at).inflate(r), e -> true).size();
    }

    private static void spawn(ServerLevel level, String id, double x, double y, double z) {
        BehemoonCreature c = type(id).create(level);
        if (c == null) {
            return;
        }
        c.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
        if (!level.noCollision(c)) {
            return;
        }
        c.finalizeSpawn(level, level.getCurrentDifficultyAt(c.blockPosition()), MobSpawnType.NATURAL, null, null);
        level.addFreshEntity(c);
    }

    /** A column 24-48 blocks away from the player, out of sight distance of the spawn itself. */
    private static BlockPos column(ServerPlayer p, RandomSource r, int min, int max) {
        double a = r.nextDouble() * Math.PI * 2.0;
        double d = min + r.nextDouble() * (max - min);
        return BlockPos.containing(p.getX() + Math.cos(a) * d, p.getY(), p.getZ() + Math.sin(a) * d);
    }

    private static boolean vale(ServerLevel level, BlockPos p) {
        return level.isLoaded(p) && level.getBiome(p).is(Behemoon.SELENIAN_VALE);
    }

    /**
     * v2.21.0 (Alexandre: never seen one) - 1 to 3 on the crown of a small tree (its top within 14 blocks of the
     * ground, where they glide from tree to tree), sometimes a great jade; 16 to 40 blocks away; at most 4 around.
     */
    private static void plieurs(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (level.isNight() || around(level, p.blockPosition(), "plieur_de_cime", 48) >= 4) {
            return;
        }
        for (int t = 0; t < 8; t++) {
            BlockPos c = column(p, r, 16, 40);
            if (!vale(level, c)) {
                continue;
            }
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, c.getX(), c.getZ());
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
            BlockPos at = new BlockPos(c.getX(), top, c.getZ());
            boolean small = top - ground <= 14;
            if (!level.getBlockState(at.below()).is(BlockTags.LEAVES) || (!small && r.nextInt(4) != 0)) {
                continue;
            }
            int n = 1 + r.nextInt(3);
            for (int i = 0; i < n * 4 && n > 0; i++) {
                int x = at.getX() + r.nextInt(5) - 2;
                int z = at.getZ() + r.nextInt(5) - 2;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                BlockPos q = new BlockPos(x, y, z);
                if (level.getBlockState(q.below()).is(BlockTags.LEAVES) && level.getBlockState(q).isAir()) {
                    spawn(level, "plieur_de_cime", x + 0.5, y, z + 0.5);
                    n--;
                }
            }
            return;
        }
    }

    /** 2 to 4 above an open meadow (no tree over the ground), at most 8 around. */
    private static void oriflammes(ServerLevel level, ServerPlayer p, RandomSource r) {
        BlockPos c = column(p, r, 24, 56);
        if (!vale(level, c)) {
            return;
        }
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, c.getX(), c.getZ());
        BlockPos g = new BlockPos(c.getX(), ground, c.getZ());
        if (top != ground || !level.getBlockState(g.below()).is(BehemoonBlocks.SELENIAN_GRASS_BLOCK.get())
                || around(level, g, "oriflamme_du_val", 48) >= 8) {
            return;
        }
        int n = 2 + r.nextInt(3);
        for (int i = 0; i < n; i++) {
            double x = g.getX() + 0.5 + (r.nextDouble() - 0.5) * 6.0;
            double z = g.getZ() + 0.5 + (r.nextDouble() - 0.5) * 6.0;
            spawn(level, "oriflamme_du_val", x, ground + 6 + r.nextInt(10), z);
        }
    }

    /**
     * v2.19.0 (Alexandre: none to be seen) - on the surface where the ground is bare. v2.21.0 (Alexandre: too many on the
     * beaches): one at a time, rock outcrops three times more often than the beaches, at most 2 within 64 blocks.
     */
    private static void sondes(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (around(level, p.blockPosition(), "sonde_roche", 64) >= 2) {
            return;
        }
        boolean beach = r.nextInt(4) == 0;
        for (int i = 0; i < 6; i++) {
            BlockPos c = column(p, r, 16, 44);
            if (!vale(level, c)) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
            BlockPos at = new BlockPos(c.getX(), y, c.getZ());
            var below = level.getBlockState(at.below());
            boolean sand = below.is(BehemoonBlocks.PALE_SAND.get()) || below.is(BlockTags.SAND);
            boolean rock = below.is(dev.behemothmoon.registry.ModBlocks.LUNAR_STONE.get()) || below.is(BlockTags.BASE_STONE_OVERWORLD)
                    || below.getSoundType() == net.minecraft.world.level.block.SoundType.STONE;
            if (!(beach ? sand : rock) || !level.getFluidState(at).isEmpty() || !level.getBlockState(at).isAir()) {
                continue;
            }
            spawn(level, "sonde_roche", at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            return;
        }
    }

    // ---------------------------------------------------------------- v2.21.0: the caves of the Vale

    /** A point in the cave around the player: 8 to 28 blocks away, within 12 blocks up or down, under the surface. */
    private static BlockPos cave(ServerPlayer p, RandomSource r) {
        BlockPos c = column(p, r, 8, 28);
        return c.offset(0, r.nextInt(25) - 12, 0);
    }

    private static boolean underground(ServerLevel level, BlockPos p) {
        return vale(level, p) && level.getBrightness(net.minecraft.world.level.LightLayer.SKY, p) == 0;
    }

    /** Papillons des voutes on the hanging vines of a cave: mostly alone (1: 60 %, 2: 30 %, 3: 10 %), at most 10 around (v2.21.1). */
    private static void papillons(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (around(level, p.blockPosition(), "papillon_des_voutes", 40) >= 10) {
            return;
        }
        for (int t = 0; t < 4; t++) {
            BlockPos c = cave(p, r);
            if (!level.isLoaded(c)) {
                continue;
            }
            java.util.List<BlockPos> vines = new java.util.ArrayList<>();
            for (BlockPos q : BlockPos.betweenClosed(c.offset(-5, -5, -5), c.offset(5, 5, 5))) {
                if (level.getBlockState(q).getBlock() instanceof dev.behemothmoon.block.MoonVineBlock && underground(level, q)) {
                    vines.add(q.immutable());
                }
            }
            if (vines.isEmpty()) {
                continue;
            }
            int roll = r.nextInt(10);
            int n = Math.min(vines.size(), roll < 6 ? 1 : roll < 9 ? 2 : 3);
            java.util.Collections.shuffle(vines, new java.util.Random(r.nextLong()));
            int made = 0;
            for (BlockPos v : vines) {
                if (made >= n) {
                    break;
                }
                for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    BlockPos out = v.relative(d);
                    if (level.getBlockState(out).isAir()) {
                        // next to the vine, in the air: it goes to perch by itself
                        spawn(level, "papillon_des_voutes", out.getX() + 0.5, out.getY() + 0.2, out.getZ() + 0.5);
                        made++;
                        break;
                    }
                }
            }
            return;
        }
    }

    /**
     * Mousselets des corniches (alone, one time in five a pair; at most 6 around - v2.21.1) on a mossy terrace of a cave: jade moss (or Selenian grass) underfoot, a fern near,
     * firm ground all around (away from the drops); at most 4 around.
     */
    private static void mousselets(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (around(level, p.blockPosition(), "mousselet_des_corniches", 40) >= 8) {
            return;
        }
        // v2.21.1: look for the cave's floor itself (a random point in the open air of a cave, then down to its floor):
        // the old box around a random point mostly fell in the rock
        for (int t = 0; t < 48; t++) {
            BlockPos c = column(p, r, 6, 28).atY(p.getBlockY() + r.nextInt(21) - 10);
            if (!level.isLoaded(c) || !level.getBlockState(c).isAir()) {
                continue;
            }
            BlockPos q = c;
            for (int d = 0; d < 10 && level.getBlockState(q.below()).getCollisionShape(level, q.below()).isEmpty(); d++) {
                q = q.below();
            }
            if (!terrace(level, q)) {
                continue;
            }
            boolean fern = false;
            for (BlockPos f : BlockPos.betweenClosed(q.offset(-4, -1, -4), q.offset(4, 1, 4))) {
                if (level.getBlockState(f).is(BehemoonBlocks.JADE_FERN.get())) {
                    fern = true;
                    break;
                }
            }
            if (!fern && r.nextInt(3) != 0) {
                continue; // a fern near is their liking, not a must
            }
            int n = r.nextInt(5) == 0 ? 2 : 1;
            for (int k = 0; k < n; k++) {
                BlockPos s = k == 0 ? q : q.offset(r.nextInt(3) - 1, 0, r.nextInt(3) - 1);
                if (terrace(level, s)) {
                    spawn(level, "mousselet_des_corniches", s.getX() + 0.5, s.getY(), s.getZ() + 0.5);
                }
            }
            return;
        }
    }

    /** A place to stand on a cave terrace: moss or grass under it, room for the body, firm ground around (no drop). */
    private static boolean terrace(ServerLevel level, BlockPos q) {
        var under = level.getBlockState(q.below());
        if (!(under.is(dev.behemothmoon.registry.MoonSets.JADE_MOSS.get()) || under.is(BehemoonBlocks.SELENIAN_GRASS_BLOCK.get()))
                || !level.getBlockState(q).getCollisionShape(level, q).isEmpty() || !level.getFluidState(q).isEmpty()
                || !underground(level, q)) {
            return false;
        }
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            BlockPos n = q.relative(d);
            if (level.getBlockState(n.below()).getCollisionShape(level, n.below()).isEmpty()
                    && level.getBlockState(n.below(2)).getCollisionShape(level, n.below(2)).isEmpty()) {
                return false; // a drop right there
            }
        }
        return true;
    }

    /** Old territory records (2.18.0, the dragon is now generated with its den): kept so old saves load. */
    public static final class Territories extends SavedData {
        final Set<Long> decided = new HashSet<>();

        static Territories get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(Territories::load, Territories::new, "behemothmoon_jade_territories");
        }

        static Territories load(CompoundTag tag) {
            Territories t = new Territories();
            for (long l : tag.getLongArray("Decided")) {
                t.decided.add(l);
            }
            return t;
        }

        void add(long cell) {
            if (decided.add(cell)) {
                setDirty();
            }
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.put("Decided", new LongArrayTag(decided.stream().mapToLong(Long::longValue).toArray()));
            return tag;
        }
    }
}
