package dev.thievestides.entity;

import dev.thievestides.NavyDesk;
import dev.thievestides.ThievesTides;
import dev.thievestides.entity.ai.SaberAttackGoal;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Navy officer: gives the Navy's contracts (kill pirates, sink a ship, bring down a captain...), pays for them
 * and for captains' medallions, and sells Navy gear. Fights with the great saber: sweeping spin and lunge.
 */
public class NavyOfficerEntity extends NavyEntity implements Merchant {
    @Nullable private Player tradingPlayer;
    @Nullable private MerchantOffers offers;

    public NavyOfficerEntity(EntityType<? extends NavyOfficerEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return navyAttributes(70.0, 2.0, 8.0);
    }

    @Override
    protected int variantCount() {
        return 3;
    }

    @Override
    protected void registerAttackGoals() {
        goalSelector.addGoal(2, new SaberAttackGoal(this, 1.15, 22, () -> true, SLASH_R, SLASH_L, THRUST));
    }

    @Override
    protected void equip() {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ThievesTides.GREAT_SABER.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.05F);
    }

    /** Every third move is special: a spin when surrounded, otherwise a lunge. */
    @Override
    public int chooseAttack(int[] moves, int count, LivingEntity target) {
        if (count % 3 == 2) {
            int around = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.0), e -> e != this && isFoe(e)).size();
            return around >= 2 ? SPIN : LUNGE;
        }
        return moves[count % moves.length];
    }

    private boolean isFoe(LivingEntity e) {
        return e == getTarget() || e instanceof PirateEntity || (e instanceof Enemy && !(e instanceof NavyEntity));
    }

    @Override
    public void playAnim(int anim) {
        super.playAnim(anim);
        if (anim == LUNGE && getTarget() != null) {
            Vec3 dir = getTarget().position().subtract(position()).normalize();
            setDeltaMovement(getDeltaMovement().add(dir.x * 0.7, 0.12, dir.z * 0.7));
            hasImpulse = true;
        }
    }

    @Override
    public void strike(int anim, LivingEntity target) {
        if (anim == SPIN) {
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.2, 1.0, 3.2), x -> x != this && isFoe(x))) {
                doHurtTarget(e);
                e.knockback(0.6, getX() - e.getX(), getZ() - e.getZ());
            }
            if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.SWEEP_ATTACK, getX(), getY(1.0), getZ(), 6, 1.4, 0.2, 1.4, 0.0);
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.8F);
        } else if (anim == LUNGE) {
            doHurtTarget(target);
            target.hurt(damageSources().mobAttack(this), 4.0F);
            playSound(SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 0.9F);
        } else {
            doHurtTarget(target);
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || getTarget() == player || getLastHurtByMob() == player) return InteractionResult.PASS;
        return NavyDesk.interact(player, hand, this, getDisplayName());
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (tradingPlayer != null) getNavigation().stop();
    }

    // ------------------------------------------------------------------ Merchant

    @Override
    public void setTradingPlayer(@Nullable Player player) {
        tradingPlayer = player;
    }

    @Nullable
    @Override
    public Player getTradingPlayer() {
        return tradingPlayer;
    }

    @Override
    public MerchantOffers getOffers() {
        if (offers == null) offers = NavyDesk.navyOffers(random);
        return offers;
    }

    @Override
    public void overrideOffers(MerchantOffers offers) {
        this.offers = offers;
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        playSound(SoundEvents.VILLAGER_YES, 0.8F, 0.8F);
    }

    @Override
    public void notifyTradeUpdated(ItemStack stack) {}

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {}

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }

    @Override
    public boolean isClientSide() {
        return level().isClientSide;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (offers != null) tag.put("Offers", offers.createTag());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Offers", Tag.TAG_COMPOUND)) offers = new MerchantOffers(tag.getCompound("Offers"));
    }
}
