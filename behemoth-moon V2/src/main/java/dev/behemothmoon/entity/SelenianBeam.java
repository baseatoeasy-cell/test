package dev.behemothmoon.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * A turquoise beam of light that rises from the ground to the sky for a few seconds: the way the Seleniens travel
 * between Behemoon and the Overworld (the same light as an awakened altar). The visitors go back up inside it.
 */
public class SelenianBeam extends Entity {

    /** 0: the Seleniens' turquoise; 1: the People of the Crescent's violet. */
    private static final EntityDataAccessor<Integer> COLOUR = SynchedEntityData.defineId(SelenianBeam.class, EntityDataSerializers.INT);
    public static final int TURQUOISE = 0;
    public static final int VIOLET = 1;

    /** How long the beam shines, in ticks. */
    public static final int LIFE = 220;

    public SelenianBeam(EntityType<? extends SelenianBeam> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** 0 → 1 as the beam opens, 1 while it shines, 1 → 0 as it closes. */
    public float strength(float partialTick) {
        float t = tickCount + partialTick;
        return Math.max(0.0F, Math.min(1.0F, Math.min(t / 20.0F, (LIFE - t) / 40.0F)));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount >= LIFE) {
            discard();
        }
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(COLOUR, TURQUOISE);
    }

    public int colour() {
        return entityData.get(COLOUR);
    }

    public void setColour(int colour) {
        entityData.set(COLOUR, colour);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256.0 * 256.0;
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
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }
}
