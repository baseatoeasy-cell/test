package dev.behemothmoon.entity;

import dev.behemothmoon.registry.MoonSets;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A boat of Behemoon's woods (v2.12.0): two seats, like the game's boats; the wood is 0 jade, 1 crescent, 2 charred. */
public class MoonBoat extends Boat {

    private static final EntityDataAccessor<Integer> WOOD = SynchedEntityData.defineId(MoonBoat.class, EntityDataSerializers.INT);

    public MoonBoat(EntityType<? extends Boat> type, Level level) {
        super(type, level);
    }

    public MoonBoat(Level level, double x, double y, double z, int wood) {
        this(MoonSets.BOAT.get(), level);
        place(this, x, y, z);
        setWood(wood);
    }

    static void place(Boat boat, double x, double y, double z) {
        boat.setPos(x, y, z);
        boat.xo = x;
        boat.yo = y;
        boat.zo = z;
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
        return MoonSets.WOODS[wood()].boat.get();
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(getDropItem());
    }
}
