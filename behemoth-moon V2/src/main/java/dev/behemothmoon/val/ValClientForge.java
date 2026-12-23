package dev.behemothmoon.val;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** v2.33.0 - client: the pick-block key on a Sélénien gives his own egg; Enhanced Celestials 2's advert is not shown. */
@Mod.EventBusSubscriber(modid = "behemothmoon", value = Dist.CLIENT)
public final class ValClientForge {

    @SubscribeEvent
    public static void pick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isPickBlock() || mc.player == null || mc.gameMode == null || !mc.player.getAbilities().instabuild
                || !(mc.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof Villager v)
                || ValFamily.folk(v) == 0 && ValCitizens.job(v) == null) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        ItemStack egg = new ItemStack(ValFamily.folk(v) == 2 ? dev.behemothmoon.croissant.Escales.OEUF.get() : ValCitizens.EGG.get());
        Inventory inv = mc.player.getInventory();
        int slot = inv.findSlotMatchingItem(egg);
        if (slot >= 0 && Inventory.isHotbarSlot(slot)) {
            inv.selected = slot;
            return;
        }
        inv.setPickedItem(egg);
        mc.gameMode.handleCreativeModeItemAdd(mc.player.getItemInHand(InteractionHand.MAIN_HAND), 36 + inv.selected);
    }

    /** Alexandre (19/12): the "Enhanced Celestials 2 is here!" screen at launch is an advert, not wanted. */
    @SubscribeEvent
    public static void noAdvert(ScreenEvent.Opening event) {
        if (event.getNewScreen() != null && event.getNewScreen().getClass().getName().equals("dev.corgitaco.enhancedcelestials.client.gui.EC2AnnouncementScreen")) {
            event.setCanceled(true);
        }
    }

    /** v2.33.0 - the musicians' parts start on their first note (each round). */
    @SubscribeEvent
    public static void music(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase == net.minecraftforge.event.TickEvent.Phase.END && mc.level != null && !mc.isPaused()) {
            ValDisplay.music(mc.level);
        }
    }

    private ValClientForge() {
    }
}
