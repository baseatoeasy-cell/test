package dev.behemothmoon.val;

import dev.behemothmoon.creature.BehemoonCreature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * v2.35.0 - the Keeper of Memories (ChatGPT's lot): he reads at his lectern, greets who comes, turns to the page asked for
 * and, for the three moons and the two suns, shows them over his book (ValMemoires.Pupitre keeps the clock of it all).
 * Alone, he gets up now and then for a short walk. What he may tell each player is decided here, never by the client.
 */
public final class GardienMemoires extends BehemoonElder {

    private static final EntityDataAccessor<Boolean> SEATED = SynchedEntityData.defineId(GardienMemoires.class, EntityDataSerializers.BOOLEAN);
    private final ValMemoires.Pupitre desk = new ValMemoires.Pupitre();
    private ValMemoires.Pupitre.Pose shown;
    private BlockPos chair;
    private long strollAt, strollUntil, searchAt;
    private Vec3 stroll;

    public GardienMemoires(EntityType<? extends BehemoonCreature> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SEATED, false);
    }

    public boolean seated() {
        return entityData.get(SEATED);
    }

    /** From his egg he comes with his armchair and his lectern, when there is room for them and none around. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData data, CompoundTag tag) {
        SpawnGroupData d = super.finalizeSpawn(level, difficulty, reason, data, tag);
        BlockPos at = blockPosition();
        if ((reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND) && level.getLevel() instanceof ServerLevel w && Meubles.find(w, at, Meubles.FAUTEUIL, 8) == null) {
            var p = w.getNearestPlayer(this, 12);
            Direction f = p == null ? Direction.SOUTH : Direction.getNearest(p.getX() - getX(), 0, p.getZ() - getZ());
            for (Direction k : new Direction[]{f, f.getClockWise(), f.getCounterClockWise(), f.getOpposite()}) {
                BlockPos desk = at.relative(k);
                if (w.getBlockState(at).canBeReplaced() && w.getBlockState(desk).canBeReplaced() && w.getBlockState(at.above()).isAir() && w.getBlockState(desk.above()).isAir()
                        && w.getBlockState(at.below()).isFaceSturdy(w, at.below(), Direction.UP) && w.getBlockState(desk.below()).isFaceSturdy(w, desk.below(), Direction.UP)) {
                    w.setBlock(at, Meubles.FAUTEUIL.get().defaultBlockState().setValue(Meubles.Bloc.FACING, k), 3);
                    w.setBlock(desk, Meubles.PUPITRE.get().defaultBlockState().setValue(Meubles.Bloc.FACING, k), 3);
                    break;
                }
            }
        }
        return d;
    }

    private boolean ready(BlockPos c) {
        if (c == null || !level().isLoaded(c)) {
            return false;
        }
        BlockState s = level().getBlockState(c);
        return s.is(Meubles.FAUTEUIL.get()) && level().getBlockState(c.relative(s.getValue(Meubles.Bloc.FACING))).is(Meubles.PUPITRE.get());
    }

    private Direction front() {
        return level().getBlockState(chair).getValue(Meubles.Bloc.FACING);
    }

    private void sit(boolean on) {
        if (seated() != on) {
            entityData.set(SEATED, on);
            noPhysics = on;
            setNoGravity(on);
            if (!on && chair != null && ready(chair)) {
                // he gets up beside his chair, not inside it
                Direction side = front().getClockWise();
                for (BlockPos q : new BlockPos[]{chair.relative(side), chair.relative(side.getOpposite()), chair.relative(front().getOpposite())}) {
                    if (level().noCollision(this, getBoundingBox().move(Vec3.atBottomCenterOf(q).subtract(position())))) {
                        teleportTo(q.getX() + 0.5, q.getY(), q.getZ() + 0.5);
                        break;
                    }
                }
            }
        }
    }

    @Override
    protected void updateClip() {
        if (!(level() instanceof ServerLevel world) || !isAlive()) {
            return;
        }
        long now = world.getGameTime();
        guests.keySet().removeIf(id -> !(world.getPlayerByUUID(id) instanceof ServerPlayer p) || !near(p));
        if (!ready(chair) && now >= searchAt) {
            searchAt = now + 60;
            chair = null;
            BlockPos c = Meubles.find(world, home != null ? home : blockPosition(), Meubles.FAUTEUIL, 10);
            if (ready(c)) {
                chair = c;
                home = c;
            }
        }
        boolean place = ready(chair);
        boolean walking = guests.isEmpty() && place && now < strollUntil;
        if (strollAt == 0 || !guests.isEmpty()) {
            strollAt = now + 2400 + random.nextInt(2400);
        }
        if (!walking && guests.isEmpty() && place && now >= strollAt && world.isDay()) {
            strollAt = now + 3600 + random.nextInt(2400);
            strollUntil = now + 500;
            stroll = null;
            walking = true;
        }
        var pose = desk.avancer(now, place && seated(), false);
        if (place && !walking) {
            Direction f = front();
            Vec3 at = Vec3.atBottomCenterOf(chair).add(f.getStepX() * 3 / 16.0, 0, f.getStepZ() * 3 / 16.0);
            if (!seated()) {
                Vec3 beside = Vec3.atBottomCenterOf(chair);
                if (distanceToSqr(beside) > 3.2) {
                    go(beside, 1.7);
                    walk();
                    return;
                }
                getNavigation().stop();
                sit(true);
            }
            setPos(at);
            setDeltaMovement(Vec3.ZERO);
            hold(f.toYRot());
            boolean loops = pose.phase() == ValMemoires.Pupitre.Phase.LIRE;
            if (shown == null || shown.serie() != pose.serie() || !clip().equals(pose.phase().ancien)) {
                shown = pose;
                play(pose.phase().ancien, loops);
            }
            return;
        }
        // on his feet: a turn about the place, or no armchair at all
        sit(false);
        shown = null;
        if (!guests.isEmpty()) {
            getNavigation().stop();
            var p = world.getPlayerByUUID(guests.keySet().iterator().next());
            if (p != null) {
                hold(Mth.approachDegrees(getYRot(), yawTo(p.position()), 10));
            }
        } else if (walking || !place) {
            if ((stroll == null || getNavigation().isDone()) && now % 80 == 0) {
                stroll = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPos(this, 6, 2);
                if (stroll != null && (home == null || stroll.distanceToSqr(Vec3.atCenterOf(home)) < 81)) {
                    getNavigation().moveTo(stroll.x, stroll.y, stroll.z, walkModifier());
                }
            }
        }
        walk();
    }

    private void walk() {
        loop(groundSpeed() > 0.15F ? "marche" : "repos");
    }

    // ------------------------------------------------------------------ the conversation

    @Override
    protected void welcome(ServerPlayer p) {
        if (strollUntil > level().getGameTime()) {
            strollUntil = level().getGameTime(); // he comes back to his book for you
        }
        desk.accueillir(level().getGameTime());
        guests.put(p.getUUID(), "");
        Causerie.memoires(this, p, null);
    }

    @Override
    protected void answer(ServerPlayer p, String choice) {
        if (near(p) && guests.containsKey(p.getUUID())) {
            Causerie.memoires(this, p, choice);
        }
    }

    void illustrate(ValMemoires.Reponse r) {
        desk.illustrer(r, level().getGameTime());
    }

    @Override
    protected void farewell(UUID who) {
        super.farewell(who);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("NoGravity", false);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setNoGravity(false);
    }

    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(1.6, 0.6, 1.6);
    }
}
