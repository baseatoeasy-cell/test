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
        goalSelector.addGoal(1, new PostGoal(this, Post.GUN));
        goalSelector.addGoal(4, new PostGoal(this, Post.GUARD));
        goalSelector.addGoal(5, new OpenDoorGoal(this, true));
        goalSelector.addGoal(6, new PostGoal(this, Post.WALK));
        goalSelector.addGoal(7, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, NavyEntity.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, PirateEntity.class, true));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, SeaLordEntity.class, true));
        // an outlaw of the Navy is fought on sight, like the pirates (forts, ships, patrols)
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 5, true, false,
                e -> e instanceof Player p && !p.isCreative() && !p.isSpectator() && dev.thievestides.Standing.rank(p) == dev.thievestides.Standing.Rank.OUTLAW));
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

    /** Orders of the fort (given again every second or so by the fort, never saved). */
    public enum Post { GUN, GUARD, WALK }
    @Nullable private net.minecraft.core.BlockPos gunPost, guardPost, walkTo;
    private long ordersAt, walkAt;

    /** Serve the gun from this spot (beside its breech). */
    public void manGun(@Nullable net.minecraft.core.BlockPos spot) {
        if (spot != null) walkTo = null;
        gunPost = spot;
        ordersAt = level().getGameTime();
    }

    /** Hold near this spot (the officer), fighting whoever comes. */
    public void guard(@Nullable net.minecraft.core.BlockPos spot) {
        if (spot != null) walkTo = null;
        guardPost = spot;
        ordersAt = level().getGameTime();
    }

    /** A walk to this spot of the fort (a round, a visit to a building). */
    public void walkTo(@Nullable net.minecraft.core.BlockPos spot) {
        walkTo = spot;
        walkAt = level().getGameTime();
    }

    @Nullable
    public net.minecraft.core.BlockPos gunPost() {
        return gunPost;
    }

    public boolean idle() {
        return gunPost == null && guardPost == null && walkTo == null && getTarget() == null && getNavigation().isDone();
    }

    @Nullable
    private net.minecraft.core.BlockPos post(Post kind) {
        if (level().getGameTime() - ordersAt > 200) gunPost = guardPost = null;   // orders not renewed: the fort forgot them
        if (level().getGameTime() - walkAt > 900) walkTo = null;                  // a walk that leads nowhere is given up
        return switch (kind) {
            case GUN -> gunPost;
            case GUARD -> guardPost;
            case WALK -> walkTo;
        };
    }

    /** Going to a post and staying there. A gunner stays at his gun unless a foe comes within a few blocks. */
    static final class PostGoal extends net.minecraft.world.entity.ai.goal.Goal {
        private final NavyEntity mob;
        private final Post kind;
        private int repath;

        PostGoal(NavyEntity mob, Post kind) {
            this.mob = mob;
            this.kind = kind;
            setFlags(java.util.EnumSet.of(Flag.MOVE));
        }

        private boolean wanted() {
            net.minecraft.core.BlockPos p = mob.post(kind);
            if (p == null || mob.isPassenger()) return false;
            LivingEntity t = mob.getTarget();
            double d = mob.distanceToSqr(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            return switch (kind) {
                case GUN -> t == null || t.distanceToSqr(mob) > 25.0 || d > 4.0;
                case GUARD -> t == null && d > 36.0;
                case WALK -> t == null;
            };
        }

        @Override
        public boolean canUse() {
            return wanted();
        }

        @Override
        public boolean canContinueToUse() {
            return wanted();
        }

        @Override
        public void tick() {
            net.minecraft.core.BlockPos p = mob.post(kind);
            if (p == null) return;
            double d = mob.distanceToSqr(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            if (kind == Post.GUN && d < 1.0) {
                mob.getNavigation().stop();
                return;
            }
            if (kind == Post.WALK && d < 4.0) {
                mob.walkTo = null;
                return;
            }
            if (--repath <= 0 || mob.getNavigation().isDone()) {
                repath = 20;
                mob.getNavigation().moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, kind == Post.WALK ? 0.6 : 1.0);
            }
        }

        @Override
        public void stop() {
            mob.getNavigation().stop();
        }
    }

    /** Locked up in a cell (Copix's hall at Tortuga): disarmed, he never fights, never targets anyone. */
    public static final String PRISONER = "thieves_tides_prisoner";

    public boolean prisoner() {
        return getTags().contains(PRISONER);
    }

    public void imprison() {
        addTag(PRISONER);
        setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
        setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, net.minecraft.world.item.ItemStack.EMPTY);
        setPersistenceRequired();
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && prisoner()) return;
        super.setTarget(target);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (prisoner()) {
            if (isAggressive()) setAggressive(false);
            if (tickCount % 100 == 0 && !getMainHandItem().isEmpty()) setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
            return;
        }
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
        if (prisoner()) {
            if (!level().isClientSide) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("<").append(getDisplayName()).append("> ")
                        .append(net.minecraft.network.chat.Component.translatable("talk.thieves_tides.prisoner." + (this instanceof NavyOfficerEntity ? "officer." : "") + random.nextInt(3))
                                .withStyle(net.minecraft.ChatFormatting.ITALIC)));
                getLookControl().setLookAt(player);
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!level().isClientSide && player instanceof net.minecraft.server.level.ServerPlayer sp) {
            dev.thievestides.Standing.talk(sp, getDisplayName(), false);
            getLookControl().setLookAt(player);
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
    }
}
