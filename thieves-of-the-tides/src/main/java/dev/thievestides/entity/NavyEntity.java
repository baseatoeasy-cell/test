package dev.thievestides.entity;

import dev.thievestides.ship.ShipEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/** Base of the Navy: hunts pirates and monsters, only turns on a player who attacked the Navy. */
public abstract class NavyEntity extends PathfinderMob implements Seafarer {
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(NavyEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> CREW_FLAGS = SynchedEntityData.defineId(NavyEntity.class, EntityDataSerializers.BYTE);
    private final CrewState crewState = new CrewState();

    protected NavyEntity(EntityType<? extends NavyEntity> type, Level level) {
        super(type, level);
        if (getNavigation() instanceof GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
            nav.setCanFloat(true);
        }
        xpReward = 5;
    }

    public static AttributeSupplier.Builder navyAttributes(double health, double damage, double armor) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.ATTACK_DAMAGE, damage)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ARMOR, armor)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    protected abstract int variantCount();

    protected abstract void registerAttackGoals();

    protected abstract void equip();

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VARIANT, 0);
        entityData.define(CREW_FLAGS, (byte) 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new dev.thievestides.entity.ai.CastawayGoal(this, dev.thievestides.ship.Faction.NAVY));
        goalSelector.addGoal(3, new dev.thievestides.entity.ai.RestGoal(this));
        registerAttackGoals();
        goalSelector.addGoal(5, new OpenDoorGoal(this, true));
        goalSelector.addGoal(7, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, NavyEntity.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, PirateEntity.class, true));
        // anything else (monsters, players...) only when it attacks them first (HurtByTargetGoal above)
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        entityData.set(VARIANT, level.getRandom().nextInt(variantCount()));
        equip();
        return result;
    }

    private int blind;

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 5 == 0) {
            LivingEntity target = getTarget();
            if (target != null && !Seafarer.worthFighting(target)) {
                // dead, gone, invisible or out of reach of the fight: forget it, never strike the air
                setTarget(null);
                target = null;
            }
            // no aggro through walls: a foe not seen for 3 seconds is forgotten
            blind = target != null && !getSensing().hasLineOfSight(target) ? blind + 5 : 0;
            if (blind > 60) {
                setTarget(null);
                target = null;
                blind = 0;
            }
            boolean fighting = target != null && target.isAlive();
            if (fighting != isAggressive()) setAggressive(fighting);
        }
        // pirates, and whoever attacks the Navy (this one or a shipmate)
        Seafarer.retargetNearest(this, e -> e instanceof PirateEntity || e == getLastHurtByMob()
                || e instanceof Player p && !p.isCreative() && !p.isSpectator() && dev.thievestides.Standing.rank(p) == dev.thievestides.Standing.Rank.OUTLAW
                || e instanceof Mob m && m.getTarget() instanceof NavyEntity);
    }

    @Override
    public CrewState crew() {
        return crewState;
    }

    @Override
    public int getVariant() {
        return entityData.get(VARIANT);
    }

    @Override
    public boolean isAiming() {
        return (entityData.get(CREW_FLAGS) & 1) != 0;
    }

    @Override
    public void setAiming(boolean aiming) {
        if (aiming != isAiming()) entityData.set(CREW_FLAGS, (byte) (aiming ? 1 : 0));
    }

    @Override
    public boolean hasRum() {
        return false;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (!crewState.handle(id, tickCount)) super.handleEntityEvent(id);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !(getVehicle() instanceof ShipEntity) && !hasRestriction() && !getTags().contains(ShipEntity.CREW_TAG) && super.removeWhenFarAway(distance);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", getVariant());
        if (hasRestriction()) {
            tag.put("TidesHome", NbtUtils.writeBlockPos(getRestrictCenter()));
            tag.putInt("TidesHomeRadius", (int) getRestrictRadius());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(VARIANT, tag.getInt("Variant"));
        if (tag.contains("TidesHome")) restrictTo(NbtUtils.readBlockPos(tag.getCompound("TidesHome")), Math.max(4, tag.getInt("TidesHomeRadius")));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    /** Right click on a sailor of the Navy: he tells you what the Navy (and the pirates) think of you. */
    @Override
    protected net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        if (hand != net.minecraft.world.InteractionHand.MAIN_HAND || !isAlive() || getTarget() == player) return net.minecraft.world.InteractionResult.PASS;
        if (!level().isClientSide && player instanceof net.minecraft.server.level.ServerPlayer sp) {
            dev.thievestides.Standing.talk(sp, getDisplayName(), false);
            getLookControl().setLookAt(player);
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
    }
}
