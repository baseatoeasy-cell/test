package dev.behemothmoon.kharzuul;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** What he raises leaves neither loot nor experience; he notices when a player falls. */
@Mod.EventBusSubscriber(modid = "behemothmoon", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KharZuulEvents {

    private KharZuulEvents() {
    }

    @SubscribeEvent
    public static void drops(LivingDropsEvent e) {
        if (e.getEntity().getPersistentData().hasUUID(KharZuul.LIEN)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void experience(LivingExperienceDropEvent e) {
        if (e.getEntity().getPersistentData().hasUUID(KharZuul.LIEN)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && p.level() instanceof ServerLevel w) {
            for (KharZuul k : w.getEntitiesOfClass(KharZuul.class, p.getBoundingBox().inflate(KharZuul.ARENE))) {
                if (k.combattants().contains(p)) {
                    k.deuil(p);
                }
            }
        }
    }
}
