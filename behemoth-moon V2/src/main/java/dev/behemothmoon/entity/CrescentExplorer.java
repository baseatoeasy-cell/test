package dev.behemothmoon.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/**
 * A Crescent explorer: one of the last of the People of the Crescent, the explorers of Behemoon broken by the Scarlet
 * Legion. Two of them helped the Selenian Emissary come down to the player's world, and stay with him at his crater.
 * Variant 0 wears a violet mantle, variant 1 an indigo one.
 */
public class CrescentExplorer extends SelenianNpc {

    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(CrescentExplorer.class, EntityDataSerializers.INT);
    /** The look (CrescentSkins), separate from the variant (which of the two explorers speaks). */
    private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(CrescentExplorer.class, EntityDataSerializers.INT);
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.70F, 0.40F, 1.0F), 0.8F);

    public CrescentExplorer(EntityType<? extends CrescentExplorer> type, Level level) {
        super(type, level);
        if (!level.isClientSide()) {
            setSkin(CrescentSkins.random(random));
        }
    }

    /** As many as the travellers' explorer: they are the same scouts. */
    public static final double MAX_HEALTH = 200.0;

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VARIANT, 0);
        entityData.define(SKIN, 0);
    }

    public int skin() {
        return entityData.get(SKIN);
    }

    public void setSkin(int skin) {
        entityData.set(SKIN, Math.floorMod(skin, CrescentSkins.COUNT));
    }

    public int variant() {
        return entityData.get(VARIANT);
    }

    public void setVariant(int variant) {
        entityData.set(VARIANT, variant & 1);
    }

    @Override
    protected void ambientParticles() {
        if (random.nextInt(5) == 0) {
            // motes of astral light from the lantern
            double side = Math.toRadians(yBodyRot);
            double lx = getX() + Math.cos(side) * 0.45;
            double lz = getZ() + Math.sin(side) * 0.45;
            level().addParticle(VIOLET, lx + (random.nextDouble() - 0.5) * 0.3, getY() + 0.8 + random.nextDouble() * 0.3,
                    lz + (random.nextDouble() - 0.5) * 0.3, 0, 0.015, 0);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", variant());
        tag.putInt("Skin", skin());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(tag.getInt("Variant"));
        if (tag.contains("Skin")) {
            setSkin(tag.getInt("Skin"));
        }
        enforceMaxHealth(MAX_HEALTH);
    }
}
