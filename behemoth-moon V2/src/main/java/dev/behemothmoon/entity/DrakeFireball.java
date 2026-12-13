package dev.behemothmoon.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * v2.25.1 - the Drake de Vesh's fireball (sheet: "faire exister le projectile cote serveur, percuter la premiere cible
 * ou le premier terrain, casser les blocs admissibles et deposer une source de lave"). Where the world rules forbid it
 * (mobGriefing, protections), the blast and the damage stay, the terrain does not change. Never more than one lava source.
 */
public class DrakeFireball extends Fireball {

    public float damage = 20.0F;

    public DrakeFireball(EntityType<? extends DrakeFireball> type, Level level) {
        super(type, level);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!level().isClientSide) {
            Entity owner = getOwner();
            if (!(owner != null && dev.behemothmoon.creature.LegionBrain.legion(owner) && dev.behemothmoon.creature.LegionBrain.legion(result.getEntity()))) {
                result.getEntity().hurt(damageSources().fireball(this, owner), damage);
                result.getEntity().setSecondsOnFire(5);
            }
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel level) {
            Entity owner = getOwner();
            boolean grief = net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(level, owner instanceof LivingEntity l ? l : null);
            level.explode(this, getX(), getY(), getZ(), 1.6F, grief, grief ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
            // v2.27.0 - the burst of its fire
            level.sendParticles(dev.behemothmoon.registry.ModParticles.FLAMME_DRAKE.get(), getX(), getY() + 0.5, getZ(), 40, 1.2, 0.8, 1.2, 0.12);
            level.sendParticles(dev.behemothmoon.registry.ModParticles.BRAISE.get(), getX(), getY() + 0.5, getZ(), 30, 0.6, 0.6, 0.6, 0.35);
            if (grief) {
                BlockPos at = result instanceof BlockHitResult b ? b.getBlockPos().relative(b.getDirection()) : blockPosition();
                for (BlockPos q : new BlockPos[]{at, at.above(), at.below()}) {
                    if (level.getBlockState(q).canBeReplaced() && level.getFluidState(q).isEmpty()
                            && !level.getBlockState(q.below()).getCollisionShape(level, q.below()).isEmpty()) {
                        level.setBlock(q, Blocks.LAVA.defaultBlockState(), 3);
                        break;
                    }
                }
            }
            discard();
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    /** v2.27.0 - a ball of the Drake's fire, not a ghast's: a burning core with a swelling trail of fire and embers. */
    @Override
    protected net.minecraft.core.particles.ParticleOptions getTrailParticle() {
        return dev.behemothmoon.registry.ModParticles.FLAMME_DRAKE.get();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            var r = level().random;
            for (int i = 0; i < 4; i++) {
                level().addParticle(dev.behemothmoon.registry.ModParticles.FLAMME_DRAKE.get(), getX() + (r.nextDouble() - 0.5) * 0.8, getY() + 0.3 + (r.nextDouble() - 0.5) * 0.8,
                        getZ() + (r.nextDouble() - 0.5) * 0.8, (r.nextDouble() - 0.5) * 0.05, 0.02, (r.nextDouble() - 0.5) * 0.05);
            }
            if (r.nextInt(2) == 0) {
                level().addParticle(dev.behemothmoon.registry.ModParticles.BRAISE.get(), getX(), getY() + 0.3, getZ(), (r.nextDouble() - 0.5) * 0.2, 0.05, (r.nextDouble() - 0.5) * 0.2);
            }
        }
    }
}
