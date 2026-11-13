package dev.behemothmoon.entity;

import dev.behemothmoon.world.EmissaryEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * The visitors from Behemoon (the Selenian Emissary and the two Crescent explorers): they stay around the crater of
 * their meteorite (their camp), cannot be hurt, cannot be pushed or leashed, never despawn, and talk when you
 * right-click them.
 */
public abstract class SelenianNpc extends PathfinderMob {

    public static final byte EVENT_GREET = 89;
    public static final byte EVENT_TALK = 90;
    /** How far they wander from their camp. */
    private static final int CAMP_RADIUS = 7;

    public final AnimationState idleState = new AnimationState();
    public final AnimationState greetState = new AnimationState();
    public final AnimationState talkState = new AnimationState();

    @Nullable
    private BlockPos camp;

    protected SelenianNpc(EntityType<? extends SelenianNpc> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 10.0F, 0.9F));
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 0.6));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.45, 0.004F));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    /** Their camp: the crater they came down into. */
    public void setCamp(BlockPos pos) {
        camp = pos.immutable();
        restrictTo(camp, CAMP_RADIUS);
    }

    @Nullable
    public BlockPos camp() {
        return camp;
    }

    /** Greets (bow / raised hand) whoever is around. */
    public void greet() {
        level().broadcastEntityEvent(this, EVENT_GREET);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            idleState.startIfStopped(tickCount);
            ambientParticles();
            return;
        }
        if (camp != null && tickCount % 100 == 0 && distanceToSqr(camp.getX() + 0.5, camp.getY(), camp.getZ() + 0.5) > 24 * 24) {
            teleportTo(camp.getX() + 0.5, camp.getY(), camp.getZ() + 0.5); // pushed or lost: back to the camp
        }
    }

    /** A little light around them (client side). */
    protected abstract void ambientParticles();

    // ------------------------------------------------------------------ talking

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer && level() instanceof ServerLevel) {
            getNavigation().stop();
            lookAt(player, 180.0F, 180.0F);
            level().broadcastEntityEvent(this, EVENT_TALK);
            EmissaryEvents.talk(serverPlayer, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case EVENT_GREET -> greetState.start(tickCount);
            case EVENT_TALK -> talkState.start(tickCount);
            default -> super.handleEntityEvent(id);
        }
    }

    // ------------------------------------------------------------------ guests from the moon: nothing touches them

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    // ------------------------------------------------------------------ save

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (camp != null) {
            tag.put("Camp", NbtUtils.writeBlockPos(camp));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Camp")) {
            setCamp(NbtUtils.readBlockPos(tag.getCompound("Camp")));
        }
    }
}
