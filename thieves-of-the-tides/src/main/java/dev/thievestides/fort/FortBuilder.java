package dev.thievestides.fort;

import dev.thievestides.ThievesTides;
import dev.thievestides.block.PirateCannonBlock;
import dev.thievestides.block.PirateCannonBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds a fort level in the world a few hundred blocks per tick (a construction site, not a lag spike): the old fort
 * of earlier versions knocked down, the land cleared over the new footprint, foundations down to solid ground, then
 * what changes from the level before.
 */
public final class FortBuilder {
    private static final int SET = 0, CLEAR_COLUMN = 1, FOUNDATION = 2, DEMOLISH = 3, REPAIR = 4, UNBUILD = 5;
    private static final int SETS_PER_TICK = 350, VISITS_PER_TICK = 6000;

    private record Op(int kind, int x, int y, int z, BlockState state) {}

    /** One piece of work on a fort: a level to build, or repairs. */
    public static final class Job {
        public final int level;
        public final boolean repair;
        private final List<Op> ops = new ArrayList<>();
        private int index;
        /** The fort as it stands before this level: the clearing never cuts into it. */
        private java.util.Map<Long, BlockState> standing = java.util.Map.of();

        Job(int level, boolean repair) {
            this.level = level;
            this.repair = repair;
        }

        public float progress() {
            return ops.isEmpty() ? 1.0F : index / (float) ops.size();
        }

        public boolean done() {
            return index >= ops.size();
        }
    }

    private FortBuilder() {}

    /** The work to raise a fort from level-1 to `level` (level 1 on an old fort: knock the old one down first). */
    public static Job levelJob(int level, boolean legacy) {
        Job job = new Job(level, false);
        FortPlans.Plan plan = FortPlans.get(level);
        job.standing = FortPlans.full(level - 1);
        if (level == 1 && legacy) {
            // the fort of the earlier versions: a 15 x 15 platform with a tower in the middle
            for (int y = 1; y <= 13; y++) {
                for (int x = -8; x <= 8; x++) {
                    for (int z = -8; z <= 8; z++) job.ops.add(new Op(DEMOLISH, x, y, z, null));
                }
            }
        }
        // trees and giant mushrooms over the footprint come down whole
        for (long[] c : plan.footprint) job.ops.add(new Op(CLEAR_COLUMN, (int) c[0], plan.top + 12, (int) c[1], null));
        for (long[] c : plan.footprint) job.ops.add(new Op(FOUNDATION, (int) c[0], 0, (int) c[1], null));
        for (FortPlans.Entry e : plan.blocks) job.ops.add(new Op(SET, e.pos().getX(), e.pos().getY(), e.pos().getZ(), e.state()));
        return job;
    }

    /**
     * A fort built with older plans, rebuilt to the current ones at the same level: every block the old plans put down
     * and the new ones do not want is taken away (only if it is still that block: what players added stays), then the
     * levels 1..level of the new plans go up.
     */
    public static Job rebuildJob(int level, int oldVersion) {
        Job job = new Job(level, false);
        java.util.Map<Long, BlockState> now = FortPlans.full(level);
        java.util.Map<Long, BlockState> old = FortPlans.full(oldVersion, level);
        // from the top down: roofs before the walls they rest on
        List<java.util.Map.Entry<Long, BlockState>> gone = new ArrayList<>();
        for (java.util.Map.Entry<Long, BlockState> e : old.entrySet()) {
            if (now.get(e.getKey()) != e.getValue()) gone.add(e);
        }
        gone.sort((a, b) -> Integer.compare(BlockPos.getY(b.getKey()), BlockPos.getY(a.getKey())));
        for (java.util.Map.Entry<Long, BlockState> e : gone) {
            long p = e.getKey();
            job.ops.add(new Op(UNBUILD, BlockPos.getX(p), BlockPos.getY(p), BlockPos.getZ(p), e.getValue()));
        }
        for (int n = 1; n <= level; n++) {
            FortPlans.Plan plan = FortPlans.get(n);
            for (long[] c : plan.footprint) job.ops.add(new Op(CLEAR_COLUMN, (int) c[0], plan.top + 12, (int) c[1], null));
            for (long[] c : plan.footprint) job.ops.add(new Op(FOUNDATION, (int) c[0], 0, (int) c[1], null));
        }
        for (int n = 1; n <= level; n++) {
            for (FortPlans.Entry e : FortPlans.get(n).blocks) job.ops.add(new Op(SET, e.pos().getX(), e.pos().getY(), e.pos().getZ(), e.state()));
        }
        job.standing = now;
        return job;
    }

    /**
     * Repairs: what the fort stands made of at its level and is missing now (walls, floors, towers, guns...), nothing
     * more (blocks of earlier levels that a later level took away stay away), from the ground up.
     */
    public static Job repairJob(int level) {
        Job job = new Job(level, true);
        List<java.util.Map.Entry<Long, BlockState>> all = new ArrayList<>(FortPlans.full(level).entrySet());
        all.sort((a, b) -> Integer.compare(BlockPos.getY(a.getKey()), BlockPos.getY(b.getKey())));
        for (java.util.Map.Entry<Long, BlockState> e : all) {
            long p = e.getKey();
            job.ops.add(new Op(REPAIR, BlockPos.getX(p), BlockPos.getY(p), BlockPos.getZ(p), e.getValue()));
        }
        return job;
    }

    /** Works on a job for one tick. @return true when it is finished */
    public static boolean tick(ServerLevel level, FortData.Fort f, Job job) {
        Rotation rot = f.rotation();
        int sets = 0, visits = 0;
        while (!job.done() && sets < SETS_PER_TICK && visits < VISITS_PER_TICK) {
            Op op = job.ops.get(job.index++);
            visits++;
            switch (op.kind) {
                case SET -> {
                    BlockPos w = FortPlans.world(f.base, rot, new BlockPos(op.x, op.y, op.z));
                    BlockState now = level.getBlockState(w);
                    if (!now.isAir() && !FortPlans.natural(now) && !now.liquid() && !now.is(Blocks.FIRE)) {
                        BlockState was = job.standing.get(BlockPos.asLong(op.x, op.y, op.z));
                        if ((was == null || !now.is(was.getBlock())) && !now.is(op.state.getBlock())) {
                            // a player's block (a chest, a gun, a wall...) where the new level builds: it falls as
                            // items with what it holds, never lost
                            level.destroyBlock(w, true);
                        }
                    }
                    place(level, w, op.state.rotate(rot), Block.UPDATE_ALL);
                    sets++;
                }
                case REPAIR -> {
                    BlockPos w = FortPlans.world(f.base, rot, new BlockPos(op.x, op.y, op.z));
                    if (FortPlans.hollow(level.getBlockState(w)) || level.getBlockState(w).is(Blocks.FIRE)) {
                        place(level, w, op.state.rotate(rot), Block.UPDATE_ALL);
                        sets++;
                    }
                }
                case UNBUILD -> {
                    BlockPos w = FortPlans.world(f.base, rot, new BlockPos(op.x, op.y, op.z));
                    BlockState s = level.getBlockState(w);
                    if (s.is(op.state.getBlock())) {
                        take(level, w);
                        sets++;
                    }
                }
                case DEMOLISH -> {
                    BlockPos w = f.base.offset(op.x, op.y, op.z);
                    BlockState s = level.getBlockState(w);
                    if (!s.isAir()) {
                        take(level, w);
                        sets++;
                    }
                }
                case CLEAR_COLUMN -> {
                    for (int y = 1; y <= op.y; y++) {
                        if (job.standing.containsKey(BlockPos.asLong(op.x, y, op.z))) continue;
                        BlockPos w = FortPlans.world(f.base, rot, new BlockPos(op.x, y, op.z));
                        visits++;
                        BlockState s = level.getBlockState(w);
                        if (FortPlans.natural(s) || s.liquid()) {
                            level.setBlock(w, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                            sets++;
                        }
                    }
                }
                case FOUNDATION -> {
                    for (int y = -1; y >= -24; y--) {
                        BlockPos w = FortPlans.world(f.base, rot, new BlockPos(op.x, y, op.z));
                        visits++;
                        if (!FortPlans.hollow(level.getBlockState(w))) break;
                        level.setBlock(w, FortPlans.foundation(w), Block.UPDATE_CLIENTS);
                        sets++;
                    }
                }
                default -> {
                }
            }
        }
        if (level.random.nextInt(4) == 0 && !job.done()) {
            BlockPos c = f.center();
            int r = FortPlans.get(Math.max(1, job.level)).radius();
            double x = c.getX() + (level.random.nextDouble() - 0.5) * r * 1.6, z = c.getZ() + (level.random.nextDouble() - 0.5) * r * 1.6;
            level.sendParticles(ParticleTypes.CLOUD, x, c.getY() + 2, z, 4, 0.6, 0.6, 0.6, 0.01);
            if (level.random.nextInt(3) == 0) level.playSound(null, x, c.getY(), z, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 0.8F, 0.8F);
        }
        return job.done();
    }

    /** Puts a plan block: what was there emptied first (no spilled items), fences and walls joined to their neighbours. */
    public static void place(LevelAccessor level, BlockPos w, BlockState st, int flags) {
        BlockState now = level.getBlockState(w);
        if (now == st) return;
        if (now.hasBlockEntity() && !st.isAir()) take(level, w);
        if (st.isAir()) {
            if (now.isAir()) return;
            take(level, w);
            return;
        }
        if (st.getBlock() instanceof CrossCollisionBlock || st.getBlock() instanceof WallBlock || st.getBlock() instanceof StairBlock) {
            st = Block.updateFromNeighbourShapes(st, level, w);
        }
        level.setBlock(w, st, flags);
    }

    private static void take(LevelAccessor level, BlockPos w) {
        BlockEntity be = level.getBlockEntity(w);
        if (be != null) {
            Clearable.tryClear(be);
            level.removeBlock(w, false);
        }
        level.setBlock(w, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    /** Every gun of a built fort, manned by the given crew. */
    public static void crews(ServerLevel level, FortData.Fort f, PirateCannonBlockEntity.Crew crew) {
        Rotation rot = f.rotation();
        for (int n = 1; n <= Math.max(1, f.builtLevel); n++) {
            for (FortPlans.Entry e : FortPlans.get(n).blocks) {
                if (!e.state().is(ThievesTides.CANNON.get()) || e.state().getValue(PirateCannonBlock.PART) != BedPart.HEAD) continue;
                BlockPos w = FortPlans.world(f.base, rot, e.pos());
                if (level.getBlockEntity(w) instanceof PirateCannonBlockEntity cannon) cannon.setCrew(crew);
            }
        }
    }

    public static int cannonCount(FortData.Fort f) {
        return FortPlans.get(Math.max(1, f.level)).cannons;
    }

    /** True if this looks like a fort of the earlier versions (officer's lectern and the tower around base). */
    public static boolean looksLikeFort(ServerLevel level, BlockPos base) {
        return level.getBlockState(base.offset(0, 1, -1)).is(Blocks.LECTERN) || level.getBlockState(base.offset(0, 5, 2)).is(Blocks.STONE_BRICKS)
                || level.getBlockState(base.offset(2, 5, 0)).is(Blocks.STONE_BRICKS);
    }
}
