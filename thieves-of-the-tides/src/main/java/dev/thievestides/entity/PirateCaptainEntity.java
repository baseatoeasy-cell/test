package dev.thievestides.entity;

import dev.thievestides.CaptainNames;
import dev.thievestides.ThievesTides;
import dev.thievestides.item.CaptainMedallionItem;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The captain: tougher, has a boss bar, and rallies the crew (Strength) during a fight. */
public class PirateCaptainEntity extends PirateEntity {
    protected final ServerBossEvent bossEvent = (ServerBossEvent) new ServerBossEvent(getDisplayName(),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10).setDarkenScreen(false);
    private int rallyCooldown = 100;
    private String captainName = "";
    /** Non-zero for the captain wanted by a Navy poster. */
    private long bountyId;

    public PirateCaptainEntity(EntityType<? extends PirateCaptainEntity> type, Level level) {
        super(type, level);
        xpReward = 50;
    }

    public static AttributeSupplier.Builder createCaptainAttributes() {
        return createAttributes()
                .add(Attributes.MAX_HEALTH, 120.0)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.ARMOR_TOUGHNESS, 2.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.MOVEMENT_SPEED, 0.31);
    }

    @Override
    public int grudgeValue() {
        return 5;
    }

    @Override
    protected int variantCount() {
        return 4;
    }

    @Override
    protected int startingRum() {
        return 2;
    }

    @Override
    protected void registerAttackGoal() {
        goalSelector.addGoal(2, new dev.thievestides.entity.ai.SaberAttackGoal(this, 1.25, 13, () -> true, FLOURISH, THRUST, SLASH_R, LUNGE, SLASH_L));
    }

    @Override
    public float getVoicePitch() {
        return 0.8F;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, net.minecraft.world.DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        if (captainName.isEmpty()) setCaptainName(CaptainNames.random(level.getRandom()));
        return result;
    }

    public void setCaptainName(String name) {
        captainName = name;
        // the price the Navy pays for his medallion, shown with his name
        setCustomName(Component.translatable(nameKey(), name).withStyle(bountyId != 0 ? ChatFormatting.GOLD : ChatFormatting.RED)
                .append(Component.translatable("entity.thieves_tides.bounty", bountyValue()).withStyle(ChatFormatting.YELLOW)));
    }

    /** Doubloons the Navy pays for this captain's medallion (see NavyDesk). */
    public int bountyValue() {
        return this instanceof GrandCorsairEntity ? 48 : bountyId != 0 ? 24 : 6;
    }

    protected String nameKey() {
        return "entity.thieves_tides.pirate_captain.named";
    }

    protected ItemStack medallion(String name) {
        return CaptainMedallionItem.create(name, bountyId);
    }

    public String getCaptainName() {
        return captainName;
    }

    /** Turns this captain into the one on a wanted poster: tougher and glowing. */
    public void makeBounty(String name, long id) {
        bountyId = id;
        setCaptainName(name);
        var hp = getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(180.0);
        setHealth(getMaxHealth());
        setGlowingTag(true);
        setPersistenceRequired();
        bossEvent.setColor(BossEvent.BossBarColor.YELLOW);
    }

    public boolean isBounty() {
        return bountyId != 0;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean hitByPlayer) {
        super.dropCustomDeathLoot(source, looting, hitByPlayer);
        if (hitByPlayer) {
            String name = captainName.isEmpty() ? CaptainNames.random(random) : captainName;
            spawnAtLocation(medallion(name));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("CaptainName", captainName);
        tag.putLong("BountyId", bountyId);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        bountyId = tag.getLong("BountyId");
        captainName = tag.getString("CaptainName");
        if (bountyId != 0) bossEvent.setColor(BossEvent.BossBarColor.YELLOW);
        if (!captainName.isEmpty()) setCaptainName(captainName);     // names saved before the bounty was shown
        if (hasCustomName()) bossEvent.setName(getDisplayName());
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ThievesTides.CAPTAIN_SABER.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.35F);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossEvent.setProgress(getHealth() / getMaxHealth());
        if (tickCount % 10 == 0) bossEvent.setVisible(getTarget() instanceof net.minecraft.world.entity.player.Player || isBounty());
        if (getTarget() != null && --rallyCooldown <= 0) {
            rallyCooldown = 240;
            playAnim(RALLY);
            playSound(ThievesTides.WAR_DRUM.get(), 1.2F, 1.0F);
            for (PirateEntity mate : level().getEntitiesOfClass(PirateEntity.class, getBoundingBox().inflate(16.0))) {
                mate.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, 0));
            }
        }
    }

    @Override
    public void setCustomName(Component name) {
        super.setCustomName(name);
        bossEvent.setName(getDisplayName());
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }
}
