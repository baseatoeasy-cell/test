package dev.thievestides.entity;

import dev.thievestides.Tortuga;
import dev.thievestides.TortugaTrade;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * A pirate who keeps a shop in Tortuga (gunsmith, tavern keeper, fence, cartographer). He trades with the friends of
 * the Brethren only, and fights like any pirate whoever is not welcome.
 */
public class TortugaTraderEntity extends PirateEntity implements Merchant {
    @Nullable private Player tradingPlayer;
    @Nullable private MerchantOffers offers;
    private String kind = "tavern";

    public TortugaTraderEntity(EntityType<? extends TortugaTraderEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        addTag(Tortuga.RESIDENT);
    }

    public void setKind(String kind) {
        this.kind = kind;
        setCustomName(Component.translatable("entity.thieves_tides.tortuga_trader." + kind));
    }

    public String kind() {
        return kind;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || getTarget() == player || getLastHurtByMob() == player) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp) TortugaTrade.open(sp, this, kind, getDisplayName(), getDisplayName());
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (tradingPlayer != null) {
            getNavigation().stop();
            getLookControl().setLookAt(tradingPlayer);
        }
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
        if (offers == null) offers = new MerchantOffers();
        return offers;
    }

    @Override
    public void overrideOffers(MerchantOffers offers) {
        this.offers = offers;
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8F, 0.7F);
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
        tag.putString("Trade", kind);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Trade")) kind = tag.getString("Trade");
    }
}
