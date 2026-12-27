package dev.behemothmoon.item;

import dev.behemothmoon.BehemothMoon;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

/**
 * v2.40.0 (Alexandre, 27/12: "no armour is capped: if it says 34 and the cap is 30, it gives 34; for every mod") - the points themselves
 * have had no limit since v2.38.0 (BehemothMoon.raiseCaps: the attribute is the game's own, so every mod's armour is served). The game's sum
 * keeps a second one: whatever one wears, a fifth of the blow goes through. With Apothic Attributes, that is the modpack's, there is none: it
 * has a sum of its own. Without it, what a player wears beyond that point goes on counting: twice as many points, half of what went through.
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class ArmureEntiere {

    private static final double PLEIN = 20;
    private static Boolean ailleurs;
    private static Player qui;
    private static float coup;

    private ArmureEntiere() {
    }

    private static boolean ailleurs() {
        if (ailleurs == null) {
            ailleurs = ModList.get().isLoaded("attributeslib");
        }
        return ailleurs;
    }

    /** The blow as it comes to the armour. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void avantArmure(LivingHurtEvent e) {
        qui = e.getEntity() instanceof Player p && !p.level().isClientSide && !ailleurs() && !e.getSource().is(DamageTypeTags.BYPASSES_ARMOR) ? p : null;
        coup = e.getAmount();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void apresArmure(LivingDamageEvent e) {
        if (qui == null || e.getEntity() != qui) {
            return;
        }
        double k = reste(qui.getAttributeValue(Attributes.ARMOR), qui.getAttributeValue(Attributes.ARMOR_TOUGHNESS), coup);
        qui = null;
        if (k < 1) {
            e.setAmount((float) (e.getAmount() * k));
        }
    }

    /** What the points the game leaves out would still take off (1: it left none out). */
    static double reste(double armour, double toughness, double blow) {
        double worth = Math.max(armour - blow / (2 + toughness / 4), armour * 0.2);
        return worth <= PLEIN ? 1 : PLEIN / worth;
    }
}
