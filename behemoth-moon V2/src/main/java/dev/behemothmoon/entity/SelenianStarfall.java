package dev.behemothmoon.entity;

import dev.behemothmoon.world.EmissaryEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * The great turquoise meteorite that carries the Selenian Emissary and two Crescent explorers down from Behemoon.
 * It streaks down the sky for a few seconds with a trail of turquoise fire, then strikes the ground: a crater, a
 * boulder of selenite, and the three visitors walk out of the light (see EmissaryEvents.impact). It hurts nothing.
 */
public class SelenianStarfall extends Entity {

    private static final EntityDataAccessor<Float> SPIN = SynchedEntityData.defineId(SelenianStarfall.class, EntityDataSerializers.FLOAT);
    private static final DustParticleOptions TURQUOISE = new DustParticleOptions(new Vector3f(0.20F, 0.92F, 0.84F), 3.0F);
    private static final DustParticleOptions PALE = new DustParticleOptions(new Vector3f(0.85F, 1.0F, 0.98F), 2.0F);
    /** Ticks from the top of the sky to the ground. */
    public static final int FALL_TICKS = 110;

    private Vec3 start = Vec3.ZERO;
    private Vec3 target = Vec3.ZERO;
    private int age;
    @Nullable
    private UUID owner;

    public SelenianStarfall(EntityType<? extends SelenianStarfall> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** A starfall from far up in the sky down onto this crater centre, for this player. */
    public static SelenianStarfall create(ServerLevel level, BlockPos crater, UUID owner) {
        SelenianStarfall fall = new SelenianStarfall(dev.behemothmoon.registry.ModEntities.SELENIAN_STARFALL.get(), level);
        double angle = level.random.nextDouble() * Math.PI * 2.0;
        fall.target = Vec3.atBottomCenterOf(crater);
        fall.start = fall.target.add(Math.cos(angle) * 70.0, 0.0, Math.sin(angle) * 70.0);
        fall.start = new Vec3(fall.start.x, Math.min(level.getMaxBuildHeight() + 60.0, fall.target.y + 150.0), fall.start.z);
        fall.owner = owner;
        fall.moveTo(fall.start.x, fall.start.y, fall.start.z, 0.0F, 0.0F);
        return fall;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(SPIN, 0.0F);
    }

    public float spinSpeed() {
        return entityData.get(SPIN);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            trail();
            return;
        }
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        age++;
        double t = Math.min(1.0, age / (double) FALL_TICKS);
        double eased = t * t * (0.6 + 0.4 * t); // it speeds up as it falls
        Vec3 now = start.lerp(target, eased);
        Vec3 before = position();
        setPos(now.x, now.y, now.z);
        setDeltaMovement(now.subtract(before));
        entityData.set(SPIN, (float) (6.0 + 18.0 * t));
        if (age == 1 || age % 30 == 0) {
            server.playSound(null, getX(), getY(), getZ(), net.minecraft.sounds.SoundEvents.FIRECHARGE_USE,
                    net.minecraft.sounds.SoundSource.AMBIENT, 6.0F, 0.4F);
        }
        if (age >= FALL_TICKS) {
            EmissaryEvents.impact(server, BlockPos.containing(target), owner);
            discard();
        }
    }

    /** Client: a long trail of turquoise fire, white sparks and smoke. */
    private void trail() {
        Level level = level();
        Vec3 v = getDeltaMovement();
        for (int i = 0; i < 8; i++) {
            double f = i / 8.0;
            double px = getX() - v.x * f * 2.0 + (random.nextDouble() - 0.5) * 1.6;
            double py = getY() + 1.0 - v.y * f * 2.0 + (random.nextDouble() - 0.5) * 1.6;
            double pz = getZ() - v.z * f * 2.0 + (random.nextDouble() - 0.5) * 1.6;
            level.addParticle(i % 3 == 0 ? PALE : TURQUOISE, px, py, pz, 0, 0, 0);
        }
        for (int i = 0; i < 3; i++) {
            level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX() + (random.nextDouble() - 0.5) * 1.8, getY() + 1.0 + (random.nextDouble() - 0.5) * 1.8,
                    getZ() + (random.nextDouble() - 0.5) * 1.8, -v.x * 0.1, -v.y * 0.1, -v.z * 0.1);
        }
        level.addParticle(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), (random.nextDouble() - 0.5) * 0.2, 0.1, (random.nextDouble() - 0.5) * 0.2);
        if (random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX() - v.x * 3.0, getY() + 1.0 - v.y * 3.0, getZ() - v.z * 3.0, 0, 0.01, 0);
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 512.0 * 512.0;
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
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putDouble("StartX", start.x);
        tag.putDouble("StartY", start.y);
        tag.putDouble("StartZ", start.z);
        tag.put("Target", NbtUtils.writeBlockPos(BlockPos.containing(target)));
        tag.putInt("Age", age);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        start = new Vec3(tag.getDouble("StartX"), tag.getDouble("StartY"), tag.getDouble("StartZ"));
        target = Vec3.atBottomCenterOf(NbtUtils.readBlockPos(tag.getCompound("Target")));
        age = tag.getInt("Age");
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }
}
