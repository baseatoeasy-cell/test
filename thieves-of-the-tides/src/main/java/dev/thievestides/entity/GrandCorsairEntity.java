package dev.thievestides.entity;

import dev.thievestides.ThievesTides;
import dev.thievestides.entity.ai.GunAttackGoal;
import dev.thievestides.entity.ai.SaberAttackGoal;
import dev.thievestides.item.CaptainMedallionItem;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

/**
 * Grand Corsair: above the captains, commands the men-of-war. Tall, rich and experienced: musket beyond 6 blocks,
 * two-handed great saber within 6 blocks, and several bottles of rum to get back on his feet.
 */
public class GrandCorsairEntity extends PirateCaptainEntity {
    private boolean gunMode;

    public GrandCorsairEntity(EntityType<? extends GrandCorsairEntity> type, Level level) {
        super(type, level);
        xpReward = 150;
        bossEvent.setColor(BossEvent.BossBarColor.PURPLE);
        bossEvent.setOverlay(BossEvent.BossBarOverlay.NOTCHED_20);
    }

    public static AttributeSupplier.Builder createCorsairAttributes() {
        return createAttributes()
                .add(Attributes.MAX_HEALTH, 260.0)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.ARMOR, 14.0)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    public int grudgeValue() {
        return 10;
    }

    @Override
    protected int variantCount() {
        return 3;
    }

    @Override
    protected int startingRum() {
        return 3;
    }

    @Override
    protected String nameKey() {
        return "entity.thieves_tides.grand_corsair.named";
    }

    @Override
    protected ItemStack medallion(String name) {
        ItemStack stack = CaptainMedallionItem.create(name, 0L);
        stack.getOrCreateTag().putBoolean("Grand", true);
        return stack;
    }

    @Override
    public float getVoicePitch() {
        return 0.62F;
    }

    @Override
    protected void registerAttackGoal() {
        goalSelector.addGoal(2, new SaberAttackGoal(this, 1.3, 17, () -> !gunMode, CLEAVE, SWEEP, THRUST, SPIN, SWEEP));
        goalSelector.addGoal(2, new GunAttackGoal(this, 1.0, 30.0F, 18, 48, () -> gunMode));
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        setItemSlot(EquipmentSlot.MAINHAND, saber());
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    private ItemStack saber() {
        ItemStack saber = new ItemStack(ThievesTides.GREAT_SABER.get());
        saber.enchant(Enchantments.SHARPNESS, 2);
        return saber;
    }

    @Override
    public void fireGun(LivingEntity target) {
        Guns.shoot(this, target, 14.0F, 4.2F, 1.4F, true);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;
        double d2 = distanceToSqr(target);
        boolean want = gunMode ? d2 > 5.5 * 5.5 : d2 > 6.5 * 6.5;  // musket beyond 6 blocks, great saber within 6 (a little margin both ways)
        if (want != gunMode && crew().anim == 0) {
            gunMode = want;
            setAiming(false);
            setItemSlot(EquipmentSlot.MAINHAND, gunMode ? new ItemStack(ThievesTides.MUSKET.get()) : saber());
            playSound(gunMode ? net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_IRON : net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_CHAIN, 0.8F, 0.8F);
        }
    }

    @Override
    protected void dropCustomDeathLoot(net.minecraft.world.damagesource.DamageSource source, int looting, boolean hitByPlayer) {
        super.dropCustomDeathLoot(source, looting, hitByPlayer);
        if (hitByPlayer && random.nextFloat() < 0.35F) spawnAtLocation(new ItemStack(ThievesTides.GREAT_SABER.get()));
    }
}
