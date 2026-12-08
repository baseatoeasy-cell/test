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
            // v2.18.1: the Jade Dragons live in the dens generated with one great jade in four (GiantJadeTreeFeature)
            switch (r.nextInt(3)) {
                case 0 -> plieurs(level, player, r);
                case 1 -> oriflammes(level, player, r);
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

    /** 1 to 3 on the top of a jade canopy, at most 4 around. */
    private static void plieurs(ServerLevel level, ServerPlayer p, RandomSource r) {
        BlockPos c = column(p, r, 20, 48);
        if (!vale(level, c) || level.isNight()) {
            return;
        }
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, c.getX(), c.getZ());
        BlockPos at = new BlockPos(c.getX(), top, c.getZ());
        if (!level.getBlockState(at.below()).is(BlockTags.LEAVES) || around(level, at, "plieur_de_cime", 48) >= 4) {
            return;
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
     * v2.19.0 (Alexandre: none to be seen) - 1 or 2 on the surface where the ground is bare: a beach of pale sand by the
     * water, or rock sticking out of the meadow; at most 3 around.
     */
    private static void sondes(ServerLevel level, ServerPlayer p, RandomSource r) {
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
            if (!(sand || rock) || !level.getFluidState(at).isEmpty() || !level.getBlockState(at).isAir()
                    || around(level, at, "sonde_roche", 40) >= 3) {
                continue;
            }
            int n = 1 + (r.nextInt(3) == 0 ? 1 : 0);
            for (int k = 0; k < n; k++) {
                spawn(level, "sonde_roche", at.getX() + 0.5 + k * 0.9, at.getY(), at.getZ() + 0.5);
            }
            return;
        }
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
