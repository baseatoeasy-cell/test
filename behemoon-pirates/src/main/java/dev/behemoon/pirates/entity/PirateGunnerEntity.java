package dev.behemoon.pirates.entity;

import dev.behemoon.pirates.BehemoonPirates;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Pirate armed with a flintlock pistol: keeps its distance and fires musket balls. */
public class PirateGunnerEntity extends PirateEntity implements RangedAttackMob {

    public PirateGunnerEntity(EntityType<? extends PirateGunnerEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createGunnerAttributes() {
        return createAttributes().add(Attributes.MAX_HEALTH, 24.0).add(Attributes.ARMOR, 2.0);
    }

    @Override
    protected void registerAttackGoal() {
        goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, 35, 55, 16.0F));
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(BehemoonPirates.FLINTLOCK.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.06F);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        MusketBallEntity ball = new MusketBallEntity(level(), this);
        ball.setDamage(5.0F);
        double dx = target.getX() - getX();
        double dy = target.getY(0.4) - ball.getY();
        double dz = target.getZ() - getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        ball.shoot(dx, dy + dist * 0.03, dz, 3.0F, 8 - level().getDifficulty().getId() * 2);
        level().addFreshEntity(ball);
        playSound(BehemoonPirates.PISTOL_SHOT.get(), 1.2F, 0.9F + random.nextFloat() * 0.2F);
        if (level() instanceof ServerLevel server) {
            float yaw = getYRot() * Mth.DEG_TO_RAD;
            double mx = getX() - Mth.sin(yaw) * 0.8, mz = getZ() + Mth.cos(yaw) * 0.8;
            server.sendParticles(ParticleTypes.LARGE_SMOKE, mx, getEyeY() - 0.2, mz, 4, 0.05, 0.05, 0.05, 0.01);
            server.sendParticles(ParticleTypes.FLAME, mx, getEyeY() - 0.2, mz, 2, 0.02, 0.02, 0.02, 0.01);
        }
    }
}
