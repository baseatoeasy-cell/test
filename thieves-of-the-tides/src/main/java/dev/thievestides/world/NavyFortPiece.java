package dev.thievestides.world;

import dev.thievestides.ThievesTides;
import dev.thievestides.block.PirateCannonBlock;
import dev.thievestides.block.PirateCannonBlockEntity;
import dev.thievestides.fort.FortBuilder;
import dev.thievestides.fort.FortPlans;
import dev.thievestides.fort.Forts;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.List;

/**
 * A Navy fort as generated: level 1 of the fort plans (the outpost), turned so that its guns face the sea. It grows from
 * there when a player takes charge of it (see {@link Forts}).
 */
public class NavyFortPiece extends StructurePiece {
    private static final int R = 13;
    private final BlockPos base;
    private final int rot;
    private final int plans;

    public NavyFortPiece(BlockPos base, int rot) {
        super(ThievesTides.FORT_PIECE.get(), 0, new BoundingBox(base.getX() - R, base.getY() - 24, base.getZ() - R,
                base.getX() + R, base.getY() + 18, base.getZ() + R));
        this.base = base;
        this.rot = rot & 3;
        this.plans = FortPlans.VERSION;
    }

    public NavyFortPiece(CompoundTag tag) {
        super(ThievesTides.FORT_PIECE.get(), tag);
        this.base = new BlockPos(tag.getInt("BX"), tag.getInt("BY"), tag.getInt("BZ"));
        // pieces planned before the fort plans (no turn saved): built with the plan, unturned
        this.rot = tag.contains("Rot") ? tag.getInt("Rot") : 0;
        // pieces planned with the first fort plans finish with them (one fort, one plan)
        this.plans = tag.contains("Plans") ? tag.getInt("Plans") : 1;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("BX", base.getX());
        tag.putInt("BY", base.getY());
        tag.putInt("BZ", base.getZ());
        tag.putInt("Rot", rot);
        tag.putInt("Plans", plans);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource random,
                            BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        if (rot < 0) return;
        Rotation r = Rotation.values()[rot];
        FortPlans.Plan plan = FortPlans.get(plans, 1);
        java.util.Map<Long, BlockState> mine = FortPlans.full(plans, 1);
        // land cleared over the footprint, foundations down to solid ground
        for (long[] c : plan.footprint) {
            for (int y = plan.top + 2; y >= 1; y--) {
                if (mine.containsKey(BlockPos.asLong((int) c[0], y, (int) c[1]))) continue;
                BlockPos w = FortPlans.world(base, r, new BlockPos((int) c[0], y, (int) c[1]));
                if (!box.isInside(w)) continue;
                BlockState s = level.getBlockState(w);
                if (FortPlans.natural(s) || s.liquid()) level.setBlock(w, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            for (int y = -1; y >= -24; y--) {
                BlockPos w = FortPlans.world(base, r, new BlockPos((int) c[0], y, (int) c[1]));
                if (!box.isInside(w) || !FortPlans.hollow(level.getBlockState(w))) break;
                level.setBlock(w, FortPlans.foundation(w), Block.UPDATE_CLIENTS);
            }
        }
        for (FortPlans.Entry e : plan.blocks) {
            BlockPos w = FortPlans.world(base, r, e.pos());
            if (!box.isInside(w)) continue;
            level.setBlock(w, e.state().rotate(r), Block.UPDATE_CLIENTS);
            if (e.state().is(ThievesTides.CANNON.get()) && e.state().getValue(PirateCannonBlock.PART) == BedPart.HEAD
                    && level.getBlockEntity(w) instanceof PirateCannonBlockEntity cannon) {
                cannon.setCrew(PirateCannonBlockEntity.Crew.NAVY);
            }
            if (e.state().is(Blocks.CHEST) && level.getBlockEntity(w) instanceof RandomizableContainerBlockEntity chest) {
                chest.setLootTable(ThievesTides.id("chests/navy_fort"), random.nextLong());
            }
        }
        for (FortPlans.Marker m : plan.markers) {
            BlockPos w = FortPlans.world(base, r, m.pos());
            if (!box.isInside(w)) continue;
            if (m.kind().startsWith("banner")) FortPlans.banner(level, w, m, r, false, Block.UPDATE_CLIENTS);
        }
        // the people: the officer at his post, three sailors
        FortPlans.Marker post = plan.marker("officer");
        if (post != null) spawn(level, box, ThievesTides.NAVY_OFFICER.get(), FortPlans.world(base, r, post.pos()), 4, true);
        List<FortPlans.Marker> guards = plan.all("guard");
        EntityType<?>[] crew = {ThievesTides.MARINE.get(), ThievesTides.NAVY_SWORDSMAN.get(), ThievesTides.MARINE.get()};
        for (int i = 0; i < crew.length && !guards.isEmpty(); i++) {
            @SuppressWarnings("unchecked")
            EntityType<? extends PathfinderMob> t = (EntityType<? extends PathfinderMob>) crew[i];
            spawn(level, box, t, FortPlans.world(base, r, guards.get(i % guards.size()).pos()), plan.radius(), false);
        }
    }

    private void spawn(WorldGenLevel level, BoundingBox box, EntityType<? extends PathfinderMob> type, BlockPos pos, int radius, boolean officer) {
        if (!box.isInside(pos)) return;
        Mob mob = type.create(level.getLevel());
        if (mob == null) return;
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null, null);
        mob.setPersistenceRequired();
        if (mob instanceof PathfinderMob pm) pm.restrictTo(officer ? pos : base.above(), radius);
        if (officer) {
            mob.getPersistentData().putLong(Forts.FORT_KEY, base.asLong());
            mob.getPersistentData().putInt(Forts.ROT_KEY, rot);
            mob.getPersistentData().putInt(Forts.PLANS_KEY, plans);
        } else {
            mob.addTag(Forts.GUARD_TAG);
        }
        level.addFreshEntityWithPassengers(mob);
    }
}
