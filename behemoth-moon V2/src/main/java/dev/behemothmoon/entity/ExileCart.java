package dev.behemothmoon.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * The Crescent exiles' wheelbarrow, full of camp gear. It trails behind the explorer, who pulls it by its handles; it
 * stays where it is while he fights, and he comes back for it afterwards. If he dies, it breaks and spills its load.
 */
public class ExileCart extends Entity {

    /** How far behind the explorer it rolls (blocks, centre to centre). */
    public static final double DISTANCE = 1.45;
    /** How close the explorer must be to take the handles again. */
    public static final double ATTACH = 2.6;
    private static final double WHEEL_RADIUS = 4.5 / 16.0;
    /** Held by the handles (tilted up) or resting on its feet. */
    private static final EntityDataAccessor<Boolean> HELD = SynchedEntityData.defineId(ExileCart.class, EntityDataSerializers.BOOLEAN);
    private static final float HELD_TILT = -14.0F * Mth.DEG_TO_RAD;

    @Nullable
    private UUID leaderId;
    private int lonely;
    private float wheel;
    private float wheelO;
    private float tilt = HELD_TILT;
    private float tiltO = HELD_TILT;
    private double lastX = Double.NaN;
    private double lastZ;

    public ExileCart(EntityType<? extends ExileCart> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public void setLeader(UUID leader) {
        this.leaderId = leader;
    }

    /** Where the handles end, in front of the cart: the explorer takes them there. */
    public Vec3 handlePoint() {
        return position().add(Vec3.directionFromRotation(0.0F, getYRot()).scale(DISTANCE));
    }

    /** The tub's tilt (radians): handles up while held, down on its feet when let go. */
    public float tilt(float partialTick) {
        return Mth.lerp(partialTick, tiltO, tilt);
    }

    /** The wheel's angle (radians) at this partial tick. */
    public float wheelAngle(float partialTick) {
        return Mth.lerp(partialTick, wheelO, wheel);
    }

    @Override
    public void tick() {
        double ox = getX();
        double oz = getZ();
        super.tick();
        if (level().isClientSide()) {
            wheelO = wheel;
            tiltO = tilt;
            tilt = Mth.approach(tilt, entityData.get(HELD) ? HELD_TILT : 0.0F, 2.0F * Mth.DEG_TO_RAD);
            if (!Double.isNaN(lastX)) {
                double moved = Math.sqrt((getX() - lastX) * (getX() - lastX) + (getZ() - lastZ) * (getZ() - lastZ));
                wheel -= (float) (Math.min(moved, 1.0) / WHEEL_RADIUS);
            }
            lastX = getX();
            lastZ = getZ();
            return;
        }
        Entity found = leaderId != null && level() instanceof ServerLevel server ? server.getEntity(leaderId) : null;
        CrescentExile leader = found instanceof CrescentExile exile && exile.isAlive() ? exile : null;
        if (leader == null) {
            if (++lonely > 200) {
                discard(); // the explorer went to another world (or the chunk he is in is not loaded)
            }
            entityData.set(HELD, false);
            settle();
            return;
        }
        lonely = 0;
        boolean attached = leader.getTarget() == null && leader.distanceToSqr(this) < (DISTANCE + ATTACH) * (DISTANCE + ATTACH);
        leader.setPulling(attached);
        entityData.set(HELD, attached);
        if (!attached) {
            settle();
            return;
        }
        // roll behind him, turned the way he walks
        float yaw = Mth.approachDegrees(getYRot(), leader.yBodyRot, 12.0F);
        Vec3 back = Vec3.directionFromRotation(0.0F, yaw).scale(-DISTANCE);
        double tx = leader.getX() + back.x;
        double tz = leader.getZ() + back.z;
        double ty = groundAt(tx, leader.getY(), tz);
        setYRot(yaw);
        setPos(Mth.lerp(0.6, ox, tx), Mth.lerp(0.5, getY(), ty), Mth.lerp(0.6, oz, tz));
    }

    /** Falls down to the ground under it, if there is nothing beneath. */
    private void settle() {
        double ground = groundAt(getX(), getY() + 0.5, getZ());
        if (ground < getY()) {
            setPos(getX(), Math.max(ground, getY() - 0.4), getZ());
        }
    }

    /** The top of the ground under (x, z), searching from a little above y. */
    private double groundAt(double x, double y, double z) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(x, y + 1.0, z).mutable();
        for (int i = 0; i < 6; i++) {
            if (!level().getBlockState(pos.below()).getCollisionShape(level(), pos.below()).isEmpty()) {
                double top = level().getBlockState(pos.below()).getCollisionShape(level(), pos.below()).max(net.minecraft.core.Direction.Axis.Y);
                return pos.getY() - 1 + top;
            }
            pos.move(0, -1, 0);
        }
        return y;
    }

    /** The explorer fell: the cart breaks and its load spills on the ground. */
    public void breakApart() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DARK_OAK_PLANKS.defaultBlockState()),
                getX(), getY() + 0.5, getZ(), 40, 0.5, 0.3, 0.5, 0.1);
        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.NEUTRAL, 0.8F, 1.2F);
        ItemStack[] load = {
                new ItemStack(Items.LEATHER, 2 + random.nextInt(3)), new ItemStack(Items.STRING, 2 + random.nextInt(4)),
                new ItemStack(Items.PURPLE_WOOL, 1 + random.nextInt(3)), new ItemStack(Items.LANTERN),
                new ItemStack(Items.COOKED_MUTTON, 2 + random.nextInt(3)), new ItemStack(Items.AMETHYST_SHARD, 2 + random.nextInt(5)),
                new ItemStack(Items.MAP), new ItemStack(Items.STICK, 2 + random.nextInt(4))};
        for (ItemStack stack : load) {
            spawnAtLocation(stack, 0.5F);
        }
        discard();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160.0 * 160.0;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(HELD, true);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (leaderId != null) {
            tag.putUUID("Leader", leaderId);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        leaderId = tag.hasUUID("Leader") ? tag.getUUID("Leader") : null;
    }
}
