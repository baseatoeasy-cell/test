package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.creature.LegionBrain;
import dev.behemothmoon.registry.ModCreatures;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * v2.25.0 - the Scarlet Legion on its lands (Legion/Apparitions.md and .json): on the dry open ground of the Terres
 * ecarlates only (dimension and biome both checked where it appears; never the Scarlet Sea, never the magma, never a
 * fluid), around each player, every 5 s one kind is tried:
 * <ul>
 *   <li>a patrol of 2 to 4 Legionnaires, one in 8 a heavy patrol (a Briseur and 1 or 2 Legionnaires); a quarter of them
 *   with a mage of Ysmera (Graveur des sceaux or Aiguilleur de sang), one in 5 escorting a Tusker of Korvath's convoys;</li>
 *   <li>a Cavalier de bronze on a dry lane at least 3 x 6 blocks with 4 of headroom;</li>
 *   <li>a Vigie des cretes on a ledge that overlooks a passage at least 3 blocks lower, set back from the drop.</li>
 * </ul>
 * Within 64 blocks: at most 2 patrols, 1 Cavalier, 1 Vigie (sheet). The Titan and the Molosse guard sites that will come
 * with Alexandre's structures: until then they come from their eggs only (Alexandre, 12/12). What this places leaves
 * when no player is within 128 blocks.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class ScarletLife {

    public static final String TAG = "ScarletLife";
    static final String[] ARMY = {"legionnaire_de_ligne", "briseur_ecarlate", "cavalier_de_bronze", "vigie_des_cretes", "tusker",
            "graveur_des_sceaux", "aiguilleur_de_sang"};
    /** v2.25.1 - the region's wildlife this places. */
    static final String[] FAUNA = {"fauchecendre", "charognard_ecarlate", "detritivore_volcanique", "prionosuchus_des_greves", "mosasaure_des_gouffres",
            "tarantule_des_failles", "lava_golem", "roussette_des_fumerolles", "gecko_des_lianes"};

    private ScarletLife() {
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || !level.dimension().equals(Behemoon.LEVEL)
                || level.getGameTime() % 100 != 83 || !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        cleanup(level);
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            return;
        }
        for (ServerPlayer p : level.players()) {
            boolean wastes = level.getBiome(p.blockPosition()).is(Behemoon.SCARLET_WASTES);
            boolean sea = level.getBiome(p.blockPosition()).is(Behemoon.SCARLET_SEA);
            if (p.isSpectator() || !wastes && !sea) {
                continue;
            }
            RandomSource r = level.random;
            // v2.25.1 (Alexandre: no wildlife at all, only soldiers) - the caves, the sea and the land live too
            if (RegolithLife.inCave(level, p)) {
                switch (r.nextInt(10)) {
                    case 0, 1, 2 -> tarantula(level, p, r);
                    case 3 -> golem(level, p, r);
                    case 4, 5, 6 -> roussettes(level, p, r);
                    default -> geckos(level, p, r);
                }
                continue;
            }
            // v2.27.0 (Alexandre 13/12: the whole Legion from its eggs only for now, its natural spawns later; the
            // wildlife at rates that feel normal): the wastes' and the sea's wildlife only
            int roll = r.nextInt(10);
            if (sea) {
                if (roll < 6) {
                    prionosuchus(level, p, r);
                } else {
                    mosasaure(level, p, r);
                }
                continue;
            }
            switch (roll) {
                case 0, 1, 2 -> charognards(level, p, r);
                case 3, 4 -> detritivores(level, p, r);
                case 5 -> fauchecendre(level, p, r);
                case 6, 7 -> prionosuchus(level, p, r);
                default -> {
                }
            }
        }
    }

    private static EntityType<BehemoonCreature> type(String id) {
        return ModCreatures.TYPES.get(id).get();
    }

    /** Patrol leaders, Cavaliers or Vigies of the Legion within r blocks. */
    static int count(ServerLevel level, BlockPos at, String what, double r) {
        AABB box = new AABB(at).inflate(r);
        int n = 0;
        for (String id : ARMY) {
            for (BehemoonCreature c : level.getEntities(type(id), box, e -> e.isAlive())) {
                var tag = c.getPersistentData();
                switch (what) {
                    case "patrol" -> n += tag.getBoolean("LegionPatrol") ? 1 : 0;
                    case "cavalier" -> n += id.equals("cavalier_de_bronze") ? 1 : 0;
                    case "vigie" -> n += id.equals("vigie_des_cretes") ? 1 : 0;
                    default -> {
                    }
                }
            }
        }
        return n;
    }

    /** Dry open ground of the wastes at this column: the standing place, or null. */
    public static BlockPos ground(ServerLevel level, int x, int z) {
        BlockPos q = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        if (!level.isLoaded(q) || !level.getBiome(q).is(Behemoon.SCARLET_WASTES) || !LegionBrain.dry(level, q)) {
            return null;
        }
        // v2.28.0 (Alexandre: a Fauchecendre on top of a charred trunk) - the ground itself, never a trunk or a plant
        var under = level.getBlockState(q.below());
        if (under.is(net.minecraft.tags.BlockTags.LOGS) || under.is(net.minecraft.tags.BlockTags.LEAVES) || under.is(net.minecraft.tags.BlockTags.PLANKS)
                || !under.isCollisionShapeFullBlock(level, q.below())) {
            return null;
        }
        return q;
    }

    private static BlockPos around(ServerLevel level, ServerPlayer p, RandomSource r, int min, int max) {
        for (int i = 0; i < 6; i++) {
            double a = r.nextDouble() * Math.PI * 2.0;
            double d = min + r.nextDouble() * (max - min);
            BlockPos q = ground(level, Mth.floor(p.getX() + Math.cos(a) * d), Mth.floor(p.getZ() + Math.sin(a) * d));
            if (q != null && Math.abs(q.getY() - p.getY()) < 24) {
                return q;
            }
        }
        return null;
    }

    static BehemoonCreature spawn(ServerLevel level, String id, BlockPos at, float yaw) {
        BehemoonCreature c = type(id).create(level);
        if (c == null) {
            return null;
        }
        c.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0.0F);
        if (!level.noCollision(c) || level.containsAnyLiquid(c.getBoundingBox())) {
            c.discard();
            return null;
        }
        c.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null, null);
        c.setYRot(yaw);
        c.yBodyRot = yaw;
        c.yHeadRot = yaw;
        c.setPersistenceRequired();
        c.getPersistentData().putBoolean(TAG, true);
        c.home = at;
        level.addFreshEntity(c);
        return c;
    }

    /** A dry place for a follower within 5 blocks of the leader, reachable from it (no step over 1 block). */
    private static BlockPos near(ServerLevel level, BlockPos lead, RandomSource r) {
        for (int i = 0; i < 12; i++) {
            BlockPos q = ground(level, lead.getX() + r.nextInt(9) - 4, lead.getZ() + r.nextInt(9) - 4);
            if (q != null && Math.abs(q.getY() - lead.getY()) <= 2 && !q.equals(lead)) {
                return q;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ patrols

    public static List<BehemoonCreature> patrol(ServerLevel level, ServerPlayer p, RandomSource r) {
        List<BehemoonCreature> out = new ArrayList<>();
        if (count(level, p.blockPosition(), "patrol", 64) >= 2) {
            return out;
        }
        BlockPos at = around(level, p, r, 28, 52);
        if (at == null) {
            return out;
        }
        return patrolAt(level, at, r, -1);
    }

    /** kind: -1 drawn (heavy one in 8, mage one in 4, Tusker one in 5), else bits 1 heavy, 2 mage, 4 Tusker. */
    public static List<BehemoonCreature> patrolAt(ServerLevel level, BlockPos at, RandomSource r, int kind) {
        List<BehemoonCreature> out = new ArrayList<>();
        boolean heavy = kind < 0 ? r.nextInt(8) == 0 : (kind & 1) != 0;
        boolean mage = kind < 0 ? r.nextInt(4) == 0 : (kind & 2) != 0;
        boolean tusker = kind < 0 ? r.nextInt(5) == 0 : (kind & 4) != 0;
        List<String> who = new ArrayList<>();
        if (heavy) {
            who.add("briseur_ecarlate");
            for (int i = 0, n = 1 + r.nextInt(2); i < n; i++) {
                who.add("legionnaire_de_ligne");
            }
        } else {
            for (int i = 0, n = 2 + r.nextInt(3); i < n; i++) {
                who.add("legionnaire_de_ligne");
            }
        }
        if (mage) {
            who.add(r.nextBoolean() ? "graveur_des_sceaux" : "aiguilleur_de_sang");
        }
        if (tusker) {
            who.add("tusker");
        }
        float yaw = r.nextFloat() * 360.0F;
        BehemoonCreature lead = spawn(level, who.get(0), at, yaw);
        if (lead == null) {
            return out;
        }
        lead.getPersistentData().putBoolean("LegionPatrol", true);
        lead.getPersistentData().putUUID("LegionLeader", lead.getUUID());
        out.add(lead);
        for (int i = 1; i < who.size(); i++) {
            BehemoonCreature c = null;
            for (int t = 0; t < 4 && c == null; t++) {
                BlockPos q = near(level, at, r);
                if (q != null) {
                    c = spawn(level, who.get(i), q, yaw);
                }
            }
            if (c != null) {
                c.getPersistentData().putUUID("LegionLeader", lead.getUUID());
                out.add(c);
            }
        }
        // the smallest patrol is two: a lone soldier is no patrol (sheet: cancel the group if the minimum does not fit)
        if (out.size() < 2) {
            out.forEach(BehemoonCreature::discard);
            out.clear();
        }
        return out;
    }

    // ------------------------------------------------------------------ the Cavalier

    public static BehemoonCreature cavalier(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (count(level, p.blockPosition(), "cavalier", 64) >= 1 || r.nextInt(4) != 0) {
            return null;
        }
        for (int i = 0; i < 4; i++) {
            BlockPos at = around(level, p, r, 28, 56);
            if (at == null) {
                continue;
            }
            float yaw = r.nextInt(4) * 90.0F;
            if (lane(level, at, yaw)) {
                return spawn(level, "cavalier_de_bronze", at, yaw);
            }
        }
        return null;
    }

    /** A dry lane 3 blocks wide and 6 long ahead, the ground within 1 block of the start, 4 blocks of headroom. */
    public static boolean lane(ServerLevel level, BlockPos at, float yaw) {
        int fx = Math.round(-Mth.sin(yaw * Mth.DEG_TO_RAD)), fz = Math.round(Mth.cos(yaw * Mth.DEG_TO_RAD));
        for (int k = -1; k < 6; k++) {
            for (int s = -1; s <= 1; s++) {
                int x = at.getX() + fx * k + (fz != 0 ? s : 0), z = at.getZ() + fz * k + (fx != 0 ? s : 0);
                BlockPos q = ground(level, x, z);
                if (q == null || Math.abs(q.getY() - at.getY()) > 1) {
                    return false;
                }
                for (int y = 0; y < 4; y++) {
                    if (!level.getBlockState(q.above(y)).getCollisionShape(level, q.above(y)).isEmpty()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ the Vigie

    public static BehemoonCreature vigie(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (count(level, p.blockPosition(), "vigie", 64) >= 1) {
            return null;
        }
        for (int i = 0; i < 6; i++) {
            BlockPos at = around(level, p, r, 24, 56);
            if (at == null) {
                continue;
            }
            Float look = overlook(level, at, r);
            if (look != null) {
                return spawn(level, "vigie_des_cretes", at, look);
            }
        }
        return null;
    }

    /**
     * A post: the four neighbours at its height (set back from the drop), and a passage at least 3 blocks lower within 12
     * blocks that it sees; the heading toward that passage, or null.
     */
    public static Float overlook(ServerLevel level, BlockPos at, RandomSource r) {
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            BlockPos q = ground(level, at.getX() + d[0], at.getZ() + d[1]);
            if (q == null || Math.abs(q.getY() - at.getY()) > 1) {
                return null;
            }
        }
        net.minecraft.world.phys.Vec3 eye = net.minecraft.world.phys.Vec3.atBottomCenterOf(at).add(0, 2.0, 0);
        for (int i = 0; i < 16; i++) {
            double a = i / 16.0 * Math.PI * 2;
            for (int dist = 6; dist <= 12; dist += 3) {
                BlockPos q = ground(level, Mth.floor(at.getX() + 0.5 + Math.cos(a) * dist), Mth.floor(at.getZ() + 0.5 + Math.sin(a) * dist));
                if (q == null || at.getY() - q.getY() < 3) {
                    continue;
                }
                net.minecraft.world.phys.Vec3 tgt = net.minecraft.world.phys.Vec3.atBottomCenterOf(q).add(0, 1.0, 0);
                if (level.clip(new net.minecraft.world.level.ClipContext(eye, tgt, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE, null)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
                    return (float) (Math.toDegrees(Math.atan2(tgt.z - eye.z, tgt.x - eye.x)) - 90.0);
                }
            }
        }
        return null;
    }


    // ------------------------------------------------------------------ v2.25.1: the wildlife

    static int around(ServerLevel level, BlockPos at, String id, double r) {
        return level.getEntities(type(id), new AABB(at).inflate(r), e -> e.isAlive()).size();
    }

    /**
     * v2.27.0 - the remains on the ground (skeletons, carcasses, bones of the places of death, RemainsSiteFeature, and
     * of the Drake's nest) within radius of c, nearest first; one column in step.
     */
    public static java.util.List<BlockPos> remains(ServerLevel level, BlockPos c, int radius, int step) {
        java.util.List<BlockPos> found = new java.util.ArrayList<>();
        for (int dx = -radius; dx <= radius; dx += step) {
            for (int dz = -radius; dz <= radius; dz += step) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                int x = c.getX() + dx, z = c.getZ() + dz;
                if (!level.hasChunk(x >> 4, z >> 4)) {
                    continue;
                }
                BlockPos q = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
                if (level.getBlockState(q).getBlock() instanceof dev.behemothmoon.block.RemainsBlock) {
                    found.add(q);
                }
            }
        }
        found.sort(java.util.Comparator.comparingDouble(q -> q.distSqr(c)));
        return found;
    }

    /**
     * v2.27.0 (Alexandre 13/12: ten of them in the sky; they must circle over remains and peck at them) - Charognards
     * only over a place of death: 2 or 3 come circling over remains 24 to 64 blocks away (at most 3 by a site, 4 within
     * 128 blocks of the player).
     */
    public static int charognards(ServerLevel level, ServerPlayer p, RandomSource r) {
        int already = around(level, p.blockPosition(), "charognard_ecarlate", 128);
        if (already >= 4 || r.nextInt(2) != 0) {
            return 0;
        }
        for (BlockPos site : remains(level, p.blockPosition(), 64, 2)) {
            if (site.distSqr(p.blockPosition()) < 24 * 24 || around(level, site, "charognard_ecarlate", 24) > 0) {
                continue;
            }
            int n = 0;
            for (int i = 0, k = Math.min(2 + r.nextInt(2), 4 - already); i < k; i++) {
                double a = r.nextDouble() * Math.PI * 2;
                BlockPos q = site.offset((int) Math.round(Math.cos(a) * 9), 14 + r.nextInt(5), (int) Math.round(Math.sin(a) * 9));
                BehemoonCreature c = spawn(level, "charognard_ecarlate", q, r.nextFloat() * 360.0F);
                if (c != null) {
                    c.home = site;
                    n++;
                }
            }
            return n;
        }
        return 0;
    }

    /** Detritivores: 1 or 2 by the volcanic sites (scarlet magma or a vent within 6 blocks), at most 4 within 48. */
    public static int detritivores(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (around(level, p.blockPosition(), "detritivore_volcanique", 48) >= 4) {
            return 0;
        }
        for (int i = 0; i < 6; i++) {
            BlockPos at = around(level, p, r, 20, 44);
            if (at == null) {
                continue;
            }
            boolean volcanic = false;
            for (BlockPos q : BlockPos.betweenClosed(at.offset(-6, -3, -6), at.offset(6, 2, 6))) {
                if (level.getBlockState(q).is(dev.behemothmoon.registry.BehemoonBlocks.SCARLET_MAGMA.get()) || level.getFluidState(q).is(net.minecraft.tags.FluidTags.LAVA)) {
                    volcanic = true;
                    break;
                }
            }
            if (!volcanic && r.nextInt(3) != 0) {
                continue;
            }
            int n = 0;
            for (int k = 0, m = 1 + r.nextInt(2); k < m; k++) {
                BlockPos q = k == 0 ? at : near(level, at, r);
                if (q != null && spawn(level, "detritivore_volcanique", q, r.nextFloat() * 360.0F) != null) {
                    n++;
                }
            }
            return n;
        }
        return 0;
    }

    /** The Fauchecendre: rare, alone, on high isolated ground (a plateau above its surroundings); 1 within 96. */
    public static BehemoonCreature fauchecendre(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (around(level, p.blockPosition(), "fauchecendre", 96) >= 1 || r.nextInt(3) != 0) {
            return null;
        }
        for (int i = 0; i < 8; i++) {
            BlockPos at = around(level, p, r, 32, 60);
            if (at == null) {
                continue;
            }
            int lower = 0;
            for (int a = 0; a < 8; a++) {
                double ang = a * Math.PI / 4;
                BlockPos q = ground(level, Mth.floor(at.getX() + Math.cos(ang) * 10), Mth.floor(at.getZ() + Math.sin(ang) * 10));
                if (q == null || q.getY() <= at.getY() - 2) {
                    lower++;
                }
            }
            if (lower >= 3 || i == 7) {
                return spawn(level, "fauchecendre", at, r.nextFloat() * 360.0F);
            }
        }
        return null;
    }

    /**
     * Prionosuchus: on a dry bank by the scarlet water, 1 or 2, at most 3 within 64. v2.27.0 (Alexandre: never seen) -
     * the bank is found by walking rays out from the player until the land meets the Scarlet Sea's water.
     */
    public static int prionosuchus(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (around(level, p.blockPosition(), "prionosuchus_des_greves", 64) >= 3) {
            return 0;
        }
        double a0 = r.nextDouble() * Math.PI * 2;
        for (int ray = 0; ray < 8; ray++) {
            double a = a0 + ray * Math.PI / 4;
            BlockPos last = null;
            boolean lastWet = false;
            for (int d = 12; d <= 72; d += 2) {
                int x = Mth.floor(p.getX() + Math.cos(a) * d), z = Mth.floor(p.getZ() + Math.sin(a) * d);
                if (!level.hasChunk(x >> 4, z >> 4)) {
                    break;
                }
                BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, z);
                boolean wet = level.getFluidState(top).is(net.minecraft.tags.FluidTags.WATER) && level.getBiome(top).is(Behemoon.SCARLET_SEA);
                BlockPos dry = wet ? null : top.above();
                if (last != null && wet != lastWet && d >= 22) {
                    // the shore: the dry side of the step, a block or two up from the water at most
                    BlockPos bank = wet ? last : dry;
                    BlockPos water = wet ? top : null;
                    int waterY = water != null ? water.getY() : level.getHeight(Heightmap.Types.MOTION_BLOCKING, last.getX(), last.getZ()) - 1;
                    if (bank != null && LegionBrain.dry(level, bank) && bank.getY() - waterY <= 3 && !level.getBlockState(bank.below()).liquid()) {
                        int n = 0;
                        for (int k = 0, m = 1 + r.nextInt(2); k < m; k++) {
                            BlockPos s = k == 0 ? bank : bank.offset(r.nextInt(3) - 1, 0, r.nextInt(3) - 1);
                            if (LegionBrain.dry(level, s) && spawn(level, "prionosuchus_des_greves", s, (float) Math.toDegrees(a) + (wet ? -90.0F : 90.0F)) != null) {
                                n++;
                            }
                        }
                        if (n > 0) {
                            return n;
                        }
                    }
                }
                last = wet ? top : dry;
                lastWet = wet;
            }
        }
        return 0;
    }

    /** The Mosasaure: in open deep water of the Scarlet Sea (8 blocks at least), wholly under water; 1 within 96. */
    public static BehemoonCreature mosasaure(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (around(level, p.blockPosition(), "mosasaure_des_gouffres", 96) >= 1) {
            return null;
        }
        for (int i = 0; i < 16; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            double d = 28 + r.nextDouble() * 34;
            int x = Mth.floor(p.getX() + Math.cos(a) * d), z = Mth.floor(p.getZ() + Math.sin(a) * d);
            BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, z);
            if (!level.isLoaded(top) || !level.getFluidState(top).is(net.minecraft.tags.FluidTags.WATER) || !level.getBiome(top).is(Behemoon.SCARLET_SEA)) {
                continue;
            }
            int depth = 0;
            while (depth < 40 && level.getFluidState(top.below(depth)).is(net.minecraft.tags.FluidTags.WATER)) {
                depth++;
            }
            if (depth < 8) {
                continue;
            }
            BlockPos at = top.below(depth / 2 + 1);
            if (dev.behemothmoon.camp.Lighthouse.suppressed(level, x + 0.5, at.getY(), z + 0.5)) {
                return null; // v2.29.0: a mist lighthouse keeps four in five away
            }
            BehemoonCreature c = type("mosasaure_des_gouffres").create(level);
            if (c == null) {
                return null;
            }
            c.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360.0F, 0.0F);
            if (!level.isUnobstructed(c) || !level.getFluidState(BlockPos.containing(c.getX(), c.getY() + c.getBbHeight(), c.getZ())).is(net.minecraft.tags.FluidTags.WATER)) {
                c.discard();
                continue;
            }
            c.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null, null);
            c.setPersistenceRequired();
            c.getPersistentData().putBoolean(TAG, true);
            level.addFreshEntity(c);
            return c;
        }
        return null;
    }

    /** Cave floors of the player's own cave 10 to 32 blocks away, under the scarlet lands. */
    private static java.util.List<BlockPos> floors(ServerLevel level, ServerPlayer p) {
        java.util.List<BlockPos> f = new java.util.ArrayList<>(RegolithLife.caveFloors(level, p, 10, 32));
        f.removeIf(q -> !level.getBiome(q).is(Behemoon.SCARLET_WASTES) && !level.getBiome(q).is(Behemoon.SCARLET_SEA));
        return f;
    }

    private static BehemoonCreature caveSpawn(ServerLevel level, String id, BlockPos at, RandomSource r) {
        BehemoonCreature c = type(id).create(level);
        if (c == null) {
            return null;
        }
        c.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360.0F, 0.0F);
        if (!level.noCollision(c) || level.containsAnyLiquid(c.getBoundingBox())) {
            c.discard();
            return null;
        }
        c.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null, null);
        c.setPersistenceRequired();
        c.getPersistentData().putBoolean(TAG, true);
        c.home = at;
        level.addFreshEntity(c);
        return c;
    }

    /** The Tarantula: on the dry floor of the caves (no water within 6), alone; at most 2 within 48. */
    public static BehemoonCreature tarantula(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (around(level, p.blockPosition(), "tarantule_des_failles", 48) >= 2) {
            return null;
        }
        var f = floors(level, p);
        for (int i = 0; i < 12 && !f.isEmpty(); i++) {
            BlockPos at = f.get(r.nextInt(f.size()));
            boolean wet = false;
            for (BlockPos q : BlockPos.betweenClosed(at.offset(-6, -2, -6), at.offset(6, 2, 6))) {
                if (level.getFluidState(q).is(net.minecraft.tags.FluidTags.WATER)) {
                    wet = true;
                    break;
                }
            }
            BehemoonCreature c = wet ? null : caveSpawn(level, "tarantule_des_failles", at, r);
            if (c != null) {
                return c;
            }
        }
        return null;
    }

    /** The Lava Golem: asleep in a recess of rock (walls on two sides at least) near a lava lake (12 blocks); 1 within 64. */
    public static BehemoonCreature golem(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (around(level, p.blockPosition(), "lava_golem", 64) >= 1) {
            return null;
        }
        var f = floors(level, p);
        for (int i = 0; i < 24 && !f.isEmpty(); i++) {
            BlockPos at = f.get(r.nextInt(f.size()));
            boolean lava = false;
            for (BlockPos q : BlockPos.betweenClosed(at.offset(-12, -4, -12), at.offset(12, 3, 12))) {
                if (level.getFluidState(q).is(net.minecraft.tags.FluidTags.LAVA)) {
                    lava = true;
                    break;
                }
            }
            int walls = 0;
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                if (!level.getBlockState(at.relative(d, 2).above()).getCollisionShape(level, at.relative(d, 2).above()).isEmpty()) {
                    walls++;
                }
            }
            if (!lava && i < 16 || walls < 2 && i < 20) {
                continue;
            }
            BehemoonCreature c = caveSpawn(level, "lava_golem", at, r);
            if (c != null) {
                c.setState(4, true);
                return c;
            }
        }
        return null;
    }

    /** A colony of 3 to 5 Roussettes under a vault of the cave (each its own roost); at most 8 within 48. */
    public static int roussettes(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (around(level, p.blockPosition(), "roussette_des_fumerolles", 48) >= 8) {
            return 0;
        }
        var f = floors(level, p);
        for (int i = 0; i < 12 && !f.isEmpty(); i++) {
            BlockPos at = f.get(r.nextInt(f.size()));
            BlockPos vault = null;
            for (int dy = 3; dy < 12; dy++) {
                BlockPos q = at.above(dy);
                if (!level.getBlockState(q).isAir()) {
                    vault = level.getBlockState(q).isFaceSturdy(level, q, net.minecraft.core.Direction.DOWN) ? q : null;
                    break;
                }
            }
            if (vault == null) {
                continue;
            }
            BehemoonCreature lead = null;
            int n = 0;
            for (int k = 0, m = 3 + r.nextInt(3); k < m * 3 && n < m; k++) {
                BlockPos v = k == 0 ? vault : vault.offset(r.nextInt(5) - 2, 0, r.nextInt(5) - 2);
                if (!level.getBlockState(v).isFaceSturdy(level, v, net.minecraft.core.Direction.DOWN) || !level.getBlockState(v.below()).isAir()) {
                    continue;
                }
                BehemoonCreature c = type("roussette_des_fumerolles").create(level);
                if (c == null) {
                    continue;
                }
                c.moveTo(v.getX() + 0.5, v.getY() - 0.40, v.getZ() + 0.5, r.nextFloat() * 360.0F, 0.0F);
                c.setNoGravity(true);
                c.finalizeSpawn(level, level.getCurrentDifficultyAt(v), MobSpawnType.NATURAL, null, null);
                c.setPersistenceRequired();
                c.getPersistentData().putBoolean(TAG, true);
                c.getPersistentData().putUUID("Colony", lead == null ? c.getUUID() : lead.getUUID());
                level.addFreshEntity(c);
                lead = lead == null ? c : lead;
                n++;
            }
            if (n > 0) {
                return n;
            }
        }
        return 0;
    }

    /** Geckos: on a wall by the red vines (some grow there if none do yet); at most 4 within 32. */
    public static int geckos(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (around(level, p.blockPosition(), "gecko_des_lianes", 32) >= 4) {
            return 0;
        }
        var f = floors(level, p);
        var liane = dev.behemothmoon.registry.ScarletFarm.LIANE.get();
        for (int i = 0; i < 12 && !f.isEmpty(); i++) {
            BlockPos at = f.get(r.nextInt(f.size()));
            boolean vines = false;
            for (BlockPos q : BlockPos.betweenClosed(at.offset(-4, 0, -4), at.offset(4, 6, 4))) {
                if (level.getBlockState(q).is(liane)) {
                    vines = true;
                    break;
                }
            }
            if (!vines) {
                // a few red vines from the vault above (the caves dug before they existed)
                for (int k = 0; k < 4; k++) {
                    BlockPos c = at.offset(r.nextInt(5) - 2, 0, r.nextInt(5) - 2);
                    for (int dy = 2; dy < 9; dy++) {
                        BlockPos q = c.above(dy);
                        if (!level.getBlockState(q).isAir()) {
                            if (level.getBlockState(q).isFaceSturdy(level, q, net.minecraft.core.Direction.DOWN)) {
                                int len = 1 + r.nextInt(Math.max(1, dy - 2));
                                for (int y = 1; y <= len && level.getBlockState(q.below(y)).isAir(); y++) {
                                    level.setBlock(q.below(y), liane.defaultBlockState().setValue(dev.behemothmoon.block.MoonVineBlock.TIP, y == len), 2);
                                }
                                vines = true;
                            }
                            break;
                        }
                    }
                }
            }
            int n = 0;
            for (int k = 0, m = 1 + r.nextInt(2); k < m; k++) {
                BlockPos q = k == 0 ? at : at.offset(r.nextInt(3) - 1, 0, r.nextInt(3) - 1);
                if (caveSpawn(level, "gecko_des_lianes", q, r) != null) {
                    n++;
                }
            }
            if (n > 0) {
                return n;
            }
        }
        return 0;
    }

    // ------------------------------------------------------------------ leaving

    private static void cleanup(ServerLevel level) {
        for (String id : java.util.stream.Stream.concat(java.util.Arrays.stream(ARMY), java.util.Arrays.stream(FAUNA)).toList()) {
            for (BehemoonCreature c : level.getEntities(type(id), e -> e.isAlive() && e.getPersistentData().getBoolean(TAG))) {
                if (level.getNearestPlayer(c, 128.0) == null && c.getTarget() == null) {
                    c.discard();
                }
            }
        }
    }
}
