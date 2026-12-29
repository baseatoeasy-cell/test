package dev.behemothmoon.client;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** v2.46.0 - the crest's own key, bound to nothing until one chooses (the options, "Behemoth Moon"). */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID, value = Dist.CLIENT)
public final class BlasonTouche {

    public static final KeyMapping TOUCHE = new KeyMapping("key.behemothmoon.blason", KeyConflictContext.IN_GAME, com.mojang.blaze3d.platform.InputConstants.UNKNOWN, "key.categories.behemothmoon");

    private BlasonTouche() {
    }

    @SubscribeEvent
    public static void touche(TickEvent.ClientTickEvent e) {
        if (e.phase == TickEvent.Phase.END) {
            while (TOUCHE.consumeClick()) {
                if (Minecraft.getInstance().screen == null) {
                    BlasonEcran.ouvrir();
                }
            }
        }
    }
}
