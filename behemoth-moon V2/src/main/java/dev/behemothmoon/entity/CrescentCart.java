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
 * The Crescent travellers' wheelbarrow, full of camp gear. It trails behind the explorer, who pulls it by its handles; it
 * stays where it is while he fights, and he comes back for it afterwards. If he dies, it breaks and spills its load.
 */
public class CrescentCart extends Entity {

    /** How far behind the explorer it rolls (blocks, centre to centre). */
    public static final double DISTANCE = 1.45;
    /** How close to the end of the handles the explorer must stand to take them again. */
    public static final double GRAB = 0.9;
    private static final double WHEEL_RADIUS = 4.5 / 16.0;
    /** Held by the handles (tilted up) or resting on its feet. */
    private static final EntityDataAccessor<Boolean> HELD = SynchedEntityData.defineId(CrescentCart.class, EntityDataSerializers.BOOLEAN);
    private static final float HELD_TILT = -14.0F * Mth.DEG_TO_RAD;
    /** The explorer's network id, so the client can draw the cart right behind his hands. */
    private static final EntityDataAccessor<Integer> LEADER_ID = SynchedEntityData.defineId(CrescentCart.class, EntityDataSerializers.INT);

    @Nullable
    private UUID leaderId;
    private int lonely;
    private float wheel;
    private float wheelO;
    /** Client: ticks since he took the handles (the cart blends from where it stands into his hands). */
    private int attachTicks;
    private float tilt = HELD_TILT;
    private float tiltO = HELD_TILT;
    private double lastX = Double.NaN;
    private double lastZ;

    public CrescentCart(EntityType<? extends CrescentCart> type, Level level) {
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
        super.tick();
        if (level().isClientSide()) {
            wheelO = wheel;
            tiltO = tilt;
            if (!entityData.get(HELD)) {
                attachTicks = 0;
            } else {
                // the blend into his hands only runs once he has turned his back to the cart
                CrescentTraveller holder = heldBy();
                boolean turned = holder != null && Math.abs(Mth.wrapDegrees(holder.yBodyRot - getYRot())) < 25.0F;
                if (turned || attachTicks > 0 || tickCount < 5) {
                    attachTicks = Math.min(attachTicks + 1, ATTACH_TICKS);
                }
            }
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
        CrescentTraveller leader = found instanceof CrescentTraveller traveller && traveller.isAlive() ? traveller : null;
        if (leader == null) {
            if (++lonely > 200) {
                discard(); // the explorer went to another world (or the chunk he is in is not loaded)
            }
            entityData.set(HELD, false);
            entityData.set(LEADER_ID, -1);
            settle();
            return;
        }
        lonely = 0;
        entityData.set(LEADER_ID, leader.getId());
        boolean attached = entityData.get(HELD);
        if (attached) {
            // he lets go to fight (or if something carried him away)
            attached = leader.getTarget() == null && leader.distanceToSqr(this) < (DISTANCE + 2.0) * (DISTANCE + 2.0);
        } else if (leader.getTarget() == null) {
            // he takes the handles again only once he stands at them, his back to the cart: no jump into his hands
            Vec3 handles = handlePoint();
            if (Math.abs(leader.getY() - getY()) < 1.5
                    && leader.position().distanceToSqr(handles.x, leader.getY(), handles.z) < GRAB * GRAB) {
                attached = true;
                leader.getNavigation().stop();
                leader.moveTo(handles.x, leader.getY(), handles.z, getYRot(), leader.getXRot());
                leader.setYBodyRot(getYRot());
                leader.setYHeadRot(getYRot());
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.WOOD_STEP, SoundSource.NEUTRAL, 0.8F, 0.8F);
            }
        }
        leader.setPulling(attached);
        entityData.set(HELD, attached);
        if (!attached) {
            settle();
            return;
        }
        // roll behind him, turned the way he faces (the client draws it exactly behind his hands, see heldBy)
        float yaw = leader.yBodyRot;
        Vec3 back = Vec3.directionFromRotation(0.0F, yaw).scale(-DISTANCE);
        setYRot(yaw);
        setPos(leader.getX() + back.x, leader.getY(), leader.getZ() + back.z);
    }

    private static final int ATTACH_TICKS = 10;

    /** Client: 0 when he just took the handles, 1 once the cart follows his hands exactly. */
    public float attachBlend(float partialTick) {
        return entityData.get(HELD) ? Math.min(1.0F, (attachTicks + partialTick) / ATTACH_TICKS) : 0.0F;
    }

    public boolean isHeld() {
        return entityData.get(HELD);
    }

    /** Client: the explorer holding it by the handles, if he does right now. */
    @Nullable
    public CrescentTraveller heldBy() {
        if (!entityData.get(HELD)) {
            return null;
        }
        Entity entity = level().getEntity(entityData.get(LEADER_ID));
        return entity instanceof CrescentTraveller traveller && traveller.isAlive() ? traveller : null;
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
        entityData.define(LEADER_ID, -1);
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
