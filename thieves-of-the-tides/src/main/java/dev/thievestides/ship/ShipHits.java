package dev.thievestides.ship;

import dev.thievestides.entity.CannonballEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Ships are drawn from blocks that don't exist in the world, so cannonballs (ours and those of other mods,
 * such as Small Ships) are checked against the hull shape when they land.
 */
public final class ShipHits {
    private ShipHits() {}

    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (!(projectile.level() instanceof ServerLevel level) || !isCannonball(projectile)) return;
        Vec3 point = event.getRayTraceResult().getLocation();
        Entity owner = projectile.getOwner();
        float damage = projectile instanceof CannonballEntity ball ? ball.getDamage() * 1.25F : 20.0F;
        for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, projectile.getBoundingBox().inflate(40))) {
            if (ship == owner || ship.sinkingTicks() > 0) continue;
            if (ship.contains(point) || ship.contains(projectile.position())) {
                if (ship.damage(owner, damage, point)) {
                    level.sendParticles(ParticleTypes.EXPLOSION, point.x, point.y, point.z, 2, 0.3, 0.3, 0.3, 0);
                }
                return;
            }
        }
    }

    private static boolean isCannonball(Projectile projectile) {
        if (projectile instanceof CannonballEntity) return true;
        var id = ForgeRegistries.ENTITY_TYPES.getKey(projectile.getType());
        return id != null && id.getPath().contains("cannon");
    }
}
