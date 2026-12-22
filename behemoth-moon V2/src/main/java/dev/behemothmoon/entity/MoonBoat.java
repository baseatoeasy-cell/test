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
    /** v2.23.0 - the Voile de traversee rigged on a boat of crescent wood. */
    private static final EntityDataAccessor<Boolean> SAIL = SynchedEntityData.defineId(MoonBoat.class, EntityDataSerializers.BOOLEAN);
    /** v2.36.0 - the Crescent's mooring (it stays where its pilot leaves it) and hull kit (three times as sturdy). */
    private static final EntityDataAccessor<Boolean> MOORED = SynchedEntityData.defineId(MoonBoat.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SOUND = SynchedEntityData.defineId(MoonBoat.class, EntityDataSerializers.BOOLEAN);
    /** The sail's thrust: +12 % top speed after 3 s straight ahead on the water; gone in 1 s. */
    public static final double SAIL_BONUS = 0.12;
    public static final int SAIL_STEADY = 60;
    public static final int SAIL_FADE = 20;

    private boolean inLeft, inRight, inUp;
    private int steady;
    /** 0 to 1: how much of the sail's thrust is on (the pilot's side computes it; the renderer bows the sail with it). */
    public float wind;
    private float lastYaw;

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
        entityData.define(SAIL, false);
        entityData.define(MOORED, false);
        entityData.define(SOUND, false);
    }

    public boolean amarree() {
        return entityData.get(MOORED);
    }

    public void amarrer(boolean on) {
        entityData.set(MOORED, on);
    }

    public boolean radoubee() {
        return entityData.get(SOUND);
    }

    public void radouber() {
        entityData.set(SOUND, true);
        setDamage(0);
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        return super.hurt(source, radoubee() ? amount / 3 : amount);
    }

    @Override
    public boolean causeFallDamage(float height, float k, net.minecraft.world.damagesource.DamageSource source) {
        return !radoubee() && super.causeFallDamage(height, k, source);
    }

    @Override
    protected void checkFallDamage(double y, boolean ground, net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.BlockPos pos) {
        if (radoubee()) {
            resetFallDistance();
        }
        super.checkFallDamage(y, ground, state, pos);
    }

    @Override
    public void push(net.minecraft.world.entity.Entity other) {
        if (!amarree() || isVehicle()) {
            super.push(other);
        }
    }

    @Override
    public boolean isPushable() {
        return (!amarree() || isVehicle()) && super.isPushable();
    }

    public boolean hasSail() {
        return entityData.get(SAIL);
    }

    public void setSail(boolean on) {
        entityData.set(SAIL, on);
    }

    @Override
    public void setInput(boolean left, boolean right, boolean up, boolean down) {
        super.setInput(left, right, up, down);
        inLeft = left;
        inRight = right;
        inUp = up && !down;
    }

    /**
     * The sail, where the boat is driven (the pilot's game): straight ahead on the water for 3 s, the wind fills it and
     * adds up to 12 % to the top speed (0.40 to 0.448 blocks a tick); a turn, a knock, leaving the water or letting go
     * of the forward key takes it back to nothing in 1 s.
     */
    @Override
    public void tick() {
        if (amarree() && !isVehicle() && !level().isClientSide) {
            // moored: it only rides the water up and down
            double x = getX(), z = getZ();
            float yaw = getYRot();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            super.tick();
            setPos(x, getY(), z);
            setYRot(yaw);
            setDeltaMovement(0, getDeltaMovement().y, 0);
        } else {
            super.tick();
        }
        if (!hasSail()) {
            wind = 0.0F;
            return;
        }
        if (!isControlledByLocalInstance()) {
            // the others see it bow with the boat's speed
            double v = Math.sqrt((getX() - xo) * (getX() - xo) + (getZ() - zo) * (getZ() - zo));
            wind = (float) Mth.clamp((v - 0.2) / 0.18, 0.0, 1.0);
            return;
        }
        float turn = Math.abs(Mth.wrapDegrees(getYRot() - lastYaw));
        lastYaw = getYRot();
        boolean onWater = level().getFluidState(blockPosition()).is(net.minecraft.tags.FluidTags.WATER)
                || level().getFluidState(blockPosition().below()).is(net.minecraft.tags.FluidTags.WATER);
        boolean straight = getControllingPassenger() != null && inUp && !inLeft && !inRight && turn <= 1.0F && !horizontalCollision && onWater;
        steady = straight ? steady + 1 : 0;
        if (steady >= SAIL_STEADY) {
            wind = Math.min(1.0F, wind + 1.0F / SAIL_FADE);
        } else {
            wind = Math.max(0.0F, wind - 1.0F / SAIL_FADE);
        }
        if (wind > 0.0F && straight) {
            // the boat's top speed on water is 0.40 a tick (its 0.04 push under the water's 0.9 friction); a push added
            // after the move counts 0.9 x 10: 0.40 x 12 % / 9 = 0.00533 a tick makes the 12 %
            float a = getYRot() * ((float) Math.PI / 180.0F);
            double push = 0.40 * SAIL_BONUS / 9.0 * wind;
            setDeltaMovement(getDeltaMovement().add(-Mth.sin(a) * push, 0.0, Mth.cos(a) * push));
        }
    }

    @Override
    protected void destroy(net.minecraft.world.damagesource.DamageSource source) {
        super.destroy(source);
        if (hasSail()) {
            spawnAtLocation(dev.behemothmoon.registry.RegolithFarm.VOILE.get());
        }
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
        tag.putBoolean("Sail", hasSail());
        tag.putBoolean("Amarre", amarree());
        tag.putBoolean("Radoub", radoubee());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setWood(tag.getInt("MoonWood"));
        setSail(tag.getBoolean("Sail"));
        amarrer(tag.getBoolean("Amarre"));
        entityData.set(SOUND, tag.getBoolean("Radoub"));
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
