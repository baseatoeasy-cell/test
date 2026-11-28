package dev.behemothmoon.entity;

import dev.behemothmoon.registry.MoonSets;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A boat of Behemoon's woods with a chest (v2.12.0): one seat and the game's 27 slots, saved with the boat (ChestBoat
 * writes the "Items" list, the wood goes with it under "MoonWood").
 */
public class MoonChestBoat extends ChestBoat {

    private static final EntityDataAccessor<Integer> WOOD = SynchedEntityData.defineId(MoonChestBoat.class, EntityDataSerializers.INT);

    public MoonChestBoat(EntityType<? extends Boat> type, Level level) {
        super(type, level);
    }

    public MoonChestBoat(Level level, double x, double y, double z, int wood) {
        this(MoonSets.CHEST_BOAT.get(), level);
        MoonBoat.place(this, x, y, z);
        setWood(wood);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(WOOD, 0);
    }

    public int wood() {
        return Mth.clamp(entityData.get(WOOD), 0, MoonSets.WOODS.length - 1);
    }

    public void setWood(int wood) {
        entityData.set(WOOD, Mth.clamp(wood, 0, MoonSets.WOODS.length - 1));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MoonWood", wood());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setWood(tag.getInt("MoonWood"));
    }

    @Override
    public Item getDropItem() {
        return MoonSets.WOODS[wood()].chestBoat.get();
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(getDropItem());
    }
}
