package dev.thievestides.entity;

import dev.thievestides.ThievesTides;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * The Admiral's fire, left where his sword struck (AdmiralFireRenderer draws its flames, glowing):
 * <ul>
 * <li>GROUND: a patch of flames on the ground (the Lava Bite's trail, what the geysers leave): whoever stands in it
 * burns.</li>
 * <li>GEYSER: one of the Flame Tide's geysers, bursting out of the ground (hurled up and set alight), then burning on as
 * a patch.</li>
 * <li>RING: the Inferno Circle's ring of fire, spreading out round him: each one it passes is caught once.</li>
 * </ul>
 * It sets no block alight (his fortress, the ships, the forts stay as they are): what it burns are the living. It does
 * not outlive a reload. Who it spares is the Admiral's choice (AdmiralEntity.isFoeToHit).
 */
public class AdmiralFireEntity extends Entity {
    public static final int GROUND = 0, GEYSER = 1, RING = 2, CIGAR = 3;
    /** The thrown cigar: its flight (ticks) and its fall. */
    public static final int CIGAR_FLIGHT = 5;
    private static final double CIGAR_G = 0.08;
    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(AdmiralFireEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(AdmiralFireEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(AdmiralFireEntity.class, EntityDataSerializers.FLOAT);
    /** A geyser bursts this many ticks after it is made (the burst, then it burns on). */
    public static final int BURST = 3;
    /** The ring: from this radius to SIZE, over its life. */
    public static final float RING_FROM = 1.2F;
    @Nullable private UUID owner;
    private float damage = 6.0F;
    private final Set<UUID> hit = new HashSet<>();

    public AdmiralFireEntity(EntityType<? extends AdmiralFireEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Sets a fire: kind, where, how long (ticks), its size (the radius of a patch or of the ring at its widest), the hurt. */
    public static AdmiralFireEntity set(LivingEntity admiral, int kind, Vec3 at, int life, float size, float damage) {
        AdmiralFireEntity f = new AdmiralFireEntity(ThievesTides.ADMIRAL_FIRE.get(), admiral.level());
        f.owner = admiral.getUUID();
        f.damage = damage;
        f.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        f.entityData.set(KIND, (byte) kind);
        f.entityData.set(LIFE, life);
        f.entityData.set(SIZE, size);
        admiral.level().addFreshEntity(f);
        return f;
    }

    /**
     * The cigar the Admiral throws down when his second phase begins: from his hand to the ground before him in five
     * ticks (the client flies it the same way, from the velocity it is sent with), and it bursts there.
     */
    public static AdmiralFireEntity throwCigar(LivingEntity admiral, Vec3 from, Vec3 land, float damage) {
        AdmiralFireEntity f = new AdmiralFireEntity(ThievesTides.ADMIRAL_FIRE.get(), admiral.level());
        f.owner = admiral.getUUID();
        f.damage = damage;
        f.moveTo(from.x, from.y, from.z, 0.0F, 0.0F);
        f.entityData.set(KIND, (byte) CIGAR);
        f.entityData.set(LIFE, CIGAR_FLIGHT + 2);
        f.entityData.set(SIZE, 0.2F);
        Vec3 g = ground(admiral.level(), land.x, land.y, land.z);
        double ly = g != null ? g.y : land.y;
        f.setDeltaMovement((land.x - from.x) / CIGAR_FLIGHT, (ly - from.y + CIGAR_G * 10.0) / CIGAR_FLIGHT, (land.z - from.z) / CIGAR_FLIGHT);
        admiral.level().addFreshEntity(f);
        return f;
    }

    public int kind() {
        return entityData.get(KIND);
    }

    public int life() {
        return entityData.get(LIFE);
    }

    public float size() {
        return entityData.get(SIZE);
    }

    /** The ring's radius now (with the partial tick). */
    public float ringRadius(float partial) {
        float u = Math.min(1.0F, (tickCount + partial) / Math.max(1.0F, life() * 0.8F));
        u = 1.0F - (1.0F - u) * (1.0F - u);
        return RING_FROM + (size() - RING_FROM) * u;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, (byte) GROUND);
        entityData.define(LIFE, 60);
        entityData.define(SIZE, 0.8F);
    }

    @Override
    public void tick() {
        super.tick();
        int kind = kind();
        if (kind == CIGAR) {
            cigarTick();
            return;
        }
        if (level().isClientSide) {
            clientEffects(kind);
            return;
        }
        if (tickCount > life()) {
            discard();
            return;
        }
        Entity by = owner == null ? null : ((ServerLevel) level()).getEntity(owner);
        AdmiralEntity admiral = by instanceof AdmiralEntity a ? a : null;
        if (kind == GEYSER && tickCount == BURST) {
            playSound(SoundEvents.FIRECHARGE_USE, 1.4F, 0.6F + random.nextFloat() * 0.2F);
            playSound(SoundEvents.BLAZE_SHOOT, 0.9F, 0.5F);
            if (level() instanceof ServerLevel server) {
                for (int i = 0; i < 14; i++) {
                    server.sendParticles(ParticleTypes.FLAME, getX() + (random.nextDouble() - 0.5) * 0.8, getY() + 0.2, getZ() + (random.nextDouble() - 0.5) * 0.8,
                            0, (random.nextDouble() - 0.5) * 0.2, 1.0, (random.nextDouble() - 0.5) * 0.2, 0.35 + random.nextDouble() * 0.35);
                }
                server.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.5, getZ(), 2, 0.3, 0.3, 0.3, 0.0);
                server.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 3.0, getZ(), 4, 0.3, 0.5, 0.3, 0.02);
            }
            burn(admiral, by, new AABB(getX() - 1.4, getY() - 0.5, getZ() - 1.4, getX() + 1.4, getY() + 3.6, getZ() + 1.4), damage, 0.75, 5);
        } else if (kind == RING) {
            float r = ringRadius(0.0F);
            AABB box = new AABB(getX() - r - 1, getY() - 1, getZ() - r - 1, getX() + r + 1, getY() + 2.5, getZ() + r + 1);
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e != by)) {
                double dx = e.getX() - getX(), dz = e.getZ() - getZ(), d = Math.sqrt(dx * dx + dz * dz);
                if (Math.abs(d - r) > 0.8 + e.getBbWidth() * 0.5 || !hit.add(e.getUUID())) continue;
                if (admiral != null ? !admiral.isFoeToHit(e) : e instanceof NavyEntity) continue;
                if (e.hurt(src(by), damage)) {
                    double k = d < 0.01 ? 0 : 1.0 / d;
                    e.knockback(1.3, -dx * k, -dz * k);
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 0.3, 0));
                    e.setSecondsOnFire(4);
                    if (e instanceof ServerPlayer sp && e.isAlive()) dev.thievestides.Grudge.award(sp, "admiral_inferno");
                }
            }
        } else if ((kind == GROUND || tickCount > BURST + 6) && tickCount % 10 == 0) {
            float s = size();
            burn(admiral, by, new AABB(getX() - s, getY() - 0.3, getZ() - s, getX() + s, getY() + 1.4, getZ() + s), Math.min(damage, 4.0F), 0.0, 3);
        }
    }

    private void cigarTick() {
        Vec3 v = getDeltaMovement();
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
        setDeltaMovement(v.x, v.y - CIGAR_G, v.z);
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), 0.0, 0.02, 0.0);
            level().addParticle(ParticleTypes.SMALL_FLAME, getX(), getY(), getZ(), 0.0, 0.0, 0.0);
            return;
        }
        if (tickCount < CIGAR_FLIGHT) return;
        // the burst
        Entity by = owner == null ? null : ((ServerLevel) level()).getEntity(owner);
        AdmiralEntity admiral = by instanceof AdmiralEntity a ? a : null;
        playSound(SoundEvents.GENERIC_EXPLODE, 1.3F, 1.25F);
        playSound(SoundEvents.FIRECHARGE_USE, 1.4F, 0.6F);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.3, getZ(), 2, 0.3, 0.2, 0.3, 0.0);
            server.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.3, getZ(), 50, 0.4, 0.3, 0.4, 0.15);
            server.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.3, getZ(), 10, 0.3, 0.2, 0.3, 0.0);
        }
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(2.5, 1.5, 2.5), e -> e.isAlive() && e != by)) {
            if (admiral != null ? !admiral.isFoeToHit(e) : e instanceof NavyEntity) continue;
            if (e instanceof net.minecraft.world.entity.player.Player p && (p.isCreative() || p.isSpectator())) continue;
            if (e.hurt(src(by), damage)) {
                Vec3 to = e.position().subtract(position());
                double d = Math.max(0.1, Math.sqrt(to.x * to.x + to.z * to.z));
                e.knockback(1.0, -to.x / d, -to.z / d);
                e.setSecondsOnFire(4);
            }
        }
        if (admiral != null) set(admiral, GROUND, position(), 60, 1.0F, 4.0F);
        discard();
    }

    private net.minecraft.world.damagesource.DamageSource src(@Nullable Entity by) {
        return by instanceof LivingEntity le ? damageSources().mobAttack(le) : damageSources().inFire();
    }

    private void burn(@Nullable AdmiralEntity admiral, @Nullable Entity by, AABB box, float amount, double up, int seconds) {
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e != by)) {
            if (admiral != null ? !admiral.isFoeToHit(e) : e instanceof NavyEntity) continue;
            if (e instanceof net.minecraft.world.entity.player.Player p && (p.isCreative() || p.isSpectator())) continue;
            if (e.hurt(src(by), amount)) {
                if (up > 0) e.setDeltaMovement(e.getDeltaMovement().add(0, up, 0));
                e.setSecondsOnFire(seconds);
            }
        }
    }

    /** Smoke, sparks and embers over the flames (the flames themselves are drawn by the renderer). */
    private void clientEffects(int kind) {
        var r = random;
        if (kind == RING) {
            float rad = ringRadius(0.0F);
            for (int i = 0; i < 6; i++) {
                double a = r.nextDouble() * Math.PI * 2;
                level().addParticle(i % 3 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, getX() + Math.cos(a) * rad, getY() + 0.2 + r.nextDouble() * 0.8,
                        getZ() + Math.sin(a) * rad, Math.cos(a) * 0.08, 0.06, Math.sin(a) * 0.08);
            }
            return;
        }
        float s = size();
        if (r.nextFloat() < 0.2F) {
            level().addParticle(ParticleTypes.SMOKE, getX() + (r.nextDouble() - 0.5) * s * 1.6, getY() + 0.8 + r.nextDouble() * 0.5,
                    getZ() + (r.nextDouble() - 0.5) * s * 1.6, 0.0, 0.04, 0.0);
        }
        if (r.nextFloat() < 0.35F) {
            level().addParticle(ParticleTypes.FLAME, getX() + (r.nextDouble() - 0.5) * s * 1.6, getY() + 0.1 + r.nextDouble() * 0.4,
                    getZ() + (r.nextDouble() - 0.5) * s * 1.6, 0.0, 0.03, 0.0);
        }
        if (r.nextFloat() < 0.02F) level().addParticle(ParticleTypes.LAVA, getX(), getY() + 0.2, getZ(), 0.0, 0.0, 0.0);
        if (kind == GEYSER && tickCount >= BURST && tickCount < BURST + 8) {
            for (int i = 0; i < 3; i++) {
                level().addParticle(ParticleTypes.FLAME, getX() + (r.nextDouble() - 0.5) * 0.6, getY() + r.nextDouble() * 3.0,
                        getZ() + (r.nextDouble() - 0.5) * 0.6, 0.0, 0.18, 0.0);
            }
        }
        if (tickCount % 20 == 0 && r.nextInt(3) == 0) {
            level().playLocalSound(getX(), getY(), getZ(), SoundEvents.FIRE_AMBIENT, net.minecraft.sounds.SoundSource.HOSTILE, 0.6F, 0.7F + r.nextFloat() * 0.3F, false);
        }
    }

    /** The ground under a point (the top of the first solid block from a little above it down), or null. */
    @Nullable
    public static Vec3 ground(Level level, double x, double y, double z) {
        BlockPos p = BlockPos.containing(x, y + 2.0, z);
        for (int i = 0; i < 6; i++, p = p.below()) {
            BlockPos below = p.below();
            if (level.getBlockState(p).getCollisionShape(level, p).isEmpty() && !level.getBlockState(below).getCollisionShape(level, below).isEmpty()
                    && level.getFluidState(p).isEmpty()) {
                return new Vec3(x, p.getY(), z);
            }
        }
        return null;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
