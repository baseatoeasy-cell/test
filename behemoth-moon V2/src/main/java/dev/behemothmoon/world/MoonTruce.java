package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The truce of the Behemoth Moon: while it is up, the monsters it brings never fight each other (no targeting, and
 * no damage between them, not even by accident: projectiles, explosions, area attacks). They only hunt players.
 * <p>
 * "Moon side" = a monster spawned by the moon (tagged), or any untamed hostile mob around during the moon (for
 * example the minions a moon monster summons itself). Outside the Behemoth Moon nothing changes.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class MoonTruce {

    private MoonTruce() {
    }

    private static boolean active(Entity entity) {
        return entity.level() instanceof ServerLevel level && MoonTracker.isBehemothActive(level);
    }

    public static boolean isMoonSide(Entity entity) {
        if (entity == null) {
            return false;
        }
        if (entity.getPersistentData().contains(BehemothSpawner.TAG_MOON)) {
            return true;
        }
        if (entity instanceof OwnableEntity owned && owned.getOwnerUUID() != null) {
            return false; // a pet or a summon of a player
        }
        return entity instanceof Enemy;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewTarget();
        LivingEntity hunter = event.getEntity();
        if (target != null && target != hunter && active(hunter) && isMoonSide(hunter) && isMoonSide(target)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        Entity attacker = event.getSource().getEntity();
        if (attacker != null && attacker != victim && !victim.level().isClientSide() && active(victim)
                && isMoonSide(attacker) && isMoonSide(victim)) {
            event.setCanceled(true);
        }
    }
}
