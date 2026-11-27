package dev.thievestides.entity;

import dev.thievestides.ThievesTides;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * The Lord of the Seas' water blade: a crescent of sea water sent along the ground by a great sweep of Brise-Horizon.
 * It runs straight (0.9 a tick, up to 24 blocks), over small steps, and breaks on a wall; each living thing it passes
 * through is cut once (knocked back, slowed). Drawn by WaterBladeRenderer (a glowing crescent), with spray behind it.
 */
public class WaterBladeEntity extends Entity {
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(WaterBladeEntity.class, EntityDataSerializers.FLOAT);
    public static final float SPEED = 0.9F, RANGE = 24.0F;
    private UUID owner;
    private float damage = 14.0F;
    private final Set<UUID> hit = new HashSet<>();
    private double travelled;

    public WaterBladeEntity(EntityType<? extends WaterBladeEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static WaterBladeEntity launch(SeaLordEntity lord, Vec3 from, float yawDeg, float damage) {
        WaterBladeEntity w = new WaterBladeEntity(ThievesTides.WATER_BLADE.get(), lord.level());
        w.owner = lord.getUUID();
        w.damage = damage;
        w.moveTo(from.x, from.y, from.z, yawDeg, 0.0F);
        w.entityData.set(YAW, yawDeg);
        lord.level().addFreshEntity(w);
        return w;
    }

    public float bladeYaw() {
        return entityData.get(YAW);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(YAW, 0.0F);
    }

    @Override
    public void tick() {
        super.tick();
        float yaw = bladeYaw() * ((float) Math.PI / 180.0F);
        Vec3 dir = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
        if (level().isClientSide) {
            for (int i = 0; i < 4; i++) {
                double s = (random.nextDouble() - 0.5) * 2.2;
                Vec3 side = new Vec3(dir.z, 0, -dir.x).scale(s);
                level().addParticle(i == 0 ? ParticleTypes.SPLASH : ParticleTypes.FALLING_WATER, getX() + side.x - dir.x * 0.4, getY() + 0.2 + random.nextDouble() * 1.0,
                        getZ() + side.z - dir.z * 0.4, 0.0, 0.05, 0.0);
            }
            if (random.nextInt(2) == 0) {
                level().addParticle(new DustParticleOptions(new Vector3f(0.28F, 0.86F, 0.8F), 1.2F), getX(), getY() + 0.6, getZ(), 0.0, 0.0, 0.0);
            }
            return;
        }
        // keep to the ground: up a step, down a step
        BlockPos at = BlockPos.containing(getX(), getY() + 0.5, getZ());
        double y = getY();
        if (!level().getBlockState(at).getCollisionShape(level(), at).isEmpty()) {
            BlockPos up = at.above();
            if (level().getBlockState(up).getCollisionShape(level(), up).isEmpty() && level().getBlockState(up.above()).getCollisionShape(level(), up.above()).isEmpty()) {
                y = up.getY();
            } else {
                breakUp();
                return;
            }
        } else {
            BlockPos below = BlockPos.containing(getX(), getY() - 0.5, getZ());
            if (level().getBlockState(below).getCollisionShape(level(), below).isEmpty()) y -= 1.0;
        }
        setPos(getX() + dir.x * SPEED, y, getZ() + dir.z * SPEED);
        travelled += SPEED;
        Entity lord = owner == null ? null : ((ServerLevel) level()).getEntity(owner);
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.3, 0.4, 0.3), e -> e.isAlive() && e != lord)) {
            if (!hit.add(e.getUUID())) continue;
            if (e instanceof Player p && (p.isCreative() || p.isSpectator())) continue;
            if (e instanceof PirateEntity && !(lord instanceof SeaLordEntity l && l.getTarget() == e)) continue;
            var src = lord instanceof LivingEntity le ? damageSources().mobAttack(le) : damageSources().magic();
            if (e.hurt(src, damage)) {
                e.knockback(1.0, -dir.x, -dir.z);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
                playSound(SoundEvents.GENERIC_SPLASH, 1.2F, 0.8F);
            }
        }
        if (travelled >= RANGE || tickCount > 60) breakUp();
    }

    private void breakUp() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.5, getZ(), 40, 1.0, 0.4, 1.0, 0.15);
            server.sendParticles(ParticleTypes.FALLING_WATER, getX(), getY() + 1.0, getZ(), 20, 1.0, 0.5, 1.0, 0.0);
        }
        playSound(SoundEvents.GENERIC_SPLASH, 1.0F, 1.1F);
        discard();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        discard();                                     // a wave does not outlive a reload
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
