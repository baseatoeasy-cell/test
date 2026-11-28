package dev.thievestides.entity;

import dev.thievestides.ThievesTides;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Lord of the Seas' empty rum barrel, thrown away over his shoulder once drunk: it tumbles through the air and
 * bursts into staves and splinters where it lands. Harmless; drawn by ThrownKegRenderer (the rum barrel block).
 */
public class ThrownKegEntity extends Entity {
    public ThrownKegEntity(EntityType<? extends ThrownKegEntity> type, Level level) {
        super(type, level);
    }

    public static void toss(Entity by, Vec3 from, Vec3 motion) {
        ThrownKegEntity k = new ThrownKegEntity(ThievesTides.THROWN_KEG.get(), by.level());
        k.moveTo(from.x, from.y, from.z, by.getYRot(), 0.0F);
        k.setDeltaMovement(motion);
        by.level().addFreshEntity(k);
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement().add(0.0, -0.04, 0.0);
        move(MoverType.SELF, v);
        setDeltaMovement(v.scale(0.98));
        if (!level().isClientSide && (onGround() || horizontalCollision || isInWater() || tickCount > 60)) burst();
    }

    private void burst() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ThievesTides.RUM_BARREL.get().defaultBlockState()),
                    getX(), getY() + 0.4, getZ(), 60, 0.4, 0.3, 0.4, 0.15);
            server.sendParticles(ParticleTypes.FALLING_HONEY, getX(), getY() + 0.5, getZ(), 12, 0.5, 0.2, 0.5, 0.0);
        }
        playSound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 1.0F, 0.9F);
        discard();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        discard();                                     // a thrown barrel does not outlive a reload
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
