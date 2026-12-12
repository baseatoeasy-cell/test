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
}
