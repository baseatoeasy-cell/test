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
        e.moveTo(pos.getX() + 0.5 + face.getStepX() * seat.forward(), pos.getY() + seat.seatHeight(), pos.getZ() + 0.5 + face.getStepZ() * seat.forward(),
                face.toYRot(), 0.0F);
        level.addFreshEntity(e);
        if (who.isPassenger()) who.stopRiding();
        return who.startRiding(e, true);
    }

    /**
     * Sits this creature on another mod's chair (MrCrayfish's in the Admiral's base: those of the officers and of the
     * prison's guards), facing yaw, the seat `height` above the block's floor.
     */
    public static boolean sitAt(LivingEntity who, BlockPos pos, float yaw, double height) {
        Level level = who.level();
        if (!isSeat(level.getBlockState(pos)) || occupied(level, pos)) return false;
        SeatEntity e = ThievesTides.SEAT.get().create(level);
        if (e == null) return false;
        e.moveTo(pos.getX() + 0.5, pos.getY() + height, pos.getZ() + 0.5, yaw, 0.0F);
        level.addFreshEntity(e);
        if (who.isPassenger()) who.stopRiding();
        return who.startRiding(e, true);
    }

    /** Ours (SeatBlock), or another mod's chair, bench, stool, sofa or throne. */
    public static boolean isSeat(BlockState st) {
        if (st.getBlock() instanceof SeatBlock) return true;
        String p = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
        return p.contains("chair") || p.contains("bench") || p.contains("stool") || p.contains("sofa") || p.contains("throne")
                || p.endsWith("_stairs") && st.getBlock() != net.minecraft.world.level.block.Blocks.AIR;
    }

    public static boolean occupied(Level level, BlockPos pos) {
        return !seatsAt(level, pos).isEmpty();
    }

    public static List<SeatEntity> seatsAt(Level level, BlockPos pos) {
        return level.getEntitiesOfClass(SeatEntity.class, new AABB(pos), s -> s.isAlive() && s.isVehicle());
    }

    /** The seat block under the sitter (a seat may be a whole block high or more: Copix's throne). */
    private BlockPos seatBlock() {
        return BlockPos.containing(getX(), getY() - 0.25, getZ());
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
        if (!isSeat(level().getBlockState(seatBlock()))) {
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
        // (the Admiral's own seated animations lower him onto his seat from where he stands: his feet on its floor)
        double y = passenger instanceof AdmiralEntity ? Math.floor(getY() - 0.25) : getY() - sink(passenger);
        move.accept(passenger, getX(), y, getZ());
        // a creature sits the way the seat faces (after its own tick, which turns the body towards where it looks)
        if (passenger instanceof Mob mob) {
            mob.setYRot(getYRot());
            mob.setYBodyRot(getYRot());
            mob.yBodyRotO = getYRot();
            float d = net.minecraft.util.Mth.wrapDegrees(mob.getYHeadRot() - getYRot());
            if (Math.abs(d) > 60.0F) mob.setYHeadRot(getYRot() + Math.signum(d) * 60.0F);
        }
    }

    /**
     * How far below the seat the sitter's feet are: his hips are about 0.37 of his height above his feet. Copix is
     * drawn half as big again as a man (scale 1.54): hips 1.155 above his feet, and his thighs (3.5 px thick at that
     * size) rest on the cushion rather than in it.
     */
    public static double sink(Entity passenger) {
        if (passenger instanceof CopixEntity) return 0.75 * 1.54 - 0.27;
        return passenger.getBbHeight() * 0.37;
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
        BlockPos pos = seatBlock();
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
