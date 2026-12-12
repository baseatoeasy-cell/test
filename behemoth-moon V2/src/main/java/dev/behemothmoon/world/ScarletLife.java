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
            if (p.isSpectator() || !level.getBiome(p.blockPosition()).is(Behemoon.SCARLET_WASTES)) {
                continue;
            }
            // the surface only: the caves under the wastes will have their own life
            if (p.getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX(), p.getBlockZ()) - 8) {
                continue;
            }
            RandomSource r = level.random;
            int roll = r.nextInt(10);
            if (roll < 6) {
                patrol(level, p, r);
            } else if (roll < 8) {
                cavalier(level, p, r);
            } else {
                vigie(level, p, r);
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

    // ------------------------------------------------------------------ leaving

    private static void cleanup(ServerLevel level) {
        for (String id : ARMY) {
            for (BehemoonCreature c : level.getEntities(type(id), e -> e.isAlive() && e.getPersistentData().getBoolean(TAG))) {
                if (level.getNearestPlayer(c, 128.0) == null && c.getTarget() == null) {
                    c.discard();
                }
            }
        }
    }
}
