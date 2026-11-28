package dev.thievestides.client;

import dev.thievestides.ThievesTides;
import dev.thievestides.ship.ShipEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Lord's flagship arriving (LordHunt): a cold grey fog rolls in around whoever is near (the storm flashing in it),
 * she comes down out of it onto the sea, and once she has landed it clears, leaving only her glow on the water.
 */
@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ArrivalFog {
    private ArrivalFog() {
    }

    private static float thickness(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return 0.0F;
        float best = 0.0F;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof ShipEntity ship) || ship.arrival() <= 0) continue;
            double d = ship.distanceTo(mc.player);
            if (d > 260.0) continue;
            float near = d < 160.0 ? 1.0F : (float) (1.0 - (d - 160.0) / 100.0);
            best = Math.max(best, ship.arrivalFog(partial) * near);
        }
        return best;
    }

    @SubscribeEvent
    public static void fog(ViewportEvent.RenderFog event) {
        float f = thickness((float) event.getPartialTick());
        if (f <= 0.0F) return;
        // close enough to see her shape loom through it (she lands 55 to 95 blocks away)
        event.setNearPlaneDistance(Mth.lerp(f, event.getNearPlaneDistance(), 4.0F));
        event.setFarPlaneDistance(Mth.lerp(f, event.getFarPlaneDistance(), 110.0F));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void color(ViewportEvent.ComputeFogColor event) {
        float f = thickness((float) event.getPartialTick());
        if (f <= 0.0F) return;
        event.setRed(Mth.lerp(f, event.getRed(), 0.16F));
        event.setGreen(Mth.lerp(f, event.getGreen(), 0.19F));
        event.setBlue(Mth.lerp(f, event.getBlue(), 0.22F));
    }
}
