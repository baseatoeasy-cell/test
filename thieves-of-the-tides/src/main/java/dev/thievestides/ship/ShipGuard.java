package dev.thievestides.ship;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * An anchored ship cannot be taken apart: her blocks resist pickaxes and explosions, and nothing can be built on
 * her (it would be left floating when she sails). Only her cannons can be pulled off - she then sails without them -
 * and, on the Lord of the Seas' flagship, the treasure of her hold (diamond, netherite, gold, iron, source blocks).
 * A creative player who sneaks can still edit her.
 */
public final class ShipGuard {
    private ShipGuard() {
    }

    private static boolean bypass(Player player) {
        return player != null && player.isCreative() && player.isShiftKeyDown();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof Level level) || level.isClientSide) return;
        BlockPos pos = event.getPos();
        ShipEntity ship = ShipEntity.owner(level, pos);
        if (ship == null) return;
        int index = ship.blockIndex(pos);
        if (ship.design().groups[index] >= 100) {
            ship.cannonRemoved(index);
            return;
        }
        if (ship.treasureBlock(index)) {
            ship.treasureTaken(index);           // the Lord's hoard: broken off for good, never put back
            if (event.getPlayer() instanceof net.minecraft.server.level.ServerPlayer sp) dev.thievestides.Grudge.award(sp, "lord_hoard");
            return;
        }
        if (bypass(event.getPlayer())) return;
        event.setCanceled(true);
        if (event.getPlayer() != null) {
            event.getPlayer().displayClientMessage(Component.translatable("message.thieves_tides.ship_solid").withStyle(ChatFormatting.GRAY), true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof Level level) || level.isClientSide) return;
        Player player = event.getEntity() instanceof Player p ? p : null;
        if (bypass(player)) return;
        BlockPos pos = event.getPos();
        for (ShipEntity ship : ShipEntity.anchoredIn(level)) {
            if (ship.isRemoved() || !ship.inside(pos) || ship.blockIndex(pos) >= 0 && ship.design().groups[ship.blockIndex(pos)] >= 100) continue;
            // a captured ship takes turrets (Sentinelles) on her decks: they sail with her
            if (ship.isOwned() && ship.blockIndex(pos) < 0 && DeckGuns.carried(event.getPlacedBlock())) continue;
            event.setCanceled(true);
            if (player != null) player.displayClientMessage(Component.translatable("message.thieves_tides.ship_no_build").withStyle(ChatFormatting.GRAY), true);
            return;
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        Level level = event.getLevel();
        if (level.isClientSide || ShipEntity.anchoredIn(level).isEmpty()) return;
        event.getAffectedBlocks().removeIf(pos -> {
            ShipEntity ship = ShipEntity.owner(level, pos);
            if (ship == null) return false;
            int index = ship.blockIndex(pos);
            if (ship.design().groups[index] >= 100) {
                ship.cannonRemoved(index);
                return false;
            }
            return true;
        });
    }
}
