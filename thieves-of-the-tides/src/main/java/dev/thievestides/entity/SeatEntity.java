package dev.thievestides.entity;

import dev.thievestides.ThievesTides;
import dev.thievestides.block.SeatBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What one sits on: an invisible mount at the height of a chair's seat (chairs, stools, benches). It goes away as soon
 * as nobody sits on it, or when its seat is broken.
 */
public class SeatEntity extends Entity {
    private int empty;

    public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Sits this creature on the seat block at pos (false: no seat there, or someone is already on it). */
    public static boolean sit(LivingEntity who, BlockPos pos) {
        Level level = who.level();
        BlockState st = level.getBlockState(pos);
        if (!(st.getBlock() instanceof SeatBlock seat) || occupied(level, pos)) return false;
        SeatEntity e = ThievesTides.SEAT.get().create(level);
        if (e == null) return false;
        Direction face = st.getValue(SeatBlock.FACING);
        e.moveTo(pos.getX() + 0.5, pos.getY() + seat.seatHeight(), pos.getZ() + 0.5, face.toYRot(), 0.0F);
        level.addFreshEntity(e);
        if (who.isPassenger()) who.stopRiding();
        return who.startRiding(e, true);
    }

    public static boolean occupied(Level level, BlockPos pos) {
        return !seatsAt(level, pos).isEmpty();
    }

    public static List<SeatEntity> seatsAt(Level level, BlockPos pos) {
        return level.getEntitiesOfClass(SeatEntity.class, new AABB(pos), s -> s.isAlive() && s.isVehicle());
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (!isVehicle()) {
            if (++empty > 2) discard();
            return;
        }
        empty = 0;
        if (!(level().getBlockState(blockPosition()).getBlock() instanceof SeatBlock)) {
            ejectPassengers();
            discard();
            return;
        }
        // a creature on a chair faces the way the chair does (a player looks where he likes)
        for (Entity p : getPassengers()) {
            if (p instanceof Mob mob) {
                mob.setYBodyRot(getYRot());
                if (mob.tickCount % 60 == 0 && mob.getLookControl() != null) mob.setYHeadRot(getYRot() + (mob.getRandom().nextFloat() - 0.5F) * 70.0F);
            }
        }
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        // the hips on the seat: about 0.37 of a body's height above its feet
        move.accept(passenger, getX(), getY() - passenger.getBbHeight() * 0.37, getZ());
    }

    @Override
    public double getPassengersRidingOffset() {
        return 0.0;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty();
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        BlockPos pos = blockPosition();
        BlockState st = level().getBlockState(pos);
        if (st.getBlock() instanceof SeatBlock) {
            Direction face = st.getValue(SeatBlock.FACING);
            for (Direction d : new Direction[]{face, face.getClockWise(), face.getCounterClockWise(), face.getOpposite()}) {
                BlockPos to = pos.relative(d);
                if (free(to)) return new Vec3(to.getX() + 0.5, to.getY() + floorOf(to), to.getZ() + 0.5);
            }
        }
        return new Vec3(getX(), pos.getY() + 1.0, getZ());
    }

    private boolean free(BlockPos p) {
        return level().getBlockState(p).getCollisionShape(level(), p).isEmpty() && level().getBlockState(p.above()).getCollisionShape(level(), p.above()).isEmpty()
                && !level().getBlockState(p.below()).getCollisionShape(level(), p.below()).isEmpty();
    }

    private double floorOf(BlockPos p) {
        return 0.0;
    }

    @Nullable
    public Player rider() {
        return getFirstPassenger() instanceof Player p ? p : null;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return isVehicle();
    }
}
