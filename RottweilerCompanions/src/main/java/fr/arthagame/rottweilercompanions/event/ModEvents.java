package fr.arthagame.rottweilercompanions.event;

import fr.arthagame.rottweilercompanions.RottweilerCompanions;
import fr.arthagame.rottweilercompanions.entity.RottweilerEntity;
import fr.arthagame.rottweilercompanions.item.DogArmorItem;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Événements du jeu (bus Forge). */
@Mod.EventBusSubscriber(modid = RottweilerCompanions.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ModEvents {
    private ModEvents() {}

    /** Armure du Rottweiler : réduit les dégâts reçus (fer -10 %, diamant -20 %, netherite -30 %). */
    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof RottweilerEntity dog && dog.getArmorStack().getItem() instanceof DogArmorItem armor) {
            event.setAmount(event.getAmount() * (1.0F - armor.damageReduction()));
        }
    }

    /** Le Rottweiler gagne de l'XP quand il achève une créature. */
    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.isCanceled()) return;
        if (event.getSource().getEntity() instanceof RottweilerEntity dog && dog != event.getEntity() && !dog.level().isClientSide) {
            dog.onKilledEntity(event.getEntity());
        }
    }
}
