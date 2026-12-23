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

    /** What the players build during the fight, he may break; and no machine is set down to fight in their place. */
    @SubscribeEvent
    public static void place(net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent e) {
        if (!(e.getLevel() instanceof ServerLevel w) || !(e.getEntity() instanceof net.minecraft.world.entity.player.Player p)) {
            return;
        }
        for (KharZuul k : w.getEntitiesOfClass(KharZuul.class, new net.minecraft.world.phys.AABB(e.getPos()).inflate(KharZuul.ARENE))) {
            var id = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(e.getPlacedBlock().getBlock());
            if (id != null && KharZuul.TOURELLES.contains(id.getNamespace())) {
                refuser(p);
                e.setCanceled(true);
                return;
            }
            if (KharZuul.combattant(p)) {
                k.batir(e.getPos());
            }
        }
    }

    @SubscribeEvent
    public static void use(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) {
        var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(e.getItemStack().getItem());
        if (id == null || !KharZuul.TOURELLES.contains(id.getNamespace()) || !(e.getItemStack().getItem() instanceof net.minecraft.world.item.BlockItem) && !id.getPath().matches(".*(turret|tourelle|sentinelle|sentinel|sentry).*")) {
            return;
        }
        if (!e.getLevel().getEntitiesOfClass(KharZuul.class, new net.minecraft.world.phys.AABB(e.getPos()).inflate(KharZuul.ARENE)).isEmpty()) {
            e.setUseItem(net.minecraftforge.eventbus.api.Event.Result.DENY);
            e.setCanceled(true);
            if (!e.getLevel().isClientSide) {
                refuser(e.getEntity());
            }
        }
    }

    private static void refuser(net.minecraft.world.entity.player.Player p) {
        p.displayClientMessage(net.minecraft.network.chat.Component.translatable("behemothmoon.trone.tourelle").withStyle(net.minecraft.ChatFormatting.RED), true);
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
