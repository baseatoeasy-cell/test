package dev.behemothmoon.advancement;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.creature.BehemoonCreature;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * v2.34.0 - hauts faits that the game's own triggers cannot see: a Béhémoon creature born of breeding (its young
 * appear with their birth tick) counts for the players within 16 blocks ("naissance" and "naissance_&lt;species&gt;").
 */
@Mod.EventBusSubscriber(modid = BehemothMoon.MOD_ID)
public final class BehemoonFeats {

    private BehemoonFeats() {
    }

    @SubscribeEvent
    public static void born(EntityJoinLevelEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !(e.getEntity() instanceof BehemoonCreature c) || c.bornAt < 0
                || level.getGameTime() - c.bornAt > 2 || e.loadedFromDisk()) {
            return;
        }
        String id = c.baseSpecies().id.replace("_petit", "").replace("_male", "").replace("_femelle", "");
        for (ServerPlayer p : level.getPlayers(p -> p.distanceToSqr(c) < 256)) {
            ModTriggers.award(p, "naissance");
            ModTriggers.award(p, "naissance_" + id);
        }
    }
}
