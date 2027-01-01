package dev.thievestides.entity;

import dev.thievestides.ThievesTides;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult;

/** Cannonball: heavy arc, explodes on impact. Hurts entities and ships, never breaks blocks. */
public class CannonballEntity extends ThrowableItemProjectile {
    private float damage = 14.0F;

    public void setDamage(float damage) {
        this.damage = damage;
    }

    public float getDamage() {
        return damage;
    }

    /** A ball of Behemoon's basalt, still glowing: twice the blow, and what it touches burns. */
    public static final float BASALT = 2.0F;

    /** Loads this shot with a ball of basalt (the damage must be set first). */
    public void basalt() {
        setItem(new net.minecraft.world.item.ItemStack(ThievesTides.BASALT_CANNONBALL.get()));
        damage *= BASALT;
    }

    public boolean isBasalt() {
        return getItem().is(ThievesTides.BASALT_CANNONBALL.get());
    }

    /** Raid bombardment: this shot breaks blocks (never containers, nor anything as strong as obsidian). */
    private boolean bombard;

    public void setBombard(boolean bombard) {
        this.bombard = bombard;
    }


    public CannonballEntity(EntityType<? extends CannonballEntity> type, Level level) {
        super(type, level);
    }

    public CannonballEntity(Level level, double x, double y, double z) {
        super(ThievesTides.CANNONBALL.get(), x, y, z, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ThievesTides.CANNONBALL_ITEM.get();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.LARGE_SMOKE, getX(), getY(), getZ(), 0.0, 0.0, 0.0);
            if (isBasalt()) {
                level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0.0, 0.0, 0.0);
                level().addParticle(ParticleTypes.LAVA, getX(), getY(), getZ(), 0.0, 0.0, 0.0);
            }
        } else if (tickCount > 200) {
            discard();
        } else if (isAlive()) {
            Entity owner = getOwner();
            for (ShipEntity ship : level().getEntitiesOfClass(ShipEntity.class, getBoundingBox().inflate(32))) {
                if (ship == owner || ship.sinkingTicks() > 0 || !ship.contains(position())) continue;
                ship.damage(owner, damage * 1.25F, position());
                if (isBasalt()) ship.kindle(25);
                splash();
                level().explode(this, getX(), getY(), getZ(), 1.2F, Level.ExplosionInteraction.NONE);
                discard();
                return;
            }
            if (isInWater()) {
                if (level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.5, getZ(), 30, 0.4, 0.2, 0.4, 0.3);
                    server.sendParticles(ParticleTypes.BUBBLE, getX(), getY(), getZ(), 12, 0.3, 0.3, 0.3, 0.1);
                }
                playSound(SoundEvents.GENERIC_SPLASH, 1.5F, 0.8F);
                splash();
                level().explode(this, getX(), getY() + 0.3, getZ(), 1.6F, Level.ExplosionInteraction.NONE);
                discard();
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (result.getEntity() instanceof ShipEntity) return;
        Entity owner = getOwner();
        if (isBasalt()) result.getEntity().setSecondsOnFire(8);
        // a direct hit by a round shot is crushing
        result.getEntity().hurt(damageSources().thrown(this, owner instanceof LivingEntity living ? living : null), damage * 1.6F);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide) {
            splash();
            if (bombard && dev.thievestides.PiratesConfig.BOMBARD_BREAKS.get() && result.getType() == HitResult.Type.BLOCK) {
                level().explode(this, null, new Bombardment(), getX(), getY(), getZ(), 3.6F, false, Level.ExplosionInteraction.TNT);
                // a gun of a Navy fort hit squarely is knocked off its carriage (no gun to pick up from the rubble)
                if (level() instanceof ServerLevel server) {
                    for (net.minecraft.core.BlockPos p : net.minecraft.core.BlockPos.betweenClosed(blockPosition().offset(-2, -2, -2), blockPosition().offset(2, 2, 2))) {
                        if (!server.getBlockState(p).is(ThievesTides.CANNON.get()) || p.distToCenterSqr(position()) > 4.5) continue;
                        if (!(server.getBlockEntity(p) instanceof dev.thievestides.block.PirateCannonBlockEntity gun)
                                || gun.getCrew() != dev.thievestides.block.PirateCannonBlockEntity.Crew.NAVY) continue;
                        net.minecraft.core.BlockPos q = p.immutable();
                        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                            if (server.getBlockState(q.relative(d)).is(ThievesTides.CANNON.get())) server.setBlock(q.relative(d), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                        }
                        server.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                        server.sendParticles(ParticleTypes.LARGE_SMOKE, q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5, 12, 0.4, 0.4, 0.4, 0.02);
                    }
                }
            } else {
                level().explode(this, getX(), getY(), getZ(), 1.6F, Level.ExplosionInteraction.NONE);
            }
            discard();
        }
    }

    /** Splinters and blast: heavy damage around the impact (3.5 blocks), falling off with distance. */
    private void splash() {
        Entity owner = getOwner();
        LivingEntity shooter = owner instanceof LivingEntity l ? l : null;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.5))) {
            if (e == owner || owner != null && e.getVehicle() == owner || !e.isAlive()) continue;
            double d = e.position().add(0, e.getBbHeight() / 2, 0).distanceTo(position());
            if (d > 3.5) continue;
            float hurt = damage * (float) (1.0 - d / 4.5);
            e.hurt(damageSources().explosion(this, shooter), hurt);
            if (isBasalt()) e.setSecondsOnFire(5);
            Vec3 push = e.position().subtract(position()).normalize().scale(0.6 * (1.0 - d / 4.5));
            e.push(push.x, 0.25, push.z);
        }
    }

    /** What a bombarding shot may break: not containers (chests, barrels, anything holding items), not obsidian-strong blocks. */
    static final class Bombardment extends net.minecraft.world.level.ExplosionDamageCalculator {
        @Override
        public boolean shouldBlockExplode(net.minecraft.world.level.Explosion explosion, net.minecraft.world.level.BlockGetter level,
                                          net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state, float power) {
            if (state.isAir() || state.is(dev.thievestides.ThievesTides.CANNON.get())) return false;
            if (state.getDestroySpeed(level, pos) < 0) return false;
            if (state.getBlock().getExplosionResistance() >= net.minecraft.world.level.block.Blocks.OBSIDIAN.getExplosionResistance()) return false;
            net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof net.minecraft.world.Container) return false;
            if (be != null && be.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER).isPresent()) return false;
            return super.shouldBlockExplode(explosion, level, pos, state, power);
        }

        /** Round shot smashes masonry: walls give way twice as easily as to a blast of powder. */
        @Override
        public java.util.Optional<Float> getBlockExplosionResistance(net.minecraft.world.level.Explosion explosion, net.minecraft.world.level.BlockGetter level,
                                                                     net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state,
                                                                     net.minecraft.world.level.material.FluidState fluid) {
            float k = level instanceof ServerLevel server ? dev.thievestides.fort.FortUpgrades.walls(server, pos) : 0.5F;
            return super.getBlockExplosionResistance(explosion, level, pos, state, fluid).map(r -> r * k);
        }
    }
}
