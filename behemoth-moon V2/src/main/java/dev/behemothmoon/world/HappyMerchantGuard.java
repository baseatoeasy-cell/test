package dev.behemothmoon.world;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Happy Day merchant and the Moon Merchant are guests: nothing but a player's own hand can hurt him.
 * <ul>
 *     <li>No mob can take him as a target (monsters, golems, turrets that are entities, modded guards...).</li>
 *     <li>Every damage is cancelled (projectiles, turrets that are blocks, explosions, fire, drowning, fall...) except
 *     a player hitting him directly in melee, and /kill.</li>
 * </ul>
 * This works whatever the turret mod: it does not need to know how the turret picks or hits its target.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class HappyMerchantGuard {

    private HappyMerchantGuard() {
    }

    public static boolean isHappyMerchant(Entity entity) {
        return entity != null && (entity instanceof dev.behemothmoon.entity.MoonMerchant
                || entity instanceof dev.behemothmoon.entity.SelenianNpc
                || entity.getPersistentData().getBoolean(HappyMerchant.TAG));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewTarget();
        if (isHappyMerchant(target) && !(event.getEntity() instanceof Player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent event) {
        if (!isHappyMerchant(event.getEntity()) || event.getEntity().level().isClientSide) {
            return;
        }
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return; // /kill, the void
        }
        if (event.getSource().getDirectEntity() instanceof Player) {
            return; // a player's own sword: their choice
        }
        event.setCanceled(true);
    }
}
