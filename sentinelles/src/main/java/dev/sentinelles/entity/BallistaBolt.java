package dev.sentinelles.entity;

import dev.sentinelles.registry.ModEntities;
import dev.sentinelles.turret.TurretBlockEntity;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

/**
 * The bolt of the Legion's ballista: goes through up to five targets in a line, slows and pushes back each of them. It flies
 * past whoever its turret does not aim at (allies, animals): never a hit on them.
 */
public class BallistaBolt extends AbstractArrow {

    public static final int THROUGH = 4;
    /** Who may be struck, who is a boss: known only to the bolt just shot (one saved in flight strikes nobody any more). */
    private Predicate<LivingEntity> targets = e -> false;
    private java.util.function.ToDoubleFunction<LivingEntity> part = e -> 1;
    private double damage;

    public BallistaBolt(EntityType<? extends BallistaBolt> type, Level level) {
        super(type, level);
        pickup = Pickup.DISALLOWED;
    }

    public BallistaBolt(Level level, Vec3 at, double damage, Predicate<LivingEntity> targets, java.util.function.ToDoubleFunction<LivingEntity> part) {
        this(ModEntities.BALLISTA_BOLT.get(), level);
        this.targets = targets;
        this.part = part;
        setPos(at);
        this.damage = damage;
        setBaseDamage(damage / TurretBlockEntity.ARROW_SPEED);
        setPierceLevel((byte) THROUGH);
        setKnockback(1);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && entity instanceof LivingEntity living && targets.test(living);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!(hit.getEntity() instanceof LivingEntity living)) {
            return;
        }
        double share = part.applyAsDouble(living);
        boolean boss = share < 1;
        double base = getBaseDamage();
        // the same wound at any distance (an arrow's own depends on its speed)
        setBaseDamage((damage * share - 0.01) / Math.max(0.1, getDeltaMovement().length()));
        living.invulnerableTime = 0;
        super.onHitEntity(hit);
        setBaseDamage(base);
        if (!boss && living.isAlive()) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
        }
        Entity credit = getOwner();
        if (credit != null) {
            TurretBlockEntity.calm(living, credit);
        }
    }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return SoundEvents.TRIDENT_HIT_GROUND;
    }

    @Override
    protected ItemStack getPickupItem() {
        return ItemStack.EMPTY;
    }
}
