package dev.sentinelles.turret;

import dev.sentinelles.Sentinelles;
import dev.sentinelles.config.SConfig;
import dev.sentinelles.registry.ModDamage;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Turret protection and the loot rule. */
@Mod.EventBusSubscriber(modid = Sentinelles.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TurretEvents {

    private TurretEvents() {
    }

    /** Only the owner, their team (and ops) can break a turret. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getState().getBlock() instanceof TurretBlock)) {
            return;
        }
        if (event.getLevel().getBlockEntity(event.getPos()) instanceof TurretBlockEntity turret
                && !turret.canAccess(event.getPlayer())) {
            event.setCanceled(true);
            event.getPlayer().displayClientMessage(Component.translatable("message.sentinelles.not_yours", turret.ownerName())
                    .withStyle(ChatFormatting.RED), true);
        }
    }

    /** Turret arrows: the victim counts as hurt by the owner (or a fake player) so it drops its XP and gear. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        Entity direct = event.getSource().getDirectEntity();
        if (direct == null || !(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        CompoundTag data = direct.getPersistentData();
        if (data.getBoolean(TurretBlockEntity.TURRET_PROJECTILE_TAG)) {
            TurretBlockEntity.creditKill(level, event.getEntity(),
                    data.hasUUID(TurretBlockEntity.TURRET_OWNER_TAG) ? data.getUUID(TurretBlockEntity.TURRET_OWNER_TAG) : null);
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!SConfig.killsDropLoot() && isTurretKill(event.getSource())) {
            event.setCanceled(true);
        }
    }

    public static boolean isTurretKill(DamageSource source) {
        if (ModDamage.isTurretDamage(source)) {
            return true;
        }
        Entity direct = source.getDirectEntity();
        return direct != null && direct.getPersistentData().getBoolean(TurretBlockEntity.TURRET_PROJECTILE_TAG);
    }
}
