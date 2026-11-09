package fr.arthagame.rottweilercompanions.event;

import fr.arthagame.rottweilercompanions.RottweilerCompanions;
import fr.arthagame.rottweilercompanions.entity.RottweilerEntity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Événements du jeu (bus Forge). */
@Mod.EventBusSubscriber(modid = RottweilerCompanions.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ModEvents {
    private ModEvents() {}

    /** Le Rottweiler gagne de l'XP quand il achève une créature. */
    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.isCanceled()) return;
        if (event.getSource().getEntity() instanceof RottweilerEntity dog && dog != event.getEntity() && !dog.level().isClientSide) {
            dog.onKilledEntity(event.getEntity());
        }
    }
}
