package dev.behemothmoon.entity;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * v2.27.0 - a web thrown by the Tarantule des failles from its raised forelegs (Alexandre 13/12): it flies in a short arc
 * and wraps the first creature it meets: 40 % slower for 4 s, so the spider can close in. It stops on the first wall.
 */
public class TarantulaWeb extends Projectile {
    private static final int LIFE = 30;
    private static final ItemParticleOption WEB = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.COBWEB));

    public TarantulaWeb(EntityType<? extends TarantulaWeb> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = getDeltaMovement();
        if (level().isClientSide()) {
            if (tickCount % 3 == 0) {
                level().addParticle(WEB, getX(), getY(), getZ(), motion.x * 0.1, motion.y * 0.1, motion.z * 0.1);
            }
            if (tickCount % 2 == 0) {
                level().addParticle(ParticleTypes.WHITE_ASH, getX(), getY(), getZ(), 0, 0, 0);
            }
        } else if (tickCount > LIFE) {
            discard();
            return;
        }
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hit.getType() != HitResult.Type.MISS) {
            onHit(hit);
            if (isRemoved()) {
                return;
            }
        }
        setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);
        setDeltaMovement(motion.scale(0.985).add(0, -0.025, 0));
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e) && !(e instanceof dev.behemothmoon.creature.BehemoonCreature c && c.baseSpecies().id.equals("tarantule_des_failles"));
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (result.getEntity() instanceof LivingEntity e && !level().isClientSide) {
            e.addEffect(new MobEffectInstance(dev.behemothmoon.registry.ModEffects.WEBBED.get(), 80, 0), getOwner());
            level().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.HOSTILE, 1.0F, 0.6F);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(WEB, getX(), getY(), getZ(), 14, 0.35, 0.35, 0.35, 0.05);
            discard();
        }
    }
}
