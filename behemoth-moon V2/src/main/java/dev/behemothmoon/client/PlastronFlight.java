package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.item.PlastronEnvolItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * v2.20.0 - the Plastron d'Envol de jade flies twice as fast as elytra (sheet 07). The game moves the player who
 * glides by its reference displacement (the elytra rule, rockets included) during the tick; once that is done, the
 * same displacement is moved once more, with its own collisions - so twice the reference, while the reference itself
 * (the velocity used for the next tick) stays the elytra one. The client moves its own player; the server checks it
 * like any elytra flight (its limit for gliding players is far above this speed).
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class PlastronFlight {

    private PlastronFlight() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !event.player.level().isClientSide || event.player != Minecraft.getInstance().player) {
            return;
        }
        var p = event.player;
        if (!p.isFallFlying() || !(p.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof PlastronEnvolItem) || p.isPassenger()) {
            return;
        }
        Vec3 reference = p.getDeltaMovement();
        if (reference.lengthSqr() < 1.0E-6) {
            return;
        }
        p.move(MoverType.SELF, reference);
        // the reference velocity is kept as the elytra rule left it (move() only zeroes it against a wall)
        if (!p.horizontalCollision && !p.verticalCollision) {
            p.setDeltaMovement(reference);
        }
    }
}
