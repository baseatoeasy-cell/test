package dev.thievestides.entity;

import dev.thievestides.TradeBook;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/** Sea merchant: sells goods from all over the world for doubloons, and buys yours. Each one has a speciality. */
public class MerchantEntity extends PathfinderMob implements Seafarer, Merchant {
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(MerchantEntity.class, EntityDataSerializers.INT);
    private final CrewState crewState = new CrewState();
    private String speciality = "";
    @Nullable private Player tradingPlayer;
    @Nullable private MerchantOffers offers;

    public MerchantEntity(EntityType<? extends MerchantEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24.0).add(Attributes.MOVEMENT_SPEED, 0.3);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VARIANT, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new dev.thievestides.entity.ai.CastawayGoal(this, null));
        goalSelector.addGoal(3, new dev.thievestides.entity.ai.RestGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.3));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, PirateEntity.class, 10.0F, 1.0, 1.3));
        goalSelector.addGoal(7, new MoveTowardsRestrictionGoal(this, 0.8));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.5, 0.002F));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        entityData.set(VARIANT, level.getRandom().nextInt(4));
        if (speciality.isEmpty()) setSpeciality(TradeBook.randomCategory(level.getRandom()));
        return result;
    }

    public void setSpeciality(String category) {
        speciality = category;
        offers = null;
        setCustomName(Component.translatable("trade.thieves_tides." + category));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || getLastHurtByMob() == player) return InteractionResult.PASS;
        if (player.isShiftKeyDown()) {
            // sneak + right click: the merchant tells you what is said about you
            if (hand == InteractionHand.MAIN_HAND && !level().isClientSide && player instanceof net.minecraft.server.level.ServerPlayer sp) {
                dev.thievestides.Standing.talk(sp, getDisplayName(), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!level().isClientSide && tradingPlayer == null && !getOffers().isEmpty()) {
            setTradingPlayer(player);
            openTradingScreen(player, getDisplayName(), 1);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (tradingPlayer != null) getNavigation().stop();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    // ------------------------------------------------------------------ Seafarer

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
        return false;
    }

    @Override
    public void setAiming(boolean aiming) {}

    @Override
    public boolean hasRum() {
        return false;
    }

    @Override
    public boolean isSheathed() {
        return false;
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
        if (offers == null) offers = TradeBook.offers(speciality.isEmpty() ? TradeBook.randomCategory(random) : speciality, random);
        return offers;
    }

    @Override
    public void overrideOffers(MerchantOffers offers) {
        this.offers = offers;
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5F, 0.7F);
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
        return SoundEvents.EXPERIENCE_ORB_PICKUP;
    }

    @Override
    public boolean isClientSide() {
        return level().isClientSide;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", getVariant());
        tag.putString("Speciality", speciality);
        if (offers != null) tag.put("Offers", offers.createTag());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(VARIANT, tag.getInt("Variant"));
        speciality = tag.getString("Speciality");
        if (tag.contains("Offers", Tag.TAG_COMPOUND)) offers = new MerchantOffers(tag.getCompound("Offers"));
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
}
